package dev.anvilcraft.tpsca.client;

import dev.anvilcraft.tpsca.config.TpscaConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

@SuppressWarnings("null")
public final class TpscaConfigScreen extends Screen {
    private final Screen parent;
    private final TpscaConfig config;
    private final List<Label> labels = new ArrayList<>();
    private boolean closing;

    private EditBox decimalsBox;
    private EditBox smoothingBox;
    private EditBox graphSecondsBox;
    private EditBox lossWindowBox;
    private EditBox darkRedThresholdBox;
    private EditBox redThresholdBox;
    private EditBox yellowThresholdBox;
    private EditBox greenThresholdBox;
    private EditBox colorGreenBox;
    private EditBox colorYellowBox;
    private EditBox colorGoldBox;
    private EditBox colorRedBox;
    private EditBox colorDarkRedBox;

    public TpscaConfigScreen(Screen parent) {
        super(Component.translatable("tpsca.config.title"));
        this.parent = parent;
        this.config = TpscaConfig.get();
    }

    @Override
    protected void init() {
        labels.clear();
        int centerX = this.width / 2;
        int fullWidth = 300;
        int left = centerX - (fullWidth / 2);
        int rowHeight = 22;
        int y = 30;

        addToggleButton(left, y, fullWidth, "Enabled", () -> config.enabled, value -> config.enabled = value);
        y += rowHeight;
        addToggleButton(left, y, fullWidth, "Show Ping", () -> config.showPing, value -> config.showPing = value);
        y += rowHeight;
        addToggleButton(left, y, fullWidth, "Show Loss", () -> config.showLoss, value -> config.showLoss = value);
        y += rowHeight;
        addToggleButton(left, y, fullWidth, "Tab Ping Numbers", () -> config.showTabPingNumbers, value -> config.showTabPingNumbers = value);
        y += rowHeight + 8;

        int columnWidth = 140;
        int gap = 20;
        int leftColumn = centerX - columnWidth - (gap / 2);
        int rightColumn = centerX + (gap / 2);

        decimalsBox = addNumberBox(leftColumn, y, columnWidth, "Decimals", String.valueOf(config.decimals), true);
        smoothingBox = addNumberBox(rightColumn, y, columnWidth, "Smoothing", trim(config.smoothing), false);
        y += rowHeight;

        graphSecondsBox = addNumberBox(leftColumn, y, columnWidth, "Graph Seconds", String.valueOf(config.graphSeconds), true);
        lossWindowBox = addNumberBox(rightColumn, y, columnWidth, "Loss Window", String.valueOf(config.lossWindowSeconds), true);
        y += rowHeight;

        darkRedThresholdBox = addNumberBox(leftColumn, y, columnWidth, "Dark Red TPS", trim(config.darkRedThreshold), false);
        redThresholdBox = addNumberBox(rightColumn, y, columnWidth, "Red TPS", trim(config.redThreshold), false);
        y += rowHeight;

        yellowThresholdBox = addNumberBox(leftColumn, y, columnWidth, "Yellow TPS", trim(config.yellowThreshold), false);
        greenThresholdBox = addNumberBox(rightColumn, y, columnWidth, "Green TPS", trim(config.greenThreshold), false);
        y += rowHeight + 8;

        colorGreenBox = addTextBox(leftColumn, y, columnWidth, "Color Green", safe(config.colorGreen));
        colorYellowBox = addTextBox(rightColumn, y, columnWidth, "Color Yellow", safe(config.colorYellow));
        y += rowHeight;

        colorGoldBox = addTextBox(leftColumn, y, columnWidth, "Color Gold", safe(config.colorGold));
        colorRedBox = addTextBox(rightColumn, y, columnWidth, "Color Red", safe(config.colorRed));
        y += rowHeight;

        colorDarkRedBox = addTextBox(leftColumn, y, columnWidth, "Color Dark Red", safe(config.colorDarkRed));
        y += rowHeight + 10;

        this.addRenderableWidget(Button.builder(Component.literal("Done"), button -> onDone())
            .bounds(centerX - 50, y, 100, 20)
            .build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(graphics, mouseX, mouseY, partialTicks);
        super.render(graphics, mouseX, mouseY, partialTicks);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 12, 0xFFFFFF);
        for (Label label : labels) {
            graphics.drawString(this.font, label.text, label.x, label.y, 0xA0A0A0);
        }
    }

