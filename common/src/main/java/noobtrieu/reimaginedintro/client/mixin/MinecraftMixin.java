package noobtrieu.reimaginedintro.client.mixin;

import net.minecraft.client.Minecraft;
import noobtrieu.reimaginedintro.client.IntroManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MinecraftMixin {
    @Inject(method = "onGameLoadFinished", at = @At("TAIL"))
    private void onInitialGameLoadFinished(CallbackInfo ci) {
        IntroManager.markGameLoadFinished();
    }
}
