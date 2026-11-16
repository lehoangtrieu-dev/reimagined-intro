package noobtrieu.reimaginedintro.client.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import noobtrieu.reimaginedintro.client.IntroManager;
import noobtrieu.reimaginedintro.client.IntroScreen;
import noobtrieu.reimaginedintro.client.IntroSoundController;
import noobtrieu.reimaginedintro.client.ModKeybinds;
import noobtrieu.reimaginedintro.client.config.ModConfigScreen;
import noobtrieu.reimaginedintro.client.pack.IntroPackManager;
import noobtrieu.reimaginedintro.client.pack.gui.IntroPackSelectionScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Screen.class)
public abstract class ScreenMixin {
    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void onKeyPressed(int keyCode, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof TitleScreen) {
            if (ModKeybinds.REPLAY_INTRO.matches(keyCode, scanCode)) {
                if (IntroPackManager.getActivePack().hasIntro()) {
                    IntroManager.resetForReplay();
                    Minecraft.getInstance().setScreen(new IntroScreen());
                    cir.setReturnValue(true);
                }
            } else if (ModKeybinds.OPEN_OPTIONS.matches(keyCode, scanCode)) {
                Minecraft.getInstance().setScreen(new ModConfigScreen((Screen) (Object) this));
                cir.setReturnValue(true);
            } else if (ModKeybinds.OPEN_PACKS.matches(keyCode, scanCode)) {
                Minecraft.getInstance().setScreen(new IntroPackSelectionScreen((Screen) (Object) this));
                cir.setReturnValue(true);
            } else if (keyCode == InputConstants.KEY_ESCAPE && IntroSoundController.isPlaying()) {
                IntroSoundController.stop();
                cir.setReturnValue(true);
            }
        }
    }
}
