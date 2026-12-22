package noobtrieu.reimaginedintro.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Overlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Direct accessor for {@link Minecraft#overlay} so Reimagined Intro can detect an active
 * {@code LoadingOverlay} even when compatibility mods such as RRLS ({@code blockOverlay = true})
 * override {@link Minecraft#getOverlay()} to return {@code null}.
 */
@Mixin(Minecraft.class)
public interface MinecraftAccessor {
    @Accessor("overlay")
    Overlay reimaginedIntro$getOverlay();
}
