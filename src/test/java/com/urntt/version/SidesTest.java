package com.urntt.version;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * Forge removes what is marked as the client's from a dedicated server, which singleplayer never shows. So no class of
 * the mod outside of its client packages may use such a class, method, or field.
 */
class SidesTest {
	private static final String SIDE_ONLY = "Lnet/minecraftforge/fml/relauncher/SideOnly;";
	private static final String CLIENT = "CLIENT";
	private static final String MINECRAFT = "net/minecraft";

	private final Map<String, ClassNode> classes = new HashMap<>();
	private final Map<String, Set<String>> clientMembers = new HashMap<>();

	@Test
	void onlyTheClientPartUsesClientCode() throws IOException, URISyntaxException {
		Set<String> uses = new TreeSet<>();
		int checked = 0;
		for (ClassNode node : this.commonClasses()) {
			for (MethodNode method : node.methods) {
				for (AbstractInsnNode instruction : method.instructions.toArray()) {
					String used = this.clientCode(instruction);
					if (used != null) {
						uses.add(node.name + "." + method.name + " uses " + used);
					}
					checked++;
				}
			}
		}
		assertTrue(checked > 0, "there should be code to check");
		assertEquals(Collections.emptySet(), uses);
	}

	@Test
	void findsClientCode() throws IOException {
		assertEquals("net/minecraft/util/MathHelper.func_181162_h(D)D",
				this.clientMember("net/minecraft/util/MathHelper", "func_181162_h(D)D"));
		assertEquals("net/minecraft/client/Minecraft", this.clientMember("net/minecraft/client/Minecraft", "getMinecraft()"));
		assertEquals(null, this.clientMember("net/minecraft/util/MathHelper", "sin(F)F"));
	}

	private List<ClassNode> commonClasses() throws IOException, URISyntaxException {
		Path root = Paths.get(VersionRules.class.getProtectionDomain().getCodeSource().getLocation().toURI());
		try (Stream<Path> files = Files.walk(root)) {
			List<String> names = files.map(file -> root.relativize(file).toString().replace('\\', '/'))
					.filter(name -> name.endsWith(".class") && !name.contains("/client/") && !name.contains("/compat/")
							&& !name.contains("ClientProxy"))
					.map(name -> name.substring(0, name.length() - ".class".length())).collect(Collectors.toList());
			List<ClassNode> nodes = new ArrayList<>();
			for (String name : names) {
				nodes.add(this.read(name));
			}
			return nodes;
		}
	}

	private String clientCode(final AbstractInsnNode instruction) throws IOException {
		if (instruction instanceof MethodInsnNode) {
			MethodInsnNode call = (MethodInsnNode) instruction;
			return this.clientMember(call.owner, call.name + call.desc);
		} else if (instruction instanceof FieldInsnNode) {
			FieldInsnNode access = (FieldInsnNode) instruction;
			return this.clientMember(access.owner, access.name);
		} else if (instruction instanceof TypeInsnNode) {
			return this.clientMember(((TypeInsnNode) instruction).desc, "");
		}
		return null;
	}

	/** The client-only class or member that {@code member} of {@code owner} is, or null if a server has it. */
	private String clientMember(final String owner, final String member) throws IOException {
		if (!owner.startsWith(MINECRAFT)) {
			return null;
		}
		if (isClientOnly(this.read(owner).visibleAnnotations)) {
			return owner;
		}
		for (String type = owner; type != null && type.startsWith(MINECRAFT); type = this.read(type).superName) {
			if (this.clientMembers(type).contains(member)) {
				return type + "." + member;
			}
			if (this.declares(type, member)) {
				// What it inherits may only be for the client, but this is not.
				return null;
			}
		}
		return null;
	}

	private boolean declares(final String type, final String member) throws IOException {
		return this.read(type).methods.stream().anyMatch(method -> member.equals(method.name + method.desc))
				|| this.read(type).fields.stream().anyMatch(field -> member.equals(field.name));
	}

	private Set<String> clientMembers(final String type) throws IOException {
		Set<String> members = this.clientMembers.get(type);
		if (members == null) {
			members = new HashSet<>();
			for (MethodNode method : this.read(type).methods) {
				if (isClientOnly(method.visibleAnnotations)) {
					members.add(method.name + method.desc);
				}
			}
			for (FieldNode field : this.read(type).fields) {
				if (isClientOnly(field.visibleAnnotations)) {
					members.add(field.name);
				}
			}
			this.clientMembers.put(type, members);
		}
		return members;
	}

	private static boolean isClientOnly(final List<AnnotationNode> annotations) {
		if (annotations != null) {
			for (AnnotationNode annotation : annotations) {
				if (annotation.desc.equals(SIDE_ONLY) && annotation.values.size() > 1
						&& ((String[]) annotation.values.get(1))[1].equals(CLIENT)) {
					return true;
				}
			}
		}
		return false;
	}

	private ClassNode read(final String name) throws IOException {
		ClassNode node = this.classes.get(name);
		if (node == null) {
			try (InputStream file = SidesTest.class.getResourceAsStream("/" + name + ".class")) {
				node = new ClassNode();
				new ClassReader(file).accept(node, 0);
			}
			this.classes.put(name, node);
		}
		return node;
	}
}
