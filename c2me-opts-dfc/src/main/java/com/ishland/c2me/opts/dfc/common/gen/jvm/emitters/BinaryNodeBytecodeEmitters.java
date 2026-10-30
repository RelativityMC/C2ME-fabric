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
import com.ishland.c2me.opts.dfc.common.ast.binary.AddNode;
import com.ishland.c2me.opts.dfc.common.ast.binary.DivNode;
import com.ishland.c2me.opts.dfc.common.ast.binary.MaxNode;
import com.ishland.c2me.opts.dfc.common.ast.binary.MaxShortF32Node;
import com.ishland.c2me.opts.dfc.common.ast.binary.MaxShortF64Node;
import com.ishland.c2me.opts.dfc.common.ast.binary.MinNode;
import com.ishland.c2me.opts.dfc.common.ast.binary.MinShortF32Node;
import com.ishland.c2me.opts.dfc.common.ast.binary.MinShortF64Node;
import com.ishland.c2me.opts.dfc.common.ast.binary.MulNode;
import com.ishland.c2me.opts.dfc.common.ast.binary.PowNode;
import com.ishland.c2me.opts.dfc.common.ast.misc.ConstantNodeLike;
import com.ishland.c2me.opts.dfc.common.gen.CodeGenRegistry;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeGen;
import com.ishland.c2me.opts.dfc.common.gen.jvm.PointwiseBytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.Value;
import org.objectweb.asm.Label;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.InstructionAdapter;

public final class BinaryNodeBytecodeEmitters {

    private BinaryNodeBytecodeEmitters() {
    }

    public static final class AddEmitter implements PointwiseBytecodeEmitter<AddNode> {

        public static final AddEmitter INSTANCE = new AddEmitter();

        private AddEmitter() {
        }

        @Override
        public void emitBytecode(AddNode node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
            Type type = BytecodeEmitter.toASMType(node.getReturnType());
            InstructionAdapter m = unit.instructionAdapter();
            unit.emitOperand(node.left);
            unit.emitOperand(node.right);
            m.add(type);
            dst.store(m, type);
        }

    }

    public static final class DivEmitter implements PointwiseBytecodeEmitter<DivNode> {

        public static final DivEmitter INSTANCE = new DivEmitter();

        private DivEmitter() {
        }

        @Override
        public void emitBytecode(DivNode node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
            Type type = BytecodeEmitter.toASMType(node.getReturnType());
            InstructionAdapter m = unit.instructionAdapter();

            if (mode == BytecodeGen.UnitKind.MULTI || node.left instanceof ConstantNodeLike || node.right instanceof ConstantNodeLike) {
                unit.emitOperand(node.left);
                unit.emitOperand(node.right);
                m.div(type);
                dst.store(m, type);
                return;
            }

            Value left = unit.emitValue(node.left);
            Label nonzero = new Label();
            Label end = new Label();

            left.load(m, type);
            pushZero(m, type);
            m.cmpg(type);
            m.ifne(nonzero);

            pushZero(m, type);
            dst.store(m, type);
            m.goTo(end);

            m.visitLabel(nonzero);
            unit.pushScopeFrame();
            try {
                left.load(m, type);
                unit.emitOperand(node.right);
                m.div(type);
                dst.store(m, type);
            } finally {
                unit.popScopeFrame();
            }
            m.visitLabel(end);
        }

    }

    public static final class MaxEmitter implements PointwiseBytecodeEmitter<MaxNode> {

        public static final MaxEmitter INSTANCE = new MaxEmitter();

        private MaxEmitter() {
        }

        @Override
        public void emitBytecode(MaxNode node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
            Type type = BytecodeEmitter.toASMType(node.getReturnType());
            InstructionAdapter m = unit.instructionAdapter();

            if (mode == BytecodeGen.UnitKind.MULTI) {
                emitMaxFill(m, type, unit.emitValue(node.left), unit.emitValue(node.right), dst);
            } else {
                unit.emitOperand(node.left);
                unit.emitOperand(node.right);
                m.invokestatic(
                        Type.getInternalName(Math.class),
                        "max",
                        Type.getMethodDescriptor(type, type, type),
                        false
                );
                dst.store(m, type);
            }
        }

    }

