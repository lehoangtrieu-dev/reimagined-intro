package noobtrieu.reimaginedintro.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import noobtrieu.reimaginedintro.client.config.ModConfig;
import noobtrieu.reimaginedintro.client.pack.IntroPack;
import noobtrieu.reimaginedintro.client.pack.IntroPackManager;

public class IntroScreen extends Screen {
    private final Screen returnScreen;
    private final boolean fadeFromBlack;

    public IntroScreen() {
        this(null, true);
    }

    public IntroScreen(Screen returnScreen) {
        this(returnScreen, true);
    }

    private IntroScreen(Screen returnScreen, boolean fadeFromBlack) {
        super(Component.literal("Reimagined Intro"));
        this.returnScreen = returnScreen;
        this.fadeFromBlack = fadeFromBlack;
    }

    public static IntroScreen fromSplash() {
        return new IntroScreen(null, false);
    }

    private static int getSplashBackgroundColor() {
        return Boolean.TRUE.equals(Minecraft.getInstance().options.darkMojangStudiosBackground().get())
            ? 0xFF000000
            : 0xFFEF323D;
    }

    @Override
    protected void init() {
        super.init();
        Minecraft mc = Minecraft.getInstance();
        if (returnScreen != null) {
            IntroManager.setReturnScreen(returnScreen);
        }
        if (!fadeFromBlack && mc.getOverlay() instanceof LoadingOverlay) {
            // Keep LoadingOverlay alive briefly so its centered progress bar can fade out cleanly
            // before intro playback/audio starts; pre-warm frame 1 now so handoff is instantaneous.
            FrameStreamer.init();
        } else {
            mc.setOverlay(null);
            IntroManager.startIntro();
        }
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Suppress default background and panorama overlay
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (!fadeFromBlack && !IntroManager.isStarted()) {
            if (mc.getOverlay() instanceof LoadingOverlay) {
                // Still waiting for the splash/loading overlay to finish handing off.
                // Paint the matching splash background without advancing the intro timeline.
                guiGraphics.fill(0, 0, this.width, this.height, getSplashBackgroundColor());
                return;
            }
            // Fallback: if a loading overlay cleared itself without triggering startIntro(), start now.
            IntroManager.startIntro();
        }

        long elapsed = IntroManager.getElapsedMs();
        long introDuration = FrameStreamer.getIntroTotalDurationMs();
        boolean finished = elapsed >= introDuration;
        long renderElapsed = finished ? introDuration : elapsed;

        // Update active texture
        FrameStreamer.update(renderElapsed);

        // Fill background (match Mojang splash background when opening from splash so there is no black flash)
        guiGraphics.fill(0, 0, this.width, this.height, fadeFromBlack ? 0xFF000000 : getSplashBackgroundColor());

        IntroPack pack = IntroPackManager.getActivePack();
        if (pack == null || !pack.hasIntro() || FrameStreamer.getIntroFrameCount() <= 0) {
            return;
        }

        // Scale 16:9 animation to FILL (cover) the entire screen with zero black bars
        float screenAspect = (float) this.width / (float) this.height;
        float targetAspect = 16.0f / 9.0f;
        int renderWidth, renderHeight, x, y;

        if (screenAspect > targetAspect) {
            // Screen is wider than 16:9 (e.g. 21:9 ultrawide) -> match width, crop top/bottom
            renderWidth = this.width;
            renderHeight = (int) (this.width / targetAspect);
            x = 0;
            y = (this.height - renderHeight) / 2;
        } else {
            // Screen is taller than 16:9 (e.g. 16:10, 4:3, windowed) -> match height, crop left/right
            renderHeight = this.height;
            renderWidth = (int) (this.height * targetAspect);
            x = (this.width - renderWidth) / 2;
            y = 0;
        }

        // Correct Minecraft 26.3 blit parameters: (id, x0, y0, x1, y1, u0, u1, v0, v1)
        guiGraphics.blit(
            FrameStreamer.getTextureId(),
            x,
            y,
            x + renderWidth,
            y + renderHeight,
            0.0f,
            1.0f,
            0.0f,
            1.0f
        );

        // Smooth fade-in from black during first 400ms (menus / F6 replay / Preview only)
        if (fadeFromBlack && elapsed < 400) {
            float fadeProgress = 1.0f - ((float) elapsed / 400.0f);
            int alpha = (int) (Math.clamp(fadeProgress, 0.0f, 1.0f) * 255.0f);
            if (alpha > 0) {
                guiGraphics.fill(0, 0, this.width, this.height, (alpha << 24));
            }
        }

        // Subtle skip prompt in bottom-right corner after 1.5s
        if (ModConfig.get().showSkipPrompt && elapsed > 1500) {
            Component skipPrompt = Component.literal("ESC to skip");
            int textWidth = this.font.width(skipPrompt);
            guiGraphics.drawString(this.font, skipPrompt, this.width - textWidth - 16, this.height - 20, 0x66FFFFFF);
        }

        if (finished) {
            IntroManager.onIntroFinished();
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_ESCAPE) {
            IntroManager.skip();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
