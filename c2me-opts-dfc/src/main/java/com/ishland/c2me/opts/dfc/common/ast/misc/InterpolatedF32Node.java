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

public class InterpolatedF32Node implements AstNode {

    private final AstNode delegate;
    private final int cellSizeXz;
    private final int cellSizeY;

    public InterpolatedF32Node(AstNode delegate, int cellSizeXz, int cellSizeY) {
        this.delegate = Objects.requireNonNull(delegate);
        this.cellSizeXz = cellSizeXz;
        this.cellSizeY = cellSizeY;
        assertReturnType();
    }

    public void assertReturnType() {
        Assertions.assertTrue(this.delegate.getReturnType() == ReturnType.F32, "input isn't F32: %d", this.delegate.getReturnType());
    }

    @Override
    public AstNode[] getChildren() {
        return new AstNode[]{this.delegate};
    }

    @Override
    public AstNode transform(AstTransformer transformer) {
        AstNode delegate = this.delegate.transform(transformer);
        if (this.delegate == delegate) {
            return transformer.transform(this);
        } else {
            return transformer.transform(new InterpolatedF32Node(delegate, this.cellSizeXz, this.cellSizeY));
        }
    }

    public AstNode getDelegate() {
        return delegate;
    }

    public int getCellSizeXz() {
        return cellSizeXz;
    }

    public int getCellSizeY() {
        return cellSizeY;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        InterpolatedF32Node that = (InterpolatedF32Node) o;
        return this.cellSizeXz == that.cellSizeXz && this.cellSizeY == that.cellSizeY && Objects.equals(delegate, that.delegate);
    }

    @Override
    public int hashCode() {
        int result = 1;

        result = 31 * result + this.getClass().hashCode();
        result = 31 * result + delegate.hashCode();
        result = 31 * result + Integer.hashCode(cellSizeXz);
        result = 31 * result + Integer.hashCode(cellSizeY);

        return result;
    }

    @Override
    public boolean relaxedEquals(AstNode o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        InterpolatedF32Node that = (InterpolatedF32Node) o;
        return this.cellSizeXz == that.cellSizeXz && this.cellSizeY == that.cellSizeY && delegate.relaxedEquals(that.delegate);
    }

    @Override
    public int relaxedHashCode() {
        int result = 1;

        result = 31 * result + this.getClass().hashCode();
        result = 31 * result + delegate.relaxedHashCode();
        result = 31 * result + Integer.hashCode(cellSizeXz);
        result = 31 * result + Integer.hashCode(cellSizeY);

        return result;
    }

    @Override
    public ReturnType getReturnType() {
        return ReturnType.F32;
    }

    @Override
    public @VariantAxes int getVariantAxes() {
        return this.delegate.getVariantAxes();
    }
}
