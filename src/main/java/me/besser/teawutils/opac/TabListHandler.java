package me.besser.teawutils.opac;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import xaero.pac.common.server.api.OpenPACServerAPI;
import xaero.pac.common.server.parties.party.api.IServerPartyAPI;
import xaero.pac.common.server.player.config.api.v2.IPlayerConfigAPI;
import xaero.pac.common.server.player.config.api.v2.PlayerConfigOptions;

public class TabListHandler {

    private static int refreshTimer;
    private static final int MAX_PARTY_NAME_LENGTH = 20;    // Toesite is 20
    private static final int MAX_PLAYER_NAME_LENGTH = 16;

    private TabListHandler() {}

    public static void onTabListNameFormat(PlayerEvent.TabListNameFormat event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        MinecraftServer server = player.getServer();

        if (server == null) {
            return;
        }

        OpenPACServerAPI opac = OpenPACServerAPI.get(server);

        // Get the player's party.
        IServerPartyAPI party = opac.getPartyManager()
                .getPartyByMember(player.getUUID());

        if (party == null) {
            return;
        }

        // Get the party owner's config
        IPlayerConfigAPI partyOwnerConfig = opac.getPlayerConfigManager()
                .getPartyOwnerConfig(party.getOwner().getUUID());
                //getPartyOwnerConfig(player.getUUID());

        if (partyOwnerConfig == null) {
            return;
        }

        // Get the effective party claims color
        int partyColor = partyOwnerConfig.getEffective(
                PlayerConfigOptions.CLAIMS_COLOR
        );

        Component playerName = Component.literal(
                player.getGameProfile().getName()
        );


        String partyName = party.getEffectiveName();

        if (partyName.length() > MAX_PARTY_NAME_LENGTH) {   // TODO: make whitespace better, this is stupid
            partyName = partyName.substring(0, MAX_PARTY_NAME_LENGTH - 3) + "...";
        }

        MutableComponent formattedName = Component.literal("")
                .append(playerName)
                .append(Component.literal(" - "))
                .append(
                        Component.literal(partyName)
                                .withStyle(style -> style.withColor(
                                        TextColor.fromRgb(partyColor)
                                ))
                );

        event.setDisplayName(formattedName);
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        if (++refreshTimer < 20) {
            return;
        }

        refreshTimer = 0;

        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            player.refreshTabListName();
        }
    }
}
