package me.cryo.zombieroolclassic;

import net.minecraft.core.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.shapes.*;
import java.util.function.Supplier;

public final class TextureBlocks {
    private static BlockBehaviour.Properties props(){return BlockBehaviour.Properties.of().strength(2).noOcclusion();}
    public static Block cube(int slot,boolean head){return new HorizontalDirectionalBlock(props()) {
        {registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING);}
        @Override public BlockState getStateForPlacement(BlockPlaceContext c){return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite());}
        @Override public VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return head?Block.box(4,0,4,12,8,12):Shapes.block();}
        @Override public SoundType getSoundType(BlockState s,LevelReader l,BlockPos p,Entity e){return TextureKit.sound(l,slot);}
    };}
    public static Block stairs(int slot,Supplier<BlockState> base){return new StairBlock(base,props()){@Override public SoundType getSoundType(BlockState s,LevelReader l,BlockPos p,Entity e){return TextureKit.sound(l,slot);}};}
    public static Block slab(int slot){return new SlabBlock(props()){@Override public SoundType getSoundType(BlockState s,LevelReader l,BlockPos p,Entity e){return TextureKit.sound(l,slot);}};}
    public static Block fence(int slot){return new FenceBlock(props()){@Override public SoundType getSoundType(BlockState s,LevelReader l,BlockPos p,Entity e){return TextureKit.sound(l,slot);}};}
    public static Block wall(int slot){return new WallBlock(props()){@Override public SoundType getSoundType(BlockState s,LevelReader l,BlockPos p,Entity e){return TextureKit.sound(l,slot);}};}
    public static Block pane(int slot){return new IronBarsBlock(props()){@Override public SoundType getSoundType(BlockState s,LevelReader l,BlockPos p,Entity e){return TextureKit.sound(l,slot);}};}
    public static Block door(int slot){return new DoorBlock(props(),BlockSetType.OAK){@Override public SoundType getSoundType(BlockState s,LevelReader l,BlockPos p,Entity e){return TextureKit.sound(l,slot);}};}
}
