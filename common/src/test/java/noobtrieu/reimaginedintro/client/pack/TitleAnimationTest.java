package noobtrieu.reimaginedintro.client.pack;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class TitleAnimationTest {
    private static final String MANIFEST = """
        {
          "id": "test",
          "title_animation": {
            "columns": 3, "rows": 2, "frames": 5, "fps": 10,
            "width": 256, "height": 64, "offset_y": -8,
            "start_ms": 100, "handoff_ms": 600, "blend_ms": 100
          }
        }
        """;

    @Test
    void testTimeline() {
        var settings = IntroPackManifest.parse(new StringReader(MANIFEST)).getTitleAnimation();
        assertTrue(settings.isValid(700));
        assertFalse(settings.isValid(699));
        assertEquals(-8, settings.offsetY());
        assertEquals(0, settings.frameAt(100));
        assertEquals(3, settings.frameAt(400));
        assertEquals(4, settings.frameAt(650));
        assertEquals(0.0f, settings.blendAt(600));
        assertEquals(0.5f, settings.blendAt(650));
        assertEquals(1.0f, settings.blendAt(700));
    }

    @Test
    void testOptionalSettings() {
        assertNull(IntroPackManifest.parse(new StringReader("{}")).getTitleAnimation());
        assertFalse(new TitleAnimationSettings(2, 2, 5, 30, 256, 44, 0, 0, 0, 500, 0).isValid(800));
        var cut = new TitleAnimationSettings(1, 1, 1, 1, 256, 44, 0, 0, 0, 500, 0);
        assertTrue(cut.isValid(500));
        assertEquals(0.0f, cut.blendAt(499));
        assertEquals(1.0f, cut.blendAt(500));
    }

    @Test
    void testFolderAndWrappedZip(@TempDir Path dir) throws IOException {
        Path root = dir.resolve("pack");
        try (var zip = new ZipOutputStream(Files.newOutputStream(dir.resolve("pack.zip")))) {
            for (String name : new String[]{"intro_pack.json", "intro/b.jpg", "intro/a.jpg",
                "title/sheet.png", "title/background/b.jpg"}) {
                Path file = root.resolve(name);
                Files.createDirectories(file.getParent());
                Files.writeString(file, name.endsWith(".json") ? MANIFEST : name);
                zip.putNextEntry(new ZipEntry("pack/" + name));
                Files.copy(file, zip);
                zip.closeEntry();
            }
        }

        try (var folder = new DirectoryIntroPack(root.toFile());
             var zip = new ZipIntroPack(dir.resolve("pack.zip").toFile())) {
            for (IntroPack pack : new IntroPack[]{folder, zip}) {
                assertEquals(2, pack.getIntroFrameCount());
                assertNull(pack.openTitleBackground(1));
                try (var sheet = pack.openTitleSheet();
                     var original = pack.openIntroFrame(2);
                     var background = pack.openTitleBackground(2)) {
                    assertArrayEquals("title/sheet.png".getBytes(), sheet.readAllBytes());
                    assertArrayEquals("intro/b.jpg".getBytes(), original.readAllBytes());
                    assertArrayEquals("title/background/b.jpg".getBytes(), background.readAllBytes());
                }
            }
        }
    }
}
