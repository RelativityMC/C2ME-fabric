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

package com.ishland.c2me.opts.dfc.common.gen.jvm.upscale;

import com.ishland.c2me.opts.dfc.common.ast.AstNode;
import com.ishland.c2me.opts.dfc.common.gen.jvm.support.UpscaleAxisMapping;
import net.minecraft.util.math.noise.SamplingRegion;
import net.minecraft.world.gen.sampler.PooledSampleBuffer;
import net.minecraft.world.gen.sampler.SampleBuffer;
import net.minecraft.world.gen.sampler.Sampler;
import net.minecraft.world.gen.sampler.SamplingContext;

public final class UpscaleTemplate {

    private static UpscaleMode modeX() {
        throw new AbstractMethodError();
    }

    private static UpscaleMode modeY() {
        throw new AbstractMethodError();
    }

    private static UpscaleMode modeZ() {
        throw new AbstractMethodError();
    }

    private static int cellSizeX() {
        throw new AbstractMethodError();
    }

    private static int cellSizeY() {
        throw new AbstractMethodError();
    }

    private static int cellSizeZ() {
        throw new AbstractMethodError();
    }

    private static int samplesX() {
        throw new AbstractMethodError();
    }

    private static int samplesY() {
        throw new AbstractMethodError();
    }

    private static int samplesZ() {
        throw new AbstractMethodError();
    }

    private static boolean linearX() {
        throw new AbstractMethodError();
    }

    private static boolean linearY() {
        throw new AbstractMethodError();
    }

    private static boolean linearZ() {
        throw new AbstractMethodError();
    }

    private static int maskedAxes() {
        throw new AbstractMethodError();
    }

    private static int cellSizeOutX() {
        throw new AbstractMethodError();
    }

    private static int cellSizeOutY() {
        throw new AbstractMethodError();
    }

    private static int cellSizeOutZ() {
        throw new AbstractMethodError();
    }

    private static float[] weightsX() {
        throw new AbstractMethodError();
    }

    private static float[] weightsY() {
        throw new AbstractMethodError();
    }

    private static float[] weightsZ() {
        throw new AbstractMethodError();
    }

    private static boolean fullX() {
        throw new AbstractMethodError();
    }

    private static boolean fullY() {
        throw new AbstractMethodError();
    }

    private static boolean fullZ() {
        throw new AbstractMethodError();
    }

    private static boolean nearestX() {
        throw new AbstractMethodError();
    }

    private static boolean nearestY() {
        throw new AbstractMethodError();
    }

    private static boolean nearestZ() {
        throw new AbstractMethodError();
    }

