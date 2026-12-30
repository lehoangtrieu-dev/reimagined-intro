package noobtrieu.reimaginedintro.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.CubeMapTexture;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.resources.Identifier;
import noobtrieu.reimaginedintro.ReimaginedIntro;
import noobtrieu.reimaginedintro.client.pack.IntroPack;
import noobtrieu.reimaginedintro.client.pack.IntroPackManager;

import java.io.InputStream;
import java.util.Objects;

public class PanoramaOverlayManager {
    public static final Identifier OVERLAY_ID = ReimaginedIntro.id("active_panorama_overlay");
    private static SmoothDynamicTexture dynamicTexture;
    private static String loadedPackId = null;

    public static Identifier getOverlayTextureId() {
        IntroPack pack = IntroPackManager.getActivePack();
        if (pack == null || !pack.hasPanoramaOverlay()) {
            return null;
        }

        String packId = pack.getId();
        if (dynamicTexture == null || !Objects.equals(packId, loadedPackId)) {
            reload(pack);
        }

        return dynamicTexture != null ? OVERLAY_ID : null;
    }

    public static void reloadCubemap() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.getResourceManager() != null) {
            Identifier id = Identifier.withDefaultNamespace("textures/gui/title/background/panorama");
            AbstractTexture tex = mc.getTextureManager().getTexture(id);
            if (tex instanceof CubeMapTexture cubeTex) {
                try {
                    TextureContents contents = cubeTex.loadContents(mc.getResourceManager());
                    cubeTex.apply(contents);
                } catch (Exception e) {
                    ReimaginedIntro.LOGGER.error("Failed to reload cubemap texture", e);
                }
            }
        }
    }

    public static synchronized void reload(IntroPack pack) {
        cleanup();
        if (pack == null || !pack.hasPanoramaOverlay()) {
            return;
        }

        try (InputStream is = pack.openPanoramaOverlay()) {
            if (is != null) {
                NativeImage img = NativeImageDecoder.decode(is);
                if (img != null) {
                    dynamicTexture = new SmoothDynamicTexture(OVERLAY_ID, img);
                    loadedPackId = pack.getId();
                }
            }
        } catch (Exception e) {
            ReimaginedIntro.LOGGER.error("Failed to load custom panorama overlay from pack: " + pack.getName(), e);
            cleanup();
        }
    }

    public static synchronized void cleanup() {
        if (dynamicTexture != null) {
            dynamicTexture.close();
            dynamicTexture = null;
        }
        loadedPackId = null;
    }
}

