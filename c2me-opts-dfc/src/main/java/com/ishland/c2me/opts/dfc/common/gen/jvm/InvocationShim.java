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

import com.ishland.c2me.base.common.integration.lithostitched.FNLBindings;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.noise.NoiseSampler;
import net.minecraft.util.math.noise.SamplingRegion;
import net.minecraft.world.gen.chunk.Blender;
import net.minecraft.world.gen.densityfunction.ConstantDensityFunction;
import net.minecraft.world.gen.sampler.PooledSampleBuffer;
import net.minecraft.world.gen.sampler.SampleBuffer;
import net.minecraft.world.gen.sampler.Sampler;
import net.minecraft.world.gen.sampler.SamplingContext;

/**
 * All called from generated code
 */
public class InvocationShim {

    private static final Sampler BLEND_ALPHA_FALLBACK = new ConstantDensityFunction.Sampler(1.0F);
    private static final Sampler BLEND_OFFSET_FALLBACK = new ConstantDensityFunction.Sampler(0.0F);

    public static Sampler invokeBlendAlphaSampler(SamplingContext context) {
        return context.get(Blender.BLENDER_ALPHA, BLEND_ALPHA_FALLBACK);
    }

    public static Sampler invokeBlendOffsetSampler(SamplingContext context) {
        return context.get(Blender.BLENDER_OFFSET, BLEND_OFFSET_FALLBACK);
    }

    public static Object invokeGetBlender(SamplingContext context) {
        Blender blender = context.getNullable(Blender.BLENDER);
        return blender != null && !blender.isEmpty() ? blender : null;
    }

    public static boolean invokeHasBlending(SamplingContext context) {
        return context.getNullable(Blender.BLENDER_ALPHA) != null
                || context.getNullable(Blender.BLENDER_OFFSET) != null
                || invokeGetBlender(context) != null;
    }

    public static float invokeApplyBlendDensity(Object blender, int x, int y, int z, float density) {
        return blender != null ? ((Blender) blender).applyBlendDensity(x, y, z, density) : density;
    }

    public static float invokeFastNoiseConfigSample(Object config, double x, double y, double z) {
        return FNLBindings.call_FastNoiseConfig$sample(config, x, y, z);
    }

    public static float invokeMathHelperLerp(float delta, float start, float end) {
        return MathHelper.lerp(delta, start, end);
    }

    public static double invokeMathHelperLerp(double delta, double start, double end) {
        return MathHelper.lerp(delta, start, end);
    }

    public static float invokeMathHelperClamp(float value, float min, float max) {
        return MathHelper.clamp(value, min, max);
    }

    public static double invokeMathHelperClampedLerp(final double delta, final double start, final double end) {
        return MathHelper.clampedLerp(delta, start, end);
    }

    public static float invokeMathHelperClampedLerp(final float delta, final float start, final float end) {
        return MathHelper.clampedLerp(delta, start, end);
    }

    public static int invokeFloor(double value) {
        return MathHelper.floor(value);
    }

    public static float invokeNoiseSamplerSample(NoiseSampler noise, double x, double y, double z) {
        return noise.sample(x, y, z);
    }

    public static void invokeNoiseSamplerFill(NoiseSampler noise, SampleBuffer buffer, SamplingRegion region, double scaleXz, double scaleY, float outputScale) {
        noise.fill(buffer, region, scaleXz, scaleY, outputScale);
    }

    public static void invokeSampleBufferFill(SampleBuffer buffer, float value) {
        buffer.fill(value);
    }

    public static int invokeFloor(float value) {
        return MathHelper.floor(value);
    }

    public static int invokeSamplingRegionSizeX(SamplingRegion region) {
        return region.sizeX();
    }

    public static int invokeSamplingRegionSizeY(SamplingRegion region) {
        return region.sizeY();
    }

    public static int invokeSamplingRegionSizeZ(SamplingRegion region) {
        return region.sizeZ();
    }

    public static int invokeSamplingRegionMinBlockX(SamplingRegion region) {
        return region.minBlockX();
    }

    public static int invokeSamplingRegionMinBlockY(SamplingRegion region) {
        return region.minBlockY();
    }

    public static int invokeSamplingRegionMinBlockZ(SamplingRegion region) {
        return region.minBlockZ();
    }

    public static int invokeSamplingRegionStepBlockX(SamplingRegion region) {
        return region.stepBlockX();
    }

    public static int invokeSamplingRegionStepBlockY(SamplingRegion region) {
        return region.stepBlockY();
    }

    public static int invokeSamplingRegionStepBlockZ(SamplingRegion region) {
        return region.stepBlockZ();
    }

    public static int invokeSamplingRegionGetIndex(SamplingRegion region, int x, int y, int z) {
        return region.getIndexFromBlockCoords(x, y, z);
    }

    public static SamplingRegion invokeSamplingRegionCreate(int sizeX, int sizeY, int sizeZ, int minBlockX, int minBlockY, int minBlockZ, int stepBlockX, int stepBlockY, int stepBlockZ) {
        return new SamplingRegion(sizeX, sizeY, sizeZ, minBlockX, minBlockY, minBlockZ, stepBlockX, stepBlockY, stepBlockZ);
    }

    public static PooledSampleBuffer invokeSamplingContextAllocateBufferFor(SamplingContext context, SamplingRegion region) {
        return context.allocateBufferFor(region);
    }

    public static float invokeSampleBufferGet(SampleBuffer buffer, int index) {
        return buffer.get(index);
    }

    public static void invokeSampleBufferSet(SampleBuffer buffer, int index, float value) {
        buffer.set(index, value);
    }

    public static void invokePooledSampleBufferClose(PooledSampleBuffer buffer) {
        buffer.close();
    }

    public static void invokeSamplerFill(Sampler sampler, SamplingContext context, SampleBuffer output, SamplingRegion region) {
        sampler.fill(context, output, region);
    }

    public static float invokeSamplerSample(Sampler sampler, SamplingContext context, int x, int y, int z) {
        return sampler.sample(context, x, y, z);
    }

}
