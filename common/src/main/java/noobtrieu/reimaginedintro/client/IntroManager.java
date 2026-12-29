package noobtrieu.reimaginedintro.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import noobtrieu.reimaginedintro.ReimaginedIntro;
import noobtrieu.reimaginedintro.client.pack.IntroPack;
import noobtrieu.reimaginedintro.client.pack.IntroPackManager;

public class IntroManager {
    private static volatile long startTimeMs = -1;
    private static volatile boolean gameLoadFinished = false;
    private static boolean hasPlayed = false;
    private static boolean skipped = false;
    private static boolean pendingFadeFromIntro = false;
    private static Screen returnScreen = null;

    public static synchronized void setReturnScreen(Screen screen) {
        returnScreen = screen;
    }

    public static Screen getReturnScreen() {
        return returnScreen;
    }

    public static synchronized void startIntro() {
        if (startTimeMs == -1) {
            IntroPack activePack = IntroPackManager.getActivePack();
            if (activePack == null || !activePack.hasIntro()) {
                ReimaginedIntro.LOGGER.info("[ReimaginedIntro] Active pack has no intro animation. Skipping directly to TitleScreen.");
                hasPlayed = true;
                skipped = true;
                if (returnScreen != null) {
                    Screen back = returnScreen;
                    returnScreen = null;
                    Minecraft.getInstance().setScreen(back);
                }
                return;
            }

            ReimaginedIntro.LOGGER.info("[ReimaginedIntro] Starting intro sequence for pack: " + activePack.getName());
            pendingFadeFromIntro = false;
            FrameStreamer.init();
            startTimeMs = System.currentTimeMillis();
            IntroSoundController.play();
        }
    }

    public static long getElapsedMs() {
        return isStarted() ? System.currentTimeMillis() - startTimeMs : 0L;
    }

    public static long getMenuElapsedMs() {
        // Loop-only packs and disabled intros enter the menu without playing the intro.
        if (!isStarted()) {
            startTimeMs = System.currentTimeMillis() - FrameStreamer.getIntroTotalDurationMs();
            FrameStreamer.init();
        }
        return getElapsedMs();
    }

    public static boolean isIntroComplete() {
        IntroPack activePack = IntroPackManager.getActivePack();
        if (activePack == null || !activePack.hasIntro()) {
            return true;
        }
        return skipped || (startTimeMs != -1 && getElapsedMs() >= FrameStreamer.getIntroTotalDurationMs());
    }

    static void interruptStartup() {
        if (!isStarted()) return;
        // A second resource reload can replace the sound engine during playback.
        IntroSoundController.stop();
        startTimeMs = -1;
    }

    public static void markGameLoadFinished() {
        gameLoadFinished = true;
    }

    public static boolean isGameLoadFinished() {
        return gameLoadFinished;
    }

    public static boolean isStarted() {
        return startTimeMs != -1;
    }

    public static boolean hasPlayed() {
        return hasPlayed;
    }

    public static void setHasPlayed(boolean played) {
        hasPlayed = played;
    }

    public static void skip() {
        if (!skipped) {
            ReimaginedIntro.LOGGER.info("[ReimaginedIntro] Intro skipped by user.");
            skipped = true;
            IntroSoundController.stop();
            // Jump timeline to start of loop
            startTimeMs = System.currentTimeMillis() - FrameStreamer.getIntroTotalDurationMs();
            hasPlayed = true;
            FrameStreamer.warmupLoop();
            FrameStreamer.loadLastIntroFrame();

            if (returnScreen != null) {
                Screen back = returnScreen;
                returnScreen = null;
                Minecraft.getInstance().setScreen(back);
            } else {
                pendingFadeFromIntro = true;
                Minecraft.getInstance().setScreen(new TitleScreen(true));
            }
        }
    }

    public static void onIntroFinished(LogoRenderer logo) {
        ReimaginedIntro.LOGGER.info("[ReimaginedIntro] Intro finished naturally.");
        hasPlayed = true;
        // Align timeline so loop begins smoothly at frame 1 without jump
        startTimeMs = System.currentTimeMillis() - FrameStreamer.getIntroTotalDurationMs();
        FrameStreamer.loadLastIntroFrame();

        if (returnScreen != null) {
            Screen back = returnScreen;
            returnScreen = null;
            Minecraft.getInstance().setScreen(back);
        } else {
            pendingFadeFromIntro = true;
            Minecraft.getInstance().setScreen(logo == null ? new TitleScreen(true) : new TitleScreen(true, logo));
        }
    }

    public static synchronized boolean consumeFadeFromIntro() {
        boolean result = pendingFadeFromIntro;
        pendingFadeFromIntro = false;
        return result;
    }

    public static void resetForReplay() {
        IntroPack activePack = IntroPackManager.getActivePack();
        if (activePack == null || !activePack.hasIntro()) {
            return;
        }
        ReimaginedIntro.LOGGER.info("[ReimaginedIntro] Replaying intro for pack: " + activePack.getName());
        IntroSoundController.stop();
        startTimeMs = -1;
        skipped = false;
        hasPlayed = false;
    }
}
