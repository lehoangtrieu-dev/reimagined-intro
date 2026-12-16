package noobtrieu.reimaginedintro.fabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import noobtrieu.reimaginedintro.ReimaginedIntro;

public class FabricReimaginedIntro implements ModInitializer {
    @Override
    public void onInitialize() {
        // Without Fabric API the registry is already frozen. Client playback uses the sound ID directly.
        if (!FabricLoader.getInstance().isModLoaded("fabric-registry-sync-v0")) return;
        Registry.register(BuiltInRegistries.SOUND_EVENT, ReimaginedIntro.INTRO_SOUND_ID, ReimaginedIntro.INTRO_SOUND_EVENT);
        ReimaginedIntro.LOGGER.info("[ReimaginedIntro] Registered sound events (Fabric).");
    }
}
