package dev.lantern.projector.mc;

import dev.lantern.projector.core.FaceAccumulator;
import dev.lantern.projector.core.ImageData;
import dev.lantern.projector.core.ProjectionJob;
import dev.lantern.projector.core.ProjectorEngine;
import dev.lantern.projector.core.ProjectorSpec;
import dev.lantern.projector.core.Quad;
import dev.lantern.projector.core.QuadBuffer;
import dev.lantern.projector.core.QuadBuilder;
import dev.lantern.projector.core.QuadGrid;
import dev.lantern.projector.core.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

public final class ProjectorSession {

    public static final int MAX_SAMPLES_PER_AXIS = 4096;

    private final ProjectorConfig config;

    private ImageData image;
    private String imageSource = "";
    private Component lastError = Component.empty();

    private List<FaceAccumulator.BlockFace> faces = Collections.emptyList();
    private List<Quad> quadList = Collections.emptyList();
    private boolean resultBlockMode = false;
    private QuadBuffer quads = new QuadBuffer(ProjectionJob.DEFAULT_EDGE);
    private QuadGrid grid = new QuadGrid(0.0, 0.0, 0.0, 64.0);
    private int lastHits;

    private ProjectionJob job;
    private long lastBuildNanos;
    private long lastBuildMillis;

    private boolean dirty = true;
    private double nsPerRay = 20000.0;
    private long lastRenderNanos;
    private int lastSubmittedQuads;
    private int lastCellsVisible;
    private int lastScannedQuads;
    private double frameMillis = 16.7;
    private long lastFrameTime;
    private long measuredRays;

    private static final int INNER_BATCH = 64;
    private static final double MAX_MILLIS_PER_TICK = 500.0;
    private int lastProgressDecile;

    public ProjectorSession(ProjectorConfig config) {
        this.config = config;
        ProjectorConfig.ensureDirs();
        reloadImage();
    }

    public ProjectorConfig config() {
        return config;
    }

    public QuadBuffer quads() {
        return quads;
    }

    public QuadGrid grid() {
        return grid;
    }

    public List<Quad> quadList() {
        return quadList;
    }

    public boolean resultBlockMode() {
        return resultBlockMode;
    }

    public boolean isPendingBuild() {
        return dirty && image != null;
    }

    public void setCellStats(int cellsVisible, int scanned) {
        lastCellsVisible = cellsVisible;
        lastScannedQuads = scanned;
    }

    public int cellsVisible() {
        return lastCellsVisible;
    }

    public int scannedQuads() {
        return lastScannedQuads;
    }

    public void setRenderNanos(long nanos) {
        lastRenderNanos = nanos;
    }

    public void setSubmitted(int quads) {
        lastSubmittedQuads = quads;
    }

    public int submittedQuads() {
        return lastSubmittedQuads;
    }

    public void tickFrame() {
        long now = System.nanoTime();
        if (lastFrameTime != 0) {
            double ms = (now - lastFrameTime) / 1.0e6;
            frameMillis = frameMillis * 0.9 + Math.min(200.0, ms) * 0.1;
        }
        lastFrameTime = now;
    }

    public double frameMillis() {
        return frameMillis;
    }

    public long renderNanos() {
        return lastRenderNanos;
    }

    public int quadCount() {
        return quads.count() + quadList.size();
    }

    public int hitCount() {
        return lastHits;
    }

    public Component lastError() {
        return lastError;
    }

    public boolean hasError() {
        return !lastError.getString().isEmpty();
    }

    public String imageSource() {
        return imageSource;
    }

    public boolean isBuilding() {
        return job != null;
    }

    public double buildProgress() {
        return job == null ? 1.0 : job.progress();
    }

    public long lastBuildMillis() {
        return lastBuildMillis;
    }

    public void markDirty() {
        dirty = true;
        job = null;
    }

    public ProjectorSpec spec() {
        return new ProjectorSpec(
                new Vec3(config.x, config.y, config.z),
                config.yaw,
                config.pitch,
                config.roll,
                config.fov,
                config.imageDistance,
                config.near,
                Math.min(ProjectorConfig.MAX_FAR, Math.max(config.near + 0.1, config.far)));
    }


