package me.cryo.zombieroolclassic;

import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.pathfinder.*;
import net.minecraft.world.phys.shapes.*;
import java.util.*;

public final class Defense {
    public static final IntegerProperty STAGE=IntegerProperty.create("stage",0,5);
    public static final BooleanProperty CENTERED=BooleanProperty.create("centered"),PERMANENT=BooleanProperty.create("permanently_open");
    public static final class Barricade extends DoorBlock {
        public Barricade(){super(BlockBehaviour.Properties.of().strength(-1,3600000).noOcclusion(),BlockSetType.IRON);registerDefaultState(defaultBlockState().setValue(STAGE,5).setValue(CENTERED,false).setValue(PERMANENT,false));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState>b){super.createBlockStateDefinition(b);b.add(STAGE,CENTERED,PERMANENT);}
        @Override public BlockState getStateForPlacement(BlockPlaceContext c){var state=super.getStateForPlacement(c);return state==null?null:state.setValue(CENTERED,c.getPlayer()!=null&&c.getPlayer().isShiftKeyDown());}
        @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,LivingEntity placer,net.minecraft.world.item.ItemStack stack){super.setPlacedBy(level,pos,state,placer,stack);if(level instanceof ServerLevel server){int value=linked(server,pos).stream().mapToInt(p->server.getBlockState(p).getValue(STAGE)).min().orElse(5);stage(server,pos,value);}}
        @Override public VoxelShape getCollisionShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){
            if(!(c instanceof EntityCollisionContext e)||e.getEntity()==null)return Shapes.empty();
            if(c instanceof EntityCollisionContext hit){var entity=hit.getEntity();if(entity instanceof net.minecraft.world.entity.projectile.Projectile||entity instanceof Player player&&(player.isCreative()||player.isSpectator()))return Shapes.empty();if(Content.enemy(entity)&&s.getValue(STAGE)==0)return Shapes.empty();}
            return Shapes.block();
        }
        @Override public boolean isPathfindable(BlockState s,BlockGetter l,BlockPos p,PathComputationType type){return type==PathComputationType.LAND;}
        @Override public BlockPathTypes getBlockPathType(BlockState s,BlockGetter l,BlockPos p,Mob mob){return s.getValue(DoorBlock.HALF)==DoubleBlockHalf.UPPER?BlockPathTypes.OPEN:BlockPathTypes.WALKABLE;}
        @Override public net.minecraft.world.InteractionResult use(BlockState s,Level l,BlockPos p,Player player,net.minecraft.world.InteractionHand hand,net.minecraft.world.phys.BlockHitResult hit){if(player.isCreative()&&player.isShiftKeyDown()&&player.getItemInHand(hand).isEmpty()&&l instanceof ServerLevel level){var base=lower(level,p);boolean open=!s.getValue(PERMANENT);for(var root:linked(level,base))for(var part:List.of(root,root.above())){var state=level.getBlockState(part);if(state.is(this))level.setBlockAndUpdate(part,state.setValue(PERMANENT,open).setValue(STAGE,open?0:5));}}return net.minecraft.world.InteractionResult.CONSUME;}
    }
    public static final class BrokenDoor extends Block {
        public BrokenDoor(){
            super(BlockBehaviour.Properties.of().strength(-1,3600000).noOcclusion().isViewBlocking((s,l,p)->false));
            registerDefaultState(defaultBlockState().setValue(DoorBlock.FACING,Direction.NORTH).setValue(DoorBlock.HALF,DoubleBlockHalf.LOWER));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){
            builder.add(DoorBlock.FACING,DoorBlock.HALF);
        }
        @Override public VoxelShape getCollisionShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return c instanceof EntityCollisionContext e&&e.getEntity() instanceof Player player&&!player.isSpectator()&&!player.isCreative()?Shapes.block():Shapes.empty();}
        @Override public BlockPathTypes getBlockPathType(BlockState s,BlockGetter l,BlockPos p,Mob mob){return l.getBlockState(p.below()).is(this)?BlockPathTypes.OPEN:BlockPathTypes.WALKABLE;}
        @Override public boolean isPathfindable(BlockState s,BlockGetter l,BlockPos p,PathComputationType type){return true;}
    }
    public static BlockPos lower(ServerLevel level,BlockPos pos){var s=level.getBlockState(pos);if(s.getBlock() instanceof DoorBlock&&s.getValue(DoorBlock.HALF)==DoubleBlockHalf.UPPER)return pos.below();if(s.is(Content.BROKEN_DOOR.get())&&level.getBlockState(pos.below()).is(Content.BROKEN_DOOR.get()))return pos.below();return pos;}
    public static boolean repairable(ServerLevel level,BlockPos pos){var state=level.getBlockState(pos);return state.is(Content.BROKEN_DOOR.get())||state.is(Content.BARRICADE.get())&&!state.getValue(PERMANENT)&&state.getValue(STAGE)<5;}
    private static List<BlockPos> linked(ServerLevel level,BlockPos base){var roots=new ArrayList<BlockPos>();roots.add(base);var state=level.getBlockState(base);if(!state.is(Content.BARRICADE.get()))return roots;var side=state.getValue(DoorBlock.FACING).getClockWise();for(var d:List.of(side,side.getOpposite())){var p=base.relative(d);var s=level.getBlockState(p);if(s.is(Content.BARRICADE.get())&&s.getValue(DoorBlock.HALF)==DoubleBlockHalf.LOWER&&s.getValue(DoorBlock.FACING).getAxis()==state.getValue(DoorBlock.FACING).getAxis()){roots.add(p);break;}}return roots;}
    private static void stage(ServerLevel level,BlockPos base,int value){for(var root:linked(level,base))for(var pos:List.of(root,root.above())){var state=level.getBlockState(pos);if(state.is(Content.BARRICADE.get()))level.setBlockAndUpdate(pos,state.setValue(STAGE,value));}}
    public static void repair(ServerPlayer player,BlockPos point){var level=player.serverLevel();var pos=lower(level,point);var state=level.getBlockState(pos);boolean repaired=false;if(state.is(Content.BARRICADE.get())){if(state.getValue(STAGE)<5&&!state.getValue(PERMANENT)){stage(level,pos,state.getValue(STAGE)+1);repaired=true;}}
        else if(state.is(Content.BROKEN_DOOR.get()))for(var part:List.of(pos,pos.above())){var saved=ClassicMap.get(level).restore.get(part);if(saved!=null){level.setBlock(part,net.minecraft.nbt.NbtUtils.readBlockState(level.holderLookup(net.minecraft.core.registries.Registries.BLOCK),saved.getCompound("state")),2|16|32);repaired=true;}}
        if(repaired)level.playSound(null,pos,net.minecraft.sounds.SoundEvents.WOOD_PLACE,net.minecraft.sounds.SoundSource.BLOCKS,.8f,.9f+level.random.nextFloat()*.2f);
    }
    public static boolean nearDoor(Entity entity){
        for(var pos:BlockPos.betweenClosed(entity.blockPosition().offset(-1,0,-1),entity.blockPosition().offset(1,1,1))){var state=entity.level().getBlockState(pos);if(state.getBlock() instanceof DoorBlock||state.is(Content.BROKEN_DOOR.get()))return true;}return false;
    }
    public static void attack(Mob mob){if(!(mob.level() instanceof ServerLevel level)||!Match.get(level).active||mob.getTarget()==null)return;
        BlockPos found=null;double best=Double.MAX_VALUE;
        for(var candidate:BlockPos.betweenClosed(mob.blockPosition().offset(-1,0,-1),mob.blockPosition().offset(1,1,1))){var s=level.getBlockState(candidate);if(!(s.getBlock() instanceof DoorBlock)||s.getValue(DoorBlock.OPEN)||s.is(Content.BARRICADE.get())&&s.getValue(STAGE)==0)continue;double d=mob.position().distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(candidate));if(d<best&&d<3){best=d;found=lower(level,candidate).immutable();}}
        if(found==null){mob.getPersistentData().remove("ClassicDefenseContact");return;}if(level.getBlockState(found).is(Content.BARRICADE.get()))found=linked(level,found).stream().min(BlockPos::compareTo).orElse(found);var state=level.getBlockState(found);var map=ClassicMap.get(level);map.remember(level,found);map.remember(level,found.above());
        long now=level.getGameTime();var contact=mob.getPersistentData();if(contact.getLong("ClassicDefensePos")!=found.asLong()||!contact.contains("ClassicDefenseContact")){contact.putLong("ClassicDefensePos",found.asLong());contact.putLong("ClassicDefenseContact",now);return;}if(now-contact.getLong("ClassicDefenseContact")<60)return;contact.putLong("ClassicDefenseContact",now);level.broadcastEntityEvent(mob,(byte)4);
        if(state.is(Content.BARRICADE.get()))stage(level,found,state.getValue(STAGE)-1);
        else {String key="ClassicDoorHits";var data=mob.getPersistentData();long packed=found.asLong();int hits=data.getLong("ClassicDoorPos")==packed?data.getInt(key)+1:1;data.putLong("ClassicDoorPos",packed);data.putInt(key,hits);if(hits>=5){var frame=Content.BROKEN_DOOR.get().defaultBlockState().setValue(DoorBlock.FACING,state.getValue(DoorBlock.FACING));level.setBlock(found,frame,2|16|32);level.setBlock(found.above(),frame.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER),2|16|32);data.remove(key);}}
        level.levelEvent(1019,found,0);
    }
}
