package noobtrieu.reimaginedintro.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import noobtrieu.reimaginedintro.client.config.ModConfig;
import noobtrieu.reimaginedintro.client.mixin.MinecraftAccessor;
import noobtrieu.reimaginedintro.client.pack.IntroPack;
import noobtrieu.reimaginedintro.client.pack.IntroPackManager;
import org.lwjgl.glfw.GLFW;

public class IntroScreen extends Screen {
    private TitleAnimation titleAnimation;
    private final Screen returnScreen;
    private final boolean fadeFromBlack;
    private final StartupHandoff handoff = new StartupHandoff();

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

    public boolean isFromSplash() {
        return !fadeFromBlack;
    }

    private static int getSplashBackgroundColor() {
        return Boolean.TRUE.equals(Minecraft.getInstance().options.darkMojangStudiosBackground().get())
            ? 0xFF000000
            : 0xFFEF323D;
    }

    @Override
    protected void init() {
        super.init();
        if (titleAnimation == null) {
            IntroPack pack = IntroPackManager.getActivePack();
            titleAnimation = TitleAnimation.load(pack);
            FrameStreamer.setTitlePack(titleAnimation == null ? null : pack);
        }
        if (returnScreen != null) {
            IntroManager.setReturnScreen(returnScreen);
        }
        // Screen initialization can run before the first loading overlay is installed.
        FrameStreamer.init();
    }

    public void onLoadingOverlay() {
        if (!fadeFromBlack) {
            handoff.reset();
            IntroManager.interruptStartup();
        }
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Suppress default background and panorama overlay
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        if (!fadeFromBlack && !IntroManager.isStarted()) {
            Minecraft mc = Minecraft.getInstance();
            boolean overlayPresent = ((MinecraftAccessor) mc).reimaginedIntro$getOverlay() != null;
            if (!handoff.ready(mc.isGameLoadFinished(), mc.screen == this, overlayPresent)) {
                guiGraphics.fill(0, 0, this.width, this.height, getSplashBackgroundColor());
                return;
            }
        }
        if (!IntroManager.isStarted()) IntroManager.startIntro();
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

        if (titleAnimation != null) titleAnimation.render(guiGraphics, this.width, elapsed);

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
            IntroManager.onIntroFinished(titleAnimation);
        }
    }

    @Override
    public void removed() {
        if (titleAnimation != null) {
            FrameStreamer.setTitlePack(null);
            titleAnimation.close();
            titleAnimation = null;
        }
        super.removed();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            IntroManager.skip();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
