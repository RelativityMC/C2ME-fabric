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

package com.ishland.c2me.opts.dfc.common.ast.integration.tectonic;

import com.ishland.c2me.opts.dfc.common.ast.AstEmitter;
import com.ishland.c2me.opts.dfc.common.ast.FrontendRegistry;
import com.ishland.c2me.opts.dfc.common.ast.McToAst;
import com.ishland.c2me.opts.dfc.common.ast.binary.AddNode;
import com.ishland.c2me.opts.dfc.common.ast.binary.MulNode;
import com.ishland.c2me.opts.dfc.common.ast.conversion.ToF64Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.ConstantF32Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.ConstantF64Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.CoordinateF64Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.GenericShiftedF32NoiseNode;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.noise.FractalNoiseParameters;
import net.minecraft.world.gen.densityfunction.DensityFunction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

public class ConfigNoiseBindings {

    private static final Logger LOGGER = LoggerFactory.getLogger(ConfigNoiseBindings.class);

    private static final Class<?> CLASS_ConfigNoise;
    private static final MethodHandle MH_noise;
    private static final MethodHandle MH_shiftX;
    private static final MethodHandle MH_shiftZ;
    private static final MethodHandle MH_scale;
    private static final MethodHandle MH_multiplier;
    private static final MethodHandle MH_offset;
    private static final MethodHandle MH_smootherScaling;
    private static final boolean AVAILABLE;

    static {
        Class<?> class_ConfigNoise = null;
        MethodHandle mh_noise = null;
        MethodHandle mh_shiftX = null;
        MethodHandle mh_shiftZ = null;
        MethodHandle mh_scale = null;
        MethodHandle mh_multiplier = null;
        MethodHandle mh_offset = null;
        MethodHandle mh_smootherScaling = null;
        boolean available = false;

        if (FabricLoader.getInstance().isModLoaded("tectonic")) {
            try {
                class_ConfigNoise = Class.forName("dev.worldgen.tectonic.worldgen.densityfunction.ConfigNoise");
                mh_noise = MethodHandles.lookup().findVirtual(class_ConfigNoise, "noise", MethodType.methodType(RegistryEntry.class));
                mh_shiftX = MethodHandles.lookup().findVirtual(class_ConfigNoise, "shiftX", MethodType.methodType(DensityFunction.class));
                mh_shiftZ = MethodHandles.lookup().findVirtual(class_ConfigNoise, "shiftZ", MethodType.methodType(DensityFunction.class));
                mh_scale = MethodHandles.lookup().findVirtual(class_ConfigNoise, "scale", MethodType.methodType(float.class));
                mh_multiplier = MethodHandles.lookup().findVirtual(class_ConfigNoise, "multiplier", MethodType.methodType(float.class));
                mh_offset = MethodHandles.lookup().findVirtual(class_ConfigNoise, "offset", MethodType.methodType(float.class));
                mh_smootherScaling = MethodHandles.lookup().findVirtual(class_ConfigNoise, "smootherScaling", MethodType.methodType(boolean.class));
                available = true;
                LOGGER.info("Bound to tectonic dev.worldgen.tectonic.worldgen.densityfunction.ConfigNoise");
            } catch (Throwable t) {
                LOGGER.warn("Failed to bind to tectonic dev.worldgen.tectonic.worldgen.densityfunction.ConfigNoise", t);
            }
        }

        CLASS_ConfigNoise = class_ConfigNoise;
        MH_noise = mh_noise;
        MH_shiftX = mh_shiftX;
        MH_shiftZ = mh_shiftZ;
        MH_scale = mh_scale;
        MH_multiplier = mh_multiplier;
        MH_offset = mh_offset;
        MH_smootherScaling = mh_smootherScaling;
        AVAILABLE = available;
    }

    public static void register(FrontendRegistry<AstEmitter<? extends DensityFunction>> registry) {
        if (!AVAILABLE) return;

        registry.registerExactMatch((Class<? extends DensityFunction>) CLASS_ConfigNoise, function -> {
            try {
                if ((boolean) MH_smootherScaling.invoke(function)) {
                    return new AddNode(
                            new MulNode(
                                    new GenericShiftedF32NoiseNode(
                                            new MulNode(new AddNode(CoordinateF64Node.AXIS_X, new ToF64Node(McToAst.toAst((DensityFunction) MH_shiftX.invoke(function)))), new ConstantF64Node((float) MH_scale.invoke(function))),
                                            new ConstantF64Node(0.0),
                                            new MulNode(new AddNode(CoordinateF64Node.AXIS_Z, new ToF64Node(McToAst.toAst((DensityFunction) MH_shiftZ.invoke(function)))), new ConstantF64Node((float) MH_scale.invoke(function))),
                                            (RegistryEntry<FractalNoiseParameters>) MH_noise.invoke(function)
                                    ),
                                    new ConstantF32Node((float) MH_multiplier.invoke(function))
                            ),
                            new ConstantF32Node((float) MH_offset.invoke(function))
                    );
                } else {
                    return new AddNode(
                            new MulNode(
                                    new GenericShiftedF32NoiseNode(
                                            new AddNode(new MulNode(CoordinateF64Node.AXIS_X, new ConstantF64Node((float) MH_scale.invoke(function))), new ToF64Node(McToAst.toAst((DensityFunction) MH_shiftX.invoke(function)))),
                                            new ConstantF64Node(0.0),
                                            new AddNode(new MulNode(CoordinateF64Node.AXIS_Z, new ConstantF64Node((float) MH_scale.invoke(function))), new ToF64Node(McToAst.toAst((DensityFunction) MH_shiftZ.invoke(function)))),
                                            (RegistryEntry<FractalNoiseParameters>) MH_noise.invoke(function)
                                    ),
                                    new ConstantF32Node((float) MH_multiplier.invoke(function))
                            ),
                            new ConstantF32Node((float) MH_offset.invoke(function))
                    );
                }
            } catch (Throwable e) {
                throw new RuntimeException(e);
            }
        });
    }

}
