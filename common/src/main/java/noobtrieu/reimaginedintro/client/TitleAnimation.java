package noobtrieu.reimaginedintro.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.resources.ResourceLocation;
import noobtrieu.reimaginedintro.ReimaginedIntro;
import noobtrieu.reimaginedintro.client.pack.IntroPack;
import noobtrieu.reimaginedintro.client.pack.TitleAnimationSettings;

import java.io.InputStream;

final class TitleAnimation extends LogoRenderer implements AutoCloseable {
    private static final ResourceLocation ID = ReimaginedIntro.id("title_animation");
    private final SmoothDynamicTexture texture;
    private final TitleAnimationSettings settings;
    private final int cellWidth;
    private final int cellHeight;

    private TitleAnimation(NativeImage image, TitleAnimationSettings settings) {
        super(false);
        this.settings = settings;
        this.cellWidth = image.getWidth() / settings.columns();
        this.cellHeight = image.getHeight() / settings.rows();
        this.texture = new SmoothDynamicTexture(image);
        Minecraft.getInstance().getTextureManager().register(ID, this.texture);
    }

    static TitleAnimation load(IntroPack pack) {
        if (pack == null || pack.hasLoop() || pack.getManifest() == null) return null;
        TitleAnimationSettings settings = pack.getManifest().getTitleAnimation();
        if (settings == null) return null;
        if (!settings.isValid(pack.getIntroDurationMs())) {
            ReimaginedIntro.LOGGER.warn("Invalid title animation settings for {}", pack.getId());
            return null;
        }

        try (InputStream stream = pack.openTitleSheet()) {
            if (stream == null) return null;
            NativeImage image = NativeImage.read(stream);
            if (image.getWidth() % settings.columns() != 0 || image.getHeight() % settings.rows() != 0) {
                image.close();
                ReimaginedIntro.LOGGER.warn("Title sheet does not match the grid for {}", pack.getId());
                return null;
            }
            return new TitleAnimation(image, settings);
        } catch (Exception e) {
            ReimaginedIntro.LOGGER.warn("Failed to load title animation for {}", pack.getId(), e);
            return null;
        }
    }

    void render(GuiGraphics graphics, int width, long elapsed) {
        if (elapsed < settings.startMs()) return;

        // Use the same integer center and GUI units as the vanilla logo.
        float blend = settings.blendAt(elapsed);
        if (blend < 1.0f) {
            int frame = settings.frameAt(elapsed);
            int x = width / 2 - settings.width() / 2 + settings.offsetX();
            int y = DEFAULT_HEIGHT_OFFSET + settings.offsetY();
            RenderSystem.enableBlend();
            graphics.blit(
                ID,
                x, y,
                settings.width(), settings.height(),
                (float) (frame % settings.columns() * cellWidth),
                (float) (frame / settings.columns() * cellHeight),
                cellWidth, cellHeight,
                cellWidth * settings.columns(),
                cellHeight * settings.rows()
            );
            RenderSystem.disableBlend();
        }
        if (blend > 0.0f) super.renderLogo(graphics, width, blend);
    }

    @Override
    public void renderLogo(GuiGraphics graphics, int width, float alpha) {
        // Keep the landed logo opaque while the menu fades in.
        super.renderLogo(graphics, width, 1.0f);
    }

    @Override
    public void renderLogo(GuiGraphics graphics, int width, float alpha, int heightOffset) {
        super.renderLogo(graphics, width, 1.0f, heightOffset);
    }

    @Override
    public void close() {
        var manager = Minecraft.getInstance().getTextureManager();
        if (manager.getTexture(ID) == texture) {
            manager.release(ID);
        } else {
            texture.close();
        }
    }
}
