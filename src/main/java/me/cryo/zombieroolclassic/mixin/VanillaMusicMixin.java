package me.cryo.zombieroolclassic.mixin;
import net.minecraft.client.sounds.MusicManager;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(MusicManager.class)
public abstract class VanillaMusicMixin {
    @Shadow public abstract void stopPlaying();
    @Inject(method="tick",at=@At("HEAD"),cancellable=true)
    private void classic$disableVanillaMusic(CallbackInfo callback){stopPlaying();callback.cancel();}
}
