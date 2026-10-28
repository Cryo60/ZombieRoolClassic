package me.cryo.zombieroolclassic;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.shapes.*;

/** Blocks mobs while players and projectiles pass through. No path markers. */
public final class RestrictBlock extends Block {
    public RestrictBlock() { super(BlockBehaviour.Properties.of().strength(-1, 3600000).noOcclusion().isSuffocating((s,l,p) -> false).isViewBlocking((s,l,p) -> false)); }
    @Override public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return context instanceof EntityCollisionContext c && c.getEntity() instanceof Mob ? Shapes.block() : Shapes.empty();
    }
    @Override public BlockPathTypes getBlockPathType(BlockState s, BlockGetter l, BlockPos p, Mob mob) { return BlockPathTypes.BLOCKED; }
}
