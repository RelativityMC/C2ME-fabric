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

package com.ishland.c2me.opts.dfc.common.ast.misc;

import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.noise.BlendedNoiseSampler;
import net.minecraft.util.math.noise.FractalNoiseParameters;
import net.minecraft.util.math.noise.NoiseSampler;
import net.minecraft.world.gen.densityfunction.DensityFunction;

public interface NoiseSource {

    NoiseSampler resolve(DensityFunction.CompileContext context);

    record Registry(RegistryEntry<FractalNoiseParameters> entry) implements NoiseSource {

        @Override
        public NoiseSampler resolve(DensityFunction.CompileContext context) {
            return context.getNoiseSampler(this.entry);
        }

    }

    record Blended(BlendedNoiseSampler sampler, Component component) implements NoiseSource {

        @Override
        public NoiseSampler resolve(DensityFunction.CompileContext context) {
            BlendedNoiseSampler.BlendedNoise noise = this.sampler.createBlendedNoise(context.getRandom(BlendedNoiseSampler.RANDOM_GENERATOR_ID));
            return switch (this.component) {
                case MIN_LIMIT -> noise.minLimitNoise();
                case MAX_LIMIT -> noise.maxLimitNoise();
                case MAIN -> noise.mainNoise();
            };
        }

    }

    enum Component {
        MIN_LIMIT,
        MAX_LIMIT,
        MAIN
    }

}
