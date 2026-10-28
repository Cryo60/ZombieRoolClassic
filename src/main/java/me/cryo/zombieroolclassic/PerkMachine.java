package me.cryo.zombieroolclassic;

import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;

public final class PerkMachine extends Block {
    public static final DirectionProperty FACING=HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<DoubleBlockHalf> HALF=BlockStateProperties.DOUBLE_BLOCK_HALF;
    public final Perks.Kind kind;
    public PerkMachine(Perks.Kind kind){super(Properties.of().strength(3).sound(SoundType.METAL).noOcclusion());this.kind=kind;registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH).setValue(HALF,DoubleBlockHalf.LOWER));}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING,HALF);}
    public static BlockPos lower(BlockState state,BlockPos pos){return state.getValue(HALF)==DoubleBlockHalf.UPPER?pos.below():pos;}
    @Override public BlockState getStateForPlacement(BlockPlaceContext c){var p=c.getClickedPos();return p.getY()<c.getLevel().getMaxBuildHeight()-1&&c.getLevel().getBlockState(p.above()).canBeReplaced(c)?defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite()):null;}
    @Override public void setPlacedBy(Level l,BlockPos p,BlockState s,LivingEntity e,ItemStack item){l.setBlock(p.above(),s.setValue(HALF,DoubleBlockHalf.UPPER),3);}
    @Override public boolean canSurvive(BlockState s,LevelReader l,BlockPos p){return s.getValue(HALF)==DoubleBlockHalf.UPPER?l.getBlockState(p.below()).is(this)&&l.getBlockState(p.below()).getValue(HALF)==DoubleBlockHalf.LOWER:l.getBlockState(p.below()).isFaceSturdy(l,p.below(),Direction.UP);}
    @Override public BlockState updateShape(BlockState s,Direction d,BlockState other,LevelAccessor l,BlockPos p,BlockPos q){boolean upper=s.getValue(HALF)==DoubleBlockHalf.UPPER;if(d==(upper?Direction.DOWN:Direction.UP)&&(!other.is(this)||other.getValue(HALF)==s.getValue(HALF)))return Blocks.AIR.defaultBlockState();return !upper&&d==Direction.DOWN&&!s.canSurvive(l,p)?Blocks.AIR.defaultBlockState():super.updateShape(s,d,other,l,p,q);}
    @Override public void playerWillDestroy(Level l,BlockPos p,BlockState s,Player player){if(!l.isClientSide&&player.isCreative()&&s.getValue(HALF)==DoubleBlockHalf.UPPER){var low=p.below();if(l.getBlockState(low).is(this))l.setBlock(low,Blocks.AIR.defaultBlockState(),35);}super.playerWillDestroy(l,p,s,player);}
    public static boolean powered(Level l,BlockPos p){var s=l.getBlockState(p);if(!(s.getBlock() instanceof PerkMachine))return false;var low=lower(s,p);return l.hasNeighborSignal(low)||l.hasNeighborSignal(low.above());}
    public void purchase(ServerPlayer p,BlockPos pos){
        if(!Loadout.playing(p)||p.isSpectator())return;
        if(!powered(p.level(),pos)){p.displayClientMessage(Component.translatable("zrc.perk.power"),true);return;}
        if(Perks.has(p,kind)){p.displayClientMessage(Component.translatable("zrc.perk.owned",kind.title()),true);return;}
        if(me.cryo.zombieroolclassic.api.ClassicApi.tryPayment(p,me.cryo.zombieroolclassic.api.ClassicEvents.PurchaseKind.PERK,Perks.price(p.serverLevel(),kind),new ItemStack(this))){Perks.grant(p,kind);p.serverLevel().playSound(null,pos,net.minecraft.sounds.SoundEvents.BREWING_STAND_BREW,net.minecraft.sounds.SoundSource.BLOCKS,1,1);Network.inventory(p);}
    }
    @Override public InteractionResult use(BlockState s,Level l,BlockPos p,Player player,InteractionHand hand,BlockHitResult hit){if(player instanceof ServerPlayer mapper&&mapper.isCreative()&&mapper.hasPermissions(2)&&!Match.get(mapper.serverLevel()).active)Network.menu(mapper,"perk:"+kind.id+":"+Perks.price(mapper.serverLevel(),kind));return InteractionResult.SUCCESS;}
}
