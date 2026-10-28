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
            p.sendSystemMessage(Component.literal("Prix : " + shop.price + " chairs. " + (weapon ? "Arme : " + shop.item.getHoverName().getString() : "Obstacle : " + shop.from + " → " + shop.to) + ". Réglages : /zrc shop …"));
            Network.menu(p,"shop:"+shop.price+":"+pos.getX()+":"+pos.getY()+":"+pos.getZ());
            return InteractionResult.CONSUME;
        }
        if (!Match.get((ServerLevel)level).active || p.isSpectator()) return InteractionResult.CONSUME;
        if (weapon) {
            var result = shop.item.copy();
            if (!result.isEmpty() && Payment.room(p, result) && me.cryo.zombieroolclassic.api.ClassicApi.tryPayment(p,me.cryo.zombieroolclassic.api.ClassicEvents.PurchaseKind.WEAPON,shop.price,result)) p.getInventory().add(result);
        } else {
            var from = shop.from == null ? pos : shop.from; var to = shop.to == null ? pos : shop.to;
            var positions = BlockPos.betweenClosedStream(from, to).map(BlockPos::immutable).toList();
            if (positions.size() > 4096) { Match.tell(p, "Obstacle trop grand (4096 blocs maximum)."); return InteractionResult.CONSUME; }
            // Loading and validating the region precede payment and mutation.
            for (var target : positions) level.getChunkAt(target);
            if (me.cryo.zombieroolclassic.api.ClassicApi.tryPayment(p,me.cryo.zombieroolclassic.api.ClassicEvents.PurchaseKind.OBSTACLE,shop.price,ItemStack.EMPTY)) {
                var map = ClassicMap.get((ServerLevel)level);
                map.remember((ServerLevel)level, pos);
                for (var target : positions) map.remember((ServerLevel)level, target);
                for (var target : positions) level.setBlockAndUpdate(target, Blocks.AIR.defaultBlockState());
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
        }
        return InteractionResult.CONSUME;
    }
    public static final class Data extends BlockEntity {
        public int price = 10;
        public ItemStack item = ItemStack.EMPTY;
        public BlockPos from, to;
        public Data(BlockPos pos, BlockState state) { super(Content.SHOP_DATA.get(), pos, state); }
        @Override public void load(CompoundTag tag) {
            super.load(tag); price = Math.max(0, Math.min(100000, tag.getInt("price")));
            item = ItemStack.of(tag.getCompound("item"));
            from = tag.contains("from") ? BlockPos.of(tag.getLong("from")) : null;
            to = tag.contains("to") ? BlockPos.of(tag.getLong("to")) : null;
        }
        @Override protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag); tag.putInt("price", price); tag.put("item", item.save(new CompoundTag()));
            if (from != null) tag.putLong("from", from.asLong()); if (to != null) tag.putLong("to", to.asLong());
        }
    }
}
