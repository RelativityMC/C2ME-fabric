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
import com.ishland.c2me.opts.dfc.common.ast.unary.AbsNode;
import com.ishland.c2me.opts.dfc.common.ast.unary.AbstractUnaryNode;
import com.ishland.c2me.opts.dfc.common.ast.unary.CeilNode;
import com.ishland.c2me.opts.dfc.common.ast.unary.CosNode;
import com.ishland.c2me.opts.dfc.common.ast.unary.CubeNode;
import com.ishland.c2me.opts.dfc.common.ast.unary.FloorNode;
import com.ishland.c2me.opts.dfc.common.ast.unary.LogNode;
import com.ishland.c2me.opts.dfc.common.ast.unary.NegMulF32Node;
import com.ishland.c2me.opts.dfc.common.ast.unary.NegMulF64Node;
import com.ishland.c2me.opts.dfc.common.ast.unary.NegateNode;
import com.ishland.c2me.opts.dfc.common.ast.unary.RoundHalfUpNode;
import com.ishland.c2me.opts.dfc.common.ast.unary.RoundTowardsZeroNode;
import com.ishland.c2me.opts.dfc.common.ast.unary.SignumNode;
import com.ishland.c2me.opts.dfc.common.ast.unary.SinNode;
import com.ishland.c2me.opts.dfc.common.ast.unary.SqrtNode;
import com.ishland.c2me.opts.dfc.common.ast.unary.SquareNode;
import com.ishland.c2me.opts.dfc.common.ast.unary.SqueezeNode;
import com.ishland.c2me.opts.dfc.common.gen.CodeGenRegistry;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeGen;
import com.ishland.c2me.opts.dfc.common.gen.jvm.PointwiseBytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.Value;
import org.objectweb.asm.Label;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.InstructionAdapter;

public final class UnaryNodeBytecodeEmitters {

    private UnaryNodeBytecodeEmitters() {
    }

    private abstract static class AbstractUnaryEmitter<T extends AbstractUnaryNode> implements PointwiseBytecodeEmitter<T> {

        @Override
        public final void emitBytecode(T node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
            emitOperation(node, unit, BytecodeEmitter.toASMType(node.getReturnType()), dst);
        }

        protected abstract void emitOperation(T node, BytecodeGen.Unit unit, Type type, Value dst);

    }

    private static void emitMathUnary(BytecodeGen.Unit unit, Type type, Value dst, String name) {
        InstructionAdapter m = unit.instructionAdapter();
        if (type == Type.FLOAT_TYPE) {
            m.cast(Type.FLOAT_TYPE, Type.DOUBLE_TYPE);
        }
        m.invokestatic(
                Type.getInternalName(Math.class),
                name,
                Type.getMethodDescriptor(Type.DOUBLE_TYPE, Type.DOUBLE_TYPE),
                false
        );
        if (type == Type.FLOAT_TYPE) {
            m.cast(Type.DOUBLE_TYPE, Type.FLOAT_TYPE);
        }
        dst.store(m, type);
    }

    public static final class AbsEmitter extends AbstractUnaryEmitter<AbsNode> {

        public static final AbsEmitter INSTANCE = new AbsEmitter();

        private AbsEmitter() {
        }

        @Override
        protected void emitOperation(AbsNode node, BytecodeGen.Unit unit, Type type, Value dst) {
            InstructionAdapter m = unit.instructionAdapter();
            unit.emitOperand(node.operand);
            m.invokestatic(Type.getInternalName(Math.class), "abs", Type.getMethodDescriptor(type, type), false);
            dst.store(m, type);
        }

    }

    public static final class CeilEmitter extends AbstractUnaryEmitter<CeilNode> {

        public static final CeilEmitter INSTANCE = new CeilEmitter();

        private CeilEmitter() {
        }

        @Override
        protected void emitOperation(CeilNode node, BytecodeGen.Unit unit, Type type, Value dst) {
            unit.emitOperand(node.operand);
            emitMathUnary(unit, type, dst, "ceil");
        }

    }

    public static final class CosEmitter extends AbstractUnaryEmitter<CosNode> {

