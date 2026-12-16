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
import com.ishland.c2me.opts.dfc.common.ast.misc.InterpolatedF32Node;
import com.ishland.c2me.opts.dfc.common.gen.CodeGenRegistry;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BoundaryBytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeGen;
import com.ishland.c2me.opts.dfc.common.gen.jvm.support.InterpolationSupport;
import com.ishland.c2me.opts.dfc.common.gen.jvm.Value;
import net.minecraft.util.math.noise.SamplingRegion;
import net.minecraft.world.gen.sampler.SampleBuffer;
import net.minecraft.world.gen.sampler.Sampler;
import net.minecraft.world.gen.sampler.SamplingContext;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.InstructionAdapter;

public final class InterpolatedNodeBytecodeEmitter implements BoundaryBytecodeEmitter<InterpolatedF32Node> {

    public static final InterpolatedNodeBytecodeEmitter INSTANCE = new InterpolatedNodeBytecodeEmitter();

    private static final String SUPPORT = Type.getInternalName(InterpolationSupport.class);
    private static final String SAMPLE = Type.getMethodDescriptor(
            Type.FLOAT_TYPE,
            Type.getType(SamplingContext.class),
            Type.getType(Sampler.class),
            Type.INT_TYPE, Type.INT_TYPE,
            Type.INT_TYPE,
            Type.INT_TYPE, Type.INT_TYPE, Type.INT_TYPE
    );
    private static final String FILL = Type.getMethodDescriptor(
            Type.VOID_TYPE,
            Type.getType(SamplingContext.class),
            Type.getType(Sampler.class),
            Type.getType(SampleBuffer.class),
            Type.getType(SamplingRegion.class)
    );

    private InterpolatedNodeBytecodeEmitter() {
    }

    private static int maskedAxes(InterpolatedF32Node node) {
        return AstNode.VariantAxes.AXIS_ALL & ~node.getVariantAxes();
    }

    @Override
    public void emitSingle(InterpolatedF32Node node, BytecodeGen.Unit unit, Value dst) {
        InstructionAdapter m = unit.instructionAdapter();
        m.load(unit.contextLocal(), InstructionAdapter.OBJECT_TYPE);
        unit.pushSampler(node.getDelegate());
        m.iconst(node.getCellSizeXz());
        m.iconst(node.getCellSizeY());
        m.iconst(maskedAxes(node));
        m.load(unit.coordinateLocal(Axis.X), Type.INT_TYPE);
        m.load(unit.coordinateLocal(Axis.Y), Type.INT_TYPE);
        m.load(unit.coordinateLocal(Axis.Z), Type.INT_TYPE);
        m.invokestatic(SUPPORT, "sample", SAMPLE, false);
        dst.store(m, Type.FLOAT_TYPE);
    }

    @Override
    public void emitMulti(InterpolatedF32Node node, BytecodeGen.Unit unit) {
        InstructionAdapter m = unit.instructionAdapter();
        String template = unit.context().interpolationFillMethod(node.getCellSizeXz(), node.getCellSizeY(), maskedAxes(node));
        m.load(unit.contextLocal(), InstructionAdapter.OBJECT_TYPE);
        unit.pushSampler(node.getDelegate());
        m.load(unit.multiOutputLocal(), InstructionAdapter.OBJECT_TYPE);
        m.load(unit.multiRegionLocal(), InstructionAdapter.OBJECT_TYPE);
        m.invokestatic(unit.context().className(), template, FILL, false);
    }

    public static void register(CodeGenRegistry<BytecodeEmitter<? extends AstNode>> registry) {
        registry.registerExactMatch(InterpolatedF32Node.class, INSTANCE);
    }

}
