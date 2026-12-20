package noobtrieu.reimaginedintro.client.mixin;

import net.minecraft.client.gui.screens.LoadingOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Accessor for {@link LoadingOverlay#fadeIn} to distinguish the initial startup splash
 * ({@code fadeIn == false}) from mid-game resource pack / server pack reloads ({@code fadeIn == true}).
 */
@Mixin(LoadingOverlay.class)
public interface LoadingOverlayAccessor {
    @Accessor("fadeIn")
    boolean reimaginedIntro$isFadeIn();
}
