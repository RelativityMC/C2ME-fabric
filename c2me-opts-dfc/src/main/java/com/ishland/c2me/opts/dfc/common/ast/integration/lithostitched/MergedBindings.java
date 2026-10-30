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

package com.ishland.c2me.opts.dfc.common.ast.integration.lithostitched;

import com.ishland.c2me.opts.dfc.common.ast.AstEmitter;
import com.ishland.c2me.opts.dfc.common.ast.FrontendRegistry;
import com.ishland.c2me.opts.dfc.common.ast.McToAst;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.gen.densityfunction.DensityFunction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

public class MergedBindings {

    private static final Logger LOGGER = LoggerFactory.getLogger(MergedBindings.class);

    private static final String[] CLASS_NAMES = {
            "dev.worldgen.lithostitched.impl.worldgen.densityfunction.marker.MergedFunction",
            "dev.worldgen.lithostitched.impl.worldgen.densityfunction.marker.MergedDensityFunction",
    };

    private static final Class<?> CLASS_MergedFunction;
    private static final MethodHandle MH_full;
    public static final boolean AVAILABLE;

    static {
        Class<?> class_MergedFunction = null;
        MethodHandle mh_full = null;

        if (FabricLoader.getInstance().isModLoaded("lithostitched")) {
            class_MergedFunction = tryFindClass();
            if (class_MergedFunction == null) {
                LOGGER.warn("Unable to find lithostitched merged density function");
            } else {
                try {
                    mh_full = MethodHandles.lookup().findVirtual(class_MergedFunction, "full", MethodType.methodType(DensityFunction.class));
                    LOGGER.info("Bound to lithostitched {}", class_MergedFunction.getName());
                } catch (Throwable t) {
                    LOGGER.warn("Failed to bind to lithostitched {}", class_MergedFunction.getName(), t);
                    class_MergedFunction = null;
                }
            }
        }

        CLASS_MergedFunction = class_MergedFunction;
        MH_full = mh_full;
        AVAILABLE = class_MergedFunction != null;
    }

    private static Class<?> tryFindClass() {
        for (String name : CLASS_NAMES) {
            try {
                return Class.forName(name);
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    public static void register(FrontendRegistry<AstEmitter<? extends DensityFunction>> registry) {
        if (!AVAILABLE) return;

        registry.registerExactMatch((Class<? extends DensityFunction>) CLASS_MergedFunction, function -> {
            try {
                return McToAst.toAst((DensityFunction) MH_full.invoke(function));
            } catch (Throwable e) {
                throw new RuntimeException(e);
            }
        });
    }

}
