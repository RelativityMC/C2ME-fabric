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

package com.ishland.c2me.opts.dfc.common.gen.jvm.upscale;

import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeGen;
import com.ishland.c2me.opts.dfc.common.gen.jvm.support.UpscaleAxisMapping;
import com.ishland.c2me.opts.dfc.common.gen.jvm.support.UpscaleSupport;
import net.minecraft.util.math.noise.SamplingRegion;
import net.minecraft.world.gen.sampler.PooledSampleBuffer;
import net.minecraft.world.gen.sampler.SampleBuffer;
import net.minecraft.world.gen.sampler.Sampler;
import net.minecraft.world.gen.sampler.SamplingContext;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.InstructionAdapter;
import org.objectweb.asm.commons.MethodRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.LongAdder;

public final class UpscaleTemplateSupport {

    private static final Logger LOGGER = LoggerFactory.getLogger(UpscaleTemplateSupport.class);
    private static final boolean DUMP_SHAPES = Boolean.getBoolean("c2me.dfc.upscale.dumpShapes");
    private static final Map<UpscaleConfig, UpscaleGeneratedClass> GENERATED_CLASSES_CACHE = new ConcurrentHashMap<>();
    private static final Map<String, LongAdder> SHAPES = new ConcurrentHashMap<>();

    private static final AtomicInteger COUNTER = new AtomicInteger();
    private static final String GENERATED_PACKAGE = "com/ishland/c2me/opts/dfc/common/gen/jvm/generated/upscale/";
    private static final String WEIGHTS_DESC = Type.getMethodDescriptor(Type.getType(float[].class), Type.getType(UpscaleMode.class), Type.INT_TYPE);
    private static final Type[] FILL_ARGS = {
            Type.getType(SampleBuffer.class),
            Type.getType(SamplingRegion.class),
            Type.getType(SampleBuffer.class),
            Type.getType(SamplingRegion.class),
            Type.getType(UpscaleAxisMapping.class),
            Type.getType(UpscaleAxisMapping.class),
            Type.getType(UpscaleAxisMapping.class)
    };
    private static final String FILL_DESC = Type.getMethodDescriptor(
            Type.VOID_TYPE,
            FILL_ARGS
    );

    private static final String TEMPLATE = Type.getInternalName(UpscaleTemplate.class);
    private static final String MODE_DESCRIPTOR = Type.getDescriptor(UpscaleMode.class);
    private static final byte[] TEMPLATE_BYTES = readBytes();

    static {
        if (DUMP_SHAPES) {
            Runtime.getRuntime().addShutdownHook(new Thread(() -> SHAPES.entrySet().stream()
                    .sorted((a, b) -> Long.compare(b.getValue().sum(), a.getValue().sum()))
                    .forEach(entry -> LOGGER.info("upscale fill shape {}: {}", entry.getKey(), entry.getValue().sum()))));
        }
    }

    private UpscaleTemplateSupport() {
    }

    public enum MethodSet {
        SAMPLE("sample", "sampleFromBuffer"),
        FULL_FILL("fillFull"),
        FULL_FILL_2("fillFull2"),
        ;

        private final String[] methods;

        MethodSet(String... methods) {
            this.methods = methods;
        }

        private boolean contains(String name) {
            for (String method : this.methods) {
                if (method.equals(name)) {
                    return true;
                }
            }
            return false;
        }
    }

    public record Spec(UpscaleMode modeX, UpscaleMode modeY, UpscaleMode modeZ,
                       int cellSizeX, int cellSizeY, int cellSizeZ,
                       int cellSizeOutX, int cellSizeOutY, int cellSizeOutZ,
                       int maskedAxes, boolean fullX, boolean fullY, boolean fullZ,
                       String weightsX, String weightsY, String weightsZ) {

    }

    public static void fill(SamplingContext context, Sampler input, SampleBuffer output, SamplingRegion region,
                            UpscaleMode modeX, UpscaleMode modeY, UpscaleMode modeZ,
                            int cellSizeX, int cellSizeY, int cellSizeZ) {
        fill(context, input, output, region, modeX, modeY, modeZ, cellSizeX, cellSizeY, cellSizeZ, true);
    }

