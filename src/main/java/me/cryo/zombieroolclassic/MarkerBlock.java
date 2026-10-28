package me.cryo.zombieroolclassic;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.*;

public final class MarkerBlock extends Block {
    public final String kind;
    public MarkerBlock(String kind) { super(BlockBehaviour.Properties.of().strength(-1, 3600000).noCollission().noOcclusion()); this.kind = kind; }
    @Override public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (level instanceof ServerLevel server && old.getBlock() != this) ClassicMap.get(server).marker(kind, pos, true);
        super.onPlace(state, level, pos, old, moving);
    }
    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (level instanceof ServerLevel server && next.getBlock() != this) ClassicMap.get(server).marker(kind, pos, false);
        super.onRemove(state, level, pos, next, moving);
    }
}
