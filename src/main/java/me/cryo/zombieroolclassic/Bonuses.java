package me.cryo.zombieroolclassic;

import java.util.*;
import net.minecraft.server.level.*;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.LivingEntity;

/** Shared match bonuses; expiration is based on server ticks, never client time. */
public final class Bonuses {
    public static final int DROP_LIFETIME=30*20;
    public static void tick(ServerLevel level){
        for(var entity:level.getAllEntities())if(entity instanceof ItemEntity item&&item.getItem().getItem() instanceof BonusItem){
            var tag=item.getPersistentData();if(!tag.contains("ClassicBonusExpires"))tag.putLong("ClassicBonusExpires",level.getGameTime()+DROP_LIFETIME);
            if(level.getGameTime()>=tag.getLong("ClassicBonusExpires")){item.discard();continue;}
            ServerPlayer nearest=null;double distance=25;
            for(var player:level.players())if(player.isAlive()&&!player.isSpectator()&&Loadout.playing(player)&&Loadout.canCollect(player,item)){double d=player.distanceToSqr(item);if(d<distance){distance=d;nearest=player;}}
            if(nearest!=null){var delta=nearest.position().add(0,.4,0).subtract(item.position());if(delta.lengthSqr()>.04){item.setNoGravity(true);var speed=item.getDeltaMovement().scale(.6).add(delta.normalize().scale(.04));if(speed.lengthSqr()>.12*.12)speed=speed.normalize().scale(.12);item.setDeltaMovement(speed);item.hasImpulse=true;}}else item.setNoGravity(false);
        }
    }
    public enum Kind { DOUBLE_POINTS, INSTANT_KILL, NUKE, MAX_AMMO;
        public String id(){return name().toLowerCase(Locale.ROOT);}
    }
    private static final Map<ServerLevel,EnumMap<Kind,Long>> ACTIVE=new WeakHashMap<>();
    public static void clear(ServerLevel l){ACTIVE.remove(l);}
    public static int remaining(ServerLevel l,Kind k){return (int)Math.max(0,Math.min(72000,ACTIVE.getOrDefault(l,new EnumMap<>(Kind.class)).getOrDefault(k,0L)-l.getGameTime()));}
    public static void activate(ServerLevel level,Kind kind,int seconds){
        var match=Match.get(level);if(!match.active)return;
        if(kind==Kind.DOUBLE_POINTS||kind==Kind.INSTANT_KILL)ACTIVE.computeIfAbsent(level,l->new EnumMap<>(Kind.class)).put(kind,level.getGameTime()+Math.max(1,Math.min(3600,seconds))*20L);
        if(kind==Kind.NUKE){
            var victims=new ArrayList<LivingEntity>();for(var e:level.getAllEntities())if(Content.enemy(e)&&e instanceof LivingEntity living&&living.isAlive())victims.add(living);
            for(var enemy:victims){enemy.invulnerableTime=0;enemy.hurt(level.damageSources().genericKill(),Float.MAX_VALUE/4);}
            for(var p:level.players())if(match.participants.contains(p.getUUID()))Loadout.credit(p,20);
        }
        if(kind==Kind.MAX_AMMO)for(var p:level.players())if(match.participants.contains(p.getUUID())){
            for(int slot=0;slot<p.getInventory().getContainerSize();slot++){var stack=p.getInventory().getItem(slot);GunItem.refill(p,stack);if(stack.isDamageableItem())stack.setDamageValue(0);}
            p.getInventory().setChanged();
            Loadout.data(p).putInt("arrows",48);Loadout.data(p).putInt("grenades",4);
        }
        for(var p:level.players())if(match.participants.contains(p.getUUID())){p.playNotifySound(net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP,net.minecraft.sounds.SoundSource.PLAYERS,.7f,1);Network.inventory(p);}
    }
    public static boolean ammoBag(ServerPlayer p){
        var held=p.getMainHandItem();
        if(held.getItem() instanceof GunItem){var spec=GunItem.spec(p.level(),held);int reserve=GunItem.reserve(held,spec);if(reserve>=spec.magazine()*6)return false;held.getOrCreateTag().putInt("ClassicReserve",Math.min(spec.magazine()*6,reserve+spec.magazine()));return true;}
        boolean restored=false;
        if(held.getItem() instanceof BowItem||held.getItem() instanceof CrossbowItem){int arrows=Loadout.data(p).getInt("arrows");if(arrows<48){Loadout.data(p).putInt("arrows",Math.min(48,arrows+8));restored=true;}}
        if(held.isDamageableItem()&&held.getDamageValue()>0){held.setDamageValue(Math.max(0,held.getDamageValue()-10));p.getInventory().setChanged();restored=true;}
        return restored;
    }

    public static ItemEntity drop(LivingEntity mob,Item item,ServerPlayer owner){var e=new ItemEntity(mob.level(),mob.getX(),mob.getY()+.3,mob.getZ(),new ItemStack(item));e.setDefaultPickUpDelay();if(owner!=null){e.getPersistentData().putUUID("ClassicKillOwner",owner.getUUID());e.setTarget(owner.getUUID());}e.getPersistentData().putLong("ClassicBonusExpires",mob.level().getGameTime()+DROP_LIFETIME);e.setGlowingTag(true);return e;}
    public static boolean pickup(ServerPlayer p,ItemEntity entity){
        if(!(entity.getItem().getItem() instanceof BonusItem item))return false;
        if(!Loadout.playing(p)||p.isSpectator())return true;
        if(item.kind==null&&!ammoBag(p))return true;
        if(item.kind!=null)activate(p.serverLevel(),item.kind,30);
        p.take(entity,1);entity.discard();return true;
    }
}
