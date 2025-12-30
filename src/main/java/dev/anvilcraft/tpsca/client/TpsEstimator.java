package dev.anvilcraft.tpsca.client;

import dev.anvilcraft.tpsca.config.TpscaConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Locale;

public final class TpsEstimator {
    private static final double DEFAULT_TPS = 20.0D;
    private static final long FALLBACK_AFTER_NANOS = 10_000_000_000L;
    private static final long GRAPH_SAMPLE_NANOS = 1_000_000_000L;
    private static final char[] GRAPH_CHARS = " .:-=+*#%@".toCharArray();
    private static final double LOSS_INTERVAL_SMOOTHING = 0.1D;
    private static final double LOSS_GAP_MULTIPLIER = 1.5D;

    private static long lastTimeUpdateNanos = -1L;
    private static long lastPacketUpdateNanos = -1L;
    private static long lastGraphSampleNanos = -1L;
    private static long lastGameTime = -1L;
    private static double estimatedTps = DEFAULT_TPS;
    private static boolean hasEstimate = false;
    private static double expectedTimeUpdateMs = -1.0D;

    private static double[] graphSamples;
    private static int graphIndex;
    private static int graphCount;

    private static final ArrayDeque<LossSample> lossSamples = new ArrayDeque<>();
    private static int lossReceived;
    private static int lossLost;

    private TpsEstimator() {
    }

    public static void onTimeUpdate(long gameTime) {
        long now = System.nanoTime();
        recordLoss(now);
        lastPacketUpdateNanos = now;
        updateEstimate(gameTime, now);
    }

    public static void onClientTick(long gameTime) {
        long now = System.nanoTime();
        if (lastPacketUpdateNanos > 0L && now - lastPacketUpdateNanos < FALLBACK_AFTER_NANOS) {
            return;
        }
        updateEstimate(gameTime, now);
    }

    @SuppressWarnings("null")
    public static @NotNull Component getFooterComponent() {
        TpscaConfig config = TpscaConfig.get();
        MutableComponent line = Component.empty();
        ChatFormatting tpsColor = hasEstimate ? tpsColor(estimatedTps, config) : ChatFormatting.GRAY;

        line.append(Component.literal("TPS: ").withStyle(ChatFormatting.GRAY));
        line.append(Component.literal(formatValue(hasEstimate ? estimatedTps : null, config.decimals)).withStyle(tpsColor));
        line.append(Component.literal(" MSPT: ").withStyle(ChatFormatting.GRAY));
        double mspt = hasEstimate && estimatedTps > 0.0D ? (1000.0D / estimatedTps) : -1.0D;
        line.append(Component.literal(formatValue(mspt > 0.0D ? mspt : null, config.decimals)).withStyle(tpsColor));

        if (config.showPing) {
            line.append(Component.literal(" Ping: ").withStyle(ChatFormatting.GRAY));
            Integer ping = getPing();
            line.append(Component.literal(ping == null ? "--" : ping + "ms").withStyle(ChatFormatting.WHITE));
        }

        if (config.showLoss) {
            line.append(Component.literal(" Loss: ").withStyle(ChatFormatting.GRAY));
            Double loss = getLossPercent(config);
            line.append(Component.literal(loss == null ? "--" : formatPercent(loss)).withStyle(ChatFormatting.WHITE));
        }

        return line;
    }

    public static void reset() {
        lastTimeUpdateNanos = -1L;
        lastPacketUpdateNanos = -1L;
        lastGraphSampleNanos = -1L;
        lastGameTime = -1L;
        estimatedTps = DEFAULT_TPS;
        hasEstimate = false;
        expectedTimeUpdateMs = -1.0D;
        resetGraph();
        resetLoss();
    }

    public static void onConfigChanged() {
        resetGraph();
        pruneLossSamples(System.nanoTime(), TpscaConfig.get());
    }

