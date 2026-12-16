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

/**
 * Used to fast-path non blending cases while preserving the ability to do blending.
 */
public final class BlendAwareSampler implements Sampler {

    private final Sampler blended;
    private final Sampler plain;

    public BlendAwareSampler(Sampler blended, Sampler plain) {
        this.blended = Objects.requireNonNull(blended);
        this.plain = Objects.requireNonNull(plain);
    }

    @Override
    public void fill(SamplingContext context, SampleBuffer output, SamplingRegion region) {
        (InvocationShim.invokeHasBlending(context) ? this.blended : this.plain).fill(context, output, region);
    }

    @Override
    public float sample(SamplingContext context, int x, int y, int z) {
        return (InvocationShim.invokeHasBlending(context) ? this.blended : this.plain).sample(context, x, y, z);
    }

}
