package me.cryo.zombieroolclassic;

import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.*;
import java.util.*;

/** Per-dimension trap channels are separate from spawner unlocks and Alpha redstone. */
public final class Traps {
    public enum Kind { CONTROL, SPIKES, ELECTRIC, FIRE }
    private record Activation(BlockPos controller,long until,long ready,UUID owner){}
    private static final Map<ServerLevel,Map<Integer,Activation>> ACTIVE=new WeakHashMap<>();
    public static void clear(ServerLevel level){ACTIVE.remove(level);}
    public static void clear(){ACTIVE.clear();}
    private static boolean powered(ServerLevel level,BlockPos pos){return level.hasNeighborSignal(pos);}
    private static Activation activation(ServerLevel level,int channel){return ACTIVE.getOrDefault(level,Map.of()).get(channel);}
    public static boolean active(ServerLevel level,int channel){
        var value=activation(level,channel);if(value==null||!Match.get(level).active||level.getGameTime()>=value.until)return false;
        if(!level.hasChunkAt(value.controller))return false;
        if(!(level.getBlockEntity(value.controller) instanceof Data data)||data.kind()!=Kind.CONTROL||data.channel!=channel||!powered(level,value.controller)){
            ACTIVE.get(level).put(channel,new Activation(value.controller,level.getGameTime(),value.ready,value.owner));return false;
        }
        return true;
    }
    public static Component prompt(ServerPlayer p,Data data){
        if(!powered(p.serverLevel(),data.getBlockPos()))return Component.translatable("zrc.trap.power");
        var activation=activation(p.serverLevel(),data.channel);long now=p.level().getGameTime();
        if(active(p.serverLevel(),data.channel))return Component.translatable("zrc.trap.running");
        if(activation!=null&&now<activation.ready)return Component.translatable("zrc.trap.cooldown",(activation.ready-now+19)/20);
        return Component.translatable("zrc.trap.buy",data.price);
    }
    public static UUID owner(ServerLevel level,int channel){return active(level,channel)?activation(level,channel).owner:null;}
    public static long cooldownTicks(ServerLevel level,int channel){var value=activation(level,channel);return value==null?0:Math.max(0,value.ready-level.getGameTime());}
    public static boolean purchase(ServerPlayer p,Data data){
        var level=p.serverLevel();if(!Loadout.playing(p)||p.isSpectator()||data.kind()!=Kind.CONTROL||!powered(level,data.getBlockPos()))return false;
        var previous=activation(level,data.channel);long now=level.getGameTime();if(previous!=null&&now<previous.ready)return false;
        if(!me.cryo.zombieroolclassic.api.ClassicApi.tryPayment(p,me.cryo.zombieroolclassic.api.ClassicEvents.PurchaseKind.TRAP,data.price,net.minecraft.world.item.ItemStack.EMPTY))return false;
        ACTIVE.computeIfAbsent(level,k->new HashMap<>()).put(data.channel,new Activation(data.getBlockPos().immutable(),now+data.duration*20L,now+(data.duration+data.cooldown)*20L,p.getUUID()));
        return true;
    }
    public static void configure(ServerPlayer p,BlockPos pos,int channel,int price,int duration,int cooldown){
        if(!p.isCreative()||!p.hasPermissions(2)||Match.get(p.serverLevel()).active||p.distanceToSqr(Vec3.atCenterOf(pos))>64||!(p.level().getBlockEntity(pos) instanceof Data data))return;
        configure(p.serverLevel(),pos,channel,price,duration,cooldown);
    }
    public static void configure(ServerLevel level,BlockPos pos,int channel,int price,int duration,int cooldown){
        if(Match.get(level).active)throw new IllegalArgumentException("Trap settings require a stopped match");
        if(!level.hasChunkAt(pos)||!(level.getBlockEntity(pos) instanceof Data data))throw new IllegalArgumentException("Loaded trap required");
        if(channel<1||channel>10000||price<0||price>100000||duration<1||duration>300||cooldown<0||cooldown>600)throw new IllegalArgumentException("Trap settings out of range");
        data.channel=channel;data.price=price;data.duration=duration;data.cooldown=cooldown;data.setChanged();var state=data.getBlockState();level.sendBlockUpdated(pos,state,state,3);
    }
    public static final class TrapBlock extends BaseEntityBlock {
        public static final DirectionProperty FACING=BlockStateProperties.HORIZONTAL_FACING;
        public static final BooleanProperty POWERED=BlockStateProperties.POWERED;
        public final Kind kind;
        public TrapBlock(Kind kind){super(Properties.of().strength(3).sound(SoundType.METAL).noOcclusion());this.kind=kind;registerDefaultState(defaultBlockState().setValue(FACING,Direction.NORTH).setValue(POWERED,false));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING,POWERED);}
        @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext c){return defaultBlockState().setValue(FACING,c.getClickedFace().getAxis().isHorizontal()?c.getClickedFace():c.getHorizontalDirection().getOpposite());}
        @Override public net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,net.minecraft.world.phys.shapes.CollisionContext context){
            if(kind==Kind.SPIKES)return Block.box(0,0,0,16,2,16);if(kind==Kind.ELECTRIC)return Block.box(0,14,0,16,16,16);
            if(kind==Kind.FIRE)return switch(state.getValue(FACING)){case NORTH->Block.box(0,0,13,16,16,16);case SOUTH->Block.box(0,0,0,16,16,3);case WEST->Block.box(13,0,0,16,16,16);default->Block.box(0,0,0,3,16,16);};
            return net.minecraft.world.phys.shapes.Shapes.block();
        }
        @Override public RenderShape getRenderShape(BlockState state){return RenderShape.MODEL;}
        @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new Data(pos,state);}
        @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return createTickerHelper(type,Content.TRAP_DATA.get(),(l,p,s,d)->{if(l.isClientSide)d.clientEffects();else d.tick();});}
        @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
            if(player instanceof ServerPlayer p&&level.getBlockEntity(pos) instanceof Data data){
                if(p.isCreative()&&p.hasPermissions(2)&&!Match.get(p.serverLevel()).active)Network.menu(p,"trap:"+pos.getX()+":"+pos.getY()+":"+pos.getZ()+":"+(kind==Kind.CONTROL)+":"+data.channel+":"+data.price+":"+data.duration+":"+data.cooldown);
                else if(kind==Kind.CONTROL)purchase(p,data);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }
    public static float spikeExtension(long time,float partial){
        float phase=Math.floorMod(time,40)+partial;
        return phase<5?phase/5:phase<15?1:phase<22?1-(phase-15)/7:0;
    }
    public static final class Data extends BlockEntity {
        public int channel=1,price=10,duration=30,cooldown=30;
        public Data(BlockPos pos,BlockState state){super(Content.TRAP_DATA.get(),pos,state);}
        public Kind kind(){return ((TrapBlock)getBlockState().getBlock()).kind;}
        public Vec3 source(){
            if(kind()==Kind.ELECTRIC)return Vec3.atLowerCornerOf(worldPosition).add(.5,.84,.5);
            if(kind()==Kind.SPIKES)return Vec3.atLowerCornerOf(worldPosition).add(.5,.15,.5);
            return Vec3.atCenterOf(worldPosition).add(Vec3.atLowerCornerOf(getBlockState().getValue(TrapBlock.FACING).getNormal()).scale(-.28));
        }
        /** Both effects and damage stop at the first solid surface, up to twelve blocks. */
        public Vec3 end(){
            var from=source();var direction=kind()==Kind.ELECTRIC?Direction.DOWN:getBlockState().getValue(TrapBlock.FACING);
            var to=from.add(Vec3.atLowerCornerOf(direction.getNormal()).scale(12));
            return level==null?to:level.clip(new ClipContext(from,to,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,null)).getLocation();
        }
        public AABB area(){
            var p=worldPosition;
            return switch(kind()){
                case SPIKES->new AABB(p.getX(),p.getY()+.125,p.getZ(),p.getX()+1,p.getY()+1.5,p.getZ()+1);
                case ELECTRIC->new AABB(source(),end()).inflate(.6,0,.6);
                case FIRE->new AABB(source(),end()).inflate(.45,.65,.45);
                default->new AABB(p);
            };
        }
        @Override public AABB getRenderBoundingBox(){return area().inflate(1);}
        public void tick(){
            if(!(level instanceof ServerLevel server))return;boolean on=active(server,channel);long time=server.getGameTime();
            if(getBlockState().getValue(TrapBlock.POWERED)!=on)server.setBlock(worldPosition,getBlockState().setValue(TrapBlock.POWERED,on),3);
            if(!on||kind()==Kind.CONTROL)return;
            effects(server,time);
            if(time%5!=0||(kind()==Kind.SPIKES&&spikeExtension(time,0)<.3f))return;
            var from=source();var cycle=activation(server,channel);
            for(var victim:server.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,area(),e->e.isAlive())){
                boolean enemy=Content.enemy(victim);
                boolean self=victim instanceof ServerPlayer p&&p.getUUID().equals(cycle.owner)&&Loadout.playing(p)&&!p.isSpectator()&&!Perks.has(p,Perks.Kind.PHD_FLOPPER);
                if(!enemy&&!self)continue;
                var hit=server.clip(new ClipContext(from,victim.getEyePosition(),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,victim));
                if(hit.getType()!=HitResult.Type.MISS)continue;
                if(enemy){victim.invulnerableTime=0;victim.hurt(server.damageSources().genericKill(),Float.MAX_VALUE/4);}
                else{
                    var tag=victim.getPersistentData();
                    if(tag.contains("ClassicTrapHurt")&&time-tag.getLong("ClassicTrapHurt")<20)continue;
                    if(victim.hurt(server.damageSources().generic(),4))tag.putLong("ClassicTrapHurt",time);
                }
            }
        }
        private void effects(ServerLevel server,long time){
            if(kind()==Kind.SPIKES){
                if(time%40==0)sound(server,net.minecraft.sounds.SoundEvents.TRIDENT_THROW,.9f,.65f);
                if(time%40==5)sound(server,net.minecraft.sounds.SoundEvents.TRIDENT_HIT,.8f,.6f);
                if(time%40==15)sound(server,net.minecraft.sounds.SoundEvents.IRON_TRAPDOOR_CLOSE,.8f,.55f);
                return;
            }
            if(kind()==Kind.FIRE&&time%10==0)sound(server,net.minecraft.sounds.SoundEvents.FIRECHARGE_USE,.7f,.65f);
            if(kind()==Kind.ELECTRIC&&time%20==0)sound(server,net.minecraft.sounds.SoundEvents.LIGHTNING_BOLT_IMPACT,.45f,1.6f);
        }
        /** Local particles avoid hundreds of network packets per second for each flame jet. */
        public void clientEffects(){
            if(level==null||!getBlockState().getValue(TrapBlock.POWERED)||level.getGameTime()%2!=0||(kind()!=Kind.FIRE&&kind()!=Kind.ELECTRIC))return;
            var from=source();var delta=end().subtract(from);double length=delta.length();if(length<.1)return;var direction=delta.normalize();
            for(double d=0;d<length;d+=kind()==Kind.FIRE?.25:.4){
                var point=from.add(direction.scale(d));int count=kind()==Kind.FIRE?2:1;
                for(int i=0;i<count;i++){
                    double x=point.x+(level.random.nextDouble()-.5)*.3,y=point.y+(level.random.nextDouble()-.5)*.3,z=point.z+(level.random.nextDouble()-.5)*.3;
                    level.addParticle(kind()==Kind.FIRE?net.minecraft.core.particles.ParticleTypes.FLAME:net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,x,y,z,0,.005,0);
                }
            }
        }
        private void sound(ServerLevel server,net.minecraft.sounds.SoundEvent sound,float volume,float pitch){server.playSound(null,worldPosition,sound,net.minecraft.sounds.SoundSource.BLOCKS,volume,pitch);}
        @Override protected void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putInt("channel",channel);tag.putInt("price",price);tag.putInt("duration",duration);tag.putInt("cooldown",cooldown);}
        @Override public void load(CompoundTag tag){super.load(tag);channel=Math.max(1,Math.min(10000,tag.getInt("channel")));price=Math.max(0,Math.min(100000,tag.getInt("price")));duration=tag.contains("duration")?Math.max(1,Math.min(300,tag.getInt("duration"))):30;cooldown=tag.contains("cooldown")?Math.max(0,Math.min(600,tag.getInt("cooldown"))):30;}
        @Override public CompoundTag getUpdateTag(){return saveWithoutMetadata();}
        @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket(){return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);}
    }
}
