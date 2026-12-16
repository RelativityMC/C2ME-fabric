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

package com.ishland.c2me.opts.dfc.common.ast.misc;

import com.ishland.c2me.opts.dfc.common.ast.AstNode;
import com.ishland.c2me.opts.dfc.common.ast.AstTransformer;
import com.ishland.c2me.opts.dfc.common.ast.meta.Axis;
import com.ishland.c2me.opts.dfc.common.ast.meta.Tiling;

import java.util.Objects;

public class GradientF64Node implements AstNode {

    public final Axis axis;
    public final Tiling tiling;
    public final int fromCoord;
    public final int toCoord;
    public final double fromValue;
    public final double toValue;

    public GradientF64Node(Axis axis, Tiling tiling, int fromCoord, int toCoord, double fromValue, double toValue) {
        this.axis = Objects.requireNonNull(axis);
        this.tiling = Objects.requireNonNull(tiling);
        this.fromCoord = fromCoord;
        this.toCoord = toCoord;
        this.fromValue = fromValue;
        this.toValue = toValue;
    }

    @Override
    public AstNode[] getChildren() {
        return new AstNode[0];
    }

    @Override
    public AstNode transform(AstTransformer transformer) {
        return transformer.transform(this);
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        GradientF64Node that = (GradientF64Node) o;
        return fromCoord == that.fromCoord && toCoord == that.toCoord && Double.compare(fromValue, that.fromValue) == 0 && Double.compare(toValue, that.toValue) == 0 && axis == that.axis && tiling == that.tiling;
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = 31 * result + this.getClass().hashCode();
        result = 31 * result + axis.hashCode();
        result = 31 * result + tiling.hashCode();
        result = 31 * result + Integer.hashCode(fromCoord);
        result = 31 * result + Integer.hashCode(toCoord);
        result = 31 * result + Double.hashCode(fromValue);
        result = 31 * result + Double.hashCode(toValue);
        return result;
    }

    @Override
    public boolean relaxedEquals(AstNode o) {
        return this.equals(o);
    }

    @Override
    public int relaxedHashCode() {
        return this.hashCode();
    }

    @Override
    public ReturnType getReturnType() {
        return ReturnType.F64;
    }

    @Override
    public @VariantAxes int getVariantAxes() {
        return this.axis.getVariantAxes();
    }

}
