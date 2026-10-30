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

import com.ishland.c2me.opts.dfc.common.ast.AstNode;
import com.ishland.c2me.opts.dfc.common.ducks.ISamplerCacheExtension;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.world.gen.densityfunction.DensityFunction;
import net.minecraft.world.gen.sampler.Sampler;
import net.minecraft.world.gen.sampler.SamplerCache;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(SamplerCache.class)
public class MixinSamplerCache implements ISamplerCacheExtension {

    @Shadow
    private int nextPreparedCacheId;

    @Shadow
    @Final
    private Map<DensityFunction, Sampler> compileCache;
    @Unique
    private Object2IntOpenHashMap<AstNode> c2me$allocatedCaches;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void postInit(DensityFunction.CompileContext context, CallbackInfo ci) {
        this.c2me$allocatedCaches = new Object2IntOpenHashMap<>();
        this.c2me$allocatedCaches.defaultReturnValue(-1);
    }


    @Override
    public int c2me$getOrAllocateCache(AstNode astNode) {
        int allocated = this.c2me$allocatedCaches.getInt(astNode);
        if (allocated < 0) {
            allocated = this.nextPreparedCacheId++;
            this.c2me$allocatedCaches.put(astNode, allocated);
        }
        return allocated;
    }

    @Override
    public void c2me$injectCache(DensityFunction densityFunction, Sampler sampler) {
        this.compileCache.put(densityFunction, sampler);
    }

}
