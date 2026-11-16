package noobtrieu.reimaginedintro.client.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import noobtrieu.reimaginedintro.ReimaginedIntro;
import noobtrieu.reimaginedintro.client.NativeImageDecoder;
import noobtrieu.reimaginedintro.client.pack.IntroPack;
import noobtrieu.reimaginedintro.client.pack.IntroPackManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.IOException;
import java.io.InputStream;

@Mixin(SimpleTexture.class)
public abstract class SimpleTextureMixin {
    private static final String PANORAMA_PREFIX = "textures/gui/title/background/panorama_";
    private static final String PANORAMA_SUFFIX = ".png";

    @Shadow @Final protected ResourceLocation location;
    @Shadow private void doLoad(NativeImage image, boolean blur, boolean clamp) {}

    @Inject(method = "load", at = @At("HEAD"), cancellable = true)
    private void loadCustomPanoramaFace(ResourceManager resourceManager, CallbackInfo ci) {
        if (this.location == null || !"minecraft".equals(this.location.getNamespace())) {
            return;
        }
        String path = this.location.getPath();
        if (!path.startsWith(PANORAMA_PREFIX) || !path.endsWith(PANORAMA_SUFFIX)) {
            return;
        }
        String indexPart = path.substring(PANORAMA_PREFIX.length(), path.length() - PANORAMA_SUFFIX.length());
        if (indexPart.length() != 1 || indexPart.charAt(0) < '0' || indexPart.charAt(0) > '5') {
            return;
        }
        int faceIndex = indexPart.charAt(0) - '0';

        IntroPack pack = IntroPackManager.getActivePack();
        if (pack != null && pack.hasPanorama()) {
            try (InputStream stream = pack.openPanoramaFace(faceIndex)) {
                if (stream == null) {
                    throw new IOException("Missing panorama face: panorama_" + faceIndex + ".png in pack " + pack.getName());
                }
                NativeImage face = NativeImageDecoder.decode(stream);
                if (face == null) {
                    throw new IOException("Failed to decode panorama face: panorama_" + faceIndex + ".png");
                }
                if (!RenderSystem.isOnRenderThreadOrInit()) {
                    RenderSystem.recordRenderCall(() -> this.doLoad(face, true, false));
                } else {
                    this.doLoad(face, true, false);
                }
                ci.cancel();
            } catch (Throwable t) {
                ReimaginedIntro.LOGGER.error("Failed to load custom panorama face {} from pack: {}", faceIndex, pack.getName(), t);
            }
        }
    }
}
