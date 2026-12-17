package dev.lantern.projector.mc;

import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;

public final class ProjectorHelp {

    public static final List<String> TOPICS = List.of(
            "overview", "status", "on", "off", "build", "autobuild", "images", "image",
            "probe", "here", "goto", "pos", "rot", "fov", "range", "res",
            "budget", "minpx", "edge", "cap", "offset", "gizmo", "mode",
            "help");

    private ProjectorHelp() {
    }

    public static void suggest(SuggestionsBuilder builder) {
        for (String topic : TOPICS) {
            builder.suggest(topic);
        }
    }

    public static int print(FabricClientCommandSource source, String topic) {
        String key = topic == null || topic.isBlank() ? "overview" : topic.toLowerCase(Locale.ROOT);
        if (!TOPICS.contains(key)) {
            source.sendError(ProjectorText.tr("slideprojector.help.unknown", topic));
            source.sendFeedback(ProjectorText.tr("slideprojector.help.available", String.join(", ", TOPICS)));
            return 0;
        }
        String helpKey = key.equals("overview")
                ? "slideprojector.help.overview"
                : "slideprojector.help.topic." + key;
        for (String line : ProjectorText.str(helpKey).split("\n", -1)) {
            source.sendFeedback(Component.literal(line));
        }
        return 1;
    }
}
