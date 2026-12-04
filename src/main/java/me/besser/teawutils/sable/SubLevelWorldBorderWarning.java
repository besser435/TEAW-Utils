package me.besser.teawutils.sable;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.border.WorldBorder;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;


public class SubLevelWorldBorderWarning {

    private static final int CHECK_INTERVAL = 5;    // For fast planes/ships

    private static final double WARNING_DISTANCE = 256.0;   // TODO: add to config
    private static final double DANGER_DISTANCE = 96.0;

    private static int tickCounter;

    private static final Map<UUID, WarningState> PLAYER_WARNINGS = new HashMap<>();

    private SubLevelWorldBorderWarning() {}

    public static void onServerTick(ServerTickEvent.Post event) {
        if (++tickCounter < CHECK_INTERVAL) {
            return;
        }

        tickCounter = 0;

        ServerLevel level = event.getServer().overworld();  // Toe should only ever be in the overworld
        WorldBorder border = level.getWorldBorder();        // If we switch to a WB mod, this entire thing breaks, be careful

        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            UUID playerUUID = player.getUUID();
            SubLevel subLevel = Sable.HELPER.getTrackingOrVehicleSubLevel(player);

            if (subLevel == null || subLevel.isRemoved()) {
                PLAYER_WARNINGS.remove(playerUUID);
                continue;
            }

            // Get the sublevel's global bounds and the world's border
            int warningLevel = getWarningLevel(subLevel, border);

            WarningState previous = PLAYER_WARNINGS.get(playerUUID);

            int previousLevel = previous != null
                    && previous.subLevelId().equals(subLevel.getUniqueId())
                    ? previous.level()
                    : 0;

            if (warningLevel == 0) {
                PLAYER_WARNINGS.remove(playerUUID);
                continue;
            }

            // Only display a title when entering or escalating a warning level
            if (warningLevel > previousLevel) {
                boolean danger = warningLevel == 2;


                player.sendSystemMessage(
                        Component.translatable( // Titles looked bad, and didn't scale well
                                danger
                                        ? "teawutils.message.world_border.danger"
                                        : "teawutils.message.world_border.warning"
                        ).withStyle(danger ? ChatFormatting.RED : ChatFormatting.YELLOW)
                );
            }

            PLAYER_WARNINGS.put(
                    playerUUID,
                    new WarningState(subLevel.getUniqueId(), warningLevel)
            );
        }
    }

    private static int getWarningLevel(SubLevel subLevel, WorldBorder border) {
        BoundingBox3dc bounds = subLevel.boundingBox();

        // Find the distance from the closest ship edge to the border
        double distance = Math.min(
                Math.min(
                        bounds.minX() - border.getMinX(),
                        border.getMaxX() - bounds.maxX()
                ),
                Math.min(
                        bounds.minZ() - border.getMinZ(),
                        border.getMaxZ() - bounds.maxZ()
                )
        );

        return distance <= DANGER_DISTANCE ? 2
                : distance <= WARNING_DISTANCE ? 1
                : 0;
    }

    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PLAYER_WARNINGS.remove(event.getEntity().getUUID());    // Memory cleanup
    }

    private record WarningState(UUID subLevelId, int level) {}
}