    private static void fillFull2(SampleBuffer output, SamplingRegion outputRegion, SampleBuffer input, SamplingRegion inputRegion,
                                  UpscaleAxisMapping mappingX, UpscaleAxisMapping mappingY, UpscaleAxisMapping mappingZ) {
        final int cellSizeX = cellSizeOutX();
        final int cellSizeY = cellSizeOutY();
        final int cellSizeZ = cellSizeOutZ();
        final float cellSizeYInv = 1.0F / cellSizeY;
        final int outputSizeX = outputRegion.sizeX();
        final int outputSizeY = outputRegion.sizeY();
        final int outputSizeZ = outputRegion.sizeZ();
        final int outputStrideX = outputRegion.getStrideX();
        final int outputStrideZ = outputRegion.getStrideZ();
        final int inputSizeX = inputRegion.sizeX();
        final int inputSizeY = inputRegion.sizeY();
        final int inputSizeZ = inputRegion.sizeZ();
        final int inputStrideX = inputRegion.getStrideX();
        final int inputStrideZ = inputRegion.getStrideZ();
        final float[] outputElems = output.getElems();
        final float[] inputElems = input.getElems();
        final float[] weightsX = weightsX();
        final float[] weightsY = weightsY();
        final float[] weightsZ = weightsZ();

        for (int cellZ = 0; cellZ < mappingZ.cellOutputCount(); cellZ++) {
            final int cellOutputZ = fullZ() ? cellZ * cellSizeZ : mappingZ.minCellOutput() + cellZ * cellSizeZ;
            final int sampleZ0 = Math.min(cellZ, inputSizeZ - 1);
            final int sampleZ1 = Math.min(cellZ + 1, inputSizeZ - 1);
            final int zOut = cellOutputZ * outputStrideZ;
            final int z0 = fullZ() ? 0 : Math.max(0, -cellOutputZ);
            final int z1 = fullZ() ? cellSizeZ - 1 : Math.min(cellSizeZ, outputSizeZ - cellOutputZ) - 1;

            for (int cellX = 0; cellX < mappingX.cellOutputCount(); cellX++) {
                final int cellOutputX = fullX() ? cellX * cellSizeX : mappingX.minCellOutput() + cellX * cellSizeX;
                final int sampleX0 = Math.min(cellX, inputSizeX - 1);
                final int sampleX1 = Math.min(cellX + 1, inputSizeX - 1);
                final int xOut = cellOutputX * outputStrideX;
                final int x0 = fullX() ? 0 : Math.max(0, -cellOutputX);
                final int x1 = fullX() ? cellSizeX - 1 : Math.min(cellSizeX, outputSizeX - cellOutputX) - 1;
                final int c00 = sampleZ0 * inputStrideZ + sampleX0 * inputStrideX;
                final int c10 = sampleZ0 * inputStrideZ + sampleX1 * inputStrideX;
                final int c01 = sampleZ1 * inputStrideZ + sampleX0 * inputStrideX;
                final int c11 = sampleZ1 * inputStrideZ + sampleX1 * inputStrideX;

                final int sampleY1 = Math.min(1, inputSizeY - 1);
                float s00 = inputElems[c00];
                float s01 = inputElems[c00 + sampleY1];
                float s02 = inputElems[c01];
                float s03 = inputElems[c01 + sampleY1];
                float s10 = inputElems[c10];
                float s11 = inputElems[c10 + sampleY1];
                float s12 = inputElems[c11];
                float s13 = inputElems[c11 + sampleY1];

                for (int cellY = 0; cellY < mappingY.cellOutputCount(); cellY++) {
                    final int cellOutputY = fullY() ? cellY * cellSizeY : mappingY.minCellOutput() + cellY * cellSizeY;
                    final int y0 = fullY() ? 0 : Math.max(0, -cellOutputY);
                    final int y1 = fullY() ? cellSizeY - 1 : Math.min(cellSizeY, outputSizeY - cellOutputY) - 1;

                    if (cellY != 0) {
                        final int newSampleY = Math.min(cellY + 1, inputSizeY - 1);
                        s00 = s01;
                        s01 = inputElems[c00 + newSampleY];
                        s02 = s03;
                        s03 = inputElems[c01 + newSampleY];
                        s10 = s11;
                        s11 = inputElems[c10 + newSampleY];
                        s12 = s13;
                        s13 = inputElems[c11 + newSampleY];
                    }

                    int lineBase = xOut + zOut + cellOutputY;
                    final boolean yFull = y0 == 0 && y1 == cellSizeY - 1;
                    for (int xx = x0; xx <= x1; xx++) {
                        final float wx0 = weightsX[xx * 2];
                        final float wx1 = weightsX[xx * 2 + 1];
                        final float x00 = wx0 * s00 + wx1 * s10;
                        final float x01 = wx0 * s01 + wx1 * s11;
                        final float x02 = wx0 * s02 + wx1 * s12;
                        final float x03 = wx0 * s03 + wx1 * s13;

                        int lineIndex = lineBase + z0 * outputStrideZ + xx * outputStrideX;
                        for (int z = z0; z <= z1; z++) {
                            final float wz0 = weightsZ[z * 2];
                            final float wz1 = weightsZ[z * 2 + 1];
                            final float v0 = wz0 * x00 + wz1 * x02;
                            final float v1 = wz0 * x01 + wz1 * x03;
                            if (linearY()) {
                                final float valueStep = (v1 - v0) * cellSizeYInv;
                                if (yFull) {
                                    for (int y = 0; y < cellSizeY; y++) {
                                        outputElems[lineIndex + y] = v0 + valueStep * y;
                                    }
                                } else {
                                    for (int y = y0; y <= y1; y++) {
                                        outputElems[lineIndex + y] = v0 + valueStep * y;
                                    }
                                }
                            } else if (yFull) {
                                for (int y = 0; y < cellSizeY; y++) {
                                    final float wy0 = weightsY[y * 2];
                                    final float wy1 = weightsY[y * 2 + 1];
                                    outputElems[lineIndex + y] = wy0 * v0 + wy1 * v1;
                                }
                            } else {
                                for (int y = y0; y <= y1; y++) {
                                    final float wy0 = weightsY[y * 2];
                                    final float wy1 = weightsY[y * 2 + 1];
                                    outputElems[lineIndex + y] = wy0 * v0 + wy1 * v1;
                                }
                            }
                            lineIndex += outputStrideZ;
                        }
                    }
                }
            }
        }
    }

