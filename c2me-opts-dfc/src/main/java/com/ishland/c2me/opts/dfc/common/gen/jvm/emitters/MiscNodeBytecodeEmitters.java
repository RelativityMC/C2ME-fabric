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
import com.ishland.c2me.opts.dfc.common.ast.meta.Axis;
import com.ishland.c2me.opts.dfc.common.ast.meta.Tiling;
import com.ishland.c2me.opts.dfc.common.ast.misc.ClampF32Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.ConstantF32Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.ConstantF64Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.CoordinateF32Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.CoordinateF64Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.FindTopSurfaceNode;
import com.ishland.c2me.opts.dfc.common.ast.misc.GradientF32Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.GradientF64Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.IntervalSelectF32Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.IntervalSelectF64Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.LerpNode;
import com.ishland.c2me.opts.dfc.common.ast.misc.Multi2SingleNode;
import com.ishland.c2me.opts.dfc.common.ast.misc.RangeChoiceF32Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.RangeChoiceF64Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.RoundingDFNode;
import com.ishland.c2me.opts.dfc.common.gen.CodeGenRegistry;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeGen;
import com.ishland.c2me.opts.dfc.common.gen.jvm.InvocationShim;
import com.ishland.c2me.opts.dfc.common.gen.jvm.PointwiseBytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.Value;
import org.objectweb.asm.Label;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.InstructionAdapter;

public final class MiscNodeBytecodeEmitters {

    private static final String SHIM = Type.getInternalName(InvocationShim.class);

    private MiscNodeBytecodeEmitters() {
    }

    public static final class ConstantF32Emitter implements PointwiseBytecodeEmitter<ConstantF32Node> {

        public static final ConstantF32Emitter INSTANCE = new ConstantF32Emitter();

        private ConstantF32Emitter() {
        }

        @Override
        public void emitBytecode(ConstantF32Node node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
            InstructionAdapter m = unit.instructionAdapter();
            m.fconst(node.getValue());
            dst.store(m, Type.FLOAT_TYPE);
        }

    }

    public static final class ConstantF64Emitter implements PointwiseBytecodeEmitter<ConstantF64Node> {

        public static final ConstantF64Emitter INSTANCE = new ConstantF64Emitter();

        private ConstantF64Emitter() {
        }

        @Override
        public void emitBytecode(ConstantF64Node node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
            InstructionAdapter m = unit.instructionAdapter();
            m.dconst(node.getValue());
            dst.store(m, Type.DOUBLE_TYPE);
        }

    }

    public static final class ClampF32Emitter implements PointwiseBytecodeEmitter<ClampF32Node> {

        public static final ClampF32Emitter INSTANCE = new ClampF32Emitter();

        private ClampF32Emitter() {
        }

        @Override
        public void emitBytecode(ClampF32Node node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
            InstructionAdapter m = unit.instructionAdapter();
            unit.emitOperand(node.input);
            m.fconst(node.min);
            m.fconst(node.max);
            m.invokestatic(SHIM, "invokeMathHelperClamp", Type.getMethodDescriptor(Type.FLOAT_TYPE, Type.FLOAT_TYPE, Type.FLOAT_TYPE, Type.FLOAT_TYPE), false);
            dst.store(m, Type.FLOAT_TYPE);
        }

    }

    public static final class CoordinateF32Emitter implements PointwiseBytecodeEmitter<CoordinateF32Node> {

        public static final CoordinateF32Emitter INSTANCE = new CoordinateF32Emitter();

        private CoordinateF32Emitter() {
        }

        @Override
        public void emitBytecode(CoordinateF32Node node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
            InstructionAdapter m = unit.instructionAdapter();
            m.load(unit.coordinateLocal(node.axis), Type.INT_TYPE);
            m.cast(Type.INT_TYPE, Type.FLOAT_TYPE);
            dst.store(m, Type.FLOAT_TYPE);
        }

    }

    public static final class CoordinateF64Emitter implements PointwiseBytecodeEmitter<CoordinateF64Node> {

        public static final CoordinateF64Emitter INSTANCE = new CoordinateF64Emitter();

        private CoordinateF64Emitter() {
        }

