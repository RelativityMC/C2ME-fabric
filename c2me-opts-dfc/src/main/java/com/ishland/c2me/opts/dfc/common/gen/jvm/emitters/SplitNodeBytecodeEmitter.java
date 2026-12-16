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
import com.ishland.c2me.opts.dfc.common.gen.jvm.BoundaryBytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeGen;
import com.ishland.c2me.opts.dfc.common.gen.jvm.SplitNode;
import com.ishland.c2me.opts.dfc.common.gen.jvm.Value;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.InstructionAdapter;

public final class SplitNodeBytecodeEmitter implements BoundaryBytecodeEmitter<SplitNode> {

    public static final SplitNodeBytecodeEmitter INSTANCE = new SplitNodeBytecodeEmitter();

    private SplitNodeBytecodeEmitter() {
    }

    @Override
    public void emitSingle(SplitNode node, BytecodeGen.Unit unit, Value dst) {
        BytecodeGen.Unit child = unit.context().unit(node.input, BytecodeGen.UnitKind.SINGLE);
        unit.callSingle(child);

        InstructionAdapter m = unit.instructionAdapter();
        if (node.getReturnType() == AstNode.ReturnType.F64) {
            m.cast(Type.FLOAT_TYPE, Type.DOUBLE_TYPE);
            dst.store(m, Type.DOUBLE_TYPE);
        } else {
            dst.store(m, Type.FLOAT_TYPE);
        }
    }

    @Override
    public void emitMulti(SplitNode node, BytecodeGen.Unit unit) {
        BytecodeGen.Unit child = unit.context().unit(node.input, BytecodeGen.UnitKind.MULTI);
        unit.callMulti(child);
    }

}