    private static void fillFull(SampleBuffer output, SamplingRegion outputRegion, SampleBuffer input, SamplingRegion inputRegion,
                                 UpscaleAxisMapping mappingX, UpscaleAxisMapping mappingY, UpscaleAxisMapping mappingZ) {
        final int sampleCountX = samplesX();
        final int sampleCountY = samplesY();
        final int sampleCountZ = samplesZ();
        final int csX = cellSizeOutX();
        final int csY = cellSizeOutY();
        final int csZ = cellSizeOutZ();
        final float cellSizeYInv = 1.0F / csY;
        final float cellSizeZInv = 1.0F / csZ;
        final int outputSizeX = outputRegion.sizeX();
        final int outputSizeY = outputRegion.sizeY();
        final int outputSizeZ = outputRegion.sizeZ();
        final int outputStrideX = outputRegion.getStrideX();
        final int outputStrideZ = outputRegion.getStrideZ();
        final int inputSizeX = inputRegion.sizeX();
        final int inputSizeY = inputRegion.sizeY();
        final int inputSizeZ = inputRegion.sizeZ();
        final int inputStrideX = inputRegion.getStrideX();
        final int inputStrideZ = inputRegion.getStrideZ();
        final float[] outputElems = output.getElems();
        final float[] inputElems = input.getElems();
        final float[] weightsX = weightsX();
        final float[] weightsY = weightsY();
        final float[] weightsZ = weightsZ();
        final int[] columnBase = new int[sampleCountX * sampleCountZ];
        final float[] stage = new float[sampleCountX * sampleCountZ * sampleCountY];
        final float[] columnX = new float[sampleCountZ * sampleCountY];
        final float[] columnY = new float[sampleCountY];
        final int columnStride = sampleCountZ * sampleCountY;
        final int lastSampleY = inputSizeY - 1;

        for (int cellZ = 0; cellZ < mappingZ.cellOutputCount(); cellZ++) {
            final int cellOutputZ = fullZ() ? cellZ * csZ : mappingZ.minCellOutput() + cellZ * csZ;
            final int zOut = cellOutputZ * outputStrideZ;
            final int z0 = fullZ() ? 0 : Math.max(0, -cellOutputZ);
            final int z1 = fullZ() ? csZ - 1 : Math.min(csZ, outputSizeZ - cellOutputZ) - 1;

            for (int cellX = 0; cellX < mappingX.cellOutputCount(); cellX++) {
                final int cellOutputX = fullX() ? cellX * csX : mappingX.minCellOutput() + cellX * csX;
                final int xOut = cellOutputX * outputStrideX;
                final int x0 = fullX() ? 0 : Math.max(0, -cellOutputX);
                final int x1 = fullX() ? csX - 1 : Math.min(csX, outputSizeX - cellOutputX) - 1;

                for (int xi = 0; xi < sampleCountX; xi++) {
                    final int sampleX = Math.min(cellX + xi, inputSizeX - 1);
                    for (int zi = 0; zi < sampleCountZ; zi++) {
                        final int sampleZ = Math.min(cellZ + zi, inputSizeZ - 1);
                        columnBase[xi * sampleCountZ + zi] = sampleZ * inputStrideZ + sampleX * inputStrideX;
                    }
                }

                for (int column = 0; column < sampleCountX * sampleCountZ; column++) {
                    final int base = columnBase[column];
                    final int stageOffset = column * sampleCountY;
                    for (int yi = 0; yi < sampleCountY; yi++) {
                        stage[stageOffset + yi] = inputElems[base + Math.min(yi, lastSampleY)];
                    }
                }

                for (int cellY = 0; cellY < mappingY.cellOutputCount(); cellY++) {
                    final int cellOutputY = fullY() ? cellY * csY : mappingY.minCellOutput() + cellY * csY;
                    final int y0 = fullY() ? 0 : Math.max(0, -cellOutputY);
                    final int y1 = fullY() ? csY - 1 : Math.min(csY, outputSizeY - cellOutputY) - 1;
                    final boolean yFull = y0 == 0 && y1 == csY - 1;

                    if (cellY != 0) {
                        final int sampleY = Math.min(cellY + sampleCountY - 1, lastSampleY);
                        for (int column = 0; column < sampleCountX * sampleCountZ; column++) {
                            final int base = columnBase[column];
                            final int stageOffset = column * sampleCountY;
                            for (int yi = 1; yi < sampleCountY; yi++) {
                                stage[stageOffset + yi - 1] = stage[stageOffset + yi];
                            }
                            stage[stageOffset + sampleCountY - 1] = inputElems[base + sampleY];
                        }
                    }

                    final int cellBase = xOut + zOut + cellOutputY;

                    for (int xx = x0; xx <= x1; xx++) {
                        final int wxBase = xx * sampleCountX;
                        if (nearestX()) {
                            for (int i = 0; i < columnStride; i++) {
                                columnX[i] = stage[i];
                            }
                        } else if (sampleCountX == 4) {
                            final float w0 = weightsX[wxBase];
                            final float w1 = weightsX[wxBase + 1];
                            final float w2 = weightsX[wxBase + 2];
                            final float w3 = weightsX[wxBase + 3];
                            for (int i = 0; i < columnStride; i++) {
                                columnX[i] = ((w0 * stage[i] + w1 * stage[i + columnStride])
                                        + w2 * stage[i + 2 * columnStride]) + w3 * stage[i + 3 * columnStride];
                            }
                        } else if (sampleCountX == 2) {
                            final float w0 = weightsX[wxBase];
                            final float w1 = weightsX[wxBase + 1];
                            for (int i = 0; i < columnStride; i++) {
                                columnX[i] = w0 * stage[i] + w1 * stage[i + columnStride];
                            }
                        } else {
                            throw new AssertionError("Unsupported samples per axis: " + sampleCountX);
                        }

                        int lineBase = cellBase + z0 * outputStrideZ + xx * outputStrideX;
                        for (int z = z0; z <= z1; z++) {
                            final int wzBase = z * sampleCountZ;
                            if (nearestZ()) {
                                for (int yi = 0; yi < sampleCountY; yi++) {
                                    columnY[yi] = columnX[yi];
                                }
                            } else if (sampleCountZ == 4) {
                                for (int yi = 0; yi < sampleCountY; yi++) {
                                    columnY[yi] = ((weightsZ[wzBase] * columnX[yi] + weightsZ[wzBase + 1] * columnX[yi + sampleCountY])
                                            + weightsZ[wzBase + 2] * columnX[yi + 2 * sampleCountY]) + weightsZ[wzBase + 3] * columnX[yi + 3 * sampleCountY];
                                }
                            } else if (linearZ() && nearestY()) {
                                for (int yi = 0; yi < sampleCountY; yi++) {
                                    final float v0 = columnX[yi];
                                    final float v1 = columnX[yi + sampleCountY];
                                    columnY[yi] = v0 + (v1 - v0) * cellSizeZInv * z;
                                }
                            } else if (sampleCountZ == 2) {
                                for (int yi = 0; yi < sampleCountY; yi++) {
                                    columnY[yi] = weightsZ[wzBase] * columnX[yi] + weightsZ[wzBase + 1] * columnX[yi + sampleCountY];
                                }
                            } else {
                                throw new AssertionError("Unsupported samples per axis: " + sampleCountZ);
                            }

                            if (nearestY()) {
                                final float value = columnY[0];
                                if (yFull) {
                                    for (int y = 0; y < csY; y++) {
                                        outputElems[lineBase + y] = value;
                                    }
                                } else {
                                    for (int y = y0; y <= y1; y++) {
                                        outputElems[lineBase + y] = value;
                                    }
                                }
                            } else if (linearY()) {
                                final float valueStep = (columnY[1] - columnY[0]) * cellSizeYInv;
                                if (yFull) {
                                    for (int y = 0; y < csY; y++) {
                                        outputElems[lineBase + y] = columnY[0] + valueStep * y;
                                    }
                                } else {
                                    for (int y = y0; y <= y1; y++) {
                                        outputElems[lineBase + y] = columnY[0] + valueStep * y;
                                    }
                                }
                            } else if (sampleCountY == 4) {
                                if (yFull) {
                                    for (int y = 0; y < csY; y++) {
                                        final int wyBase = y * sampleCountY;
                                        outputElems[lineBase + y] = ((weightsY[wyBase] * columnY[0] + weightsY[wyBase + 1] * columnY[1])
                                                + weightsY[wyBase + 2] * columnY[2]) + weightsY[wyBase + 3] * columnY[3];
                                    }
                                } else {
                                    for (int y = y0; y <= y1; y++) {
                                        final int wyBase = y * sampleCountY;
                                        outputElems[lineBase + y] = ((weightsY[wyBase] * columnY[0] + weightsY[wyBase + 1] * columnY[1])
                                                + weightsY[wyBase + 2] * columnY[2]) + weightsY[wyBase + 3] * columnY[3];
                                    }
                                }
                            } else if (sampleCountY == 2) {
                                if (yFull) {
                                    for (int y = 0; y < csY; y++) {
                                        final int wyBase = y * sampleCountY;
                                        outputElems[lineBase + y] = weightsY[wyBase] * columnY[0] + weightsY[wyBase + 1] * columnY[1];
                                    }
                                } else {
                                    for (int y = y0; y <= y1; y++) {
                                        final int wyBase = y * sampleCountY;
                                        outputElems[lineBase + y] = weightsY[wyBase] * columnY[0] + weightsY[wyBase + 1] * columnY[1];
                                    }
                                }
                            } else {
                                throw new AssertionError("Unsupported samples per axis: " + sampleCountY);
                            }

                            lineBase += outputStrideZ;
                        }
                    }
                }
            }
        }
    }

