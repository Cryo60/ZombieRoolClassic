package me.cryo.zombieroolclassic;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import java.util.Collections;
import java.util.Set;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid=Content.ID)
public class MultiReceptorState {
    public static void updateActivator(Level level,String key,BlockPos pos,boolean powered){
        if(level instanceof ServerLevel server)setActivated(level,key,MultiReceptorSavedData.get(server).updateActivator(key,pos,powered));
    }
    public static void removeActivator(Level level,String key,BlockPos pos){
        if(level instanceof ServerLevel server)setActivated(level,key,MultiReceptorSavedData.get(server).removeActivator(key,pos));
    }
    public static void refreshInputs(ServerLevel level){
        var data=MultiReceptorSavedData.get(level);
        for(String key:data.channels())for(BlockPos pos:data.getActivatorPositions(key))if(level.hasChunkAt(pos)){
            if(level.getBlockState(pos).getBlock() instanceof AlphaActivatorBlock activator)updateActivator(level,activator.signalChannel(),pos,level.hasNeighborSignal(pos));
            else removeActivator(level,key,pos);
        }
    }
    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void loadSignals(net.minecraftforge.event.level.ChunkEvent.Load event){
        if(!(event.getLevel() instanceof ServerLevel level)||!(event.getChunk() instanceof net.minecraft.world.level.chunk.LevelChunk chunk))return;
        level.getServer().tell(new net.minecraft.server.TickTask(level.getServer().getTickCount()+1,()->{
            if(!level.hasChunkAt(chunk.getPos().getWorldPosition()))return;
            for(int section=0;section<chunk.getSections().length;section++){
                var states=chunk.getSections()[section];
                if(!states.getStates().maybeHas(s->s.getBlock() instanceof AlphaActivatorBlock||s.getBlock() instanceof AlphaReceptorBlock))continue;
                int y0=level.getMinBuildHeight()+section*16;
                for(int x=0;x<16;x++)for(int y=0;y<16;y++)for(int z=0;z<16;z++){
                    var state=states.getBlockState(x,y,z);var pos=new BlockPos(chunk.getPos().getMinBlockX()+x,y0+y,chunk.getPos().getMinBlockZ()+z);
                    if(state.getBlock() instanceof AlphaActivatorBlock activator)updateActivator(level,activator.signalChannel(),pos,level.hasNeighborSignal(pos));
                    else if(state.getBlock() instanceof AlphaReceptorBlock receptor){registerReceptor(level,receptor.signalChannel(),pos);notifyReceptors(level,receptor.signalChannel());}
                }
            }
        }));
    }

    public static void setActivated(Level level, String key, boolean activated) {
        if (level instanceof ServerLevel sl) {
            boolean changed=isActivated(level,key)!=activated;
            MultiReceptorSavedData.get(sl).setActivated(key, activated);
            if(changed)notifyReceptors(level,key);
        }
    }
    public static void notifyReceptors(Level level,String key){
        for(BlockPos pos:getReceptorPositions(level,key))if(level.hasChunkAt(pos)){
            var state=level.getBlockState(pos);var block=state.getBlock();
            if(!(block instanceof AlphaReceptorBlock))continue;
            boolean powered=isActivated(level,key);
            if(state.getValue(AlphaReceptorBlock.POWERED)!=powered)level.setBlock(pos,state.setValue(AlphaReceptorBlock.POWERED,powered),3);
            level.updateNeighborsAt(pos,block);
            for(var direction:net.minecraft.core.Direction.values())level.updateNeighborsAt(pos.relative(direction),block);
        }
    }
    public static void reset(Level level){
        if(level instanceof ServerLevel server)for(String key:MultiReceptorSavedData.get(server).channels()){
            setActivated(level,key,false);notifyReceptors(level,key);
        }
    }

    public static boolean isActivated(Level level, String key) {
        if (level instanceof ServerLevel sl) {
            return MultiReceptorSavedData.get(sl).isActivated(key);
        }
        return false;
    }

    public static void registerReceptor(Level level, String key, BlockPos pos) {
        if (level instanceof ServerLevel sl) {
            MultiReceptorSavedData.get(sl).registerReceptor(key, pos);
        }
    }

    public static void unregisterReceptor(Level level, String key, BlockPos pos) {
        if (level instanceof ServerLevel sl) {
            MultiReceptorSavedData.get(sl).unregisterReceptor(key, pos);
        }
    }

    public static Set<BlockPos> getReceptorPositions(Level level, String key) {
        if (level instanceof ServerLevel sl) {
            return MultiReceptorSavedData.get(sl).getReceptorPositions(key);
        }
        return Collections.emptySet();
    }
}
