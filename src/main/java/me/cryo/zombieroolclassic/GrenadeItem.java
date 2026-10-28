package me.cryo.zombieroolclassic;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

public final class GrenadeItem extends Item {
    public GrenadeItem() { super(new Item.Properties().stacksTo(16)); }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer p && !p.isSpectator() && !p.getCooldowns().isOnCooldown(this)) {
            ClassicExplosive.launch(p, false, 16); p.getCooldowns().addCooldown(this, 12); if (!p.isCreative()) stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