    public static float sample(SamplingContext context, Sampler input, int x, int y, int z) {
        UpscaleMode modeX = modeX();
        UpscaleMode modeY = modeY();
        UpscaleMode modeZ = modeZ();
        int cellSizeX = cellSizeX();
        int cellSizeY = cellSizeY();
        int cellSizeZ = cellSizeZ();
        int xInCell = Math.floorMod(x, cellSizeX);
        int yInCell = Math.floorMod(y, cellSizeY);
        int zInCell = Math.floorMod(z, cellSizeZ);
        int maskedAxes = maskedAxes();
        boolean maskX = (maskedAxes & AstNode.VariantAxes.AXIS_X) != 0;
        boolean maskY = (maskedAxes & AstNode.VariantAxes.AXIS_Y) != 0;
        boolean maskZ = (maskedAxes & AstNode.VariantAxes.AXIS_Z) != 0;
        if (xInCell == 0
                && modeX.passesThroughVertices()
                && yInCell == 0
                && modeY.passesThroughVertices()
                && zInCell == 0
                && modeZ.passesThroughVertices()) {
            return input.sample(context, maskX ? 0 : x, maskY ? 0 : y, maskZ ? 0 : z);
        }

        SamplingRegion volume = new SamplingRegion(
                maskX ? 1 : samplesX(),
                maskY ? 1 : samplesY(),
                maskZ ? 1 : samplesZ(),
                maskX ? 0 : x - xInCell - modeX.negativePoints() * cellSizeX,
                maskY ? 0 : y - yInCell - modeY.negativePoints() * cellSizeY,
                maskZ ? 0 : z - zInCell - modeZ.negativePoints() * cellSizeZ,
                cellSizeX,
                cellSizeY,
                cellSizeZ
        );

        try (PooledSampleBuffer inputBuffer = context.allocateBufferFor(volume)) {
            input.fill(context, inputBuffer, volume);
            return sampleFromBuffer(inputBuffer, volume, xInCell, yInCell, zInCell);
        }
    }