        @Override
        public void emitBytecode(CoordinateF64Node node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
            InstructionAdapter m = unit.instructionAdapter();
            m.load(unit.coordinateLocal(node.axis), Type.INT_TYPE);
            m.cast(Type.INT_TYPE, Type.DOUBLE_TYPE);
            dst.store(m, Type.DOUBLE_TYPE);
        }

    }

    public static final class LerpEmitter implements PointwiseBytecodeEmitter<LerpNode> {

        public static final LerpEmitter INSTANCE = new LerpEmitter();

        private LerpEmitter() {
        }

        @Override
        public void emitBytecode(LerpNode node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
            Type type = BytecodeEmitter.toASMType(node.getReturnType());
            boolean f32 = type == Type.FLOAT_TYPE;
            InstructionAdapter m = unit.instructionAdapter();

            if (mode == BytecodeGen.UnitKind.MULTI) {
                Value alpha = unit.emitValue(node.delta);
                Value start = unit.emitValue(node.start);
                Value end = unit.emitValue(node.end);

                Label notZero = new Label();
                Label notOne = new Label();
                Label done = new Label();

                alpha.load(m, type);
                if (f32) {
                    m.fconst(0.0F);
                } else {
                    m.dconst(0.0D);
                }
                m.cmpl(type);
                m.ifne(notZero);
                start.load(m, type);
                dst.store(m, type);
                m.goTo(done);

                m.visitLabel(notZero);
                alpha.load(m, type);
                if (f32) {
                    m.fconst(1.0F);
                } else {
                    m.dconst(1.0D);
                }
                m.cmpl(type);
                m.ifne(notOne);
                end.load(m, type);
                dst.store(m, type);
                m.goTo(done);

                m.visitLabel(notOne);
                alpha.load(m, type);
                start.load(m, type);
                end.load(m, type);
                m.invokestatic(SHIM, "invokeMathHelperLerp", Type.getMethodDescriptor(type, type, type, type), false);
                dst.store(m, type);

                m.visitLabel(done);
                return;
            }

            Value alpha = unit.emitValue(node.delta);

            Label notZero = new Label();
            Label notOne = new Label();
            Label end = new Label();

            alpha.load(m, type);
            if (f32) {
                m.fconst(0.0F);
            } else {
                m.dconst(0.0D);
            }
            m.cmpl(type);
            m.ifne(notZero);

            unit.pushScopeFrame();
            try {
                unit.emitOperand(node.start);
                dst.store(m, type);
            } finally {
                unit.popScopeFrame();
            }
            m.goTo(end);

            m.visitLabel(notZero);
            alpha.load(m, type);
            if (f32) {
                m.fconst(1.0F);
            } else {
                m.dconst(1.0D);
            }
            m.cmpl(type);
            m.ifne(notOne);

            unit.pushScopeFrame();
            try {
                unit.emitOperand(node.end);
                dst.store(m, type);
            } finally {
                unit.popScopeFrame();
            }
            m.goTo(end);

            m.visitLabel(notOne);
            unit.pushScopeFrame();
            try {
                Value start = unit.emitValue(node.start);
                Value right = unit.emitValue(node.end);
                alpha.load(m, type);
                start.load(m, type);
                right.load(m, type);
                m.invokestatic(SHIM, "invokeMathHelperLerp", Type.getMethodDescriptor(type, type, type, type), false);
                dst.store(m, type);
            } finally {
                unit.popScopeFrame();
            }

            m.visitLabel(end);
        }

    }

    public static final class Multi2SingleEmitter implements PointwiseBytecodeEmitter<Multi2SingleNode> {

        public static final Multi2SingleEmitter INSTANCE = new Multi2SingleEmitter();

        private Multi2SingleEmitter() {
        }

        @Override
        public void emitBytecode(Multi2SingleNode node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
            unit.emitInto(node.next, dst);
        }

    }

    public static final class RangeChoiceF32Emitter implements PointwiseBytecodeEmitter<RangeChoiceF32Node> {

        public static final RangeChoiceF32Emitter INSTANCE = new RangeChoiceF32Emitter();

        private RangeChoiceF32Emitter() {
        }

