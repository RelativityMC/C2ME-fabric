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
import com.ishland.c2me.opts.dfc.common.ast.misc.ConstantF32Node;
import com.ishland.c2me.opts.dfc.common.ast.spline.SplineNormalNode;
import com.ishland.c2me.opts.dfc.common.gen.CodeGenRegistry;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BoundaryBytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeGen;
import com.ishland.c2me.opts.dfc.common.gen.jvm.Value;
import com.ishland.c2me.opts.dfc.common.gen.jvm.InvocationShim;
import com.ishland.c2me.opts.dfc.common.gen.jvm.support.SplineSupport;
import org.objectweb.asm.Label;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.InstructionAdapter;

public final class SplineNodeBytecodeEmitters {

    private static final String SHIM = Type.getInternalName(InvocationShim.class);
    private static final String SPLINE = Type.getInternalName(SplineSupport.class);
    private static final String FIND_RANGE = Type.getMethodDescriptor(
            Type.INT_TYPE, Type.getType(float[].class), Type.FLOAT_TYPE
    );
    private static final String LERP = Type.getMethodDescriptor(
            Type.FLOAT_TYPE, Type.FLOAT_TYPE, Type.FLOAT_TYPE, Type.FLOAT_TYPE
    );

    private SplineNodeBytecodeEmitters() {
    }

    public static final class SplineNormalEmitter implements BoundaryBytecodeEmitter<SplineNormalNode> {

        public static final SplineNormalEmitter INSTANCE = new SplineNormalEmitter();

        private SplineNormalEmitter() {
        }

        @Override
        public void emitMulti(SplineNormalNode node, BytecodeGen.Unit unit) {
            unit.prepareMultiBoundariesEagerly(node.locationFunction);
            for (AstNode value : node.values) {
                unit.prepareMultiBoundariesLazily(value);
            }
            unit.emitMultiRegionLoopWithCleanup((regionUnit, blockX, blockY, blockZ, index) -> {
                regionUnit.emitMultiOutputSetPrologue(index);
                emitSingleBody(node, regionUnit, new Value.Stack());
                regionUnit.emitMultiOutputSetEpilogue();
            });
        }

        @Override
        public void emitSingle(SplineNormalNode node, BytecodeGen.Unit unit, Value dst) {
            emitSingleBody(node, unit, dst);
        }