    private static float sampleFromBuffer(SampleBuffer input, SamplingRegion volume, int cellLocalX, int cellLocalY, int cellLocalZ) {
        final int sampleCountX = samplesX();
        final int sampleCountY = samplesY();
        final int sampleCountZ = samplesZ();
        final boolean maskX = (maskedAxes() & AstNode.VariantAxes.AXIS_X) != 0;
        final boolean maskY = (maskedAxes() & AstNode.VariantAxes.AXIS_Y) != 0;
        final boolean maskZ = (maskedAxes() & AstNode.VariantAxes.AXIS_Z) != 0;
        final float[] weightsX = weightsX();
        final float[] weightsY = weightsY();
        final float[] weightsZ = weightsZ();
        final int weightsXBase = cellLocalX * sampleCountX;
        final int weightsZBase = cellLocalZ * sampleCountZ;
        final int weightsYBase = cellLocalY * sampleCountY;
        final int inputStrideX = volume.sizeZ() * volume.sizeY();
        final float[] columnZ = new float[sampleCountY];

        for (int sampleOffsetZ = 0; sampleOffsetZ < sampleCountZ; sampleOffsetZ++) {
            final float wz = weightsZ[weightsZBase + sampleOffsetZ];
            final int sampleZ = maskZ ? 0 : sampleOffsetZ;

            for (int sampleOffsetY = 0; sampleOffsetY < sampleCountY; sampleOffsetY++) {
                final int base = volume.getIndex(0, maskY ? 0 : sampleOffsetY, sampleZ);

                float acc = weightsX[weightsXBase] * input.get(base);
                for (int sampleOffsetX = 1; sampleOffsetX < sampleCountX; sampleOffsetX++) {
                    acc += weightsX[weightsXBase + sampleOffsetX] * input.get(base + (maskX ? 0 : sampleOffsetX) * inputStrideX);
                }

                if (sampleOffsetZ == 0) {
                    columnZ[sampleOffsetY] = wz * acc;
                } else {
                    columnZ[sampleOffsetY] += wz * acc;
                }
            }
        }

        float acc = weightsY[weightsYBase] * columnZ[0];
        for (int sampleOffsetY = 1; sampleOffsetY < sampleCountY; sampleOffsetY++) {
            acc += weightsY[weightsYBase + sampleOffsetY] * columnZ[sampleOffsetY];
        }
        return acc;
    }

}
