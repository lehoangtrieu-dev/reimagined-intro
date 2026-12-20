package noobtrieu.reimaginedintro.client;

/**
 * Pure state-machine decisions for coordinating the startup {@code LoadingOverlay} handoff
 * with {@link IntroScreen} across vanilla Minecraft and fade/overlay mods (such as RRLS,
 * Fadeless, and No Fade).
 */
public final class SplashHandoffLogic {
    private SplashHandoffLogic() {
    }

    public enum IntroRenderAction {
        /** Normal frame rendering (intro already started or opened via fade-from-black replay/preview). */
        RENDER_INTRO,
        /** Still waiting for the startup LoadingOverlay to finish reloading / fading out. */
        WAIT_FOR_OVERLAY,
        /** Startup LoadingOverlay is already gone before handoff fired; start intro immediately. */
        START_AND_RENDER_INTRO
    }

    public enum OverlayUpdateAction {
        /** Not handing off to the startup intro. */
        NO_OP,
        /** Wait while the centered startup progress bar fades out over the handoff window. */
        WAIT_AND_FADE,
        /** Another mod (e.g. Fadeless, No Fade, or RRLS fast fade) already cleared the overlay; start intro now. */
        START_INTRO_ONLY,
        /** Clear the LoadingOverlay and start the intro now. */
        CLEAR_OVERLAY_AND_START_INTRO
    }

    public enum OverlayRenderAction {
        /** Not handing off to the startup intro. */
        NO_OP,
        /** Continue rendering the LoadingOverlay while fading out the centered progress bar. */
        WAIT_AND_FADE,
        /** Overlay was already cleared before our render hook; start intro, render screen, and cancel overlay render. */
        HAND_OFF_RENDER_SCREEN,
        /** Bar fade window finished; clear overlay, start intro, render screen, and cancel overlay render. */
        CLEAR_AND_HAND_OFF_RENDER_SCREEN
    }

    /**
     * Only customize the initial startup splash ({@code !fadeIn}) before the intro has finished,
     * leaving resource-pack reloads, server-pack reloads, and config previews (e.g. RRLS preview) untouched.
     */
    public static boolean shouldCustomizeStartupSplash(
        boolean fadeIn,
        boolean introHasPlayed,
        boolean isSplashIntroScreen,
        boolean introEnabled
    ) {
        return !fadeIn && (!introHasPlayed || isSplashIntroScreen) && introEnabled;
    }

    /**
     * True only when the initial startup {@code LoadingOverlay} has finished reloading ({@code fadeOutStart > -1L})
     * and the splash-launched {@link IntroScreen} is active.
     */
    public static boolean isHandingOffToIntro(
        boolean fadeIn,
        long fadeOutStart,
        boolean isSplashIntroScreen,
        boolean introEnabled
    ) {
        return !fadeIn && fadeOutStart > -1L && isSplashIntroScreen && introEnabled;
    }

    public static boolean shouldDeferStartOnInit(boolean fadeFromBlack, boolean startupOverlayActive) {
        return !fadeFromBlack && startupOverlayActive;
    }

    public static IntroRenderAction evaluateIntroRender(
        boolean fadeFromBlack,
        boolean introStarted,
        boolean startupOverlayActive
    ) {
        if (fadeFromBlack || introStarted) {
            return IntroRenderAction.RENDER_INTRO;
        }
        if (startupOverlayActive) {
            return IntroRenderAction.WAIT_FOR_OVERLAY;
        }
        return IntroRenderAction.START_AND_RENDER_INTRO;
    }

    public static OverlayUpdateAction evaluateOverlayUpdate(
        boolean handingOff,
        boolean overlayStillActive,
        boolean overlayRendered,
        long handoffStartMs,
        long nowMs,
        long fadeDurationMs
    ) {
        if (!handingOff) {
            return OverlayUpdateAction.NO_OP;
        }
        if (!overlayStillActive) {
            return OverlayUpdateAction.START_INTRO_ONLY;
        }
        if (!overlayRendered) {
            return OverlayUpdateAction.CLEAR_OVERLAY_AND_START_INTRO;
        }
        if (handoffStartMs > -1L && nowMs - handoffStartMs >= fadeDurationMs) {
            return OverlayUpdateAction.CLEAR_OVERLAY_AND_START_INTRO;
        }
        return OverlayUpdateAction.WAIT_AND_FADE;
    }

    public static OverlayRenderAction evaluateOverlayRender(
        boolean handingOff,
        boolean overlayStillActive,
        long handoffStartMs,
        long nowMs,
        long fadeDurationMs
    ) {
        if (!handingOff) {
            return OverlayRenderAction.NO_OP;
        }
        if (!overlayStillActive) {
            return OverlayRenderAction.HAND_OFF_RENDER_SCREEN;
        }
        if (handoffStartMs > -1L && nowMs - handoffStartMs >= fadeDurationMs) {
            return OverlayRenderAction.CLEAR_AND_HAND_OFF_RENDER_SCREEN;
        }
        return OverlayRenderAction.WAIT_AND_FADE;
    }
}
