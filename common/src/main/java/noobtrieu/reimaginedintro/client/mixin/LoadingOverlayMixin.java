package noobtrieu.reimaginedintro.client.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import noobtrieu.reimaginedintro.client.IntroManager;
import noobtrieu.reimaginedintro.client.IntroScreen;
import noobtrieu.reimaginedintro.client.SplashHandoffLogic;
import noobtrieu.reimaginedintro.client.config.ModConfig;
import noobtrieu.reimaginedintro.client.pack.IntroPackManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LoadingOverlay.class)
public abstract class LoadingOverlayMixin {
    private static final long INTRO_BAR_FADE_MS = 250L;

    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private boolean fadeIn;
    @Shadow private long fadeOutStart;
    @Shadow private float currentProgress;
    @Unique private long reimaginedIntro$handoffStartMs = -1L;

    private static boolean shouldSuppressMojangLogo() {
        return ModConfig.get().enableIntro && IntroPackManager.getActivePack().hasIntro();
    }

    @Unique
    private boolean reimaginedIntro$isSplashIntroScreen() {
        return this.minecraft.screen instanceof IntroScreen introScreen && introScreen.isFromSplash();
    }

    @Unique
    private boolean reimaginedIntro$isStartupIntroOverlay() {
        return SplashHandoffLogic.shouldCustomizeStartupSplash(
            this.fadeIn,
            IntroManager.hasPlayed(),
            this.reimaginedIntro$isSplashIntroScreen(),
            shouldSuppressMojangLogo()
        );
    }

    @Unique
    private boolean reimaginedIntro$isHandingOffToIntro() {
        return SplashHandoffLogic.isHandingOffToIntro(
            this.fadeIn,
            this.fadeOutStart,
            this.reimaginedIntro$isSplashIntroScreen(),
            shouldSuppressMojangLogo()
        );
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void handOffToIntroWhenBarFaded(GuiGraphics graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
        boolean overlayStillActive = ((MinecraftAccessor) this.minecraft).reimaginedIntro$getOverlay() == (Object) this;
        if (overlayStillActive && this.minecraft.screen instanceof IntroScreen intro) {
            intro.onLoadingOverlay();
        }
        if (!this.reimaginedIntro$isHandingOffToIntro()) {
            return;
        }
        if (!overlayStillActive) {
            Screen current = this.minecraft.screen;
            if (current != null) {
                current.renderWithTooltip(graphics, mouseX, mouseY, a);
            }
            ci.cancel();
            return;
        }
        long now = Util.getMillis();
        if (this.reimaginedIntro$handoffStartMs == -1L) {
            this.reimaginedIntro$handoffStartMs = now;
        }
        if (now - this.reimaginedIntro$handoffStartMs >= INTRO_BAR_FADE_MS) {
            this.minecraft.setOverlay(null);
            Screen current = this.minecraft.screen;
            if (current != null) {
                current.renderWithTooltip(graphics, mouseX, mouseY, a);
            }
            ci.cancel();
        }
    }

    @WrapWithCondition(
        method = "render",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIIFFIIII)V"
        )
    )
    private boolean shouldRenderMojangLogo(
        GuiGraphics instance,
        ResourceLocation texture,
        int x,
        int y,
        int width,
        int height,
        float uOffset,
        float vOffset,
        int uWidth,
        int vHeight,
        int textureWidth,
        int textureHeight
    ) {
        // Suppress Mojang logo only on the initial startup splash when custom intro is enabled and pack has intro
        return !this.reimaginedIntro$isStartupIntroOverlay();
    }

    @WrapOperation(
        method = "render",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/LoadingOverlay;drawProgressBar(Lnet/minecraft/client/gui/GuiGraphics;IIIIF)V"
        )
    )
    private void centerProgressBarWhenLogoHidden(
        LoadingOverlay instance,
        GuiGraphics graphics,
        int x0,
        int y0,
        int x1,
        int y1,
        float fade,
        Operation<Void> original
    ) {
        if (this.reimaginedIntro$isHandingOffToIntro()) {
            long start = this.reimaginedIntro$handoffStartMs > -1L ? this.reimaginedIntro$handoffStartMs : Util.getMillis();
            float t = Mth.clamp((float) (Util.getMillis() - start) / (float) INTRO_BAR_FADE_MS, 0.0F, 1.0F);
            // Smoothly finish filling the bar and fade it out cleanly over INTRO_BAR_FADE_MS
            this.currentProgress = Math.max(this.currentProgress, Mth.clamp(t * 2.5F, 0.0F, 1.0F));
            fade = (1.0F - t) * (1.0F - t);
        }
        if (this.reimaginedIntro$isStartupIntroOverlay()) {
            int barHeight = y1 - y0;
            int centerY = graphics.guiHeight() / 2;
            y0 = centerY - barHeight / 2;
            y1 = y0 + barHeight;
        }
        original.call(instance, graphics, x0, y0, x1, y1, fade);
    }
}
