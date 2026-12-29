package noobtrieu.reimaginedintro.forge;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;
import noobtrieu.reimaginedintro.ReimaginedIntro;
import noobtrieu.reimaginedintro.client.pack.gui.IntroPackSelectionScreen;

@Mod(ForgeReimaginedIntro.MOD_ID)
public class ForgeReimaginedIntro {
    public static final String MOD_ID = "reimagined_intro";

    public ForgeReimaginedIntro() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        modEventBus.addListener(this::register);

        if (FMLEnvironment.dist == Dist.CLIENT) {
            ForgeClientKeybinds.init(modEventBus);
            ModLoadingContext.get().registerExtensionPoint(
                ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory(
                    (client, parentScreen) -> IntroPackSelectionScreen.marketplace(parentScreen)
                )
            );
            ReimaginedIntro.init();
        }
    }

    private void register(RegisterEvent event) {
        event.register(ForgeRegistries.Keys.SOUND_EVENTS, helper -> {
            helper.register(ReimaginedIntro.INTRO_SOUND_ID, ReimaginedIntro.INTRO_SOUND_EVENT);
            ReimaginedIntro.LOGGER.info("[ReimaginedIntro] Registered sound events (Forge).");
        });
    }
}
