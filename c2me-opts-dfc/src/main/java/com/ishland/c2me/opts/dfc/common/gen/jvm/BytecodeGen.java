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

import com.ishland.c2me.base.mixin.access.INoiseConfig;
import com.ishland.c2me.base.mixin.access.ISamplerCache;
import com.ishland.c2me.opts.dfc.common.ast.AstNode;
import com.ishland.c2me.opts.dfc.common.ast.McToAst;
import com.ishland.c2me.opts.dfc.common.ast.meta.Axis;
import com.ishland.c2me.opts.dfc.common.ast.misc.ConstantF32Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.ConstantF64Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.ConstantNodeLike;
import com.ishland.c2me.opts.dfc.common.ast.misc.FindTopSurfaceNode;
import com.ishland.c2me.opts.dfc.common.ast.misc.IntervalSelectF32Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.IntervalSelectF64Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.MaskNode;
import com.ishland.c2me.opts.dfc.common.ast.misc.NoiseAstNode;
import com.ishland.c2me.opts.dfc.common.ast.misc.NoiseSource;
import com.ishland.c2me.opts.dfc.common.ast.misc.RangeChoiceF32Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.RangeChoiceF64Node;
import com.ishland.c2me.opts.dfc.common.ast.opto.OptoPasses;
import com.ishland.c2me.opts.dfc.common.ast.opto.passes.StripBlending;
import com.ishland.c2me.opts.dfc.common.ducks.ISamplerCacheExtension;
import com.ishland.c2me.opts.dfc.common.gen.GenDumper;
import com.ishland.c2me.opts.dfc.common.gen.jvm.templates.InterpolationTemplateSupport;
import com.ishland.c2me.opts.dfc.common.util.TreeUtils;
import com.ishland.flowsched.util.Assertions;
import it.unimi.dsi.fastutil.Pair;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntReferencePair;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ReferenceOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import it.unimi.dsi.fastutil.objects.Reference2IntMap;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2ReferenceLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2ReferenceMap;
import it.unimi.dsi.fastutil.objects.ReferenceArrayList;
import net.minecraft.util.math.noise.NoiseSampler;
import net.minecraft.util.math.noise.SamplingRegion;
import net.minecraft.world.gen.densityfunction.DensityFunction;
import net.minecraft.world.gen.densityfunction.DensityFunctionVisitor;
import net.minecraft.world.gen.noise.NoiseConfig;
import net.minecraft.world.gen.sampler.CachingSampler;
import net.minecraft.world.gen.sampler.PooledSampleBuffer;
import net.minecraft.world.gen.sampler.SampleBuffer;
import net.minecraft.world.gen.sampler.Sampler;
import net.minecraft.world.gen.sampler.SamplerCache;
import net.minecraft.world.gen.sampler.SamplingContext;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.Attribute;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.AnalyzerAdapter;
import org.objectweb.asm.commons.InstructionAdapter;
import org.objectweb.asm.tree.MethodNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;
import java.util.stream.Stream;

public final class BytecodeGen {

    public static final int ASM_CLASS_VERSION = Opcodes.V21;
    public static final int ASM_API_VERSION = Opcodes.ASM9;
    private static final boolean ASSERT_COLLAPSED_COORDS = Boolean.getBoolean("c2me.dfc.assertCollapsedCoords");

    private static final Logger LOGGER = LoggerFactory.getLogger(BytecodeGen.class);
    private static final AtomicLong ORDINAL = new AtomicLong();
    private static final String PACKAGE = "com/ishland/c2me/opts/dfc/common/gen/jvm/generated/";
    private static final boolean DUMP_GRAPHS = true;

    private static final Method SAMPLER_SAMPLE_METHOD = findSamplerMethod(
            float.class, SamplingContext.class, int.class, int.class, int.class
    );
    private static final Method SAMPLER_FILL_METHOD = findSamplerMethod(
            void.class, SamplingContext.class, SampleBuffer.class, SamplingRegion.class
    );

    public static final String SINGLE_DESC = Type.getMethodDescriptor(SAMPLER_SAMPLE_METHOD);
    public static final String MULTI_DESC = Type.getMethodDescriptor(SAMPLER_FILL_METHOD);

    private static final String SHIM_CLASS = Type.getInternalName(InvocationShim.class);

    // splitting small leaf is going to hurt more than helps, so keep small leaf inlined
    private static final int LEAF_ALWAYS_INLINE_SIZE = 40;
    private static final int BOUNDARY_SIZE_COST = 40;
    private static final int UNIT_SIZE_BUDGET = 2048;

    private static final String CACHING_SAMPLER_INIT = Type.getMethodDescriptor(
            Type.VOID_TYPE, Type.INT_TYPE, Type.getType(Sampler.class)
    );
    private static final String SHIM_REGION_INT = Type.getMethodDescriptor(Type.INT_TYPE, Type.getType(SamplingRegion.class));
    private static final String SHIM_REGION_CREATE = Type.getMethodDescriptor(
            Type.getType(SamplingRegion.class),
            Type.INT_TYPE, Type.INT_TYPE, Type.INT_TYPE,
            Type.INT_TYPE, Type.INT_TYPE, Type.INT_TYPE,
            Type.INT_TYPE, Type.INT_TYPE, Type.INT_TYPE
    );
    private static final String SHIM_ALLOCATE_BUFFER = Type.getMethodDescriptor(
            Type.getType(PooledSampleBuffer.class), Type.getType(SamplingContext.class), Type.getType(SamplingRegion.class)
    );
    private static final String SHIM_BUFFER_GET = Type.getMethodDescriptor(
            Type.FLOAT_TYPE, Type.getType(SampleBuffer.class), Type.INT_TYPE
    );
    private static final String SHIM_BUFFER_SET = Type.getMethodDescriptor(
            Type.VOID_TYPE, Type.getType(SampleBuffer.class), Type.INT_TYPE, Type.FLOAT_TYPE
    );
    private static final String SHIM_BUFFER_CLOSE = Type.getMethodDescriptor(
            Type.VOID_TYPE, Type.getType(PooledSampleBuffer.class)
    );
    private static final String SHIM_SAMPLER_FILL = Type.getMethodDescriptor(
            Type.VOID_TYPE, Type.getType(Sampler.class), Type.getType(SamplingContext.class),
            Type.getType(SampleBuffer.class), Type.getType(SamplingRegion.class)
    );
    private static final String SHIM_SAMPLER_SAMPLE = Type.getMethodDescriptor(
            Type.FLOAT_TYPE, Type.getType(Sampler.class), Type.getType(SamplingContext.class),
            Type.INT_TYPE, Type.INT_TYPE, Type.INT_TYPE
    );

    private static final Handle LAMBDA_METAFACTORY = new Handle(
            Opcodes.H_INVOKESTATIC,
            Type.getInternalName(java.lang.invoke.LambdaMetafactory.class),
            "metafactory",
            "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;",
            false
    );

    private BytecodeGen() {
    }

    private static Method findSamplerMethod(Class<?> returnType, Class<?>... parameterTypes) {
        for (Method method : Sampler.class.getDeclaredMethods()) {
            if (method.getReturnType() == returnType && Arrays.equals(method.getParameterTypes(), parameterTypes)) {
                return method;
            }
        }
        throw new IllegalStateException("Cannot find Sampler method with return " + returnType + " and parameters " + Arrays.toString(parameterTypes));
    }

    public static Context newContext(NoiseConfig noiseConfig) {
        return new Context(noiseConfig, UNIT_SIZE_BUDGET);
    }

    public static Context newContext(NoiseConfig noiseConfig, int unitBudget) {
        return new Context(noiseConfig, unitBudget);
    }

    public static Context newContext(SamplerCache samplerCache) {
        return new Context(samplerCache, UNIT_SIZE_BUDGET);
    }

    public static Context newContext(SamplerCache samplerCache, int unitBudget) {
        return new Context(samplerCache, unitBudget);
    }

    public static Sampler compile(AstNode root, NoiseConfig noiseConfig) {
        return compile(root, noiseConfig, UNIT_SIZE_BUDGET);
    }

    public static Sampler compile(AstNode root, NoiseConfig noiseConfig, int unitBudget) {
        return compile(java.util.List.of(root), noiseConfig, unitBudget).getRoots()[0];
    }

    public static Sampler compile(AstNode root, SamplerCache samplerCache) {
        return compile(root, samplerCache, UNIT_SIZE_BUDGET);
    }

    public static Sampler compile(AstNode root, SamplerCache samplerCache, int unitBudget) {
        return compile(java.util.List.of(root), samplerCache, unitBudget).getRoots()[0];
    }

    public static CompiledEntry compile(java.util.List<AstNode> roots, NoiseConfig noiseConfig) {
        return compile(roots, noiseConfig, UNIT_SIZE_BUDGET);
    }

    public static CompiledEntry compile(java.util.List<AstNode> roots, NoiseConfig noiseConfig, int unitBudget) {
        Context context = new Context(noiseConfig, unitBudget);
        for (AstNode root : roots) {
            context.registerRoot("root", root);
        }
        return context.finish();
    }

    public static CompiledEntry compile(java.util.List<AstNode> roots, SamplerCache samplerCache) {
        return compile(roots, samplerCache, UNIT_SIZE_BUDGET);
    }

    public static CompiledEntry compile(java.util.List<AstNode> roots, SamplerCache samplerCache, int unitBudget) {
        Context context = new Context(samplerCache, unitBudget);
        for (AstNode root : roots) {
            context.registerRoot("root", root);
        }
        return context.finish();
    }

    public enum UnitKind {
        SINGLE,
        MULTI,
        ;
    }

    public static final class Context {

        private static final boolean TRY_CONTROL_UNIT_SIZE = true;

        private final ClassWriter classWriter;
        private final String simpleClassName;
        private final String className;
        private final SamplerCache samplerCache;
        private final int unitBudget;
        private final Object2ReferenceOpenHashMap<UnitKey, Unit> units = new Object2ReferenceOpenHashMap<>();
        private final Reference2ObjectOpenHashMap<Object, FieldRecord> fields = new Reference2ObjectOpenHashMap<>();
        private final Reference2ObjectOpenHashMap<DensityFunction, Sampler> opaqueCache = new Reference2ObjectOpenHashMap<>();
        private final Reference2ObjectOpenHashMap<Object, StaticFieldRecord> staticFields = new Reference2ObjectOpenHashMap<>();
        private final Reference2ObjectOpenHashMap<AstNode, NoiseSampler> noiseSamplers = new Reference2ObjectOpenHashMap<>();
        private final Object2ReferenceOpenHashMap<String, SamplerFieldRecord> samplerFields = new Object2ReferenceOpenHashMap<>();
        private final Object2ObjectOpenHashMap<Object, CachingSamplerFieldRecord> cachingSamplerFields = new Object2ObjectOpenHashMap<>();
        private final ReferenceArrayList<RootRecord> roots = new ReferenceArrayList<>();
        private final ReferenceArrayList<PendingRoot> pendingRoots = new ReferenceArrayList<>();
        private final Object2IntOpenHashMap<AstNode> cacheIds = new Object2IntOpenHashMap<>();
        private final Object2ReferenceOpenHashMap<String, String> interpolationTemplates = new Object2ReferenceOpenHashMap<>();
        private final Reference2ReferenceMap<DensityFunction, OptoPasses.AstPair> optoCache = new Reference2ReferenceLinkedOpenHashMap<>();
        private final Reference2IntOpenHashMap<DensityFunction> dfRoots = new Reference2IntOpenHashMap<>();

        private int nextUnitId;
        private boolean finished;
        private ClassWriter measureWriter;

        private Context(NoiseConfig noiseConfig, int unitBudget) {
            this(((INoiseConfig) (Object) Objects.requireNonNull(noiseConfig)).getCache(), unitBudget);
            this.dfRoots.defaultReturnValue(-1);
        }

