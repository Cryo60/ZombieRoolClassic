package me.cryo.zombieroolclassic;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Smooth owner-only attraction. Attracted flesh phases through terrain, collection requires contact. */
public final class FleshAttraction {
    private static final net.minecraft.server.level.TicketType<net.minecraft.core.BlockPos> LOOT_TICKET=net.minecraft.server.level.TicketType.create("classic_loot",net.minecraft.core.BlockPos::compareTo,40);
    public static boolean phasing(ItemEntity item){
        if(!item.isNoGravity()||!(item.getItem().is(Items.ROTTEN_FLESH)||item.getItem().getItem() instanceof BonusItem))return false;
        // NoGravity is synchronized to clients; ownership is checked only on the server.
        if(item.level().isClientSide)return true;
        var tag=item.getPersistentData();if(item.getItem().getItem() instanceof BonusItem){for(var player:((ServerLevel)item.level()).players())if(player.isAlive()&&!player.isSpectator()&&Loadout.playing(player)&&Loadout.canCollect(player,item)&&player.distanceToSqr(item)<=25)return true;return false;}if(!tag.hasUUID("ClassicKillOwner"))return false;
        var owner=item.level().getPlayerByUUID(tag.getUUID("ClassicKillOwner"));
        return owner!=null&&owner.isAlive()&&!owner.isSpectator();
    }
    public static boolean pull(ItemEntity item,Player owner){
        var tag=item.getPersistentData();
        if(!item.getItem().is(Items.ROTTEN_FLESH)||!tag.hasUUID("ClassicKillOwner")||!tag.getUUID("ClassicKillOwner").equals(owner.getUUID())||!owner.isAlive()||owner.isSpectator()||owner.level()!=item.level())return false;
        Vec3 delta=owner.position().add(0,.5,0).subtract(item.position());double distance=delta.length();if(distance<.05){item.setNoGravity(false);return false;}
        // Distant kills keep moving toward the owner, including through terrain.
        item.setNoGravity(true);double maximum=Math.min(1.5,Math.max(.32,distance*.04));Vec3 speed=item.getDeltaMovement().scale(.72).add(delta.scale(maximum*.25/distance));if(speed.lengthSqr()>maximum*maximum)speed=speed.normalize().scale(maximum);
        item.setDeltaMovement(speed);item.hasImpulse=true;return true;
    }
    public static void tick(ServerLevel level){for(var entity:level.getAllEntities())if(entity instanceof ItemEntity item&&item.getPersistentData().hasUUID("ClassicKillOwner")){var player=level.getPlayerByUUID(item.getPersistentData().getUUID("ClassicKillOwner"));if(player==null||!pull(item,player))item.setNoGravity(false);else if(level.getGameTime()%20==0)level.getChunkSource().addRegionTicket(LOOT_TICKET,new net.minecraft.world.level.ChunkPos(item.blockPosition()),2,item.blockPosition());}}
}
