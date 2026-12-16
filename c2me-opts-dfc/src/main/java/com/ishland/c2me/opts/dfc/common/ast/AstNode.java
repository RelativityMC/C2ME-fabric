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

package com.ishland.c2me.opts.dfc.common.ast;

import org.intellij.lang.annotations.MagicConstant;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

public interface AstNode {

    AstNode[] getChildren();

    AstNode transform(AstTransformer transformer);

    // data to be created as fields in generated code are only compared by class type
    boolean relaxedEquals(AstNode o);

    int relaxedHashCode();

    ReturnType getReturnType();

    @VariantAxes
    int getVariantAxes();

    public enum ReturnType {
        F64,
        F32,
        ;
    }

    @Retention(RetentionPolicy.CLASS)
    @Target(ElementType.TYPE_USE)
    @MagicConstant(flags = {
            VariantAxes.AXIS_X,
            VariantAxes.AXIS_Y,
            VariantAxes.AXIS_Z,
            VariantAxes.AXIS_NONE,
            VariantAxes.AXIS_ALL,
    })
    public @interface VariantAxes {

        public static final int AXIS_X = 1;
        public static final int AXIS_Y = 2;
        public static final int AXIS_Z = 4;
        public static final int AXIS_NONE = 0;
        public static final int AXIS_ALL = 7;

    }

}
