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
import com.ishland.c2me.opts.dfc.common.ast.misc.UpscaleF32Node;
import com.ishland.c2me.opts.dfc.common.gen.CodeGenRegistry;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BoundaryBytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeGen;
import com.ishland.c2me.opts.dfc.common.gen.jvm.Value;
import com.ishland.c2me.opts.dfc.common.gen.jvm.upscale.UpscaleMode;
import com.ishland.c2me.opts.dfc.common.gen.jvm.upscale.UpscaleTemplateSupport;
import net.minecraft.util.math.noise.SamplingRegion;
import net.minecraft.world.gen.sampler.SampleBuffer;
import net.minecraft.world.gen.sampler.Sampler;
import net.minecraft.world.gen.sampler.SamplingContext;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.InstructionAdapter;

public final class UpscaleNodeBytecodeEmitter implements BoundaryBytecodeEmitter<UpscaleF32Node> {

    public static final UpscaleNodeBytecodeEmitter INSTANCE = new UpscaleNodeBytecodeEmitter();

    private static final String FILL = Type.getMethodDescriptor(
            Type.VOID_TYPE,
            Type.getType(SamplingContext.class),
            Type.getType(Sampler.class),
            Type.getType(SampleBuffer.class),
            Type.getType(SamplingRegion.class),
            Type.getType(UpscaleMode.class), Type.getType(UpscaleMode.class), Type.getType(UpscaleMode.class),
            Type.INT_TYPE, Type.INT_TYPE, Type.INT_TYPE
    );
    private static final String SAMPLE = Type.getMethodDescriptor(
            Type.FLOAT_TYPE,
            Type.getType(SamplingContext.class),
            Type.getType(Sampler.class),
            Type.INT_TYPE, Type.INT_TYPE, Type.INT_TYPE
    );

    private UpscaleNodeBytecodeEmitter() {
    }

    @Override
    public void emitSingle(UpscaleF32Node node, BytecodeGen.Unit unit, Value dst) {
        InstructionAdapter m = unit.instructionAdapter();
        m.load(unit.contextLocal(), InstructionAdapter.OBJECT_TYPE);
        unit.pushSampler(node.getDelegate());
        m.load(unit.coordinateLocal(Axis.X), Type.INT_TYPE);
        m.load(unit.coordinateLocal(Axis.Y), Type.INT_TYPE);
        m.load(unit.coordinateLocal(Axis.Z), Type.INT_TYPE);
        m.invokestatic(unit.context().className(), unit.context().upscaleTemplate(node) + "sample", SAMPLE, false);
        dst.store(m, Type.FLOAT_TYPE);
    }

    @Override
    public void emitMulti(UpscaleF32Node node, BytecodeGen.Unit unit) {
        InstructionAdapter m = unit.instructionAdapter();
        m.load(unit.contextLocal(), InstructionAdapter.OBJECT_TYPE);
        unit.pushSampler(node.getDelegate());
        m.load(unit.multiOutputLocal(), InstructionAdapter.OBJECT_TYPE);
        m.load(unit.multiRegionLocal(), InstructionAdapter.OBJECT_TYPE);
        node.getModeX().emitConstant(m);
        node.getModeY().emitConstant(m);
        node.getModeZ().emitConstant(m);
        m.iconst(node.getCellSizeX());
        m.iconst(node.getCellSizeY());
        m.iconst(node.getCellSizeZ());
        m.invokestatic(Type.getInternalName(UpscaleTemplateSupport.class), "fill", FILL, false);
    }

    public static void register(CodeGenRegistry<BytecodeEmitter<? extends AstNode>> registry) {
        registry.registerExactMatch(UpscaleF32Node.class, INSTANCE);
    }

}
