package me.besser.teawutils;

import com.mojang.logging.LogUtils;
import me.besser.teawutils.bluemap.BlueMapWorldBorder;
import me.besser.teawutils.contraptionTweaks.ContraptionLimiter;
import me.besser.teawutils.opac.PartyChatHandler;
import me.besser.teawutils.opac.PartyClaimListener;
import me.besser.teawutils.opac.TabListHandler;
import me.besser.teawutils.registry.TUCreativeTabs;
import me.besser.teawutils.registry.TUItems;
import me.besser.teawutils.sable.SubLevelVelocityLimiter;
import me.besser.teawutils.sable.SubLevelWorldBorderWarning;
import me.besser.teawutils.tweaks.MiscTweaks;
import me.besser.teawutils.util.TEAWUtilsConfig;
import me.besser.teawutils.tweaks.HorsingAround;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.slf4j.Logger;
import xaero.pac.common.server.api.OpenPACServerAPI;

@Mod(TEAWUtils.MODID)
public class TEAWUtils {

    public static final String MODID = "teawutils";
    public static final Logger LOGGER = LogUtils.getLogger();
    public static String VERSION;

    public TEAWUtils(IEventBus modEventBus, ModContainer modContainer) {
        VERSION = modContainer.getModInfo().getVersion().toString();

        modContainer.registerConfig(ModConfig.Type.COMMON, TEAWUtilsConfig.SPEC);
        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.addListener(this::onServerStarted);


        // Items
        TUItems.register(modEventBus);
        TUCreativeTabs.register(modEventBus);

        // Config loading & reloading
        modEventBus.addListener(this::onConfigEvent);


        // Gameplay tweaks listeners
        NeoForge.EVENT_BUS.register(MiscTweaks.class);
        NeoForge.EVENT_BUS.addListener(HorsingAround::onEntityTick);

        // Sable
        SubLevelVelocityLimiter.register();

        NeoForge.EVENT_BUS.addListener(SubLevelWorldBorderWarning::onServerTick);
        NeoForge.EVENT_BUS.addListener(SubLevelWorldBorderWarning::onPlayerLogout);

        // OPAC tab list integration
        NeoForge.EVENT_BUS.addListener(TabListHandler::onTabListNameFormat);
        NeoForge.EVENT_BUS.addListener(TabListHandler::onServerTick);

        // OPAC party chat
        NeoForge.EVENT_BUS.addListener(PartyChatHandler::registerCommands);
        NeoForge.EVENT_BUS.addListener(PartyChatHandler::onServerChat);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, PartyChatHandler::onServerChat);

        // Bluemap
        if (ModList.get().isLoaded("bluemap")) {
            NeoForge.EVENT_BUS.register(new BlueMapWorldBorder());
        } else {
            LOGGER.info("BlueMap not detected. Skipping integration");
        }


        LOGGER.info("TEAW Utils v{} started!", VERSION);
    }

    private void onConfigEvent(ModConfigEvent event) {
        if (event.getConfig().getSpec() != TEAWUtilsConfig.SPEC) return;

        if (event instanceof ModConfigEvent.Loading || event instanceof ModConfigEvent.Reloading) {
            ContraptionLimiter.reloadConfig();
            MiscTweaks.reloadConfig();
            PartyClaimListener.reloadConfig();
            SubLevelVelocityLimiter.reloadConfig();
        }
    }

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) {
        // If not loaded for some reason, this will crash the server, which is good to know there is a problem.
        OpenPACServerAPI.get(event.getServer())
                .getServerClaimsManager()
                .getActionListenerManager()
                .register(new PartyClaimListener());
    }
}
