package noobtrieu.reimaginedintro.client.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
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
    @Unique private boolean reimaginedIntro$overlayRendered = false;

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

    @Inject(method = "tick", at = @At("TAIL"))
    private void handOffToIntroInTick(CallbackInfo ci) {
        boolean handingOff = this.reimaginedIntro$isHandingOffToIntro();
        boolean overlayStillActive = ((MinecraftAccessor) this.minecraft).reimaginedIntro$getOverlay() == (Object) this;
        long now = Util.getMillis();
        SplashHandoffLogic.OverlayUpdateAction action = SplashHandoffLogic.evaluateOverlayUpdate(
            handingOff,
            overlayStillActive,
            this.reimaginedIntro$overlayRendered,
            this.reimaginedIntro$handoffStartMs,
            now,
            INTRO_BAR_FADE_MS
        );
        switch (action) {
            case NO_OP -> {}
            case WAIT_AND_FADE -> {
                if (this.reimaginedIntro$handoffStartMs == -1L) {
                    this.reimaginedIntro$handoffStartMs = now;
                }
            }
            case START_INTRO_ONLY -> IntroManager.startIntro();
            case CLEAR_OVERLAY_AND_START_INTRO -> {
                this.minecraft.setOverlay(null);
                IntroManager.startIntro();
            }
        }
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void handOffToIntroWhenBarFaded(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
        this.reimaginedIntro$overlayRendered = true;
        boolean handingOff = this.reimaginedIntro$isHandingOffToIntro();
        boolean overlayStillActive = ((MinecraftAccessor) this.minecraft).reimaginedIntro$getOverlay() == (Object) this;
        long now = Util.getMillis();
        SplashHandoffLogic.OverlayRenderAction action = SplashHandoffLogic.evaluateOverlayRender(
            handingOff,
            overlayStillActive,
            this.reimaginedIntro$handoffStartMs,
            now,
            INTRO_BAR_FADE_MS
        );
        switch (action) {
            case NO_OP -> {}
            case WAIT_AND_FADE -> {
                if (this.reimaginedIntro$handoffStartMs == -1L) {
                    this.reimaginedIntro$handoffStartMs = now;
                }
            }
            case HAND_OFF_RENDER_SCREEN -> {
                IntroManager.startIntro();
                Screen current = this.minecraft.screen;
                if (current != null) {
                    current.extractRenderStateWithTooltipAndSubtitles(graphics, mouseX, mouseY, a);
                }
                ci.cancel();
            }
            case CLEAR_AND_HAND_OFF_RENDER_SCREEN -> {
                this.minecraft.setOverlay(null);
                IntroManager.startIntro();
                Screen current = this.minecraft.screen;
                if (current != null) {
                    current.extractRenderStateWithTooltipAndSubtitles(graphics, mouseX, mouseY, a);
                }
                ci.cancel();
            }
        }
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void startIntroIfOverlayClearedDuringRender(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
        if (this.reimaginedIntro$isHandingOffToIntro()
            && ((MinecraftAccessor) this.minecraft).reimaginedIntro$getOverlay() != (Object) this) {
            IntroManager.startIntro();
        }
    }

    @WrapWithCondition(
        method = "extractRenderState",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIIIII)V"
        )
    )
    private boolean shouldRenderMojangLogo(
        GuiGraphicsExtractor instance,
        RenderPipeline pipeline,
        Identifier texture,
        int x0,
        int y0,
        float u0,
        float v0,
        int width,
        int height,
        int uWidth,
        int vHeight,
        int textureWidth,
        int textureHeight,
        int tintColor
    ) {
        // Suppress Mojang logo only on the initial startup splash when custom intro is enabled and pack has intro
        return !this.reimaginedIntro$isStartupIntroOverlay();
    }

    @WrapOperation(
        method = "extractRenderState",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/LoadingOverlay;extractProgressBar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIIF)V"
        )
    )
    private void centerProgressBarWhenLogoHidden(
        LoadingOverlay instance,
        GuiGraphicsExtractor graphics,
        int x0,
        int y0,
        int x1,
        int y1,
        float fade,
        Operation<Void> original
    ) {
        if (this.reimaginedIntro$isHandingOffToIntro()) {
            long start = this.reimaginedIntro$handoffStartMs > -1L ? this.reimaginedIntro$handoffStartMs : Util.getMillis();
            float t = Math.clamp((float) (Util.getMillis() - start) / (float) INTRO_BAR_FADE_MS, 0.0F, 1.0F);
            // Smoothly finish filling the bar and fade it out cleanly over INTRO_BAR_FADE_MS
            this.currentProgress = Math.max(this.currentProgress, Math.clamp(t * 2.5F, 0.0F, 1.0F));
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
