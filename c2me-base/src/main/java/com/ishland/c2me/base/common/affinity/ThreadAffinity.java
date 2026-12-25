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

package com.ishland.c2me.base.common.affinity;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;

/**
 * Hard thread affinity for C2ME threads on Windows (SetThreadAffinityMask).
 * Only single processor group systems (up to 64 logical processors) are supported.
 */
public final class ThreadAffinity {

    private static final Logger LOGGER = LoggerFactory.getLogger("C2ME Thread Affinity");

    public enum Mode { off, ecores, manual }

    public enum CoreType {
        P("P-core"), E("E-core"), LPE("LP-E-core");

        final String display;

        CoreType(String display) {
            this.display = display;
        }
    }

    public record Cpu(int index, int efficiencyClass, boolean hasL3, CoreType type) {
    }

    private static volatile long mask = 0L; // 0 = disabled

    private ThreadAffinity() {
    }

    /**
     * Must be called once before any C2ME thread is started.
     * Throws if affinity was requested but cannot be guaranteed.
     */
    public static void initialize(Mode mode, String cpus, boolean allowNonECores) {
        if (mode == Mode.off) {
            LOGGER.info("Thread affinity is disabled (threadAffinity.mode = off)");
            return;
        }
        if (!System.getProperty("os.name", "").startsWith("Windows")) {
            throw fail("only Windows is supported", null);
        }

        final List<Cpu> topology;
        final long processMask;
        try {
            topology = Kernel32.topology();
            processMask = Kernel32.processAffinityMask();
        } catch (Throwable t) {
            throw fail("unable to query CPU topology", t);
        }

        final long selected;
        try {
            selected = select(topology, processMask, mode, cpus, allowNonECores);
        } catch (IllegalArgumentException e) {
            logTopology(topology, 0L);
            throw fail(e.getMessage(), null);
        }
        logTopology(topology, selected);
        probe(selected);
        mask = selected;
        LOGGER.info("C2ME threads will be restricted to CPU(s) {} (mask 0x{})", format(selected), Long.toHexString(selected));
    }

    /** Restricts the calling thread. No-op if affinity is disabled. */
    public static void pinCurrentThread() {
        final long m = mask;
        if (m == 0L) return;
        final String name = Thread.currentThread().getName();
        try {
            final int cpu = Kernel32.pin(m);
            LOGGER.info("Pinned thread '{}' to CPU(s) {} (now running on CPU {})", name, format(m), cpu);
        } catch (Throwable t) {
            LOGGER.error("FAILED to pin thread '{}' to CPU(s) {}, it may run on any core", name, format(m), t);
        }
    }

    public static Runnable pinned(Runnable runnable) {
        return () -> {
            pinCurrentThread();
            runnable.run();
        };
    }

    public static int selectedCpuCount() {
        return Long.bitCount(mask);
    }

    private static IllegalStateException fail(String reason, Throwable cause) {
        final String message = "Cannot apply C2ME thread affinity: " + reason
                + ". Set threadAffinity.mode = \"off\" in config/c2me.toml to start without it.";
        LOGGER.error(message, cause);
        return new IllegalStateException(message, cause);
    }

    /** Verifies on a throwaway thread that pinning works, so that startup fails early. */
    private static void probe(long selected) {
        final Throwable[] error = new Throwable[1];
        final Thread thread = new Thread(() -> {
            try {
                Kernel32.pin(selected);
            } catch (Throwable t) {
                error[0] = t;
            }
        }, "c2me-affinity-probe");
        thread.start();
        try {
            thread.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw fail("interrupted while testing affinity", e);
        }
        if (error[0] != null) throw fail("the test pin failed", error[0]);
    }

    private static void logTopology(List<Cpu> topology, long selected) {
        LOGGER.info("Detected {} logical processors:", topology.size());
        for (Cpu cpu : topology) {
            LOGGER.info("  CPU {}: {} (efficiency class {}, L3 {}) {}",
                    cpu.index(), cpu.type().display, cpu.efficiencyClass(), cpu.hasL3() ? "yes" : "no",
                    (selected & (1L << cpu.index())) != 0 ? "-> assigned to C2ME" : "-- not used by C2ME");
        }
    }

