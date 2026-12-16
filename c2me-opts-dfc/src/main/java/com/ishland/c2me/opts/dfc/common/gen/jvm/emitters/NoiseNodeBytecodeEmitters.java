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
import com.ishland.c2me.opts.dfc.common.ast.binary.MulNode;
import com.ishland.c2me.opts.dfc.common.ast.integration.lithostitched.misc.GenericFastNoiseF32Node;
import com.ishland.c2me.opts.dfc.common.ast.meta.Axis;
import com.ishland.c2me.opts.dfc.common.ast.misc.ConstantF64Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.CoordinateF64Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.GenericShiftedF32NoiseNode;
import com.ishland.c2me.opts.dfc.common.gen.CodeGenRegistry;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BoundaryBytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeGen;
import com.ishland.c2me.opts.dfc.common.gen.jvm.InvocationShim;
import com.ishland.c2me.opts.dfc.common.gen.jvm.Value;
import net.minecraft.util.math.noise.NoiseSampler;
import net.minecraft.util.math.noise.SamplingRegion;
import net.minecraft.world.gen.sampler.PooledSampleBuffer;
import net.minecraft.world.gen.sampler.SampleBuffer;
import org.objectweb.asm.Label;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.InstructionAdapter;

public final class NoiseNodeBytecodeEmitters {

    private static final String SHIM = Type.getInternalName(InvocationShim.class);
    private static final String NOISE_SAMPLE = Type.getMethodDescriptor(
            Type.FLOAT_TYPE, Type.getType(NoiseSampler.class), Type.DOUBLE_TYPE, Type.DOUBLE_TYPE, Type.DOUBLE_TYPE
    );
    private static final String NOISE_FILL = Type.getMethodDescriptor(
            Type.VOID_TYPE, Type.getType(NoiseSampler.class), Type.getType(SampleBuffer.class),
            Type.getType(SamplingRegion.class), Type.DOUBLE_TYPE, Type.DOUBLE_TYPE, Type.FLOAT_TYPE
    );
    private static final String BUFFER_FILL = Type.getMethodDescriptor(
            Type.VOID_TYPE, Type.getType(SampleBuffer.class), Type.FLOAT_TYPE
    );
    private static final String FAST_NOISE_SAMPLE = Type.getMethodDescriptor(
            Type.FLOAT_TYPE, Type.getType(Object.class), Type.DOUBLE_TYPE, Type.DOUBLE_TYPE, Type.DOUBLE_TYPE
    );
    private static final String REGION_CREATE = Type.getMethodDescriptor(
            Type.getType(SamplingRegion.class),
            Type.INT_TYPE, Type.INT_TYPE, Type.INT_TYPE,
            Type.INT_TYPE, Type.INT_TYPE, Type.INT_TYPE,
            Type.INT_TYPE, Type.INT_TYPE, Type.INT_TYPE
    );
    private static final String REGION_INDEX = Type.getMethodDescriptor(
            Type.INT_TYPE, Type.getType(SamplingRegion.class), Type.INT_TYPE, Type.INT_TYPE, Type.INT_TYPE
    );
    private static final String SAMPLE_GET = Type.getMethodDescriptor(
            Type.FLOAT_TYPE, Type.getType(SampleBuffer.class), Type.INT_TYPE
    );
    private static final String BUFFER_CLOSE = Type.getMethodDescriptor(
            Type.VOID_TYPE, Type.getType(PooledSampleBuffer.class)
    );

    private NoiseNodeBytecodeEmitters() {
    }

    public static final class GenericShiftedF32NoiseEmitter implements BoundaryBytecodeEmitter<GenericShiftedF32NoiseNode> {

        public static final GenericShiftedF32NoiseEmitter INSTANCE = new GenericShiftedF32NoiseEmitter();

        private GenericShiftedF32NoiseEmitter() {
        }

