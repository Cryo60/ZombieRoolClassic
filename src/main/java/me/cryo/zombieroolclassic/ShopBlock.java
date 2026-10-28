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
    public final boolean weapon;
    public ShopBlock(boolean weapon) { super(BlockBehaviour.Properties.of().strength(-1, 3600000)); this.weapon = weapon; }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Data(pos, state); }
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || !(level.getBlockEntity(pos) instanceof Data shop)) return InteractionResult.CONSUME;
        if (p.isCreative()) {
            if (weapon && !p.getMainHandItem().isEmpty() && !(p.getMainHandItem().getItem() instanceof BlockItem)) {
                shop.item = p.getMainHandItem().copyWithCount(1); shop.setChanged();
            }
            if(p.getMainHandItem().getItem() instanceof BlockItem block&&block.getBlock()!=this){shop.mimic=block.getBlock().defaultBlockState();shop.setChanged();level.sendBlockUpdated(pos,state,state,3);}
            p.sendSystemMessage(Component.literal("Prix : " + shop.price + " chairs. " + (weapon ? "Arme : " + shop.item.getHoverName().getString() : "Obstacle : " + shop.from + " → " + shop.to) + ". Réglages : /zrc shop …"));
            Network.menu(p,"shop:"+shop.price+":"+pos.getX()+":"+pos.getY()+":"+pos.getZ());
            return InteractionResult.CONSUME;
        }
        return InteractionResult.CONSUME;
    }
    public void purchase(ServerPlayer p,BlockPos pos,Data shop){
        var level=p.serverLevel();
        if (!Match.get((ServerLevel)level).active || p.isSpectator()) return;
        if (weapon) {
            var result = shop.item.copy();
            if(result.isEmpty())return;var owned=Loadout.owned(p,result);int cost=shop.price;if(!owned.isEmpty()&&owned.getOrCreateTag().getBoolean("ClassicPunched"))cost+=ClassicMap.get(level).punchPrice;
            if(me.cryo.zombieroolclassic.api.ClassicApi.tryPayment(p,me.cryo.zombieroolclassic.api.ClassicEvents.PurchaseKind.WEAPON,cost,result)){if(!owned.isEmpty()){if(owned.getItem() instanceof GunItem)GunItem.refill(p,owned);else{owned.setDamageValue(0);Loadout.data(p).putInt("arrows",48);}}else Loadout.give(p,result);}
        } else {
            var channels=Channels.parse(shop.channels);
            var from = shop.from == null ? pos : shop.from; var to = shop.to == null ? pos : shop.to;
            var positions = BlockPos.betweenClosedStream(from, to).map(BlockPos::immutable).toList();
            if (positions.size() > 4096) { Match.tell(p, "Obstacle trop grand (4096 blocs maximum)."); return; }
            // Loading and validating the region precede payment and mutation.
            for (var target : positions) level.getChunkAt(target);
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
    public static final class Data extends BlockEntity {
        public int price = 10;
        public String channels="";
        public BlockState mimic;
        public ItemStack item = ItemStack.EMPTY;
        public BlockPos from, to;
        public Data(BlockPos pos, BlockState state) { super(Content.SHOP_DATA.get(), pos, state); }
        @Override public void load(CompoundTag tag) {
            super.load(tag);channels=tag.getString("channels"); price = Math.max(0, Math.min(100000, tag.getInt("price")));
            item = ItemStack.of(tag.getCompound("item"));
            mimic=tag.contains("mimic")?net.minecraft.nbt.NbtUtils.readBlockState(net.minecraft.core.registries.BuiltInRegistries.BLOCK.asLookup(),tag.getCompound("mimic")):null;
            from = tag.contains("from") ? BlockPos.of(tag.getLong("from")) : null;
            to = tag.contains("to") ? BlockPos.of(tag.getLong("to")) : null;
        }
        @Override protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);tag.putString("channels",channels); tag.putInt("price", price); tag.put("item", item.save(new CompoundTag()));
            if(mimic!=null)tag.put("mimic",net.minecraft.nbt.NbtUtils.writeBlockState(mimic));
            if (from != null) tag.putLong("from", from.asLong()); if (to != null) tag.putLong("to", to.asLong());
        }
        @Override public CompoundTag getUpdateTag(){return saveWithoutMetadata();}
        @Override public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket(){return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);}
        @Override public void setChanged(){super.setChanged();if(level!=null&&!level.isClientSide)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);}
    }
}