        @Override
        public void emitBytecode(RangeChoiceF32Node node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
            InstructionAdapter m = unit.instructionAdapter();
//            if (mode == BytecodeGen.UnitKind.MULTI) {
//                unit.emitOperand(node.whenInRange);
//                unit.emitOperand(node.whenOutOfRange);
//
//                Value input = unit.emitValue(node.input);
//
//                Label notInRange = new Label();
//                Label end = new Label();
//
//                input.load(m, Type.FLOAT_TYPE);
//                m.fconst(node.minInclusive);
//                m.cmpl(Type.FLOAT_TYPE);
//                m.iflt(notInRange);
//
//                input.load(m, Type.FLOAT_TYPE);
//                m.fconst(node.maxExclusive);
//                m.cmpg(Type.FLOAT_TYPE);
//                m.ifge(notInRange);
//                m.pop();
//                m.goTo(end);
//
//                m.visitLabel(notInRange);
//                m.swap();
//                m.pop();
//
//                m.visitLabel(end);
//                dst.store(m, Type.FLOAT_TYPE);
//                return;
//            }

            Value input = unit.emitValue(node.input);

            Label outOfRange = new Label();
            Label end = new Label();

            input.load(m, Type.FLOAT_TYPE);
            m.fconst(node.minInclusive);
            m.cmpl(Type.FLOAT_TYPE);
            m.iflt(outOfRange);

            input.load(m, Type.FLOAT_TYPE);
            m.fconst(node.maxExclusive);
            m.cmpg(Type.FLOAT_TYPE);
            m.ifge(outOfRange);

            unit.pushScopeFrame();
            try {
                unit.emitOperand(node.whenInRange);
                dst.store(m, Type.FLOAT_TYPE);
            } finally {
                unit.popScopeFrame();
            }
            m.goTo(end);

            m.visitLabel(outOfRange);
            unit.pushScopeFrame();
            try {
                unit.emitOperand(node.whenOutOfRange);
                dst.store(m, Type.FLOAT_TYPE);
            } finally {
                unit.popScopeFrame();
            }

            m.visitLabel(end);
        }

    }

    public static final class RangeChoiceF64Emitter implements PointwiseBytecodeEmitter<RangeChoiceF64Node> {

        public static final RangeChoiceF64Emitter INSTANCE = new RangeChoiceF64Emitter();

        private RangeChoiceF64Emitter() {
        }

        @Override
        public void emitBytecode(RangeChoiceF64Node node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
            InstructionAdapter m = unit.instructionAdapter();
//            if (mode == BytecodeGen.UnitKind.MULTI) {
//                Value input = unit.emitValue(node.input);
//                Value whenInRange = unit.emitValue(node.whenInRange);
//                Value whenOutOfRange = unit.emitValue(node.whenOutOfRange);
//
//                Label notInRange = new Label();
//                Label end = new Label();
//
//                input.load(m, Type.DOUBLE_TYPE);
//                m.dconst(node.minInclusive);
//                m.cmpl(Type.DOUBLE_TYPE);
//                m.iflt(notInRange);
//
//                input.load(m, Type.DOUBLE_TYPE);
//                m.dconst(node.maxExclusive);
//                m.cmpg(Type.DOUBLE_TYPE);
//                m.ifge(notInRange);
//                whenInRange.load(m, Type.DOUBLE_TYPE);
//                m.goTo(end);
//
//                m.visitLabel(notInRange);
//                whenOutOfRange.load(m, Type.DOUBLE_TYPE);
//
//                m.visitLabel(end);
//                dst.store(m, Type.DOUBLE_TYPE);
//
//                return;
//            }

            Value input = unit.emitValue(node.input);

            Label outOfRange = new Label();
            Label end = new Label();

            input.load(m, Type.DOUBLE_TYPE);
            m.dconst(node.minInclusive);
            m.cmpl(Type.DOUBLE_TYPE);
            m.iflt(outOfRange);

            input.load(m, Type.DOUBLE_TYPE);
            m.dconst(node.maxExclusive);
            m.cmpg(Type.DOUBLE_TYPE);
            m.ifge(outOfRange);

            unit.pushScopeFrame();
            try {
                unit.emitOperand(node.whenInRange);
                dst.store(m, Type.DOUBLE_TYPE);
            } finally {
                unit.popScopeFrame();
            }
            m.goTo(end);

            m.visitLabel(outOfRange);
            unit.pushScopeFrame();
            try {
                unit.emitOperand(node.whenOutOfRange);
                dst.store(m, Type.DOUBLE_TYPE);
            } finally {
                unit.popScopeFrame();
            }

            m.visitLabel(end);
        }

    }

