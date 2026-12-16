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
import com.ishland.c2me.opts.dfc.common.ast.misc.ConstantF32Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.DomainWarpF32Node;
import com.ishland.c2me.opts.dfc.common.gen.CodeGenRegistry;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BoundaryBytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeGen;
import com.ishland.c2me.opts.dfc.common.gen.jvm.InvocationShim;
import com.ishland.c2me.opts.dfc.common.gen.jvm.Value;
import com.ishland.c2me.opts.dfc.common.gen.jvm.support.DomainWarpSupport;
import net.minecraft.util.math.noise.SamplingRegion;
import net.minecraft.world.gen.sampler.SampleBuffer;
import net.minecraft.world.gen.sampler.Sampler;
import net.minecraft.world.gen.sampler.SamplingContext;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.InstructionAdapter;

public final class DomainWarpNodeBytecodeEmitter implements BoundaryBytecodeEmitter<DomainWarpF32Node> {

    public static final DomainWarpNodeBytecodeEmitter INSTANCE = new DomainWarpNodeBytecodeEmitter();

    private static final String SAMPLE = Type.getMethodDescriptor(
            Type.FLOAT_TYPE,
            Type.getType(Sampler.class),
            Type.getType(SamplingContext.class),
            Type.INT_TYPE, Type.INT_TYPE, Type.INT_TYPE
    );
    private static final String FILL = Type.getMethodDescriptor(
            Type.VOID_TYPE,
            Type.getType(SamplingContext.class),
            Type.getType(Sampler.class),
            Type.getType(SampleBuffer.class),
            Type.getType(SamplingRegion.class),
            Type.getType(Sampler.class),
            Type.getType(Sampler.class),
            Type.getType(Sampler.class),
            Type.INT_TYPE, Type.INT_TYPE, Type.INT_TYPE, Type.INT_TYPE
    );
    private static final String FILL_TRANSLATE = Type.getMethodDescriptor(
            Type.VOID_TYPE,
            Type.getType(SamplingContext.class),
            Type.getType(Sampler.class),
            Type.getType(SampleBuffer.class),
            Type.getType(SamplingRegion.class),
            Type.INT_TYPE, Type.INT_TYPE, Type.INT_TYPE, Type.INT_TYPE
    );

    private DomainWarpNodeBytecodeEmitter() {
    }

    @Override
    public void emitSingle(DomainWarpF32Node node, BytecodeGen.Unit unit, Value dst) {
        InstructionAdapter m = unit.instructionAdapter();
        int inputAxes = node.input.getVariantAxes();
        int inputX = displaced(unit, node.input, node.offsetX, Axis.X);
        int inputY = displaced(unit, node.input, node.offsetY, Axis.Y);
        int inputZ = displaced(unit, node.input, node.offsetZ, Axis.Z);

        unit.pushSampler(node.input);
        m.load(unit.contextLocal(), InstructionAdapter.OBJECT_TYPE);
        unit.pushCoordinate(inputAxes, Axis.X, inputX);
        unit.pushCoordinate(inputAxes, Axis.Y, inputY);
        unit.pushCoordinate(inputAxes, Axis.Z, inputZ);
        m.invokestatic(Type.getInternalName(InvocationShim.class), "invokeSamplerSample", SAMPLE, false);
        dst.store(m, Type.FLOAT_TYPE);
    }

    @Override
    public void emitMulti(DomainWarpF32Node node, BytecodeGen.Unit unit) {
        InstructionAdapter m = unit.instructionAdapter();
        int inputAxes = node.input.getVariantAxes();
        int inputInvariantAxes = AstNode.VariantAxes.AXIS_ALL & ~inputAxes;

        m.load(unit.contextLocal(), InstructionAdapter.OBJECT_TYPE);
        unit.pushSampler(node.input);
        m.load(unit.multiOutputLocal(), InstructionAdapter.OBJECT_TYPE);
        m.load(unit.multiRegionLocal(), InstructionAdapter.OBJECT_TYPE);
        if (node.offsetX instanceof ConstantF32Node offsetX
                && node.offsetY instanceof ConstantF32Node offsetY
                && node.offsetZ instanceof ConstantF32Node offsetZ) {
            m.iconst((int) offsetX.getValue());
            m.iconst((int) offsetY.getValue());
            m.iconst((int) offsetZ.getValue());
            m.iconst(inputInvariantAxes);
            m.invokestatic(Type.getInternalName(DomainWarpSupport.class), "fillTranslate", FILL_TRANSLATE, false);
            return;
        }
        pushOffset(unit, m, node.offsetX, (inputInvariantAxes & AstNode.VariantAxes.AXIS_X) == 0);
        pushOffset(unit, m, node.offsetY, (inputInvariantAxes & AstNode.VariantAxes.AXIS_Y) == 0);
        pushOffset(unit, m, node.offsetZ, (inputInvariantAxes & AstNode.VariantAxes.AXIS_Z) == 0);
        m.iconst(inputInvariantAxes);
        m.iconst(AstNode.VariantAxes.AXIS_ALL & ~node.offsetX.getVariantAxes());
        m.iconst(AstNode.VariantAxes.AXIS_ALL & ~node.offsetY.getVariantAxes());
        m.iconst(AstNode.VariantAxes.AXIS_ALL & ~node.offsetZ.getVariantAxes());
        m.invokestatic(Type.getInternalName(DomainWarpSupport.class), "fill", FILL, false);
    }

    private static int displaced(BytecodeGen.Unit unit, AstNode input, AstNode offset, Axis axis) {
        if ((input.getVariantAxes() & axis.getVariantAxes()) == 0) {
            return unit.coordinateLocal(axis);
        }
        InstructionAdapter m = unit.instructionAdapter();
        Value value = unit.emitValue(offset);
        value.load(m, Type.FLOAT_TYPE);
        m.cast(Type.FLOAT_TYPE, Type.INT_TYPE);
        int local = unit.allocateLocal("warp", Type.INT_TYPE);
        m.load(unit.coordinateLocal(axis), Type.INT_TYPE);
        m.add(Type.INT_TYPE);
        m.store(local, Type.INT_TYPE);
        return local;
    }

    private static void pushOffset(BytecodeGen.Unit unit, InstructionAdapter m, AstNode offset, boolean used) {
        if (used) {
            unit.pushSampler(offset);
        } else {
            m.aconst(null);
        }
    }

    public static void register(CodeGenRegistry<BytecodeEmitter<? extends AstNode>> registry) {
        registry.registerExactMatch(DomainWarpF32Node.class, INSTANCE);
    }

}
