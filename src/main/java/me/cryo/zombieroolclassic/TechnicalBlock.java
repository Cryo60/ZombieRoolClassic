package me.cryo.zombieroolclassic;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.pathfinder.*;
import net.minecraft.world.phys.shapes.*;

/** Mapper-only visibility and selection. Physical collision is defined separately. */
public class TechnicalBlock extends Block {
    public TechnicalBlock(){this(false);}
    protected TechnicalBlock(boolean wall){super(properties(wall));}
    protected TechnicalBlock(BlockBehaviour.Properties properties){super(properties);}
    private static BlockBehaviour.Properties properties(boolean wall){var p=BlockBehaviour.Properties.of().strength(-1,3600000).noOcclusion().isSuffocating((s,l,b)->false).isViewBlocking((s,l,b)->false);return wall?p:p.noCollission();}
    @Override public RenderShape getRenderShape(BlockState state){return ClientState.showTechnical?RenderShape.MODEL:RenderShape.INVISIBLE;}
    @Override public VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return c instanceof EntityCollisionContext e&&e.getEntity() instanceof Player player&&!player.isCreative()?Shapes.empty():Shapes.block();}
    @Override public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientBlockExtensions> consumer){consumer.accept(new net.minecraftforge.client.extensions.common.IClientBlockExtensions(){
        @Override public boolean addHitEffects(BlockState state,Level level,net.minecraft.world.phys.HitResult hit,net.minecraft.client.particle.ParticleEngine engine){return true;}
        @Override public boolean addDestroyEffects(BlockState state,Level level,BlockPos pos,net.minecraft.client.particle.ParticleEngine engine){return true;}
    });}
    @Override public VoxelShape getCollisionShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return Shapes.empty();}
    @Override public VoxelShape getVisualShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return Shapes.empty();}
    @Override public VoxelShape getOcclusionShape(BlockState s,BlockGetter l,BlockPos p){return Shapes.empty();}
    @Override public int getLightBlock(BlockState s,BlockGetter l,BlockPos p){return 0;}
    @Override public float getShadeBrightness(BlockState s,BlockGetter l,BlockPos p){return 1;}
    @Override public boolean propagatesSkylightDown(BlockState s,BlockGetter l,BlockPos p){return true;}
    @Override public BlockPathTypes getBlockPathType(BlockState s,BlockGetter l,BlockPos p,Mob mob){return BlockPathTypes.OPEN;}
    @Override public boolean isPathfindable(BlockState s,BlockGetter l,BlockPos p,PathComputationType type){return true;}
}