    private static ChatFormatting tpsColor(double tps, TpscaConfig config) {
        if (tps < config.darkRedThreshold) return config.colorForDarkRed();
        if (tps < config.redThreshold) return config.colorForRed();
        if (tps < config.yellowThreshold) return config.colorForGold();
        if (tps < config.greenThreshold) return config.colorForYellow();
        return config.colorForGreen();
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static String formatValue(Double value, int decimals) {
        if (value == null) {
            return "--";
        }
        String pattern = "%." + decimals + "f";
        return String.format(Locale.ROOT, pattern, value);
    }

    private static String formatPercent(double percent) {
        return String.format(Locale.ROOT, "%.0f%%", percent);
    }

    @SuppressWarnings("null")
    private static Integer getPing() {
        Minecraft minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        var connection = minecraft.getConnection();
        if (player == null || connection == null) {
            return null;
        }
        PlayerInfo info = connection.getPlayerInfo(player.getUUID());
        if (info == null) {
            return null;
        }
        return info.getLatency();
    }

    private static void updateEstimate(long gameTime, long now) {
        if (lastGameTime >= 0L && lastTimeUpdateNanos > 0L) {
            long deltaTicks = gameTime - lastGameTime;
            if (deltaTicks > 0L) {
                double deltaMs = (now - lastTimeUpdateNanos) / 1_000_000.0D;
                if (deltaMs > 0.0D) {
                    double instantTps = (deltaTicks * 1000.0D) / deltaMs;
                    instantTps = clamp(instantTps, 0.0D, DEFAULT_TPS);
                    TpscaConfig config = TpscaConfig.get();
                    double smoothing = clamp(config.smoothing, 0.0D, 1.0D);
                    if (hasEstimate) {
                        estimatedTps = (estimatedTps * (1.0D - smoothing)) + (instantTps * smoothing);
                    } else {
                        estimatedTps = instantTps;
                        hasEstimate = true;
                    }
                    maybeSampleGraph(now, config);
                }
            }
        }
        lastGameTime = gameTime;
        lastTimeUpdateNanos = now;
    }

    private static void maybeSampleGraph(long now, TpscaConfig config) {
        ensureGraphCapacity(config.graphSeconds);
        if (lastGraphSampleNanos < 0L) {
            lastGraphSampleNanos = now;
            addGraphSample(estimatedTps);
            return;
        }
        long elapsed = now - lastGraphSampleNanos;
        if (elapsed < GRAPH_SAMPLE_NANOS) {
            return;
        }
        long steps = elapsed / GRAPH_SAMPLE_NANOS;
        for (long i = 0; i < steps; i++) {
            addGraphSample(estimatedTps);
        }
        lastGraphSampleNanos += steps * GRAPH_SAMPLE_NANOS;
    }

    private static void ensureGraphCapacity(int size) {
        if (graphSamples != null && graphSamples.length == size) {
            return;
        }
        graphSamples = new double[size];
        Arrays.fill(graphSamples, Double.NaN);
        graphIndex = 0;
        graphCount = 0;
    }

    private static void addGraphSample(double tps) {
        if (graphSamples == null || graphSamples.length == 0) {
            return;
        }
        graphSamples[graphIndex] = tps;
        graphIndex = (graphIndex + 1) % graphSamples.length;
        graphCount = Math.min(graphCount + 1, graphSamples.length);
    }

    private static String buildGraphString(TpscaConfig config) {
        if (graphSamples == null || graphCount == 0) {
            return "";
        }
        int size = graphSamples.length;
        int start = (graphIndex - graphCount + size) % size;
        StringBuilder builder = new StringBuilder(graphCount);
        for (int i = 0; i < graphCount; i++) {
            double sample = graphSamples[(start + i) % size];
            builder.append(graphChar(sample));
        }
        return builder.toString();
    }

    private static char graphChar(double tps) {
        if (Double.isNaN(tps)) {
            return ' ';
        }
        double ratio = clamp(tps / DEFAULT_TPS, 0.0D, 1.0D);
        int index = (int) Math.round(ratio * (GRAPH_CHARS.length - 1));
        return GRAPH_CHARS[index];
    }

    private static void resetGraph() {
        graphSamples = null;
        graphIndex = 0;
        graphCount = 0;
        lastGraphSampleNanos = -1L;
    }

    private static void recordLoss(long now) {
        if (lastPacketUpdateNanos > 0L) {
            double intervalMs = (now - lastPacketUpdateNanos) / 1_000_000.0D;
            if (intervalMs > 0.0D) {
                int lost = 0;
                double perPacketMs = intervalMs;
                if (expectedTimeUpdateMs > 0.0D) {
                    if (intervalMs > expectedTimeUpdateMs * LOSS_GAP_MULTIPLIER) {
                        int expectedPackets = Math.max(1, (int) Math.round(intervalMs / expectedTimeUpdateMs));
                        lost = Math.max(0, expectedPackets - 1);
                        perPacketMs = intervalMs / (lost + 1.0D);
                    }
                    expectedTimeUpdateMs = (expectedTimeUpdateMs * (1.0D - LOSS_INTERVAL_SMOOTHING))
                        + (perPacketMs * LOSS_INTERVAL_SMOOTHING);
                } else {
                    expectedTimeUpdateMs = intervalMs;
                }
                addLossSample(now, 1, lost);
                return;
            }
        }
        addLossSample(now, 1, 0);
    }

    private static void addLossSample(long now, int received, int lost) {
        lossSamples.addLast(new LossSample(now, received, lost));
        lossReceived += received;
        lossLost += lost;
        pruneLossSamples(now, TpscaConfig.get());
    }

    private static void pruneLossSamples(long now, TpscaConfig config) {
        long windowNanos = config.lossWindowSeconds * 1_000_000_000L;
        while (!lossSamples.isEmpty()) {
            LossSample sample = lossSamples.peekFirst();
            if (now - sample.timeNanos <= windowNanos) {
                break;
            }
            lossSamples.removeFirst();
            lossReceived -= sample.received;
            lossLost -= sample.lost;
        }
    }

    private static Double getLossPercent(TpscaConfig config) {
        pruneLossSamples(System.nanoTime(), config);
        int total = lossReceived + lossLost;
        if (total <= 0) {
            return null;
        }
        return (lossLost * 100.0D) / total;
    }

    private static void resetLoss() {
        lossSamples.clear();
        lossReceived = 0;
        lossLost = 0;
        expectedTimeUpdateMs = -1.0D;
    }

    private static final class LossSample {
        private final long timeNanos;
        private final int received;
        private final int lost;

        private LossSample(long timeNanos, int received, int lost) {
            this.timeNanos = timeNanos;
            this.received = received;
            this.lost = lost;
        }
    }
}
