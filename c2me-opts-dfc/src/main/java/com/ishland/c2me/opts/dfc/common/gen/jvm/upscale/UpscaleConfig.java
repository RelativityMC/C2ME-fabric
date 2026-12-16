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

import com.ishland.c2me.opts.dfc.common.gen.jvm.support.UpscaleAxisMapping;

public record UpscaleConfig(UpscaleMode modeX, UpscaleMode modeY, UpscaleMode modeZ,
                            int cellSizeX, int cellSizeY, int cellSizeZ,
                            boolean fullX, boolean fullY, boolean fullZ) {

    public static UpscaleConfig of(UpscaleMode nodeModeX, UpscaleMode nodeModeY, UpscaleMode nodeModeZ,
                                   UpscaleAxisMapping mappingX, UpscaleAxisMapping mappingY, UpscaleAxisMapping mappingZ,
                                   boolean fullX, boolean fullY, boolean fullZ) {
        return new UpscaleConfig(
                effectiveMode(nodeModeX, mappingX), effectiveMode(nodeModeY, mappingY), effectiveMode(nodeModeZ, mappingZ),
                mappingX.cellSizeOutput(), mappingY.cellSizeOutput(), mappingZ.cellSizeOutput(),
                fullX, fullY, fullZ
        );
    }

    private static UpscaleMode effectiveMode(UpscaleMode nodeMode, UpscaleAxisMapping mapping) {
        return mapping.forceNearestNeighborMode() ? NearestUpscaleMode.INSTANCE : nodeMode;
    }

}
