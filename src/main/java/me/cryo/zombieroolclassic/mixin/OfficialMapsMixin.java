package me.cryo.zombieroolclassic.mixin;

import me.cryo.zombieroolclassic.OfficialMaps;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.screen.PlayGameScreen;

@Mixin(value = PlayGameScreen.class, remap = false)
public abstract class OfficialMapsMixin {
    @Inject(method = "<init>(Lnet/minecraft/client/gui/screens/Screen;I)V", at = @At("RETURN"))
    private void classic$addOfficialMaps(Screen parent, int selectedTab, CallbackInfo callback) {
        OfficialMaps.init((PlayGameScreen) (Object) this);
    }
}
