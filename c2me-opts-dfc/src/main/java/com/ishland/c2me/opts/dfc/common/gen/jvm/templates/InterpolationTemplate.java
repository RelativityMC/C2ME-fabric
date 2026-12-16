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

package com.ishland.c2me.opts.dfc.common.gen.jvm.templates;

import com.ishland.c2me.opts.dfc.common.ast.AstNode;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.noise.SamplingRegion;
import net.minecraft.world.gen.sampler.PooledSampleBuffer;
import net.minecraft.world.gen.sampler.SampleBuffer;
import net.minecraft.world.gen.sampler.Sampler;
import net.minecraft.world.gen.sampler.SamplingContext;

public final class InterpolationTemplate {

    private InterpolationTemplate() {
    }

    static int cellSizeXz() {
        throw new AbstractMethodError();
    }

    static int cellSizeY() {
        throw new AbstractMethodError();
    }

    static float cellSizeXzInv() {
        throw new AbstractMethodError();
    }

    static float cellSizeYInv() {
        throw new AbstractMethodError();
    }

    static int maskedAxes() {
        throw new AbstractMethodError();
    }

    public static void fill(SamplingContext context, Sampler input, SampleBuffer output, SamplingRegion region) {
        if (maskedAxes() == 0
                && (region.stepBlockX() == cellSizeXz() || region.sizeX() == 1)
                && (region.stepBlockY() == cellSizeY() || region.sizeY() == 1)
                && (region.stepBlockZ() == cellSizeXz() || region.sizeZ() == 1)
                && Math.floorMod(region.minBlockX(), cellSizeXz()) == 0
                && Math.floorMod(region.minBlockY(), cellSizeY()) == 0
                && Math.floorMod(region.minBlockZ(), cellSizeXz()) == 0) {
            input.fill(context, output, region);
        } else if (region.stepBlockX() == 1 && region.stepBlockY() == 1 && region.stepBlockZ() == 1) {
            fillContiguous(context, input, output, region);
        } else {
            fillStepped(context, input, output, region);
        }
    }

    private static void fillStepped(SamplingContext context, Sampler input, SampleBuffer output, SamplingRegion region) {
        SamplingRegion blockVolume = new SamplingRegion(
                region.sizeX() * region.stepBlockX(),
                region.sizeY() * region.stepBlockY(),
                region.sizeZ() * region.stepBlockZ(),
                region.minBlockX(),
                region.minBlockY(),
                region.minBlockZ(),
                1,
                1,
                1
        );

        try (PooledSampleBuffer blockBuffer = context.allocateBufferFor(blockVolume)) {
            fillContiguous(context, input, blockBuffer, blockVolume);

            for (int z = 0; z < region.sizeZ(); z++) {
                for (int x = 0; x < region.sizeX(); x++) {
                    for (int y = 0; y < region.sizeY(); y++) {
                        float value = blockBuffer.get(blockVolume.getIndex(x * region.stepBlockX(), y * region.stepBlockY(), z * region.stepBlockZ()));
                        output.set(region.getIndex(x, y, z), value);
                    }
                }
            }
        }
    }