    public List<Path> candidatePaths() {
        List<Path> candidates = new ArrayList<>();
        String raw = config.image == null ? "" : config.image.trim();

        if (raw.contains(":") || raw.contains("/") || raw.contains("\\")) {
            candidates.add(Path.of(raw));
            if (!ProjectorConfig.isImageName(raw)) {
                candidates.add(Path.of(raw + ".png"));
                candidates.add(Path.of(raw + ".jpg"));
                candidates.add(Path.of(raw + ".jpeg"));
            }
            return candidates;
        }

        for (String fileName : config.imageFileNameCandidates()) {
            candidates.add(ProjectorConfig.imagesDir().resolve(fileName));
        }
        return candidates;
    }

    public boolean reloadImage() {
        List<Path> candidates = candidatePaths();
        byte[] data = null;
        String source = null;

        for (Path candidate : candidates) {
            if (!Files.exists(candidate)) {
                continue;
            }
            byte[] bytes = readAll(candidate);
            if (bytes != null) {
                data = bytes;
                source = candidate.toString();
                break;
            }
        }

        if (data == null && !(config.image.contains("/") || config.image.contains("\\"))) {
            for (String fileName : config.imageFileNameCandidates()) {
                byte[] bytes = readResource("/assets/slideprojector/" + fileName);
                if (bytes != null) {
                    data = bytes;
                    source = "jar:assets/slideprojector/" + fileName;
                    break;
                }
            }
        }

        if (data == null) {
            StringBuilder searched = new StringBuilder();
            for (Path candidate : candidates) {
                searched.append("\n  ").append(candidate);
            }
            lastError = ProjectorText.tr("slideprojector.session.image_missing", config.image, searched);
            image = null;
            imageSource = "";
            markDirty();
            SlideProjectorClient.LOGGER.warn("Image not found: {}; searched:{}", config.image, searched);
            return false;
        }

        try {
            BufferedImage buffered = ImageIO.read(new ByteArrayInputStream(data));
            if (buffered == null) {
                image = null;
                lastError = ProjectorText.tr("slideprojector.session.decode_failed", source);
                markDirty();
                return false;
            }
            int w = buffered.getWidth();
            int h = buffered.getHeight();
            int[] argb = new int[w * h];
            buffered.getRGB(0, 0, w, h, argb, 0, w);
            image = new ImageData(w, h, argb);
            imageSource = source;
            lastError = Component.empty();
            markDirty();
            SlideProjectorClient.LOGGER.info("Image loaded: {} ({}x{})", source, w, h);
            return true;
        } catch (Exception e) {
            image = null;
            lastError = ProjectorText.tr("slideprojector.session.read_failed", e.getMessage());
            markDirty();
            return false;
        }
    }

    public static Map<String, Path> availableImages() {
        Map<String, Path> found = new LinkedHashMap<>();
        for (Path dir : List.of(ProjectorConfig.imagesDir())) {
            if (!Files.isDirectory(dir)) {
                continue;
            }
            try (Stream<Path> stream = Files.list(dir)) {
                stream.filter(Files::isRegularFile)
                        .filter(p -> ProjectorConfig.isImageName(p.getFileName().toString()))
                        .sorted()
                        .forEach(p -> found.putIfAbsent(
                                ProjectorConfig.stripExtension(p.getFileName().toString()), p));
            } catch (Exception ignored) {
            }
        }
        List<String> keys = new ArrayList<>(found.keySet());
        Collections.sort(keys);
        Map<String, Path> sorted = new LinkedHashMap<>();
        for (String k : keys) {
            sorted.put(k, found.get(k));
        }
        return sorted;
    }

    private static byte[] readAll(Path path) {
        try {
            return Files.readAllBytes(path);
        } catch (Exception e) {
            return null;
        }
    }

    private static byte[] readResource(String name) {
        try (InputStream in = ProjectorSession.class.getResourceAsStream(name)) {
            return in == null ? null : in.readAllBytes();
        } catch (Exception e) {
            return null;
        }
    }


