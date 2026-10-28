package me.cryo.zombieroolclassic;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import java.util.*;

public final class Interaction {
    private record Hold(BlockPos pos,long start,long refreshed){}
    private static final Map<UUID,Hold> HOLDS=new HashMap<>();
    public static void clear(ServerLevel level){level.players().forEach(p->HOLDS.remove(p.getUUID()));}
    public static BlockPos target(ServerPlayer p){var hit=p.pick(4.5,0,false);return hit instanceof BlockHitResult b&&hit.getType()==HitResult.Type.BLOCK?b.getBlockPos():null;}
    public static void use(ServerPlayer p,boolean held){
        if(!Loadout.playing(p)||p.isSpectator()||!p.isAlive())return;var pos=target(p);if(pos==null){HOLDS.remove(p.getUUID());return;}var level=p.serverLevel();
        if(Defense.repairable(level,pos)){pos=Defense.lower(level,pos);long now=level.getGameTime();var previous=HOLDS.get(p.getUUID());HOLDS.put(p.getUUID(),new Hold(pos,previous!=null&&previous.pos.equals(pos)&&now-previous.refreshed<=8?previous.start:now,now));return;}
        HOLDS.remove(p.getUUID());if(held)return;
        long now=p.level().getGameTime();if(now-p.getPersistentData().getLong("ClassicInteractAt")<5)return;p.getPersistentData().putLong("ClassicInteractAt",now);
        if(level.getBlockEntity(pos) instanceof ShopBlock.Data data&&level.getBlockState(pos).getBlock() instanceof ShopBlock shop)shop.purchase(p,pos,data);
        else if(Purchases.doubleChest(p,pos))MysteryBox.interact(p,pos);
        else if(level.getBlockState(pos).is(Blocks.ENCHANTING_TABLE))Purchases.punch(p,pos);
    }
    public static void release(ServerPlayer p){HOLDS.remove(p.getUUID());}
    public static int progress(ServerPlayer p){var h=HOLDS.get(p.getUUID());if(h==null)return 0;int duration=p.serverLevel().getBlockState(h.pos).is(Content.BARRICADE.get())?20:60;return (int)Math.min(60,(p.level().getGameTime()-h.start)*60/duration);}
    public static void tick(ServerPlayer p){var h=HOLDS.get(p.getUUID());if(h==null)return;long now=p.level().getGameTime();BlockPos target=target(p);if(p.isSpectator()||!p.isAlive()||now-h.refreshed>8||target==null||!Defense.lower(p.serverLevel(),target).equals(h.pos)||!Defense.repairable(p.serverLevel(),h.pos)){HOLDS.remove(p.getUUID());return;}int duration=p.serverLevel().getBlockState(h.pos).is(Content.BARRICADE.get())?20:60;if(now-h.start>=duration){Defense.repair(p,h.pos);HOLDS.put(p.getUUID(),new Hold(h.pos,now,h.refreshed));}}
    public static void grenade(ServerPlayer p){if(!Loadout.playing(p)||p.isSpectator()||p.getCooldowns().isOnCooldown(Content.GRENADE.get()))return;if(Loadout.grenade(p)){ClassicExplosive.launch(p,false,16);p.getCooldowns().addCooldown(Content.GRENADE.get(),12);}}
}
