package dev.raizor.displaytracker.client.gui;

import dev.raizor.displaytracker.client.config.ModConfig;
import dev.raizor.displaytracker.client.config.ModLanguage;
import dev.raizor.displaytracker.client.i18n.Localization;
import dev.raizor.displaytracker.client.recording.RecordingManager;
import dev.raizor.displaytracker.client.update.VersionChecker;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public final class DisplayTrackerConfigScreen extends Screen {
    private static final int FIELD_WIDTH = 180;
    private static final int BUTTON_WIDTH = 100;
    private static final int COMPACT_HEIGHT_LIMIT = 300;

    private final Screen parent;
    private String draftDir;
    private String draftRadius;
    private ModLanguage draftLang;
    private boolean draftDedupe;
    private boolean draftCamera;
    private boolean draftCheckUpdates;
    private String error = "";

    private TextFieldWidget dirField;
    private TextFieldWidget radiusField;
    private ButtonWidget dedupeButton;
    private ButtonWidget cameraButton;
    private ButtonWidget checkUpdatesButton;

    public DisplayTrackerConfigScreen(Screen parent) {
        this(parent, null, null, null, null, null, null);
    }

    private DisplayTrackerConfigScreen(Screen parent, String draftDir, String draftRadius,
                                       ModLanguage draftLang, Boolean draftDedupe, Boolean draftCamera,
                                       Boolean draftCheckUpdates) {
        super(Localization.text(draftLang != null ? draftLang : ModConfig.get().getLanguage(), "config.title"));
        ModConfig cfg = ModConfig.get();
        this.parent = parent;
        this.draftDir = draftDir != null ? draftDir : cfg.outputDirectory;
        this.draftRadius = draftRadius != null ? draftRadius : String.valueOf(cfg.getDefaultRadius());
        this.draftLang = draftLang != null ? draftLang : cfg.getLanguage();
        this.draftDedupe = draftDedupe != null ? draftDedupe : cfg.dedupeByDefault;
        this.draftCamera = draftCamera != null ? draftCamera : cfg.includeCamera;
        this.draftCheckUpdates = draftCheckUpdates != null ? draftCheckUpdates : cfg.checkForUpdates;
    }

    private boolean compactLayout() {
        return this.height < COMPACT_HEIGHT_LIMIT;
    }

    private int centerX() {
        return this.width / 2;
    }

    private int labelX() {
        return centerX() - 190;
    }

    private int fieldX() {
        return centerX() + 10;
    }

    private int rowY(int index) {
        int first = compactLayout() ? 34 : 46;
        if (index == 0) return first;
        int step = compactLayout() ? 26 : 32;
        return first + 32 + (index - 1) * step;
    }

    private int buttonY() {
        return Math.max(this.height - 34, rowY(6) + 4);
    }

    private int errorY() {
        return this.height - 10;
    }

    @Override
    protected void init() {
        this.dirField = new TextFieldWidget(this.textRenderer, fieldX(), rowY(0), FIELD_WIDTH, 20,
                Localization.text(draftLang, "config.output_dir"));
        this.dirField.setMaxLength(260);
        this.dirField.setText(draftDir);
        this.dirField.setPlaceholder(Text.literal(ModConfig.DEFAULT_OUTPUT_DIRECTORY));
        this.addDrawableChild(this.dirField);

        ButtonWidget languageButton = ButtonWidget.builder(languageText(),
                button -> {
                    applyFieldsToDraft();
                    draftLang = draftLang.next();
                    rebuild();
                }).dimensions(fieldX(), rowY(1), FIELD_WIDTH, 20).build();
        this.addDrawableChild(languageButton);

        this.radiusField = new TextFieldWidget(this.textRenderer, fieldX(), rowY(2), FIELD_WIDTH, 20,
                Localization.text(draftLang, "config.default_radius"));
        this.radiusField.setMaxLength(12);
        this.radiusField.setText(draftRadius);
        this.addDrawableChild(this.radiusField);

        this.dedupeButton = ButtonWidget.builder(toggleText("config.dedupe", draftDedupe),
                button -> {
                    draftDedupe = !draftDedupe;
                    button.setMessage(toggleText("config.dedupe", draftDedupe));
                }).dimensions(fieldX(), rowY(3), FIELD_WIDTH, 20).build();
        this.addDrawableChild(this.dedupeButton);

        this.cameraButton = ButtonWidget.builder(toggleText("config.include_camera", draftCamera),
                button -> {
                    draftCamera = !draftCamera;
                    button.setMessage(toggleText("config.include_camera", draftCamera));
                }).dimensions(fieldX(), rowY(4), FIELD_WIDTH, 20).build();
        this.addDrawableChild(this.cameraButton);

        this.checkUpdatesButton = ButtonWidget.builder(toggleText("config.check_updates", draftCheckUpdates),
                button -> {
                    draftCheckUpdates = !draftCheckUpdates;
                    button.setMessage(toggleText("config.check_updates", draftCheckUpdates));
                }).dimensions(fieldX(), rowY(5), FIELD_WIDTH, 20).build();
        this.addDrawableChild(this.checkUpdatesButton);

        int totalButtonsWidth = BUTTON_WIDTH * 3 + 16;
        int startX = centerX() - totalButtonsWidth / 2;
        this.addDrawableChild(ButtonWidget.builder(Localization.text(draftLang, "config.save"),
                button -> saveAndClose()).dimensions(startX, buttonY(), BUTTON_WIDTH, 20).build());
        this.addDrawableChild(ButtonWidget.builder(Localization.text(draftLang, "config.cancel"),
                button -> close()).dimensions(startX + BUTTON_WIDTH + 8, buttonY(), BUTTON_WIDTH, 20).build());
        this.addDrawableChild(ButtonWidget.builder(Localization.text(draftLang, "config.reset"),
                button -> resetDraft()).dimensions(startX + (BUTTON_WIDTH + 8) * 2, buttonY(), BUTTON_WIDTH, 20).build());
    }

    private Text languageText() {
        return Text.literal(Localization.tr(draftLang, "config.language") + ": " + draftLang.displayName);
    }

    private Text toggleText(String key, boolean value) {
        return Text.literal(Localization.tr(draftLang, key) + ": "
                + Localization.tr(draftLang, value ? "config.on" : "config.off"));
    }

    private void applyFieldsToDraft() {
        if (this.dirField != null) this.draftDir = this.dirField.getText();
        if (this.radiusField != null) this.draftRadius = this.radiusField.getText();
    }

    private void rebuild() {
        applyFieldsToDraft();
        if (this.client != null) {
            this.client.setScreen(new DisplayTrackerConfigScreen(parent, draftDir, draftRadius,
                    draftLang, draftDedupe, draftCamera, draftCheckUpdates));
        }
    }

    private void resetDraft() {
        draftDir = ModConfig.DEFAULT_OUTPUT_DIRECTORY;
        draftRadius = String.valueOf(ModConfig.DEFAULT_RADIUS);
        draftLang = ModLanguage.EN;
        draftDedupe = true;
        draftCamera = true;
        draftCheckUpdates = true;
        if (this.client != null) {
            this.client.setScreen(new DisplayTrackerConfigScreen(parent, draftDir, draftRadius,
                    draftLang, draftDedupe, draftCamera, draftCheckUpdates));
        }
    }

    private void saveAndClose() {
        applyFieldsToDraft();
        String dir = draftDir == null ? "" : draftDir.trim();
        if (dir.isEmpty()) {
            error = Localization.tr(draftLang, "config.invalid_dir");
            return;
        }
        double radius;
        try {
            radius = Double.parseDouble(draftRadius.trim().replace(',', '.'));
        } catch (Exception e) {
            error = Localization.tr(draftLang, "config.invalid_radius");
            return;
        }
        if (!Double.isFinite(radius) || radius < 0.5 || radius > 256.0) {
            error = Localization.tr(draftLang, "config.invalid_radius");
            return;
        }

        ModConfig cfg = ModConfig.get();
        cfg.outputDirectory = dir;
        cfg.language = draftLang.code;
        cfg.defaultRadius = radius;
        cfg.dedupeByDefault = draftDedupe;
        cfg.includeCamera = draftCamera;
        cfg.checkForUpdates = draftCheckUpdates;
        if (!ModConfig.save()) {
            error = Localization.tr(draftLang, "config.save_failed");
            return;
        }
        RecordingManager.setDedupe(cfg.dedupeByDefault);
        VersionChecker.checkAsyncIfEnabled();
        close();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        super.render(context, mouseX, mouseY, delta);

        context.drawCenteredTextWithShadow(this.textRenderer, this.title, centerX(), 18, 0xFFFFFF);

        context.drawTextWithShadow(this.textRenderer,
                Localization.text(draftLang, "config.output_dir"), labelX(), rowY(0) + 6, 0xE0E0E0);
        context.drawTextWithShadow(this.textRenderer,
                Localization.text(draftLang, "config.output_dir.hint"), fieldX(), rowY(0) + 21, 0x909090);

        context.drawTextWithShadow(this.textRenderer,
                Localization.text(draftLang, "config.language"), labelX(), rowY(1) + 6, 0xE0E0E0);
        context.drawTextWithShadow(this.textRenderer,
                Localization.text(draftLang, "config.default_radius"), labelX(), rowY(2) + 6, 0xE0E0E0);
        context.drawTextWithShadow(this.textRenderer,
                Localization.text(draftLang, "config.dedupe"), labelX(), rowY(3) + 6, 0xE0E0E0);
        context.drawTextWithShadow(this.textRenderer,
                Localization.text(draftLang, "config.include_camera"), labelX(), rowY(4) + 6, 0xE0E0E0);
        context.drawTextWithShadow(this.textRenderer,
                Localization.text(draftLang, "config.check_updates"), labelX(), rowY(5) + 6, 0xE0E0E0);

        if (!error.isEmpty()) {
            context.drawCenteredTextWithShadow(this.textRenderer, Text.literal(error), centerX(), errorY(), 0xFF5555);
        }
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(this.parent);
        }
    }
}
