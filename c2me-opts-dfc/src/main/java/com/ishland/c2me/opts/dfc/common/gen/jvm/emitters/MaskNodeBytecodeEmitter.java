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
import com.ishland.c2me.opts.dfc.common.ast.misc.MaskNode;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BoundaryBytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeGen;
import com.ishland.c2me.opts.dfc.common.gen.jvm.support.SliceSupport;
import com.ishland.c2me.opts.dfc.common.gen.jvm.Value;
import com.ishland.c2me.opts.dfc.common.gen.jvm.InvocationShim;
import net.minecraft.util.math.noise.SamplingRegion;
import net.minecraft.world.gen.sampler.PooledSampleBuffer;
import net.minecraft.world.gen.sampler.SampleBuffer;
import org.objectweb.asm.Label;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.InstructionAdapter;

public final class MaskNodeBytecodeEmitter implements BoundaryBytecodeEmitter<MaskNode> {

    public static final MaskNodeBytecodeEmitter INSTANCE = new MaskNodeBytecodeEmitter();

    private static final String SHIM = Type.getInternalName(InvocationShim.class);
    private static final String SHIM_REGION_CREATE = Type.getMethodDescriptor(
            Type.getType(SamplingRegion.class),
            Type.INT_TYPE, Type.INT_TYPE, Type.INT_TYPE,
            Type.INT_TYPE, Type.INT_TYPE, Type.INT_TYPE,
            Type.INT_TYPE, Type.INT_TYPE, Type.INT_TYPE
    );
    private static final String SHIM_BUFFER_CLOSE = Type.getMethodDescriptor(
            Type.VOID_TYPE, Type.getType(PooledSampleBuffer.class)
    );
    private static final String SLICE_BROADCAST = Type.getMethodDescriptor(
            Type.VOID_TYPE,
            Type.getType(SampleBuffer.class),
            Type.getType(SamplingRegion.class),
            Type.getType(SampleBuffer.class),
            Type.getType(SamplingRegion.class),
            Type.INT_TYPE
    );

    private MaskNodeBytecodeEmitter() {
    }

    @Override
    public void emitSingle(MaskNode node, BytecodeGen.Unit unit, Value dst) {
        BytecodeGen.Unit child = unit.context().unit(node.input, BytecodeGen.UnitKind.SINGLE);
        int x = coordinate(unit, node, Axis.X);
        int y = coordinate(unit, node, Axis.Y);
        int z = coordinate(unit, node, Axis.Z);
        unit.callSingle(child, x, y, z);

        InstructionAdapter m = unit.instructionAdapter();
        if (node.getReturnType() == AstNode.ReturnType.F64) {
            m.cast(Type.FLOAT_TYPE, Type.DOUBLE_TYPE);
            dst.store(m, Type.DOUBLE_TYPE);
        } else {
            dst.store(m, Type.FLOAT_TYPE);
        }
    }

    @Override
    public void emitMulti(MaskNode node, BytecodeGen.Unit unit) {
        InstructionAdapter m = unit.instructionAdapter();
        BytecodeGen.Unit child = unit.context().unit(node.input, BytecodeGen.UnitKind.MULTI);
        int invariantAxes = AstNode.VariantAxes.AXIS_ALL & ~node.input.getVariantAxes();
        int collapsedAxes = AstNode.VariantAxes.AXIS_ALL & ~node.getVariantAxes();

        Label notPassThrough = new Label();
        Label done = new Label();

        for (Axis axis : Axis.values()) {
            if ((invariantAxes & axis.getVariantAxes()) != 0) {
                m.load(unit.multiSizeLocal(axis), Type.INT_TYPE);
                m.iconst(1);
                m.ificmpne(notPassThrough);
            } else if (node.isMasked(axis)) {
                m.load(unit.multiSizeLocal(axis), Type.INT_TYPE);
                m.iconst(1);
                m.ificmpne(notPassThrough);
                m.load(unit.multiMinLocal(axis), Type.INT_TYPE);
                m.iconst(node.coordinate(axis));
                m.ificmpne(notPassThrough);
            }
        }
        unit.callMulti(child);
        m.goTo(done);

        m.visitLabel(notPassThrough);

        int inputRegion = unit.allocateLocal("sliceRegion", Type.getType(SamplingRegion.class));
        for (Axis axis : Axis.values()) {
            if ((collapsedAxes & axis.getVariantAxes()) != 0) {
                m.iconst(1);
            } else {
                m.load(unit.multiSizeLocal(axis), Type.INT_TYPE);
            }
        }
        for (Axis axis : Axis.values()) {
            if ((collapsedAxes & axis.getVariantAxes()) != 0) {
                m.iconst(node.coordinate(axis));
            } else {
                m.load(unit.multiMinLocal(axis), Type.INT_TYPE);
            }
        }
        for (Axis axis : Axis.values()) {
            m.load(unit.multiStepLocal(axis), Type.INT_TYPE);
        }
        m.invokestatic(SHIM, "invokeSamplingRegionCreate", SHIM_REGION_CREATE, false);
        m.store(inputRegion, InstructionAdapter.OBJECT_TYPE);

        int buffer = unit.allocateMultiBufferUnmanaged(inputRegion);

        Label tryStart = new Label();
        Label tryEnd = new Label();
        Label handler = new Label();
        m.visitTryCatchBlock(tryStart, tryEnd, handler, null);
        m.visitLabel(tryStart);

        unit.callMulti(child, buffer, inputRegion);
        m.load(buffer, InstructionAdapter.OBJECT_TYPE);
        m.load(inputRegion, InstructionAdapter.OBJECT_TYPE);
        m.load(unit.multiOutputLocal(), InstructionAdapter.OBJECT_TYPE);
        m.load(unit.multiRegionLocal(), InstructionAdapter.OBJECT_TYPE);
        m.iconst(collapsedAxes);
        m.invokestatic(Type.getInternalName(SliceSupport.class), "broadcast", SLICE_BROADCAST, false);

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

    private static void closeBuffer(InstructionAdapter m, int buffer) {
        m.load(buffer, InstructionAdapter.OBJECT_TYPE);
        m.invokestatic(SHIM, "invokePooledSampleBufferClose", SHIM_BUFFER_CLOSE, false);
    }

    private static int coordinate(BytecodeGen.Unit unit, MaskNode node, Axis axis) {
        if (!node.isMasked(axis)) {
            return unit.coordinateLocal(axis);
        }
        int local = unit.allocateLocal("mask_" + axis, Type.INT_TYPE);
        InstructionAdapter m = unit.instructionAdapter();
        m.iconst(node.coordinate(axis));
        m.store(local, Type.INT_TYPE);
        return local;
    }

}
