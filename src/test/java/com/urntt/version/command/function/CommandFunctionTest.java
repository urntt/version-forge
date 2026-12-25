package com.urntt.version.command.function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import net.minecraft.command.CommandException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.ResourceLocation;
import org.junit.jupiter.api.Test;

class CommandFunctionTest {
	private static CommandFunction parse(final String text) {
		return CommandFunction.parse(new ResourceLocation("test:function"), text);
	}

	private static void assertWrong(final String text, final String message) {
		assertEquals(message, assertThrows(IllegalArgumentException.class, () -> parse(text)).getMessage());
	}

	@Test
	void eachLineIsACommand() throws CommandException {
		CommandFunction function = parse("# first\r\nsay 1\n\n   say 2  \n#say 3\nsay \\\n   4 \\\n5");
		assertFalse(function.hasGaps());
		assertEquals(Arrays.asList("say 1", "say 2", "say 4 5"), function.commands(null, null));
		assertEquals(Collections.emptyList(), parse("").commands(null, null));
	}

	@Test
	void mistakesNameTheirLine() {
		assertWrong("say 1\n/say 2", "line 2 starts with a slash, which commands in a function do not have");
		assertWrong("say 1\nsay \\", "line 2 goes on after the end of the file");
		assertWrong("$say 1", "line 1 starts with $ but has no $(name)");
		assertWrong("$say $(a b)", "line 1 has a wrong name in $(a b)");
	}

	@Test
	void gapsAreFilled() throws CommandException {
		CommandFunction function = parse("say $(plain)\n$say $(text) $(whole) $(part) $(list) $(text)");
		assertTrue(function.hasGaps());
		NBTTagCompound arguments = new NBTTagCompound();
		arguments.setString("text", "a \"b\" $1");
		arguments.setByte("whole", (byte) -3);
		arguments.setDouble("part", 1.50);
		NBTTagList list = new NBTTagList();
		list.appendTag(new NBTTagString("x"));
		arguments.setTag("list", list);
		assertEquals(Arrays.asList("say $(plain)", "say a \"b\" $1 -3 1.5 [\"x\"] a \"b\" $1"), function.commands(null, arguments));
	}
}
