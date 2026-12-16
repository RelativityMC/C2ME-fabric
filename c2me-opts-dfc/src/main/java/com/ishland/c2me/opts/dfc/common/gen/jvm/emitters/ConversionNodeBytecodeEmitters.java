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

package com.ishland.c2me.opts.dfc.common.gen.jvm.emitters;

import com.ishland.c2me.opts.dfc.common.ast.AstNode;
import com.ishland.c2me.opts.dfc.common.ast.conversion.ToF32Node;
import com.ishland.c2me.opts.dfc.common.ast.conversion.ToF64Node;
import com.ishland.c2me.opts.dfc.common.gen.CodeGenRegistry;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeGen;
import com.ishland.c2me.opts.dfc.common.gen.jvm.PointwiseBytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.Value;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.InstructionAdapter;

public final class ConversionNodeBytecodeEmitters {

    private ConversionNodeBytecodeEmitters() {
    }

    public static final class ToF32Emitter implements PointwiseBytecodeEmitter<ToF32Node> {

        public static final ToF32Emitter INSTANCE = new ToF32Emitter();

        private ToF32Emitter() {
        }

        @Override
        public void emitBytecode(ToF32Node node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
            Type sourceType = BytecodeEmitter.toASMType(node.next.getReturnType());
            InstructionAdapter m = unit.instructionAdapter();
            unit.emitOperand(node.next);
            if (sourceType == Type.DOUBLE_TYPE) {
                m.cast(Type.DOUBLE_TYPE, Type.FLOAT_TYPE);
            } else if (sourceType != Type.FLOAT_TYPE) {
                throw new IllegalArgumentException("Unexpected return type " + node.next.getReturnType());
            }
            dst.store(m, Type.FLOAT_TYPE);
        }

    }

    public static final class ToF64Emitter implements PointwiseBytecodeEmitter<ToF64Node> {

        public static final ToF64Emitter INSTANCE = new ToF64Emitter();

        private ToF64Emitter() {
        }

        @Override
        public void emitBytecode(ToF64Node node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
            Type sourceType = BytecodeEmitter.toASMType(node.next.getReturnType());
            InstructionAdapter m = unit.instructionAdapter();
            unit.emitOperand(node.next);
            if (sourceType == Type.FLOAT_TYPE) {
                m.cast(Type.FLOAT_TYPE, Type.DOUBLE_TYPE);
            } else if (sourceType != Type.DOUBLE_TYPE) {
                throw new IllegalArgumentException("Unexpected return type " + node.next.getReturnType());
            }
            dst.store(m, Type.DOUBLE_TYPE);
        }

    }

    public static void register(CodeGenRegistry<BytecodeEmitter<? extends AstNode>> registry) {
        registry.registerExactMatch(ToF32Node.class, ToF32Emitter.INSTANCE);
        registry.registerExactMatch(ToF64Node.class, ToF64Emitter.INSTANCE);
    }

}
