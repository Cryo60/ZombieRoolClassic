package me.cryo.zombieroolclassic;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.BlockHitResult;
import java.util.*;

public final class ShopBlock extends BaseEntityBlock {
    public static final net.minecraft.world.level.block.state.properties.DirectionProperty FACING=HorizontalDirectionalBlock.FACING;
    public final boolean weapon;
    public ShopBlock(boolean weapon) { super(BlockBehaviour.Properties.of().strength(-1, 3600000).noOcclusion()); this.weapon = weapon;registerDefaultState(defaultBlockState().setValue(FACING,net.minecraft.core.Direction.NORTH)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING);}
    @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.ENTITYBLOCK_ANIMATED; }
    @Override public int getLightBlock(BlockState state,net.minecraft.world.level.BlockGetter level,BlockPos pos){return 0;}
    @Override public float getShadeBrightness(BlockState state,net.minecraft.world.level.BlockGetter level,BlockPos pos){return 1;}
    @Override public net.minecraft.world.phys.shapes.VoxelShape getCollisionShape(BlockState state,net.minecraft.world.level.BlockGetter level,BlockPos pos,net.minecraft.world.phys.shapes.CollisionContext context){if(!weapon&&context instanceof net.minecraft.world.phys.shapes.EntityCollisionContext hit&&hit.getEntity() instanceof Player p&&(p.isCreative()||p.isSpectator()))return net.minecraft.world.phys.shapes.Shapes.empty();return super.getCollisionShape(state,level,pos,context);}
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Data(pos, state); }
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || !(level.getBlockEntity(pos) instanceof Data shop)) return InteractionResult.CONSUME;
        if (p.isCreative() && p.hasPermissions(2)) {
            if (weapon && !p.getMainHandItem().isEmpty() && !(p.getMainHandItem().getItem() instanceof BlockItem)) {
                shop.item = p.getMainHandItem().copyWithCount(1); shop.setChanged();
            }
            if(p.getMainHandItem().getItem() instanceof BlockItem block){if(block.getBlock()!=this){shop.mimic=block.getBlock().defaultBlockState();shop.setChanged();level.sendBlockUpdated(pos,state,state,3);level.updateNeighborsAt(pos,this);}return InteractionResult.CONSUME;}
            net.minecraftforge.network.NetworkHooks.openScreen(p,new SimpleMenuProvider((id,inv,viewer)->new ShopMenu(id,inv,pos,weapon,shop.price,shop.channels,shop.redstoneMode,shop.item),Text.of(weapon?"Arme murale":"Obstacle achetable")),buffer->{buffer.writeBlockPos(pos);buffer.writeBoolean(weapon);buffer.writeVarInt(shop.price);buffer.writeUtf(shop.channels,128);buffer.writeVarInt(shop.redstoneMode);buffer.writeItem(shop.item);});
            return InteractionResult.CONSUME;
        }
        return InteractionResult.CONSUME;
    }
    public void purchase(ServerPlayer p,BlockPos pos,Data shop){
        var level=p.serverLevel();
        if (!Match.get((ServerLevel)level).active || p.isSpectator()) return;
        if (weapon) {
            if(!facesChalk(p,pos))return;
            var result = shop.item.copy();
            if(result.is(Content.GRENADE.get())){if(Loadout.grenades(p)>=4)return;if(me.cryo.zombieroolclassic.api.ClassicApi.tryPayment(p,me.cryo.zombieroolclassic.api.ClassicEvents.PurchaseKind.WEAPON,shop.price,result)){Loadout.data(p).putInt("grenades",4);shop.purchased();Network.inventory(p);}return;}
            if(result.isEmpty())return;var owned=Loadout.owned(p,result);int cost=shop.price;if(!owned.isEmpty()&&owned.getOrCreateTag().getBoolean("ClassicPunched"))cost+=ClassicMap.get(level).punchPrice;
            if(me.cryo.zombieroolclassic.api.ClassicApi.tryPayment(p,me.cryo.zombieroolclassic.api.ClassicEvents.PurchaseKind.WEAPON,cost,result)){if(!owned.isEmpty()){if(owned.getItem() instanceof GunItem)GunItem.refill(p,owned);else{owned.setDamageValue(0);Loadout.data(p).putInt("arrows",48);}}else Loadout.give(p,result);shop.purchased();}
        } else {
            var channels=Channels.parse(shop.channels);
            var from = shop.from == null ? pos : shop.from; var to = shop.to == null ? pos : shop.to;
            var positions = shop.from==null&&shop.to==null?connected(level,pos):BlockPos.betweenClosedStream(from, to).limit(4097).map(BlockPos::immutable).toList();
            if (positions.size() > 4096) { Match.tell(p, "Obstacle trop grand (4096 blocs maximum)."); return; }
            // Loading and validating the region precede payment and mutation.
            for (var target : positions) level.getChunkAt(target);
            // Older maps can have channels only on the lower members of one obstacle.
            if(shop.from==null&&shop.to==null)for(var target:positions)if(level.getBlockEntity(target) instanceof Data member)channels.addAll(Channels.parse(member.channels));
            if (me.cryo.zombieroolclassic.api.ClassicApi.tryPayment(p,me.cryo.zombieroolclassic.api.ClassicEvents.PurchaseKind.OBSTACLE,shop.price,ItemStack.EMPTY)) {
                Match.get(level).unlockedChannels.addAll(channels);
                var map = ClassicMap.get((ServerLevel)level);
                map.remember((ServerLevel)level, pos);
                for (var target : positions) map.remember((ServerLevel)level, target);
                for (var target : positions) level.setBlockAndUpdate(target, Blocks.AIR.defaultBlockState());
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
        }
    }
    public static boolean facesChalk(ServerPlayer p,BlockPos pos){
        var state=p.level().getBlockState(pos);if(!state.hasProperty(FACING))return false;
        var facing=state.getValue(FACING);var center=net.minecraft.world.phys.Vec3.atCenterOf(pos);
        if(p.getEyePosition().subtract(center).dot(net.minecraft.world.phys.Vec3.atLowerCornerOf(facing.getNormal()))<=.5)return false;
        var hit=p.pick(4.5,1,false);return hit instanceof BlockHitResult block && block.getType()==net.minecraft.world.phys.HitResult.Type.BLOCK && block.getBlockPos().equals(pos);
    }
    /** ZR obstacles are constructed from adjoining obstacle blocks, configured together. */
    public static List<BlockPos> connected(Level level,BlockPos root){
        var found=new LinkedHashSet<BlockPos>();var queue=new ArrayDeque<BlockPos>();queue.add(root);
        while(!queue.isEmpty()&&found.size()<=4096){var pos=queue.removeFirst();if(found.contains(pos)||!(level.getBlockState(pos).getBlock() instanceof ShopBlock block)||block.weapon)continue;found.add(pos.immutable());for(var direction:net.minecraft.core.Direction.values()){var next=pos.relative(direction);if(level.hasChunkAt(next)&&!found.contains(next))queue.add(next);}}
        return new ArrayList<>(found);
    }
    @Override public boolean isSignalSource(BlockState state){return weapon;}
    @Override public int getSignal(BlockState state,net.minecraft.world.level.BlockGetter level,BlockPos pos,net.minecraft.core.Direction direction){return level.getBlockEntity(pos) instanceof Data data&&data.emitting?15:0;}
    @Override public void tick(BlockState state,ServerLevel level,BlockPos pos,net.minecraft.util.RandomSource random){if(level.getBlockEntity(pos) instanceof Data data&&data.redstoneMode==2){data.emitting=false;data.setChanged();level.updateNeighborsAt(pos,this);}}
    public static final class Data extends BlockEntity {
        public int price = 10;
        public int redstoneMode;
        public boolean emitting;
        public String channels="";
        public BlockState mimic;
        public ItemStack item = ItemStack.EMPTY;
        public BlockPos from, to;
        public Data(BlockPos pos, BlockState state) { super(Content.SHOP_DATA.get(), pos, state); }
        public void purchased(){if(level==null||redstoneMode==0)return;emitting=true;setChanged();level.updateNeighborsAt(worldPosition,getBlockState().getBlock());if(redstoneMode==2)level.scheduleTick(worldPosition,getBlockState().getBlock(),20);}
        @Override public void load(CompoundTag tag) {
            super.load(tag);channels=tag.getString("channels"); price = Math.max(0, Math.min(100000, tag.getInt("price")));redstoneMode=Math.max(0,Math.min(2,tag.getInt("redstoneMode")));emitting=tag.getBoolean("emitting");
            item = ItemStack.of(tag.getCompound("item"));
            mimic=tag.contains("mimic")?net.minecraft.nbt.NbtUtils.readBlockState(net.minecraft.core.registries.BuiltInRegistries.BLOCK.asLookup(),tag.getCompound("mimic")):null;
            from = tag.contains("ClassicFromOffset")?worldPosition.offset(BlockPos.of(tag.getLong("ClassicFromOffset"))):tag.contains("from") ? BlockPos.of(tag.getLong("from")) : null;
            to = tag.contains("ClassicToOffset")?worldPosition.offset(BlockPos.of(tag.getLong("ClassicToOffset"))):tag.contains("to") ? BlockPos.of(tag.getLong("to")) : null;
        }
        @Override protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);tag.putString("channels",channels); tag.putInt("price", price);tag.putInt("redstoneMode",redstoneMode);tag.putBoolean("emitting",emitting); tag.put("item", item.save(new CompoundTag()));
            if(mimic!=null)tag.put("mimic",net.minecraft.nbt.NbtUtils.writeBlockState(mimic));
            if (from != null) tag.putLong("from", from.asLong()); if (to != null) tag.putLong("to", to.asLong());
        }
        @Override public net.minecraft.world.phys.AABB getRenderBoundingBox(){
            return new net.minecraft.world.phys.AABB(worldPosition).inflate(.0625);
        }
        @Override public CompoundTag getUpdateTag(){return saveWithoutMetadata();}
        @Override public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket(){return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);}
        @Override public void setChanged(){super.setChanged();if(level!=null&&!level.isClientSide)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);}
    }
}