    private static void fillContiguous(SamplingContext context, Sampler input, SampleBuffer output, SamplingRegion region) {
        int minCellX = MathHelper.floorDiv(region.minBlockX(), cellSizeXz());
        int minCellY = MathHelper.floorDiv(region.minBlockY(), cellSizeY());
        int minCellZ = MathHelper.floorDiv(region.minBlockZ(), cellSizeXz());
        int maxCellX = MathHelper.floorDiv(region.maxBlockX(), cellSizeXz());
        int maxCellY = MathHelper.floorDiv(region.maxBlockY(), cellSizeY());
        int maxCellZ = MathHelper.floorDiv(region.maxBlockZ(), cellSizeXz());
        int cellCountX = maxCellX - minCellX + 1;
        int cellCountY = maxCellY - minCellY + 1;
        int cellCountZ = maxCellZ - minCellZ + 1;
        int maskedAxes = maskedAxes();
        SamplingRegion cellVolume = new SamplingRegion(
                (maskedAxes & AstNode.VariantAxes.AXIS_X) != 0 ? 1
                        : Math.floorMod(region.maxBlockX(), cellSizeXz()) == 0 ? cellCountX : cellCountX + 1,
                (maskedAxes & AstNode.VariantAxes.AXIS_Y) != 0 ? 1
                        : Math.floorMod(region.maxBlockY(), cellSizeY()) == 0 ? cellCountY : cellCountY + 1,
                (maskedAxes & AstNode.VariantAxes.AXIS_Z) != 0 ? 1
                        : Math.floorMod(region.maxBlockZ(), cellSizeXz()) == 0 ? cellCountZ : cellCountZ + 1,
                (maskedAxes & AstNode.VariantAxes.AXIS_X) != 0 ? 0 : minCellX * cellSizeXz(),
                (maskedAxes & AstNode.VariantAxes.AXIS_Y) != 0 ? 0 : minCellY * cellSizeY(),
                (maskedAxes & AstNode.VariantAxes.AXIS_Z) != 0 ? 0 : minCellZ * cellSizeXz(),
                cellSizeXz(),
                cellSizeY(),
                cellSizeXz()
        );

        try (PooledSampleBuffer cellBuffer = context.allocateBufferFor(cellVolume)) {
            input.fill(context, cellBuffer, cellVolume);

            if (maskedAxes == 0 && isCellAligned(region)) {
                fillCellsAligned(output, region, cellVolume, cellBuffer);
                return;
            }

            for (int cellZ = 0; cellZ < cellCountZ; cellZ++) {
                int nextCellZ = Math.min(cellZ + 1, cellVolume.sizeZ() - 1);

                for (int cellX = 0; cellX < cellCountX; cellX++) {
                    int nextCellX = Math.min(cellX + 1, cellVolume.sizeX() - 1);
                    float v000 = cellBuffer.get(cellVolume.getIndex(cellX, 0, cellZ));
                    float v100 = cellBuffer.get(cellVolume.getIndex(nextCellX, 0, cellZ));
                    float v001 = cellBuffer.get(cellVolume.getIndex(cellX, 0, nextCellZ));
                    float v101 = cellBuffer.get(cellVolume.getIndex(nextCellX, 0, nextCellZ));

                    for (int cellY = 0; cellY < cellCountY; cellY++) {
                        int nextCellY = Math.min(cellY + 1, cellVolume.sizeY() - 1);
                        float v010 = cellBuffer.get(cellVolume.getIndex(cellX, nextCellY, cellZ));
                        float v110 = cellBuffer.get(cellVolume.getIndex(nextCellX, nextCellY, cellZ));
                        float v011 = cellBuffer.get(cellVolume.getIndex(cellX, nextCellY, nextCellZ));
                        float v111 = cellBuffer.get(cellVolume.getIndex(nextCellX, nextCellY, nextCellZ));
                        interpolate(output, region, cellVolume,
                                cellX, cellY, cellZ, v000, v100, v010, v110, v001, v101, v011, v111);
                        v000 = v010;
                        v100 = v110;
                        v001 = v011;
                        v101 = v111;
                    }
                }
            }
        }
    }

    private static boolean isCellAligned(SamplingRegion region) {
        return cellSizeXz() > 1 && cellSizeY() > 1
                && Math.floorMod(region.minBlockX(), cellSizeXz()) == 0
                && Math.floorMod(region.minBlockY(), cellSizeY()) == 0
                && Math.floorMod(region.minBlockZ(), cellSizeXz()) == 0
                && region.sizeX() % cellSizeXz() == 0
                && region.sizeY() % cellSizeY() == 0
                && region.sizeZ() % cellSizeXz() == 0;
    }

    private static void fillCellsAligned(SampleBuffer output, SamplingRegion region, SamplingRegion cellVolume,
                                         SampleBuffer cellBuffer) {
        float cellSizeXzInv = cellSizeXzInv();
        float cellSizeYInv = cellSizeYInv();
        int cellsX = region.sizeX() / cellSizeXz();
        int cellsY = region.sizeY() / cellSizeY();
        int cellsZ = region.sizeZ() / cellSizeXz();
        int sizeX = region.sizeX();
        int sizeY = region.sizeY();

        for (int cellZ = 0; cellZ < cellsZ; cellZ++) {
            int nextCellZ = cellZ + 1;

            for (int cellX = 0; cellX < cellsX; cellX++) {
                int nextCellX = cellX + 1;
                float v000 = cellBuffer.get(cellVolume.getIndex(cellX, 0, cellZ));
                float v100 = cellBuffer.get(cellVolume.getIndex(nextCellX, 0, cellZ));
                float v001 = cellBuffer.get(cellVolume.getIndex(cellX, 0, nextCellZ));
                float v101 = cellBuffer.get(cellVolume.getIndex(nextCellX, 0, nextCellZ));

                for (int cellY = 0; cellY < cellsY; cellY++) {
                    int nextCellY = cellY + 1;
                    float v010 = cellBuffer.get(cellVolume.getIndex(cellX, nextCellY, cellZ));
                    float v110 = cellBuffer.get(cellVolume.getIndex(nextCellX, nextCellY, cellZ));
                    float v011 = cellBuffer.get(cellVolume.getIndex(cellX, nextCellY, nextCellZ));
                    float v111 = cellBuffer.get(cellVolume.getIndex(nextCellX, nextCellY, nextCellZ));
                    int outY = cellY * cellSizeY();

                    for (int z = 0; z < cellSizeXz(); z++) {
                        float alphaZ = z * cellSizeXzInv;
                        float v00 = MathHelper.lerp(alphaZ, v000, v001);
                        float v01 = MathHelper.lerp(alphaZ, v010, v011);
                        float v10 = MathHelper.lerp(alphaZ, v100, v101);
                        float v11 = MathHelper.lerp(alphaZ, v110, v111);
                        int outZ = cellZ * cellSizeXz() + z;

                        for (int x = 0; x < cellSizeXz(); x++) {
                            float alphaX = x * cellSizeXzInv;
                            float v0 = MathHelper.lerp(alphaX, v00, v10);
                            float v1 = MathHelper.lerp(alphaX, v01, v11);
                            float valueStep = (v1 - v0) * cellSizeYInv;
                            float value = v0 + valueStep * 0.0F; // heard you like signed zeroes
                            int index = ((cellX * cellSizeXz() + x) + outZ * sizeX) * sizeY + outY;
                            int count = cellSizeY();
                            for (int y = 0; y < count; y++) {
                                output.set(index + y, value);
                                value += valueStep;
                            }
                        }
                    }

                    v000 = v010;
                    v100 = v110;
                    v001 = v011;
                    v101 = v111;
                }
            }
        }
    }

