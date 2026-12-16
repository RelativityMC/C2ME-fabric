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
import net.minecraft.world.gen.densityfunction.GradientDensityFunction;

import java.util.Objects;

public class GradientF32Node implements AstNode {

    public final Axis axis;
    public final Tiling tiling;
    public final GradientDensityFunction.Coordinate fromCoord;
    public final GradientDensityFunction.Coordinate toCoord;
    public final float fromValue;
    public final float toValue;

    public GradientF32Node(Axis axis, Tiling tiling, GradientDensityFunction.Coordinate fromCoord, GradientDensityFunction.Coordinate toCoord, float fromValue, float toValue) {
        this.axis = Objects.requireNonNull(axis);
        this.tiling = Objects.requireNonNull(tiling);
        this.fromCoord = Objects.requireNonNull(fromCoord);
        this.toCoord = Objects.requireNonNull(toCoord);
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
        GradientF32Node that = (GradientF32Node) o;
        return Objects.equals(fromCoord, that.fromCoord) && Objects.equals(toCoord, that.toCoord) && Float.compare(fromValue, that.fromValue) == 0 && Float.compare(toValue, that.toValue) == 0 && axis == that.axis && tiling == that.tiling;
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = 31 * result + this.getClass().hashCode();
        result = 31 * result + axis.hashCode();
        result = 31 * result + tiling.hashCode();
        result = 31 * result + fromCoord.hashCode();
        result = 31 * result + toCoord.hashCode();
        result = 31 * result + Float.hashCode(fromValue);
        result = 31 * result + Float.hashCode(toValue);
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
        return ReturnType.F32;
    }

    @Override
    public @VariantAxes int getVariantAxes() {
        return this.axis.getVariantAxes();
    }

}
