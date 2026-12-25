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

package com.ishland.c2me.base;

import com.ishland.c2me.base.common.affinity.ThreadAffinity;
import com.ishland.c2me.base.common.config.ConfigSystem;
import com.ishland.c2me.base.common.threadpriority.ThreadPriorityPresets;
import io.netty.util.internal.PlatformDependent;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.objecthunter.exp4j.ExpressionBuilder;
import net.objecthunter.exp4j.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import oshi.spi.SystemInfoFactory;
import oshi.spi.SystemInfoProvider;
import oshi.util.PlatformEnum;

public class ModuleEntryPoint {

    private static final Logger LOGGER = LoggerFactory.getLogger(ModuleEntryPoint.class);

    private static final boolean enabled = true;

    private static final String DEFAULT_EXPRESSION =
            """
                                    
                    max(
                        1,
                        min(
                            if( is_smt_probably_enabled,
                                cores,
                                max((cores * 0.75) - 1, cores - 4)
                            )  - if(is_client, 1, 0),
                            ( ( mem_gb - (if(is_client, 1.0, 0.5)) ) * 3.0 )
                        )
                    )
                \040""";

    public static final String defaultGlobalExecutorParallelismExpression = new ConfigSystem.ConfigAccessor()
            .key("defaultGlobalExecutorParallelismExpression")
            .comment("""

                    The expression for the default value of global executor parallelism.\s
                    This is used when the parallelism isn't overridden.
                    Available variables: is_windows, is_j9vm, is_client, cpus, mem_gb, cores, is_smt_probably_enabled
                    """.indent(1))
            .getString(DEFAULT_EXPRESSION, DEFAULT_EXPRESSION);

    public static final ThreadPriorityPresets threadPoolPriorityPreset = new ConfigSystem.ConfigAccessor()
            .key("threadPoolPriorityPreset")
            .comment("""
                    Sets the thread priority preset for worker threads
                    
                    Available presets:
                    - UNSET: do not touch any thread priority settings, restores legacy behavior
                    - BELOW_NORMAL:
                      Linux: SCHED_BATCH
                      Windows: Below Normal priority
                      MacOS: priority=30
                      FreeBSD: priority=12
                    - LOW:
                      Linux: SCHED_BATCH, nice=2
                      Windows: Lowest priority
                      MacOS: priority=28
                      FreeBSD: priority=6
                    - LOWER
                      Linux: SCHED_BATCH, nice=5, prefers efficiency cores if available
                      Windows: Lowest priority
                      MacOS: priority=23
                      FreeBSD: priority=3
                    - LOWEST
                      Linux: SCHED_BATCH, nice=12, prefers efficiency cores if available
                      Windows: Idle priority
                      MacOS: priority=15
                      FreeBSD: priority=0
                    
                    "prefer efficiency cores" on Linux requires Linux 5.3+ on x86, x86_64, arm, arm64
                    "enable power throttling" on Windows requires Windows 8 or newer, ideally Windows 11 or newer
                    
                    Defaults to LOWER on clients and BELOW_NORMAL for dedicated servers
                    
                    Please preserve quotes so the config don't break
                    """)
            .getEnum(
                    ThreadPriorityPresets.class,
                    FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT ? ThreadPriorityPresets.LOWER : ThreadPriorityPresets.BELOW_NORMAL,
                    ThreadPriorityPresets.LOWER
            );

    public static final boolean applyBoostingForRenderThread = new ConfigSystem.ConfigAccessor()
            .key("applyBoostingForRenderThread")
            .comment("""
                    Whether to attempt to apply boosting for the render thread on the client
                    
                    Currently works on:
                    - Linux 5.3+ on x86, x86_64, arm, arm64
                    - Windows 8 or newer
                    """)
            .getBoolean(true, false);

    public static final boolean runSelectClientTasksOnExecutor = new ConfigSystem.ConfigAccessor()
            .key("runSelectClientTasksOnExecutor")
            .comment("""
                    Whether to run select client tasks on our executor
                    This currently includes client chunk build tasks
                    
                    This may help reduce overutilization issues on client
                    """)
            .getBoolean(true, false);

