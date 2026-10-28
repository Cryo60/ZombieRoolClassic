package me.cryo.zombieroolclassic;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;

/** All mutations run on the server thread, after an interaction has been validated. */
public final class Payment {
    private Payment() {}
    public static boolean alternative(ItemStack stack) {
        return stack.is(Items.IRON_INGOT) || stack.is(Items.POTATO) || stack.is(Items.CARROT);
    }
    public static int count(ServerPlayer player, Item item) { return player.getInventory().countItem(item); }
    public static boolean pay(ServerPlayer player, int flesh) {
        if (flesh < 0) return false;
        if (flesh == 0) return true;
        if(Loadout.playing(player)){boolean paid=Loadout.pay(player,flesh);if(paid)paid(player);else Match.tell(player,"Pas assez de chair putréfiée.");return paid;}
        // Explicitly holding barter currency gives it priority.
        for (var hand : net.minecraft.world.InteractionHand.values()) {
            var held = player.getItemInHand(hand);
            if (alternative(held)) { held.shrink(1); player.getInventory().setChanged(); paid(player);return true; }
        }
        if (count(player, Items.ROTTEN_FLESH) >= flesh) { remove(player, Items.ROTTEN_FLESH, flesh);paid(player); return true; }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            var stack = player.getInventory().getItem(i);
            if (alternative(stack)) { stack.shrink(1); player.getInventory().setChanged();paid(player); return true; }
        }
        Match.tell(player, "Il faut " + flesh + " chairs putréfiées, ou 1 lingot de fer, patate ou carotte."); return false;
    }
    private static void paid(ServerPlayer player){player.serverLevel().playSound(null,player.blockPosition(),Content.BUY.get(),net.minecraft.sounds.SoundSource.PLAYERS,.6f,1);}
    public static void remove(ServerPlayer player, Item item, int amount) {
        for (int i = 0; i < player.getInventory().getContainerSize() && amount > 0; i++) {
            var stack = player.getInventory().getItem(i);
            if (stack.is(item)) { int n = Math.min(amount, stack.getCount()); stack.shrink(n); amount -= n; }
        }
        player.getInventory().setChanged();
    }
    public static boolean room(ServerPlayer player, ItemStack wanted) {
        int remaining = wanted.getCount();
        for (var stack : player.getInventory().items) {
            if (stack.isEmpty()) return true;
            if (ItemStack.isSameItemSameTags(stack, wanted)) remaining -= Math.max(0, stack.getMaxStackSize() - stack.getCount());
        }
        if (remaining <= 0) return true;
        Match.tell(player, "Libère une place dans ton inventaire."); return false;
    }
}
