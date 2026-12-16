package noobtrieu.reimaginedintro.client;

final class StartupHandoff {
    private boolean clearFrame;

    void reset() {
        clearFrame = false;
    }

    boolean ready(boolean gameLoaded, boolean currentScreen, boolean overlayPresent) {
        // Allow a replacement overlay to appear after the previous one hands off mid-frame.
        boolean clear = gameLoaded && currentScreen && !overlayPresent;
        boolean ready = clear && clearFrame;
        clearFrame = clear;
        return ready;
    }
}
