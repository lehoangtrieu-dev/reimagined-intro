package noobtrieu.reimaginedintro.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StartupHandoffTest {
    @Test
    void waitsForTheLastOverlay() {
        StartupHandoff handoff = new StartupHandoff();
        assertFalse(handoff.ready(false, true, false));
        assertFalse(handoff.ready(true, true, true));
        assertFalse(handoff.ready(true, true, false));
        assertFalse(handoff.ready(true, true, true));
        assertFalse(handoff.ready(true, true, false));
        assertTrue(handoff.ready(true, true, false));
    }

    @Test
    void replacementOverlayResetsAnAlreadyVisibleIntro() {
        StartupHandoff handoff = new StartupHandoff();
        assertFalse(handoff.ready(true, true, false));
        assertTrue(handoff.ready(true, true, false));
        handoff.reset();
        assertFalse(handoff.ready(true, true, false));
        assertTrue(handoff.ready(true, true, false));
    }

    @Test
    void waitsForTheActiveScreenEvenWithoutAnOverlay() {
        StartupHandoff handoff = new StartupHandoff();
        assertFalse(handoff.ready(true, false, false));
        assertFalse(handoff.ready(true, true, false));
        assertTrue(handoff.ready(true, true, false));
    }
}
