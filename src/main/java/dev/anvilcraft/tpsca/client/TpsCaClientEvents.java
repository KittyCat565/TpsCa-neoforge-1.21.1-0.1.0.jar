package dev.anvilcraft.tpsca.client;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.anvilcraft.tpsca.TpsCa;
import dev.anvilcraft.tpsca.config.TpscaConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

@SuppressWarnings("null")
@EventBusSubscriber(modid = TpsCa.MODID, value = Dist.CLIENT)
public final class TpsCaClientEvents {
    private TpsCaClientEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (TpsCaClient.TOGGLE_KEY.consumeClick()) {
            toggleEnabled();
        }
        if (TpsCaClient.CONFIG_KEY.consumeClick()) {
            openConfigScreen();
        }
    }

    @SubscribeEvent
    public static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("tpsca")
            .then(Commands.literal("toggle").executes(ctx -> {
                toggleEnabled();
                return 1;
            }))
            .then(Commands.literal("on").executes(ctx -> {
                setEnabled(true);
                return 1;
            }))
            .then(Commands.literal("off").executes(ctx -> {
                setEnabled(false);
                return 1;
            }))
            .then(Commands.literal("ping")
                .then(Commands.literal("on").executes(ctx -> {
                    setFlag("Ping", true, config -> config.showPing = true);
                    return 1;
                }))
                .then(Commands.literal("off").executes(ctx -> {
                    setFlag("Ping", false, config -> config.showPing = false);
                    return 1;
                })))
            .then(Commands.literal("loss")
                .then(Commands.literal("on").executes(ctx -> {
                    setFlag("Loss", true, config -> config.showLoss = true);
                    return 1;
                }))
                .then(Commands.literal("off").executes(ctx -> {
                    setFlag("Loss", false, config -> config.showLoss = false);
                    return 1;
                })))
            .then(Commands.literal("tabping")
                .then(Commands.literal("on").executes(ctx -> {
                    setFlag("Tab Ping", true, config -> config.showTabPingNumbers = true);
                    return 1;
                }))
                .then(Commands.literal("off").executes(ctx -> {
                    setFlag("Tab Ping", false, config -> config.showTabPingNumbers = false);
                    return 1;
                })))
            .then(Commands.literal("config").executes(ctx -> {
                openConfigScreen();
                return 1;
            }))
            .then(Commands.literal("reload").executes(ctx -> {
                TpscaConfig.reload();
                TpsEstimator.onConfigChanged();
                notifyClient("TpsCa: config reloaded");
                return 1;
            }));

        event.getDispatcher().register(root);
    }

    @SubscribeEvent
    public static void onClientLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        TpsEstimator.reset();
    }

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        TpsEstimator.reset();
    }

    private static void toggleEnabled() {
        TpscaConfig config = TpscaConfig.get();
        config.enabled = !config.enabled;
        config.save();
        TpsEstimator.onConfigChanged();
        notifyClient("TpsCa: " + (config.enabled ? "enabled" : "disabled"));
    }

    private static void setEnabled(boolean enabled) {
        TpscaConfig config = TpscaConfig.get();
        config.enabled = enabled;
        config.save();
        TpsEstimator.onConfigChanged();
        notifyClient("TpsCa: " + (enabled ? "enabled" : "disabled"));
    }

    private static void setFlag(String name, boolean enabled, ConfigUpdater updater) {
        TpscaConfig config = TpscaConfig.get();
        updater.apply(config);
        config.save();
        TpsEstimator.onConfigChanged();
        notifyClient("TpsCa: " + name + " " + (enabled ? "on" : "off"));
    }

    private static void openConfigScreen() {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.setScreen(new TpscaConfigScreen(minecraft.screen));
    }

    private static void notifyClient(String message) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            minecraft.player.displayClientMessage(Component.literal(message), false);
        }
    }

    private interface ConfigUpdater {
        void apply(TpscaConfig config);
    }
}
