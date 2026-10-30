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
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.noise.FractalNoiseParameters;

import java.util.Objects;

public class GenericShiftedF32NoiseNode implements NoiseAstNode {
    public final AstNode inputX;
    public final AstNode inputY;
    public final AstNode inputZ;
    public final NoiseSource noise;

    public GenericShiftedF32NoiseNode(AstNode inputX, AstNode inputY, AstNode inputZ, RegistryEntry<FractalNoiseParameters> noise) {
        this(inputX, inputY, inputZ, new NoiseSource.Registry(noise));
    }

    public GenericShiftedF32NoiseNode(AstNode inputX, AstNode inputY, AstNode inputZ, NoiseSource noise) {
        this.inputX = Objects.requireNonNull(inputX);
        this.inputY = Objects.requireNonNull(inputY);
        this.inputZ = Objects.requireNonNull(inputZ);
        this.noise = Objects.requireNonNull(noise);
        this.assertType();
    }

    public void assertType() {
        Assertions.assertTrue(this.inputX.getReturnType() == ReturnType.F64, "inputX isn't F64: %s", this.inputX.getReturnType());
        Assertions.assertTrue(this.inputY.getReturnType() == ReturnType.F64, "inputY isn't F64: %s", this.inputY.getReturnType());
        Assertions.assertTrue(this.inputZ.getReturnType() == ReturnType.F64, "inputZ isn't F64: %s", this.inputZ.getReturnType());
    }

    @Override
    public AstNode[] getChildren() {
        return new AstNode[]{this.inputX, this.inputY, this.inputZ};
    }

    @Override
    public AstNode transform(AstTransformer transformer) {
        AstNode inputX = this.inputX.transform(transformer);
        AstNode inputY = this.inputY.transform(transformer);
        AstNode inputZ = this.inputZ.transform(transformer);
        if (inputX == this.inputX && inputY == this.inputY && inputZ == this.inputZ) {
            return transformer.transform(this);
        } else {
            return transformer.transform(new GenericShiftedF32NoiseNode(inputX, inputY, inputZ, this.noise));
        }
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        GenericShiftedF32NoiseNode that = (GenericShiftedF32NoiseNode) o;
        return inputX.equals(that.inputX) && inputY.equals(that.inputY) && inputZ.equals(that.inputZ) && noise.equals(that.noise);
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = 31 * result + inputX.hashCode();
        result = 31 * result + inputY.hashCode();
        result = 31 * result + inputZ.hashCode();
        result = 31 * result + noise.hashCode();
        return result;
    }

    @Override
    public boolean relaxedEquals(AstNode o) {
        if (o == null || getClass() != o.getClass()) return false;
        GenericShiftedF32NoiseNode that = (GenericShiftedF32NoiseNode) o;
        return inputX.relaxedEquals(that.inputX) && inputY.relaxedEquals(that.inputY) && inputZ.relaxedEquals(that.inputZ) && noise.equals(that.noise);
    }

    @Override
    public int relaxedHashCode() {
        int result = 1;
        result = 31 * result + inputX.relaxedHashCode();
        result = 31 * result + inputY.relaxedHashCode();
        result = 31 * result + inputZ.relaxedHashCode();
        result = 31 * result + noise.hashCode();
        return result;
    }

    @Override
    public ReturnType getReturnType() {
        return ReturnType.F32;
    }

    @Override
    public @VariantAxes int getVariantAxes() {
        return this.inputX.getVariantAxes() | this.inputY.getVariantAxes() | this.inputZ.getVariantAxes();
    }
}
