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
import com.ishland.flowsched.util.Assertions;

import java.util.Objects;

public class ClampF32Node implements AstNode {

    public final AstNode input;
    public final float min;
    public final float max;

    public ClampF32Node(AstNode input, float min, float max) {
        this.input = Objects.requireNonNull(input);
        this.min = min;
        this.max = max;
        Assertions.assertTrue(input.getReturnType() == ReturnType.F32, "input type isn't F32: %s", input.getReturnType());
    }

    public static float computeF32(float value, float min, float max) {
        return value < min ? min : Math.min(value, max);
    }

    @Override
    public AstNode[] getChildren() {
        return new AstNode[]{this.input};
    }

    @Override
    public AstNode transform(AstTransformer transformer) {
        AstNode input = this.input.transform(transformer);
        if (this.input == input) {
            return transformer.transform(this);
        } else {
            return transformer.transform(new ClampF32Node(input, this.min, this.max));
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ClampF32Node that = (ClampF32Node) o;
        return Float.compare(min, that.min) == 0 && Float.compare(max, that.max) == 0 && Objects.equals(input, that.input);
    }

    @Override
    public int hashCode() {
        int result = 1;

        result = 31 * result + this.getClass().hashCode();
        result = 31 * result + this.input.hashCode();
        result = 31 * result + Float.hashCode(this.min);
        result = 31 * result + Float.hashCode(this.max);

        return result;
    }

    @Override
    public boolean relaxedEquals(AstNode o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ClampF32Node that = (ClampF32Node) o;
        return Float.compare(min, that.min) == 0 && Float.compare(max, that.max) == 0 && input.relaxedEquals(that.input);
    }

    @Override
    public int relaxedHashCode() {
        int result = 1;

        result = 31 * result + this.getClass().hashCode();
        result = 31 * result + this.input.relaxedHashCode();
        result = 31 * result + Float.hashCode(this.min);
        result = 31 * result + Float.hashCode(this.max);

        return result;
    }

    @Override
    public ReturnType getReturnType() {
        return ReturnType.F32;
    }

    @Override
    public @VariantAxes int getVariantAxes() {
        return this.input.getVariantAxes();
    }

}