    public static final class IntervalSelectF32Emitter implements PointwiseBytecodeEmitter<IntervalSelectF32Node> {

        public static final IntervalSelectF32Emitter INSTANCE = new IntervalSelectF32Emitter();

        private IntervalSelectF32Emitter() {
        }

        @Override
        public void emitBytecode(IntervalSelectF32Node node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
            Value input = unit.emitValue(node.input);
            Label end = new Label();
            emitBucketSearch(unit, node.thresholds, node.functions, 0, node.functions.length - 1,
                    input, dst, Type.FLOAT_TYPE, end);
            unit.instructionAdapter().visitLabel(end);
        }

    }

    public static final class IntervalSelectF64Emitter implements PointwiseBytecodeEmitter<IntervalSelectF64Node> {

        public static final IntervalSelectF64Emitter INSTANCE = new IntervalSelectF64Emitter();

        private IntervalSelectF64Emitter() {
        }

        @Override
        public void emitBytecode(IntervalSelectF64Node node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
            Value input = unit.emitValue(node.input);
            Label end = new Label();
            emitBucketSearch(unit, node.thresholds, node.functions, 0, node.functions.length - 1,
                    input, dst, Type.DOUBLE_TYPE, end);
            unit.instructionAdapter().visitLabel(end);
        }

    }

    private static void emitBucketSearch(BytecodeGen.Unit unit, float[] thresholds, AstNode[] functions,
                                         int from, int to, Value input, Value dst, Type type, Label end) {
        InstructionAdapter m = unit.instructionAdapter();
        if (from == to) {
            unit.pushScopeFrame();
            try {
                unit.emitOperand(functions[from]);
                dst.store(m, type);
            } finally {
                unit.popScopeFrame();
            }
            m.goTo(end);
            return;
        }

        int mid = (from + to) >>> 1;
        Label ge = new Label();
        input.load(m, type);
        m.fconst(thresholds[mid]);
        m.cmpg(type);
        m.ifge(ge);
        emitBucketSearch(unit, thresholds, functions, from, mid, input, dst, type, end);
        m.visitLabel(ge);
        emitBucketSearch(unit, thresholds, functions, mid + 1, to, input, dst, type, end);
    }

    private static void emitBucketSearch(BytecodeGen.Unit unit, double[] thresholds, AstNode[] functions,
                                         int from, int to, Value input, Value dst, Type type, Label end) {
        InstructionAdapter m = unit.instructionAdapter();
        if (from == to) {
            unit.pushScopeFrame();
            try {
                unit.emitOperand(functions[from]);
                dst.store(m, type);
            } finally {
                unit.popScopeFrame();
            }
            m.goTo(end);
            return;
        }

        int mid = (from + to) >>> 1;
        Label ge = new Label();
        input.load(m, type);
        m.dconst(thresholds[mid]);
        m.cmpg(type);
        m.ifge(ge);
        emitBucketSearch(unit, thresholds, functions, from, mid, input, dst, type, end);
        m.visitLabel(ge);
        emitBucketSearch(unit, thresholds, functions, mid + 1, to, input, dst, type, end);
    }

    public static final class GradientF32Emitter implements PointwiseBytecodeEmitter<GradientF32Node> {

        public static final GradientF32Emitter INSTANCE = new GradientF32Emitter();

        private GradientF32Emitter() {
        }

        @Override
        public void emitBytecode(GradientF32Node node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
            InstructionAdapter m = unit.instructionAdapter();
            int fromCoord = node.fromCoord.getValue(unit.context().compileContext());
            int toCoord = node.toCoord.getValue(unit.context().compileContext());
            if (fromCoord == toCoord) {
                toCoord = fromCoord + 1;
            }
            float coordinateFactor = (node.toValue - node.fromValue) / (toCoord - fromCoord);
            emitGradient(unit, m, node.axis, node.tiling, fromCoord, toCoord, node.fromValue,
                    coordinateFactor, Type.FLOAT_TYPE, dst);
        }

    }

