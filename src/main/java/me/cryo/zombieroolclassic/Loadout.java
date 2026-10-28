package me.cryo.zombieroolclassic;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;

/** Server-owned match inventory. Only hotbar indices 0 and 1 contain weapons. */
public final class Loadout {
    public static boolean canCollect(net.minecraft.world.entity.player.Player player,net.minecraft.world.entity.item.ItemEntity item){var tag=item.getPersistentData();return !tag.hasUUID("ClassicKillOwner")||tag.getUUID("ClassicKillOwner").equals(player.getUUID());}
    public static CompoundTag data(ServerPlayer p){var root=p.getPersistentData();if(!root.contains("ClassicLoadout"))root.put("ClassicLoadout",new CompoundTag());return root.getCompound("ClassicLoadout");}
    public static boolean playing(ServerPlayer p){return Match.get(p.serverLevel()).active&&Match.get(p.serverLevel()).participants.contains(p.getUUID());}
    public static void reset(ServerPlayer p){var d=data(p);d.putInt("flesh",0);d.putInt("grenades",4);d.putInt("arrows",48);for(String key:java.util.List.of("iron","potato","carrot"))d.putInt(key,0);}
    public static int wallet(ServerPlayer p){return data(p).getInt("flesh");}
    public static void credit(ServerPlayer p,int count){data(p).putInt("flesh",Math.min(1000000,Math.max(0,wallet(p)+count)));}
    public static int grenades(ServerPlayer p){return data(p).getInt("grenades");}
    public static boolean grenade(ServerPlayer p){if(grenades(p)<=0)return false;data(p).putInt("grenades",grenades(p)-1);return true;}
    public static void wave(ServerPlayer p){data(p).putInt("grenades",Math.min(4,grenades(p)+1));
        var old=p.getInventory().getItem(0);if(!(old.getItem() instanceof GunItem g&&g.id.equals("pistol"))&&p.getInventory().getItem(1).isEmpty())p.getInventory().setItem(1,old.copy());
        var pistol=GunItem.stack("pistol");GunItem.prepare(p.serverLevel(),pistol);p.getInventory().setItem(0,pistol);}
    public static boolean pay(ServerPlayer p,int price){var d=data(p);for(String key:java.util.List.of("iron","potato","carrot"))if(d.getInt(key)>0){d.putInt(key,d.getInt(key)-1);return true;}if(wallet(p)<price)return false;credit(p,-price);return true;}
    public static boolean absorb(ServerPlayer p,ItemStack stack){
        String barter=stack.is(Items.IRON_INGOT)?"iron":stack.is(Items.POTATO)?"potato":stack.is(Items.CARROT)?"carrot":null;
        if(stack.is(Items.ROTTEN_FLESH))credit(p,stack.getCount());else if(barter!=null)data(p).putInt(barter,Math.min(9999,data(p).getInt(barter)+stack.getCount()));
        else if(stack.is(Content.GRENADE.get()))data(p).putInt("grenades",Math.min(4,grenades(p)+stack.getCount()));
        else if(stack.is(Items.ARROW))data(p).putInt("arrows",Math.min(384,data(p).getInt("arrows")+stack.getCount()));else return false;
        stack.setCount(0);return true;
    }
    public static void give(ServerPlayer p,ItemStack stack){var copy=stack.copy();GunItem.prepare(p.serverLevel(),copy);int slot=p.getInventory().getItem(0).isEmpty()?0:p.getInventory().getItem(1).isEmpty()?1:Math.min(1,p.getInventory().selected);p.getInventory().setItem(slot,copy);p.getInventory().selected=slot;}
    public static ItemStack owned(ServerPlayer p,ItemStack configured){for(int i=0;i<2;i++){var stack=p.getInventory().getItem(i);if(stack.getItem() instanceof GunItem&&configured.getItem() instanceof GunItem){if(GunItem.identity(stack).equals(GunItem.identity(configured)))return stack;}else if(stack.is(configured.getItem()))return stack;}return ItemStack.EMPTY;}
    public static void enforce(ServerPlayer p){if(!playing(p))return;if(p.getInventory().selected>1){p.getInventory().selected=p.getInventory().selected==8?1:0;p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(p.getInventory().selected));}
        for(int i=0;i<2;i++){var held=p.getInventory().getItem(i);if(!held.isEmpty())absorb(p,held);}
        for(int i=2;i<p.getInventory().getContainerSize();i++){var stack=p.getInventory().getItem(i);if(stack.isEmpty())continue;if(!absorb(p,stack)&&i<36&&p.getInventory().getItem(1).isEmpty())p.getInventory().setItem(1,stack.copy());p.getInventory().setItem(i,ItemStack.EMPTY);}
        p.getFoodData().setFoodLevel(20);p.getFoodData().setSaturation(5);}
}