        private void emitSingleBody(SplineNormalNode node, BytecodeGen.Unit unit, Value dst) {
            if (node.getReturnType() != AstNode.ReturnType.F32 || node.locationFunction.getReturnType() != AstNode.ReturnType.F32) {
                throw new IllegalArgumentException("SplineNormalNode is only supported with F32 operands");
            }

            InstructionAdapter m = unit.instructionAdapter();
            Value point = unit.emitValue(node.locationFunction);
            int lastIndex = node.values.length - 1;

            if (node.values.length == 1) {
                emitOutsideRange(unit, m, node, point, node.values[0], 0, dst);
                return;
            }

            int k = unit.allocateLocal("k", Type.FLOAT_TYPE);
            int n = unit.allocateLocal("n", Type.FLOAT_TYPE);
            int o = unit.allocateLocal("o", Type.FLOAT_TYPE);
            int onDist = unit.allocateLocal("onDist", Type.FLOAT_TYPE);
            int p = unit.allocateLocal("p", Type.FLOAT_TYPE);
            int q = unit.allocateLocal("q", Type.FLOAT_TYPE);
            Label inRange = new Label();
            Label end = new Label();

            if (node.values.length == 2) {
                Label inRangeBody = new Label();
                Label notBelowRange = new Label();

                point.load(m, Type.FLOAT_TYPE);
                m.fconst(node.locations[0]);
                m.cmpg(Type.FLOAT_TYPE);
                m.ifge(notBelowRange);
                emitOutsideRange(unit, m, node, point, node.values[0], 0, dst);
                m.goTo(end);

                m.visitLabel(notBelowRange);
                point.load(m, Type.FLOAT_TYPE);
                m.fconst(node.locations[1]);
                m.cmpg(Type.FLOAT_TYPE);
                m.iflt(inRangeBody);
                emitOutsideRange(unit, m, node, point, node.values[lastIndex], lastIndex, dst);
                m.goTo(end);

                m.visitLabel(inRangeBody);
                emitRange(unit, m, node, point, 0, dst, inRange, end, k, n, o, onDist, p, q);
            } else {
                String locationsField = unit.context().newStaticField(node.locations);
                int range = unit.allocateLocal("rangeForLocation", Type.INT_TYPE);

                unit.getStaticField(locationsField, float[].class);
                point.load(m, Type.FLOAT_TYPE);
                m.invokestatic(SPLINE, "findRangeForLocation", FIND_RANGE, false);
                m.store(range, Type.INT_TYPE);

                Label notBelowRange = new Label();
                Label notAboveRange = new Label();

                m.load(range, Type.INT_TYPE);
                m.ifge(notBelowRange);
                emitOutsideRange(unit, m, node, point, node.values[0], 0, dst);
                m.goTo(end);

                m.visitLabel(notBelowRange);
                m.load(range, Type.INT_TYPE);
                m.iconst(lastIndex);
                m.ificmpne(notAboveRange);
                emitOutsideRange(unit, m, node, point, node.values[lastIndex], lastIndex, dst);
                m.goTo(end);

                m.visitLabel(notAboveRange);

                if (allConstantValues(node)) {
                    emitConstantRangeBody(unit, m, node, point, range, locationsField, k, n, o, onDist, p, q, inRange);
                } else {
                    Label[] caseLabels = new Label[node.values.length - 1];
                    for (int i = 0; i < caseLabels.length; i++) {
                        caseLabels[i] = new Label();
                    }
                    Label defaultLabel = new Label();
                    Label postprocess = new Label();

                    m.load(range, Type.INT_TYPE);
                    m.tableswitch(0, caseLabels.length - 1, defaultLabel, caseLabels);

                    for (int i = 0; i < caseLabels.length; i++) {
                        m.visitLabel(caseLabels[i]);
                        if (isConstantRange(node, i)) {
                            m.fconst(((ConstantF32Node) node.values[i]).getValue());
                            dst.store(m, Type.FLOAT_TYPE);
                            m.goTo(end);
                        } else {
                            emitRangeValues(unit, m, node, i, n, o, onDist);
                            m.goTo(postprocess);
                        }
                    }

                    m.visitLabel(defaultLabel);
                    m.anew(Type.getType(AssertionError.class));
                    m.dup();
                    m.aconst("spline range out of bounds");
                    m.invokespecial(Type.getInternalName(AssertionError.class), "<init>", Type.getMethodDescriptor(Type.VOID_TYPE, Type.getType(Object.class)), false);
                    m.athrow();

                    m.visitLabel(postprocess);

                    int loc0 = unit.allocateLocal("loc0", Type.FLOAT_TYPE);
                    int locDist = unit.allocateLocal("locDist", Type.FLOAT_TYPE);

                    loadStaticFloat(unit, m, locationsField, range, 0);
                    m.store(loc0, Type.FLOAT_TYPE);
                    loadStaticFloat(unit, m, locationsField, range, 1);
                    m.load(loc0, Type.FLOAT_TYPE);
                    m.sub(Type.FLOAT_TYPE);
                    m.store(locDist, Type.FLOAT_TYPE);

                    point.load(m, Type.FLOAT_TYPE);
                    m.load(loc0, Type.FLOAT_TYPE);
                    m.sub(Type.FLOAT_TYPE);
                    m.load(locDist, Type.FLOAT_TYPE);
                    m.div(Type.FLOAT_TYPE);
                    m.store(k, Type.FLOAT_TYPE);

                    if (allZeroDerivatives(node)) {
                        m.load(onDist, Type.FLOAT_TYPE);
                        m.neg(Type.FLOAT_TYPE);
                        m.store(p, Type.FLOAT_TYPE);
                        m.load(onDist, Type.FLOAT_TYPE);
                        m.store(q, Type.FLOAT_TYPE);
                    } else {
                        String derivativesField = unit.context().newStaticField(node.derivatives);

                        loadStaticFloat(unit, m, derivativesField, range, 0);
                        m.load(locDist, Type.FLOAT_TYPE);
                        m.mul(Type.FLOAT_TYPE);
                        m.load(onDist, Type.FLOAT_TYPE);
                        m.sub(Type.FLOAT_TYPE);
                        m.store(p, Type.FLOAT_TYPE);

                        loadStaticFloat(unit, m, derivativesField, range, 1);
                        m.neg(Type.FLOAT_TYPE);
                        m.load(locDist, Type.FLOAT_TYPE);
                        m.mul(Type.FLOAT_TYPE);
                        m.load(onDist, Type.FLOAT_TYPE);
                        m.add(Type.FLOAT_TYPE);
                        m.store(q, Type.FLOAT_TYPE);
                    }

                    m.goTo(inRange);
                }
            }

            m.visitLabel(inRange);

            m.load(k, Type.FLOAT_TYPE);
            m.load(n, Type.FLOAT_TYPE);
            m.load(o, Type.FLOAT_TYPE);
            m.invokestatic(SHIM, "invokeMathHelperLerp", LERP, false);

            m.load(k, Type.FLOAT_TYPE);
            m.fconst(1.0F);
            m.load(k, Type.FLOAT_TYPE);
            m.sub(Type.FLOAT_TYPE);
            m.mul(Type.FLOAT_TYPE);

            m.load(k, Type.FLOAT_TYPE);
            m.load(p, Type.FLOAT_TYPE);
            m.load(q, Type.FLOAT_TYPE);
            m.invokestatic(SHIM, "invokeMathHelperLerp", LERP, false);
            m.mul(Type.FLOAT_TYPE);
            m.add(Type.FLOAT_TYPE);

            dst.store(m, Type.FLOAT_TYPE);

            m.visitLabel(end);
        }

