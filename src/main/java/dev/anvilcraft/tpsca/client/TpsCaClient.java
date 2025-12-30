package dev.anvilcraft.tpsca.client;

import dev.anvilcraft.tpsca.TpsCa;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

@SuppressWarnings("null")
public final class TpsCaClient {
    public static final String CATEGORY = "key.categories.tpsca";
    public static final KeyMapping TOGGLE_KEY = new KeyMapping(
        "key.tpsca.toggle",
        GLFW.GLFW_KEY_F7,
        CATEGORY
    );
    public static final KeyMapping CONFIG_KEY = new KeyMapping(
        "key.tpsca.config",
        GLFW.GLFW_KEY_F8,
        CATEGORY
    );

    private TpsCaClient() {
    }

    @SuppressWarnings("removal")
    @EventBusSubscriber(modid = TpsCa.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class ModEvents {
        @SubscribeEvent
        public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
            event.register(TOGGLE_KEY);
            event.register(CONFIG_KEY);
        }
    }
}