    public static final boolean disableLoggingShutdownHook = new ConfigSystem.ConfigAccessor()
            .key("fixes.disableLoggingShutdownHook")
            .comment("""
                    
                    Whether to disable the shutdown hook of log4j2 on dedicated servers.
                    Enabling this also makes the JVM exit when the dedicated server is considered fully shut down.
                    This option have no effect on client-side.
                    We has historically been doing this, and this config option allows you to disable this behavior.
                    """.indent(1))
            .incompatibleMod("textile_backup", "*")
            .getBoolean(true, false);

    public static final int defaultParallelism;

    private static int fetchedCoreCount = -1;

    private static int tryFetchCoreCount() {
        if (fetchedCoreCount > 0) {
            return fetchedCoreCount;
        }
        return fetchedCoreCount = tryFetchCoreCount0();
    }

    private static int tryFetchCoreCount0() {
        int logicalProcessorsCount = Runtime.getRuntime().availableProcessors();
        try {
            SystemInfoProvider systemInfo = SystemInfoFactory.create();
            LOGGER.info("CPU name: {}", systemInfo.getHardware().getProcessor().getProcessorIdentifier().getName());
            int coreCount = systemInfo.getHardware().getProcessor().getPhysicalProcessorCount();
            PlatformEnum currentPlatform = PlatformEnum.getCurrentPlatform();
            switch (currentPlatform) {
                case MACOS, LINUX, WINDOWS, ANDROID -> {
                }
                default -> {
                    LOGGER.warn("The returned core count ({}) is potentially unusable on your platform {}, assuming 2/3 of the available logical cpus are physical cpus", coreCount, currentPlatform);
                    coreCount = logicalProcessorsCount * 2 / 3;
                }
            }
            if (logicalProcessorsCount < coreCount) {
                LOGGER.warn("There's fewer logical processors than enumerated core count, assuming all available logical cpus are physical cpus");
                coreCount = logicalProcessorsCount;
            }
            return coreCount;
        } catch (Throwable t) {
            LOGGER.error("Failed to fetch system core count, assuming 2/3 of the available logical cpus are physical cpus");
            return logicalProcessorsCount * 2 / 3;
        }
    }

    private static int tryEvaluateExpression(String expression) {
        int coreCount = tryFetchCoreCount();
        int availableProcessors = Runtime.getRuntime().availableProcessors();
        LOGGER.info("Detected {} available physical CPUs, {} available logical CPUs", coreCount, availableProcessors);
        return (int) Math.max(1,
                new ExpressionBuilder(expression)
                        .variables("is_windows", "is_j9vm", "is_client", "cpus", "mem_gb", "cpus", "cores", "is_smt_probably_enabled")
                        .function(new Function("max", 2) {
                            @Override
                            public double apply(double... args) {
                                return Math.max(args[0], args[1]);
                            }
                        })
                        .function(new Function("min", 2) {
                            @Override
                            public double apply(double... args) {
                                return Math.min(args[0], args[1]);
                            }
                        })
                        .function(new Function("if", 3) {
                            @Override
                            public double apply(double... args) {
                                return args[0] != 0 ? args[1] : args[2];
                            }
                        })
                        .build()
                        .setVariable("is_windows", PlatformDependent.isWindows() ? 1 : 0)
                        .setVariable("is_j9vm", PlatformDependent.isJ9Jvm() ? 1 : 0)
                        .setVariable("is_client", FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT ? 1 : 0)
                        .setVariable("cpus", availableProcessors)
                        .setVariable("cores", coreCount)
                        .setVariable("is_smt_probably_enabled", availableProcessors > coreCount ? 1 : 0)
                        .setVariable("mem_gb", Runtime.getRuntime().maxMemory() / 1024.0 / 1024.0 / 1024.0)
                        .evaluate()
        );
    }