    public static final class GradientF64Emitter implements PointwiseBytecodeEmitter<GradientF64Node> {

        public static final GradientF64Emitter INSTANCE = new GradientF64Emitter();

        private GradientF64Emitter() {
        }

        @Override
        public void emitBytecode(GradientF64Node node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
            InstructionAdapter m = unit.instructionAdapter();
            double coordinateFactor = (node.toValue - node.fromValue) / (node.toCoord - node.fromCoord);
            emitGradient(unit, m, node.axis, node.tiling, node.fromCoord, node.toCoord, node.fromValue,
                    coordinateFactor, Type.DOUBLE_TYPE, dst);
        }

    }

    private static void emitGradient(BytecodeGen.Unit unit, InstructionAdapter m, Axis axis, Tiling tiling,
                                     int fromCoord, int toCoord, double fromValue,
                                     double factor, Type type, Value dst) {
        int coord = unit.coordinateLocal(axis);

        int coordinateRange = toCoord - fromCoord;

        switch (tiling) {
            case CLAMP_TO_EDGE -> {
                int minCoordinate = Math.min(fromCoord, toCoord);
                int maxCoordinate = Math.max(fromCoord, toCoord);
                m.load(coord, Type.INT_TYPE);
                m.iconst(minCoordinate);
                m.invokestatic(Type.getInternalName(Math.class), "max", Type.getMethodDescriptor(Type.INT_TYPE, Type.INT_TYPE, Type.INT_TYPE), false);
                m.iconst(maxCoordinate);
                m.invokestatic(Type.getInternalName(Math.class), "min", Type.getMethodDescriptor(Type.INT_TYPE, Type.INT_TYPE, Type.INT_TYPE), false);
                m.iconst(fromCoord);
                m.sub(Type.INT_TYPE);
            }
            case REPEAT -> {
                m.load(coord, Type.INT_TYPE);
                m.iconst(fromCoord);
                m.sub(Type.INT_TYPE);
                m.iconst(coordinateRange);
                m.invokestatic(Type.getInternalName(Math.class), "floorMod", Type.getMethodDescriptor(Type.INT_TYPE, Type.INT_TYPE, Type.INT_TYPE), false);
            }
            case MIRRORED_REPEAT -> {
                int tileIndex = unit.allocateLocal("tileIndex", Type.INT_TYPE);
                int localCoord = unit.allocateLocal("localCoord", Type.INT_TYPE);
                Label mirrored = new Label();
                Label mapped = new Label();

                m.load(coord, Type.INT_TYPE);
                m.iconst(fromCoord);
                m.sub(Type.INT_TYPE);
                m.iconst(coordinateRange);
                m.invokestatic(Type.getInternalName(Math.class), "floorDiv", Type.getMethodDescriptor(Type.INT_TYPE, Type.INT_TYPE, Type.INT_TYPE), false);
                m.store(tileIndex, Type.INT_TYPE);

                m.load(coord, Type.INT_TYPE);
                m.iconst(fromCoord);
                m.sub(Type.INT_TYPE);
                m.load(tileIndex, Type.INT_TYPE);
                m.iconst(coordinateRange);
                m.mul(Type.INT_TYPE);
                m.sub(Type.INT_TYPE);
                m.store(localCoord, Type.INT_TYPE);

                m.load(tileIndex, Type.INT_TYPE);
                m.iconst(1);
                m.and(Type.INT_TYPE);
                m.ifne(mirrored);

                m.load(localCoord, Type.INT_TYPE);
                m.goTo(mapped);

                m.visitLabel(mirrored);
                m.iconst(coordinateRange);
                m.load(localCoord, Type.INT_TYPE);
                m.sub(Type.INT_TYPE);

                m.visitLabel(mapped);
            }
        }

        m.cast(Type.INT_TYPE, type);
        if (type == Type.FLOAT_TYPE) {
            m.fconst((float) factor);
        } else {
            m.dconst(factor);
        }
        m.mul(type);
        if (type == Type.FLOAT_TYPE) {
            m.fconst((float) fromValue);
        } else {
            m.dconst(fromValue);
        }
        m.add(type);
        dst.store(m, type);
    }

