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

import org.objectweb.asm.Type;
import org.objectweb.asm.commons.InstructionAdapter;

public sealed interface Value {

    void load(InstructionAdapter m, Type type);

    void store(InstructionAdapter m, Type type);

    boolean isStack();

    record Local(int index) implements Value {

        @Override
        public void load(InstructionAdapter m, Type type) {
            m.load(this.index, type);
        }

        @Override
        public void store(InstructionAdapter m, Type type) {
            m.store(this.index, type);
        }

        @Override
        public boolean isStack() {
            return false;
        }

    }

    final class Stack implements Value {

        @Override
        public void load(InstructionAdapter m, Type type) {
            throw new IllegalStateException("Stack value must be consumed by emitOperand");
        }

        @Override
        public void store(InstructionAdapter m, Type type) {
        }

        @Override
        public boolean isStack() {
            return true;
        }

    }

    final class Constant implements Value {

        private final float floatValue;
        private final double doubleValue;

        private Constant(float floatValue, double doubleValue) {
            this.floatValue = floatValue;
            this.doubleValue = doubleValue;
        }

        public static Constant ofF32(float value) {
            return new Constant(value, value);
        }

        public static Constant ofF64(double value) {
            return new Constant((float) value, value);
        }

        @Override
        public void load(InstructionAdapter m, Type type) {
            if (type == Type.FLOAT_TYPE) {
                m.fconst(this.floatValue);
            } else {
                m.dconst(this.doubleValue);
            }
        }

        @Override
        public void store(InstructionAdapter m, Type type) {
            throw new IllegalStateException("Constant cannot be a destination");
        }

        @Override
        public boolean isStack() {
            return false;
        }

    }

}
