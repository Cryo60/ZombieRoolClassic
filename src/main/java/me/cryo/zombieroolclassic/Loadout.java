package me.cryo.zombieroolclassic;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;

/** Server-owned match inventory. Two weapon slots, or three with Mule Kick. */
public final class Loadout {
    private static final java.util.UUID MATCH_HEALTH=java.util.UUID.fromString("023d39c6-6e74-4a11-876b-e05395ff4f06");
    public static void applyHealth(ServerPlayer p){var health=p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);health.removeModifier(MATCH_HEALTH);health.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(MATCH_HEALTH,"Classic starting health",-14,net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION));p.setHealth(Math.min(p.getHealth(),p.getMaxHealth()));}
    public static void clearHealth(ServerPlayer p){p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).removeModifier(MATCH_HEALTH);}
    public static boolean canCollect(net.minecraft.world.entity.player.Player player,net.minecraft.world.entity.item.ItemEntity item){var tag=item.getPersistentData();return !tag.hasUUID("ClassicKillOwner")||tag.getUUID("ClassicKillOwner").equals(player.getUUID());}
    public static CompoundTag data(ServerPlayer p){var root=p.getPersistentData();if(!root.contains("ClassicLoadout"))root.put("ClassicLoadout",new CompoundTag());return root.getCompound("ClassicLoadout");}
    public static boolean playing(ServerPlayer p){return Match.get(p.serverLevel()).active&&Match.get(p.serverLevel()).participants.contains(p.getUUID());}
    public static void reset(ServerPlayer p){Perks.clear(p);applyHealth(p);var d=data(p);d.putInt("flesh",0);d.putInt("grenades",4);d.putInt("arrows",48);for(String key:java.util.List.of("iron","potato","carrot"))d.putInt(key,0);}
    public static int wallet(ServerPlayer p){return data(p).getInt("flesh");}
    public static void credit(ServerPlayer p,int count){data(p).putInt("flesh",(int)Math.min(1000000L,Math.max(0L,(long)wallet(p)+count)));}
    public static int grenades(ServerPlayer p){return data(p).getInt("grenades");}
    public static boolean grenade(ServerPlayer p){if(grenades(p)<=0)return false;data(p).putInt("grenades",grenades(p)-1);return true;}
    public static void wave(ServerPlayer p){data(p).putInt("grenades",Math.min(4,grenades(p)+1));}
    public static boolean pay(ServerPlayer p,int price){var d=data(p);for(String key:java.util.List.of("iron","potato","carrot"))if(d.getInt(key)>0){d.putInt(key,d.getInt(key)-1);return true;}if(wallet(p)<price)return false;credit(p,-price);return true;}
    private static String barterKey(ItemStack stack) {
        return stack.is(Items.IRON_INGOT) ? "iron" : stack.is(Items.POTATO) ? "potato" : stack.is(Items.CARROT) ? "carrot" : null;
    }
    public static boolean absorbDrop(ServerPlayer player, net.minecraft.world.entity.item.ItemEntity drop) {
        return (barterKey(drop.getItem()) == null || drop.getPersistentData().hasUUID("ClassicKillOwner"))
                && canCollect(player, drop) && absorb(player, drop.getItem());
    }
    public static boolean absorb(ServerPlayer p,ItemStack stack){
        String barter=barterKey(stack);
        if(stack.is(Items.ROTTEN_FLESH))credit(p,stack.getCount());else if(barter!=null)data(p).putInt(barter,Math.min(9999,data(p).getInt(barter)+stack.getCount()));
        else if(stack.is(Content.GRENADE.get()))data(p).putInt("grenades",Math.min(4,grenades(p)+stack.getCount()));
        else if(stack.is(Items.ARROW))data(p).putInt("arrows",Math.min(384,data(p).getInt("arrows")+stack.getCount()));else return false;
        stack.setCount(0);return true;
    }
    public static int capacity(ServerPlayer p){return Perks.has(p,Perks.Kind.MULE_KICK)?3:2;}
    public static int clientCapacity(){return (ClientState.perks&1<<Perks.Kind.MULE_KICK.ordinal())!=0?3:2;}
    public static int freeSlot(ServerPlayer p){for(int i=0;i<capacity(p);i++)if(p.getInventory().getItem(i).isEmpty())return i;return -1;}
    public static void give(ServerPlayer p,ItemStack stack){var copy=stack.copy();if(absorb(p,copy))return;GunItem.prepare(p.serverLevel(),copy);VanillaArsenal.prepare(copy);int slot=freeSlot(p);if(slot<0)slot=Math.max(0,Math.min(capacity(p)-1,p.getInventory().selected));p.getInventory().setItem(slot,copy);p.getInventory().selected=slot;}
    public static ItemStack owned(ServerPlayer p,ItemStack configured){for(int i=0;i<capacity(p);i++){var stack=p.getInventory().getItem(i);if(stack.getItem() instanceof GunItem&&configured.getItem() instanceof GunItem){if(GunItem.identity(stack).equals(GunItem.identity(configured)))return stack;}else if(stack.is(configured.getItem()))return stack;}return ItemStack.EMPTY;}
    public static void enforce(ServerPlayer p){
        if(!playing(p))return;int slots=capacity(p);
        if(p.getInventory().selected>=slots){p.getInventory().selected=p.getInventory().selected==8?slots-1:0;p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(p.getInventory().selected));}
        for(int i=0;i<slots;i++){var held=p.getInventory().getItem(i);if(!held.isEmpty()){absorb(p,held);VanillaArsenal.prepare(held);}}
        for(int i=slots;i<p.getInventory().getContainerSize();i++){var stack=p.getInventory().getItem(i);if(stack.isEmpty())continue;int free=freeSlot(p);if(!absorb(p,stack)&&i<36&&free>=0)p.getInventory().setItem(free,stack.copy());p.getInventory().setItem(i,ItemStack.EMPTY);}
        if(Perks.has(p,Perks.Kind.PHD_FLOPPER))p.clearFire();
        p.getFoodData().setFoodLevel(20);p.getFoodData().setSaturation(5);
    }
}