        private void emitRange(BytecodeGen.Unit unit, InstructionAdapter m, SplineNormalNode node, Value point, int index,
                               Value dst, Label inRange, Label end, int k, int n, int o, int onDist, int p, int q) {
            if (isConstantRange(node, index)) {
                m.fconst(((ConstantF32Node) node.values[index]).getValue());
                dst.store(m, Type.FLOAT_TYPE);
                m.goTo(end);
                return;
            }

            float loc0 = node.locations[index];
            float locDist = node.locations[index + 1] - loc0;
            float derivative0 = node.derivatives[index];
            float derivative1 = node.derivatives[index + 1];

            emitRangeValues(unit, m, node, index, n, o, onDist);

            if (derivative0 == 0.0F) {
                m.load(onDist, Type.FLOAT_TYPE);
                m.neg(Type.FLOAT_TYPE);
            } else {
                m.fconst(derivative0 * locDist);
                m.load(onDist, Type.FLOAT_TYPE);
                m.sub(Type.FLOAT_TYPE);
            }
            m.store(p, Type.FLOAT_TYPE);

            if (derivative1 == 0.0F) {
                m.load(onDist, Type.FLOAT_TYPE);
            } else {
                m.fconst(-derivative1 * locDist);
                m.load(onDist, Type.FLOAT_TYPE);
                m.add(Type.FLOAT_TYPE);
            }
            m.store(q, Type.FLOAT_TYPE);

            point.load(m, Type.FLOAT_TYPE);
            m.fconst(loc0);
            m.sub(Type.FLOAT_TYPE);
            m.fconst(locDist);
            m.div(Type.FLOAT_TYPE);
            m.store(k, Type.FLOAT_TYPE);

            m.goTo(inRange);
        }

        private void emitRangeValues(BytecodeGen.Unit unit, InstructionAdapter m, SplineNormalNode node, int index,
                                     int n, int o, int onDist) {
            unit.pushScopeFrame();
            try {
                if (node.values[index].equals(node.values[index + 1])) {
                    unit.emitOperand(node.values[index]);
                    m.dup();
                    m.store(n, Type.FLOAT_TYPE);
                    m.store(o, Type.FLOAT_TYPE);
                } else {
                    unit.emitOperand(node.values[index]);
                    m.store(n, Type.FLOAT_TYPE);
                    unit.emitOperand(node.values[index + 1]);
                    m.store(o, Type.FLOAT_TYPE);
                }
            } finally {
                unit.popScopeFrame();
            }

            m.load(o, Type.FLOAT_TYPE);
            m.load(n, Type.FLOAT_TYPE);
            m.sub(Type.FLOAT_TYPE);
            m.store(onDist, Type.FLOAT_TYPE);
        }

        private static boolean allZeroDerivatives(SplineNormalNode node) {
            for (float derivative : node.derivatives) {
                if (derivative != 0.0F) {
                    return false;
                }
            }
            return true;
        }

