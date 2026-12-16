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

package com.ishland.c2me.opts.dfc.common.gen.jvm.support;

import com.ishland.c2me.opts.dfc.common.ast.AstNode;
import net.minecraft.util.math.noise.SamplingRegion;
import net.minecraft.world.gen.sampler.SampleBuffer;

public final class SliceSupport {

    private SliceSupport() {
    }

    public static void broadcast(SampleBuffer input, SamplingRegion inputRegion, SampleBuffer output, SamplingRegion region, int maskedAxes) {
        if (maskedAxes == AstNode.VariantAxes.AXIS_ALL) {
            output.fill(input.get(0));
            return;
        }

        int inputSizeY = inputRegion.sizeY();
        int inputSizeZ = inputRegion.sizeZ();
        boolean maskedX = (maskedAxes & AstNode.VariantAxes.AXIS_X) != 0;
        boolean maskedY = (maskedAxes & AstNode.VariantAxes.AXIS_Y) != 0;
        boolean maskedZ = (maskedAxes & AstNode.VariantAxes.AXIS_Z) != 0;
        int index = 0;

        for (int xCell = 0; xCell < region.sizeX(); xCell++) {
            int inputX = maskedX ? 0 : xCell;

            for (int zCell = 0; zCell < region.sizeZ(); zCell++) {
                int base = (inputX * inputSizeZ + (maskedZ ? 0 : zCell)) * inputSizeY;

                if (maskedY) {
                    output.fill(index, region.sizeY(), input.get(base));
                    index += region.sizeY();
                } else {
                    for (int yCell = 0; yCell < region.sizeY(); yCell++) {
                        output.set(index++, input.get(base + yCell));
                    }
                }
            }
        }
    }

}
