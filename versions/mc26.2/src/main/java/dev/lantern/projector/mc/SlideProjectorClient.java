package dev.lantern.projector.mc;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;

public final class SlideProjectorClient implements ClientModInitializer {

    public static final String MOD_ID = "slideprojector";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static final Object MULTIPLAYER_SCOPE = new Object();

    public static ProjectorSession SESSION;
    private static Object activeScope;

    public static Minecraft client() {
        return Minecraft.getInstance();
    }

    @Override
    public void onInitializeClient() {
        ProjectorConfig config = ProjectorConfig.loadInstance();
        SESSION = new ProjectorSession(config);

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                ProjectorCommands.register(dispatcher));

        ProjectorRenderer.register();

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (SESSION == null) {
                return;
            }
            updateConfigScope(mc);
            SESSION.tick(mc);
        });

        LOGGER.info("Slide Projector loaded; image directory: {}", ProjectorConfig.imagesDir().toAbsolutePath());
        LOGGER.info("Slide Projector config: {}", ProjectorConfig.configFile().toAbsolutePath());
    }

    private static void updateConfigScope(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            if (activeScope != null && SESSION != null) {
                SESSION.config().save();
            }
            activeScope = null;
            return;
        }
        Path worldRoot = null;
        Object scope;
        if (mc.hasSingleplayerServer()) {
            var server = mc.getSingleplayerServer();
            if (server == null) {
                return;
            }
            worldRoot = server.getWorldPath(LevelResource.ROOT);
            scope = worldRoot;
        } else {
            if (mc.getCurrentServer() == null) {
                return;
            }
            scope = MULTIPLAYER_SCOPE;
        }
        if (scope.equals(activeScope)) {
            return;
        }
        if (SESSION != null) {
            SESSION.config().save();
        }
        boolean newWorldConfig = worldRoot != null
                && !Files.exists(ProjectorConfig.worldConfigFile(worldRoot));
        ProjectorConfig config = worldRoot != null
                ? ProjectorConfig.loadWorld(worldRoot)
                : ProjectorConfig.loadInstance();
        SESSION = new ProjectorSession(config);
        activeScope = scope;
        LOGGER.info("Slide Projector config: {}", ProjectorConfig.configFile().toAbsolutePath());
        if (newWorldConfig) {
            mc.player.sendSystemMessage(ProjectorText.tr("slideprojector.hint.help"));
        }
    }
}