    private static void fill(SamplingContext context, Sampler input, SampleBuffer output, SamplingRegion region,
                             UpscaleMode modeX, UpscaleMode modeY, UpscaleMode modeZ,
                             int cellSizeX, int cellSizeY, int cellSizeZ, boolean allowFallback) {
        UpscaleAxisMapping mappingX = UpscaleSupport.mapping(modeX, cellSizeX, region.minBlockX(), region.sizeX(), region.stepBlockX());
        UpscaleAxisMapping mappingY = UpscaleSupport.mapping(modeY, cellSizeY, region.minBlockY(), region.sizeY(), region.stepBlockY());
        UpscaleAxisMapping mappingZ = UpscaleSupport.mapping(modeZ, cellSizeZ, region.minBlockZ(), region.sizeZ(), region.stepBlockZ());
        if (mappingX == null || mappingY == null || mappingZ == null) {
            if (!allowFallback) {
                throw new AssertionError();
            }
            if (DUMP_SHAPES) {
                recordShape("fallback " + modeX.name() + "/" + modeY.name() + "/" + modeZ.name() + " " + cellSizeX + "x" + cellSizeY + "x" + cellSizeZ);
            }
            fillFallback(context, input, output, region, modeX, modeY, modeZ, cellSizeX, cellSizeY, cellSizeZ);
            return;
        }
        if (DUMP_SHAPES) {
            recordShape(describe(modeX, modeY, modeZ, cellSizeX, cellSizeY, cellSizeZ, region, mappingX, mappingY, mappingZ));
        }
        upsample(context, input, output, region, modeX, modeY, modeZ, mappingX, mappingY, mappingZ);
    }

    private static void fillFallback(SamplingContext context, Sampler input, SampleBuffer output, SamplingRegion region,
                                     UpscaleMode modeX, UpscaleMode modeY, UpscaleMode modeZ,
                                     int cellSizeX, int cellSizeY, int cellSizeZ) {
        SamplingRegion blockVolume = new SamplingRegion(
                (region.sizeX() - 1) * region.stepBlockX() + 1,
                (region.sizeY() - 1) * region.stepBlockY() + 1,
                (region.sizeZ() - 1) * region.stepBlockZ() + 1,
                region.minBlockX(),
                region.minBlockY(),
                region.minBlockZ(),
                1,
                1,
                1
        );

        try (PooledSampleBuffer blockBuffer = context.allocateBufferFor(blockVolume)) {
            fill(context, input, blockBuffer, blockVolume, modeX, modeY, modeZ, cellSizeX, cellSizeY, cellSizeZ, false);

            for (int x = 0; x < region.sizeX(); x++) {
                for (int z = 0; z < region.sizeZ(); z++) {
                    for (int y = 0; y < region.sizeY(); y++) {
                        float value = blockBuffer.get(blockVolume.getIndex(x * region.stepBlockX(), y * region.stepBlockY(), z * region.stepBlockZ()));
                        output.set(region.getIndex(x, y, z), value);
                    }
                }
            }
        }
    }

    private static void upsample(SamplingContext context, Sampler input, SampleBuffer output, SamplingRegion region,
                                 UpscaleMode nodeModeX, UpscaleMode nodeModeY, UpscaleMode nodeModeZ,
                                 UpscaleAxisMapping mappingX, UpscaleAxisMapping mappingY, UpscaleAxisMapping mappingZ) {
        if (mappingX.exactlyAligned() && mappingY.exactlyAligned() && mappingZ.exactlyAligned()) {
            input.fill(context, output, region);
            return;
        }

        boolean fullX = UpscaleSupport.isFullCell(mappingX, region.sizeX());
        boolean fullY = UpscaleSupport.isFullCell(mappingY, region.sizeY());
        boolean fullZ = UpscaleSupport.isFullCell(mappingZ, region.sizeZ());
        UpscaleConfig config = UpscaleConfig.of(nodeModeX, nodeModeY, nodeModeZ, mappingX, mappingY, mappingZ, fullX, fullY, fullZ);
        UpscaleGeneratedClass variant = generateBody(config);
        SamplingRegion cellVolume = new SamplingRegion(
                mappingX.cellSampleCount(),
                mappingY.cellSampleCount(),
                mappingZ.cellSampleCount(),
                mappingX.cellSampleMinBlock(),
                mappingY.cellSampleMinBlock(),
                mappingZ.cellSampleMinBlock(),
                mappingX.cellSampleStep(),
                mappingY.cellSampleStep(),
                mappingZ.cellSampleStep()
        );

        try (PooledSampleBuffer cellBuffer = context.allocateBufferFor(cellVolume)) {
            input.fill(context, cellBuffer, cellVolume);
            variant.fill(output, region, cellBuffer, cellVolume, mappingX, mappingY, mappingZ);
        }
    }

    public static UpscaleGeneratedClass generateBody(UpscaleConfig config) {
        return GENERATED_CLASSES_CACHE.computeIfAbsent(config, UpscaleTemplateSupport::generateBody0);
    }

