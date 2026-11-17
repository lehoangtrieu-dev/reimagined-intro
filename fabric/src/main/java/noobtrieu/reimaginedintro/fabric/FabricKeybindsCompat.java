package noobtrieu.reimaginedintro.fabric;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import noobtrieu.reimaginedintro.ReimaginedIntro;
import noobtrieu.reimaginedintro.client.ModKeybinds;

public final class FabricKeybindsCompat {
    private FabricKeybindsCompat() {
    }

    public static void register() {
        KeyMapping.Category.register(ModKeybinds.CATEGORY.id());
        ModKeybinds.registerAll(KeyBindingHelper::registerKeyBinding);
        ReimaginedIntro.LOGGER.info("[ReimaginedIntro] Registered key mappings (Fabric).");
    }
}
