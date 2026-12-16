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

package com.ishland.c2me.opts.dfc.common.ast.unary;

import com.ishland.c2me.opts.dfc.common.ast.AstNode;
import net.minecraft.util.math.MathHelper;

public class SqueezeNode extends AbstractUnaryNode {

    public SqueezeNode(AstNode operand) {
        super(operand);
    }

    @Override
    protected AstNode newInstance(AstNode operand) {
        return new SqueezeNode(operand);
    }

    @Override
    public double computeF64(double operand) {
        double v = MathHelper.clamp(operand, -1.0, 1.0);
        return v / 2.0 - v * v * v / 24.0;
    }

    @Override
    public float computeF32(float operand) {
        float v = MathHelper.clamp(operand, -1.0F, 1.0F);
        return v / 2.0F - v * v * v / 24.0F;
    }

}
