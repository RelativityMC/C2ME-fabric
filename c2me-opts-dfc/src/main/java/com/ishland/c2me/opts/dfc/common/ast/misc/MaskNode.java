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

import java.util.Objects;

public class MaskNode implements AstNode {

    public final AstNode input;
    public final int maskedAxes;
    public final int x;
    public final int y;
    public final int z;

    public MaskNode(AstNode input, int maskedAxes, int x, int y, int z) {
        if (maskedAxes == 0 || (maskedAxes & ~VariantAxes.AXIS_ALL) != 0) {
            throw new IllegalArgumentException("Invalid masked axes: " + maskedAxes);
        }
        this.input = Objects.requireNonNull(input);
        this.maskedAxes = maskedAxes;
        this.x = (maskedAxes & VariantAxes.AXIS_X) != 0 ? x : 0;
        this.y = (maskedAxes & VariantAxes.AXIS_Y) != 0 ? y : 0;
        this.z = (maskedAxes & VariantAxes.AXIS_Z) != 0 ? z : 0;
    }

    public static MaskNode mask(AstNode input, Axis axis, int coordinate) {
        return switch (axis) {
            case X -> new MaskNode(input, VariantAxes.AXIS_X, coordinate, 0, 0);
            case Y -> new MaskNode(input, VariantAxes.AXIS_Y, 0, coordinate, 0);
            case Z -> new MaskNode(input, VariantAxes.AXIS_Z, 0, 0, coordinate);
        };
    }

    public MaskNode withMasks(MaskNode outer) {
        return new MaskNode(
                this.input,
                this.maskedAxes | outer.maskedAxes,
                (this.maskedAxes & VariantAxes.AXIS_X) != 0 ? this.x : outer.x,
                (this.maskedAxes & VariantAxes.AXIS_Y) != 0 ? this.y : outer.y,
                (this.maskedAxes & VariantAxes.AXIS_Z) != 0 ? this.z : outer.z
        );
    }

    public boolean isMasked(Axis axis) {
        return (this.maskedAxes & axis.getVariantAxes()) != 0;
    }

    public int coordinate(Axis axis) {
        return switch (axis) {
            case X -> this.x;
            case Y -> this.y;
            case Z -> this.z;
        };
    }

    @Override
    public AstNode[] getChildren() {
        return new AstNode[]{this.input};
    }

    @Override
    public AstNode transform(AstTransformer transformer) {
        AstNode input = this.input.transform(transformer);
        if (input == this.input) {
            return transformer.transform(this);
        } else {
            return transformer.transform(new MaskNode(input, this.maskedAxes, this.x, this.y, this.z));
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MaskNode that = (MaskNode) o;
        return this.maskedAxes == that.maskedAxes
                && this.x == that.x
                && this.y == that.y
                && this.z == that.z
                && this.input.equals(that.input);
    }

    @Override
    public int hashCode() {
        int result = this.input.hashCode();
        result = 31 * result + this.maskedAxes;
        result = 31 * result + this.x;
        result = 31 * result + this.y;
        result = 31 * result + this.z;
        return result;
    }

    @Override
    public boolean relaxedEquals(AstNode o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MaskNode that = (MaskNode) o;
        return this.maskedAxes == that.maskedAxes
                && this.x == that.x
                && this.y == that.y
                && this.z == that.z
                && this.input.relaxedEquals(that.input);
    }

    @Override
    public int relaxedHashCode() {
        int result = this.input.relaxedHashCode();
        result = 31 * result + this.maskedAxes;
        result = 31 * result + this.x;
        result = 31 * result + this.y;
        result = 31 * result + this.z;
        return result;
    }

    @Override
    public ReturnType getReturnType() {
        return this.input.getReturnType();
    }

    @Override
    public @VariantAxes int getVariantAxes() {
        return this.input.getVariantAxes() & ~this.maskedAxes;
    }

}
