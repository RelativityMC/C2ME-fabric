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

package com.ishland.c2me.opts.dfc.mixin;

import com.google.common.base.Stopwatch;
import com.ishland.c2me.opts.dfc.common.ducks.ISamplerCacheExtension;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeGen;
import com.ishland.c2me.opts.dfc.common.gen.jvm.CompiledEntry;
import com.ishland.c2me.opts.dfc.common.util.CompilePassingUtils;
import com.ishland.c2me.opts.dfc.common.util.MaterialRuleUtils;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import it.unimi.dsi.fastutil.objects.Reference2IntMap;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import net.minecraft.registry.RegistryEntryLookup;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.noise.FractalNoiseParameters;
import net.minecraft.world.biome.source.util.MultiNoiseUtil;
import net.minecraft.world.gen.chunk.AquiferSampler;
import net.minecraft.world.gen.chunk.ChunkGeneratorSettings;
import net.minecraft.world.gen.chunk.SpawnTarget;
import net.minecraft.world.gen.densityfunction.DensityFunction;
import net.minecraft.world.gen.noise.NoiseConfig;
import net.minecraft.world.gen.noise.NoiseRouter;
import net.minecraft.world.gen.sampler.SamplerCache;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(value = NoiseConfig.class, priority = 900)
public class MixinNoiseConfig {

    @Shadow
    @Final
    private NoiseRouter noiseRouter;

    @Shadow
    @Final
    private SamplerCache cache;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void postCreate(CallbackInfo ci) {
        Stopwatch stopwatch = Stopwatch.createStarted();
        BytecodeGen.Context context = BytecodeGen.newContext((NoiseConfig) (Object) this);
        context.registerDF("noiseRouter_temperature", this.noiseRouter.temperature());
        context.registerDF("noiseRouter_vegetation", this.noiseRouter.vegetation());
        context.registerDF("noiseRouter_continents", this.noiseRouter.continents());
        context.registerDF("noiseRouter_erosion", this.noiseRouter.erosion());
        context.registerDF("noiseRouter_depth", this.noiseRouter.depth());
        context.registerDF("noiseRouter_ridges", this.noiseRouter.ridges());
        context.registerDF("noiseRouter_chunkSurfaceLevel", this.noiseRouter.chunkSurfaceLevel());
        context.registerDF("noiseRouter_finalDensity", this.noiseRouter.finalDensity());
        if (CompilePassingUtils.SETTINGS.isBound()) {
            ChunkGeneratorSettings chunkGeneratorSettings = CompilePassingUtils.SETTINGS.get();
            if (chunkGeneratorSettings.aquifers().isPresent()) {
                AquiferSampler.Config config = chunkGeneratorSettings.aquifers().get();
                context.registerDF("aquifer_barrierNoise", config.barrierNoise());
                context.registerDF("aquifer_fluidLevelFloodednessNoise", config.fluidLevelFloodednessNoise());
                context.registerDF("aquifer_fluidLevelSpreadNoise", config.fluidLevelSpreadNoise());
                context.registerDF("aquifer_lavaNoise", config.lavaNoise());
                context.registerDF("aquifer_exclusion", config.exclusion());
                context.registerDF("aquifer_surfaceLevel", config.surfaceLevel());
            }
            for (int i = 0, targetSize = chunkGeneratorSettings.spawnTarget().size(); i < targetSize; i++) {
                SpawnTarget spawnTarget = chunkGeneratorSettings.spawnTarget().get(i);
                int j = 0;
                for (Map.Entry<RegistryEntry<DensityFunction>, MultiNoiseUtil.ParameterRange> entry : spawnTarget.parameters().entrySet()) {
                    RegistryEntry<DensityFunction> registryEntry = entry.getKey();
                    String baseName = "spawnTarget_" + i + "_" + j + "_" +
                            registryEntry.getIdAsStringOptional().orElse("unregistered")
                                    .toLowerCase()
                                    .replaceAll("[^a-z0-9_]+", "_")
                                    .replaceAll("^_+|_+$", "");
                    context.registerDF(baseName, registryEntry.value());
                    j++;
                }
            }
            ReferenceOpenHashSet<DensityFunction> dfFromMaterialRules = new ReferenceOpenHashSet<>();
            MaterialRuleUtils.extractDfFromMaterialRules(dfFromMaterialRules, chunkGeneratorSettings.materialRule().value());
            for (DensityFunction df : dfFromMaterialRules) {
                context.registerDF("materialRule", df);
            }
        }
        CompiledEntry compiledEntry = context.finish();
        if (compiledEntry != null) {
            for (Reference2IntMap.Entry<DensityFunction> entry : context.getDFRoots().reference2IntEntrySet()) {
                ((ISamplerCacheExtension) this.cache).c2me$injectCache(entry.getKey(), compiledEntry.getRootsUnsafe()[entry.getIntValue()]);
            }
        }
        stopwatch.stop();
        System.out.println(String.format("Density function compilation finished in %s", stopwatch));
    }

    @WrapMethod(method = "create(Lnet/minecraft/registry/RegistryEntryLookup;JLnet/minecraft/world/gen/chunk/ChunkGeneratorSettings;)Lnet/minecraft/world/gen/noise/NoiseConfig;")
    private static NoiseConfig wrapNormalCreate(RegistryEntryLookup<FractalNoiseParameters> noiseParametersLookup, long legacyWorldSeed, ChunkGeneratorSettings chunkGeneratorSettings, Operation<NoiseConfig> original) {
        return ScopedValue
                .where(CompilePassingUtils.SETTINGS, chunkGeneratorSettings)
                .call(() -> original.call(noiseParametersLookup, legacyWorldSeed, chunkGeneratorSettings));
    }

}