        public static final CosEmitter INSTANCE = new CosEmitter();

        private CosEmitter() {
        }

        @Override
        protected void emitOperation(CosNode node, BytecodeGen.Unit unit, Type type, Value dst) {
            unit.emitOperand(node.operand);
            emitMathUnary(unit, type, dst, "cos");
        }

    }

    public static final class CubeEmitter extends AbstractUnaryEmitter<CubeNode> {

        public static final CubeEmitter INSTANCE = new CubeEmitter();

        private CubeEmitter() {
        }

        @Override
        protected void emitOperation(CubeNode node, BytecodeGen.Unit unit, Type type, Value dst) {
            InstructionAdapter m = unit.instructionAdapter();
            unit.emitOperand(node.operand);
            if (type == Type.FLOAT_TYPE) {
                m.dup();
                m.dup();
            } else {
                m.dup2();
                m.dup2();
            }
            m.mul(type);
            m.mul(type);
            dst.store(m, type);
        }

    }

    public static final class FloorEmitter extends AbstractUnaryEmitter<FloorNode> {

        public static final FloorEmitter INSTANCE = new FloorEmitter();

        private FloorEmitter() {
        }

        @Override
        protected void emitOperation(FloorNode node, BytecodeGen.Unit unit, Type type, Value dst) {
            unit.emitOperand(node.operand);
            emitMathUnary(unit, type, dst, "floor");
        }

    }

    public static final class LogEmitter extends AbstractUnaryEmitter<LogNode> {

        public static final LogEmitter INSTANCE = new LogEmitter();

        private LogEmitter() {
        }

        @Override
        protected void emitOperation(LogNode node, BytecodeGen.Unit unit, Type type, Value dst) {
            unit.emitOperand(node.operand);
            emitMathUnary(unit, type, dst, "log");
        }

    }

    public static final class NegateEmitter extends AbstractUnaryEmitter<NegateNode> {

        public static final NegateEmitter INSTANCE = new NegateEmitter();

        private NegateEmitter() {
        }

        @Override
        protected void emitOperation(NegateNode node, BytecodeGen.Unit unit, Type type, Value dst) {
            InstructionAdapter m = unit.instructionAdapter();
            unit.emitOperand(node.operand);
            m.neg(type);
            dst.store(m, type);
        }

    }

    public static final class NegMulF32Emitter extends AbstractUnaryEmitter<NegMulF32Node> {

        public static final NegMulF32Emitter INSTANCE = new NegMulF32Emitter();

        private NegMulF32Emitter() {
        }

        @Override
        protected void emitOperation(NegMulF32Node node, BytecodeGen.Unit unit, Type type, Value dst) {
            InstructionAdapter m = unit.instructionAdapter();
            Value value = unit.emitValue(node.operand);
            Label keepValue = new Label();
            Label end = new Label();

            value.load(m, type);
            m.fconst(0.0F);
            m.cmpl(type);
            m.ifgt(keepValue);

            value.load(m, type);
            m.fconst(node.negMul);
            m.mul(type);
            dst.store(m, type);
            m.goTo(end);

            m.visitLabel(keepValue);
            value.load(m, type);
            dst.store(m, type);
            m.visitLabel(end);
        }

    }

    public static final class NegMulF64Emitter extends AbstractUnaryEmitter<NegMulF64Node> {

        public static final NegMulF64Emitter INSTANCE = new NegMulF64Emitter();

        private NegMulF64Emitter() {
        }

        @Override
        protected void emitOperation(NegMulF64Node node, BytecodeGen.Unit unit, Type type, Value dst) {
            InstructionAdapter m = unit.instructionAdapter();
            Value value = unit.emitValue(node.operand);
            Label keepValue = new Label();
            Label end = new Label();

            value.load(m, type);
            m.dconst(0.0D);
            m.cmpl(type);
            m.ifgt(keepValue);

            value.load(m, type);
            m.dconst(node.negMul);
            m.mul(type);
            dst.store(m, type);
            m.goTo(end);

            m.visitLabel(keepValue);
            value.load(m, type);
            dst.store(m, type);
            m.visitLabel(end);
        }

    }

