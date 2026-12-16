package noobtrieu.reimaginedintro.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

public class SmoothDynamicTexture implements AutoCloseable {
    private final Identifier id;
    private TextureResources resources;

    public SmoothDynamicTexture(Identifier id, NativeImage image) {
        this.id = id;
        upload(image);
    }

    public void upload(NativeImage image) {
        try (image) {
            // Reuse the GPU texture while the frame dimensions stay the same.
            if (resources != null && resources.texture().getWidth(0) == image.getWidth()
                && resources.texture().getHeight(0) == image.getHeight()) {
                image.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), resources.texture());
                return;
            }

            close();
            var sampler = RenderSystem.getSamplerCache().getSampler(
                AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE,
                FilterMode.LINEAR, FilterMode.LINEAR, false
            );
            resources = TextureResources.from2dImage(id::toString, image, sampler);
            Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(resources));
        }
    }

    @Override
    public void close() {
        if (resources == null) return;

        // A queued cleanup may run after a new pack registered the same ID.
        var manager = Minecraft.getInstance().getTextureManager();
        if (manager.getTexture(id) == resources) {
            manager.release(id);
        }
        resources.close();
        resources = null;
    }
}
