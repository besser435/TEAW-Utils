package me.besser.teawutils.opac;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;

import xaero.pac.common.server.api.OpenPACServerAPI;

public final class OpacProtectionCompat {

    private OpacProtectionCompat() {}

    public static boolean isInteractionBlocked(
            ServerPlayer player,
            BlockPos pos
    ) {
        ServerLevel level = player.serverLevel();

        /*
         * Create Simulated's custom packets only transmit BlockPos.
         * They don't preserve the original BlockHitResult direction.
         *
         * Estimate the interaction face using the player's position.
         */
        Direction direction = Direction.getNearest(
                player.getX() - (pos.getX() + 0.5),
                player.getEyeY() - (pos.getY() + 0.5),
                player.getZ() - (pos.getZ() + 0.5)
        );

        return OpenPACServerAPI.get(level.getServer())
                .getChunkProtection()
                .onBlockInteraction(
                        player,
                        InteractionHand.MAIN_HAND,
                        player.getMainHandItem(),
                        level,
                        pos,
                        direction,
                        false, // Not breaking a block
                        false, // Don't send duplicate denial messages
                        true   // Check target-block exceptions
                );
    }
}