package me.besser.teawutils.bluemap;

import de.bluecolored.bluemap.api.BlueMapAPI;
import de.bluecolored.bluemap.api.markers.MarkerSet;
import de.bluecolored.bluemap.api.markers.ShapeMarker;
import de.bluecolored.bluemap.api.math.Color;
import de.bluecolored.bluemap.api.math.Shape;
import me.besser.teawutils.TEAWUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.border.WorldBorder;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

public class BlueMapWorldBorder {

    private static final String MARKER_SET_ID = "worldborder";
    private static final String MARKER_ID = "border";
    private static final String LABEL = "World Border";

    private static final Color BORDER_COLOR = new Color(0xFF0000, 1f);

    private volatile MinecraftServer server;
    private volatile BlueMapAPI activeAPI;

    public BlueMapWorldBorder() {
        // Called whenever BlueMap becomes available
        BlueMapAPI.onEnable(this::onBlueMapEnable);

        // Called before BlueMap shuts down or reloads
        BlueMapAPI.onDisable(this::onBlueMapDisable);
    }

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) {
        server = event.getServer();
        addWhenReady();
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        BlueMapAPI api = activeAPI;

        server = null;
        activeAPI = null;

        if (api != null) {
            removeWorldBorders(api);
        }
    }

    private void onBlueMapEnable(BlueMapAPI api) {
        activeAPI = api;
        addWhenReady();
    }

    private void onBlueMapDisable(BlueMapAPI api) {
        if (activeAPI == api) {
            activeAPI = null;
        }

        removeWorldBorders(api);

        TEAWUtils.LOGGER.info("Removed WorldBorder markers");
    }

    private void addWhenReady() {
        MinecraftServer currentServer = server;
        BlueMapAPI api = activeAPI;

        // Wait until both Minecraft and BlueMap are ready
        if (currentServer == null || api == null) {
            return;
        }

        // Access Minecraft worlds on the server thread
        currentServer.execute(() -> {
            // Make sure BlueMap hasn't been disabled or reloaded
            if (server != currentServer || activeAPI != api) {
                return;
            }

            addWorldBorders(api, currentServer);
        });
    }

    private void addWorldBorders(BlueMapAPI api, MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {

            WorldBorder worldBorder = level.getWorldBorder();

            double centerX = worldBorder.getCenterX();
            double centerZ = worldBorder.getCenterZ();
            double radius = worldBorder.getSize() / 2d;

            Shape border = Shape.createRect(
                    centerX - radius,
                    centerZ - radius,
                    centerX + radius,
                    centerZ + radius
            );

            ShapeMarker marker = ShapeMarker.builder()
                    .label(LABEL)
                    .shape(border, level.getSeaLevel())
                    .lineColor(BORDER_COLOR)
                    .fillColor(new Color(0))
                    .lineWidth(3)
                    .depthTestEnabled(false)
                    .build();

            MarkerSet markerSet = MarkerSet.builder()
                    .label(LABEL)
                    .build();

            markerSet.getMarkers().put(MARKER_ID, marker);

            api.getWorld(level).ifPresent(blueMapWorld -> {
                var maps = blueMapWorld.getMaps();

                maps.forEach(map ->
                        map.getMarkerSets().put(MARKER_SET_ID, markerSet)
                );

                TEAWUtils.LOGGER.info(
                        "Added WorldBorder marker for {} to {} BlueMap map(s)",
                        level.dimension().location(),
                        maps.size()
                );
            });
        }
    }

    private void removeWorldBorders(BlueMapAPI api) {
        api.getMaps().forEach(map ->
                map.getMarkerSets().remove(MARKER_SET_ID)
        );
    }
}