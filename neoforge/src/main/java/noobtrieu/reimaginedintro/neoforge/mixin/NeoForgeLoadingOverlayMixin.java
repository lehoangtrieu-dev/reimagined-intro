package noobtrieu.reimaginedintro.neoforge.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.neoforged.fml.earlydisplay.DisplayWindow;
import net.neoforged.fml.loading.progress.ProgressMeter;
import net.neoforged.neoforge.client.loading.NeoForgeLoadingOverlay;
import noobtrieu.reimaginedintro.client.IntroManager;
import noobtrieu.reimaginedintro.client.IntroScreen;
import noobtrieu.reimaginedintro.client.config.ModConfig;
import noobtrieu.reimaginedintro.client.pack.IntroPackManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;
import java.util.function.Consumer;

@SuppressWarnings("UnstableApiUsage")
@Mixin(NeoForgeLoadingOverlay.class)
public abstract class NeoForgeLoadingOverlayMixin extends LoadingOverlay {
    private static final long INTRO_HANDOFF_FADE_MS = 250L;

    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private DisplayWindow displayWindow;
    @Shadow @Final private ProgressMeter progressMeter;
    @Shadow private float currentProgress;
    @Unique private long reimaginedIntro$handoffStartMs = -1L;

    protected NeoForgeLoadingOverlayMixin(Minecraft mc, ReloadInstance reloader, Consumer<Optional<Throwable>> errorConsumer, boolean fadeIn) {
        super(mc, reloader, errorConsumer, fadeIn);
    }

    @Unique
    private boolean reimaginedIntro$isHandingOffToIntro() {
        return this.fadeOutStart > -1L
            && this.minecraft.screen instanceof IntroScreen
            && ModConfig.get().enableIntro
            && IntroPackManager.getActivePack().hasIntro();
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void handOffToIntroWhenFaded(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (!this.reimaginedIntro$isHandingOffToIntro()) {
            return;
        }
        long now = Util.getMillis();
        if (this.reimaginedIntro$handoffStartMs == -1L) {
            this.reimaginedIntro$handoffStartMs = now;
        }
        long elapsed = now - this.reimaginedIntro$handoffStartMs;
        if (elapsed >= INTRO_HANDOFF_FADE_MS) {
            this.progressMeter.complete();
            Minecraft.getInstance().schedule(() -> {
                Minecraft.getInstance().getTextureManager().release(NeoForgeLoadingOverlay.LOADING_OVERLAY_TEXTURE_ID);
                this.displayWindow.close();
            });
            this.minecraft.setOverlay(null);
            IntroManager.startIntro();
            Screen current = this.minecraft.screen;
            if (current != null) {
                current.renderWithTooltipAndSubtitles(graphics, mouseX, mouseY, partialTick);
            }
            ci.cancel();
            return;
        }

        // Compress NeoForge's 1000ms..2000ms fade-out into 0..INTRO_HANDOFF_FADE_MS so the early display
        // dissolves smoothly into the splash background right before intro playback starts.
        float t = Mth.clamp((float) elapsed / (float) INTRO_HANDOFF_FADE_MS, 0.0F, 1.0F);
        this.currentProgress = 1.0F;
        this.fadeOutStart = now - 1000L - (long) (t * 950.0F);
    }
}
