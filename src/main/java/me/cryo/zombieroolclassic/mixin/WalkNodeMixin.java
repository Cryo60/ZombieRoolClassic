package me.cryo.zombieroolclassic.mixin;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.pathfinder.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(WalkNodeEvaluator.class)
public abstract class WalkNodeMixin {
    @Inject(method="getBlockPathTypeRaw",at=@At("HEAD"),cancellable=true)
    private static void classic$doors(BlockGetter level,BlockPos pos,CallbackInfoReturnable<BlockPathTypes> ci){if(level.getBlockState(pos).getBlock() instanceof DoorBlock)ci.setReturnValue(level.getBlockState(pos).getValue(DoorBlock.HALF)==net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER?BlockPathTypes.OPEN:BlockPathTypes.WALKABLE);}
}
