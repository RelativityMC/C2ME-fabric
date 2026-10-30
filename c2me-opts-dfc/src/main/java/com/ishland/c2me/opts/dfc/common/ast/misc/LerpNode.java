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

public class LerpNode implements AstNode {

    public final AstNode delta;
    public final AstNode start;
    public final AstNode end;
    private final ReturnType returnType;

    public LerpNode(AstNode delta, AstNode start, AstNode end) {
        this.delta = Objects.requireNonNull(delta);
        this.start = Objects.requireNonNull(start);
        this.end = Objects.requireNonNull(end);
        assertType();
        this.returnType = this.delta.getReturnType();
    }

    public void assertType() {
        Assertions.assertTrue(
                this.delta.getReturnType() == this.start.getReturnType() && this.start.getReturnType() == this.end.getReturnType(),
                "types aren't the same: delta=%s, start=%s, end=%s",
                this.delta.getReturnType(), this.start.getReturnType(), this.end.getReturnType()
        );
    }

    @Override
    public AstNode[] getChildren() {
        return new AstNode[]{this.delta, this.start, this.end};
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        LerpNode that = (LerpNode) o;
        return Objects.equals(delta, that.delta) &&
                Objects.equals(start, that.start) &&
                Objects.equals(end, that.end);
    }

    @Override
    public int hashCode() {
        int result = 1;

        result = 31 * result + this.getClass().hashCode();
        result = 31 * result + delta.hashCode();
        result = 31 * result + start.hashCode();
        result = 31 * result + end.hashCode();

        return result;
    }

    @Override
    public AstNode transform(AstTransformer transformer) {
        AstNode transformedDelta = this.delta.transform(transformer);
        AstNode transformedStart = this.start.transform(transformer);
        AstNode transformedEnd = this.end.transform(transformer);
        if (transformedDelta == this.delta && transformedStart == this.start && transformedEnd == this.end) {
            return transformer.transform(this);
        } else {
            return transformer.transform(new LerpNode(transformedDelta, transformedStart, transformedEnd));
        }
    }

    @Override
    public boolean relaxedEquals(AstNode o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        LerpNode that = (LerpNode) o;
        return delta.relaxedEquals(that.delta) &&
                start.relaxedEquals(that.start) &&
                end.relaxedEquals(that.end);
    }

    @Override
    public int relaxedHashCode() {
        int result = 1;

        result = 31 * result + this.getClass().hashCode();
        result = 31 * result + delta.relaxedHashCode();
        result = 31 * result + start.relaxedHashCode();
        result = 31 * result + end.relaxedHashCode();

        return result;
    }

    @Override
    public ReturnType getReturnType() {
        return this.returnType;
    }

    @Override
    public @VariantAxes int getVariantAxes() {
        return this.delta.getVariantAxes() | this.start.getVariantAxes() | this.end.getVariantAxes();
    }
}