        private Context(SamplerCache samplerCache, int unitBudget) {
            this.samplerCache = Objects.requireNonNull(samplerCache);
            this.unitBudget = unitBudget - unitBudget / 20;
            this.cacheIds.defaultReturnValue(-1);
            this.simpleClassName = "DfcCompiled_" + ORDINAL.getAndIncrement();
            this.className = PACKAGE + this.simpleClassName;
            this.classWriter = new ClassWriter(ClassWriter.COMPUTE_MAXS | ClassWriter.COMPUTE_FRAMES);
            this.classWriter.visit(
                    ASM_CLASS_VERSION,
                    Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL | Opcodes.ACC_SUPER,
                    this.className,
                    null,
                    Type.getInternalName(Object.class),
                    new String[]{Type.getInternalName(CompiledEntry.class)}
            );
        }

        private ClassWriter measureWriter() {
            if (this.measureWriter == null) {
                this.measureWriter = new ClassWriter(ClassWriter.COMPUTE_MAXS);
                this.measureWriter.visit(ASM_CLASS_VERSION, Opcodes.ACC_PUBLIC, this.className, null, Type.getInternalName(Object.class), null);
            }
            return this.measureWriter;
        }

        public int registerRoot(String desc, AstNode root) {
            return registerRoot(desc, root, OptoPasses.AstPair.ofOptimizedOnly(root));
        }

        private int registerRoot(String desc, AstNode root, OptoPasses.AstPair pair) {
            Objects.requireNonNull(root);
            int index = this.pendingRoots.size();
            this.pendingRoots.add(new PendingRoot(desc, root, pair));
            return index;
        }

        private void emitRoot(String desc, AstNode root) {
            int index = this.roots.size();
            String base = "root" + index + "_" + desc;

            AstNode plainRoot = root.transform(StripBlending.INSTANCE);
            boolean needBlendingSpecialization = plainRoot != root;
            if (needBlendingSpecialization) {
                plainRoot = OptoPasses.optimize(plainRoot).optimized();
            }

            AstNode wrapped = wrapRoot(root);
            Unit multi = this.unit(wrapped, UnitKind.MULTI);
            Unit single = this.unit(wrapped, UnitKind.SINGLE);
            String multiEntry = emitEntrypoint(base + "_multi", multi);
            String singleEntry = emitEntrypoint(base + "_single", single);

            String plainMultiEntry = null;
            String plainSingleEntry = null;
            if (needBlendingSpecialization) {
                AstNode plainWrapped = wrapRoot(plainRoot);
                Unit plainMulti = this.unit(plainWrapped, UnitKind.MULTI);
                Unit plainSingle = this.unit(plainWrapped, UnitKind.SINGLE);
                plainMultiEntry = emitEntrypoint(base + "_plain_multi", plainMulti);
                plainSingleEntry = emitEntrypoint(base + "_plain_single", plainSingle);
            }

            this.roots.add(new RootRecord(single, multi, singleEntry, multiEntry, plainSingleEntry, plainMultiEntry));
        }

        private static AstNode wrapRoot(AstNode root) {
            int maskedAxes = AstNode.VariantAxes.AXIS_ALL & ~root.getVariantAxes();
            return maskedAxes != 0 ? new MaskNode(root, maskedAxes, 0, 0, 0) : root;
        }

        private String emitEntrypoint(String name, Unit unit) {
            boolean single = unit.kind() == UnitKind.SINGLE;
            String descriptor = single ? SINGLE_DESC : MULTI_DESC;
            InstructionAdapter m = new InstructionAdapter(this.classWriter.visitMethod(
                    Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL, name, descriptor, null, null
            ));
            m.load(0, InstructionAdapter.OBJECT_TYPE);
            m.load(1, InstructionAdapter.OBJECT_TYPE);
            if (single) {
                m.load(2, Type.INT_TYPE);
                m.load(3, Type.INT_TYPE);
                m.load(4, Type.INT_TYPE);
            } else {
                m.load(2, InstructionAdapter.OBJECT_TYPE);
                m.load(3, InstructionAdapter.OBJECT_TYPE);
            }
            m.invokevirtual(this.className, unit.name(), descriptor, false);
            m.areturn(single ? Type.FLOAT_TYPE : Type.VOID_TYPE);
            m.visitMaxs(0, 0);
            m.visitEnd();
            return name;
        }

        public Unit unit(AstNode node, UnitKind kind) {
            UnitKey key = new UnitKey(node, kind);
            Unit existing = this.units.get(key);
            if (existing != null) {
                return existing;
            }
            String name = "u" + this.nextUnitId++ + (kind == UnitKind.MULTI ? "_multi" : "_single");

            Unit baseUnit = emitUnit(key, node, name);
            int baseSize = baseUnit.estimatedSize();
            Unit unit = baseUnit;
            int size = baseSize;
            int target = this.unitBudget;
            AstNode cut = null;
            int splits = 0;
            while (TRY_CONTROL_UNIT_SIZE && size > this.unitBudget) {
                AstNode candidate = findNodeToSplit(baseUnit, target, baseSize);
                // no bigger subtree left to cut out
                if (candidate == null || candidate == cut) {
                    break;
                }
                cut = candidate;

                // insert split node
                AstNode splitRoot = node.transform(n -> n == candidate ? new SplitNode(n) : n);

                unit = emitUnit(key, splitRoot, name);
                size = unit.estimatedSize();

                splits++;
                target -= target / 8;
            }

            this.units.put(key, unit);
            size = unit.flush(this.classWriter);

            if (size > this.unitBudget) {
                LOGGER.warn("Unit {} ({}) is estimated at {} B, budget is {} B, attempted {} splits", name, node.getClass().getSimpleName(), size, this.unitBudget, splits);
            } else if (splits > 0) {
                LOGGER.info("Split unit {} ({}) {} times, now {} B", name, node.getClass().getSimpleName(), splits, size);
            }
            return unit;
        }

        private Unit emitUnit(UnitKey key, AstNode bodyRoot, String name) {
            Unit unit = new Unit(this, key, bodyRoot, name);
            this.units.put(key, unit);
            unit.emitBody();
            return unit;
        }

        private static int collectBoundaryOverhead(Unit unit, AstNode node) {
            if (BytecodeGenRegistry.isBoundary(node)) {
                return unit.boundaryOverheadSize.getInt(node);
            }
            int[] total = {0};
            TreeUtils.forEachChild(node, child -> total[0] += collectBoundaryOverhead(unit, child));
            return total[0];
        }

        private static AstNode findNodeToSplit(Unit unit, int target, int exactSize) {
            AstNode smallestAbove = null;
            int smallestAboveCost = Integer.MAX_VALUE;
            AstNode largest = null;
            int largestCost = 0;
            for (Reference2IntMap.Entry<AstNode> entry : unit.inlinedSize.reference2IntEntrySet()) {
                AstNode node = entry.getKey();
                int cost = entry.getIntValue();
                if (cost < LEAF_ALWAYS_INLINE_SIZE
                        || node == unit.bodyRoot
                        || node.getReturnType() != AstNode.ReturnType.F32
                        || node instanceof ConstantNodeLike) {
                    continue;
                }
                // splitting a function adds boundary cost
                int saving = cost + collectBoundaryOverhead(unit, node) - BOUNDARY_SIZE_COST;
                if (saving >= (exactSize - target)) {
                    if (saving < smallestAboveCost) {
                        smallestAboveCost = saving;
                        smallestAbove = node;
                    }
                } else if (saving > largestCost) {
                    largestCost = saving;
                    largest = node;
                }
            }
            return smallestAbove != null ? smallestAbove : largest;
        }

        public <T> String newField(Class<T> type, T value) {
            Objects.requireNonNull(value);
            FieldRecord existing = this.fields.get(value);
            if (existing != null) {
                if (existing.type() != type) {
                    throw new IllegalArgumentException("Field type mismatch: %s vs %s".formatted(existing.type(), type));
                }
                return existing.name();
            }
            String name = "field_" + this.fields.size();
            FieldRecord record = new FieldRecord(name, type, this.fields.size(), value);
            this.fields.put(value, record);
            return name;
        }

        public String newStaticField(Object value) {
            Objects.requireNonNull(value);
            if (!value.getClass().isArray()) {
                throw new IllegalArgumentException("Not an array: " + value.getClass());
            }
            StaticFieldRecord existing = this.staticFields.get(value);
            if (existing != null) {
                return existing.name();
            }
            for (StaticFieldRecord record : this.staticFields.values()) {
                if (Objects.deepEquals(record.value(), value)) {
                    this.staticFields.put(value, record);
                    return record.name();
                }
            }
            String name = "constant_" + this.staticFields.size();
            StaticFieldRecord record = new StaticFieldRecord(name, value.getClass(), this.staticFields.size(), value);
            this.staticFields.put(value, record);
            return name;
        }

        public String newSamplerField(Unit singleUnit, Unit multiUnit) {
            String key = singleUnit.name() + "/" + multiUnit.name();
            SamplerFieldRecord existing = this.samplerFields.get(key);
            if (existing != null) {
                return existing.name();
            }
            String name = "sampler_" + this.samplerFields.size();
            this.samplerFields.put(key, new SamplerFieldRecord(name, this.samplerFields.size(), singleUnit, multiUnit));
            return name;
        }

        public String newCachingSamplerField(Object key, String samplerField, int cacheId) {
            CachingSamplerFieldRecord existing = this.cachingSamplerFields.get(key);
            if (existing != null) {
                return existing.name();
            }
            String name = "cache_" + this.cachingSamplerFields.size();
            this.cachingSamplerFields.put(key, new CachingSamplerFieldRecord(name, this.cachingSamplerFields.size(), samplerField, cacheId));
            return name;
        }

        private static <T> List<T> sortedBy(Stream<T> records, ToIntFunction<T> ordinal) {
            return records
                    .map(record -> IntReferencePair.of(ordinal.applyAsInt(record), record))
                    .sorted(Comparator.comparingInt(IntReferencePair::leftInt))
                    .map(Pair::right)
                    .distinct()
                    .toList();
        }

        private void emitFields() {
            for (StaticFieldRecord record : sortedBy(this.staticFields.values().stream(), StaticFieldRecord::ordinal)) {
                this.classWriter.visitField(
                        Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_FINAL,
                        record.name(),
                        Type.getDescriptor(record.type()),
                        null,
                        null
                ).visitEnd();
            }
            for (FieldRecord record : sortedBy(this.fields.values().stream(), FieldRecord::ordinal)) {
                this.classWriter.visitField(
                        Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL,
                        record.name(),
                        Type.getDescriptor(record.type()),
                        null,
                        null
                ).visitEnd();
            }
            for (SamplerFieldRecord record : sortedBy(this.samplerFields.values().stream(), SamplerFieldRecord::ordinal)) {
                this.classWriter.visitField(
                        Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL,
                        record.name(),
                        Type.getDescriptor(CompiledSampler.class),
                        null,
                        null
                ).visitEnd();
            }
            for (CachingSamplerFieldRecord record : sortedBy(this.cachingSamplerFields.values().stream(), CachingSamplerFieldRecord::ordinal)) {
                this.classWriter.visitField(
                        Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL,
                        record.name(),
                        Type.getDescriptor(CachingSampler.class),
                        null,
                        null
                ).visitEnd();
            }
        }

        public void getField(InstructionAdapter m, String fieldName, Class<?> type) {
            m.load(0, InstructionAdapter.OBJECT_TYPE);
            m.getfield(this.className, fieldName, Type.getDescriptor(type));
        }

        public void getStaticField(InstructionAdapter m, String fieldName, Class<?> type) {
            m.getstatic(this.className, fieldName, Type.getDescriptor(type));
        }

        public DensityFunction.CompileContext compileContext() {
            return ((ISamplerCache) this.samplerCache).getContext();
        }