    public static final class RoundHalfUpEmitter extends AbstractUnaryEmitter<RoundHalfUpNode> {

        public static final RoundHalfUpEmitter INSTANCE = new RoundHalfUpEmitter();

        private RoundHalfUpEmitter() {
        }

        @Override
        protected void emitOperation(RoundHalfUpNode node, BytecodeGen.Unit unit, Type type, Value dst) {
            InstructionAdapter m = unit.instructionAdapter();
            unit.emitOperand(node.operand);
            if (type == Type.FLOAT_TYPE) {
                m.invokestatic(
                        Type.getInternalName(Math.class),
                        "round",
                        Type.getMethodDescriptor(Type.INT_TYPE, Type.FLOAT_TYPE),
                        false
                );
                m.cast(Type.INT_TYPE, Type.FLOAT_TYPE);
            } else {
                m.invokestatic(
                        Type.getInternalName(Math.class),
                        "round",
                        Type.getMethodDescriptor(Type.LONG_TYPE, Type.DOUBLE_TYPE),
                        false
                );
                m.cast(Type.LONG_TYPE, Type.DOUBLE_TYPE);
            }
            dst.store(m, type);
        }

    }

    public static final class RoundTowardsZeroEmitter extends AbstractUnaryEmitter<RoundTowardsZeroNode> {

        public static final RoundTowardsZeroEmitter INSTANCE = new RoundTowardsZeroEmitter();

        private RoundTowardsZeroEmitter() {
        }

        @Override
        protected void emitOperation(RoundTowardsZeroNode node, BytecodeGen.Unit unit, Type type, Value dst) {
            InstructionAdapter m = unit.instructionAdapter();
            Value value = unit.emitValue(node.operand);
            Label roundUp = new Label();
            Label end = new Label();

            value.load(m, type);
            if (type == Type.FLOAT_TYPE) {
                m.fconst(0.0F);
            } else {
                m.dconst(0.0D);
            }
            m.cmpl(type);
            m.ifle(roundUp);

            value.load(m, type);
            emitMathUnary(unit, type, dst, "floor");
            m.goTo(end);

            m.visitLabel(roundUp);
            value.load(m, type);
            emitMathUnary(unit, type, dst, "ceil");
            m.visitLabel(end);
        }

    }

    public static final class SignumEmitter extends AbstractUnaryEmitter<SignumNode> {

        public static final SignumEmitter INSTANCE = new SignumEmitter();

        private SignumEmitter() {
        }

        @Override
        protected void emitOperation(SignumNode node, BytecodeGen.Unit unit, Type type, Value dst) {
            InstructionAdapter m = unit.instructionAdapter();
            unit.emitOperand(node.operand);
            m.invokestatic(Type.getInternalName(Math.class), "signum", Type.getMethodDescriptor(type, type), false);
            dst.store(m, type);
        }

    }

    public static final class SinEmitter extends AbstractUnaryEmitter<SinNode> {

        public static final SinEmitter INSTANCE = new SinEmitter();

        private SinEmitter() {
        }

        @Override
        protected void emitOperation(SinNode node, BytecodeGen.Unit unit, Type type, Value dst) {
            unit.emitOperand(node.operand);
            emitMathUnary(unit, type, dst, "sin");
        }

    }

    public static final class SqrtEmitter extends AbstractUnaryEmitter<SqrtNode> {

        public static final SqrtEmitter INSTANCE = new SqrtEmitter();

        private SqrtEmitter() {
        }

        @Override
        protected void emitOperation(SqrtNode node, BytecodeGen.Unit unit, Type type, Value dst) {
            unit.emitOperand(node.operand);
            emitMathUnary(unit, type, dst, "sqrt");
        }

    }

    public static final class SquareEmitter extends AbstractUnaryEmitter<SquareNode> {

        public static final SquareEmitter INSTANCE = new SquareEmitter();

        private SquareEmitter() {
        }

        @Override
        protected void emitOperation(SquareNode node, BytecodeGen.Unit unit, Type type, Value dst) {
            InstructionAdapter m = unit.instructionAdapter();
            unit.emitOperand(node.operand);
            if (type == Type.FLOAT_TYPE) {
                m.dup();
            } else {
                m.dup2();
            }
            m.mul(type);
            dst.store(m, type);
        }

    }

