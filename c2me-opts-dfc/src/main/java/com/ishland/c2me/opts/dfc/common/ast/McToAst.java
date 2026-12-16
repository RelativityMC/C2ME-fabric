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

package com.ishland.c2me.opts.dfc.common.ast;

import com.ishland.c2me.opts.dfc.common.Config;
import com.ishland.c2me.opts.dfc.common.ast.binary.AddNode;
import com.ishland.c2me.opts.dfc.common.ast.binary.DivNode;
import com.ishland.c2me.opts.dfc.common.ast.binary.MaxNode;
import com.ishland.c2me.opts.dfc.common.ast.binary.MaxShortF32Node;
import com.ishland.c2me.opts.dfc.common.ast.binary.MinNode;
import com.ishland.c2me.opts.dfc.common.ast.binary.MinShortF32Node;
import com.ishland.c2me.opts.dfc.common.ast.binary.MulNode;
import com.ishland.c2me.opts.dfc.common.ast.binary.PowNode;
import com.ishland.c2me.opts.dfc.common.ast.conversion.ToF32Node;
import com.ishland.c2me.opts.dfc.common.ast.conversion.ToF64Node;
import com.ishland.c2me.opts.dfc.common.ast.integration.lithostitched.CosBindings;
import com.ishland.c2me.opts.dfc.common.ast.integration.lithostitched.FastNoiseBindings;
import com.ishland.c2me.opts.dfc.common.ast.integration.lithostitched.MergedBindings;
import com.ishland.c2me.opts.dfc.common.ast.integration.lithostitched.ShiftBindings;
import com.ishland.c2me.opts.dfc.common.ast.integration.lithostitched.SinBindings;
import com.ishland.c2me.opts.dfc.common.ast.integration.tectonic.ConfigClampBindings;
import com.ishland.c2me.opts.dfc.common.ast.integration.tectonic.ConfigNoiseBindings;
import com.ishland.c2me.opts.dfc.common.ast.meta.Axis;
import com.ishland.c2me.opts.dfc.common.ast.meta.Tiling;
import com.ishland.c2me.opts.dfc.common.ast.misc.BeardifierNode;
import com.ishland.c2me.opts.dfc.common.ast.misc.BlendAlphaF32Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.BlendDensityF32Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.BlendOffsetF32Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.CacheF32Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.ClampF32Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.ConstantF32Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.ConstantF64Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.CoordinateF64Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.DelegateNode;
import com.ishland.c2me.opts.dfc.common.ast.misc.DomainWarpF32Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.EndIslandsNode;
import com.ishland.c2me.opts.dfc.common.ast.misc.FindTopSurfaceNode;
import com.ishland.c2me.opts.dfc.common.ast.misc.GenericShiftedF32NoiseNode;
import com.ishland.c2me.opts.dfc.common.ast.misc.GradientF32Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.IntervalSelectF32Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.LerpNode;
import com.ishland.c2me.opts.dfc.common.ast.misc.MaskNode;
import com.ishland.c2me.opts.dfc.common.ast.misc.Multi2SingleNode;
import com.ishland.c2me.opts.dfc.common.ast.misc.NoiseSource;
import com.ishland.c2me.opts.dfc.common.ast.misc.RangeChoiceF32Node;
import com.ishland.c2me.opts.dfc.common.ast.misc.RoundingDFNode;
import com.ishland.c2me.opts.dfc.common.ast.misc.UpscaleF32Node;
import com.ishland.c2me.opts.dfc.common.ast.spline.SplineNormalNode;
import com.ishland.c2me.opts.dfc.common.ast.unary.AbsNode;
import com.ishland.c2me.opts.dfc.common.ast.unary.CubeNode;
import com.ishland.c2me.opts.dfc.common.ast.unary.LogNode;
import com.ishland.c2me.opts.dfc.common.ast.unary.NegMulF32Node;
import com.ishland.c2me.opts.dfc.common.ast.unary.NegateNode;
import com.ishland.c2me.opts.dfc.common.ast.unary.SignumNode;
import com.ishland.c2me.opts.dfc.common.ast.unary.SqrtNode;
import com.ishland.c2me.opts.dfc.common.ast.unary.SquareNode;
import com.ishland.c2me.opts.dfc.common.ast.unary.SqueezeNode;
import com.ishland.c2me.opts.dfc.common.gen.jvm.upscale.BSplineUpscaleMode;
import com.ishland.c2me.opts.dfc.common.gen.jvm.upscale.CosineUpscaleMode;
import com.ishland.c2me.opts.dfc.common.gen.jvm.upscale.CubicUpscaleMode;
import com.ishland.c2me.opts.dfc.common.gen.jvm.upscale.LinearUpscaleMode;
import com.ishland.c2me.opts.dfc.common.gen.jvm.upscale.NearestUpscaleMode;
import com.ishland.c2me.opts.dfc.common.gen.jvm.upscale.UpscaleMode;
import net.minecraft.util.math.DistanceMetric;
import net.minecraft.util.math.Spline;
import net.minecraft.util.math.noise.BlendedNoiseSampler;
import net.minecraft.world.gen.densityfunction.BinaryOperationDensityFunction;
import net.minecraft.world.gen.densityfunction.BlendDensityDensityFunction;
import net.minecraft.world.gen.densityfunction.BlendDensityFunction;
import net.minecraft.world.gen.densityfunction.CacheDensityFunction;
import net.minecraft.world.gen.densityfunction.ClampDensityFunction;
import net.minecraft.world.gen.densityfunction.ConstantDensityFunction;
import net.minecraft.world.gen.densityfunction.DensityFunction;
import net.minecraft.world.gen.densityfunction.DensityFunctionTypes;
import net.minecraft.world.gen.densityfunction.DistanceToPointDensityFunction;
import net.minecraft.world.gen.densityfunction.DomainWarpDensityFunction;
import net.minecraft.world.gen.densityfunction.EndOuterIslandsDensityFunction;
import net.minecraft.world.gen.densityfunction.FindTopSurfaceDensityFunction;
import net.minecraft.world.gen.densityfunction.GradientDensityFunction;
import net.minecraft.world.gen.densityfunction.IntervalSelectDensityFunction;
import net.minecraft.world.gen.densityfunction.LerpDensityFunction;
import net.minecraft.world.gen.densityfunction.NoiseDensityFunction;
import net.minecraft.world.gen.densityfunction.OffsetDensityFunction;
import net.minecraft.world.gen.densityfunction.PowerDensityFunction;
import net.minecraft.world.gen.densityfunction.RangeChoiceDensityFunction;
import net.minecraft.world.gen.densityfunction.RoundingDensityFunction;
import net.minecraft.world.gen.densityfunction.SliceDensityFunction;
import net.minecraft.world.gen.densityfunction.SplineDensityFunction;
import net.minecraft.world.gen.densityfunction.TracyProfiledFunction;
import net.minecraft.world.gen.densityfunction.UnaryOperationDensityFunction;
import net.minecraft.world.gen.densityfunction.UpscaleDensityFunction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class McToAst {

    private static final Logger LOGGER = LoggerFactory.getLogger(McToAst.class);
    public static final FrontendRegistry<AstEmitter<? extends DensityFunction>> REGISTRY = new FrontendRegistry<>();
    private static final ConcurrentHashMap<Class<?>, AtomicLong> delegateStatistics = new ConcurrentHashMap<>();

    static {
        REGISTRY.registerExactMatch(BlendDensityFunction.class, f -> {
            return switch (f) {
                case BLEND_ALPHA -> new BlendAlphaF32Node();
                case BLEND_OFFSET -> new BlendOffsetF32Node();
                case BEARDIFIER -> new BeardifierNode(f);
            };
        });

        REGISTRY.registerExactMatch(BinaryOperationDensityFunction.class, f -> {
            return switch (f.type()) {
                case ADD -> new AddNode(toAst(f.left()), toAst(f.right()));
                case SUB -> new AddNode(toAst(f.left()), new NegateNode(toAst(f.right())));
                case MUL -> new MulNode(toAst(f.left()), toAst(f.right()));
                case DIV -> {
                    if (!(f.left() instanceof ConstantDensityFunction) && f.right() instanceof ConstantDensityFunction constant) {
                        yield new MulNode(toAst(f.left()), new ConstantF32Node(1.0F / constant.value()));
                    }
                    yield new DivNode(toAst(f.left()), toAst(f.right()));
                }
                case MIN -> {
                    double rightMin = f.right().range().getMin();
                    if (f.left().range().getMin() < rightMin) {
                        yield new MinShortF32Node(toAst(f.left()), toAst(f.right()), (float) rightMin);
                    } else {
                        yield new MinNode(toAst(f.left()), toAst(f.right()));
                    }
                }
                case MAX -> {
                    double rightMax = f.right().range().getMax();
                    if (f.left().range().getMax() > rightMax) {
                        yield new MaxShortF32Node(toAst(f.left()), toAst(f.right()), (float) rightMax);
                    } else {
                        yield new MaxNode(toAst(f.left()), toAst(f.right()));
                    }
                }
            };
        });

        REGISTRY.registerExactMatch(PowerDensityFunction.class, f -> new PowNode(toAst(f.base()), toAst(f.exponent())));

        REGISTRY.registerExactMatch(ClampDensityFunction.class, f -> new ClampF32Node(toAst(f.input()), f.min(), f.max()));
        REGISTRY.registerExactMatch(ConstantDensityFunction.class, f -> new ConstantF32Node(f.value()));
        REGISTRY.registerExactMatch(DensityFunctionTypes.RegistryEntryHolder.class, f -> toAst(f.getEntry().value()));
        REGISTRY.registerExactMatch(TracyProfiledFunction.class, f -> toAst(f.function()));
        REGISTRY.registerExactMatch(UnaryOperationDensityFunction.class, f -> {
            return switch (f.type()) {
                case ABS -> new AbsNode(toAst(f.input()));
                case SQUARE -> new SquareNode(toAst(f.input()));
                case CUBE -> new CubeNode(toAst(f.input()));
                case SQRT -> new SqrtNode(toAst(f.input()));
                case HALF_NEGATIVE -> new NegMulF32Node(toAst(f.input()), 0.5F);
                case QUARTER_NEGATIVE -> new NegMulF32Node(toAst(f.input()), 0.25F);
                case RECIPROCAL -> new DivNode(new ConstantF32Node(1.0F), toAst(f.input()));
                case NEGATE -> new NegateNode(toAst(f.input()));
                case SQUEEZE -> new SqueezeNode(toAst(f.input()));
                case LOG -> new LogNode(toAst(f.input()));
                case SIGN -> new SignumNode(toAst(f.input()));
            };
        });
        REGISTRY.registerExactMatch(RangeChoiceDensityFunction.class, f -> new RangeChoiceF32Node(toAst(f.input()), f.minInclusive(), f.maxExclusive(), toAst(f.whenInRange()), toAst(f.whenOutOfRange())));

        REGISTRY.registerExactMatch(CacheDensityFunction.class, f -> new CacheF32Node(toAst(f.input())));
        REGISTRY.registerExactMatch(UpscaleDensityFunction.class, f -> {
            AstNode input = toAst(f.input());
            return new UpscaleF32Node(
                    input.getReturnType() == AstNode.ReturnType.F32 ? input : new ToF32Node(input),
                    toMode(f.x().mode()),
                    toMode(f.y().mode()),
                    toMode(f.z().mode()),
                    f.x().cellSize(), f.y().cellSize(), f.z().cellSize()
            );
        });
        REGISTRY.registerExactMatch(BlendDensityDensityFunction.class, f -> {
            AstNode input = toAst(f.input());
            return new BlendDensityF32Node(input.getReturnType() == AstNode.ReturnType.F32 ? input : new ToF32Node(input));
        });
        REGISTRY.registerExactMatch(DomainWarpDensityFunction.class, f -> {
            return new DomainWarpF32Node(toAst(f.input()), toAst(f.offsetX()), toAst(f.offsetY()), toAst(f.offsetZ()));
        });

        REGISTRY.registerExactMatch(NoiseDensityFunction.class, f -> {
            AstNode noiseX = f.xzScale() == 0.0
                    ? new ConstantF64Node(0.0)
                    : new MulNode(CoordinateF64Node.AXIS_X, new ConstantF64Node(f.xzScale()));
            AstNode noiseY = f.yScale() == 0.0
                    ? new ConstantF64Node(0.0)
                    : new MulNode(CoordinateF64Node.AXIS_Y, new ConstantF64Node(f.yScale()));
            AstNode noiseZ = f.xzScale() == 0.0
                    ? new ConstantF64Node(0.0)
                    : new MulNode(CoordinateF64Node.AXIS_Z, new ConstantF64Node(f.xzScale()));
            return new GenericShiftedF32NoiseNode(
                    new AddNode(noiseX, new ToF64Node(toAst(f.shiftX()))),
                    new AddNode(noiseY, new ToF64Node(toAst(f.shiftY()))),
                    new AddNode(noiseZ, new ToF64Node(toAst(f.shiftZ()))),
                    f.noise()
            );
        });
        REGISTRY.registerExactMatch(BlendedNoiseSampler.class, f -> {
            double xzScale = 684.412 * f.xzScale();
            double yScale = 684.412 * f.yScale();
            AstNode mainNoise = new GenericShiftedF32NoiseNode(
                    new MulNode(CoordinateF64Node.AXIS_X, new ConstantF64Node(xzScale / f.xzFactor())),
                    new MulNode(CoordinateF64Node.AXIS_Y, new ConstantF64Node(yScale / f.yFactor())),
                    new MulNode(CoordinateF64Node.AXIS_Z, new ConstantF64Node(xzScale / f.xzFactor())),
                    new NoiseSource.Blended(f, NoiseSource.Component.MAIN)
            );
            AstNode minLimitNoise = new GenericShiftedF32NoiseNode(
                    new MulNode(CoordinateF64Node.AXIS_X, new ConstantF64Node(xzScale)),
                    new MulNode(CoordinateF64Node.AXIS_Y, new ConstantF64Node(yScale)),
                    new MulNode(CoordinateF64Node.AXIS_Z, new ConstantF64Node(xzScale)),
                    new NoiseSource.Blended(f, NoiseSource.Component.MIN_LIMIT)
            );
            AstNode maxLimitNoise = new GenericShiftedF32NoiseNode(
                    new MulNode(CoordinateF64Node.AXIS_X, new ConstantF64Node(xzScale)),
                    new MulNode(CoordinateF64Node.AXIS_Y, new ConstantF64Node(yScale)),
                    new MulNode(CoordinateF64Node.AXIS_Z, new ConstantF64Node(xzScale)),
                    new NoiseSource.Blended(f, NoiseSource.Component.MAX_LIMIT)
            );
            return new LerpNode(
                    new ClampF32Node(new AddNode(mainNoise, new ConstantF32Node(0.5F)), 0.0F, 1.0F),
                    minLimitNoise,
                    maxLimitNoise
            );
        });
        REGISTRY.registerExactMatch(OffsetDensityFunction.Shift.class, f -> {
            return new MulNode(
                    new GenericShiftedF32NoiseNode(
                            new MulNode(CoordinateF64Node.AXIS_X, new ConstantF64Node(0.25)),
                            new MulNode(CoordinateF64Node.AXIS_Y, new ConstantF64Node(0.25)),
                            new MulNode(CoordinateF64Node.AXIS_Z, new ConstantF64Node(0.25)),
                            f.offsetNoise()
                    ),
                    new ConstantF32Node(4.0F)
            );
        });
        REGISTRY.registerExactMatch(OffsetDensityFunction.ShiftA.class, f -> {
            return new MulNode(
                    new GenericShiftedF32NoiseNode(
                            new MulNode(CoordinateF64Node.AXIS_X, new ConstantF64Node(0.25)),
                            new ConstantF64Node(0.0),
                            new MulNode(CoordinateF64Node.AXIS_Z, new ConstantF64Node(0.25)),
                            f.offsetNoise()
                    ),
                    new ConstantF32Node(4.0F)
            );
        });
        REGISTRY.registerExactMatch(OffsetDensityFunction.ShiftB.class, f -> {
            return new MulNode(
                    new GenericShiftedF32NoiseNode(
                            new MulNode(CoordinateF64Node.AXIS_Z, new ConstantF64Node(0.25)),
                            new MulNode(CoordinateF64Node.AXIS_X, new ConstantF64Node(0.25)),
                            new ConstantF64Node(0.0),
                            f.offsetNoise()
                    ),
                    new ConstantF32Node(4.0F)
            );
        });
        REGISTRY.registerExactMatch(IntervalSelectDensityFunction.class, f -> new IntervalSelectF32Node(toAst(f.input()), f.thresholds().toFloatArray(), f.functions().stream().map(McToAst::toAst).toArray(AstNode[]::new)));
        REGISTRY.registerExactMatch(SplineDensityFunction.class, f -> new Multi2SingleNode(toAst(f.spline())));
        REGISTRY.registerExactMatch(FindTopSurfaceDensityFunction.class, f -> new FindTopSurfaceNode(toAst(f.density()), MaskNode.mask(toAst(f.upperBound()), Axis.Y, 0), MaskNode.mask(new ConstantF32Node(f.lowerBound()), Axis.Y, 0), f.cellHeight()));
        REGISTRY.registerExactMatch(LerpDensityFunction.class, f -> new LerpNode(toAst(f.alpha()), toAst(f.first()), toAst(f.second())));
        REGISTRY.registerExactMatch(SliceDensityFunction.class, f ->
                MaskNode.mask(toAst(f.input()), Axis.fromVanilla(f.axis()), f.coordinate()));
        REGISTRY.registerExactMatch(DistanceToPointDensityFunction.class, f -> {
            // (float) (((double) point.x) + -((double) x)) should be the same as (float) (point.x - x), where point=vec3i32, x=i32
            AstNode x = new ToF32Node(new AddNode(new ConstantF64Node(f.point().getX()), new NegateNode(new CoordinateF64Node(Axis.X))));
            AstNode y = new ToF32Node(new AddNode(new ConstantF64Node(f.point().getY()), new NegateNode(new CoordinateF64Node(Axis.Y))));
            AstNode z = new ToF32Node(new AddNode(new ConstantF64Node(f.point().getZ()), new NegateNode(new CoordinateF64Node(Axis.Z))));

            return switch (f.metric()) {
                case EUCLIDEAN, EUCLIDEAN_SQUARED -> {
                    // (x * x + y * y) + z * z
                    AstNode squared = new AddNode(
                            new AddNode(
                                    new SquareNode(x),
                                    new SquareNode(y)
                            ),
                            new SquareNode(z)
                    );
                    if (f.metric() == DistanceMetric.EUCLIDEAN) {
                        yield new SqrtNode(squared);
                    } else {
                        yield squared;
                    }
                }
                case MANHATTAN -> {
                    // (abs(x) + abs(y)) + abs(z)
                    yield new AddNode(
                            new AddNode(
                                    new AbsNode(x),
                                    new AbsNode(y)
                            ),
                            new AbsNode(z)
                    );
                }
                case CHEBYSHEV -> {
                    // max(max(abs(x), abs(y)), abs(z))
                    yield new MaxNode(
                            new MaxNode(
                                    new AbsNode(x),
                                    new AbsNode(y)
                            ),
                            new AbsNode(z)
                    );
                }
            };
        });
        REGISTRY.registerExactMatch(GradientDensityFunction.class, f -> new GradientF32Node(
                Axis.fromVanilla(f.axis()),
                Tiling.fromVanilla(f.tiling()),
                f.fromCoordinate(),
                f.toCoordinate(),
                f.fromValue(),
                f.toValue()
        ));

        REGISTRY.registerExactMatch(RoundingDensityFunction.class, f -> new RoundingDFNode(
                switch (f.type()) {
                    case FLOOR -> RoundingDFNode.RoundingUnaryOperation.FLOOR;
                    case ROUND -> RoundingDFNode.RoundingUnaryOperation.ROUND_HALF_UP;
                    case CEIL -> RoundingDFNode.RoundingUnaryOperation.CEIL;
                    case TRUNCATE -> RoundingDFNode.RoundingUnaryOperation.ROUND_TOWARDS_ZERO;
                },
                toAst(f.input()),
                toAst(f.multiple())
        ));

        // delegate nodes that have specialized OpenCL gen
        REGISTRY.registerExactMatch(EndOuterIslandsDensityFunction.class, EndIslandsNode::new);

        if (Config.enableBuiltinIntegrations) {
            CosBindings.register(REGISTRY);
            FastNoiseBindings.register(REGISTRY);
            MergedBindings.register(REGISTRY);
            ShiftBindings.register(REGISTRY);
            SinBindings.register(REGISTRY);
            ConfigClampBindings.register(REGISTRY);
            ConfigNoiseBindings.register(REGISTRY);
        }
    }

    public static AstNode toAst(Spline<SplineDensityFunction.DensityFunctionWrapper> spline) {
        return switch (spline) {
            case Spline.FixedFloatFunction<SplineDensityFunction.DensityFunctionWrapper> f ->
                    new ConstantF32Node(f.value());
            case Spline.Implementation<SplineDensityFunction.DensityFunctionWrapper> f -> {
                AstNode location = toAst(f.locationFunction().function());
                yield new SplineNormalNode(
                        location instanceof CacheF32Node ? location : new CacheF32Node(location),
                        f.locations().clone(),
                        f.values().stream().map(McToAst::toAst).toArray(AstNode[]::new),
                        f.derivatives().clone()
                );
            }
        };
    }

    public static <T extends DensityFunction> AstNode toAst(T df) {
        AstEmitter<T> emitter = (AstEmitter<T>) REGISTRY.getOptional(df.getClass());
        if (emitter != null) {
            AstNode astNode = emitter.toAst(df);
            if (astNode == null) {
                throw new NullPointerException("Frontend for %s returned null".formatted(df.getClass().getName()));
            }
            return astNode;
        }
        long known = delegateStatistics.computeIfAbsent(df.getClass(), unused -> new AtomicLong(0L)).getAndIncrement();
        if (known == 0) {
            LOGGER.warn("warn_once: Generating DelegateNode for type: {}", df.getClass().toString());
        }
        return new DelegateNode(df);
    }

    private static UpscaleMode toMode(UpscaleDensityFunction.Mode mode) {
        return switch (mode) {
            case NEAREST_NEIGHBOR -> NearestUpscaleMode.INSTANCE;
            case INTERPOLATE_LINEAR -> LinearUpscaleMode.INSTANCE;
            case INTERPOLATE_COSINE -> CosineUpscaleMode.INSTANCE;
            case INTERPOLATE_CUBIC -> CubicUpscaleMode.INSTANCE;
            case B_SPLINE_CUBIC -> BSplineUpscaleMode.INSTANCE;
        };
    }

}
