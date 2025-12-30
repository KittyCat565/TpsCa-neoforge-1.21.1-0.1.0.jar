package dev.anvilcraft.tpsca.mixin;

import dev.anvilcraft.tpsca.config.TpscaConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerTabOverlay.class)
final class PlayerTabOverlayPingMixin {
    @Unique
    private int tpsca$pingTextWidth;

    @Inject(method = "renderPingIcon", at = @At("HEAD"))
    private void tpsca$beforeRenderPingIcon(GuiGraphics graphics, int width, int x, int y, PlayerInfo info, CallbackInfo ci) {
        if (!TpscaConfig.get().showTabPingNumbers) {
            tpsca$pingTextWidth = 0;
            return;
        }
        String text = pingText(info);
        int textWidth = Minecraft.getInstance().font.width(text);
        tpsca$pingTextWidth = textWidth;
    }

    @Inject(method = "renderPingIcon", at = @At("TAIL"))
    private void tpsca$renderPingNumber(GuiGraphics graphics, int width, int x, int y, PlayerInfo info, CallbackInfo ci) {
        if (!TpscaConfig.get().showTabPingNumbers) {
            return;
        }
        String text = pingText(info);
        Font font = Minecraft.getInstance().font;
        int textWidth = tpsca$pingTextWidth > 0 ? tpsca$pingTextWidth : font.width(text);
        int iconX = x + width - 11;
        int drawX = iconX + 12;
        int drawY = y;
        graphics.drawString(font, text, drawX, drawY, 0xA0A0A0, true);
    }

    @Unique
    private static String pingText(PlayerInfo info) {
        int ping = info.getLatency();
        return ping < 0 ? "?" : ping + "ms";
    }
}
