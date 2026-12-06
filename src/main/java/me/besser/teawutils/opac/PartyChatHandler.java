
package me.besser.teawutils.opac;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.ServerChatEvent;
import xaero.pac.common.server.ServerData;
import xaero.pac.common.server.api.OpenPACServerAPI;
import xaero.pac.common.server.parties.party.IServerParty;
import xaero.pac.common.server.parties.party.PartyOnActionUpdater;
import xaero.pac.common.server.parties.party.api.IServerPartyAPI;

import java.util.UUID;

public class PartyChatHandler {

    private static final String PARTY_CHAT_ENABLED = "teawutils_party_chat";

    private PartyChatHandler() {}

    public static void registerCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        dispatcher.register(
                Commands.literal("pc")
                        .executes(context ->
                                togglePartyChat(context.getSource())
                        )
        );
    }

    private static int togglePartyChat(CommandSourceStack source)
            throws CommandSyntaxException {

        ServerPlayer player = source.getPlayerOrException();

        return setPartyChat(player, !isPartyChatEnabled(player));
    }


    private static int setPartyChat(ServerPlayer player, boolean enabled) {

        player.getPersistentData().putBoolean(PARTY_CHAT_ENABLED, enabled);

        player.sendSystemMessage(
                Component.literal("Party chat ")
                        .append(
                                Component.literal(enabled ? "enabled." : "disabled.")
                                        .withStyle(enabled
                                                ? ChatFormatting.GREEN
                                                : ChatFormatting.RED)
                        )
        );

        return 1;
    }

    public static void onServerChat(ServerChatEvent event) {

        if (event.isCanceled()) {
            return;
        }

        ServerPlayer player = event.getPlayer();

        if (!isPartyChatEnabled(player)) {
            return;
        }

        String rawText = event.getRawText();

        if (rawText.isBlank()) {
            return;
        }

        MinecraftServer server = player.getServer();

        if (server == null) {
            return;
        }

        UUID playerUUID = player.getUUID();

        IServerPartyAPI party = getParty(server, playerUUID);

        if (party == null) {
            return;
        }

        // Capture the decorated message before the event finishes
        Component chatContent = event.getMessage().copy();

        // Prevent the original global broadcast
        event.setCanceled(true);

        // Process after the current chat task finishes
        server.tell(new TickTask(server.getTickCount(), () -> {

            ServerPlayer onlinePlayer = server.getPlayerList()
                    .getPlayer(playerUUID);

            if (onlinePlayer == null) {
                return;
            }

            sendPartyComponentMessage(
                    server,
                    onlinePlayer,
                    playerUUID,
                    chatContent
            );
        }));
    }

    private static void sendPartyComponentMessage(
            MinecraftServer server,
            ServerPlayer sender,
            UUID playerUUID,
            Component chatContent
    ) {

        // Make sure the player is still in a party
        IServerPartyAPI partyAPI = getParty(server, playerUUID);

        if (!(partyAPI instanceof IServerParty<?, ?, ?> opacParty)) {
            return;
        }

        var memberInfo = opacParty.getMemberInfo(playerUUID);

        if (memberInfo == null) {
            return;
        }

        // Copied from OPAC, it uses the same formatting
        Component rankComponent = Component.literal(
                (memberInfo.isOwner()
                        ? "OWNER"
                        : memberInfo.getRank().toString()) + " "
        ).withStyle(s ->
                s.withColor(memberInfo.isOwner()
                        ? ChatFormatting.YELLOW
                        : memberInfo.getRank().getColor())
        );

        Component nameComponent = Component.literal(
                sender.getGameProfile().getName()
        );

        // Sender name
        Component messageSenderComponent = Component.literal("")
                .append(rankComponent)
                .append(nameComponent);

        // Complete chat message
        Component serverMessageContent = Component.literal("<")
                .append(messageSenderComponent)
                .append(Component.literal("> "))
                .append(chatContent);

        var serverData = ServerData.from(server);

        // Use OPAC's Component-based messaging overload
        new PartyOnActionUpdater().update(
                sender,
                serverData,
                opacParty,
                serverData.getPlayerConfigManager(),
                member -> false,
                serverMessageContent
        );
    }

    private static IServerPartyAPI getParty(MinecraftServer server, UUID playerUUID) {
        return OpenPACServerAPI.get(server)
                .getPartyManager()
                .getPartyByMember(playerUUID);
    }

    public static boolean isPartyChatEnabled(ServerPlayer player) {
        return player.getPersistentData().getBoolean(PARTY_CHAT_ENABLED);
    }
}