    public void tick(Minecraft client) {
        if (client.level == null || client.player == null) {
            return;
        }

        if (job == null) {
            return;
        }

        long budgetNanos = (long) (Math.min(MAX_MILLIS_PER_TICK,
                Math.max(0.2, config.maxMillisPerTick)) * 1_000_000L);
        long deadline = System.nanoTime() + budgetNanos;
        while (job != null) {
            int before = job.processed();
            boolean finished = job.step(INNER_BATCH);
            int done = job.processed() - before;
            if (done > 0) {
                measuredRays += done;
            }
            notifyProgress();
            if (finished) {
                finishJob();
                break;
            }
            if (System.nanoTime() >= deadline) {
                break;
            }
        }
    }

    private void notifyProgress() {
        if (job == null) {
            return;
        }
        int percent = (int) Math.floor(job.progress() * 100.0);
        int decile = percent / 10 * 10;
        if (decile <= lastProgressDecile) {
            return;
        }
        lastProgressDecile = decile;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            player.sendSystemMessage(Component.literal(decile + "%"));
        }
    }

    private void startJob(Minecraft client) {
        if (image == null || client.level == null || client.player == null) {
            return;
        }
        dirty = false;
        lastProgressDecile = 0;
        int sw = Math.max(1, Math.min(MAX_SAMPLES_PER_AXIS, config.sampleWidth));
        int sh = Math.max(1, Math.min(MAX_SAMPLES_PER_AXIS, config.sampleHeight));
        job = new ProjectionJob(spec(), image, new ClientSurface(client.level, client.player),
                sw, sh, ProjectorEngine.Options.DEFAULT, config.quadOffset, config.maxQuads,
                config.quadEdge, config.isBlockMode());
        lastBuildNanos = System.nanoTime();
        SlideProjectorClient.LOGGER.info("Starting {} build: {}x{} = {} rays (~{} ms per tick)",
                config.isBlockMode() ? "block" : "raw", sw, sh, sw * sh, config.maxMillisPerTick);
    }

    private void finishJob() {
        if (job == null) {
            return;
        }
        lastHits = job.hits();
        int grazing = job.skippedGrazing();
        int noHit = job.skippedNoHit();
        int near = job.skippedNear();
        int far = job.skippedFar();
        int transparent = job.skippedTransparent();
        int truncated = job.truncated();

        boolean block = job.blockMode();
        if (block) {
            faces = job.faces();
            quadList = QuadBuilder.buildFromFaces(faces, config.quadOffset);
            quads = new QuadBuffer(config.quadEdge);
            grid = new QuadGrid(0.0, 0.0, 0.0, 64.0);
            lastHits = faces.size();
        } else {
            faces = Collections.emptyList();
            quadList = Collections.emptyList();
            quads = job.quads();
            grid = job.grid();
            if (grid.occupiedCount() > 0) {
                grid.finish();
                quads.reorder(grid.order());
                grid.discardOrder();
            }
        }
        resultBlockMode = block;
        job = null;
        long elapsedNanos = System.nanoTime() - lastBuildNanos;
        lastBuildMillis = elapsedNanos / 1_000_000L;
        nsPerRay = measuredRays > 0 ? elapsedNanos / (double) measuredRays : 0.0;
        SlideProjectorClient.LOGGER.info("Build finished ({} mode): {} quads / {} block faces / {} ms",
                block ? "block" : "raw", block ? quadList.size() : quads.count(),
                faces.size(), lastBuildMillis);
        SlideProjectorClient.LOGGER.info("Skipped: no hit {} / too near {} / too far {} / transparent {} / grazing {} / over cap {}",
                noHit, near, far, transparent, grazing, truncated);
        SlideProjectorClient.LOGGER.info("Average {} ns per ray (~{} rays per ms)",
                (long) nsPerRay, (long) (1_000_000.0 / Math.max(1.0, nsPerRay)));
    }

    public void rebuild(Minecraft client) {
        job = null;
        dirty = true;
        startJob(client);
    }

    public void rebuildNow(Minecraft client) {
        job = null;
        dirty = true;
        startJob(client);
        if (job == null) {
            return;
        }
        while (!job.step(8192)) {
        }
        finishJob();
    }
}
