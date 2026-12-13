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

package com.ishland.c2me.rewrites.chunksystem.mixin.fixes;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.server.command.ExecuteCommand;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ExecuteCommand.class)
public class MixinExecuteCommand {

    @ModifyReturnValue(method = "isLoaded", at = @At("RETURN"))
    private static boolean requireEntityTicking(boolean loaded, ServerWorld world, BlockPos pos) {
        // The ticket can already request ENTITY_TICKING while the entity manager
        // has loaded the entities but only tracks them until the next promotion.
        return loaded && world.getEntityManager().shouldTick(pos);
    }

}
