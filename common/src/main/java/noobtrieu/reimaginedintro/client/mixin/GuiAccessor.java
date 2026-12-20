package noobtrieu.reimaginedintro.client.mixin;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Overlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Direct accessor for {@link Gui#overlay} so Reimagined Intro can detect an active
 * {@code LoadingOverlay} even when compatibility mods such as RRLS ({@code blockOverlay = true})
 * override {@link Gui#overlay()} to return {@code null}.
 */
@Mixin(Gui.class)
public interface GuiAccessor {
    @Accessor("overlay")
    Overlay reimaginedIntro$getOverlay();
}