        public String newNoiseField(AstNode node, NoiseSource source) {
            NoiseSampler sampler = this.noiseSamplers.get(node);
            if (sampler == null) {
                sampler = source.resolve(this.compileContext());
                this.noiseSamplers.put(node, sampler);
            }
            return newField(NoiseSampler.class, sampler);
        }

        public int cacheId(AstNode node) {
            int existing = this.cacheIds.getInt(node);
            if (existing >= 0) {
                return existing;
            }
            int id = ((ISamplerCacheExtension) this.samplerCache).c2me$getOrAllocateCache(node);
            this.cacheIds.put(node, id);
            return id;
        }

        public Sampler compileOpaque(DensityFunction densityFunction) {
            Sampler existing = this.opaqueCache.get(densityFunction);
            if (existing != null) {
                return existing;
            }
            Sampler sampler = this.samplerCache != null ? this.samplerCache.getOrCompile(densityFunction) : densityFunction.compile(this.compileContext());
            this.opaqueCache.put(densityFunction, sampler);
            return sampler;
        }

        public String className() {
            return this.className;
        }

        public String interpolationFillMethod(int cellSizeXz, int cellSizeY, int maskedAxes) {
            return this.interpolationTemplate(cellSizeXz, cellSizeY, maskedAxes) + "fill";
        }

        private String interpolationTemplate(int cellSizeXz, int cellSizeY, int maskedAxes) {
            String key = cellSizeXz + "x" + cellSizeY + "/" + maskedAxes;
            String existing = this.interpolationTemplates.get(key);
            if (existing != null) {
                return existing;
            }
            String prefix = "interpolation_t" + this.interpolationTemplates.size() + "_";
            InterpolationTemplateSupport.copyTo(this.classWriter, this.className, prefix, cellSizeXz, cellSizeY, maskedAxes);
            this.interpolationTemplates.put(key, prefix);
            return prefix;
        }

        public CompiledEntry finish() {
            if (this.finished) {
                throw new IllegalStateException("Already finished");
            }
            this.finished = true;
            if (this.pendingRoots.isEmpty()) {
                return null;
            }
            for (PendingRoot root : this.pendingRoots) {
                emitRoot(root.desc(), root.node());
            }
            emitFields();
            emitConstructor();
            emitStaticInitializer();
            emitGetRootsUnsafe();
            this.classWriter.visitEnd();
            byte[] bytes = this.classWriter.toByteArray();
            dump(bytes);
            Class<?> defined = defineClass(this.className, bytes);
            try {
                Constructor<?> constructor = defined.getDeclaredConstructor(Object[].class);
                constructor.setAccessible(true);
                Object[] args = sortedBy(this.fields.values().stream(), FieldRecord::ordinal).stream().map(FieldRecord::value).toArray();
                return (CompiledEntry) constructor.newInstance((Object) args);
            } catch (NoSuchMethodException | InstantiationException | IllegalAccessException |
                     InvocationTargetException e) {
                throw new RuntimeException("Failed to create " + this.simpleClassName, e);
            }
        }

        private void emitConstructor() {
            String descriptor = Type.getMethodDescriptor(Type.VOID_TYPE, Type.getType(Object[].class));
            InstructionAdapter m = new InstructionAdapter(this.classWriter.visitMethod(
                    Opcodes.ACC_PUBLIC, "<init>", descriptor, null, null
            ));
            m.load(0, InstructionAdapter.OBJECT_TYPE);
            m.invokespecial(Type.getInternalName(Object.class), "<init>", "()V", false);
            for (FieldRecord record : sortedBy(this.fields.values().stream(), FieldRecord::ordinal)) {
                m.load(0, InstructionAdapter.OBJECT_TYPE);
                m.load(1, InstructionAdapter.OBJECT_TYPE);
                m.iconst(record.ordinal());
                m.aload(InstructionAdapter.OBJECT_TYPE);
                m.checkcast(Type.getType(record.type()));
                m.putfield(this.className, record.name(), Type.getDescriptor(record.type()));
            }

            this.classWriter.visitField(
                    Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL,
                    "roots",
                    Type.getDescriptor(Sampler[].class),
                    null,
                    null
            ).visitEnd();
            m.load(0, InstructionAdapter.OBJECT_TYPE);
            m.iconst(this.roots.size());
            m.newarray(Type.getType(Sampler.class));
            for (int i = 0; i < this.roots.size(); i++) {
                RootRecord root = this.roots.get(i);
                m.dup();
                m.iconst(i);
                if (root.plainMultiEntry() != null) {
                    m.anew(Type.getType(BlendAwareSampler.class));
                    m.dup();
                    emitSampler(m, root.singleEntry(), root.multiEntry());
                    emitSampler(m, root.plainSingleEntry(), root.plainMultiEntry());
                    m.invokespecial(
                            Type.getInternalName(BlendAwareSampler.class),
                            "<init>",
                            Type.getMethodDescriptor(Type.VOID_TYPE, Type.getType(Sampler.class), Type.getType(Sampler.class)),
                            false
                    );
                } else {
                    emitSampler(m, root.singleEntry(), root.multiEntry());
                }
                m.visitInsn(Opcodes.AASTORE);
            }
            m.putfield(this.className, "roots", Type.getDescriptor(Sampler[].class));

            for (SamplerFieldRecord record : sortedBy(this.samplerFields.values().stream(), SamplerFieldRecord::ordinal)) {
                m.load(0, InstructionAdapter.OBJECT_TYPE);
                emitSampler(m, record.singleUnit(), record.multiUnit());
                m.putfield(this.className, record.name(), Type.getDescriptor(CompiledSampler.class));
            }

            for (CachingSamplerFieldRecord record : sortedBy(this.cachingSamplerFields.values().stream(), CachingSamplerFieldRecord::ordinal)) {
                m.load(0, InstructionAdapter.OBJECT_TYPE);
                m.anew(Type.getType(CachingSampler.class));
                m.dup();
                m.iconst(record.cacheId());
                m.load(0, InstructionAdapter.OBJECT_TYPE);
                m.getfield(this.className, record.samplerField(), Type.getDescriptor(CompiledSampler.class));
                m.invokespecial(Type.getInternalName(CachingSampler.class), "<init>", CACHING_SAMPLER_INIT, false);
                m.putfield(this.className, record.name(), Type.getDescriptor(CachingSampler.class));
            }

            m.areturn(Type.VOID_TYPE);
            m.visitMaxs(0, 0);
            m.visitEnd();
        }

        private void emitStaticInitializer() {
            if (this.staticFields.isEmpty()) {
                return;
            }
            InstructionAdapter m = new InstructionAdapter(this.classWriter.visitMethod(
                    Opcodes.ACC_STATIC, "<clinit>", "()V", null, null
            ));
            for (StaticFieldRecord record : sortedBy(this.staticFields.values().stream().distinct(), StaticFieldRecord::ordinal)) {
                if (record.type() != float[].class) {
                    throw new UnsupportedOperationException("Unsupported static field type: " + record.type());
                }
                float[] values = (float[]) record.value();
                m.iconst(values.length);
                m.newarray(Type.FLOAT_TYPE);
                for (int i = 0; i < values.length; i++) {
                    m.dup();
                    m.iconst(i);
                    m.fconst(values[i]);
                    m.visitInsn(Opcodes.FASTORE);
                }
                m.putstatic(this.className, record.name(), Type.getDescriptor(record.type()));
            }
            m.areturn(Type.VOID_TYPE);
            m.visitMaxs(0, 0);
            m.visitEnd();
        }

        private void emitGetRootsUnsafe() {
            String descriptor = Type.getMethodDescriptor(Type.getType(Sampler[].class));
            InstructionAdapter m = new InstructionAdapter(this.classWriter.visitMethod(
                    Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL, "getRootsUnsafe", descriptor, null, null
            ));
            m.load(0, InstructionAdapter.OBJECT_TYPE);
            m.getfield(this.className, "roots", Type.getDescriptor(Sampler[].class));
            m.areturn(InstructionAdapter.OBJECT_TYPE);
            m.visitMaxs(0, 0);
            m.visitEnd();
        }

        private void emitSampler(InstructionAdapter m, Unit singleUnit, Unit multiUnit) {
            emitSampler(m, singleUnit.name(), multiUnit.name());
        }

        private void emitSampler(InstructionAdapter m, String singleEntry, String multiEntry) {
            Type samplerType = Type.getType(CompiledSampler.class);
            Type multiCallType = Type.getType(CompiledSampler.MultiCall.class);
            Type singleCallType = Type.getType(CompiledSampler.SingleCall.class);
            Type selfType = Type.getObjectType(this.className);

            m.anew(samplerType);
            m.dup();

            m.load(0, InstructionAdapter.OBJECT_TYPE);
            m.invokedynamic(
                    "doMulti",
                    Type.getMethodDescriptor(multiCallType, selfType),
                    LAMBDA_METAFACTORY,
                    new Object[]{
                            Type.getMethodType(MULTI_DESC),
                            new Handle(Opcodes.H_INVOKEVIRTUAL, this.className, multiEntry, MULTI_DESC, false),
                            Type.getMethodType(MULTI_DESC)
                    }
            );

            m.load(0, InstructionAdapter.OBJECT_TYPE);
            m.invokedynamic(
                    "doSingle",
                    Type.getMethodDescriptor(singleCallType, selfType),
                    LAMBDA_METAFACTORY,
                    new Object[]{
                            Type.getMethodType(SINGLE_DESC),
                            new Handle(Opcodes.H_INVOKEVIRTUAL, this.className, singleEntry, SINGLE_DESC, false),
                            Type.getMethodType(SINGLE_DESC)
                    }
            );

            m.invokespecial(
                    samplerType.getInternalName(),
                    "<init>",
                    Type.getMethodDescriptor(Type.VOID_TYPE, multiCallType, singleCallType),
                    false
            );
        }

        private void dump(byte[] bytes) {
            try {
                Path path = GenDumper.dumpClass(this.simpleClassName, bytes);
                if (DUMP_GRAPHS) {
                    GenDumper.dumpDot(this.simpleClassName, path, dumpRoots(), o -> null);
                }
            } catch (Throwable t) {
                LOGGER.warn("Failed to dump generated class {}", this.simpleClassName, t);
            }
        }

        private Map<String, OptoPasses.AstPair> dumpRoots() {
            Map<String, OptoPasses.AstPair> roots = new LinkedHashMap<>();
            for (int i = 0; i < this.pendingRoots.size(); i++) {
                PendingRoot root = this.pendingRoots.get(i);
                String key = root.desc() + "#" + i;
                roots.put(key, root.pair());
            }
            return roots;
        }

