package noobtrieu.reimaginedintro.forge;

import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import noobtrieu.reimaginedintro.ReimaginedIntro;
import noobtrieu.reimaginedintro.client.ModKeybinds;

public final class ForgeClientKeybinds {
    private ForgeClientKeybinds() {
    }

    public static void init(IEventBus modEventBus) {
        modEventBus.addListener(ForgeClientKeybinds::onRegisterKeyMappings);
    }

    private static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        ModKeybinds.registerAll(event::register);
        ReimaginedIntro.LOGGER.info("[ReimaginedIntro] Registered key mappings (Forge).");
    }
}
