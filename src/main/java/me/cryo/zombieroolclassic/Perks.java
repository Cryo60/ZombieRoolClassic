package me.cryo.zombieroolclassic;

import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.network.chat.Component;

/** Match-scoped, server-owned perk effects. Attribute modifiers never change base values. */
public final class Perks {
    public enum Kind {
        JUGGERNOG("juggernog",25), DOUBLE_TAP("double_tap",20), SPEED_COLA("speed_cola",30), PHD_FLOPPER("phd_flopper",20), VULTURE_AID("vulture_aid",30), MULE_KICK("mule_kick",30);
        public final String id; public final int price;
        Kind(String id,int price){this.id=id;this.price=price;}
        public Component title(){return Component.translatable("perk.zombierool_classic."+id);}
    }
    private static final UUID HEALTH=UUID.fromString("ab86fd43-b698-4336-b1ca-a34f1bd72fa1"), SPEED=UUID.fromString("ab86fd43-b698-4336-b1ca-a34f1bd72fa2");
    public static boolean has(ServerPlayer p,Kind kind){return Loadout.playing(p)&&!p.isSpectator()&& (mask(p)&1<<kind.ordinal())!=0;}
    public static int price(net.minecraft.server.level.ServerLevel l,Kind kind){return ClassicMap.get(l).perkPrices.getOrDefault(kind.id,kind.price);}
    public static int mask(ServerPlayer p){return Loadout.data(p).getInt("perks");}
    public static boolean grant(ServerPlayer p,Kind kind){
        if(!Loadout.playing(p)||has(p,kind)||p.isSpectator())return false;
        Loadout.data(p).putInt("perks",mask(p)|1<<kind.ordinal());
        if(kind==Kind.JUGGERNOG){var a=p.getAttribute(Attributes.MAX_HEALTH);a.removeModifier(HEALTH);a.addTransientModifier(new AttributeModifier(HEALTH,"Classic Juggernog",6,AttributeModifier.Operation.ADDITION));p.setHealth(Math.min(p.getMaxHealth(),p.getHealth()+6));}
        if(kind==Kind.SPEED_COLA){var a=p.getAttribute(Attributes.MOVEMENT_SPEED);a.removeModifier(SPEED);a.addTransientModifier(new AttributeModifier(SPEED,"Classic Speed Cola",.2,AttributeModifier.Operation.MULTIPLY_TOTAL));}
        return true;
    }
    public static int reloadTicks(ServerPlayer p,int ticks){return has(p,Kind.SPEED_COLA)?Math.max(1,Math.round(ticks*.65f)):ticks;}
    public static void clear(ServerPlayer p){if(Loadout.playing(p)&&(mask(p)&1<<Kind.MULE_KICK.ordinal())!=0){p.getInventory().setItem(2,net.minecraft.world.item.ItemStack.EMPTY);if(p.getInventory().selected==2)p.getInventory().selected=0;}Loadout.data(p).putInt("perks",0);p.getAttribute(Attributes.MAX_HEALTH).removeModifier(HEALTH);p.getAttribute(Attributes.MOVEMENT_SPEED).removeModifier(SPEED);if(p.isAlive())p.setHealth(Math.min(p.getHealth(),p.getMaxHealth()));}
}
