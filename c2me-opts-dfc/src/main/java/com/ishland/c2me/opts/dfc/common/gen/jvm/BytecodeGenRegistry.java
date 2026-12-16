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

package com.ishland.c2me.opts.dfc.common.gen.jvm;

import com.ishland.c2me.opts.dfc.common.ast.AstNode;
import com.ishland.c2me.opts.dfc.common.ast.misc.MaskNode;
import com.ishland.c2me.opts.dfc.common.ast.misc.RepositionNode;
import com.ishland.c2me.opts.dfc.common.gen.CodeGenRegistry;
import com.ishland.c2me.opts.dfc.common.gen.jvm.emitters.BinaryNodeBytecodeEmitters;
import com.ishland.c2me.opts.dfc.common.gen.jvm.emitters.BlendNodeBytecodeEmitters;
import com.ishland.c2me.opts.dfc.common.gen.jvm.emitters.CacheNodeBytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.emitters.ConversionNodeBytecodeEmitters;
import com.ishland.c2me.opts.dfc.common.gen.jvm.emitters.DelegateNodeBytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.emitters.DomainWarpNodeBytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.emitters.LithostitchedNodeBytecodeEmitters;
import com.ishland.c2me.opts.dfc.common.gen.jvm.emitters.MaskNodeBytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.emitters.MiscNodeBytecodeEmitters;
import com.ishland.c2me.opts.dfc.common.gen.jvm.emitters.NoiseNodeBytecodeEmitters;
import com.ishland.c2me.opts.dfc.common.gen.jvm.emitters.RepositionNodeBytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.emitters.SplineNodeBytecodeEmitters;
import com.ishland.c2me.opts.dfc.common.gen.jvm.emitters.SplitNodeBytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.emitters.UnaryNodeBytecodeEmitters;
import com.ishland.c2me.opts.dfc.common.gen.jvm.emitters.UpscaleNodeBytecodeEmitter;

public final class BytecodeGenRegistry {

    public static final CodeGenRegistry<BytecodeEmitter<? extends AstNode>> REGISTRY = new CodeGenRegistry<>();

    static {
        BinaryNodeBytecodeEmitters.register(REGISTRY);
        BlendNodeBytecodeEmitters.register(REGISTRY);
        UnaryNodeBytecodeEmitters.register(REGISTRY);
        ConversionNodeBytecodeEmitters.register(REGISTRY);
        MiscNodeBytecodeEmitters.register(REGISTRY);
        SplineNodeBytecodeEmitters.register(REGISTRY);
        NoiseNodeBytecodeEmitters.register(REGISTRY);
        LithostitchedNodeBytecodeEmitters.register(REGISTRY);
        DelegateNodeBytecodeEmitter.register(REGISTRY);
        CacheNodeBytecodeEmitter.register(REGISTRY);
        UpscaleNodeBytecodeEmitter.register(REGISTRY);
        DomainWarpNodeBytecodeEmitter.register(REGISTRY);
        REGISTRY.registerExactMatch(MaskNode.class, MaskNodeBytecodeEmitter.INSTANCE);
        REGISTRY.registerExactMatch(RepositionNode.class, RepositionNodeBytecodeEmitter.INSTANCE);
        REGISTRY.registerExactMatch(SplitNode.class, SplitNodeBytecodeEmitter.INSTANCE);
    }

    private BytecodeGenRegistry() {
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static BytecodeEmitter<?> get(AstNode node) {
        return (BytecodeEmitter<?>) REGISTRY.get((Class) node.getClass());
    }

    public static boolean isBoundary(AstNode node) {
        return get(node) instanceof BoundaryBytecodeEmitter<?>;
    }

    @SuppressWarnings("unchecked")
    static void emitPointwise(AstNode node, BytecodeGen.Unit unit, Value dst, BytecodeGen.UnitKind mode) {
        BytecodeEmitter<?> emitter = get(node);
        if (!(emitter instanceof PointwiseBytecodeEmitter<?>)) {
            throw new IllegalStateException("Node is not pointwise: " + node.getClass().getName());
        }
        ((PointwiseBytecodeEmitter<AstNode>) emitter).emitBytecode(node, unit, dst, mode);
    }

    @SuppressWarnings("unchecked")
    static void emitBoundarySingle(AstNode node, BytecodeGen.Unit unit, Value dst) {
        BytecodeEmitter<?> emitter = get(node);
        if (!(emitter instanceof BoundaryBytecodeEmitter<?>)) {
            throw new IllegalStateException("Node is not a boundary: " + node.getClass().getName());
        }
        ((BoundaryBytecodeEmitter<AstNode>) emitter).emitSingle(node, unit, dst);
    }

    @SuppressWarnings("unchecked")
    static void emitBoundaryMulti(AstNode node, BytecodeGen.Unit unit) {
        BytecodeEmitter<?> emitter = get(node);
        if (!(emitter instanceof BoundaryBytecodeEmitter<?>)) {
            throw new IllegalStateException("Node is not a boundary: " + node.getClass().getName());
        }
        ((BoundaryBytecodeEmitter<AstNode>) emitter).emitMulti(node, unit);
    }

}
