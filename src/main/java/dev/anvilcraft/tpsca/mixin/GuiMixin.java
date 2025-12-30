package dev.anvilcraft.tpsca.mixin;

import dev.anvilcraft.tpsca.client.TpsEstimator;
import dev.anvilcraft.tpsca.config.TpscaConfig;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
abstract class GuiMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    @Final
    private PlayerTabOverlay tabList;

    @Unique
    private Component tpsca$previousFooter;

    @Unique
    private boolean tpsca$footerChanged;

    @Inject(method = "renderTabList", at = @At("HEAD"))
    @SuppressWarnings("null")
    private void tpsca$beforeRenderTabList(GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        if (this.minecraft.player == null) return;
        if (!TpscaConfig.get().enabled) return;
        Component baseFooter = ((PlayerTabOverlayAccessor) this.tabList).tpsca$getFooter();
        this.tpsca$previousFooter = baseFooter;
        Component tpsFooter = TpsEstimator.getFooterComponent();
        Component combined = baseFooter == null ? tpsFooter : baseFooter.copy().append("\n").append(tpsFooter);
        ((PlayerTabOverlayAccessor) this.tabList).tpsca$setFooter(combined);
        this.tpsca$footerChanged = true;
    }

    @Inject(method = "renderTabList", at = @At("RETURN"))
    private void tpsca$afterRenderTabList(GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        if (!this.tpsca$footerChanged) return;
        ((PlayerTabOverlayAccessor) this.tabList).tpsca$setFooter(this.tpsca$previousFooter);
        this.tpsca$previousFooter = null;
        this.tpsca$footerChanged = false;
    }
}
