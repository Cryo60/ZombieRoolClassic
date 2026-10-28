package me.cryo.zombieroolclassic;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.properties.ChestType;
import java.util.*;

public final class Purchases {
    private Purchases() {}
    public static boolean doubleChest(ServerPlayer p, BlockPos pos) {
        var level = p.serverLevel(); var state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof ChestBlock) || state.getValue(ChestBlock.TYPE) == ChestType.SINGLE) return false;
        var other = level.getBlockState(pos.relative(ChestBlock.getConnectedDirection(state)));
        return other.is(state.getBlock()) && other.getValue(ChestBlock.TYPE) != ChestType.SINGLE && other.getValue(ChestBlock.FACING) == state.getValue(ChestBlock.FACING);
    }
    public static void mystery(ServerPlayer p, BlockPos pos) {
        if (!Match.get(p.serverLevel()).active || p.isSpectator()) return;
        List<ItemStack> choices = new ArrayList<>();
        for (String id : Content.GUNS.keySet()) choices.add(GunItem.stack(id));
        for (String id : Packs.get(p.serverLevel()).custom.keySet()) choices.add(GunItem.stack(id));
        for (Item item : List.of(Items.IRON_SWORD, Items.DIAMOND_SWORD, Items.IRON_AXE, Items.DIAMOND_AXE, Items.BOW, Items.CROSSBOW, Items.TRIDENT, Content.GRENADE.get())) choices.add(new ItemStack(item));
        var result = choices.get(p.getRandom().nextInt(choices.size())).copy();
        GunItem.prepare(p.serverLevel(),result);
        if (!Payment.room(p, result) || !me.cryo.zombieroolclassic.api.ClassicApi.tryPayment(p,me.cryo.zombieroolclassic.api.ClassicEvents.PurchaseKind.MYSTERY_BOX, ClassicMap.get(p.serverLevel()).boxPrice,result)) return;
        p.getInventory().add(result);
        p.serverLevel().playSound(null, pos, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 1, .8f);
        Match.tell(p, "Mystery Box : " + result.getHoverName().getString());
    }
    public static boolean punchable(ItemStack stack) {
        Item item = stack.getItem();
        return item instanceof GunItem || item instanceof SwordItem || item instanceof AxeItem || item instanceof BowItem || item instanceof CrossbowItem || item instanceof TridentItem;
    }
    public static void punch(ServerPlayer p, BlockPos pos) {
        if (!Match.get(p.serverLevel()).active || p.isSpectator()) return;
        if(!p.serverLevel().hasNeighborSignal(pos)){Match.tell(p,"Pack-a-Punch : courant redstone requis.");return;}
        var stack = p.getMainHandItem();
        if (!punchable(stack)) { Match.tell(p, "Tiens une arme pour l'améliorer."); return; }
        if (stack.getOrCreateTag().getBoolean("ClassicPunched")) { Match.tell(p, "Cette arme est déjà améliorée."); return; }
        if (!me.cryo.zombieroolclassic.api.ClassicApi.tryPayment(p,me.cryo.zombieroolclassic.api.ClassicEvents.PurchaseKind.PACK_A_PUNCH,ClassicMap.get(p.serverLevel()).punchPrice,stack)) return;
        stack.getOrCreateTag().putBoolean("ClassicPunched", true);
        if (!(stack.getItem() instanceof GunItem)) {
            if (stack.getItem() instanceof BowItem) stack.enchant(Enchantments.POWER_ARROWS, 5);
            else if (stack.getItem() instanceof CrossbowItem) { stack.enchant(Enchantments.QUICK_CHARGE, 3); stack.enchant(Enchantments.MULTISHOT, 1); }
            else stack.enchant(Enchantments.SHARPNESS, 5);
            stack.enchant(Enchantments.UNBREAKING, 3);
        }
        stack.setHoverName(net.minecraft.network.chat.Component.literal(stack.getHoverName().getString() + " [Pack-a-Punch]").withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE));
        p.getInventory().setChanged();
        p.serverLevel().playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1, 1);
    }
}