    static long select(List<Cpu> topology, long processMask, Mode mode, String cpus, boolean allowNonECores) {
        long selected = 0L;
        if (mode == Mode.ecores) {
            for (Cpu cpu : topology) {
                if (cpu.type() == CoreType.E) selected |= 1L << cpu.index();
            }
            if (selected == 0L) throw new IllegalArgumentException("no E-cores detected on this CPU");
            if ((selected & processMask) != selected) {
                LOGGER.warn("Some E-cores are excluded by the process affinity and will not be used: {}", format(selected & ~processMask));
            }
            selected &= processMask;
            if (selected == 0L) throw new IllegalArgumentException("the process affinity excludes all E-cores");
            return selected;
        }

        final long requested = parseCpuList(cpus);
        for (int i = 0; i < 64; i++) {
            if ((requested & (1L << i)) == 0) continue;
            final int index = i;
            final Cpu cpu = topology.stream().filter(c -> c.index() == index).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("CPU " + index + " does not exist"));
            if (cpu.type() != CoreType.E && !allowNonECores) {
                throw new IllegalArgumentException("CPU " + index + " is a " + cpu.type().display
                        + ", set threadAffinity.allowNonECores = true to allow it");
            }
            if ((processMask & (1L << i)) == 0) {
                throw new IllegalArgumentException("CPU " + index + " is excluded by the process affinity");
            }
        }
        return requested;
    }

    static long parseCpuList(String list) {
        long result = 0L;
        for (String part : list.split(",")) {
            final String[] range = part.trim().split("-", -1);
            try {
                if (range.length > 2) throw new NumberFormatException();
                final int from = Integer.parseInt(range[0].trim());
                final int to = range.length == 2 ? Integer.parseInt(range[1].trim()) : from;
                if (from < 0 || to > 63 || from > to) throw new NumberFormatException();
                for (int i = from; i <= to; i++) result |= 1L << i;
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("invalid threadAffinity.cpus value \"" + list + "\" (example: \"4-7,9\")");
            }
        }
        return result;
    }

    static String format(long m) {
        final StringJoiner joiner = new StringJoiner(",");
        for (int i = 0; i < 64; i++) {
            if ((m & (1L << i)) == 0) continue;
            int end = i;
            while (end < 63 && (m & (1L << (end + 1))) != 0) end++;
            joiner.add(end == i ? Integer.toString(i) : i + "-" + end);
            i = end;
        }
        return joiner.toString();
    }

    /**
     * Parses a SYSTEM_LOGICAL_PROCESSOR_INFORMATION_EX buffer.
     * P = highest efficiency class; lower classes are E if they are behind an L3 cache, LP-E otherwise.
     * On a non-hybrid CPU every core is reported as P.
     */
    static List<Cpu> parseTopology(MemorySegment buffer) {
        final int relationProcessorCore = 0;
        final int relationCache = 2;
        final int[] efficiency = new int[64];
        long present = 0L;
        long l3 = 0L;
        int highest = 0;
        for (long offset = 0; offset < buffer.byteSize(); ) {
            final int relationship = buffer.get(ValueLayout.JAVA_INT_UNALIGNED, offset);
            final int size = buffer.get(ValueLayout.JAVA_INT_UNALIGNED, offset + 4);
            if (size <= 0) throw new IllegalStateException("Malformed processor information");
            if (relationship == relationProcessorCore) {
                // PROCESSOR_RELATIONSHIP: EfficiencyClass at +9, GroupMask[0] at +32
                final int efficiencyClass = Byte.toUnsignedInt(buffer.get(ValueLayout.JAVA_BYTE, offset + 9));
                final long coreMask = buffer.get(ValueLayout.JAVA_LONG_UNALIGNED, offset + 32);
                if (buffer.get(ValueLayout.JAVA_SHORT_UNALIGNED, offset + 40) != 0) {
                    throw new IllegalStateException("multiple processor groups are not supported");
                }
                for (int i = 0; i < 64; i++) {
                    if ((coreMask & (1L << i)) != 0) efficiency[i] = efficiencyClass;
                }
                present |= coreMask;
                highest = Math.max(highest, efficiencyClass);
            } else if (relationship == relationCache && buffer.get(ValueLayout.JAVA_BYTE, offset + 8) == 3) {
                // CACHE_RELATIONSHIP: Level at +8, GroupMask[0] at +40
                l3 |= buffer.get(ValueLayout.JAVA_LONG_UNALIGNED, offset + 40);
            }
            offset += size;
        }

        final List<Cpu> cpus = new ArrayList<>();
        for (int i = 0; i < 64; i++) {
            if ((present & (1L << i)) == 0) continue;
            final boolean hasL3 = (l3 & (1L << i)) != 0;
            final CoreType type = efficiency[i] == highest ? CoreType.P : hasL3 ? CoreType.E : CoreType.LPE;
            cpus.add(new Cpu(i, efficiency[i], hasL3, type));
        }
        return cpus;
    }

    /** Loaded lazily, only on Windows. */
    private static final class Kernel32 {

        private static final Linker LINKER = Linker.nativeLinker();
        private static final SymbolLookup LOOKUP = SymbolLookup.libraryLookup("kernel32", Arena.global());
        private static final Linker.Option LAST_ERROR = Linker.Option.captureCallState("GetLastError");
        private static final MemoryLayout CAPTURE = Linker.Option.captureStateLayout();

        private static final MethodHandle GetCurrentThread = handle("GetCurrentThread",
                FunctionDescriptor.of(ValueLayout.ADDRESS));
        private static final MethodHandle GetCurrentProcess = handle("GetCurrentProcess",
                FunctionDescriptor.of(ValueLayout.ADDRESS));
        private static final MethodHandle GetCurrentProcessorNumber = handle("GetCurrentProcessorNumber",
                FunctionDescriptor.of(ValueLayout.JAVA_INT));
        private static final MethodHandle SetThreadAffinityMask = handle("SetThreadAffinityMask",
                FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG), LAST_ERROR);
        private static final MethodHandle GetProcessAffinityMask = handle("GetProcessAffinityMask",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS), LAST_ERROR);
        private static final MethodHandle GetLogicalProcessorInformationEx = handle("GetLogicalProcessorInformationEx",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS), LAST_ERROR);

        private static MethodHandle handle(String name, FunctionDescriptor descriptor, Linker.Option... options) {
            return LINKER.downcallHandle(LOOKUP.findOrThrow(name), descriptor, options);
        }

        private static String lastError(MemorySegment state) {
            final int offset = Math.toIntExact(CAPTURE.byteOffset(MemoryLayout.PathElement.groupElement("GetLastError")));
            return "Windows error " + state.get(ValueLayout.JAVA_INT, offset);
        }

        static List<Cpu> topology() throws Throwable {
            final int relationAll = 0xffff;
            try (Arena arena = Arena.ofConfined()) {
                final MemorySegment state = arena.allocate(CAPTURE);
                final MemorySegment length = arena.allocate(ValueLayout.JAVA_INT);
                // first call only reports the required size
                final int ignored = (int) GetLogicalProcessorInformationEx.invokeExact(state, relationAll, MemorySegment.NULL, length);
                final int size = length.get(ValueLayout.JAVA_INT, 0);
                if (size <= 0) throw new IllegalStateException(lastError(state));
                final MemorySegment buffer = arena.allocate(size, 8);
                final int ok = (int) GetLogicalProcessorInformationEx.invokeExact(state, relationAll, buffer, length);
                if (ok == 0) throw new IllegalStateException(lastError(state));
                return parseTopology(buffer.asSlice(0, length.get(ValueLayout.JAVA_INT, 0)));
            }
        }

        static long processAffinityMask() throws Throwable {
            try (Arena arena = Arena.ofConfined()) {
                final MemorySegment state = arena.allocate(CAPTURE);
                final MemorySegment process = arena.allocate(ValueLayout.JAVA_LONG);
                final MemorySegment system = arena.allocate(ValueLayout.JAVA_LONG);
                final MemorySegment handle = (MemorySegment) GetCurrentProcess.invokeExact();
                final int ok = (int) GetProcessAffinityMask.invokeExact(state, handle, process, system);
                if (ok == 0) throw new IllegalStateException(lastError(state));
                return process.get(ValueLayout.JAVA_LONG, 0);
            }
        }

        /** Pins the calling thread, verifies it and returns the CPU it is running on. */
        static int pin(long m) throws Throwable {
            try (Arena arena = Arena.ofConfined()) {
                final MemorySegment state = arena.allocate(CAPTURE);
                final MemorySegment thread = (MemorySegment) GetCurrentThread.invokeExact();
                if ((long) SetThreadAffinityMask.invokeExact(state, thread, m) == 0L) {
                    throw new IllegalStateException(lastError(state));
                }
                // the second call returns the previous mask, which must be the one just set
                final long applied = (long) SetThreadAffinityMask.invokeExact(state, thread, m);
                if (applied != m) {
                    throw new IllegalStateException("affinity mismatch: 0x" + Long.toHexString(applied));
                }
                return (int) GetCurrentProcessorNumber.invokeExact();
            }
        }
    }
}
