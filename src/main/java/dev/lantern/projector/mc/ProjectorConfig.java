package dev.lantern.projector.mc;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

public final class ProjectorConfig {

    public static final double MAX_FAR = 4096.0;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path activeConfigFile;

    public static final String DEFAULT_IMAGE = "test";
    public String image = DEFAULT_IMAGE;
    public boolean enabled = true;

    public String mode = MODE_RAW;

    public boolean autoBuildOnChange = false;

    public static final String MODE_RAW = "raw";
    public static final String MODE_BLOCK = "block";

    public boolean isBlockMode() {
        return MODE_BLOCK.equalsIgnoreCase(mode);
    }


    public double x = 0.0;
    public double y = 65.0;
    public double z = 0.0;
    public double yaw = 0.0;
    public double pitch = 0.0;
    public double roll = 0.0;
    public double fov = 60.0;
    public double imageDistance = 8.0;
    public double near = 5.0;
    public double far = 50.0;

    public int sampleWidth = 256;
    public int sampleHeight = 256;

    public double maxMillisPerTick = 100.0;
    public int autoRefreshSeconds = 0;
    public double minQuadPixels = 1.2;
    public boolean cull = true;

    public int maxQuads = 3000000;

    public double quadEdge = 0.50;

    public double quadOffset = 0.01;

    public boolean showGizmo = true;
    public double gizmoShowRange = 32.0;

    public static Path configDir() {
        return FabricLoader.getInstance().getConfigDir().resolve("slideprojector");
    }

    public static Path instanceConfigFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("slideprojector.json");
    }

    public static Path worldConfigFile(Path worldRoot) {
        return worldRoot.resolve("slideprojector").resolve("config.json");
    }

    public static Path configFile() {
        return activeConfigFile != null ? activeConfigFile : instanceConfigFile();
    }

    public static Path imagesDir() {
        return configDir().resolve("images");
    }

    public static List<String> builtinImageNames() {
        return List.of(DEFAULT_IMAGE);
    }

    private static void ensureDir(Path path) {
        try {
            Files.createDirectories(path);
        } catch (Exception ignored) {
        }
    }

    public static void ensureDirs() {
        ensureDir(configDir());
        ensureDir(imagesDir());
        Path parent = configFile().getParent();
        if (parent != null) {
            ensureDir(parent);
        }
    }

    public static ProjectorConfig load() {
        return loadInstance();
    }

    public static ProjectorConfig loadInstance() {
        return loadFile(instanceConfigFile());
    }

    public static ProjectorConfig loadWorld(Path worldRoot) {
        Path target = worldConfigFile(worldRoot);
        if (!Files.exists(target)) {
            Path source = instanceConfigFile();
            if (Files.exists(source)) {
                try {
                    Path parent = target.getParent();
                    if (parent != null) {
                        Files.createDirectories(parent);
                    }
                    Files.copy(source, target);
                    SlideProjectorClient.LOGGER.info("Copied instance config to save: {}", target.toAbsolutePath());
                } catch (Exception e) {
                    SlideProjectorClient.LOGGER.warn("Failed to copy instance config to save: {}", target.toAbsolutePath(), e);
                }
            }
        }
        return loadFile(target);
    }

    private static ProjectorConfig loadFile(Path file) {
        activeConfigFile = file;
        try {
            if (Files.exists(file)) {
                String json = Files.readString(file, StandardCharsets.UTF_8);
                ProjectorConfig cfg = GSON.fromJson(json, ProjectorConfig.class);
                if (cfg != null) {
                    return cfg;
                }
            }
        } catch (Exception e) {
            SlideProjectorClient.LOGGER.warn("Failed to read config; using defaults", e);
        }
        ProjectorConfig cfg = new ProjectorConfig();
        cfg.save();
        return cfg;
    }

    public void save() {
        Path file = configFile();
        try {
            Path parent = file.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(file, GSON.toJson(this), StandardCharsets.UTF_8);
        } catch (IOException e) {
            SlideProjectorClient.LOGGER.warn("Failed to save config", e);
        }
    }

    public static boolean isImageName(String fileName) {
        String lower = fileName.toLowerCase(Locale.ROOT);
        return lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg");
    }

    public static String stripExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot <= 0 ? fileName : fileName.substring(0, dot);
    }

    public List<String> imageFileNameCandidates() {
        String name = image == null ? "" : image.trim();
        if (isImageName(name)) {
            return List.of(name);
        }
        return List.of(name + ".png", name + ".jpg", name + ".jpeg");
    }

    public Path imagePath() {
        return configDir().resolve(imageFileNameCandidates().get(0));
    }
}
