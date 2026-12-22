package noobtrieu.reimaginedintro.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SplashHandoffLogicTest {
    @Test
    void customizesOnlyInitialStartupSplashNotReloadsOrRrlsPreview() {
        assertTrue(SplashHandoffLogic.shouldCustomizeStartupSplash(false, false, false, true));
        assertTrue(SplashHandoffLogic.shouldCustomizeStartupSplash(false, true, true, true));

        // Mid-game resource pack reload or server resource pack reload (fadeIn == true)
        assertFalse(SplashHandoffLogic.shouldCustomizeStartupSplash(true, true, false, true));
        assertFalse(SplashHandoffLogic.shouldCustomizeStartupSplash(true, false, true, true));

        // RRLS config screen OverlayPreview (fadeIn == false, after intro played, on config screen)
        assertFalse(SplashHandoffLogic.shouldCustomizeStartupSplash(false, true, false, true));

        // Disabled intro or pack without intro
        assertFalse(SplashHandoffLogic.shouldCustomizeStartupSplash(false, false, false, false));
    }

    @Test
    void handoffOnlyTriggersForFinishedStartupOverlayOnSplashIntroScreen() {
        assertTrue(SplashHandoffLogic.isHandingOffToIntro(false, 1000L, true, true));
        assertFalse(SplashHandoffLogic.isHandingOffToIntro(false, -1L, true, true));
        assertFalse(SplashHandoffLogic.isHandingOffToIntro(true, 1000L, true, true));
        assertFalse(SplashHandoffLogic.isHandingOffToIntro(false, 1000L, false, true));
        assertFalse(SplashHandoffLogic.isHandingOffToIntro(false, 1000L, true, false));
    }
}
