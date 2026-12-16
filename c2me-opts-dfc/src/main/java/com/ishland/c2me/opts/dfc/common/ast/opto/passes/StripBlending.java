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
import com.ishland.c2me.opts.dfc.common.ast.misc.BlendAlphaF32Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.BlendDensityF32Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.BlendOffsetF32Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.ConstantF32Node;

public final class StripBlending implements AstTransformer {

    public static final StripBlending INSTANCE = new StripBlending();

    private StripBlending() {
    }

    @Override
    public AstNode transform(AstNode astNode) {
        if (astNode instanceof BlendAlphaF32Node) {
            return new ConstantF32Node(1.0F);
        }
        if (astNode instanceof BlendOffsetF32Node) {
            return new ConstantF32Node(0.0F);
        }
        if (astNode instanceof BlendDensityF32Node blendDensity) {
            return blendDensity.input;
        }
        return astNode;
    }

}
