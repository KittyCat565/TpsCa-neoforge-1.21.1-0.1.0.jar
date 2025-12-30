package dev.anvilcraft.tpsca.mixin;

import dev.anvilcraft.tpsca.client.TpsEstimator;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class ClientGamePacketListenerMixin {
    @Inject(method = {"handleSetTime", "handleTimeUpdate"}, at = @At("HEAD"))
    private void tpsca$onTimeUpdate(ClientboundSetTimePacket packet, CallbackInfo ci) {
        TpsEstimator.onTimeUpdate(packet.getGameTime());
    }
}
