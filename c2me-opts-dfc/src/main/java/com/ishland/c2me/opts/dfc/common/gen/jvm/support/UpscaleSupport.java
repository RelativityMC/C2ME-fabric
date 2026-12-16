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

import com.ishland.c2me.opts.dfc.common.gen.jvm.upscale.UpscaleMode;
import net.minecraft.util.math.MathHelper;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReferenceArray;

public final class UpscaleSupport {

    private static final Map<UpscaleMode, AtomicReferenceArray<float[]>> WEIGHTS = new ConcurrentHashMap<>();

    private UpscaleSupport() {
    }

    public static float[] weights(UpscaleMode mode, int cellSize) {
        AtomicReferenceArray<float[]> cache = WEIGHTS.computeIfAbsent(mode, ignored -> new AtomicReferenceArray<>(65));
        float[] table = cache.get(cellSize);
        if (table == null) {
            table = new float[cellSize * mode.samplesPerAxis()];
            mode.fillWeights(cellSize, table);
            float[] existing = cache.compareAndExchange(cellSize, null, table);
            if (existing != null) {
                table = existing;
            }
        }
        return table;
    }

    public static boolean isFullCell(UpscaleAxisMapping mapping, int size) {
        return mapping.minCellOutput() == 0
                && mapping.cellOutputCount() * mapping.cellSizeOutput() == size;
    }

    public static UpscaleAxisMapping mapping(UpscaleMode mode, int cellSize, int minBlock, int size, int stepBlock) {
        if (size == 1) {
            stepBlock = cellSize;
        }

        int outputMaxBlock = minBlock + (size - 1) * stepBlock;
        boolean minVertexAligned = MathHelper.isMultipleOf(minBlock, cellSize);
        boolean maxVertexAligned = MathHelper.isMultipleOf(outputMaxBlock, cellSize);
        boolean cellDividesOutput = MathHelper.isMultipleOf(stepBlock, cellSize);
        if (cellDividesOutput && minVertexAligned && mode.passesThroughVertices()) {
            return new UpscaleAxisMapping(true, true, size, minBlock, stepBlock, size, 0, 1);
        }

        boolean outputDividesCell = MathHelper.isMultipleOf(cellSize, stepBlock);
        if (!outputDividesCell) {
            return null;
        }

        int minCell = MathHelper.floorDiv(minBlock, cellSize);
        int maxCell = MathHelper.floorDiv(outputMaxBlock, cellSize);
        int minSampleCell = minCell - mode.negativePoints();
        int maxSampleCell = maxCell + Math.max(mode.positivePoints() - (mode.passesThroughVertices() && maxVertexAligned ? 1 : 0), 0);
        int minCellBlockRelative = minCell * cellSize - minBlock;
        int minCellOutput;
        int cellSizeOutput;
        if (stepBlock != 1 && size != 1) {
            if (!MathHelper.isMultipleOf(minCellBlockRelative, stepBlock)) {
                return null;
            }

            minCellOutput = minCellBlockRelative / stepBlock;
            cellSizeOutput = cellSize / stepBlock;
        } else {
            minCellOutput = minCellBlockRelative;
            cellSizeOutput = cellSize;
        }

        return new UpscaleAxisMapping(false, mode.isNearest(),
                maxSampleCell - minSampleCell + 1, minSampleCell * cellSize, cellSize,
                maxCell - minCell + 1, minCellOutput, cellSizeOutput);
    }

}
