package com.urntt.version.command.parse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import net.minecraft.command.CommandException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagInt;
import net.minecraft.nbt.NBTTagString;
import org.junit.jupiter.api.Test;

class SnbtTest {
	private static NBTTagCompound read(final String text) throws CommandException {
		CommandReader reader = new CommandReader(null, text);
		NBTTagCompound compound = Snbt.readCompound(reader);
		reader.end();
		return compound;
	}

	private static void assertSame(final String expected, final String text) throws CommandException {
		assertEquals(expected, Snbt.write(read(text)));
	}

	private static String find(final String path, final String root) throws CommandException {
		StringBuilder found = new StringBuilder();
		DataPath.read(new CommandReader(null, path)).find(read(root)).forEach(tag -> found.append(Snbt.write(tag)).append(' '));
		return found.toString().trim();
	}

	@Test
	void valuesHaveTheirTypes() throws CommandException {
		assertSame("{a: 1b}", "{a:1b}");
		assertSame("{a: 1b}", "{a:true}");
		assertSame("{a: 1s}", "{ a : 1s }");
		assertSame("{a: 1}", "{\"a\":1}");
		assertSame("{a: 1L}", "{'a':1l}");
		assertSame("{a: 1.5f}", "{a:1.5F}");
		assertSame("{a: 1.5d}", "{a:1.5}");
		assertSame("{a: \"1x\"}", "{a:1x}");
		assertSame("{a: \"b c\"}", "{a:\"b c\"}");
		assertSame("{a: 'b\"c'}", "{a:'b\"c'}");
		assertSame("{a: [1, 2]}", "{a:[1,2]}");
		assertSame("{a: [B; 1B, 2B]}", "{a:[B;1b,2b]}");
		assertSame("{a: [I; 1, 2]}", "{a:[I;1,2]}");
		assertSame("{\"a b\": {}}", "{\"a b\":{}}");
	}

	@Test
	void mistakesAreFound() {
		for (String wrong : new String[] {"{a:1", "{a}", "{:1}", "{a:[1,b]}", "{a:1}b", "{a:\"b}", "{a:[I;1,b]}"}) {
			assertThrows(CommandException.class, () -> read(wrong), wrong);
		}
	}

	@Test
	void pathsFindValues() throws CommandException {
		String root = "{a:{b:[{c:1,d:1b},{c:2}]},\"x y\":5,n:[I;7,8]}";
		assertEquals("1", find("a.b[0].c", root));
		assertEquals("2", find("a.b[-1].c", root));
		assertEquals("1 2", find("a.b[].c", root));
		assertEquals("1", find("a.b[{d:1b}].c", root));
		assertEquals("5", find("\"x y\"", root));
		assertEquals("8", find("n[1]", root));
		assertEquals("", find("a.b[2].c", root));
		assertEquals("", find("a{q:1}.b", root));
	}

	@Test
	void pathsChangeValues() throws CommandException {
		NBTTagCompound root = read("{a:{b:[{c:1},{c:2}]}}");
		assertEquals(2, DataPath.read(new CommandReader(null, "a.b[].c")).set(null, root, new NBTTagInt(3)));
		assertEquals("{a: {b: [{c: 3}, {c: 3}]}}", Snbt.write(root));
		assertEquals(0, DataPath.read(new CommandReader(null, "a.b[].c")).set(null, root, new NBTTagInt(3)));
		assertEquals(1, DataPath.read(new CommandReader(null, "x.y.z")).set(null, root, new NBTTagString("w")));
		assertEquals("{z: \"w\"}", find("x.y", Snbt.write(root)));
		assertEquals(1, DataPath.read(new CommandReader(null, "a.b[0]")).remove(root));
		assertEquals(1, DataPath.read(new CommandReader(null, "x")).remove(root));
		assertEquals("{a: {b: [{c: 3}]}}", Snbt.write(root));
	}
}