    private static UpscaleGeneratedClass generateBody0(UpscaleConfig config) {
        UpscaleMode modeX = checkMode(config.modeX());
        UpscaleMode modeY = checkMode(config.modeY());
        UpscaleMode modeZ = checkMode(config.modeZ());
        MethodSet methodSet = modeX.samplesPerAxis() == 2 && modeY.samplesPerAxis() == 2 && modeZ.samplesPerAxis() == 2
                ? MethodSet.FULL_FILL_2 : MethodSet.FULL_FILL;
        try {
            return generate(
                    new Spec(
                            modeX, modeY, modeZ,
                            config.cellSizeX(), config.cellSizeY(), config.cellSizeZ(),
                            config.cellSizeX(), config.cellSizeY(), config.cellSizeZ(),
                            0, config.fullX(), config.fullY(), config.fullZ(), "weightsX", "weightsY", "weightsZ"
                    ),
                    methodSet,
                    config.cellSizeX() + "x" + config.cellSizeY() + "x" + config.cellSizeZ()
                            + "M" + config.modeX().name() + "_" + config.modeY().name() + "_" + config.modeZ().name()
                            + "F" + (config.fullX() ? "X" : "") + (config.fullY() ? "Y" : "") + (config.fullZ() ? "Z" : ""));
        } catch (RuntimeException | Error t) {
            LOGGER.error("Failed to generate upscale fill body for config " + config, t);
            throw t;
        }
    }

    private static UpscaleGeneratedClass generate(Spec spec, MethodSet methodSet, String label) {
        String name = GENERATED_PACKAGE + "UpscaleVariant" + COUNTER.getAndIncrement() + methodSet.name() + "C" + label;

        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS | ClassWriter.COMPUTE_FRAMES);
        writer.visit(BytecodeGen.ASM_CLASS_VERSION, Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL | Opcodes.ACC_SUPER,
                name, null, Type.getInternalName(Object.class), new String[]{Type.getInternalName(UpscaleGeneratedClass.class)});

        copyTo(writer, name, "v_", spec, methodSet);
        emitWeights(writer, name, spec);

        InstructionAdapter fill = new InstructionAdapter(writer.visitMethod(Opcodes.ACC_PUBLIC, "fill", FILL_DESC, null, null));
        fill.visitCode();
        for (int i = 0; i < FILL_ARGS.length; i++) {
            fill.load(i + 1, FILL_ARGS[i]);
        }
        fill.invokestatic(name, "v_" + methodSet.methods[0], FILL_DESC, false);
        fill.visitInsn(Opcodes.RETURN);
        fill.visitMaxs(0, 0);
        fill.visitEnd();

