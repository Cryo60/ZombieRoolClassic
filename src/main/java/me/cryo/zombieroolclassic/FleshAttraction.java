package me.cryo.zombieroolclassic;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Smooth owner-only attraction. Attracted flesh phases through terrain, collection requires contact. */
public final class FleshAttraction {
    public static boolean phasing(ItemEntity item){
        if(!item.isNoGravity()||!item.getItem().is(Items.ROTTEN_FLESH))return false;
        // NoGravity is synchronized to clients; ownership is checked only on the server.
        if(item.level().isClientSide)return true;
        var tag=item.getPersistentData();if(!tag.hasUUID("ClassicKillOwner"))return false;
        var owner=item.level().getPlayerByUUID(tag.getUUID("ClassicKillOwner"));
        return owner!=null&&owner.isAlive()&&!owner.isSpectator()&&owner.distanceToSqr(item)<=144;
    }
    public static boolean pull(ItemEntity item,Player owner){
        var tag=item.getPersistentData();
        if(!item.getItem().is(Items.ROTTEN_FLESH)||!tag.hasUUID("ClassicKillOwner")||!tag.getUUID("ClassicKillOwner").equals(owner.getUUID())||!owner.isAlive()||owner.isSpectator()||owner.level()!=item.level())return false;
        Vec3 delta=owner.position().add(0,.5,0).subtract(item.position());double distance=delta.length();if(distance>12||distance<.05){item.setNoGravity(false);return false;}
        // Gravity and terrain collision are suspended only while an owner is in range.
        item.setNoGravity(true);Vec3 speed=item.getDeltaMovement().scale(.72).add(delta.scale(.08/distance));if(speed.lengthSqr()>.32*.32)speed=speed.normalize().scale(.32);
        item.setDeltaMovement(speed);item.hasImpulse=true;return true;
    }
    public static void tick(ServerLevel level){for(var entity:level.getAllEntities())if(entity instanceof ItemEntity item&&item.getPersistentData().hasUUID("ClassicKillOwner")){var player=level.getPlayerByUUID(item.getPersistentData().getUUID("ClassicKillOwner"));if(player==null||!pull(item,player))item.setNoGravity(false);}}
}
