package me.cryo.zombieroolclassic;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.shapes.*;

/** Invisible wall; mapper visibility is independent of entity collision. */
public final class RestrictBlock extends TechnicalBlock {
    public RestrictBlock() { super(true); }
    @Override public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if(context instanceof EntityCollisionContext c&&c.getEntity() instanceof net.minecraft.world.entity.player.Player player&&(player.isCreative()||player.isSpectator()))return Shapes.empty();
        return Shapes.block();
    }
    @Override public BlockPathTypes getBlockPathType(BlockState s, BlockGetter l, BlockPos p, Mob mob) { return BlockPathTypes.BLOCKED; }
    @Override public boolean isPathfindable(BlockState s,BlockGetter l,BlockPos p,net.minecraft.world.level.pathfinder.PathComputationType type){return false;}
}