    public static final class SqueezeEmitter implements PointwiseBytecodeEmitter<SqueezeNode> {

        public static final SqueezeEmitter INSTANCE = new SqueezeEmitter();

        private SqueezeEmitter() {
        }

        @Override
        public void emitBytecode(SqueezeNode node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
            Type type = BytecodeEmitter.toASMType(node.getReturnType());
            Value value = unit.emitValue(node.operand);
            InstructionAdapter m = unit.instructionAdapter();

            int clamped = unit.allocateLocal("clamped", type);
            Label notLessThanMin = new Label();
            Label kept = new Label();
            Label clampedEnd = new Label();
            value.load(m, type);
            pushMinusOne(m, type);
            m.cmpg(type);
            m.ifge(notLessThanMin);
            pushMinusOne(m, type);
            m.goTo(clampedEnd);
            m.visitLabel(notLessThanMin);
            value.load(m, type);
            pushOne(m, type);
            m.cmpl(type);
            m.ifle(kept);
            pushOne(m, type);
            m.goTo(clampedEnd);
            m.visitLabel(kept);
            value.load(m, type);
            m.visitLabel(clampedEnd);
            m.store(clamped, type);

            m.load(clamped, type);
            if (type == Type.FLOAT_TYPE) {
                m.fconst(2.0F);
            } else {
                m.dconst(2.0D);
            }
            m.div(type);

            m.load(clamped, type);
            if (type == Type.FLOAT_TYPE) {
                m.dup();
                m.dup();
            } else {
                m.dup2();
                m.dup2();
            }
            m.mul(type);
            m.mul(type);
            if (type == Type.FLOAT_TYPE) {
                m.fconst(24.0F);
            } else {
                m.dconst(24.0D);
            }
            m.div(type);

            m.sub(type);
            dst.store(m, type);
        }

    }

    private static void pushMinusOne(InstructionAdapter m, Type type) {
        if (type == Type.FLOAT_TYPE) {
            m.fconst(-1.0F);
        } else {
            m.dconst(-1.0D);
        }
    }

    private static void pushOne(InstructionAdapter m, Type type) {
        if (type == Type.FLOAT_TYPE) {
            m.fconst(1.0F);
        } else {
            m.dconst(1.0D);
        }
    }

    public static void register(CodeGenRegistry<BytecodeEmitter<? extends AstNode>> registry) {
        registry.registerExactMatch(AbsNode.class, AbsEmitter.INSTANCE);
        registry.registerExactMatch(CeilNode.class, CeilEmitter.INSTANCE);
        registry.registerExactMatch(CosNode.class, CosEmitter.INSTANCE);
        registry.registerExactMatch(CubeNode.class, CubeEmitter.INSTANCE);
        registry.registerExactMatch(FloorNode.class, FloorEmitter.INSTANCE);
        registry.registerExactMatch(LogNode.class, LogEmitter.INSTANCE);
        registry.registerExactMatch(NegateNode.class, NegateEmitter.INSTANCE);
        registry.registerExactMatch(NegMulF32Node.class, NegMulF32Emitter.INSTANCE);
        registry.registerExactMatch(NegMulF64Node.class, NegMulF64Emitter.INSTANCE);
        registry.registerExactMatch(RoundHalfUpNode.class, RoundHalfUpEmitter.INSTANCE);
        registry.registerExactMatch(RoundTowardsZeroNode.class, RoundTowardsZeroEmitter.INSTANCE);
        registry.registerExactMatch(SignumNode.class, SignumEmitter.INSTANCE);
        registry.registerExactMatch(SinNode.class, SinEmitter.INSTANCE);
        registry.registerExactMatch(SqrtNode.class, SqrtEmitter.INSTANCE);
        registry.registerExactMatch(SquareNode.class, SquareEmitter.INSTANCE);
        registry.registerExactMatch(SqueezeNode.class, SqueezeEmitter.INSTANCE);
    }

}