    private static void interpolate(SampleBuffer output, SamplingRegion outputRegion, SamplingRegion inputRegion,
                                    int cellX, int cellY, int cellZ,
                                    float a000, float a100, float a010, float a110,
                                    float a001, float a101, float a011, float a111) {
        float cellSizeXzInv = cellSizeXzInv();
        float cellSizeYInv = cellSizeYInv();
        int cellOutputX = inputRegion.translateX(cellX) - outputRegion.minBlockX();
        int cellOutputY = inputRegion.translateY(cellY) - outputRegion.minBlockY();
        int cellOutputZ = inputRegion.translateZ(cellZ) - outputRegion.minBlockZ();
        int x0 = Math.max(0, -cellOutputX);
        int y0 = Math.max(0, -cellOutputY);
        int z0 = Math.max(0, -cellOutputZ);
        int x1 = Math.min(cellSizeXz(), outputRegion.sizeX() - cellOutputX) - 1;
        int y1 = Math.min(cellSizeY(), outputRegion.sizeY() - cellOutputY) - 1;
        int z1 = Math.min(cellSizeXz(), outputRegion.sizeZ() - cellOutputZ) - 1;

        if (x0 == 0 && y0 == 0 && z0 == 0 && x1 == cellSizeXz() - 1 && y1 == cellSizeY() - 1 && z1 == cellSizeXz() - 1) {
            for (int z = 0; z < cellSizeXz(); z++) {
                int outputZ = cellOutputZ + z;
                float alphaZ = z * cellSizeXzInv;
                float v00 = MathHelper.lerp(alphaZ, a000, a001);
                float v01 = MathHelper.lerp(alphaZ, a010, a011);
                float v10 = MathHelper.lerp(alphaZ, a100, a101);
                float v11 = MathHelper.lerp(alphaZ, a110, a111);

                for (int x = 0; x < cellSizeXz(); x++) {
                    float alphaX = x * cellSizeXzInv;
                    float v0 = MathHelper.lerp(alphaX, v00, v10);
                    float v1 = MathHelper.lerp(alphaX, v01, v11);
                    float valueStep = (v1 - v0) * cellSizeYInv;
                    float value = v0 + valueStep * 0.0F;
                    int outputIndex = outputRegion.getIndex(cellOutputX + x, cellOutputY, outputZ);
                    int count = cellSizeY();

                    for (int y = 0; y < count; y++) {
                        output.set(outputIndex + y, value);
                        value += valueStep;
                    }
                }
            }
            return;
        }

        for (int z = z0; z <= z1; z++) {
            int outputZ = cellOutputZ + z;
            float alphaZ = z * cellSizeXzInv;
            float v00 = MathHelper.lerp(alphaZ, a000, a001);
            float v01 = MathHelper.lerp(alphaZ, a010, a011);
            float v10 = MathHelper.lerp(alphaZ, a100, a101);
            float v11 = MathHelper.lerp(alphaZ, a110, a111);

            for (int x = x0; x <= x1; x++) {
                int outputX = cellOutputX + x;
                float alphaX = x * cellSizeXzInv;
                float v0 = MathHelper.lerp(alphaX, v00, v10);
                float v1 = MathHelper.lerp(alphaX, v01, v11);
                float valueStep = (v1 - v0) * cellSizeYInv;
                float value = v0 + valueStep * y0;
                int outputIndex = outputRegion.getIndex(outputX, cellOutputY + y0, outputZ);

                for (int y = y0; y <= y1; y++) {
                    output.set(outputIndex++, value);
                    value += valueStep;
                }
            }
        }
    }

}
