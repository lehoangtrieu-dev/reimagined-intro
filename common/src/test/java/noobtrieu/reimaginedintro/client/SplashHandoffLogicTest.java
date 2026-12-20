package noobtrieu.reimaginedintro.client;

import noobtrieu.reimaginedintro.client.SplashHandoffLogic.IntroRenderAction;
import noobtrieu.reimaginedintro.client.SplashHandoffLogic.OverlayRenderAction;
import noobtrieu.reimaginedintro.client.SplashHandoffLogic.OverlayUpdateAction;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SplashHandoffLogicTest {
    private static final long FADE_MS = 250L;

    @Test
    void customizesOnlyInitialStartupSplashNotReloadsOrRrlsPreview() {
        // Initial launch before TitleScreen opens
        assertTrue(SplashHandoffLogic.shouldCustomizeStartupSplash(false, false, false, true));
        // Initial launch during splash handoff onto IntroScreen.fromSplash()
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

        // Reload still running (fadeOutStart == -1L), e.g. RRLS hideType = ALL / LOADING
        assertFalse(SplashHandoffLogic.isHandingOffToIntro(false, -1L, true, true));
        // Mid-game resource reload
        assertFalse(SplashHandoffLogic.isHandingOffToIntro(true, 1000L, true, true));
        // Manual F6 replay / Preview or another screen (e.g. TitleScreen after ESC skip)
        assertFalse(SplashHandoffLogic.isHandingOffToIntro(false, 1000L, false, true));
        // Disabled intro
        assertFalse(SplashHandoffLogic.isHandingOffToIntro(false, 1000L, true, false));
    }

    @Test
    void vanillaSplashFadesCenteredBarThenHandsOffAt250ms() {
        assertTrue(SplashHandoffLogic.shouldDeferStartOnInit(false, true));

        // Frame 0 after fadeOutStart set: record start timestamp and wait
        assertEquals(
            OverlayUpdateAction.WAIT_AND_FADE,
            SplashHandoffLogic.evaluateOverlayUpdate(true, true, true, -1L, 1000L, FADE_MS)
        );
        // Mid-fade (120ms): still fading centered progress bar
        assertEquals(
            OverlayUpdateAction.WAIT_AND_FADE,
            SplashHandoffLogic.evaluateOverlayUpdate(true, true, true, 1000L, 1120L, FADE_MS)
        );
        // At 250ms: clear overlay and start intro
        assertEquals(
            OverlayUpdateAction.CLEAR_OVERLAY_AND_START_INTRO,
            SplashHandoffLogic.evaluateOverlayUpdate(true, true, true, 1000L, 1250L, FADE_MS)
        );
    }

    @Test
    void fadelessOrRrlsZeroSpeedClearsOverlayInUpdateAndStartsIntroImmediately() {
        // Fadeless makes fadeOutAnim() return 2.0F -> LoadingOverlay.update() sets overlay = null before TAIL
        assertEquals(
            OverlayUpdateAction.START_INTRO_ONLY,
            SplashHandoffLogic.evaluateOverlayUpdate(true, false, true, -1L, 1000L, FADE_MS)
        );

        // Even if update hook didn't start intro (e.g. third-party mod cleared overlay elsewhere),
        // IntroScreen.extractRenderState recovers and starts playback immediately instead of skipping on frame 1.
        assertEquals(
            IntroRenderAction.START_AND_RENDER_INTRO,
            SplashHandoffLogic.evaluateIntroRender(false, false, false)
        );
    }

    @Test
    void rrlsFastFadeRenderingScreenEarlyDoesNotPrematurelyEndIntro() {
        // With RRLS animationSpeed between 125ms and 250ms, LoadingOverlay draws IntroScreen while still active.
        // IntroScreen must wait instead of advancing elapsed past intro duration.
        assertEquals(
            IntroRenderAction.WAIT_FOR_OVERLAY,
            SplashHandoffLogic.evaluateIntroRender(false, false, true)
        );
    }

    @Test
    void rrlsHiddenInitialLoadWaitsForReloadThenHandsOffImmediatelyWhenDone() {
        // RRLS hideType = ALL / LOADING opens IntroScreen while reload is still running (fadeOutStart == -1L).
        assertTrue(SplashHandoffLogic.shouldDeferStartOnInit(false, true));
        assertFalse(SplashHandoffLogic.isHandingOffToIntro(false, -1L, true, true));
        assertEquals(
            IntroRenderAction.WAIT_FOR_OVERLAY,
            SplashHandoffLogic.evaluateIntroRender(false, false, true)
        );

        // Once reload.isDone() completes and fadeOutStart is set, extractRenderState was never called
        // (overlayRendered == false), so update() clears the hidden overlay and starts intro immediately with audio ready.
        assertEquals(
            OverlayUpdateAction.CLEAR_OVERLAY_AND_START_INTRO,
            SplashHandoffLogic.evaluateOverlayUpdate(true, true, false, -1L, 2000L, FADE_MS)
        );
    }

    @Test
    void noFadeClearingOverlayAtRenderHeadHandsOffWithoutStaleFrame() {
        assertEquals(
            OverlayRenderAction.HAND_OFF_RENDER_SCREEN,
            SplashHandoffLogic.evaluateOverlayRender(true, false, -1L, 1000L, FADE_MS)
        );
        assertEquals(
            OverlayRenderAction.CLEAR_AND_HAND_OFF_RENDER_SCREEN,
            SplashHandoffLogic.evaluateOverlayRender(true, true, 1000L, 1250L, FADE_MS)
        );
        assertEquals(
            OverlayRenderAction.WAIT_AND_FADE,
            SplashHandoffLogic.evaluateOverlayRender(true, true, 1000L, 1100L, FADE_MS)
        );
    }

    @Test
    void manualReplayOrPreviewAlwaysStartsAndRendersWithoutWaitingForOverlay() {
        assertFalse(SplashHandoffLogic.shouldDeferStartOnInit(true, true));
        assertFalse(SplashHandoffLogic.shouldDeferStartOnInit(true, false));
        assertEquals(
            IntroRenderAction.RENDER_INTRO,
            SplashHandoffLogic.evaluateIntroRender(true, false, true)
        );
        assertEquals(
            IntroRenderAction.RENDER_INTRO,
            SplashHandoffLogic.evaluateIntroRender(false, true, true)
        );
    }
}
