package com.urntt.version.core;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * Lets every class, also those of other mods, read and write the box of a block through {@code BlockBoxes} instead of the
 * fields {@code minX} to {@code maxZ} of {@code Block}. The mixins of this mod could only do so in classes they name.
 */
public final class BlockBoxTransformer implements IClassTransformer {
	/** The fields' names in a normal game, which nothing else has. */
	private static final String[] RUNTIME_NAMES = {"field_149759_B", "field_149760_C", "field_149754_D", "field_149755_E", "field_149756_F",
			"field_149757_G"};
	/** Their names in a development environment, where only the owner tells them from those of other boxes. */
	private static final String[] NAMES = {"minX", "minY", "minZ", "maxX", "maxY", "maxZ"};
	private static final String BLOCK = "net/minecraft/block/Block";
	private static final String BOXES = "com/urntt/version/block/BlockBoxes";
	/** The methods of {@code BlockBoxMixin}, which reach the fields themselves. */
	private static final String RAW_ACCESS = "version$raw";
	private static final Map<String, Integer> SIDES = new HashMap<>();

	static {
		for (int side = 0; side < NAMES.length; side++) {
			SIDES.put(RUNTIME_NAMES[side], side);
			SIDES.put(NAMES[side], side);
		}
	}

	@Override
	public byte[] transform(final String name, final String transformedName, final byte[] bytes) {
		if (bytes == null || !mentionsBox(bytes)) {
			return bytes;
		}
		ClassReader reader = new ClassReader(bytes);
		// The number of a side is one more value than the field's access has on the stack.
		ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
		BoxAccess access = new BoxAccess(writer);
		reader.accept(access, 0);
		return access.found ? writer.toByteArray() : bytes;
	}

	/** Whether a class contains one of the names. Most do not, so this keeps the game's start fast. */
	private static boolean mentionsBox(final byte[] bytes) {
		String text = new String(bytes, StandardCharsets.ISO_8859_1);
		return text.contains("field_1497") || text.contains(BLOCK) && (text.contains("minX") || text.contains("maxY"));
	}

	private static final class BoxAccess extends ClassVisitor {
		private boolean found;
		private String name;
		private boolean isBlock;

		private BoxAccess(final ClassVisitor next) {
			super(Opcodes.ASM5, next);
		}

		@Override
		public void visit(final int version, final int access, final String name, final String signature, final String parent,
				final String[] interfaces) {
			this.name = name;
			this.isBlock = parent != null && parent.startsWith(BLOCK);
			super.visit(version, access, name, signature, parent, interfaces);
		}

		/** Whether a field of {@code owner} is one of a block; only a development environment needs to know. */
		private boolean isBlock(final String owner) {
			return owner.startsWith(BLOCK) || this.isBlock && owner.equals(this.name);
		}

		@Override
		public MethodVisitor visitMethod(final int access, final String name, final String descriptor, final String signature,
				final String[] exceptions) {
			MethodVisitor next = super.visitMethod(access, name, descriptor, signature, exceptions);
			return name.startsWith(RAW_ACCESS) ? next : new MethodVisitor(Opcodes.ASM5, next) {
				@Override
				public void visitFieldInsn(final int opcode, final String owner, final String field, final String type) {
					Integer side = type.equals("D") && (opcode == Opcodes.GETFIELD || opcode == Opcodes.PUTFIELD) ? SIDES.get(field) : null;
					if (side == null || !field.startsWith("field_") && !BoxAccess.this.isBlock(owner)) {
						super.visitFieldInsn(opcode, owner, field, type);
						return;
					}
					BoxAccess.this.found = true;
					this.visitInsn(Opcodes.ICONST_0 + side);
					if (opcode == Opcodes.GETFIELD) {
						this.visitMethodInsn(Opcodes.INVOKESTATIC, BOXES, "get", "(L" + BLOCK + ";I)D", false);
					} else {
						this.visitMethodInsn(Opcodes.INVOKESTATIC, BOXES, "set", "(L" + BLOCK + ";DI)V", false);
					}
				}
			};
		}
	}
}
