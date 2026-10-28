package me.cryo.zombieroolclassic;
import net.minecraft.core.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Resolve connections against the displayed neighbours, including other mimics. */
public final class Mimics {
    public static BlockState displayed(BlockGetter level,BlockPos pos){return level.getBlockEntity(pos) instanceof ShopBlock.Data data&&data.mimic!=null?data.mimic:level.getBlockState(pos);}
    public static BlockState connected(BlockGetter level,BlockPos pos,BlockState state){
        if(!(state.getBlock() instanceof FenceBlock)&&!(state.getBlock() instanceof IronBarsBlock))return state;
        for(var direction:Direction.Plane.HORIZONTAL){var neighbour=pos.relative(direction);var other=displayed(level,neighbour);boolean sturdy=other.isFaceSturdy(level,neighbour,direction.getOpposite());
            boolean attached=state.getBlock() instanceof FenceBlock fence?fence.connectsTo(other,sturdy,direction.getOpposite()):((IronBarsBlock)state.getBlock()).attachsTo(other,sturdy);
            var property=switch(direction){case NORTH->BlockStateProperties.NORTH;case SOUTH->BlockStateProperties.SOUTH;case EAST->BlockStateProperties.EAST;default->BlockStateProperties.WEST;};state=state.setValue(property,attached);
        }return state;
    }
}