        private static Class<?> defineClass(String className, byte[] bytes) {
            String binaryName = className.replace('/', '.');
            ClassLoader loader = new ClassLoader(BytecodeGen.class.getClassLoader()) {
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

        private OptoPasses.AstPair optimizeCached(DensityFunction densityFunction) {
            return this.optoCache.computeIfAbsent(densityFunction, (DensityFunction df) -> {
                AstNode ast = McToAst.toAst(df);
                return OptoPasses.optimize(ast);
            });
        }

        private DensityFunction runNoopVisitorPass(DensityFunction df) {
            DensityFunctionVisitor visitor = new DensityFunctionVisitor() {
                @Override
                public DensityFunction visit(DensityFunction func) {
                    return func.accept(this);
                }
            };
            return visitor.visit(df);
        }

        public int registerDF(String desc, DensityFunction df) {
            if (this.dfRoots.containsKey(df)) {
                return this.dfRoots.getInt(df);
            }
            OptoPasses.AstPair pair = optimizeCached(runNoopVisitorPass(df));
            if (pair.optimized() instanceof ConstantF32Node) {
                return -1;
            }
            Assertions.assertTrue(pair.optimized().getReturnType() == AstNode.ReturnType.F32, "Node isn't F32: %s", pair.optimized().getReturnType());
            int index = this.registerRoot(desc, pair.optimized(), pair);
            this.dfRoots.put(df, index);
            return index;
        }

        public Reference2IntMap<DensityFunction> getDFRoots() {
            return this.dfRoots;
        }

    }

    public static final class Unit {

        private final Context context;
        private final UnitKey key;
        private final AstNode bodyRoot;
        private final String name;
        private final MethodNode methodNode;
        private final MethodBytecodeCounter counter;
        private final InstructionAdapter m;
        private final Label start = new Label();
        private final Label end = new Label();
        private final ReferenceArrayList<Local> locals = new ReferenceArrayList<>();
        private final Object2ReferenceOpenHashMap<AstNode, BoundarySlot> boundarySlots = new Object2ReferenceOpenHashMap<>();
        private final ArrayList<Consumer<Unit>> multiCleanups = new ArrayList<>();
        private final Reference2IntOpenHashMap<AstNode> inlinedSize = new Reference2IntOpenHashMap<>();
        private final Reference2IntOpenHashMap<AstNode> boundaryOverheadSize = new Reference2IntOpenHashMap<>();
        private Object2IntOpenHashMap<AstNode> occurrences;

        private int nextLocal;
        private int ctxLocal;
        private int outLocal;
        private int multiRegionLocal;
        private int sizeX = -1, sizeY = -1, sizeZ = -1, minX = -1, minY = -1, minZ = -1, stepX = -1, stepY = -1, stepZ = -1;
        private int invariantAxes;
        private ScopeFrame frame;
        private boolean multiLoopEmitted;
        private int size = -1;

        private Unit(Context context, UnitKey key, AstNode bodyRoot, String name) {
            this.context = context;
            this.key = key;
            this.bodyRoot = bodyRoot;
            this.name = name;

            int access = Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL;
            String descriptor = key.kind() == UnitKind.SINGLE ? SINGLE_DESC : MULTI_DESC;

            this.methodNode = new MethodNode(access, name, descriptor, null, null);
            AnnotationVisitor nodeType = this.methodNode.visitAnnotation(Type.getDescriptor(NodeType.class), false);
            nodeType.visit("value", Type.getType(key.node().getClass()));
            nodeType.visitEnd();
            this.counter = new MethodBytecodeCounter(
                    context.measureWriter().visitMethod(access, name, descriptor, null, null), true
            );
            this.m = new InstructionAdapter(new AnalyzerAdapter(
                    context.className(), access, name, descriptor, new MethodVisitorCounterForwarder(this.methodNode, this.counter)
            ));

            recordLocal("this", Type.getObjectType(context.className()), 0);
            this.ctxLocal = recordLocal("ctx", Type.getType(SamplingContext.class), 1);
            if (key.kind() == UnitKind.SINGLE) {
                int x = recordLocal("x", Type.INT_TYPE, 2);
                int y = recordLocal("y", Type.INT_TYPE, 3);
                int z = recordLocal("z", Type.INT_TYPE, 4);
                this.frame = new ScopeFrame(null, x, y, z, -1, -1, -1, -1, UnitKind.SINGLE, false, false,
                        ScopeFrame.newSliceIndexes(), ScopeFrame.newSliceRegions());
            } else {
                this.outLocal = recordLocal("out", Type.getType(SampleBuffer.class), 2);
                this.multiRegionLocal = recordLocal("region", Type.getType(SamplingRegion.class), 3);
                this.frame = new ScopeFrame(null, -1, -1, -1, -1, -1, -1, -1, UnitKind.MULTI, false, false,
                        ScopeFrame.newSliceIndexes(), ScopeFrame.newSliceRegions());
            }
        }

        public interface MultiRegionLoopBody {
            void emit(Unit unit, int blockX, int blockY, int blockZ, int index);
        }

        public AstNode node() {
            return this.key.node();
        }

        public UnitKind kind() {
            return this.key.kind();
        }

        public String name() {
            return this.name;
        }

        private void emitBody() {
            this.m.visitLabel(this.start);
            switch (this.key.kind()) {
                case SINGLE -> emitSingleBody();
                case MULTI -> emitMultiBody();
            }
            this.m.visitLabel(this.end);
            writeLocalVariables();
            this.m.visitMaxs(0, 0);
            this.m.visitEnd();
        }

        private void emitSingleBody() {
            AstNode node = this.bodyRoot;
            if (node.getReturnType() == AstNode.ReturnType.F64) {
                throw new IllegalArgumentException("Bad return type");
            }
            if (BytecodeGenRegistry.isBoundary(node)) {
                int maskedAxes = AstNode.VariantAxes.AXIS_ALL & ~node.getVariantAxes();
                if (maskedAxes != 0) {
                    ScopeFrame parent = this.frame;
                    this.frame = parent.child(
                            (maskedAxes & AstNode.VariantAxes.AXIS_X) != 0 ? allocateZeroLocal("maskX") : parent.x,
                            (maskedAxes & AstNode.VariantAxes.AXIS_Y) != 0 ? allocateZeroLocal("maskY") : parent.y,
                            (maskedAxes & AstNode.VariantAxes.AXIS_Z) != 0 ? allocateZeroLocal("maskZ") : parent.z,
                            false);
                }
                BytecodeGenRegistry.emitBoundarySingle(node, this, new Value.Stack());
            } else {
                emitOperand(node);
            }
            this.m.areturn(Type.FLOAT_TYPE);
        }

        private void emitMultiBody() {
            hoistRegion();
            if (BytecodeGenRegistry.isBoundary(this.bodyRoot)) {
                BytecodeGenRegistry.emitBoundaryMulti(this.bodyRoot, this);
            } else {
                emitPointwiseMultiBody(this.bodyRoot);
            }
            this.m.areturn(Type.VOID_TYPE);
        }

        public void emitPointwiseMultiBody(AstNode node) {
            if (node.getReturnType() != AstNode.ReturnType.F32) {
                throw new IllegalArgumentException("Bad return value");
            }
            if (node instanceof FindTopSurfaceNode findTopSurface) {
                prepareMultiBoundariesEagerly(findTopSurface.upperBound);
                prepareMultiBoundariesEagerly(findTopSurface.lowerBound);
            } else {
                TreeUtils.forEachChild(node, this::prepareMultiBoundariesEagerly);
            }
            emitMultiWithCleanup(() -> {
                emitMultiRegionLoop((unit, blockX, blockY, blockZ, index) -> {
                    unit.emitMultiOutputSetPrologue(index);
                    unit.emitOperand(node);
                    unit.emitMultiOutputSetEpilogue();
                });
            });
        }

        private void emitMultiWithCleanup(Runnable body) {
            if (this.multiCleanups.isEmpty()) {
                body.run();
                return;
            }
            Label tryStart = new Label();
            Label tryEnd = new Label();
            Label handler = new Label();
            Label cleanup = new Label();
            Label done = new Label();
            int exception = allocateLocal("exception", Type.getType(Throwable.class));
            this.m.aconst(null);
            this.m.store(exception, InstructionAdapter.OBJECT_TYPE);
            this.m.visitTryCatchBlock(tryStart, tryEnd, handler, null);
            this.m.visitLabel(tryStart);
            this.m.visitInsn(Opcodes.NOP);
            body.run();
            this.m.visitLabel(tryEnd);
            this.m.goTo(cleanup);
            this.m.visitLabel(handler);
            this.m.store(exception, InstructionAdapter.OBJECT_TYPE);
            this.m.visitLabel(cleanup);
            for (Consumer<Unit> cleanupEmitter : this.multiCleanups) {
                cleanupEmitter.accept(this);
            }
            this.m.load(exception, InstructionAdapter.OBJECT_TYPE);
            this.m.ifnull(done);
            this.m.load(exception, InstructionAdapter.OBJECT_TYPE);
            this.m.athrow();
            this.m.visitLabel(done);
        }

        private void hoistRegion() {
            int invariantAxes = this.key.node() instanceof MaskNode ? 0 : AstNode.VariantAxes.AXIS_ALL & ~this.key.node().getVariantAxes();
            this.invariantAxes = invariantAxes;
            boolean pruneX = isPrunableHoist(Axis.X, invariantAxes);
            boolean pruneY = isPrunableHoist(Axis.Y, invariantAxes);
            boolean pruneZ = isPrunableHoist(Axis.Z, invariantAxes);
            this.sizeX = hoistRegionSize("invokeSamplingRegionSizeX", "sizeX", Axis.X, invariantAxes, pruneX);
            this.sizeY = hoistRegionSize("invokeSamplingRegionSizeY", "sizeY", Axis.Y, invariantAxes, pruneY);
            this.sizeZ = hoistRegionSize("invokeSamplingRegionSizeZ", "sizeZ", Axis.Z, invariantAxes, pruneZ);
            this.minX = hoistRegionMin("invokeSamplingRegionMinBlockX", "minX", Axis.X, invariantAxes, pruneX);
            this.minY = hoistRegionMin("invokeSamplingRegionMinBlockY", "minY", Axis.Y, invariantAxes, pruneY);
            this.minZ = hoistRegionMin("invokeSamplingRegionMinBlockZ", "minZ", Axis.Z, invariantAxes, pruneZ);
            this.stepX = hoistRegionValue("invokeSamplingRegionStepBlockX", "stepX", pruneX);
            this.stepY = hoistRegionValue("invokeSamplingRegionStepBlockY", "stepY", pruneY);
            this.stepZ = hoistRegionValue("invokeSamplingRegionStepBlockZ", "stepZ", pruneZ);
        }

        private boolean isPrunableHoist(Axis axis, int invariantAxes) {
            return (invariantAxes & axis.getVariantAxes()) != 0
                    && !hasVariantDescendant(this.key.node(), axis.getVariantAxes());
        }

        private static boolean hasVariantDescendant(AstNode node, int axisMask) {
            boolean[] found = {false};
            TreeUtils.forEachChild(node, child -> {
                if ((child.getVariantAxes() & axisMask) != 0) {
                    found[0] = true;
                } else if (!found[0]) {
                    found[0] = hasVariantDescendant(child, axisMask);
                }
            });
            return found[0];
        }

        private int hoistRegionSize(String shimMethod, String localName, Axis axis, int invariantAxes, boolean prune) {
            int local = prune ? -1 : allocateLocal(localName, Type.INT_TYPE);
            this.m.load(this.multiRegionLocal, InstructionAdapter.OBJECT_TYPE);
            this.m.invokestatic(SHIM_CLASS, shimMethod, SHIM_REGION_INT, false);
            if ((invariantAxes & axis.getVariantAxes()) != 0) {
                Label collapsed = new Label();
                this.m.iconst(1);
                this.m.ificmpeq(collapsed);
                this.m.anew(Type.getType(AssertionError.class));
                this.m.dup();
                this.m.aconst("Expected a collapsed sampling axis");
                this.m.invokespecial(Type.getInternalName(AssertionError.class), "<init>", "(Ljava/lang/Object;)V", false);
                this.m.athrow();
                this.m.visitLabel(collapsed);
                if (prune) {
                    return -1;
                }
                this.m.iconst(1);
            }
            this.m.store(local, Type.INT_TYPE);
            return local;
        }

        private int hoistRegionMin(String shimMethod, String localName, Axis axis, int invariantAxes, boolean prune) {
            if (prune) {
                return -1;
            }
            int local = allocateLocal(localName, Type.INT_TYPE);
            if ((invariantAxes & axis.getVariantAxes()) != 0) {
                if (ASSERT_COLLAPSED_COORDS) {
                    Label collapsed = new Label();
                    this.m.load(this.multiRegionLocal, InstructionAdapter.OBJECT_TYPE);
                    this.m.invokestatic(SHIM_CLASS, shimMethod, SHIM_REGION_INT, false);
                    this.m.iconst(0);
                    this.m.ificmpeq(collapsed);
                    this.m.anew(Type.getType(AssertionError.class));
                    this.m.dup();
                    this.m.aconst("Expected a collapsed sampling coordinate");
                    this.m.invokespecial(Type.getInternalName(AssertionError.class), "<init>", "(Ljava/lang/Object;)V", false);
                    this.m.athrow();
                    this.m.visitLabel(collapsed);
                }
                this.m.iconst(0);
            } else {
                this.m.load(this.multiRegionLocal, InstructionAdapter.OBJECT_TYPE);
                this.m.invokestatic(SHIM_CLASS, shimMethod, SHIM_REGION_INT, false);
            }
            this.m.store(local, Type.INT_TYPE);
            return local;
        }

        private int hoistRegionValue(String shimMethod, String localName, boolean prune) {
            if (prune) {
                return -1;
            }
            int local = allocateLocal(localName, Type.INT_TYPE);
            this.m.load(this.multiRegionLocal, InstructionAdapter.OBJECT_TYPE);
            this.m.invokestatic(SHIM_CLASS, shimMethod, SHIM_REGION_INT, false);
            this.m.store(local, Type.INT_TYPE);
            return local;
        }

        private int allocateBlockCoord(String name, int cell, int min, int step) {
            int local = allocateLocal(name, Type.INT_TYPE);
            this.m.load(cell, Type.INT_TYPE);
            this.m.load(step, Type.INT_TYPE);
            this.m.mul(Type.INT_TYPE);
            this.m.load(min, Type.INT_TYPE);
            this.m.add(Type.INT_TYPE);
            this.m.store(local, Type.INT_TYPE);
            return local;
        }

        public Value emitValue(AstNode node) {
            if (node instanceof ConstantNodeLike) {
                return constantValue(node);
            }
            int cached = lookupCached(node);
            if (cached != -1) {
                return new Value.Local(cached);
            }
            Type type = BytecodeEmitter.toASMType(node.getReturnType());
            int dst = allocateLocal(node.getClass().getSimpleName(), type);
            emitInto(node, new Value.Local(dst));
            this.frame.locals.put(node, dst);
            return new Value.Local(dst);
        }

        private static Value constantValue(AstNode node) {
            if (node instanceof ConstantF32Node f32) {
                return Value.Constant.ofF32(f32.getValue());
            }
            if (node instanceof ConstantF64Node f64) {
                return Value.Constant.ofF64(f64.getValue());
            }
            throw new IllegalArgumentException("Unknown constant node: " + node.getClass().getName());
        }

        public void emitOperand(AstNode node) {
            Type type = BytecodeEmitter.toASMType(node.getReturnType());
            int cached = lookupCached(node);
            if (cached != -1) {
                this.m.load(cached, type);
                return;
            }
            if (occurrences(node) == 1) {
                emitInto(node, new Value.Stack());
                return;
            }
            emitValue(node).load(this.m, type);
        }

        private int occurrences(AstNode node) {
            if (this.occurrences == null) {
                this.occurrences = new Object2IntOpenHashMap<>();
                countOccurrences(this.bodyRoot, true);
            }
            return this.occurrences.getInt(node);
        }

        private void countOccurrences(AstNode node, boolean descendBoundary) {
            this.occurrences.addTo(node, 1);
            if (!descendBoundary && BytecodeGenRegistry.isBoundary(node)) {
                return;
            }
            TreeUtils.forEachChild(node, child -> countOccurrences(child, false));
        }

        private int lookupCached(AstNode node) {
            for (ScopeFrame frame = this.frame; frame != null; frame = frame.parent) {
                int local = frame.locals.get(node);
                if (local != -1) {
                    return local;
                }
                if (frame.isolated) {
                    break;
                }
            }
            return -1;
        }

        /**
         * Emits {@code node} into {@code dst} without allocating. Pointwise emitters that evaluate
         * a child only on one branch must use this inside the branch.
         */
        public void emitInto(AstNode node, Value dst) {
            if (BytecodeGenRegistry.isBoundary(node)) {
                if (this.frame.emitMode == UnitKind.SINGLE) {
                    Unit child = this.context.unit(node, UnitKind.SINGLE);
                    callSingle(child);
                    if (node.getReturnType() == AstNode.ReturnType.F64) {
                        this.m.cast(Type.FLOAT_TYPE, Type.DOUBLE_TYPE);
                        dst.store(this.m, Type.DOUBLE_TYPE);
                    } else {
                        dst.store(this.m, Type.FLOAT_TYPE);
                    }
                } else {
                    assertAllowNodeEmit();
                    BoundarySlot slot = this.boundarySlots.get(node);
                    if (slot == null) {
                        throw new IllegalStateException("Boundary was not prepared for multi: " + node.getClass().getName());
                    }
                    if (slot.lazy()) {
                        triggerMultiBoundaryEval(node, slot);
                    }
                    int sliceIndex = sliceIndex(slot.maskedAxes());
                    if (sliceIndex >= 0) {
                        emitMultiBufferGet(slot.local(), sliceIndex, dst);
                    } else if (slot.maskedAxes() != 0) {
                        throw new IllegalStateException("Should have pre-allocated a slice index");
                    } else {
                        emitMultiBufferGet(slot.local(), dst);
                    }
                }
                return;
            }
            assertAllowNodeEmit();
            int start = this.counter.getSize();
            BytecodeGenRegistry.emitPointwise(node, this, dst, this.frame.emitMode);
            this.inlinedSize.addTo(node, this.counter.getSize() - start);
        }

        public void emitSingleInto(AstNode node, Value dst, int x, int y, int z) {
            if (BytecodeGenRegistry.isBoundary(node)) {
                Unit child = this.context.unit(node, UnitKind.SINGLE);
                callSingle(child, x, y, z);
                Type type = BytecodeEmitter.toASMType(node.getReturnType());
                if (type == Type.DOUBLE_TYPE) {
                    this.m.cast(Type.FLOAT_TYPE, Type.DOUBLE_TYPE);
                    dst.store(this.m, Type.DOUBLE_TYPE);
                } else {
                    dst.store(this.m, Type.FLOAT_TYPE);
                }
                return;
            }

            this.frame = this.frame.single(x, y, z);
            try {
                BytecodeGenRegistry.emitPointwise(node, this, dst, UnitKind.SINGLE);
            } finally {
                popScopeFrame();
            }
        }

        public void emitMultiRegionLoop(MultiRegionLoopBody body) {
            if (this.key.kind() != UnitKind.MULTI) {
                throw new IllegalStateException("Region loops are only available in a multi unit");
            }
            if (this.multiLoopEmitted) {
                throw new IllegalStateException("Only one multi region loop is supported per unit");
            }
            this.multiLoopEmitted = true;

            boolean invariantZ = isInvariantAxis(Axis.Z);
            boolean invariantX = isInvariantAxis(Axis.X);
            boolean invariantY = isInvariantAxis(Axis.Y);
            int z = invariantZ ? allocateZeroLocal("z") : allocateLocal("z", Type.INT_TYPE);
            int x = invariantX ? allocateZeroLocal("x") : allocateLocal("x", Type.INT_TYPE);
            int y = invariantY ? allocateZeroLocal("y") : allocateLocal("y", Type.INT_TYPE);
            int index = allocateLocal("index", Type.INT_TYPE);

            this.m.iconst(0);
            this.m.store(index, Type.INT_TYPE);

            if (invariantZ) {
                emitXLevel(body, z, x, y, z, index, invariantX, invariantY);
            } else {
                this.m.iconst(0);
                this.m.store(z, Type.INT_TYPE);
                Label zCond = new Label();
                Label zEnd = new Label();
                this.m.visitLabel(zCond);
                this.m.load(z, Type.INT_TYPE);
                this.m.load(multiSizeLocal(Axis.Z), Type.INT_TYPE);
                this.m.ificmpge(zEnd);
                int blockZ = this.allocateBlockCoord("blockZ", z, multiMinLocal(Axis.Z), multiStepLocal(Axis.Z));

                emitXLevel(body, blockZ, x, y, z, index, invariantX, invariantY);

                advanceSliceIndexZ(!invariantX, !invariantY);
                this.m.iinc(z, 1);
                this.m.goTo(zCond);
                this.m.visitLabel(zEnd);
            }
            popScopeFrame();
        }

        private void emitXLevel(MultiRegionLoopBody body, int blockZ, int x, int y, int z, int index,
                                boolean invariantX, boolean invariantY) {
            if (invariantX) {
                emitYLevel(body, blockZ, x, x, y, z, index, invariantY);
            } else {
                this.m.iconst(0);
                this.m.store(x, Type.INT_TYPE);
                Label xCond = new Label();
                Label xEnd = new Label();
                this.m.visitLabel(xCond);
                this.m.load(x, Type.INT_TYPE);
                this.m.load(multiSizeLocal(Axis.X), Type.INT_TYPE);
                this.m.ificmpge(xEnd);
                int blockX = this.allocateBlockCoord("blockX", x, multiMinLocal(Axis.X), multiStepLocal(Axis.X));

                emitYLevel(body, blockZ, blockX, x, y, z, index, invariantY);

                advanceSliceIndexX(!invariantY);
                this.m.iinc(x, 1);
                this.m.goTo(xCond);
                this.m.visitLabel(xEnd);
            }
        }

        private void emitYLevel(MultiRegionLoopBody body, int blockZ, int blockX, int x, int y, int z, int index,
                                boolean invariantY) {
            if (invariantY) {
                emitLoopBody(body, blockZ, blockX, y, x, y, z, index);
                this.m.iinc(index, 1);
                return;
            } else {
                this.m.iconst(0);
                this.m.store(y, Type.INT_TYPE);
                Label yCond = new Label();
                Label yEnd = new Label();
                this.m.visitLabel(yCond);
                this.m.load(y, Type.INT_TYPE);
                this.m.load(multiSizeLocal(Axis.Y), Type.INT_TYPE);
                this.m.ificmpge(yEnd);
                int blockY = this.allocateBlockCoord("blockY", y, multiMinLocal(Axis.Y), multiStepLocal(Axis.Y));

                emitLoopBody(body, blockZ, blockX, blockY, x, y, z, index);
                this.m.iinc(index, 1);

                advanceSliceIndexY();
                this.m.iinc(y, 1);
                this.m.goTo(yCond);
                this.m.visitLabel(yEnd);
            }
        }

        private void emitLoopBody(MultiRegionLoopBody body, int blockZ, int blockX, int blockY,
                                  int x, int y, int z, int index) {
            this.frame = this.frame.loop(blockX, blockY, blockZ, x, y, z, index);
            body.emit(this, blockX, blockY, blockZ, index);
        }

        private boolean isInvariantAxis(Axis axis) {
            return (this.invariantAxes & axis.getVariantAxes()) != 0;
        }

        private void advanceSliceIndexY() {
            for (Int2IntMap.Entry entry : this.frame.sliceIndexes.int2IntEntrySet()) {
                if ((entry.getIntKey() & AstNode.VariantAxes.AXIS_Y) == 0) {
                    this.m.iinc(entry.getIntValue(), 1);
                }
            }
        }

        private void advanceSliceIndexX(boolean yLoop) {
            for (Int2IntMap.Entry entry : this.frame.sliceIndexes.int2IntEntrySet()) {
                int indexLocal = entry.getIntValue();
                int maskedAxes = entry.getIntKey();
                boolean maskedX = (maskedAxes & AstNode.VariantAxes.AXIS_X) != 0;
                boolean maskedY = (maskedAxes & AstNode.VariantAxes.AXIS_Y) != 0;
                if (maskedX) {
                    if (!maskedY && yLoop) {
                        // re-sweep y since x is masked but not y
                        emitLoopIndexSub(indexLocal, multiSizeLocal(Axis.Y));
                    }
                } else if (maskedY) {
                    // increment x since nothing is incrementing for this
                    this.m.iinc(indexLocal, 1);
                } else if (!yLoop) {
                    // folded y loop: x advances by the y extent, nothing swept it
                    emitLoopIndexAdd(indexLocal, multiSizeLocal(Axis.Y));
                }
            }
        }

        private void advanceSliceIndexZ(boolean xLoop, boolean yLoop) {
            for (Int2IntMap.Entry entry : this.frame.sliceIndexes.int2IntEntrySet()) {
                int indexLocal = entry.getIntValue();
                int maskedAxes = entry.getIntKey();
                boolean maskedX = (maskedAxes & AstNode.VariantAxes.AXIS_X) != 0;
                boolean maskedY = (maskedAxes & AstNode.VariantAxes.AXIS_Y) != 0;
                boolean maskedZ = (maskedAxes & AstNode.VariantAxes.AXIS_Z) != 0;
                if (maskedZ) {
                    if (xLoop) {
                        if (!maskedX) {
                            // re-sweep x (and y)
                            if (maskedY) {
                                emitLoopIndexSub(indexLocal, multiSizeLocal(Axis.X));
                            } else {
                                emitLoopIndexSub2(indexLocal, multiSizeLocal(Axis.X), multiSizeLocal(Axis.Y));
                            }
                        }
                    } else if (!maskedY && yLoop) {
                        // folded x loop: only the y sweep needs undoing
                        emitLoopIndexSub(indexLocal, multiSizeLocal(Axis.Y));
                    }
                } else if (xLoop) {
                    if (maskedX) {
                        // z advances only by the y extent (x contributes nothing)
                        if (maskedY) {
                            this.m.iinc(indexLocal, 1);
                        } else {
                            emitLoopIndexAdd(indexLocal, multiSizeLocal(Axis.Y));
                        }
                    }
                } else if (maskedX) {
                    if (maskedY) {
                        this.m.iinc(indexLocal, 1);
                    } else if (!yLoop) {
                        emitLoopIndexAdd(indexLocal, multiSizeLocal(Axis.Y));
                    }
                } else {
                    // folded x loop with an x-varying slice: advance by sizeX * sizeY'
                    this.m.load(indexLocal, Type.INT_TYPE);
                    this.m.load(multiSizeLocal(Axis.X), Type.INT_TYPE);
                    if (maskedY) {
                        this.m.iconst(1);
                    } else {
                        this.m.load(multiSizeLocal(Axis.Y), Type.INT_TYPE);
                    }
                    this.m.mul(Type.INT_TYPE);
                    if (!maskedY && yLoop) {
                        this.m.load(multiSizeLocal(Axis.Y), Type.INT_TYPE);
                        this.m.sub(Type.INT_TYPE);
                    }
                    this.m.store(indexLocal, Type.INT_TYPE);
                }
            }
        }

        private void emitLoopIndexAdd(int dstLocal, int valueLocal) {
            this.m.load(dstLocal, Type.INT_TYPE);
            this.m.load(valueLocal, Type.INT_TYPE);
            this.m.add(Type.INT_TYPE);
            this.m.store(dstLocal, Type.INT_TYPE);
        }

        private void emitLoopIndexSub(int dstLocal, int valueLocal) {
            this.m.load(dstLocal, Type.INT_TYPE);
            this.m.load(valueLocal, Type.INT_TYPE);
            this.m.sub(Type.INT_TYPE);
            this.m.store(dstLocal, Type.INT_TYPE);
        }

        private void emitLoopIndexSub2(int dstLocal, int valueLocal, int multiplierLocal) {
            this.m.load(dstLocal, Type.INT_TYPE);
            this.m.load(valueLocal, Type.INT_TYPE);
            this.m.load(multiplierLocal, Type.INT_TYPE);
            this.m.mul(Type.INT_TYPE);
            this.m.sub(Type.INT_TYPE);
            this.m.store(dstLocal, Type.INT_TYPE);
        }

        public void emitMultiRegionLoopWithCleanup(MultiRegionLoopBody body) {
            emitMultiWithCleanup(() -> emitMultiRegionLoop(body));
        }

        public void emitMultiOutputSetPrologue(int indexLocal) {
            this.m.load(this.outLocal, InstructionAdapter.OBJECT_TYPE);
            this.m.load(indexLocal, Type.INT_TYPE);
        }

        public void emitMultiOutputSetEpilogue() {
            this.m.invokestatic(SHIM_CLASS, "invokeSampleBufferSet", SHIM_BUFFER_SET, false);
        }

        public void prepareMultiBoundariesLazily(AstNode node) {
            prepareMultiBoundaries(node, true, false);
        }

        public void prepareMultiBoundariesEagerly(AstNode node) {
            prepareMultiBoundaries(node, false, false);
        }

        private void prepareMultiBoundariesLazilyNoiseOnly(AstNode node) {
            prepareMultiBoundaries(node, true, true);
        }

        private void prepareMultiBoundaries(AstNode node, boolean lazy, boolean noiseOnly) {
            if (BytecodeGenRegistry.isBoundary(node)) {
                boolean slotLazy = lazy && (!noiseOnly || node instanceof NoiseAstNode);
                BoundarySlot slot = this.boundarySlots.get(node);
                if (slot == null) {
                    slot = allocateBoundarySlot(node, slotLazy);
                    this.boundarySlots.put(node, slot);
                    if (!slotLazy) {
                        triggerMultiBoundaryEval(node, slot);
                    }
                } else if (!slotLazy && slot.lazy()) {
                    slot = new BoundarySlot(slot.local(), false, slot.maskedAxes(), slot.regionLocal());
                    this.boundarySlots.put(node, slot);
                    triggerMultiBoundaryEval(node, slot);
                }
                return;
            }
            if (node instanceof RangeChoiceF32Node rangeChoice) {
                prepareMultiBoundaries(rangeChoice.input, lazy, noiseOnly);
                prepareMultiBoundariesLazilyNoiseOnly(rangeChoice.whenInRange);
                prepareMultiBoundariesLazilyNoiseOnly(rangeChoice.whenOutOfRange);
                return;
            }
            if (node instanceof RangeChoiceF64Node rangeChoice) {
                prepareMultiBoundaries(rangeChoice.input, lazy, noiseOnly);
                prepareMultiBoundariesLazilyNoiseOnly(rangeChoice.whenInRange);
                prepareMultiBoundariesLazilyNoiseOnly(rangeChoice.whenOutOfRange);
                return;
            }
            if (node instanceof IntervalSelectF32Node intervalSelect) {
                prepareMultiBoundaries(intervalSelect.input, lazy, noiseOnly);
                for (AstNode function : intervalSelect.functions) {
                    prepareMultiBoundariesLazilyNoiseOnly(function);
                }
                return;
            }
            if (node instanceof IntervalSelectF64Node intervalSelect) {
                prepareMultiBoundaries(intervalSelect.input, lazy, noiseOnly);
                for (AstNode function : intervalSelect.functions) {
                    prepareMultiBoundariesLazilyNoiseOnly(function);
                }
                return;
            }
            TreeUtils.forEachChild(node, child -> prepareMultiBoundaries(child, lazy, noiseOnly));
        }

        private BoundarySlot allocateBoundarySlot(AstNode node, boolean lazy) {
            int maskedAxes = AstNode.VariantAxes.AXIS_ALL & ~node.getVariantAxes();
            if (maskedAxes != 0 && !this.frame.inMultiBody) {
                allocateSliceIndexLocal(maskedAxes);
            }
            int local = allocateLocal("buffer", Type.getType(PooledSampleBuffer.class));
            if (lazy) {
                int start = this.counter.getSize();
                this.m.aconst(null);
                this.m.store(local, InstructionAdapter.OBJECT_TYPE);
                this.boundaryOverheadSize.addTo(node, this.counter.getSize() - start);
                this.multiCleanups.add(unit -> {
                    int cleanupStart = unit.counter.getSize();
                    Label done = new Label();
                    unit.m.load(local, InstructionAdapter.OBJECT_TYPE);
                    unit.m.ifnull(done);
                    unit.m.load(local, InstructionAdapter.OBJECT_TYPE);
                    unit.m.invokestatic(SHIM_CLASS, "invokePooledSampleBufferClose", SHIM_BUFFER_CLOSE, false);
                    unit.m.visitLabel(done);
                    unit.boundaryOverheadSize.addTo(node, unit.counter.getSize() - cleanupStart);
                });
            } else {
                this.multiCleanups.add(unit -> {
                    int cleanupStart = unit.counter.getSize();
                    unit.m.load(local, InstructionAdapter.OBJECT_TYPE);
                    unit.m.invokestatic(SHIM_CLASS, "invokePooledSampleBufferClose", SHIM_BUFFER_CLOSE, false);
                    unit.boundaryOverheadSize.addTo(node, unit.counter.getSize() - cleanupStart);
                });
            }
            int regionLocal = this.frame.inMultiBody ? -1 : allocateSliceRegion(maskedAxes);
            return new BoundarySlot(local, lazy, maskedAxes, regionLocal);
        }

        private int allocateSliceIndexLocal(int maskedAxes) {
            int existing = this.frame.sliceIndexes.get(maskedAxes);
            if (existing >= 0) {
                return existing;
            }
            int local = allocateZeroLocal("sliceIndex");
            this.frame.sliceIndexes.put(maskedAxes, local);
            return local;
        }

        private int sliceIndex(int maskedAxes) {
            return this.frame.sliceIndexes.get(maskedAxes);
        }

        private boolean isBoundaryTriggered(AstNode node) {
            for (ScopeFrame frame = this.frame; frame != null; frame = frame.parent) {
                if (frame.triggeredSlots != null && frame.triggeredSlots.contains(node)) {
                    return true;
                }
            }
            return false;
        }

        private void markBoundaryTriggered(AstNode node) {
            if (this.frame.triggeredSlots == null) {
                this.frame.triggeredSlots = new ObjectOpenHashSet<>();
            }
            this.frame.triggeredSlots.add(node);
        }

        private void triggerMultiBoundaryEval(AstNode node, BoundarySlot slot) {
            if (isBoundaryTriggered(node)) {
                return;
            }
            markBoundaryTriggered(node);
            Label ready = slot.lazy() ? new Label() : null;
            if (ready != null) {
                this.m.load(slot.local(), InstructionAdapter.OBJECT_TYPE);
                this.m.ifnonnull(ready);
            }
            Unit child = this.context.unit(node, UnitKind.MULTI);
            int regionLocal = slot.regionLocal();
            if (regionLocal < 0) {
                regionLocal = allocateSliceRegion(slot.maskedAxes());
                this.boundarySlots.put(node, new BoundarySlot(slot.local(), slot.lazy(), slot.maskedAxes(), regionLocal));
            }
            int start = this.counter.getSize();
            this.m.load(this.ctxLocal, InstructionAdapter.OBJECT_TYPE);
            this.m.load(regionLocal, InstructionAdapter.OBJECT_TYPE);
            this.m.invokestatic(SHIM_CLASS, "invokeSamplingContextAllocateBufferFor", SHIM_ALLOCATE_BUFFER, false);
            this.m.store(slot.local(), InstructionAdapter.OBJECT_TYPE);
            callMulti(child, slot.local(), regionLocal);
            this.boundaryOverheadSize.addTo(node, this.counter.getSize() - start);
            if (ready != null) this.m.visitLabel(ready);
        }

        public int allocateSliceRegion(int maskedAxes) {
            boolean regionMatches = !(this.key.node() instanceof MaskNode)
                    && (maskedAxes ^ this.key.node().getVariantAxes()) == AstNode.VariantAxes.AXIS_ALL;
            if (maskedAxes == 0 || regionMatches) {
                return this.multiRegionLocal;
            }
            int existing = this.frame.sliceRegions.get(maskedAxes);
            if (existing >= 0) {
                return existing;
            }
            int local = allocateLocal("sliceRegion", Type.getType(SamplingRegion.class));
            emitSliceRegion(maskedAxes);
            this.m.store(local, InstructionAdapter.OBJECT_TYPE);
            if (!this.frame.inMultiBody) {
                this.frame.sliceRegions.put(maskedAxes, local);
            }
            return local;
        }

        private void emitSliceRegion(int maskedAxes) {
            for (Axis axis : Axis.values()) {
                if ((maskedAxes & axis.getVariantAxes()) != 0) {
                    this.m.iconst(1);
                } else {
                    this.m.load(multiSizeLocal(axis), Type.INT_TYPE);
                }
            }
            for (Axis axis : Axis.values()) {
                if ((maskedAxes & axis.getVariantAxes()) != 0) {
                    this.m.iconst(0);
                } else {
                    this.m.load(multiMinLocal(axis), Type.INT_TYPE);
                }
            }
            for (Axis axis : Axis.values()) {
                if ((maskedAxes & axis.getVariantAxes()) != 0) {
                    this.m.iconst(1);
                } else {
                    this.m.load(multiStepLocal(axis), Type.INT_TYPE);
                }
            }
            this.m.invokestatic(SHIM_CLASS, "invokeSamplingRegionCreate", SHIM_REGION_CREATE, false);
        }

        private void emitSliceIndex(int maskedAxes) {
            if ((maskedAxes & AstNode.VariantAxes.AXIS_Y) != 0) {
                this.m.iconst(0);
            } else {
                this.m.load(multiLoopCellLocal(Axis.Y), Type.INT_TYPE);
            }
            if ((maskedAxes & AstNode.VariantAxes.AXIS_X) != 0) {
                this.m.iconst(0);
            } else {
                this.m.load(multiLoopCellLocal(Axis.X), Type.INT_TYPE);
            }
            if ((maskedAxes & AstNode.VariantAxes.AXIS_Z) != 0) {
                this.m.iconst(0);
            } else {
                this.m.load(multiLoopCellLocal(Axis.Z), Type.INT_TYPE);
                if ((maskedAxes & AstNode.VariantAxes.AXIS_X) == 0) {
                    this.m.load(multiSizeLocal(Axis.X), Type.INT_TYPE);
                    this.m.mul(Type.INT_TYPE);
                }
            }
            this.m.add(Type.INT_TYPE);
            if ((maskedAxes & AstNode.VariantAxes.AXIS_Y) == 0) {
                this.m.load(multiSizeLocal(Axis.Y), Type.INT_TYPE);
                this.m.mul(Type.INT_TYPE);
            }
            this.m.add(Type.INT_TYPE);
        }

        public void assertAllowNodeEmit() {
            if (this.key.kind() == UnitKind.MULTI) {
                if (!this.frame.inMultiBody && this.frame.emitMode != UnitKind.SINGLE) {
                    throw new IllegalStateException("Pointwise value requested outside the multi loop");
                }
            }
        }

        public int coordinateLocal(Axis axis) {
            for (ScopeFrame frame = this.frame; frame != null; frame = frame.parent) {
                int local = switch (axis) {
                    case X -> frame.x;
                    case Y -> frame.y;
                    case Z -> frame.z;
                };
                if (local >= 0) {
                    return local;
                }
            }
            throw new IllegalStateException("Coordinate " + axis + " is not available at this hoist level");
        }

        public void pushCoordinate(Axis axis) {
            this.m.load(coordinateLocal(axis), Type.INT_TYPE);
        }

        public void pushScopeFrame() {
            this.frame = this.frame.child(-1, -1, -1, false);
        }

        public void popScopeFrame() {
            if (this.frame == null || this.frame.parent == null) {
                throw new IllegalStateException("Cannot pop the root frame");
            }
            this.frame = this.frame.parent;
        }

        public void pushScopeFrame(int x, int y, int z, boolean isolated) {
            this.frame = this.frame.child(x, y, z, isolated);
        }

        public int allocateLocal(String name, Type type) {
            int index = this.nextLocal;
            this.nextLocal += type.getSize();
            Label scopeStart = new Label();
            this.m.visitLabel(scopeStart);
            this.locals.add(new Local(name + "_" + index, type, index, scopeStart));
            return index;
        }

        private int allocateZeroLocal(String name) {
            int local = allocateLocal(name, Type.INT_TYPE);
            this.m.iconst(0);
            this.m.store(local, Type.INT_TYPE);
            return local;
        }

        public int allocateMultiBufferUnmanaged(int multiRegionLocal) {
            if (this.key.kind() != UnitKind.MULTI) {
                throw new IllegalStateException("Buffers are only available in a multi unit");
            }
            int local = allocateLocal("buffer", Type.getType(PooledSampleBuffer.class));
            this.m.load(this.ctxLocal, InstructionAdapter.OBJECT_TYPE);
            this.m.load(multiRegionLocal, InstructionAdapter.OBJECT_TYPE);
            this.m.invokestatic(SHIM_CLASS, "invokeSamplingContextAllocateBufferFor", SHIM_ALLOCATE_BUFFER, false);
            this.m.store(local, InstructionAdapter.OBJECT_TYPE);
            return local;
        }

        public int multiSizeLocal(Axis axis) {
            return requireHoisted(switch (axis) {
                case X -> this.sizeX;
                case Y -> this.sizeY;
                case Z -> this.sizeZ;
            }, axis, "size");
        }

        public int multiMinLocal(Axis axis) {
            return requireHoisted(switch (axis) {
                case X -> this.minX;
                case Y -> this.minY;
                case Z -> this.minZ;
            }, axis, "min");
        }

        public int multiStepLocal(Axis axis) {
            return requireHoisted(switch (axis) {
                case X -> this.stepX;
                case Y -> this.stepY;
                case Z -> this.stepZ;
            }, axis, "step");
        }

        private static int requireHoisted(int local, Axis axis, String kind) {
            if (local < 0) {
                throw new IllegalStateException("Region " + kind + " of invariant axis " + axis + " is not hoisted");
            }
            return local;
        }

        public void emitMultiBufferGet(int bufferLocal, int indexLocal, Value dst) {
            this.m.load(bufferLocal, InstructionAdapter.OBJECT_TYPE);
            this.m.load(indexLocal, Type.INT_TYPE);
            this.m.invokestatic(SHIM_CLASS, "invokeSampleBufferGet", SHIM_BUFFER_GET, false);
            dst.store(this.m, Type.FLOAT_TYPE);
        }

        public void emitMultiBufferGet(int bufferLocal, Value dst) {
            emitMultiBufferGet(bufferLocal, multiLoopIndexLocal(), dst);
        }

        public void callMulti(Unit target, int bufferLocal, int multiRegionLocal) {
            if (this.key.kind() != UnitKind.MULTI) {
                throw new IllegalStateException("callMulti() is only valid in a multi unit");
            }
            this.m.load(0, InstructionAdapter.OBJECT_TYPE);
            this.m.load(this.ctxLocal, InstructionAdapter.OBJECT_TYPE);
            this.m.load(bufferLocal, InstructionAdapter.OBJECT_TYPE);
            this.m.load(multiRegionLocal, InstructionAdapter.OBJECT_TYPE);
            this.m.invokevirtual(this.context.className(), target.name, MULTI_DESC, false);
        }

        public void callMulti(Unit target) {
            if (this.key.kind() != UnitKind.MULTI) {
                throw new IllegalStateException("callMulti() is only valid in a multi unit");
            }
            callMulti(target, this.outLocal, this.multiRegionLocal);
        }

        public void callSingle(Unit target) {
            callSingle(target, coordinateLocal(Axis.X), coordinateLocal(Axis.Y), coordinateLocal(Axis.Z));
        }

        public void callSingle(Unit target, int xLocal, int yLocal, int zLocal) {
            int axes = target.key.node().getVariantAxes();
            this.m.load(0, InstructionAdapter.OBJECT_TYPE);
            this.m.load(this.ctxLocal, InstructionAdapter.OBJECT_TYPE);
            pushCoordinate(axes, Axis.X, xLocal);
            pushCoordinate(axes, Axis.Y, yLocal);
            pushCoordinate(axes, Axis.Z, zLocal);
            this.m.invokevirtual(this.context.className(), target.name, SINGLE_DESC, false);
        }

        public void pushCoordinate(int axes, Axis axis, int local) {
            if ((axes & axis.getVariantAxes()) != 0) {
                this.m.load(local, Type.INT_TYPE);
            } else {
                this.m.iconst(0);
            }
        }

        public int newSampler(AstNode node) {
            return newSampler(
                    this.context.unit(node, UnitKind.SINGLE),
                    this.context.unit(node, UnitKind.MULTI)
            );
        }

        public String newSamplerField(AstNode node) {
            return this.context.newSamplerField(
                    this.context.unit(node, UnitKind.SINGLE),
                    this.context.unit(node, UnitKind.MULTI)
            );
        }

        public int newSampler(Unit singleUnit, Unit multiUnit) {
            int local = allocateLocal("sampler", Type.getType(CompiledSampler.class));
            pushSampler(singleUnit, multiUnit);
            this.m.store(local, InstructionAdapter.OBJECT_TYPE);
            return local;
        }

        public void pushSampler(AstNode node) {
            pushSampler(
                    this.context.unit(node, UnitKind.SINGLE),
                    this.context.unit(node, UnitKind.MULTI)
            );
        }

        public void pushSampler(Unit singleUnit, Unit multiUnit) {
            getField(this.context.newSamplerField(singleUnit, multiUnit), CompiledSampler.class);
        }

        public void callSamplerFill(String fieldName, int bufferLocal, int multiRegionLocal) {
            this.m.load(0, InstructionAdapter.OBJECT_TYPE);
            this.m.getfield(this.context.className(), fieldName, Type.getDescriptor(Sampler.class));
            callSamplerFillFromStack(bufferLocal, multiRegionLocal);
        }

        public void callSamplerFill(String fieldName) {
            callSamplerFill(fieldName, this.outLocal, this.multiRegionLocal);
        }

        public void callSamplerFill(int samplerLocal) {
            callSamplerFill(samplerLocal, this.outLocal, this.multiRegionLocal);
        }

        public void callSamplerFill(int samplerLocal, int bufferLocal, int multiRegionLocal) {
            this.m.load(samplerLocal, InstructionAdapter.OBJECT_TYPE);
            callSamplerFillFromStack(bufferLocal, multiRegionLocal);
        }

        public void callSamplerFillFromStack() {
            callSamplerFillFromStack(this.outLocal, this.multiRegionLocal);
        }

        public void callSamplerFillFromStack(int bufferLocal, int multiRegionLocal) {
            this.m.load(this.ctxLocal, InstructionAdapter.OBJECT_TYPE);
            this.m.load(bufferLocal, InstructionAdapter.OBJECT_TYPE);
            this.m.load(multiRegionLocal, InstructionAdapter.OBJECT_TYPE);
            this.m.invokestatic(SHIM_CLASS, "invokeSamplerFill", SHIM_SAMPLER_FILL, false);
        }

        public void callSamplerSample(String fieldName) {
            this.m.load(0, InstructionAdapter.OBJECT_TYPE);
            this.m.getfield(this.context.className(), fieldName, Type.getDescriptor(Sampler.class));
            this.m.load(this.ctxLocal, InstructionAdapter.OBJECT_TYPE);
            pushCoordinate(Axis.X);
            pushCoordinate(Axis.Y);
            pushCoordinate(Axis.Z);
            this.m.invokestatic(SHIM_CLASS, "invokeSamplerSample", SHIM_SAMPLER_SAMPLE, false);
        }

        public void callSamplerSample(String fieldName, int xLocal, int yLocal, int zLocal) {
            this.m.load(0, InstructionAdapter.OBJECT_TYPE);
            this.m.getfield(this.context.className(), fieldName, Type.getDescriptor(Sampler.class));
            callSamplerSampleFromStack(xLocal, yLocal, zLocal);
        }

        public void callSamplerSample(int samplerLocal) {
            callSamplerSample(samplerLocal, coordinateLocal(Axis.X), coordinateLocal(Axis.Y), coordinateLocal(Axis.Z));
        }

        public void callSamplerSample(int samplerLocal, int xLocal, int yLocal, int zLocal) {
            this.m.load(samplerLocal, InstructionAdapter.OBJECT_TYPE);
            callSamplerSampleFromStack(xLocal, yLocal, zLocal);
        }

        public void callSamplerSampleFromStack() {
            callSamplerSampleFromStack(coordinateLocal(Axis.X), coordinateLocal(Axis.Y), coordinateLocal(Axis.Z));
        }

        public void callSamplerSampleFromStack(int xLocal, int yLocal, int zLocal) {
            this.m.load(this.ctxLocal, InstructionAdapter.OBJECT_TYPE);
            this.m.load(xLocal, Type.INT_TYPE);
            this.m.load(yLocal, Type.INT_TYPE);
            this.m.load(zLocal, Type.INT_TYPE);
            this.m.invokestatic(SHIM_CLASS, "invokeSamplerSample", SHIM_SAMPLER_SAMPLE, false);
        }

        public void callSamplerSampleFromStack(AstNode target) {
            int axes = target.getVariantAxes();
            this.m.load(this.ctxLocal, InstructionAdapter.OBJECT_TYPE);
            pushCoordinate(axes, Axis.X, coordinateLocal(Axis.X));
            pushCoordinate(axes, Axis.Y, coordinateLocal(Axis.Y));
            pushCoordinate(axes, Axis.Z, coordinateLocal(Axis.Z));
            this.m.invokestatic(SHIM_CLASS, "invokeSamplerSample", SHIM_SAMPLER_SAMPLE, false);
        }

        public int multiLoopIndexLocal() {
            if (this.frame.index < 0) {
                throw new IllegalStateException("Not inside a multi loop");
            }
            return this.frame.index;
        }

        public int multiLoopCellLocal(Axis axis) {
            int local = switch (axis) {
                case X -> this.frame.cellX;
                case Y -> this.frame.cellY;
                case Z -> this.frame.cellZ;
            };
            if (local < 0) {
                throw new IllegalStateException("Not inside a multi loop");
            }
            return local;
        }

        public InstructionAdapter instructionAdapter() {
            return this.m;
        }

        public void getField(String fieldName, Class<?> type) {
            this.context.getField(this.m, fieldName, type);
        }

        public void getStaticField(String fieldName, Class<?> type) {
            this.context.getStaticField(this.m, fieldName, type);
        }

        public Context context() {
            return this.context;
        }

        public int contextLocal() {
            return this.ctxLocal;
        }

        public int multiOutputLocal() {
            return this.outLocal;
        }

        public int multiRegionLocal() {
            return this.multiRegionLocal;
        }

        public int estimatedSize() {
            if (this.size >= 0) {
                return this.size;
            }
            return this.counter.getSize();
        }

        private int flush(ClassWriter classWriter) {
            MethodBytecodeCounter counter = new MethodBytecodeCounter(
                    classWriter.visitMethod(this.methodNode.access, this.methodNode.name, this.methodNode.desc, null, null), true
            );
            this.methodNode.accept(counter);
            this.size = counter.getSize();
            return this.size;
        }

        private int recordLocal(String name, Type type, int index) {
            this.locals.add(new Local(name, type, index, this.start));
            this.nextLocal = Math.max(this.nextLocal, index + type.getSize());
            return index;
        }

        private void writeLocalVariables() {
            for (Local local : this.locals) {
                this.m.visitLocalVariable(local.name, local.type.getDescriptor(), null, local.scopeStart, this.end, local.index);
            }
        }

    }

    private static final class MethodVisitorCounterForwarder extends MethodVisitor {

        private final MethodVisitor body;
        private final MethodVisitor size;

        private MethodVisitorCounterForwarder(MethodVisitor body, MethodVisitor size) {
            super(ASM_API_VERSION);
            this.body = body;
            this.size = size;
        }

        @Override
        public void visitCode() {
            this.body.visitCode();
            this.size.visitCode();
        }

        @Override
        public void visitFrame(int type, int numLocal, Object[] local, int numStack, Object[] stack) {
            this.body.visitFrame(type, numLocal, local, numStack, stack);
            this.size.visitFrame(type, numLocal, local, numStack, stack);
        }

        @Override
        public void visitInsn(int opcode) {
            this.body.visitInsn(opcode);
            this.size.visitInsn(opcode);
        }

        @Override
        public void visitIntInsn(int opcode, int operand) {
            this.body.visitIntInsn(opcode, operand);
            this.size.visitIntInsn(opcode, operand);
        }

        @Override
        public void visitVarInsn(int opcode, int varIndex) {
            this.body.visitVarInsn(opcode, varIndex);
            this.size.visitVarInsn(opcode, varIndex);
        }

        @Override
        public void visitTypeInsn(int opcode, String type) {
            this.body.visitTypeInsn(opcode, type);
            this.size.visitTypeInsn(opcode, type);
        }

        @Override
        public void visitFieldInsn(int opcode, String owner, String name, String descriptor) {
            this.body.visitFieldInsn(opcode, owner, name, descriptor);
            this.size.visitFieldInsn(opcode, owner, name, descriptor);
        }

        @Override
        public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
            this.body.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
            this.size.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
        }

        @Override
        public void visitInvokeDynamicInsn(String name, String descriptor, Handle bootstrapMethodHandle, Object... bootstrapMethodArguments) {
            this.body.visitInvokeDynamicInsn(name, descriptor, bootstrapMethodHandle, bootstrapMethodArguments);
            this.size.visitInvokeDynamicInsn(name, descriptor, bootstrapMethodHandle, bootstrapMethodArguments);
        }

        @Override
        public void visitJumpInsn(int opcode, Label label) {
            this.body.visitJumpInsn(opcode, label);
            this.size.visitJumpInsn(opcode, label);
        }

        @Override
        public void visitLabel(Label label) {
            this.body.visitLabel(label);
            this.size.visitLabel(label);
        }

        @Override
        public void visitLdcInsn(Object value) {
            this.body.visitLdcInsn(value);
            this.size.visitLdcInsn(value);
        }

        @Override
        public void visitIincInsn(int varIndex, int increment) {
            this.body.visitIincInsn(varIndex, increment);
            this.size.visitIincInsn(varIndex, increment);
        }

        @Override
        public void visitTableSwitchInsn(int min, int max, Label dflt, Label... labels) {
            this.body.visitTableSwitchInsn(min, max, dflt, labels);
            this.size.visitTableSwitchInsn(min, max, dflt, labels);
        }

        @Override
        public void visitLookupSwitchInsn(Label dflt, int[] keys, Label[] labels) {
            this.body.visitLookupSwitchInsn(dflt, keys, labels);
            this.size.visitLookupSwitchInsn(dflt, keys, labels);
        }

        @Override
        public void visitMultiANewArrayInsn(String descriptor, int numDimensions) {
            this.body.visitMultiANewArrayInsn(descriptor, numDimensions);
            this.size.visitMultiANewArrayInsn(descriptor, numDimensions);
        }

        @Override
        public void visitTryCatchBlock(Label start, Label end, Label handler, String type) {
            this.body.visitTryCatchBlock(start, end, handler, type);
            this.size.visitTryCatchBlock(start, end, handler, type);
        }

        @Override
        public void visitMaxs(int maxStack, int maxLocals) {
            this.body.visitMaxs(maxStack, maxLocals);
            this.size.visitMaxs(maxStack, maxLocals);
        }

        @Override
        public void visitEnd() {
            this.body.visitEnd();
            this.size.visitEnd();
        }

        @Override
        public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
            return this.body.visitAnnotation(descriptor, visible);
        }

