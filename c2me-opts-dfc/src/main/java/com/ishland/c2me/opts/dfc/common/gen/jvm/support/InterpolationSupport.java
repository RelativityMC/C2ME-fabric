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
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.noise.SamplingRegion;
import net.minecraft.world.gen.sampler.PooledSampleBuffer;
import net.minecraft.world.gen.sampler.Sampler;
import net.minecraft.world.gen.sampler.SamplingContext;

public final class InterpolationSupport {

    private InterpolationSupport() {
    }

    public static float sample(SamplingContext context, Sampler input, int cellSizeXz, int cellSizeY, int maskedAxes, int x, int y, int z) {
        boolean maskX = (maskedAxes & AstNode.VariantAxes.AXIS_X) != 0;
        boolean maskY = (maskedAxes & AstNode.VariantAxes.AXIS_Y) != 0;
        boolean maskZ = (maskedAxes & AstNode.VariantAxes.AXIS_Z) != 0;
        int xInCell = Math.floorMod(x, cellSizeXz);
        int yInCell = Math.floorMod(y, cellSizeY);
        int zInCell = Math.floorMod(z, cellSizeXz);
        if (xInCell == 0 && yInCell == 0 && zInCell == 0) {
            return input.sample(context,
                    maskX ? 0 : x,
                    maskY ? 0 : y,
                    maskZ ? 0 : z);
        }

        int x1 = maskX ? 0 : 1;
        int y1 = maskY ? 0 : 1;
        int z1 = maskZ ? 0 : 1;
        SamplingRegion volume = new SamplingRegion(x1 + 1, y1 + 1, z1 + 1,
                maskX ? 0 : x - xInCell,
                maskY ? 0 : y - yInCell,
                maskZ ? 0 : z - zInCell,
                cellSizeXz, cellSizeY, cellSizeXz);
        try (PooledSampleBuffer inputBuffer = context.allocateBufferFor(volume)) {
            input.fill(context, inputBuffer, volume);
            return MathHelper.lerp3(
                    (float) xInCell / cellSizeXz,
                    (float) yInCell / cellSizeY,
                    (float) zInCell / cellSizeXz,
                    inputBuffer.get(volume.getIndex(0, 0, 0)),
                    inputBuffer.get(volume.getIndex(x1, 0, 0)),
                    inputBuffer.get(volume.getIndex(0, y1, 0)),
                    inputBuffer.get(volume.getIndex(x1, y1, 0)),
                    inputBuffer.get(volume.getIndex(0, 0, z1)),
                    inputBuffer.get(volume.getIndex(x1, 0, z1)),
                    inputBuffer.get(volume.getIndex(0, y1, z1)),
                    inputBuffer.get(volume.getIndex(x1, y1, z1))
            );
        }
    }

}
