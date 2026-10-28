package me.cryo.zombieroolclassic;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.*;

public final class MarkerBlock extends TechnicalBlock {
    public final String kind;
    @Override public net.minecraft.world.InteractionResult use(BlockState state,Level level,BlockPos pos,net.minecraft.world.entity.player.Player player,net.minecraft.world.InteractionHand hand,net.minecraft.world.phys.BlockHitResult hit){if(player instanceof net.minecraft.server.level.ServerPlayer p&&player.isCreative()&&player.hasPermissions(2)){var setting=ClassicMap.get(p.serverLevel()).spawnerChannels.get(pos);Network.menu(p,"spawner:"+pos.getX()+":"+pos.getY()+":"+pos.getZ()+":"+(setting==null?"0":setting.getString("start"))+":"+(setting==null?"0":setting.getString("stop")));}return net.minecraft.world.InteractionResult.SUCCESS;}
    @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,net.minecraft.world.entity.LivingEntity placer,net.minecraft.world.item.ItemStack stack){
        super.setPlacedBy(level,pos,state,placer,stack);
        if(level instanceof ServerLevel server&&placer instanceof net.minecraft.server.level.ServerPlayer player&&player.isCreative()&&player.hasPermissions(2)&&!Match.get(server).active&&stack.hasTag()&&stack.getTag().contains("ClassicSpawnerChannels")){
            var settings=stack.getTag().getCompound("ClassicSpawnerChannels");
            try{Channels.configure(server,pos,settings.getString("start"),settings.getString("stop"));}catch(IllegalArgumentException ignored){}
        }
    }
    public MarkerBlock(String kind) { super(); this.kind = kind; }
    @Override public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (level instanceof ServerLevel server && old.getBlock() != this) ClassicMap.get(server).marker(kind, pos, true);
        super.onPlace(state, level, pos, old, moving);
    }
    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (level instanceof ServerLevel server && next.getBlock() != this) ClassicMap.get(server).marker(kind, pos, false);
        super.onRemove(state, level, pos, next, moving);
    }
}