    public static final class RoundingDFEmitter implements PointwiseBytecodeEmitter<RoundingDFNode> {

        public static final RoundingDFEmitter INSTANCE = new RoundingDFEmitter();

        private RoundingDFEmitter() {
        }

        @Override
        public void emitBytecode(RoundingDFNode node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
            Type type = BytecodeEmitter.toASMType(node.getReturnType());
            boolean f32 = type == Type.FLOAT_TYPE;
            InstructionAdapter m = unit.instructionAdapter();

            Value input = unit.emitValue(node.input);
            Value multiple = unit.emitValue(node.multiple);

            Label nonZero = new Label();
            Label end = new Label();

            multiple.load(m, type);
            if (f32) {
                m.fconst(0.0F);
            } else {
                m.dconst(0.0D);
            }
            m.cmpl(type);
            m.ifne(nonZero);

            input.load(m, type);
            dst.store(m, type);
            m.goTo(end);

            m.visitLabel(nonZero);
            input.load(m, type);
            multiple.load(m, type);
            m.div(type);
            emitRound(m, node.operation, type);
            multiple.load(m, type);
            m.mul(type);
            dst.store(m, type);

            m.visitLabel(end);
        }

    }

    private static void emitRound(InstructionAdapter m, RoundingDFNode.RoundingUnaryOperation operation, Type type) {
        boolean f32 = type == Type.FLOAT_TYPE;
        switch (operation) {
            case FLOOR -> emitDoubleMath(m, type, "floor");
            case CEIL -> emitDoubleMath(m, type, "ceil");
            case ROUND_HALF_UP -> {
                if (f32) {
                    m.invokestatic(Type.getInternalName(Math.class), "round", Type.getMethodDescriptor(Type.INT_TYPE, Type.FLOAT_TYPE), false);
                    m.cast(Type.INT_TYPE, Type.FLOAT_TYPE);
                } else {
                    m.invokestatic(Type.getInternalName(Math.class), "round", Type.getMethodDescriptor(Type.LONG_TYPE, Type.DOUBLE_TYPE), false);
                    m.cast(Type.LONG_TYPE, Type.DOUBLE_TYPE);
                }
            }
            case ROUND_TOWARDS_ZERO -> {
                Label roundUp = new Label();
                Label end = new Label();
                if (f32) {
                    m.dup();
                    m.fconst(0.0F);
                    m.cmpl(Type.FLOAT_TYPE);
                    m.ifle(roundUp);
                } else {
                    m.dup2();
                    m.dconst(0.0D);
                    m.cmpl(Type.DOUBLE_TYPE);
                    m.ifle(roundUp);
                }
                emitDoubleMath(m, type, "floor");
                m.goTo(end);
                m.visitLabel(roundUp);
                emitDoubleMath(m, type, "ceil");
                m.visitLabel(end);
            }
        }
    }

    private static void emitDoubleMath(InstructionAdapter m, Type type, String name) {
        if (type == Type.FLOAT_TYPE) {
            m.cast(Type.FLOAT_TYPE, Type.DOUBLE_TYPE);
        }
        m.invokestatic(Type.getInternalName(Math.class), name, Type.getMethodDescriptor(Type.DOUBLE_TYPE, Type.DOUBLE_TYPE), false);
        if (type == Type.FLOAT_TYPE) {
            m.cast(Type.DOUBLE_TYPE, Type.FLOAT_TYPE);
        }
    }

    public static final class FindTopSurfaceEmitter implements PointwiseBytecodeEmitter<FindTopSurfaceNode> {

        public static final FindTopSurfaceEmitter INSTANCE = new FindTopSurfaceEmitter();

        private FindTopSurfaceEmitter() {
        }

