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
import com.ishland.c2me.opts.dfc.common.ast.integration.lithostitched.misc.MixNode;
import com.ishland.c2me.opts.dfc.common.ast.integration.lithostitched.misc.SelectF64Node;
import com.ishland.c2me.opts.dfc.common.gen.CodeGenRegistry;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeGen;
import com.ishland.c2me.opts.dfc.common.gen.jvm.PointwiseBytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.Value;
import org.objectweb.asm.Label;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.InstructionAdapter;

public final class LithostitchedNodeBytecodeEmitters {

    private LithostitchedNodeBytecodeEmitters() {
    }

    public static final class MixEmitter implements PointwiseBytecodeEmitter<MixNode> {

        public static final MixEmitter INSTANCE = new MixEmitter();

        private MixEmitter() {
        }

        @Override
        public void emitBytecode(MixNode node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
            Type type = BytecodeEmitter.toASMType(node.getReturnType());
            boolean f32 = type == Type.FLOAT_TYPE;
            InstructionAdapter m = unit.instructionAdapter();
            Value input = unit.emitValue(node.input);

            Label aboveZero = new Label();
            Label blend = new Label();
            Label end = new Label();

            input.load(m, type);
            if (f32) {
                m.fconst(0.0F);
            } else {
                m.dconst(0.0D);
            }
            m.cmpg(type);
            m.ifgt(aboveZero);

            unit.pushScopeFrame();
            try {
                unit.emitOperand(node.argument1);
                dst.store(m, type);
            } finally {
                unit.popScopeFrame();
            }
            m.goTo(end);

            m.visitLabel(aboveZero);
            input.load(m, type);
            if (f32) {
                m.fconst(1.0F);
            } else {
                m.dconst(1.0D);
            }
            m.cmpl(type);
            m.iflt(blend);

            unit.pushScopeFrame();
            try {
                unit.emitOperand(node.argument2);
                dst.store(m, type);
            } finally {
                unit.popScopeFrame();
            }
            m.goTo(end);

            m.visitLabel(blend);
            unit.pushScopeFrame();
            try {
                Value argument1 = unit.emitValue(node.argument1);
                Value argument2 = unit.emitValue(node.argument2);

                argument1.load(m, type);
                if (f32) {
                    m.fconst(1.0F);
                } else {
                    m.dconst(1.0D);
                }
                input.load(m, type);
                m.sub(type);
                m.mul(type);

                argument2.load(m, type);
                input.load(m, type);
                m.mul(type);

                m.add(type);
                dst.store(m, type);
            } finally {
                unit.popScopeFrame();
            }

            m.visitLabel(end);
        }

    }

    public static final class SelectF64Emitter implements PointwiseBytecodeEmitter<SelectF64Node> {

        public static final SelectF64Emitter INSTANCE = new SelectF64Emitter();

        private SelectF64Emitter() {
        }

        @Override
        public void emitBytecode(SelectF64Node node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
            InstructionAdapter m = unit.instructionAdapter();
            Value input = unit.emitValue(node.input);
            Label end = new Label();

            for (int i = 0; i < node.functions.length; i++) {
                Label next = new Label();

                input.load(m, Type.DOUBLE_TYPE);
                m.dconst(node.mins[i]);
                m.cmpl(Type.DOUBLE_TYPE);
                m.iflt(next);

                input.load(m, Type.DOUBLE_TYPE);
                m.dconst(node.maxs[i]);
                m.cmpg(Type.DOUBLE_TYPE);
                m.ifgt(next);

                unit.pushScopeFrame();
                try {
                    unit.emitOperand(node.functions[i]);
                    dst.store(m, Type.DOUBLE_TYPE);
                } finally {
                    unit.popScopeFrame();
                }
                m.goTo(end);

                m.visitLabel(next);
            }

            unit.pushScopeFrame();
            try {
                unit.emitOperand(node.fallback);
                dst.store(m, Type.DOUBLE_TYPE);
            } finally {
                unit.popScopeFrame();
            }

            m.visitLabel(end);
        }

    }

    public static void register(CodeGenRegistry<BytecodeEmitter<? extends AstNode>> registry) {
        registry.registerExactMatch(MixNode.class, MixEmitter.INSTANCE);
        registry.registerExactMatch(SelectF64Node.class, SelectF64Emitter.INSTANCE);
    }

}