        @Override
        public void emitSingle(GenericShiftedF32NoiseNode node, BytecodeGen.Unit unit, Value dst) {
            assertF64(node.inputX);
            assertF64(node.inputY);
            assertF64(node.inputZ);

            InstructionAdapter m = unit.instructionAdapter();
            String field = noiseField(unit, node);
            unit.getField(field, NoiseSampler.class);
            unit.emitOperand(node.inputX);
            unit.emitOperand(node.inputY);
            unit.emitOperand(node.inputZ);
            m.invokestatic(SHIM, "invokeNoiseSamplerSample", NOISE_SAMPLE, false);
            dst.store(m, Type.FLOAT_TYPE);
        }

        @Override
        public void emitMulti(GenericShiftedF32NoiseNode node, BytecodeGen.Unit unit) {
            assertF64(node.inputX);
            assertF64(node.inputY);
            assertF64(node.inputZ);

            InstructionAdapter m = unit.instructionAdapter();
            String field = noiseField(unit, node);
            NoiseAxis x = noiseAxis(node.inputX);
            NoiseAxis y = noiseAxis(node.inputY);
            NoiseAxis z = noiseAxis(node.inputZ);

            if (x == null || y == null || z == null
                    || sameSource(x, y) || sameSource(x, z) || sameSource(y, z)) {
                emitMultiFallback(unit, field, node);
                return;
            }

            boolean directXz = (x.source == null && z.source == null)
                    || (x.source == Axis.X && z.source == Axis.Z && x.scale == z.scale);
            boolean directY = y.source == null || y.source == Axis.Y;
            if (directXz && directY) {
                m.load(unit.multiOutputLocal(), InstructionAdapter.OBJECT_TYPE);
                m.fconst(0.0F);
                m.invokestatic(SHIM, "invokeSampleBufferFill", BUFFER_FILL, false);
                unit.getField(field, NoiseSampler.class);
                m.load(unit.multiOutputLocal(), InstructionAdapter.OBJECT_TYPE);
                m.load(unit.multiRegionLocal(), InstructionAdapter.OBJECT_TYPE);
                m.dconst(x.source != null ? x.scale : 0.0D);
                m.dconst(y.source != null ? y.scale : 0.0D);
                m.fconst(1.0F);
                m.invokestatic(SHIM, "invokeNoiseSamplerFill", NOISE_FILL, false);
                return;
            }

            if (x.source != null && z.source != null && x.scale != z.scale) {
                emitMultiFallback(unit, field, node);
                return;
            }

            emitTransposedFill(unit, field, node, x, y, z);
        }

        private static boolean sameSource(NoiseAxis a, NoiseAxis b) {
            return a.source != null && a.source == b.source;
        }

        private static void emitMultiFallback(BytecodeGen.Unit unit, String field, GenericShiftedF32NoiseNode node) {
            unit.prepareMultiBoundariesEagerly(node.inputX);
            unit.prepareMultiBoundariesEagerly(node.inputY);
            unit.prepareMultiBoundariesEagerly(node.inputZ);
            unit.emitMultiRegionLoopWithCleanup((regionUnit, blockX, blockY, blockZ, index) -> {
                InstructionAdapter m = regionUnit.instructionAdapter();
                regionUnit.emitMultiOutputSetPrologue(index);
                regionUnit.getField(field, NoiseSampler.class);
                regionUnit.emitOperand(node.inputX);
                regionUnit.emitOperand(node.inputY);
                regionUnit.emitOperand(node.inputZ);
                m.invokestatic(SHIM, "invokeNoiseSamplerSample", NOISE_SAMPLE, false);
                regionUnit.emitMultiOutputSetEpilogue();
            });
        }