        @Override
        public void emitBytecode(FindTopSurfaceNode node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
            if (node.getReturnType() != AstNode.ReturnType.F32) {
                throw new IllegalArgumentException("FindTopSurfaceNode is only supported with F32 operands");
            }
            Type type = BytecodeEmitter.toASMType(node.getReturnType());
            InstructionAdapter m = unit.instructionAdapter();

            BytecodeGen.Unit density = unit.context().unit(node.density, BytecodeGen.UnitKind.SINGLE);
            Value upperBound = unit.emitValue(node.upperBound);
            Value lowerBound = unit.emitValue(node.lowerBound);

            int lowerBoundInt = unit.allocateLocal("lowerBound", Type.INT_TYPE);
            lowerBound.load(m, type);
            m.cast(type, Type.INT_TYPE);
            m.store(lowerBoundInt, Type.INT_TYPE);

            int y = unit.allocateLocal("topY", Type.INT_TYPE);
            upperBound.load(m, type);
            if (type == Type.FLOAT_TYPE) {
                m.fconst(node.cellHeight);
            } else {
                m.dconst(node.cellHeight);
            }
            m.div(type);
            m.invokestatic(SHIM, "invokeFloor", Type.getMethodDescriptor(Type.INT_TYPE, type), false);
            m.iconst(node.cellHeight);
            m.mul(Type.INT_TYPE);
            m.store(y, Type.INT_TYPE);

            Label loopStart = new Label();
            Label loopEnd = new Label();
            Label found = new Label();
            Label end = new Label();

            m.visitLabel(loopStart);
            m.load(y, Type.INT_TYPE);
            m.load(lowerBoundInt, Type.INT_TYPE);
            m.ificmple(loopEnd);

            unit.callSingle(density, unit.coordinateLocal(Axis.X), y, unit.coordinateLocal(Axis.Z));
            m.fconst(0.0F);
            m.cmpl(Type.FLOAT_TYPE);
            m.ifgt(found);

            m.load(y, Type.INT_TYPE);
            m.iconst(node.cellHeight);
            m.sub(Type.INT_TYPE);
            m.store(y, Type.INT_TYPE);
            m.goTo(loopStart);

            m.visitLabel(found);
            m.load(y, Type.INT_TYPE);
            m.cast(Type.INT_TYPE, type);
            dst.store(m, type);
            m.goTo(end);

            m.visitLabel(loopEnd);
            m.load(lowerBoundInt, Type.INT_TYPE);
            m.cast(Type.INT_TYPE, type);
            dst.store(m, type);

            m.visitLabel(end);
        }

    }

    public static void register(CodeGenRegistry<BytecodeEmitter<? extends AstNode>> registry) {
        registry.registerExactMatch(ClampF32Node.class, ClampF32Emitter.INSTANCE);
        registry.registerExactMatch(ConstantF32Node.class, ConstantF32Emitter.INSTANCE);
        registry.registerExactMatch(ConstantF64Node.class, ConstantF64Emitter.INSTANCE);
        registry.registerExactMatch(CoordinateF32Node.class, CoordinateF32Emitter.INSTANCE);
        registry.registerExactMatch(CoordinateF64Node.class, CoordinateF64Emitter.INSTANCE);
        registry.registerExactMatch(LerpNode.class, LerpEmitter.INSTANCE);
        registry.registerExactMatch(Multi2SingleNode.class, Multi2SingleEmitter.INSTANCE);
        registry.registerExactMatch(RangeChoiceF32Node.class, RangeChoiceF32Emitter.INSTANCE);
        registry.registerExactMatch(RangeChoiceF64Node.class, RangeChoiceF64Emitter.INSTANCE);
        registry.registerExactMatch(IntervalSelectF32Node.class, IntervalSelectF32Emitter.INSTANCE);
        registry.registerExactMatch(IntervalSelectF64Node.class, IntervalSelectF64Emitter.INSTANCE);
        registry.registerExactMatch(GradientF32Node.class, GradientF32Emitter.INSTANCE);
        registry.registerExactMatch(GradientF64Node.class, GradientF64Emitter.INSTANCE);
        registry.registerExactMatch(RoundingDFNode.class, RoundingDFEmitter.INSTANCE);
        registry.registerExactMatch(FindTopSurfaceNode.class, FindTopSurfaceEmitter.INSTANCE);
    }

}
