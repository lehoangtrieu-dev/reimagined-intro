package noobtrieu.reimaginedintro.client;

/**
 * Pure state-machine decisions for coordinating the startup {@code LoadingOverlay} handoff
 * with {@link IntroScreen} across vanilla Minecraft and fade/overlay mods (such as RRLS,
 * Fadeless, and No Fade).
 */
public final class SplashHandoffLogic {
    private SplashHandoffLogic() {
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
}
