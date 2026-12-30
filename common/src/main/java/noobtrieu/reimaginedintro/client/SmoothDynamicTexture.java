package noobtrieu.reimaginedintro.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

public class SmoothDynamicTexture implements AutoCloseable {
    private final Identifier id;
    private LinearDynamicTexture dynamicTexture;

    public SmoothDynamicTexture(Identifier id, NativeImage image) {
        this.id = id;
        upload(image);
    }

    public void upload(NativeImage image) {
        if (dynamicTexture != null
            && dynamicTexture.getPixels() != null
            && dynamicTexture.getPixels().getWidth() == image.getWidth()
            && dynamicTexture.getPixels().getHeight() == image.getHeight()) {
            dynamicTexture.setPixels(image);
            dynamicTexture.upload();
            return;
        }

        close();
        dynamicTexture = new LinearDynamicTexture(id.toString(), image);
        Minecraft.getInstance().getTextureManager().register(id, dynamicTexture);
    }

    @Override
    public void close() {
        if (dynamicTexture == null) return;

        // A queued cleanup may run after a new pack registered the same ID.
        var manager = Minecraft.getInstance().getTextureManager();
        if (manager.getTexture(id) == dynamicTexture) {
            manager.release(id);
        } else {
            dynamicTexture.close();
        }
        dynamicTexture = null;
    }

    private static final class LinearDynamicTexture extends DynamicTexture {
        private LinearDynamicTexture(String label, NativeImage image) {
            super(() -> label, image);
            // Replace nearest-neighbor sampler with linear (bilinear) filtering & edge clamping
            this.sampler = RenderSystem.getSamplerCache().getSampler(
                AddressMode.CLAMP_TO_EDGE,
                AddressMode.CLAMP_TO_EDGE,
                FilterMode.LINEAR,
                FilterMode.LINEAR,
                false
            );
        }
    }
}
