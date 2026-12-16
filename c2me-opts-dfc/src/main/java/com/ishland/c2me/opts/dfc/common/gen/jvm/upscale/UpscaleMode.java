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

import org.objectweb.asm.commons.InstructionAdapter;

public interface UpscaleMode {

    String name();

    int samplesPerAxis();

    int negativePoints();

    int positivePoints();

    boolean passesThroughVertices();

    default boolean isNearest() {
        return this == NearestUpscaleMode.INSTANCE;
    }

    default boolean isLinear() {
        return this == LinearUpscaleMode.INSTANCE;
    }

    void emitConstant(InstructionAdapter m);

    void fillWeightsAt(int position, int cellSize, float[] out, int offset);

    default void fillWeights(int cellSize, float[] out) {
        int samples = this.samplesPerAxis();
        for (int position = 0; position < cellSize; position++) {
            this.fillWeightsAt(position, cellSize, out, position * samples);
        }
    }

}