    private static final ThreadAffinity.Mode threadAffinityMode = new ConfigSystem.ConfigAccessor()
            .key("threadAffinity.mode")
            .comment("""
                    Restricts C2ME threads to specific CPUs (Windows only). The server refuses to start if it cannot be applied.
                    - off: no restriction
                    - ecores: E-cores only (P-cores and LP-E-cores are excluded)
                    - manual: the CPUs listed in threadAffinity.cpus
                    """)
            .getEnum(ThreadAffinity.Mode.class, PlatformDependent.isWindows() ? ThreadAffinity.Mode.ecores : ThreadAffinity.Mode.off, ThreadAffinity.Mode.off);

    private static final String threadAffinityCpus = new ConfigSystem.ConfigAccessor()
            .key("threadAffinity.cpus")
            .comment("CPU numbers used in manual mode, for example \"4-7,9\". The log lists the type of every CPU.")
            .getString("", "");

    private static final boolean threadAffinityAllowNonECores = new ConfigSystem.ConfigAccessor()
            .key("threadAffinity.allowNonECores")
            .comment("Whether manual mode may use P-cores and LP-E-cores")
            .getBoolean(false, false);

    static {
        ThreadAffinity.initialize(threadAffinityMode, threadAffinityCpus, threadAffinityAllowNonECores);
    }

    public static final long globalExecutorParallelism;

    static {
        final int defaultEval = tryEvaluateExpression(DEFAULT_EXPRESSION);
        int value;
        try {
            value = tryEvaluateExpression(defaultGlobalExecutorParallelismExpression);
        } catch (Throwable t) {
            ConfigSystem.LOGGER.error("Failed to evaluate defaultGlobalExecutorParallelismExpression, falling back to default value", t);
            value = defaultEval;
        }

        defaultParallelism = value;
        globalExecutorParallelism = new ConfigSystem.ConfigAccessor()
                .key("globalExecutorParallelism")
                .comment("Configures the parallelism of global executor")
                .getLong(value, value, ConfigSystem.LongChecks.THREAD_COUNT);

        final int affinityCpus = ThreadAffinity.selectedCpuCount();
        if (affinityCpus != 0 && globalExecutorParallelism > affinityCpus) {
            ConfigSystem.LOGGER.warn("globalExecutorParallelism ({}) is larger than the number of assigned CPUs ({})", globalExecutorParallelism, affinityCpus);
        }

        ConfigSystem.LOGGER.info("Global Executor Parallelism: {} configured, {} evaluated, {} default evaluated", globalExecutorParallelism, defaultParallelism, defaultEval);
    }

//    public static int getDefaultGlobalExecutorParallelism() {
//        return Math.max(1, Math.min(getDefaultParallelismCPU(), getDefaultParallelismHeap()));
//    }
//
//    private static int getDefaultParallelismCPU() {
//        if (PlatformDependent.isWindows()) {
//            return Math.max(1, (int) (Runtime.getRuntime().availableProcessors() / 1.6 - 2)) + defaultParallelismEnvTypeOffset();
//        } else {
//            return Math.max(1, (int) (Runtime.getRuntime().availableProcessors() / 1.2 - 2)) + defaultParallelismEnvTypeOffset();
//        }
//    }
//
//    private static int defaultParallelismEnvTypeOffset() {
//        return isClientSide() ? -2 : 0;
//    }
//
//    private static boolean isClientSide() {
//        return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
//    }
//
//    private static int getDefaultParallelismHeap() {
//        if (PlatformDependent.isJ9Jvm()) {
//            return (int) ((memoryInGiB() + (isClientSide() ? -0.6 : -0.2)) / 0.5) + defaultParallelismEnvTypeOffset();
//        } else {
//            return (int) ((memoryInGiB() + (isClientSide() ? -1.2 : -0.6)) / 1.2) + defaultParallelismEnvTypeOffset();
//        }
//    }
//
//    private static double memoryInGiB() {
//        return Runtime.getRuntime().maxMemory() / 1024.0 / 1024.0 / 1024.0;
//    }


}
