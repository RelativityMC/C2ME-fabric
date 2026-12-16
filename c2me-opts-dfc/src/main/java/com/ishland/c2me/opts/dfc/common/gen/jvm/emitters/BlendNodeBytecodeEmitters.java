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
import com.ishland.c2me.opts.dfc.common.ast.misc.BlendAlphaF32Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.BlendDensityF32Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.BlendOffsetF32Node;
import com.ishland.c2me.opts.dfc.common.gen.CodeGenRegistry;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BoundaryBytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeGen;
import com.ishland.c2me.opts.dfc.common.gen.jvm.InvocationShim;
import com.ishland.c2me.opts.dfc.common.gen.jvm.Value;
import net.minecraft.world.gen.sampler.Sampler;
import net.minecraft.world.gen.sampler.SamplingContext;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.InstructionAdapter;

public final class BlendNodeBytecodeEmitters {

    private static final String SHIM = Type.getInternalName(InvocationShim.class);
    private static final String CONTEXT_SAMPLER = Type.getMethodDescriptor(Type.getType(Sampler.class), Type.getType(SamplingContext.class));
    private static final String CONTEXT_BLENDER = Type.getMethodDescriptor(Type.getType(Object.class), Type.getType(SamplingContext.class));
    private static final String APPLY_BLEND = Type.getMethodDescriptor(
            Type.FLOAT_TYPE, Type.getType(Object.class), Type.INT_TYPE, Type.INT_TYPE, Type.INT_TYPE, Type.FLOAT_TYPE);

    private BlendNodeBytecodeEmitters() {
    }

    private static final class ContextSamplerShimEmitter implements BoundaryBytecodeEmitter<AstNode> {

        private final String shimMethod;

        private ContextSamplerShimEmitter(String shimMethod) {
            this.shimMethod = shimMethod;
        }

        @Override
        public void emitSingle(AstNode node, BytecodeGen.Unit unit, Value dst) {
            pushSampler(unit);
            unit.callSamplerSampleFromStack();
            dst.store(unit.instructionAdapter(), Type.FLOAT_TYPE);
        }

        @Override
        public void emitMulti(AstNode node, BytecodeGen.Unit unit) {
            pushSampler(unit);
            unit.callSamplerFillFromStack();
        }

        private void pushSampler(BytecodeGen.Unit unit) {
            InstructionAdapter m = unit.instructionAdapter();
            m.load(unit.contextLocal(), InstructionAdapter.OBJECT_TYPE);
            m.invokestatic(SHIM, this.shimMethod, CONTEXT_SAMPLER, false);
        }

    }

    private static final class BlendDensityEmitter implements BoundaryBytecodeEmitter<BlendDensityF32Node> {

        @Override
        public void emitSingle(BlendDensityF32Node node, BytecodeGen.Unit unit, Value dst) {
            InstructionAdapter m = unit.instructionAdapter();
            m.load(unit.contextLocal(), InstructionAdapter.OBJECT_TYPE);
            m.invokestatic(SHIM, "invokeGetBlender", CONTEXT_BLENDER, false);
            unit.pushCoordinate(Axis.X);
            unit.pushCoordinate(Axis.Y);
            unit.pushCoordinate(Axis.Z);
            unit.emitInto(node.input, new Value.Stack());
            m.invokestatic(SHIM, "invokeApplyBlendDensity", APPLY_BLEND, false);
            dst.store(m, Type.FLOAT_TYPE);
        }

        @Override
        public void emitMulti(BlendDensityF32Node node, BytecodeGen.Unit unit) {
            unit.prepareMultiBoundariesEagerly(node.input);

            int blender = unit.allocateLocal("blender", InstructionAdapter.OBJECT_TYPE);
            InstructionAdapter m = unit.instructionAdapter();
            m.load(unit.contextLocal(), InstructionAdapter.OBJECT_TYPE);
            m.invokestatic(SHIM, "invokeGetBlender", CONTEXT_BLENDER, false);
            m.store(blender, InstructionAdapter.OBJECT_TYPE);

            unit.emitMultiRegionLoopWithCleanup((regionUnit, blockX, blockY, blockZ, index) -> {
                InstructionAdapter rm = regionUnit.instructionAdapter();
                regionUnit.emitMultiOutputSetPrologue(index);
                rm.load(blender, InstructionAdapter.OBJECT_TYPE);
                rm.load(blockX, Type.INT_TYPE);
                rm.load(blockY, Type.INT_TYPE);
                rm.load(blockZ, Type.INT_TYPE);
                regionUnit.emitOperand(node.input);
                rm.invokestatic(SHIM, "invokeApplyBlendDensity", APPLY_BLEND, false);
                regionUnit.emitMultiOutputSetEpilogue();
            });
        }

    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void register(CodeGenRegistry<BytecodeEmitter<? extends AstNode>> registry) {
        registry.registerExactMatch((Class) BlendAlphaF32Node.class, new ContextSamplerShimEmitter("invokeBlendAlphaSampler"));
        registry.registerExactMatch((Class) BlendOffsetF32Node.class, new ContextSamplerShimEmitter("invokeBlendOffsetSampler"));
        registry.registerExactMatch(BlendDensityF32Node.class, new BlendDensityEmitter());
    }

}
