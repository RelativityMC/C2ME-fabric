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

package com.ishland.c2me.opts.dfc.common.ast.opto.passes;

import com.ishland.c2me.opts.dfc.common.ast.AstNode;
import com.ishland.c2me.opts.dfc.common.ast.AstTransformer;
import com.ishland.c2me.opts.dfc.common.ast.binary.AddNode;
import com.ishland.c2me.opts.dfc.common.ast.misc.ConstantF32Node;
import com.ishland.c2me.opts.dfc.common.ast.spline.SplineNormalNode;
import com.ishland.c2me.opts.dfc.common.gen.jvm.support.SplineSupport;
import net.minecraft.util.math.MathHelper;

public class SplineSpecialization implements AstTransformer {

    public static final SplineSpecialization INSTANCE = new SplineSpecialization();

    private SplineSpecialization() {
    }

    @Override
    public AstNode transform(AstNode astNode) {
        if (!(astNode instanceof SplineNormalNode spline)) {
            return astNode;
        }

        if (spline.values.length == 1) {
            if (spline.derivatives[0] == 0.0F) {
                return spline.values[0];
            }
            if (spline.derivatives[0] == 1.0F && spline.locations[0] == 0.0F) {
                return new AddNode(spline.values[0], spline.locationFunction);
            }
            if (spline.locationFunction instanceof ConstantF32Node location && allConstantValues(spline)) {
                return new ConstantF32Node(evaluate(spline, location.getValue()));
            }
            return astNode;
        }

        if (allConstantValues(spline)) {
            if (spline.locationFunction instanceof ConstantF32Node location) {
                return new ConstantF32Node(evaluate(spline, location.getValue()));
            }
            if (allDerivativesZero(spline) && allValuesEqual(spline)) {
                float value = ((ConstantF32Node) spline.values[0]).getValue();
                if (Float.isFinite(value) && value != 0.0F) {
                    return new ConstantF32Node(value);
                }
            }
        }

        return astNode;
    }

    private static boolean allConstantValues(SplineNormalNode spline) {
        for (AstNode value : spline.values) {
            if (!(value instanceof ConstantF32Node)) {
                return false;
            }
        }
        return true;
    }

    private static boolean allDerivativesZero(SplineNormalNode spline) {
        for (float derivative : spline.derivatives) {
            if (derivative != 0.0F) {
                return false;
            }
        }
        return true;
    }

    private static boolean allValuesEqual(SplineNormalNode spline) {
        int bits = Float.floatToRawIntBits(((ConstantF32Node) spline.values[0]).getValue());
        for (AstNode value : spline.values) {
            if (Float.floatToRawIntBits(((ConstantF32Node) value).getValue()) != bits) {
                return false;
            }
        }
        return true;
    }

    private static float evaluate(SplineNormalNode spline, float point) {
        float[] locations = spline.locations;
        int lastIndex = spline.values.length - 1;
        int range = SplineSupport.findRangeForLocation(locations, point);

        if (range < 0) {
            return SplineSupport.sampleOutsideRange(point, locations, constantValue(spline.values[0]), spline.derivatives, 0);
        }
        if (range == lastIndex) {
            return SplineSupport.sampleOutsideRange(point, locations, constantValue(spline.values[lastIndex]), spline.derivatives, lastIndex);
        }

        float x1 = locations[range];
        float x2 = locations[range + 1];
        float t = (point - x1) / (x2 - x1);
        float y1 = constantValue(spline.values[range]);
        float y2 = constantValue(spline.values[range + 1]);
        float a = spline.derivatives[range] * (x2 - x1) - (y2 - y1);
        float b = -spline.derivatives[range + 1] * (x2 - x1) + (y2 - y1);
        return MathHelper.lerp(t, y1, y2) + t * (1.0F - t) * MathHelper.lerp(t, a, b);
    }

    private static float constantValue(AstNode node) {
        return ((ConstantF32Node) node).getValue();
    }

}
