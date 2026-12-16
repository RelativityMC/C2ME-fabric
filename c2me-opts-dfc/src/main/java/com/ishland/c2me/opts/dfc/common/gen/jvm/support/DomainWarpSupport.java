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
import com.ishland.c2me.opts.dfc.common.ast.meta.Axis;
import net.minecraft.util.math.noise.SamplingRegion;
import net.minecraft.world.gen.sampler.PooledSampleBuffer;
import net.minecraft.world.gen.sampler.SampleBuffer;
import net.minecraft.world.gen.sampler.Sampler;
import net.minecraft.world.gen.sampler.SamplingContext;

public final class DomainWarpSupport {

    private DomainWarpSupport() {
    }

    public static void fill(SamplingContext context, Sampler input, SampleBuffer output, SamplingRegion region,
                            Sampler offsetX, Sampler offsetY, Sampler offsetZ,
                            int inputInvariantAxes, int offsetXInvariantAxes, int offsetYInvariantAxes, int offsetZInvariantAxes) {
        boolean useX = (inputInvariantAxes & AstNode.VariantAxes.AXIS_X) == 0;
        boolean useY = (inputInvariantAxes & AstNode.VariantAxes.AXIS_Y) == 0;
        boolean useZ = (inputInvariantAxes & AstNode.VariantAxes.AXIS_Z) == 0;
        int volume = region.getVolume();
        int[] coords = new int[volume * 3];
        if (useX) {
            gather(context, output, region, offsetX, coords, Axis.X, offsetXInvariantAxes);
        }
        if (useY) {
            gather(context, output, region, offsetY, coords, Axis.Y, offsetYInvariantAxes);
        }
        if (useZ) {
            gather(context, output, region, offsetZ, coords, Axis.Z, offsetZInvariantAxes);
        }

        int minX = useX ? Integer.MAX_VALUE : 0;
        int maxX = useX ? Integer.MIN_VALUE : 0;
        int minY = useY ? Integer.MAX_VALUE : 0;
        int maxY = useY ? Integer.MIN_VALUE : 0;
        int minZ = useZ ? Integer.MAX_VALUE : 0;
        int maxZ = useZ ? Integer.MIN_VALUE : 0;
        for (int i = 0; i < volume; i++) {
            int x = coords[i * 3];
            int y = coords[i * 3 + 1];
            int z = coords[i * 3 + 2];
            if (x < minX) minX = x;
            if (x > maxX) maxX = x;
            if (y < minY) minY = y;
            if (y > maxY) maxY = y;
            if (z < minZ) minZ = z;
            if (z > maxZ) maxZ = z;
        }

        long sizeX = useX ? (long) maxX - minX + 1L : 1L;
        long sizeY = useY ? (long) maxY - minY + 1L : 1L;
        long sizeZ = useZ ? (long) maxZ - minZ + 1L : 1L;

        if (isWarpRegionTooBig(sizeX, sizeY, sizeZ, volume)) {
            for (int i = 0; i < volume; i++) {
                output.set(i, input.sample(context, coords[i * 3], coords[i * 3 + 1], coords[i * 3 + 2]));
            }
            return;
        }

        SamplingRegion inputRegion = new SamplingRegion((int) sizeX, (int) sizeY, (int) sizeZ,
                useX ? minX : 0, useY ? minY : 0, useZ ? minZ : 0, 1, 1, 1);
        try (PooledSampleBuffer buffer = context.allocateBufferFor(inputRegion)) {
            input.fill(context, buffer, inputRegion);
            for (int i = 0; i < volume; i++) {
                int index = inputRegion.getIndex(coords[i * 3] - (useX ? minX : 0),
                        coords[i * 3 + 1] - (useY ? minY : 0),
                        coords[i * 3 + 2] - (useZ ? minZ : 0));
                output.set(i, buffer.get(index));
            }
        }
    }

