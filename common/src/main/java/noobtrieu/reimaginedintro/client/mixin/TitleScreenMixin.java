package noobtrieu.reimaginedintro.client.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.components.SplashRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.PanoramaRenderer;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import noobtrieu.reimaginedintro.client.FrameStreamer;
import noobtrieu.reimaginedintro.client.IntroManager;
import noobtrieu.reimaginedintro.client.IntroScreen;
import noobtrieu.reimaginedintro.client.PanoramaOverlayManager;
import noobtrieu.reimaginedintro.client.config.ModConfig;
import noobtrieu.reimaginedintro.client.pack.IntroPack;
import noobtrieu.reimaginedintro.client.pack.IntroPackManager;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = TitleScreen.class, priority = 2000)
public abstract class TitleScreenMixin extends Screen {
    @Shadow private boolean fading;
    @Shadow private long fadeInStart;
    @Unique private boolean reimaginedIntro$fadeChecked;
    @Unique private boolean reimaginedIntro$fadeFromIntroActive;

    protected TitleScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("HEAD"), cancellable = true)
    private void openIntroOnFirstLaunch(CallbackInfo ci) {
        if (!IntroManager.hasPlayed()) {
            IntroManager.setHasPlayed(true);
            if (ModConfig.get().enableIntro && IntroPackManager.getActivePack().hasIntro()) {
                Minecraft.getInstance().setScreen(IntroScreen.fromSplash());
                ci.cancel();
            }
        }
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void removeCopyrightAndFancyMenuWidgets(CallbackInfo ci) {
        if (ModConfig.get().enableTitleScreenLoop && IntroPackManager.getActivePack().hasLoop()) {
            for (net.minecraft.client.gui.components.events.GuiEventListener listener : new java.util.ArrayList<>(this.children())) {
                if (isSuppressedWidget(listener)) {
                    this.removeWidget(listener);
                    if (listener instanceof net.minecraft.client.gui.components.AbstractWidget widget) {
                        widget.visible = false;
                    }
                }
            }
        }
    }

    private static boolean isSuppressedWidget(Object listener) {
        if (listener instanceof net.minecraft.client.gui.components.PlainTextButton) {
            return true;
        }
        try {
            Object id = listener.getClass().getMethod("getWidgetIdentifierFancyMenu").invoke(listener);
            return id instanceof String s && s.startsWith("minecraft_");
        } catch (Throwable ignored) {
            return false;
        }
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void eliminateFadeInDelay(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (this.fading && this.fadeInStart == 0L) {
            // Vanilla TitleScreen hardcodes a 1000ms dead zone where alpha is clamped to 0.0.
            // By pre-advancing fadeInStart by 1000ms, alpha immediately begins rising from 0.0 on frame 1,
            // producing a smooth 1-second fade-in with zero dead delay!
            this.fadeInStart = Util.getMillis() - 1000L;
        }
    }

    @WrapWithCondition(
        method = "render",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/LogoRenderer;renderLogo(Lnet/minecraft/client/gui/GuiGraphics;IFI)V"),
        require = 0
    )
    private boolean shouldRenderLogoFour(LogoRenderer instance, GuiGraphics guiGraphics, int width, float alpha, int height) {
        return !(ModConfig.get().enableTitleScreenLoop && IntroPackManager.getActivePack().hasLoop());
    }

    @WrapWithCondition(
        method = "render",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/LogoRenderer;renderLogo(Lnet/minecraft/client/gui/GuiGraphics;IF)V"),
        require = 0
    )
    private boolean shouldRenderLogoThree(LogoRenderer instance, GuiGraphics guiGraphics, int width, float alpha) {
        return !(ModConfig.get().enableTitleScreenLoop && IntroPackManager.getActivePack().hasLoop());
    }

    @WrapWithCondition(
        method = "render",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/SplashRenderer;render(Lnet/minecraft/client/gui/GuiGraphics;ILnet/minecraft/client/gui/Font;I)V"),
        require = 0
    )
    private boolean shouldRenderSplash(SplashRenderer instance, GuiGraphics guiGraphics, int width, Font font, int alpha) {
        return !(ModConfig.get().enableTitleScreenLoop && IntroPackManager.getActivePack().hasLoop());
    }

    @WrapWithCondition(
        method = "render",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)I"),
        require = 0
    )
    private boolean shouldRenderVersionText(GuiGraphics instance, Font font, String text, int x, int y, int color) {
        return !(ModConfig.get().enableTitleScreenLoop && IntroPackManager.getActivePack().hasLoop());
    }

    @WrapWithCondition(
        method = "render",
        at = @At(value = "INVOKE", target = "Lnet/minecraftforge/internal/BrandingControl;forEachLine(ZZLjava/util/function/BiConsumer;)V", remap = false),
        require = 0
    )
    private boolean shouldRenderForgeBrandingLine(boolean includeMC, boolean reverse, java.util.function.BiConsumer<?, ?> lineConsumer) {
        return !(ModConfig.get().enableTitleScreenLoop && IntroPackManager.getActivePack().hasLoop());
    }

    @WrapWithCondition(
        method = "render",
        at = @At(value = "INVOKE", target = "Lnet/minecraftforge/internal/BrandingControl;forEachAboveCopyrightLine(Ljava/util/function/BiConsumer;)V", remap = false),
        require = 0
    )
    private boolean shouldRenderForgeBrandingAboveCopyright(java.util.function.BiConsumer<?, ?> lineConsumer) {
        return !(ModConfig.get().enableTitleScreenLoop && IntroPackManager.getActivePack().hasLoop());
    }

    @WrapWithCondition(
        method = "render",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/PanoramaRenderer;render(FF)V"),
        require = 0
    )
    private boolean shouldRenderPanorama(PanoramaRenderer instance, float deltaT, float alpha) {
        return !(ModConfig.get().enableTitleScreenLoop && IntroPackManager.getActivePack().hasLoop());
    }

    @Redirect(
        method = "render",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIIFFIIII)V"
        ),
        require = 0
    )
    private void redirectPanoramaOverlayAndIntroFade(
        GuiGraphics guiGraphics,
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
        boolean loopActive = ModConfig.get().enableTitleScreenLoop && IntroPackManager.getActivePack().hasLoop();
        if (!loopActive) {
            reimaginedIntro$blitPanoramaOverlay(guiGraphics, texture, x, y, width, height, uOffset, vOffset, uWidth, vHeight, textureWidth, textureHeight);
            reimaginedIntro$fadePanoramaFromIntroFrame(guiGraphics);
        }
    }

    @Unique
    private void reimaginedIntro$blitPanoramaOverlay(
        GuiGraphics guiGraphics,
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
        IntroPack pack = IntroPackManager.getActivePack();
        if (pack == null || !pack.hasPanoramaOverlay()) {
            guiGraphics.blit(texture, x, y, width, height, uOffset, vOffset, uWidth, vHeight, textureWidth, textureHeight);
            return;
        }

        ResourceLocation customOverlay = PanoramaOverlayManager.getOverlayTextureId();
        if (customOverlay == null) {
            guiGraphics.blit(texture, x, y, width, height, uOffset, vOffset, uWidth, vHeight, textureWidth, textureHeight);
            return;
        }

        float targetAspect = 16.0f / 9.0f;
        int tw = 16;
        int th = 128;
        AbstractTexture tex = Minecraft.getInstance().getTextureManager().getTexture(customOverlay);
        if (tex != null) {
            tex.bind();
            int w = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH);
            int h = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
            if (w == 16 && h == 128) {
                guiGraphics.blit(customOverlay, x, y, width, height, uOffset, vOffset, uWidth, vHeight, textureWidth, textureHeight);
                return;
            }
            if (w > 0 && h > 0) {
                tw = w;
                th = h;
                targetAspect = (float) tw / (float) th;
            }
        }

        float screenAspect = (float) width / (float) height;
        int renderWidth, renderHeight, renderX, renderY;

        if (screenAspect > targetAspect) {
            renderWidth = width;
            renderHeight = (int) (width / targetAspect);
            renderX = 0;
            renderY = (height - renderHeight) / 2;
        } else {
            renderHeight = height;
            renderWidth = (int) (height * targetAspect);
            renderX = (width - renderWidth) / 2;
            renderY = 0;
        }

        RenderSystem.enableBlend();
        guiGraphics.blit(
            customOverlay,
            renderX,
            renderY,
            renderWidth,
            renderHeight,
            0.0f,
            0.0f,
            tw,
            th,
            tw,
            th
        );
        RenderSystem.disableBlend();
    }

    @Unique
    private void reimaginedIntro$fadePanoramaFromIntroFrame(GuiGraphics guiGraphics) {
        if (!this.fading || !IntroPackManager.getActivePack().hasIntro()) {
            return;
        }
        if (!this.reimaginedIntro$fadeChecked) {
            this.reimaginedIntro$fadeChecked = true;
            this.reimaginedIntro$fadeFromIntroActive = IntroManager.consumeFadeFromIntro() && FrameStreamer.hasLoadedFrameTexture();
        }
        if (!this.reimaginedIntro$fadeFromIntroActive || !FrameStreamer.hasLoadedFrameTexture()) {
            this.reimaginedIntro$fadeFromIntroActive = false;
            return;
        }

        float f = (float) (Util.getMillis() - this.fadeInStart) / 1000.0F;
        float progress = Mth.clamp(f - 1.0F, 0.0F, 1.0F);
        float frameAlpha = 1.0F - progress;
        int alpha = (int) (frameAlpha * 255.0F);
        if (alpha <= 0) {
            this.reimaginedIntro$fadeFromIntroActive = false;
            return;
        }

        float screenAspect = (float) this.width / (float) this.height;
        float targetAspect = 16.0f / 9.0f;
        int renderWidth, renderHeight, x, y;

        if (screenAspect > targetAspect) {
            renderWidth = this.width;
            renderHeight = (int) (this.width / targetAspect);
            x = 0;
            y = (this.height - renderHeight) / 2;
        } else {
            renderHeight = this.height;
            renderWidth = (int) (this.height * targetAspect);
            x = (this.width - renderWidth) / 2;
            y = 0;
        }

        // Fill any letterbox / margins in black with matching fade
        guiGraphics.fill(0, 0, this.width, this.height, (alpha << 24));

        // Blit last intro frame dissolving smoothly into the panorama and menu
        RenderSystem.enableBlend();
        guiGraphics.setColor(1.0F, 1.0F, 1.0F, frameAlpha);
        guiGraphics.blit(
            FrameStreamer.getTextureId(),
            x,
            y,
            0.0F,
            0.0F,
            renderWidth,
            renderHeight,
            renderWidth,
            renderHeight
        );
        guiGraphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    @Inject(
        method = "render",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V")
    )
    private void renderCustomBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (!ModConfig.get().enableTitleScreenLoop || !IntroPackManager.getActivePack().hasLoop()) {
            return;
        }

        long elapsed = IntroManager.getMenuElapsedMs();
        FrameStreamer.update(elapsed);

        // Fill background black
        guiGraphics.fill(0, 0, this.width, this.height, 0xFF000000);

        float screenAspect = (float) this.width / (float) this.height;
        float targetAspect = 16.0f / 9.0f;
        int renderWidth, renderHeight, x, y;

        if (screenAspect > targetAspect) {
            renderWidth = this.width;
            renderHeight = (int) (this.width / targetAspect);
            x = 0;
            y = (this.height - renderHeight) / 2;
        } else {
            renderHeight = this.height;
            renderWidth = (int) (this.height * targetAspect);
            x = (this.width - renderWidth) / 2;
            y = 0;
        }

        guiGraphics.blit(
            FrameStreamer.getTextureId(),
            x,
            y,
            0.0F,
            0.0F,
            renderWidth,
            renderHeight,
            renderWidth,
            renderHeight
        );
    }
}
