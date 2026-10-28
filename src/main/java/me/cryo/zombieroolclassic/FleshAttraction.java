package me.cryo.zombieroolclassic;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Owner-only movement through ordinary item physics; collection still happens on contact. */
public final class FleshAttraction {
    public static boolean pull(ItemEntity item,Player owner){
        var tag=item.getPersistentData();
        if(!item.getItem().is(Items.ROTTEN_FLESH)||!tag.hasUUID("ClassicKillOwner")||!tag.getUUID("ClassicKillOwner").equals(owner.getUUID())||!owner.isAlive()||owner.isSpectator()||owner.level()!=item.level())return false;
        Vec3 delta=owner.position().add(0,.2,0).subtract(item.position());double distance=delta.length();if(distance>12||distance<.05)return false;
        Vec3 speed=item.getDeltaMovement().scale(.8).add(delta.scale(.045/distance));if(speed.lengthSqr()>.25*.25)speed=speed.normalize().scale(.25);
        item.setDeltaMovement(speed);item.hasImpulse=true;return true;
    }
    public static void tick(ServerLevel level){for(var entity:level.getAllEntities())if(entity instanceof ItemEntity item&&item.getPersistentData().hasUUID("ClassicKillOwner")){var player=level.getPlayerByUUID(item.getPersistentData().getUUID("ClassicKillOwner"));if(player!=null)pull(item,player);}}
}
