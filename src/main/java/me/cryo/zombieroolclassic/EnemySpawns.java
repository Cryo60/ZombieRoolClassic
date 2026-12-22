package me.cryo.zombieroolclassic;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;

/** Technical markers have no collision, so their own cell can supply headroom. */
public final class EnemySpawns {
    public static boolean place(ServerLevel level,Mob mob,BlockPos point){
        level.getChunkAt(point);
        if(!(level.getBlockState(point).getBlock() instanceof MarkerBlock marker)||!marker.kind.equals(mob instanceof ClassicSpider?"spider":"zombie"))return false;
        for(int offset:new int[]{1,0}){
            mob.moveTo(point.getX()+.5,point.getY()+offset,point.getZ()+.5,0,0);
            if(level.noCollision(mob))return true;
        }
        return false;
    }
    public static int report(net.minecraft.commands.CommandSourceStack source){
        var level=source.getLevel();var map=ClassicMap.get(level);map.refreshMarkers(level);int count=0;
        for(String kind:java.util.List.of("zombie","spider"))for(var point:java.util.List.copyOf(map.positions(kind))){
            boolean active=Channels.active(level,point);var mob=kind.equals("spider")?Content.SPIDER.get().create(level):Content.ZOMBIE.get().create(level);
            boolean fits=mob!=null&&place(level,mob,point);var setting=map.spawnerChannels.get(point);
            String start=setting==null?"0":setting.getString("start"),stop=setting==null?"0":setting.getString("stop");
            var state=net.minecraft.network.chat.Component.translatable(!fits?"zrc.spawner.blocked":!active?"zrc.spawner.locked":mob.getY()==point.getY()?"zrc.spawner.ready_lower":"zrc.spawner.ready");
            source.sendSuccess(()->net.minecraft.network.chat.Component.translatable("zrc.spawner.report",kind,point.getX(),point.getY(),point.getZ(),start,stop,state),false);
            if(mob!=null)mob.discard();count++;
        }
        if(count==0)source.sendSuccess(()->net.minecraft.network.chat.Component.translatable("zrc.spawner.none"),false);
        return count;
    }
}
