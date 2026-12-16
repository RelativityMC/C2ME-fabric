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

package com.ishland.c2me.opts.dfc.common.ast.meta;

import com.ishland.c2me.opts.dfc.common.ast.AstNode;
import net.minecraft.util.math.Direction;

public enum Axis {
    X,
    Y,
    Z,
    ;

    public static Axis fromVanilla(Direction.Axis axis) {
        return switch (axis) {
            case X -> X;
            case Y -> Y;
            case Z -> Z;
        };
    }

    public @AstNode.VariantAxes int getVariantAxes() {
        return getVariantAxes(this);
    }

    public static @AstNode.VariantAxes int getVariantAxes(Axis axis) {
        return switch (axis) {
            case X -> AstNode.VariantAxes.AXIS_X;
            case Y -> AstNode.VariantAxes.AXIS_Y;
            case Z -> AstNode.VariantAxes.AXIS_Z;
        };
    }

}
