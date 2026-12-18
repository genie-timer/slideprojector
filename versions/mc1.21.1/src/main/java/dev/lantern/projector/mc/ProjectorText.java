package dev.lantern.projector.mc;

import net.minecraft.network.chat.Component;

public final class ProjectorText {

    private ProjectorText() {
    }

    public static Component tr(String key, Object... args) {
        return Component.translatable(key, args);
    }

    public static String str(String key, Object... args) {
        return Component.translatable(key, args).getString();
    }
}