        @Override
        public void visitParameter(String name, int access) {
            this.body.visitParameter(name, access);
        }

        @Override
        public void visitAttribute(Attribute attribute) {
            this.body.visitAttribute(attribute);
        }

        @Override
        public void visitLineNumber(int line, Label start) {
            this.body.visitLineNumber(line, start);
        }

        @Override
        public void visitLocalVariable(String name, String descriptor, String signature, Label start, Label end, int index) {
            this.body.visitLocalVariable(name, descriptor, signature, start, end, index);
        }

    }

    private record UnitKey(AstNode node, UnitKind kind) {
    }

    private record PendingRoot(String desc, AstNode node, OptoPasses.AstPair pair) {
    }

    private record RootRecord(Unit single, Unit multi, String singleEntry, String multiEntry,
                              String plainSingleEntry, String plainMultiEntry) {
    }

    private record FieldRecord(String name, Class<?> type, int ordinal, Object value) {
    }

    private record StaticFieldRecord(String name, Class<?> type, int ordinal, Object value) {
    }

    private record SamplerFieldRecord(String name, int ordinal, Unit singleUnit, Unit multiUnit) {
    }

    private record CachingSamplerFieldRecord(String name, int ordinal, String samplerField, int cacheId) {
    }

    private record Local(String name, Type type, int index, Label scopeStart) {
    }

