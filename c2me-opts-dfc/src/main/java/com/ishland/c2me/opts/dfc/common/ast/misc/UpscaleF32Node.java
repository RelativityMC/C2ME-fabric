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
import com.ishland.c2me.opts.dfc.common.gen.jvm.upscale.UpscaleMode;
import com.ishland.flowsched.util.Assertions;

import java.util.Objects;

public class UpscaleF32Node implements AstNode {

    private final AstNode delegate;
    private final UpscaleMode modeX;
    private final UpscaleMode modeY;
    private final UpscaleMode modeZ;
    private final int cellSizeX;
    private final int cellSizeY;
    private final int cellSizeZ;

    public UpscaleF32Node(AstNode delegate, UpscaleMode modeX, UpscaleMode modeY, UpscaleMode modeZ,
                          int cellSizeX, int cellSizeY, int cellSizeZ) {
        this.delegate = Objects.requireNonNull(delegate);
        this.modeX = Objects.requireNonNull(modeX);
        this.modeY = Objects.requireNonNull(modeY);
        this.modeZ = Objects.requireNonNull(modeZ);
        this.cellSizeX = cellSizeX;
        this.cellSizeY = cellSizeY;
        this.cellSizeZ = cellSizeZ;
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
            return transformer.transform(new UpscaleF32Node(delegate, this.modeX, this.modeY, this.modeZ, this.cellSizeX, this.cellSizeY, this.cellSizeZ));
        }
    }

    public AstNode getDelegate() {
        return this.delegate;
    }

    public UpscaleMode getModeX() {
        return this.modeX;
    }

    public UpscaleMode getModeY() {
        return this.modeY;
    }

    public UpscaleMode getModeZ() {
        return this.modeZ;
    }

    public int getCellSizeX() {
        return this.cellSizeX;
    }

    public int getCellSizeY() {
        return this.cellSizeY;
    }

    public int getCellSizeZ() {
        return this.cellSizeZ;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UpscaleF32Node that = (UpscaleF32Node) o;
        return this.cellSizeX == that.cellSizeX && this.cellSizeY == that.cellSizeY && this.cellSizeZ == that.cellSizeZ
                && this.modeX == that.modeX && this.modeY == that.modeY && this.modeZ == that.modeZ
                && Objects.equals(this.delegate, that.delegate);
    }

    @Override
    public int hashCode() {
        int result = 1;

        result = 31 * result + this.getClass().hashCode();
        result = 31 * result + this.delegate.hashCode();
        result = 31 * result + this.modeX.hashCode();
        result = 31 * result + this.modeY.hashCode();
        result = 31 * result + this.modeZ.hashCode();
        result = 31 * result + Integer.hashCode(this.cellSizeX);
        result = 31 * result + Integer.hashCode(this.cellSizeY);
        result = 31 * result + Integer.hashCode(this.cellSizeZ);

        return result;
    }

    @Override
    public boolean relaxedEquals(AstNode o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UpscaleF32Node that = (UpscaleF32Node) o;
        return this.cellSizeX == that.cellSizeX && this.cellSizeY == that.cellSizeY && this.cellSizeZ == that.cellSizeZ
                && this.modeX == that.modeX && this.modeY == that.modeY && this.modeZ == that.modeZ
                && this.delegate.relaxedEquals(that.delegate);
    }

    @Override
    public int relaxedHashCode() {
        int result = 1;

        result = 31 * result + this.getClass().hashCode();
        result = 31 * result + this.delegate.relaxedHashCode();
        result = 31 * result + this.modeX.hashCode();
        result = 31 * result + this.modeY.hashCode();
        result = 31 * result + this.modeZ.hashCode();
        result = 31 * result + Integer.hashCode(this.cellSizeX);
        result = 31 * result + Integer.hashCode(this.cellSizeY);
        result = 31 * result + Integer.hashCode(this.cellSizeZ);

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
