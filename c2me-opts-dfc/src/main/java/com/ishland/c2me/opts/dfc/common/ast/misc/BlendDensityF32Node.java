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

public class BlendDensityF32Node implements AstNode {

    public final AstNode input;

    public BlendDensityF32Node(AstNode input) {
        this.input = Objects.requireNonNull(input);
        Assertions.assertTrue(this.input.getReturnType() == ReturnType.F32, "input isn't F32: %s", this.input.getReturnType());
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
            return transformer.transform(new BlendDensityF32Node(input));
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BlendDensityF32Node that = (BlendDensityF32Node) o;
        return Objects.equals(input, that.input);
    }

    @Override
    public int hashCode() {
        return 31 * getClass().hashCode() + input.hashCode();
    }

    @Override
    public boolean relaxedEquals(AstNode o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BlendDensityF32Node that = (BlendDensityF32Node) o;
        return input.relaxedEquals(that.input);
    }

    @Override
    public int relaxedHashCode() {
        return 31 * getClass().hashCode() + input.relaxedHashCode();
    }

    @Override
    public ReturnType getReturnType() {
        return ReturnType.F32;
    }

    @Override
    public @VariantAxes int getVariantAxes() {
        return this.input.getVariantAxes() | VariantAxes.AXIS_ALL; // bug in vanilla
    }

}