    private record BoundarySlot(int local, boolean lazy, int maskedAxes, int regionLocal) {
    }

    private static final class ScopeFrame {

        private final ScopeFrame parent;
        private final int x;
        private final int y;
        private final int z;
        private final int cellX;
        private final int cellY;
        private final int cellZ;
        private final int index;
        private final UnitKind emitMode;
        private final boolean inMultiBody;
        private final boolean isolated;
        private final Object2ReferenceOpenHashMap<AstNode, Integer> locals = new Object2ReferenceOpenHashMap<>();
        private ObjectOpenHashSet<AstNode> triggeredSlots;
        private final Int2IntOpenHashMap sliceIndexes;
        private final Int2IntOpenHashMap sliceRegions;

        {
            locals.defaultReturnValue(-1);
        }

        private ScopeFrame(ScopeFrame parent, int x, int y, int z, int cellX, int cellY, int cellZ, int index,
                           UnitKind emitMode, boolean inMultiBody, boolean isolated, Int2IntOpenHashMap sliceIndexes,
                           Int2IntOpenHashMap sliceRegions) {
            this.parent = parent;
            this.x = x;
            this.y = y;
            this.z = z;
            this.cellX = cellX;
            this.cellY = cellY;
            this.cellZ = cellZ;
            this.index = index;
            this.emitMode = emitMode;
            this.inMultiBody = inMultiBody;
            this.isolated = isolated;
            this.sliceIndexes = sliceIndexes;
            this.sliceRegions = sliceRegions;
        }