    public static final class MaxShortF32Emitter implements PointwiseBytecodeEmitter<MaxShortF32Node> {

        public static final MaxShortF32Emitter INSTANCE = new MaxShortF32Emitter();

        private MaxShortF32Emitter() {
        }

        @Override
        public void emitBytecode(MaxShortF32Node node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
            InstructionAdapter m = unit.instructionAdapter();

            if (mode == BytecodeGen.UnitKind.MULTI) {
                emitMaxFill(m, Type.FLOAT_TYPE, unit.emitValue(node.left), unit.emitValue(node.right), dst);
                return;
            }

            Value left = unit.emitValue(node.left);
            Label compute = new Label();
            Label end = new Label();

            left.load(m, Type.FLOAT_TYPE);
            m.fconst(node.rightMax);
            m.cmpl(Type.FLOAT_TYPE);
            m.iflt(compute);

            left.load(m, Type.FLOAT_TYPE);
            dst.store(m, Type.FLOAT_TYPE);
            m.goTo(end);

            m.visitLabel(compute);
            unit.pushScopeFrame();
            try {
                left.load(m, Type.FLOAT_TYPE);
                unit.emitOperand(node.right);
                m.invokestatic(
                        Type.getInternalName(Math.class),
                        "max",
                        Type.getMethodDescriptor(Type.FLOAT_TYPE, Type.FLOAT_TYPE, Type.FLOAT_TYPE),
                        false
                );
                dst.store(m, Type.FLOAT_TYPE);
            } finally {
                unit.popScopeFrame();
            }
            m.visitLabel(end);
        }

    }

    public static final class MaxShortF64Emitter implements PointwiseBytecodeEmitter<MaxShortF64Node> {

        public static final MaxShortF64Emitter INSTANCE = new MaxShortF64Emitter();

        private MaxShortF64Emitter() {
        }

        @Override
        public void emitBytecode(MaxShortF64Node node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
            InstructionAdapter m = unit.instructionAdapter();

            if (mode == BytecodeGen.UnitKind.MULTI) {
                emitMaxFill(m, Type.DOUBLE_TYPE, unit.emitValue(node.left), unit.emitValue(node.right), dst);
                return;
            }

            Value left = unit.emitValue(node.left);
            Label compute = new Label();
            Label end = new Label();

            left.load(m, Type.DOUBLE_TYPE);
            m.dconst(node.rightMax);
            m.cmpl(Type.DOUBLE_TYPE);
            m.iflt(compute);

            left.load(m, Type.DOUBLE_TYPE);
            dst.store(m, Type.DOUBLE_TYPE);
            m.goTo(end);

            m.visitLabel(compute);
            unit.pushScopeFrame();
            try {
                left.load(m, Type.DOUBLE_TYPE);
                unit.emitOperand(node.right);
                m.invokestatic(
                        Type.getInternalName(Math.class),
                        "max",
                        Type.getMethodDescriptor(Type.DOUBLE_TYPE, Type.DOUBLE_TYPE, Type.DOUBLE_TYPE),
                        false
                );
                dst.store(m, Type.DOUBLE_TYPE);
            } finally {
                unit.popScopeFrame();
            }
            m.visitLabel(end);
        }

    }

    public static final class MinEmitter implements PointwiseBytecodeEmitter<MinNode> {

        public static final MinEmitter INSTANCE = new MinEmitter();

        private MinEmitter() {
        }

        @Override
        public void emitBytecode(MinNode node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
            Type type = BytecodeEmitter.toASMType(node.getReturnType());
            InstructionAdapter m = unit.instructionAdapter();

            if (mode == BytecodeGen.UnitKind.MULTI) {
                emitMinFill(m, type, unit.emitValue(node.left), unit.emitValue(node.right), dst);
            } else {
                unit.emitOperand(node.left);
                unit.emitOperand(node.right);
                m.invokestatic(
                        Type.getInternalName(Math.class),
                        "min",
                        Type.getMethodDescriptor(type, type, type),
                        false
                );
                dst.store(m, type);
            }
        }

    }