        InstructionAdapter constructor = new InstructionAdapter(writer.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null));
        constructor.visitCode();
        constructor.load(0, InstructionAdapter.OBJECT_TYPE);
        constructor.invokespecial(Type.getInternalName(Object.class), "<init>", "()V", false);
        constructor.visitInsn(Opcodes.RETURN);
        constructor.visitMaxs(0, 0);
        constructor.visitEnd();

        writer.visitEnd();
        byte[] bytes = writer.toByteArray();

        try {
            Class<?> defined = defineClass(name, bytes);
            return (UpscaleGeneratedClass) defined.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Failed to instantiate " + name, e);
        }
    }

    public static void copyTo(ClassWriter writer, String target, String prefix, Spec spec, MethodSet methodSet) {
        ClassNode template = new ClassNode();
        new ClassReader(TEMPLATE_BYTES).accept(template, 0);

        Remapper remapper = new Remapper(BytecodeGen.ASM_API_VERSION) {
            @Override
            public String map(String internalName) {
                return TEMPLATE.equals(internalName) ? target : internalName;
            }

            @Override
            public String mapMethodName(String owner, String name, String descriptor) {
                return TEMPLATE.equals(owner) && methodSet.contains(name) ? prefix + name : name;
            }
        };

        for (MethodNode method : template.methods) {
            if (!methodSet.contains(method.name)) {
                continue;
            }
            MethodVisitor visitor = writer.visitMethod(
                    method.access, prefix + method.name, method.desc, method.signature,
                    method.exceptions == null ? null : method.exceptions.toArray(new String[0])
            );
            method.accept(new StubSpecializingMethodVisitor(new MethodRemapper(visitor, remapper), target, spec));
        }
    }

    private static void emitWeights(ClassWriter writer, String className, Spec spec) {
        for (String field : new String[]{spec.weightsX(), spec.weightsY(), spec.weightsZ()}) {
            writer.visitField(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_FINAL, field, "[F", null, null).visitEnd();
        }
        InstructionAdapter clinit = new InstructionAdapter(writer.visitMethod(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null));
        clinit.visitCode();
        emitWeightInit(clinit, className, spec.weightsX(), spec.modeX(), spec.cellSizeX());
        emitWeightInit(clinit, className, spec.weightsY(), spec.modeY(), spec.cellSizeY());
        emitWeightInit(clinit, className, spec.weightsZ(), spec.modeZ(), spec.cellSizeZ());
        clinit.visitInsn(Opcodes.RETURN);
        clinit.visitMaxs(0, 0);
        clinit.visitEnd();
    }

    private static void emitWeightInit(InstructionAdapter clinit, String className, String field,
                                       UpscaleMode mode, int cellSize) {
        mode.emitConstant(clinit);
        clinit.iconst(cellSize);
        clinit.invokestatic(Type.getInternalName(UpscaleSupport.class), "weights", WEIGHTS_DESC, false);
        clinit.putstatic(className, field, "[F");
    }

    private static Class<?> defineClass(String className, byte[] bytes) {
        String binaryName = className.replace('/', '.');
        ClassLoader loader = new ClassLoader(UpscaleTemplateSupport.class.getClassLoader()) {
            @Override
            protected Class<?> findClass(String name) throws ClassNotFoundException {
                if (name.equals(binaryName)) {
                    return super.defineClass(name, bytes, 0, bytes.length);
                }
                throw new ClassNotFoundException(name);
            }
        };
        try {
            return Class.forName(binaryName, false, loader);
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("Failed to define " + binaryName, e);
        }
    }

    private static byte[] readBytes() {
        try (InputStream in = UpscaleTemplate.class.getResourceAsStream("UpscaleTemplate.class")) {
            if (in == null) {
                throw new IllegalStateException("UpscaleTemplate.class not found");
            }
            return in.readAllBytes();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static final class StubSpecializingMethodVisitor extends InstructionAdapter {

        private final String className;
        private final Spec spec;

        private StubSpecializingMethodVisitor(MethodVisitor methodVisitor, String className, Spec spec) {
            super(BytecodeGen.ASM_API_VERSION, methodVisitor);
            this.className = className;
            this.spec = spec;
        }

        private static void requireDescriptor(String name, String descriptor, String expected) {
            if (!expected.equals(descriptor)) {
                throw new IllegalStateException("Unexpected descriptor for " + name + ", found " + descriptor);
            }
        }

        @Override
        public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
            if (opcode == Opcodes.INVOKESTATIC && TEMPLATE.equals(owner)) {
                switch (name) {
                    case "modeX" -> {
                        requireDescriptor(name, descriptor, "()" + MODE_DESCRIPTOR);
                        this.spec.modeX().emitConstant(this);
                        return;
                    }
                    case "modeY" -> {
                        requireDescriptor(name, descriptor, "()" + MODE_DESCRIPTOR);
                        this.spec.modeY().emitConstant(this);
                        return;
                    }
                    case "modeZ" -> {
                        requireDescriptor(name, descriptor, "()" + MODE_DESCRIPTOR);
                        this.spec.modeZ().emitConstant(this);
                        return;
                    }
                    case "cellSizeX" -> {
                        requireDescriptor(name, descriptor, "()I");
                        this.iconst(this.spec.cellSizeX());
                        return;
                    }
                    case "cellSizeY" -> {
                        requireDescriptor(name, descriptor, "()I");
                        this.iconst(this.spec.cellSizeY());
                        return;
                    }
                    case "cellSizeZ" -> {
                        requireDescriptor(name, descriptor, "()I");
                        this.iconst(this.spec.cellSizeZ());
                        return;
                    }
                    case "maskedAxes" -> {
                        requireDescriptor(name, descriptor, "()I");
                        this.iconst(this.spec.maskedAxes());
                        return;
                    }
                    case "cellSizeOutX" -> {
                        requireDescriptor(name, descriptor, "()I");
                        this.iconst(this.spec.cellSizeOutX());
                        return;
                    }
                    case "cellSizeOutY" -> {
                        requireDescriptor(name, descriptor, "()I");
                        this.iconst(this.spec.cellSizeOutY());
                        return;
                    }
                    case "cellSizeOutZ" -> {
                        requireDescriptor(name, descriptor, "()I");
                        this.iconst(this.spec.cellSizeOutZ());
                        return;
                    }
                    case "weightsX" -> {
                        requireDescriptor(name, descriptor, "()[F");
                        this.getstatic(this.className, this.spec.weightsX(), "[F");
                        return;
                    }
                    case "weightsY" -> {
                        requireDescriptor(name, descriptor, "()[F");
                        this.getstatic(this.className, this.spec.weightsY(), "[F");
                        return;
                    }
                    case "weightsZ" -> {
                        requireDescriptor(name, descriptor, "()[F");
                        this.getstatic(this.className, this.spec.weightsZ(), "[F");
                        return;
                    }
                    case "fullX" -> {
                        requireDescriptor(name, descriptor, "()Z");
                        this.iconst(this.spec.fullX() ? 1 : 0);
                        return;
                    }
                    case "fullY" -> {
                        requireDescriptor(name, descriptor, "()Z");
                        this.iconst(this.spec.fullY() ? 1 : 0);
                        return;
                    }
                    case "fullZ" -> {
                        requireDescriptor(name, descriptor, "()Z");
                        this.iconst(this.spec.fullZ() ? 1 : 0);
                        return;
                    }
                    case "nearestX" -> {
                        requireDescriptor(name, descriptor, "()Z");
                        this.iconst(this.spec.modeX().isNearest() ? 1 : 0);
                        return;
                    }
                    case "nearestY" -> {
                        requireDescriptor(name, descriptor, "()Z");
                        this.iconst(this.spec.modeY().isNearest() ? 1 : 0);
                        return;
                    }
                    case "nearestZ" -> {
                        requireDescriptor(name, descriptor, "()Z");
                        this.iconst(this.spec.modeZ().isNearest() ? 1 : 0);
                        return;
                    }
                    case "samplesX" -> {
                        requireDescriptor(name, descriptor, "()I");
                        this.iconst(this.spec.modeX().samplesPerAxis());
                        return;
                    }
                    case "samplesY" -> {
                        requireDescriptor(name, descriptor, "()I");
                        this.iconst(this.spec.modeY().samplesPerAxis());
                        return;
                    }
                    case "samplesZ" -> {
                        requireDescriptor(name, descriptor, "()I");
                        this.iconst(this.spec.modeZ().samplesPerAxis());
                        return;
                    }
                    case "linearX" -> {
                        requireDescriptor(name, descriptor, "()Z");
                        this.iconst(this.spec.modeX().isLinear() ? 1 : 0);
                        return;
                    }
                    case "linearY" -> {
                        requireDescriptor(name, descriptor, "()Z");
                        this.iconst(this.spec.modeY().isLinear() ? 1 : 0);
                        return;
                    }
                    case "linearZ" -> {
                        requireDescriptor(name, descriptor, "()Z");
                        this.iconst(this.spec.modeZ().isLinear() ? 1 : 0);
                        return;
                    }
                    default -> {
                    }
                }
            }
            super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
        }
    }

    private static UpscaleMode checkMode(UpscaleMode mode) {
        int samplesPerAxis = mode.samplesPerAxis();
        if (samplesPerAxis != 1 && samplesPerAxis != 2 && samplesPerAxis != 4) {
            throw new IllegalStateException("Unsupported samples per axis: " + samplesPerAxis + " for upscale mode " + mode.name());
        }
        if ((samplesPerAxis == 1) != mode.isNearest()) {
            throw new IllegalStateException("A single-sample upscale mode must be nearest: " + mode.name());
        }
        return mode;
    }

    private static void recordShape(String shape) {
        SHAPES.computeIfAbsent(shape, key -> new LongAdder()).increment();
    }

    private static String describe(UpscaleMode modeX, UpscaleMode modeY, UpscaleMode modeZ,
                                   int cellSizeX, int cellSizeY, int cellSizeZ,
                                   SamplingRegion region, UpscaleAxisMapping mappingX, UpscaleAxisMapping mappingY, UpscaleAxisMapping mappingZ) {
        return modeX.name() + "/" + modeY.name() + "/" + modeZ.name() + " cell=" + cellSizeX + "x" + cellSizeY + "x" + cellSizeZ
                + describeAxis("X", mappingX, region.sizeX())
                + describeAxis("Y", mappingY, region.sizeY())
                + describeAxis("Z", mappingZ, region.sizeZ());
    }

    private static String describeAxis(String axis, UpscaleAxisMapping mapping, int size) {
        return " " + axis + "[aligned=" + mapping.exactlyAligned()
                + ",nearest=" + mapping.forceNearestNeighborMode()
                + ",outCell=" + mapping.cellSizeOutput()
                + ",minCell=" + mapping.minCellOutput()
                + ",cells=" + mapping.cellOutputCount()
                + ",full=" + UpscaleSupport.isFullCell(mapping, size) + "]";
    }

}
