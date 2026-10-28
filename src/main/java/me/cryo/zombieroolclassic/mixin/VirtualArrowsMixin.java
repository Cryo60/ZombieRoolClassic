package me.cryo.zombieroolclassic.mixin;
import me.cryo.zombieroolclassic.Loadout;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(Player.class)
public abstract class VirtualArrowsMixin {
    @Inject(method="getProjectile",at=@At("HEAD"),cancellable=true)
    private void classic$arrows(ItemStack weapon,CallbackInfoReturnable<ItemStack> ci){if(!(weapon.getItem() instanceof BowItem||weapon.getItem() instanceof CrossbowItem))return;if((Object)this instanceof ServerPlayer p&&Loadout.playing(p)){int arrows=Loadout.data(p).getInt("arrows");if(arrows>0){var stack=new ItemStack(Items.ARROW,arrows);stack.getOrCreateTag().putBoolean("ClassicVirtualArrow",true);ci.setReturnValue(stack);}else ci.setReturnValue(ItemStack.EMPTY);}else if(((Player)(Object)this).level().isClientSide&&me.cryo.zombieroolclassic.ClientState.active)ci.setReturnValue(new ItemStack(Items.ARROW));}
}
