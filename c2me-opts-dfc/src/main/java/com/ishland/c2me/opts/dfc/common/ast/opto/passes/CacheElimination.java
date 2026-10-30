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

package com.ishland.c2me.opts.dfc.common.ast.opto.passes;

import com.ishland.c2me.opts.dfc.common.ast.AstNode;
import com.ishland.c2me.opts.dfc.common.ast.AstTransformer;
import com.ishland.c2me.opts.dfc.common.ast.misc.CacheF32Node;

public class CacheElimination implements AstTransformer {

    public static final CacheElimination INSTANCE = new CacheElimination();

    private CacheElimination() {
    }

    @Override
    public AstNode transform(AstNode astNode) {
        if (astNode instanceof CacheF32Node cacheLike && (cacheLike.getVariantAxes() & AstNode.VariantAxes.AXIS_Y) == 0) {
            AstNode transformed = cacheLike.getDelegate().transform(CacheLikeStripper.INSTANCE);
            if (transformed != cacheLike.getDelegate()) {
                return new CacheF32Node(transformed);
            }
        }

        return astNode;
    }


    private static class CacheLikeStripper implements AstTransformer {
        private static final CacheLikeStripper INSTANCE = new CacheLikeStripper();

        @Override
        public AstNode transform(AstNode astNode) {
            if (astNode instanceof CacheF32Node cacheLikeF32Node) {
                return cacheLikeF32Node.getDelegate();
            }

            return astNode;
        }
    }
}
