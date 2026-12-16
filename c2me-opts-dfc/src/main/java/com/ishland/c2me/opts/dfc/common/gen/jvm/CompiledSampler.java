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

package com.ishland.c2me.opts.dfc.common.gen.jvm;

import net.minecraft.util.math.noise.SamplingRegion;
import net.minecraft.world.gen.sampler.SampleBuffer;
import net.minecraft.world.gen.sampler.Sampler;
import net.minecraft.world.gen.sampler.SamplingContext;

import java.util.Objects;

public final class CompiledSampler implements Sampler {

    private final MultiCall multi;
    private final SingleCall single;

    public CompiledSampler(MultiCall multi, SingleCall single) {
        this.multi = Objects.requireNonNull(multi);
        this.single = Objects.requireNonNull(single);
    }

    @Override
    public void fill(SamplingContext context, SampleBuffer output, SamplingRegion region) {
        this.multi.doMulti(context, output, region);
    }

    @Override
    public float sample(SamplingContext context, int x, int y, int z) {
        return this.single.doSingle(context, x, y, z);
    }

    @FunctionalInterface
    public interface MultiCall {
        void doMulti(SamplingContext context, SampleBuffer output, SamplingRegion region);
    }

    @FunctionalInterface
    public interface SingleCall {
        float doSingle(SamplingContext context, int x, int y, int z);
    }

}