    @Override
    public void onClose() {
        saveAndClose();
    }

    private void onDone() {
        saveAndClose();
    }

    private void saveAndClose() {
        if (closing) {
            return;
        }
        closing = true;
        config.decimals = parseInt(decimalsBox, config.decimals);
        config.smoothing = parseDouble(smoothingBox, config.smoothing);
        config.graphSeconds = parseInt(graphSecondsBox, config.graphSeconds);
        config.lossWindowSeconds = parseInt(lossWindowBox, config.lossWindowSeconds);
        config.darkRedThreshold = parseDouble(darkRedThresholdBox, config.darkRedThreshold);
        config.redThreshold = parseDouble(redThresholdBox, config.redThreshold);
        config.yellowThreshold = parseDouble(yellowThresholdBox, config.yellowThreshold);
        config.greenThreshold = parseDouble(greenThresholdBox, config.greenThreshold);
        config.colorGreen = safe(colorGreenBox.getValue());
        config.colorYellow = safe(colorYellowBox.getValue());
        config.colorGold = safe(colorGoldBox.getValue());
        config.colorRed = safe(colorRedBox.getValue());
        config.colorDarkRed = safe(colorDarkRedBox.getValue());
        config.save();
        TpsEstimator.onConfigChanged();
        if (this.minecraft != null) {
            this.minecraft.setScreen(parent);
        }
    }

    private void addToggleButton(int x, int y, int width, String label, BooleanSupplier current, ToggleUpdater updater) {
        Button button = Button.builder(toggleLabel(label, current.getAsBoolean()), clicked -> {
            boolean next = !current.getAsBoolean();
            updater.apply(next);
            clicked.setMessage(toggleLabel(label, next));
        }).bounds(x, y, width, 20).build();
        this.addRenderableWidget(button);
    }

    private EditBox addNumberBox(int x, int y, int width, String label, String value, boolean integerOnly) {
        addLabel(label, x, y - 10);
        EditBox box = new EditBox(this.font, x, y, width, 20, Component.literal(label));
        box.setValue(value);
        if (integerOnly) {
            box.setFilter(text -> text.isEmpty() || text.matches("\\\\d+"));
        } else {
            box.setFilter(text -> text.isEmpty() || text.matches("[0-9.]+"));
        }
        this.addRenderableWidget(box);
        return box;
    }

    private EditBox addTextBox(int x, int y, int width, String label, String value) {
        addLabel(label, x, y - 10);
        EditBox box = new EditBox(this.font, x, y, width, 20, Component.literal(label));
        box.setValue(value);
        box.setFilter(text -> text.isEmpty() || text.matches("[a-zA-Z_]+"));
        this.addRenderableWidget(box);
        return box;
    }

    private void addLabel(String text, int x, int y) {
        labels.add(new Label(Component.literal(text), x, y));
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private static String trim(double value) {
        return String.format(java.util.Locale.ROOT, "%.3f", value);
    }

    private static int parseInt(EditBox box, int fallback) {
        try {
            return Integer.parseInt(box.getValue());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static double parseDouble(EditBox box, double fallback) {
        try {
            return Double.parseDouble(box.getValue());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static Component toggleLabel(String label, boolean value) {
        return Component.literal(label + ": " + (value ? "On" : "Off"));
    }

    private record Label(Component text, int x, int y) {
    }

    private interface ToggleUpdater {
        void apply(boolean value);
    }

    private interface BooleanSupplier {
        boolean getAsBoolean();
    }
}