        private static Int2IntOpenHashMap newSliceIndexes() {
            Int2IntOpenHashMap sliceIndexes = new Int2IntOpenHashMap();
            sliceIndexes.defaultReturnValue(-1);
            return sliceIndexes;
        }

        private static Int2IntOpenHashMap newSliceRegions() {
            Int2IntOpenHashMap sliceRegions = new Int2IntOpenHashMap();
            sliceRegions.defaultReturnValue(-1);
            return sliceRegions;
        }

        private ScopeFrame child(int x, int y, int z, boolean isolated) {
            return new ScopeFrame(this, x, y, z, this.cellX, this.cellY, this.cellZ, this.index,
                    this.emitMode, this.inMultiBody, isolated, this.sliceIndexes, this.sliceRegions);
        }

        private ScopeFrame loop(int x, int y, int z, int cellX, int cellY, int cellZ, int index) {
            return new ScopeFrame(this, x, y, z, cellX, cellY, cellZ, index, this.emitMode, true, false,
                    this.sliceIndexes, this.sliceRegions);
        }

        private ScopeFrame single(int x, int y, int z) {
            return new ScopeFrame(this, x, y, z, -1, -1, -1, -1, UnitKind.SINGLE, false, true,
                    newSliceIndexes(), newSliceRegions());
        }

    }

}