    public static final class MinShortF32Emitter implements PointwiseBytecodeEmitter<MinShortF32Node> {

        public static final MinShortF32Emitter INSTANCE = new MinShortF32Emitter();

        private MinShortF32Emitter() {
        }

        @Override
        public void emitBytecode(MinShortF32Node node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
            InstructionAdapter m = unit.instructionAdapter();

            if (mode == BytecodeGen.UnitKind.MULTI) {
                emitMinFill(m, Type.FLOAT_TYPE, unit.emitValue(node.left), unit.emitValue(node.right), dst);
                return;
            }

            Value left = unit.emitValue(node.left);
            Label compute = new Label();
            Label end = new Label();

            left.load(m, Type.FLOAT_TYPE);
            m.fconst(node.rightMin);
            m.cmpg(Type.FLOAT_TYPE);
            m.ifgt(compute);

            left.load(m, Type.FLOAT_TYPE);
            dst.store(m, Type.FLOAT_TYPE);
            m.goTo(end);

            m.visitLabel(compute);
            unit.pushScopeFrame();
            try {
                left.load(m, Type.FLOAT_TYPE);
                unit.emitOperand(node.right);
                m.invokestatic(
                        Type.getInternalName(Math.class),
                        "min",
                        Type.getMethodDescriptor(Type.FLOAT_TYPE, Type.FLOAT_TYPE, Type.FLOAT_TYPE),
                        false
                );
                dst.store(m, Type.FLOAT_TYPE);
            } finally {
                unit.popScopeFrame();
            }
            m.visitLabel(end);
        }

    }

    public static final class MinShortF64Emitter implements PointwiseBytecodeEmitter<MinShortF64Node> {

        public static final MinShortF64Emitter INSTANCE = new MinShortF64Emitter();

        private MinShortF64Emitter() {
        }

        @Override
        public void emitBytecode(MinShortF64Node node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
            InstructionAdapter m = unit.instructionAdapter();

            if (mode == BytecodeGen.UnitKind.MULTI) {
                emitMinFill(m, Type.DOUBLE_TYPE, unit.emitValue(node.left), unit.emitValue(node.right), dst);
                return;
            }

            Value left = unit.emitValue(node.left);
            Label compute = new Label();
            Label end = new Label();

            left.load(m, Type.DOUBLE_TYPE);
            m.dconst(node.rightMin);
            m.cmpg(Type.DOUBLE_TYPE);
            m.ifgt(compute);

            left.load(m, Type.DOUBLE_TYPE);
            dst.store(m, Type.DOUBLE_TYPE);
            m.goTo(end);

            m.visitLabel(compute);
            unit.pushScopeFrame();
            try {
                left.load(m, Type.DOUBLE_TYPE);
                unit.emitOperand(node.right);
                m.invokestatic(
                        Type.getInternalName(Math.class),
                        "min",
                        Type.getMethodDescriptor(Type.DOUBLE_TYPE, Type.DOUBLE_TYPE, Type.DOUBLE_TYPE),
                        false
                );
                dst.store(m, Type.DOUBLE_TYPE);
            } finally {
                unit.popScopeFrame();
            }
            m.visitLabel(end);
        }

    }

    public static final class MulEmitter implements PointwiseBytecodeEmitter<MulNode> {

        public static final MulEmitter INSTANCE = new MulEmitter();

        private MulEmitter() {
        }

