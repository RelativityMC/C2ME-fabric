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
import com.ishland.c2me.opts.dfc.common.ast.misc.BeardifierNode;
import com.ishland.c2me.opts.dfc.common.ast.misc.DelegateNode;
import com.ishland.c2me.opts.dfc.common.ast.misc.EndIslandsNode;
import com.ishland.c2me.opts.dfc.common.gen.CodeGenRegistry;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BoundaryBytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeGen;
import com.ishland.c2me.opts.dfc.common.gen.jvm.Value;
import net.minecraft.world.gen.sampler.Sampler;
import org.objectweb.asm.Type;

public final class DelegateNodeBytecodeEmitter implements BoundaryBytecodeEmitter<DelegateNode> {

    public static final DelegateNodeBytecodeEmitter INSTANCE = new DelegateNodeBytecodeEmitter();

    private DelegateNodeBytecodeEmitter() {
    }

    @Override
    public void emitSingle(DelegateNode node, BytecodeGen.Unit unit, Value dst) {
        Sampler sampler = unit.context().compileOpaque(node.getDelegate());
        String field = unit.context().newField(Sampler.class, sampler);
        unit.callSamplerSample(field);
        dst.store(unit.instructionAdapter(), Type.FLOAT_TYPE);
    }

    @Override
    public void emitMulti(DelegateNode node, BytecodeGen.Unit unit) {
        Sampler sampler = unit.context().compileOpaque(node.getDelegate());
        String field = unit.context().newField(Sampler.class, sampler);
        unit.callSamplerFill(field);
    }

    public static void register(CodeGenRegistry<BytecodeEmitter<? extends AstNode>> registry) {
        registry.registerExactMatch(DelegateNode.class, INSTANCE);
        registry.registerExactMatch(BeardifierNode.class, (BytecodeEmitter<BeardifierNode>) (Object) INSTANCE);
        registry.registerExactMatch(EndIslandsNode.class, (BytecodeEmitter<EndIslandsNode>) (Object) INSTANCE);
    }

}
