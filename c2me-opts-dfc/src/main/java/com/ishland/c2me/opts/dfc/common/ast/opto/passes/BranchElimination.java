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
import com.ishland.c2me.opts.dfc.common.ast.misc.ConstantF32Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.ConstantF64Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.IntervalSelectF32Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.IntervalSelectF64Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.RangeChoiceF32Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.RangeChoiceF64Node;

public class BranchElimination implements AstTransformer {

    public static final BranchElimination INSTANCE = new BranchElimination();

    private BranchElimination() {
    }

    @Override
    public AstNode transform(AstNode astNode) {
        return switch (astNode) {
            case RangeChoiceF32Node rangeChoiceF32Node -> {
                if (rangeChoiceF32Node.input instanceof ConstantF32Node c) {
                    if (c.getValue() >= rangeChoiceF32Node.minInclusive && c.getValue() < rangeChoiceF32Node.maxExclusive) {
                        yield rangeChoiceF32Node.whenInRange;
                    } else {
                        yield rangeChoiceF32Node.whenOutOfRange;
                    }
                }

                if (rangeChoiceF32Node.whenInRange.equals(rangeChoiceF32Node.whenOutOfRange)) {
                    yield rangeChoiceF32Node.whenInRange;
                }

                yield rangeChoiceF32Node;
            }
            case RangeChoiceF64Node rangeChoiceF64Node -> {
                if (rangeChoiceF64Node.input instanceof ConstantF64Node c) {
                    if (c.getValue() >= rangeChoiceF64Node.minInclusive && c.getValue() < rangeChoiceF64Node.maxExclusive) {
                        yield rangeChoiceF64Node.whenInRange;
                    } else {
                        yield rangeChoiceF64Node.whenOutOfRange;
                    }
                }

                if (rangeChoiceF64Node.whenInRange.equals(rangeChoiceF64Node.whenOutOfRange)) {
                    yield rangeChoiceF64Node.whenInRange;
                }

                yield rangeChoiceF64Node;
            }
            case IntervalSelectF32Node intervalSelectF32Node -> {
                if (intervalSelectF32Node.input instanceof ConstantF32Node c) {
                    float[] thresholds = intervalSelectF32Node.thresholds;
                    for (int i = 0, thresholdsLength = thresholds.length; i < thresholdsLength; i++) {
                        float threshold = thresholds[i];
                        if (c.getValue() < threshold) {
                            yield intervalSelectF32Node.functions[i];
                        }
                    }
                    yield intervalSelectF32Node.functions[intervalSelectF32Node.functions.length - 1];
                }

                yield intervalSelectF32Node;
            }
            case IntervalSelectF64Node intervalSelectF64Node -> {
                if (intervalSelectF64Node.input instanceof ConstantF64Node c) {
                    double[] thresholds = intervalSelectF64Node.thresholds;
                    for (int i = 0, thresholdsLength = thresholds.length; i < thresholdsLength; i++) {
                        double threshold = thresholds[i];
                        if (c.getValue() < threshold) {
                            yield intervalSelectF64Node.functions[i];
                        }
                    }
                    yield intervalSelectF64Node.functions[intervalSelectF64Node.functions.length - 1];
                }

                yield intervalSelectF64Node;
            }
            default -> astNode;
        };
    }

}