        private static void emitTransposedFill(BytecodeGen.Unit unit, String field, GenericShiftedF32NoiseNode node,
                                               NoiseAxis x, NoiseAxis y, NoiseAxis z) {
            InstructionAdapter m = unit.instructionAdapter();
            int transposedRegion = unit.allocateLocal("transposedRegion", Type.getType(SamplingRegion.class));
            NoiseAxis[] axes = {x, y, z};
            for (NoiseAxis axis : axes) {
                if (axis.source == null) {
                    m.iconst(1);
                } else {
                    m.load(unit.multiSizeLocal(axis.source), Type.INT_TYPE);
                }
            }
            for (NoiseAxis axis : axes) {
                if (axis.source == null) {
                    m.iconst(0);
                } else {
                    m.load(unit.multiMinLocal(axis.source), Type.INT_TYPE);
                }
            }
            for (NoiseAxis axis : axes) {
                if (axis.source == null) {
                    m.iconst(1);
                } else {
                    m.load(unit.multiStepLocal(axis.source), Type.INT_TYPE);
                }
            }
            m.invokestatic(SHIM, "invokeSamplingRegionCreate", REGION_CREATE, false);
            m.store(transposedRegion, InstructionAdapter.OBJECT_TYPE);

            int buffer = unit.allocateMultiBufferUnmanaged(transposedRegion);
            Label tryStart = new Label();
            Label tryEnd = new Label();
            Label handler = new Label();
            Label done = new Label();
            m.visitTryCatchBlock(tryStart, tryEnd, handler, null);
            m.visitLabel(tryStart);

            m.load(buffer, InstructionAdapter.OBJECT_TYPE);
            m.fconst(0.0F);
            m.invokestatic(SHIM, "invokeSampleBufferFill", BUFFER_FILL, false);
            unit.getField(field, NoiseSampler.class);
            m.load(buffer, InstructionAdapter.OBJECT_TYPE);
            m.load(transposedRegion, InstructionAdapter.OBJECT_TYPE);
            m.dconst(x.source != null ? x.scale : z.source != null ? z.scale : 1.0D);
            m.dconst(y.source != null ? y.scale : 1.0D);
            m.fconst(1.0F);
            m.invokestatic(SHIM, "invokeNoiseSamplerFill", NOISE_FILL, false);

            unit.emitMultiRegionLoop((regionUnit, blockX, blockY, blockZ, index) -> {
                InstructionAdapter rm = regionUnit.instructionAdapter();
                int tx = transposedCoordinate(regionUnit, x.source, blockX, blockY, blockZ);
                int ty = transposedCoordinate(regionUnit, y.source, blockX, blockY, blockZ);
                int tz = transposedCoordinate(regionUnit, z.source, blockX, blockY, blockZ);
                regionUnit.emitMultiOutputSetPrologue(index);
                rm.load(buffer, InstructionAdapter.OBJECT_TYPE);
                rm.load(transposedRegion, InstructionAdapter.OBJECT_TYPE);
                rm.load(tx, Type.INT_TYPE);
                rm.load(ty, Type.INT_TYPE);
                rm.load(tz, Type.INT_TYPE);
                rm.invokestatic(SHIM, "invokeSamplingRegionGetIndex", REGION_INDEX, false);
                rm.invokestatic(SHIM, "invokeSampleBufferGet", SAMPLE_GET, false);
                regionUnit.emitMultiOutputSetEpilogue();
            });

            m.visitLabel(tryEnd);
            closeBuffer(m, buffer);
            m.goTo(done);
            m.visitLabel(handler);
            int exception = unit.allocateLocal("exception", Type.getType(Throwable.class));
            m.store(exception, InstructionAdapter.OBJECT_TYPE);
            closeBuffer(m, buffer);
            m.load(exception, InstructionAdapter.OBJECT_TYPE);
            m.athrow();
            m.visitLabel(done);
        }

        private static int transposedCoordinate(BytecodeGen.Unit unit, Axis source, int blockX, int blockY, int blockZ) {
            if (source == null) {
                InstructionAdapter m = unit.instructionAdapter();
                int local = unit.allocateLocal("zero", Type.INT_TYPE);
                m.iconst(0);
                m.store(local, Type.INT_TYPE);
                return local;
            }
            return switch (source) {
                case X -> blockX;
                case Y -> blockY;
                case Z -> blockZ;
            };
        }

        private static void closeBuffer(InstructionAdapter m, int buffer) {
            m.load(buffer, InstructionAdapter.OBJECT_TYPE);
            m.invokestatic(SHIM, "invokePooledSampleBufferClose", BUFFER_CLOSE, false);
        }

        private static String noiseField(BytecodeGen.Unit unit, GenericShiftedF32NoiseNode node) {
            return unit.context().newNoiseField(node, node.noise);
        }

    }

    public static final class GenericFastNoiseF32Emitter implements BoundaryBytecodeEmitter<GenericFastNoiseF32Node> {

