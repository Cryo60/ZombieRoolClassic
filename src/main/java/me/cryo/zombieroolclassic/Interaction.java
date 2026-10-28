package me.cryo.zombieroolclassic;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import java.util.*;

public final class Interaction {
    private enum Kind { REPAIR, SHOP, PUNCH }
    private record Hold(BlockPos pos,Kind kind,long start,long refreshed,int duration){}
    private static final Map<UUID,Hold> HOLDS=new HashMap<>();
    private static final Set<UUID> COMPLETED=new HashSet<>();
    public static void clear(ServerLevel level){level.players().forEach(p->release(p));}
    public static BlockPos target(ServerPlayer p){var hit=p.pick(4.5,1,false);return hit instanceof BlockHitResult b&&hit.getType()==HitResult.Type.BLOCK?b.getBlockPos():null;}
    private static Kind kind(ServerPlayer p,BlockPos pos){var level=p.serverLevel();if(Defense.repairable(level,pos))return Kind.REPAIR;if(level.getBlockEntity(pos) instanceof ShopBlock.Data)return Kind.SHOP;if(level.getBlockState(pos).is(Blocks.ENCHANTING_TABLE))return Kind.PUNCH;return null;}
    public static void use(ServerPlayer p,boolean held){
        if(!Loadout.playing(p)||p.isSpectator()||!p.isAlive())return;
        var pos=target(p);if(pos==null){HOLDS.remove(p.getUUID());return;}
        if(COMPLETED.contains(p.getUUID()))return;
        if(Purchases.doubleChest(p,pos)){if(!held){MysteryBox.interact(p,pos);COMPLETED.add(p.getUUID());}return;}
        var kind=kind(p,pos);if(kind==null){HOLDS.remove(p.getUUID());return;}
        if(kind!=Kind.REPAIR){
            HOLDS.remove(p.getUUID());if(held)return;
            if(kind==Kind.SHOP&&p.serverLevel().getBlockEntity(pos) instanceof ShopBlock.Data data&&data.getBlockState().getBlock() instanceof ShopBlock block)block.purchase(p,pos,data);
            else if(kind==Kind.PUNCH)Purchases.punch(p,pos);
            COMPLETED.add(p.getUUID());return;
        }
        if(kind==Kind.REPAIR)pos=Defense.lower(p.serverLevel(),pos);
        int duration=kind==Kind.REPAIR?(p.serverLevel().getBlockState(pos).is(Content.BARRICADE.get())?20:60):20;
        long now=p.level().getGameTime();var old=HOLDS.get(p.getUUID());
        HOLDS.put(p.getUUID(),new Hold(pos,kind,old!=null&&old.kind==kind&&old.pos.equals(pos)&&now-old.refreshed<=12?old.start:now,now,duration));
    }
    public static void release(ServerPlayer p){HOLDS.remove(p.getUUID());COMPLETED.remove(p.getUUID());}
    public static boolean holding(ServerPlayer p){return HOLDS.containsKey(p.getUUID());}
    public static int progress(ServerPlayer p){var hold=HOLDS.get(p.getUUID());return hold==null?0:(int)Math.min(1000,Math.max(0,p.level().getGameTime()-hold.start)*1000/hold.duration);}
    public static void tick(ServerPlayer p){
        var h=HOLDS.get(p.getUUID());if(h==null)return;long now=p.level().getGameTime();var pos=target(p);
        if(!Loadout.playing(p)||p.isSpectator()||!p.isAlive()||now-h.refreshed>12||pos==null||!(h.kind==Kind.REPAIR?Defense.lower(p.serverLevel(),pos):pos).equals(h.pos)||kind(p,pos)!=h.kind){HOLDS.remove(p.getUUID());return;}
        if(now-h.start<h.duration)return;
        switch(h.kind){
            case REPAIR -> {Defense.repair(p,h.pos);if(Defense.repairable(p.serverLevel(),h.pos))HOLDS.put(p.getUUID(),new Hold(h.pos,h.kind,now,h.refreshed,h.duration));else HOLDS.remove(p.getUUID());}
            case SHOP -> {if(p.serverLevel().getBlockEntity(h.pos) instanceof ShopBlock.Data data&&data.getBlockState().getBlock() instanceof ShopBlock block)block.purchase(p,h.pos,data);HOLDS.remove(p.getUUID());COMPLETED.add(p.getUUID());}
            case PUNCH -> {Purchases.punch(p,h.pos);HOLDS.remove(p.getUUID());COMPLETED.add(p.getUUID());}
        }
    }
    public static String prompt(ServerPlayer p){
        if(!Loadout.playing(p)||p.isSpectator())return "";var pos=target(p);if(pos==null)return "";var level=p.serverLevel();var state=level.getBlockState(pos);
        if(Defense.repairable(level,pos))return "Press & hold [F] to Rebuild Barrier";
        if(level.getBlockEntity(pos) instanceof ShopBlock.Data data&&state.getBlock() instanceof ShopBlock block){
            if(!block.weapon)return "Press [F] to Open Door [Cost: "+data.price+"]";
            if(data.item.isEmpty())return "No weapon configured";
            var owned=Loadout.owned(p,data.item);int cost=data.price+(!owned.isEmpty()&&owned.getOrCreateTag().getBoolean("ClassicPunched")?ClassicMap.get(level).punchPrice:0);
            String name=data.item.getItem() instanceof GunItem?GunItem.spec(level,data.item).name():data.item.getHoverName().getString();
            return "Press [F] to "+(owned.isEmpty()?"buy "+name:"refill "+name)+" [Cost: "+cost+"]";
        }
        if(Purchases.doubleChest(p,pos))return MysteryBox.prompt(p,pos);
        if(state.is(Blocks.ENCHANTING_TABLE))return level.hasNeighborSignal(pos)?"Press [F] to buy Pack A Punch Upgrade [Cost: "+ClassicMap.get(level).punchPrice+"]":"Pack A Punch requires power";
        return "";
    }
    public static void grenade(ServerPlayer p){if(!Loadout.playing(p)||p.isSpectator()||p.getCooldowns().isOnCooldown(Content.GRENADE.get()))return;if(Loadout.grenade(p)){ClassicExplosive.launch(p,false,16);p.getCooldowns().addCooldown(Content.GRENADE.get(),12);}}
}
