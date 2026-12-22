package me.cryo.zombieroolclassic.mixin;

import me.cryo.zombieroolclassic.Loadout;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownTrident;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ThrownTrident.class)
public abstract class TridentPickupMixin {
    @Inject(method="tryPickup",at=@At("HEAD"),cancellable=true)
    private void classic$keepTridentWhenSlotsFull(Player player,CallbackInfoReturnable<Boolean> callback){
        if(player instanceof ServerPlayer server&&Loadout.playing(server)&&Loadout.freeSlot(server)<0)callback.setReturnValue(false);
    }
}
