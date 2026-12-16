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

package com.ishland.c2me.opts.dfc.common.gen.jvm;

import org.objectweb.asm.Handle;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;

/**
 * Tries to estimate generated code size in bytes.
 * The value is exact when the delegate is a {@code org.objectweb.asm.MethodWriter}
 */
public final class MethodBytecodeCounter extends MethodVisitor {

    private static final MethodHandle CODE_GETTER;
    private static final VarHandle LENGTH;

    static {
        MethodHandle code = null;
        VarHandle length = null;
        try {
            Class<?> methodWriter = Class.forName("org.objectweb.asm.MethodWriter");
            Class<?> byteVector = Class.forName("org.objectweb.asm.ByteVector");
            length = MethodHandles.privateLookupIn(byteVector, MethodHandles.lookup())
                    .findVarHandle(byteVector, "length", int.class);
            code = MethodHandles.privateLookupIn(methodWriter, MethodHandles.lookup())
                    .findGetter(methodWriter, "code", byteVector);
        } catch (Throwable t) {
            code = null;
            length = null;
        }
        CODE_GETTER = code;
        LENGTH = length;
    }

    private final boolean dropFrames;

    private int size;

    public MethodBytecodeCounter(MethodVisitor delegate) {
        this(delegate, false);
    }

    /**
     * @param dropFrames discards stack map frames, so the delegate may be a writer without
     *                   {@code COMPUTE_FRAMES}. Frames are not part of the code length.
     */
    public MethodBytecodeCounter(MethodVisitor delegate, boolean dropFrames) {
        super(BytecodeGen.ASM_API_VERSION, delegate);
        this.dropFrames = dropFrames;
    }

    public int getSize() {
        if (CODE_GETTER == null) {
            return this.size;
        }
        try {
            return (int) LENGTH.get(CODE_GETTER.invoke(this.mv));
        } catch (Throwable t) {
            return this.size;
        }
    }

    @Override
    public void visitInsn(int opcode) {
        this.size += 1;
        super.visitInsn(opcode);
    }

    @Override
    public void visitIntInsn(int opcode, int operand) {
        this.size += opcode == Opcodes.SIPUSH ? 3 : 2;
        super.visitIntInsn(opcode, operand);
    }

    @Override
    public void visitVarInsn(int opcode, int varIndex) {
        if (varIndex < 4 && opcode != Opcodes.RET) {
            this.size += 1;
        } else if (varIndex < 256) {
            this.size += 2;
        } else {
            this.size += 4;
        }
        super.visitVarInsn(opcode, varIndex);
    }

    @Override
    public void visitTypeInsn(int opcode, String type) {
        this.size += 3;
        super.visitTypeInsn(opcode, type);
    }

    @Override
    public void visitFieldInsn(int opcode, String owner, String name, String descriptor) {
        this.size += 3;
        super.visitFieldInsn(opcode, owner, name, descriptor);
    }

    @Override
    public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
        this.size += opcode == Opcodes.INVOKEINTERFACE ? 5 : 3;
        super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
    }

    @Override
    public void visitInvokeDynamicInsn(String name, String descriptor, Handle bootstrapMethodHandle, Object... bootstrapMethodArguments) {
        this.size += 5;
        super.visitInvokeDynamicInsn(name, descriptor, bootstrapMethodHandle, bootstrapMethodArguments);
    }

    @Override
    public void visitJumpInsn(int opcode, Label label) {
        this.size += 3;
        super.visitJumpInsn(opcode, label);
    }

    @Override
    public void visitLabel(Label label) {
        super.visitLabel(label);
    }

    @Override
    public void visitFrame(int type, int numLocal, Object[] local, int numStack, Object[] stack) {
        if (!this.dropFrames) {
            super.visitFrame(type, numLocal, local, numStack, stack);
        }
    }

    @Override
    public void visitLdcInsn(Object value) {
        this.size += 3; // ldc_w/ldc2_w; plain ldc (2 B) is only used below constant pool index 256
        super.visitLdcInsn(value);
    }

    @Override
    public void visitIincInsn(int varIndex, int increment) {
        this.size += (varIndex > 255 || increment < -128 || increment > 127) ? 6 : 3;
        super.visitIincInsn(varIndex, increment);
    }

    @Override
    public void visitTableSwitchInsn(int min, int max, Label dflt, Label... labels) {
        this.size += (4 - this.size % 4) % 4 + 13 + 4 * (max - min + 1);
        super.visitTableSwitchInsn(min, max, dflt, labels);
    }

    @Override
    public void visitLookupSwitchInsn(Label dflt, int[] keys, Label[] labels) {
        this.size += (4 - this.size % 4) % 4 + 9 + 8 * keys.length;
        super.visitLookupSwitchInsn(dflt, keys, labels);
    }

    @Override
    public void visitMultiANewArrayInsn(String descriptor, int numDimensions) {
        this.size += 4;
        super.visitMultiANewArrayInsn(descriptor, numDimensions);
    }

}
