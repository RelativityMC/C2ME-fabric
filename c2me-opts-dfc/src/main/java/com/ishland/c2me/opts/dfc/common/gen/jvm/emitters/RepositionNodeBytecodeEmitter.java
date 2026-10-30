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
import com.ishland.c2me.opts.dfc.common.ast.misc.RepositionNode;
import com.ishland.c2me.opts.dfc.common.gen.CodeGenRegistry;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BoundaryBytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeGen;
import com.ishland.c2me.opts.dfc.common.gen.jvm.Value;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.InstructionAdapter;

public final class RepositionNodeBytecodeEmitter implements BoundaryBytecodeEmitter<RepositionNode> {

    public static final RepositionNodeBytecodeEmitter INSTANCE = new RepositionNodeBytecodeEmitter();

    private RepositionNodeBytecodeEmitter() {
    }

    @Override
    public void emitSingle(RepositionNode node, BytecodeGen.Unit unit, Value dst) {
        int x = coordinate(unit, node.inputX);
        int y = coordinate(unit, node.inputY);
        int z = coordinate(unit, node.inputZ);
        unit.pushScopeFrame(x, y, z, true);
        try {
            unit.emitInto(node.input, dst);
        } finally {
            unit.popScopeFrame();
        }
    }

    @Override
    public void emitMulti(RepositionNode node, BytecodeGen.Unit unit) {
        if (node.input.getReturnType() != AstNode.ReturnType.F32) {
            throw new IllegalArgumentException("Expected F32 input");
        }
        int singleX = unit.allocateLocal("singleX", Type.INT_TYPE);
        int singleY = unit.allocateLocal("singleY", Type.INT_TYPE);
        int singleZ = unit.allocateLocal("singleZ", Type.INT_TYPE);

        unit.emitMultiRegionLoop((regionUnit, blockX, blockY, blockZ, index) -> {
            InstructionAdapter m = regionUnit.instructionAdapter();
            regionUnit.emitSingleInto(node.inputX, new Value.Stack(), blockX, blockY, blockZ);
            m.cast(Type.DOUBLE_TYPE, Type.INT_TYPE);
            m.store(singleX, Type.INT_TYPE);

            regionUnit.emitSingleInto(node.inputY, new Value.Stack(), blockX, blockY, blockZ);
            m.cast(Type.DOUBLE_TYPE, Type.INT_TYPE);
            m.store(singleY, Type.INT_TYPE);

            regionUnit.emitSingleInto(node.inputZ, new Value.Stack(), blockX, blockY, blockZ);
            m.cast(Type.DOUBLE_TYPE, Type.INT_TYPE);
            m.store(singleZ, Type.INT_TYPE);

            regionUnit.emitMultiOutputSetPrologue(index);
            regionUnit.emitSingleInto(node.input, new Value.Stack(), singleX, singleY, singleZ);
            regionUnit.emitMultiOutputSetEpilogue();
        });
    }

    private static int coordinate(BytecodeGen.Unit unit, AstNode expression) {
        if (expression.getReturnType() != AstNode.ReturnType.F64) {
            throw new IllegalArgumentException("Expected F64 coordinate expression, got " + expression.getReturnType());
        }
        Value value = unit.emitValue(expression);
        int local = unit.allocateLocal("coord", Type.INT_TYPE);
        InstructionAdapter m = unit.instructionAdapter();
        value.load(m, Type.DOUBLE_TYPE);
        m.cast(Type.DOUBLE_TYPE, Type.INT_TYPE);
        m.store(local, Type.INT_TYPE);
        return local;
    }

    public static void register(CodeGenRegistry<BytecodeEmitter<? extends AstNode>> registry) {
        registry.registerExactMatch(RepositionNode.class, INSTANCE);
    }

}