        public static final GenericFastNoiseF32Emitter INSTANCE = new GenericFastNoiseF32Emitter();

        private GenericFastNoiseF32Emitter() {
        }

        @Override
        public void emitSingle(GenericFastNoiseF32Node node, BytecodeGen.Unit unit, Value dst) {
            assertF64(node.inputX);
            assertF64(node.inputY);
            assertF64(node.inputZ);

            InstructionAdapter m = unit.instructionAdapter();
            String field = unit.context().newField(Object.class, node.config);
            unit.getField(field, Object.class);
            unit.emitOperand(node.inputX);
            unit.emitOperand(node.inputY);
            unit.emitOperand(node.inputZ);
            m.invokestatic(SHIM, "invokeFastNoiseConfigSample", FAST_NOISE_SAMPLE, false);
            dst.store(m, Type.FLOAT_TYPE);
        }

        @Override
        public void emitMulti(GenericFastNoiseF32Node node, BytecodeGen.Unit unit) {
            assertF64(node.inputX);
            assertF64(node.inputY);
            assertF64(node.inputZ);

            String field = unit.context().newField(Object.class, node.config);
            unit.emitMultiRegionLoop((regionUnit, blockX, blockY, blockZ, index) -> {
                InstructionAdapter m = regionUnit.instructionAdapter();
                regionUnit.emitMultiOutputSetPrologue(index);
                regionUnit.getField(field, Object.class);
                regionUnit.emitSingleInto(node.inputX, new Value.Stack(), blockX, blockY, blockZ);
                regionUnit.emitSingleInto(node.inputY, new Value.Stack(), blockX, blockY, blockZ);
                regionUnit.emitSingleInto(node.inputZ, new Value.Stack(), blockX, blockY, blockZ);
                m.invokestatic(SHIM, "invokeFastNoiseConfigSample", FAST_NOISE_SAMPLE, false);
                regionUnit.emitMultiOutputSetEpilogue();
            });
        }

    }

    private record NoiseAxis(Axis source, double scale) {
    }

    private static NoiseAxis noiseAxis(AstNode input) {
        if (input instanceof AddNode add) {
            NoiseAxis axis = zeroOffsetAxis(add.left, add.right);
            return axis != null ? axis : zeroOffsetAxis(add.right, add.left);
        }
        if (input instanceof MulNode mul) {
            NoiseAxis axis = scaledAxis(mul.left, mul.right);
            return axis != null ? axis : scaledAxis(mul.right, mul.left);
        }
        if (input instanceof CoordinateF64Node coordinate) {
            return new NoiseAxis(coordinate.axis, 1.0D);
        }
        if (input instanceof ConstantF64Node constant && constant.getValue() == 0.0D) {
            return new NoiseAxis(null, 0.0D);
        }
        return null;
    }

    private static NoiseAxis zeroOffsetAxis(AstNode offset, AstNode term) {
        if (offset instanceof ConstantF64Node constant && constant.getValue() == 0.0D) {
            NoiseAxis axis = noiseAxis(term);
            return axis != null && axis.scale == 0.0D ? new NoiseAxis(null, 0.0D) : axis;
        }
        return null;
    }

    private static NoiseAxis scaledAxis(AstNode coordinate, AstNode scale) {
        if (coordinate instanceof CoordinateF64Node coord && scale instanceof ConstantF64Node constant) {
            return constant.getValue() == 0.0D ? new NoiseAxis(null, 0.0D) : new NoiseAxis(coord.axis, constant.getValue());
        }
        return null;
    }

    private static void assertF64(AstNode node) {
        if (node.getReturnType() != AstNode.ReturnType.F64) {
            throw new IllegalArgumentException("Expected F64 input, got " + node.getReturnType());
        }
    }

    public static void register(CodeGenRegistry<BytecodeEmitter<? extends AstNode>> registry) {
        registry.registerExactMatch(GenericShiftedF32NoiseNode.class, GenericShiftedF32NoiseEmitter.INSTANCE);
        registry.registerExactMatch(GenericFastNoiseF32Node.class, GenericFastNoiseF32Emitter.INSTANCE);
    }

}
