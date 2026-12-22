package me.cryo.zombieroolclassic;

import net.minecraft.core.BlockPos;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.BlockHitResult;

/** Dedicated Classic identities with vanilla geometry and animation. */
public final class ClassicMachines {
    public static boolean punch(BlockState state){return state.is(Blocks.ENCHANTING_TABLE)||state.is(Content.PACK_A_PUNCH.get());}
    public static boolean punchPowered(Level level,BlockPos pos){
        // Match ZombieRool's vertical machine power checks, including the support below.
        return level.hasNeighborSignal(pos)||level.hasNeighborSignal(pos.below())||level.hasNeighborSignal(pos.above());
    }
    public static final class Box extends ChestBlock {
        public Box(){super(BlockBehaviour.Properties.copy(Blocks.CHEST),()->Content.MYSTERY_DATA.get());}
        @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new BoxData(pos,state);}
        @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){return InteractionResult.sidedSuccess(level.isClientSide);}
    }
    public static final class BoxData extends ChestBlockEntity {
        public BoxData(BlockPos pos,BlockState state){super(Content.MYSTERY_DATA.get(),pos,state);}
    }
    public static final class Punch extends EnchantmentTableBlock {
        public Punch(){super(BlockBehaviour.Properties.copy(Blocks.ENCHANTING_TABLE));}
        @Override public RenderShape getRenderShape(BlockState state){return RenderShape.ENTITYBLOCK_ANIMATED;}
        @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new PunchData(pos,state);}
        @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return level.isClientSide?createTickerHelper(type,Content.PUNCH_DATA.get(),EnchantmentTableBlockEntity::bookAnimationTick):null;}
        @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){return InteractionResult.sidedSuccess(level.isClientSide);}
    }
    public static final class PunchData extends EnchantmentTableBlockEntity {
        public PunchData(BlockPos pos,BlockState state){super(pos,state);}
        @Override public BlockEntityType<?> getType(){return Content.PUNCH_DATA.get();}
    }
}
