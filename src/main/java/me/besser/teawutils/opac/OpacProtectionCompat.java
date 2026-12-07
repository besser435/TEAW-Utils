package me.besser.teawutils.opac;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;

import net.minecraft.world.item.ItemStack;
import xaero.pac.common.server.api.OpenPACServerAPI;

public final class OpacProtectionCompat {

    private OpacProtectionCompat() {}

    public static boolean isInteractionBlocked(
            ServerPlayer player,
            BlockPos pos
    ) {
        ServerLevel level = player.serverLevel();

        return OpenPACServerAPI.get(level.getServer())
                .getChunkProtection()
                .onBlockInteraction(
                        player,
                        InteractionHand.MAIN_HAND,
                        ItemStack.EMPTY,
                        level,
                        pos,
                        Direction.UP,
                        false,
                        false,
                        true
                );
    }
}