        private static void emitConstantRangeBody(BytecodeGen.Unit unit, InstructionAdapter m, SplineNormalNode node, Value point,
                                                  int range, String locationsField, int k, int n, int o, int onDist, int p, int q,
                                                  Label inRange) {
            String derivativesField = unit.context().newStaticField(node.derivatives);
            String valuesField = unit.context().newStaticField(constantValues(node));
            int loc0 = unit.allocateLocal("loc0", Type.FLOAT_TYPE);
            int locDist = unit.allocateLocal("locDist", Type.FLOAT_TYPE);

            loadStaticFloat(unit, m, locationsField, range, 0);
            m.store(loc0, Type.FLOAT_TYPE);
            loadStaticFloat(unit, m, locationsField, range, 1);
            m.load(loc0, Type.FLOAT_TYPE);
            m.sub(Type.FLOAT_TYPE);
            m.store(locDist, Type.FLOAT_TYPE);

            point.load(m, Type.FLOAT_TYPE);
            m.load(loc0, Type.FLOAT_TYPE);
            m.sub(Type.FLOAT_TYPE);
            m.load(locDist, Type.FLOAT_TYPE);
            m.div(Type.FLOAT_TYPE);
            m.store(k, Type.FLOAT_TYPE);

            loadStaticFloat(unit, m, valuesField, range, 0);
            m.store(n, Type.FLOAT_TYPE);
            loadStaticFloat(unit, m, valuesField, range, 1);
            m.store(o, Type.FLOAT_TYPE);

            m.load(o, Type.FLOAT_TYPE);
            m.load(n, Type.FLOAT_TYPE);
            m.sub(Type.FLOAT_TYPE);
            m.store(onDist, Type.FLOAT_TYPE);

            loadStaticFloat(unit, m, derivativesField, range, 0);
            m.load(locDist, Type.FLOAT_TYPE);
            m.mul(Type.FLOAT_TYPE);
            m.load(onDist, Type.FLOAT_TYPE);
            m.sub(Type.FLOAT_TYPE);
            m.store(p, Type.FLOAT_TYPE);

            loadStaticFloat(unit, m, derivativesField, range, 1);
            m.neg(Type.FLOAT_TYPE);
            m.load(locDist, Type.FLOAT_TYPE);
            m.mul(Type.FLOAT_TYPE);
            m.load(onDist, Type.FLOAT_TYPE);
            m.add(Type.FLOAT_TYPE);
            m.store(q, Type.FLOAT_TYPE);

            m.goTo(inRange);
        }

        private static void loadStaticFloat(BytecodeGen.Unit unit, InstructionAdapter m, String field, int index, int offset) {
            unit.getStaticField(field, float[].class);
            m.load(index, Type.INT_TYPE);
            if (offset != 0) {
                m.iconst(offset);
                m.add(Type.INT_TYPE);
            }
            m.aload(Type.FLOAT_TYPE);
        }

        private static boolean allConstantValues(SplineNormalNode node) {
            for (AstNode value : node.values) {
                if (!(value instanceof ConstantF32Node)) {
                    return false;
                }
            }
            return true;
        }

        private static float[] constantValues(SplineNormalNode node) {
            float[] values = new float[node.values.length];
            for (int i = 0; i < values.length; i++) {
                values[i] = ((ConstantF32Node) node.values[i]).getValue();
            }
            return values;
        }

        private static boolean isConstantRange(SplineNormalNode node, int index) {
            if (node.derivatives[index] != 0.0F || node.derivatives[index + 1] != 0.0F) {
                return false;
            }
            if (!(node.values[index] instanceof ConstantF32Node lower) || !(node.values[index + 1] instanceof ConstantF32Node upper)) {
                return false;
            }
            float value = lower.getValue();
            return Float.floatToRawIntBits(value) == Float.floatToRawIntBits(upper.getValue())
                    && Float.isFinite(value) && value != 0.0F;
        }

        private void emitOutsideRange(BytecodeGen.Unit unit, InstructionAdapter m, SplineNormalNode node, Value point,
                                      AstNode value, int index, Value dst) {
            unit.pushScopeFrame();
            try {
                unit.emitOperand(value);
                float derivative = node.derivatives[index];
                if (derivative != 0.0F) {
                    m.fconst(derivative);
                    point.load(m, Type.FLOAT_TYPE);
                    m.fconst(node.locations[index]);
                    m.sub(Type.FLOAT_TYPE);
                    m.mul(Type.FLOAT_TYPE);
                    m.add(Type.FLOAT_TYPE);
                }
                dst.store(m, Type.FLOAT_TYPE);
            } finally {
                unit.popScopeFrame();
            }
        }

    }

    public static void register(CodeGenRegistry<BytecodeEmitter<? extends AstNode>> registry) {
        registry.registerExactMatch(SplineNormalNode.class, SplineNormalEmitter.INSTANCE);
    }

}
