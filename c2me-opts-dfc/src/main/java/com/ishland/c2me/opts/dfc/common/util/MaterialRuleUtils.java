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

package com.ishland.c2me.opts.dfc.common.util;

import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import net.minecraft.world.gen.OreVeinSampler;
import net.minecraft.world.gen.densityfunction.DensityFunction;
import net.minecraft.world.gen.surfacebuilder.BlockMaterialRule;
import net.minecraft.world.gen.surfacebuilder.ConditionMaterialRule;
import net.minecraft.world.gen.surfacebuilder.MaterialRule;
import net.minecraft.world.gen.surfacebuilder.SequenceMaterialRule;
import net.minecraft.world.gen.surfacebuilder.TerracottaBandsMaterialRule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class MaterialRuleUtils {

    private static final ConcurrentHashMap<Class<?>, AtomicLong> unknownMaterialRuleStatistics = new ConcurrentHashMap<>();
    private static final Logger LOGGER = LoggerFactory.getLogger(MaterialRuleUtils.class);

    public static void extractDfFromMaterialRules(ReferenceOpenHashSet<DensityFunction> out, MaterialRule materialRule) {
        switch (materialRule) {
            case OreVeinSampler oreVeinSampler -> {
                out.add(oreVeinSampler.density());
                out.add(oreVeinSampler.fillerGap());
                out.add(oreVeinSampler.richness());
            }
            case BlockMaterialRule ignored -> {
            }
            case ConditionMaterialRule conditionMaterialRule -> {
                extractDfFromMaterialRules(out, conditionMaterialRule.thenRun());
            }
            case TerracottaBandsMaterialRule ignored -> {
            }
            case SequenceMaterialRule sequenceMaterialRule -> {
                for (MaterialRule rule : sequenceMaterialRule.sequence()) {
                    extractDfFromMaterialRules(out, rule);
                }
            }
            case MaterialRule.RegisteredRule registeredRule -> {
                extractDfFromMaterialRules(out, registeredRule.holder().value());
            }
            default -> {
                long known = unknownMaterialRuleStatistics.computeIfAbsent(materialRule.getClass(), unused -> new AtomicLong()).getAndIncrement();
                if (known == 0) {
                    LOGGER.warn("warn_once: Unknown material rule, density function extraction may be incomplete: {}", materialRule.getClass().toString());
                }
            }
        }
    }

}
