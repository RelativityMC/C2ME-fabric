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

import net.minecraft.util.math.Easing;

public final class CosineUpscaleMode extends AbstractUpscaleMode {

    public static final CosineUpscaleMode INSTANCE = new CosineUpscaleMode();

    private CosineUpscaleMode() {
        super("INTERPOLATE_COSINE", 2, 0, 1, true);
    }

    @Override
    public void fillWeightsAt(int position, int cellSize, float[] out, int offset) {
        float t = Easing.inOutSine((float) position / (float) cellSize);
        out[offset] = 1.0F - t;
        out[offset + 1] = t;
    }

}