    public static void fillTranslate(SamplingContext context, Sampler input, SampleBuffer output, SamplingRegion region,
                                     int offsetX, int offsetY, int offsetZ, int inputInvariantAxes) {
        boolean useX = (inputInvariantAxes & AstNode.VariantAxes.AXIS_X) == 0;
        boolean useY = (inputInvariantAxes & AstNode.VariantAxes.AXIS_Y) == 0;
        boolean useZ = (inputInvariantAxes & AstNode.VariantAxes.AXIS_Z) == 0;
        SamplingRegion translatedRegion = new SamplingRegion(
                useX ? region.sizeX() : 1,
                useY ? region.sizeY() : 1,
                useZ ? region.sizeZ() : 1,
                useX ? region.minBlockX() + offsetX : 0,
                useY ? region.minBlockY() + offsetY : 0,
                useZ ? region.minBlockZ() + offsetZ : 0,
                region.stepBlockX(), region.stepBlockY(), region.stepBlockZ()
        );
        if (useX && useY && useZ) {
            input.fill(context, output, translatedRegion);
            return;
        }

        try (PooledSampleBuffer buffer = context.allocateBufferFor(translatedRegion)) {
            input.fill(context, buffer, translatedRegion);
            SliceSupport.broadcast(buffer, translatedRegion, output, region, inputInvariantAxes);
        }
    }

    private static boolean isWarpRegionTooBig(long sizeX, long sizeY, long sizeZ, int volume) {
        try {
            long valueCount = Math.multiplyExact(Math.multiplyExact(sizeX, sizeY), sizeZ);
            return valueCount > 2147483647L || valueCount > (long) volume * 16L;
        } catch (ArithmeticException e) {
            return true;
        }
    }

    private static void gather(SamplingContext context, SampleBuffer scratch, SamplingRegion region,
                               Sampler sampler, int[] coords, Axis axis, int invariantAxes) {
        SamplingRegion childRegion = collapse(region, invariantAxes);
        sampler.fill(context, scratch, childRegion);
        int sizeX = region.sizeX();
        int sizeY = region.sizeY();
        int sizeZ = region.sizeZ();
        int childSizeY = childRegion.sizeY();
        int childSizeZ = childRegion.sizeZ();
        boolean invariantX = (invariantAxes & AstNode.VariantAxes.AXIS_X) != 0;
        boolean invariantY = (invariantAxes & AstNode.VariantAxes.AXIS_Y) != 0;
        boolean invariantZ = (invariantAxes & AstNode.VariantAxes.AXIS_Z) != 0;
        int slot = axis.ordinal();
        int i = 0;
        for (int x = 0; x < sizeX; x++) {
            int childX = invariantX ? 0 : x;
            int blockX = region.translateX(x);
            for (int z = 0; z < sizeZ; z++) {
                int childZ = invariantZ ? 0 : z;
                int blockZ = region.translateZ(z);
                int childBase = (childX * childSizeZ + childZ) * childSizeY;
                for (int y = 0; y < sizeY; y++, i++) {
                    int childY = invariantY ? 0 : y;
                    int block = switch (axis) {
                        case X -> blockX;
                        case Y -> region.translateY(y);
                        case Z -> blockZ;
                    };
                    coords[i * 3 + slot] = block + (int) scratch.get(childBase + childY);
                }
            }
        }
    }

    private static SamplingRegion collapse(SamplingRegion region, int invariantAxes) {
        if (invariantAxes == 0) {
            return region;
        }
        return new SamplingRegion(
                (invariantAxes & AstNode.VariantAxes.AXIS_X) != 0 ? 1 : region.sizeX(),
                (invariantAxes & AstNode.VariantAxes.AXIS_Y) != 0 ? 1 : region.sizeY(),
                (invariantAxes & AstNode.VariantAxes.AXIS_Z) != 0 ? 1 : region.sizeZ(),
                (invariantAxes & AstNode.VariantAxes.AXIS_X) != 0 ? 0 : region.minBlockX(),
                (invariantAxes & AstNode.VariantAxes.AXIS_Y) != 0 ? 0 : region.minBlockY(),
                (invariantAxes & AstNode.VariantAxes.AXIS_Z) != 0 ? 0 : region.minBlockZ(),
                region.stepBlockX(), region.stepBlockY(), region.stepBlockZ()
        );
    }

}