        @Override
        public void emitBytecode(MulNode node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
            Type type = BytecodeEmitter.toASMType(node.getReturnType());
            InstructionAdapter m = unit.instructionAdapter();

            if (mode == BytecodeGen.UnitKind.MULTI || node.left instanceof ConstantNodeLike || node.right instanceof ConstantNodeLike) {
                unit.emitOperand(node.left);
                unit.emitOperand(node.right);
                m.mul(type);
                dst.store(m, type);
                return;
            }

            Value left = unit.emitValue(node.left);
            Label nonzero = new Label();
            Label end = new Label();

            left.load(m, type);
            pushZero(m, type);
            m.cmpg(type);
            m.ifne(nonzero);

            pushZero(m, type);
            dst.store(m, type);
            m.goTo(end);

            m.visitLabel(nonzero);
            unit.pushScopeFrame();
            try {
                left.load(m, type);
                unit.emitOperand(node.right);
                m.mul(type);
                dst.store(m, type);
            } finally {
                unit.popScopeFrame();
            }
            m.visitLabel(end);
        }

    }

    public static final class PowEmitter implements PointwiseBytecodeEmitter<PowNode> {

        public static final PowEmitter INSTANCE = new PowEmitter();

        private PowEmitter() {
        }

        @Override
        public void emitBytecode(PowNode node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
            Type type = BytecodeEmitter.toASMType(node.getReturnType());
            InstructionAdapter m = unit.instructionAdapter();

            unit.emitOperand(node.left);
            if (type == Type.FLOAT_TYPE) {
                m.cast(Type.FLOAT_TYPE, Type.DOUBLE_TYPE);
            }
            unit.emitOperand(node.right);
            if (type == Type.FLOAT_TYPE) {
                m.cast(Type.FLOAT_TYPE, Type.DOUBLE_TYPE);
            }
            m.invokestatic(
                    Type.getInternalName(Math.class),
                    "pow",
                    Type.getMethodDescriptor(Type.DOUBLE_TYPE, Type.DOUBLE_TYPE, Type.DOUBLE_TYPE),
                    false
            );
            if (type == Type.FLOAT_TYPE) {
                m.cast(Type.DOUBLE_TYPE, Type.FLOAT_TYPE);
            }
            dst.store(m, type);
        }

    }

    private static void emitMinFill(InstructionAdapter m, Type type, Value left, Value right, Value dst) {
        Label keepLeft = new Label();
        Label end = new Label();

        right.load(m, type);
        left.load(m, type);
        m.cmpg(type);
        m.ifge(keepLeft);

        right.load(m, type);
        dst.store(m, type);
        m.goTo(end);

        m.visitLabel(keepLeft);
        left.load(m, type);
        dst.store(m, type);
        m.visitLabel(end);
    }

    private static void emitMaxFill(InstructionAdapter m, Type type, Value left, Value right, Value dst) {
        Label keepLeft = new Label();
        Label end = new Label();

        right.load(m, type);
        left.load(m, type);
        m.cmpl(type);
        m.ifle(keepLeft);

        right.load(m, type);
        dst.store(m, type);
        m.goTo(end);

        m.visitLabel(keepLeft);
        left.load(m, type);
        dst.store(m, type);
        m.visitLabel(end);
    }

    private static void pushZero(InstructionAdapter m, Type type) {
        if (type == Type.FLOAT_TYPE) {
            m.fconst(0.0F);
        } else {
            m.dconst(0.0D);
        }
    }

    public static void register(CodeGenRegistry<BytecodeEmitter<? extends AstNode>> registry) {
        registry.registerExactMatch(AddNode.class, AddEmitter.INSTANCE);
        registry.registerExactMatch(DivNode.class, DivEmitter.INSTANCE);
        registry.registerExactMatch(MaxNode.class, MaxEmitter.INSTANCE);
        registry.registerExactMatch(MaxShortF32Node.class, MaxShortF32Emitter.INSTANCE);
        registry.registerExactMatch(MaxShortF64Node.class, MaxShortF64Emitter.INSTANCE);
        registry.registerExactMatch(MinNode.class, MinEmitter.INSTANCE);
        registry.registerExactMatch(MinShortF32Node.class, MinShortF32Emitter.INSTANCE);
        registry.registerExactMatch(MinShortF64Node.class, MinShortF64Emitter.INSTANCE);
        registry.registerExactMatch(MulNode.class, MulEmitter.INSTANCE);
        registry.registerExactMatch(PowNode.class, PowEmitter.INSTANCE);
    }

}
