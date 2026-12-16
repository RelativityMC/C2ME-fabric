/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * This file is a part of Concurrent Chunk Management Engine,
 * a mod designed to improve the chunk performance of Minecraft.
 *
 * Copyright (c) 2021-2026 ishland
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as
 * published by the Free Software Foundation, version 3 only.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.ishland.c2me.opts.dfc.common.gen.jvm.templates;

import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeGen;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.MethodRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.io.InputStream;

public final class InterpolationTemplateSupport {

    private static final String TEMPLATE = Type.getInternalName(InterpolationTemplate.class);
    private static final byte[] BYTES = readBytes();

    private InterpolationTemplateSupport() {
    }

    public static void copyTo(ClassWriter writer, String target, String prefix, int cellSizeXz, int cellSizeY, int maskedAxes) {
        ClassNode template = new ClassNode();
        new ClassReader(BYTES).accept(template, 0);

        Remapper remapper = new Remapper(BytecodeGen.ASM_API_VERSION) {
            @Override
            public String map(String internalName) {
                return TEMPLATE.equals(internalName) ? target : internalName;
            }

            @Override
            public String mapMethodName(String owner, String name, String descriptor) {
                return TEMPLATE.equals(owner) && shouldCopyMethod(name) ? prefix + name : name;
            }
        };

        for (MethodNode method : template.methods) {
            if (!shouldCopyMethod(method.name)) {
                continue;
            }
            MethodVisitor visitor = writer.visitMethod(
                    method.access, prefix + method.name, method.desc, method.signature,
                    method.exceptions == null ? null : method.exceptions.toArray(new String[0])
            );
            method.accept(new StubSpecializingMethodVisitor(new MethodRemapper(visitor, remapper), cellSizeXz, cellSizeY, maskedAxes));
        }
    }

    private static boolean shouldCopyMethod(String name) {
        return !name.startsWith("<") && !isStub(name);
    }

    private static boolean isStub(String name) {
        return switch (name) {
            case "cellSizeXz", "cellSizeY", "cellSizeXzInv", "cellSizeYInv", "maskedAxes" -> true;
            default -> false;
        };
    }

    private static void requireDescriptor(String name, String descriptor, String expected) {
        if (!expected.equals(descriptor)) {
            throw new IllegalStateException("Unexpected descriptor for " + name + ", found " + descriptor);
        }
    }

    private static final class StubSpecializingMethodVisitor extends MethodVisitor {

        private final int cellSizeXz;
        private final int cellSizeY;
        private final int maskedAxes;

        private StubSpecializingMethodVisitor(MethodVisitor methodVisitor, int cellSizeXz, int cellSizeY, int maskedAxes) {
            super(BytecodeGen.ASM_API_VERSION, methodVisitor);
            this.cellSizeXz = cellSizeXz;
            this.cellSizeY = cellSizeY;
            this.maskedAxes = maskedAxes;
        }

        @Override
        public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
            if (opcode == Opcodes.INVOKESTATIC && TEMPLATE.equals(owner)) {
                switch (name) {
                    case "cellSizeXz" -> {
                        requireDescriptor(name, descriptor, "()I");
                        this.iconst(this.cellSizeXz);
                        return;
                    }
                    case "cellSizeY" -> {
                        requireDescriptor(name, descriptor, "()I");
                        this.iconst(this.cellSizeY);
                        return;
                    }
                    case "cellSizeXzInv" -> {
                        requireDescriptor(name, descriptor, "()F");
                        this.fconst(1.0F / this.cellSizeXz);
                        return;
                    }
                    case "cellSizeYInv" -> {
                        requireDescriptor(name, descriptor, "()F");
                        this.fconst(1.0F / this.cellSizeY);
                        return;
                    }
                    case "maskedAxes" -> {
                        requireDescriptor(name, descriptor, "()I");
                        this.iconst(this.maskedAxes);
                        return;
                    }
                    default -> {
                    }
                }
            }
            super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
        }

        // copied from InstructionAdapter.iconst
        private void iconst(final int intValue) {
            if (intValue >= -1 && intValue <= 5) {
                mv.visitInsn(Opcodes.ICONST_0 + intValue);
            } else if (intValue >= Byte.MIN_VALUE && intValue <= Byte.MAX_VALUE) {
                mv.visitIntInsn(Opcodes.BIPUSH, intValue);
            } else if (intValue >= Short.MIN_VALUE && intValue <= Short.MAX_VALUE) {
                mv.visitIntInsn(Opcodes.SIPUSH, intValue);
            } else {
                mv.visitLdcInsn(intValue);
            }
        }

        // copied from InstructionAdapter.fconst
        private void fconst(final float floatValue) {
            int bits = Float.floatToIntBits(floatValue);
            if (bits == 0L || bits == 0x3F800000 || bits == 0x40000000) { // 0..2
                mv.visitInsn(Opcodes.FCONST_0 + (int) floatValue);
            } else {
                mv.visitLdcInsn(floatValue);
            }
        }

    }

    private static byte[] readBytes() {
        try (InputStream in = InterpolationTemplate.class.getResourceAsStream("InterpolationTemplate.class")) {
            if (in == null) {
                throw new IllegalStateException("InterpolationTemplate.class not found");
            }
            return in.readAllBytes();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

}
