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

public class DomainWarpF32Node implements AstNode {

    public final AstNode input;
    public final AstNode offsetX;
    public final AstNode offsetY;
    public final AstNode offsetZ;

    public DomainWarpF32Node(AstNode input, AstNode offsetX, AstNode offsetY, AstNode offsetZ) {
        this.input = Objects.requireNonNull(input);
        this.offsetX = Objects.requireNonNull(offsetX);
        this.offsetY = Objects.requireNonNull(offsetY);
        this.offsetZ = Objects.requireNonNull(offsetZ);
        Assertions.assertTrue(this.input.getReturnType() == ReturnType.F32, "input isn't F32: %s", this.input.getReturnType());
        Assertions.assertTrue(this.offsetX.getReturnType() == ReturnType.F32, "offsetX isn't F32: %s", this.offsetX.getReturnType());
        Assertions.assertTrue(this.offsetY.getReturnType() == ReturnType.F32, "offsetY isn't F32: %s", this.offsetY.getReturnType());
        Assertions.assertTrue(this.offsetZ.getReturnType() == ReturnType.F32, "offsetZ isn't F32: %s", this.offsetZ.getReturnType());
    }

    @Override
    public AstNode[] getChildren() {
        return new AstNode[]{this.input, this.offsetX, this.offsetY, this.offsetZ};
    }

    @Override
    public AstNode transform(AstTransformer transformer) {
        AstNode input = this.input.transform(transformer);
        AstNode offsetX = this.offsetX.transform(transformer);
        AstNode offsetY = this.offsetY.transform(transformer);
        AstNode offsetZ = this.offsetZ.transform(transformer);
        if (input == this.input && offsetX == this.offsetX && offsetY == this.offsetY && offsetZ == this.offsetZ) {
            return transformer.transform(this);
        } else {
            return transformer.transform(new DomainWarpF32Node(input, offsetX, offsetY, offsetZ));
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        DomainWarpF32Node that = (DomainWarpF32Node) o;
        return this.input.equals(that.input) && this.offsetX.equals(that.offsetX)
                && this.offsetY.equals(that.offsetY) && this.offsetZ.equals(that.offsetZ);
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = 31 * result + this.input.hashCode();
        result = 31 * result + this.offsetX.hashCode();
        result = 31 * result + this.offsetY.hashCode();
        result = 31 * result + this.offsetZ.hashCode();
        return result;
    }

    @Override
    public boolean relaxedEquals(AstNode o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        DomainWarpF32Node that = (DomainWarpF32Node) o;
        return this.input.relaxedEquals(that.input) && this.offsetX.relaxedEquals(that.offsetX)
                && this.offsetY.relaxedEquals(that.offsetY) && this.offsetZ.relaxedEquals(that.offsetZ);
    }

    @Override
    public int relaxedHashCode() {
        int result = 1;
        result = 31 * result + this.input.relaxedHashCode();
        result = 31 * result + this.offsetX.relaxedHashCode();
        result = 31 * result + this.offsetY.relaxedHashCode();
        result = 31 * result + this.offsetZ.relaxedHashCode();
        return result;
    }

    @Override
    public ReturnType getReturnType() {
        return ReturnType.F32;
    }

    @Override
    public @VariantAxes int getVariantAxes() {
        return this.input.getVariantAxes()
                | this.offsetX.getVariantAxes()
                | this.offsetY.getVariantAxes()
                | this.offsetZ.getVariantAxes();
    }

}
