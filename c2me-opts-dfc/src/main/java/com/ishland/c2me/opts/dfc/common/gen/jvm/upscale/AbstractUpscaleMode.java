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

import org.objectweb.asm.Type;
import org.objectweb.asm.commons.InstructionAdapter;

public abstract class AbstractUpscaleMode implements UpscaleMode {

    private final String name;
    private final int samplesPerAxis;
    private final int negativePoints;
    private final int positivePoints;
    private final boolean passesThroughVertices;

    protected AbstractUpscaleMode(String name, int samplesPerAxis, int negativePoints,
                                  int positivePoints, boolean passesThroughVertices) {
        this.name = name;
        this.samplesPerAxis = samplesPerAxis;
        this.negativePoints = negativePoints;
        this.positivePoints = positivePoints;
        this.passesThroughVertices = passesThroughVertices;
    }

    @Override
    public final String name() {
        return this.name;
    }

    @Override
    public final int samplesPerAxis() {
        return this.samplesPerAxis;
    }

    @Override
    public final int negativePoints() {
        return this.negativePoints;
    }

    @Override
    public final int positivePoints() {
        return this.positivePoints;
    }

    @Override
    public final boolean passesThroughVertices() {
        return this.passesThroughVertices;
    }

    @Override
    public void emitConstant(InstructionAdapter m) {
        m.getstatic(Type.getInternalName(this.getClass()), "INSTANCE", Type.getDescriptor(this.getClass()));
    }

}
