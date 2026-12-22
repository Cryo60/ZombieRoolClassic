package me.cryo.zombieroolclassic.mixin;

import me.cryo.zombieroolclassic.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClipContext.class)
public abstract class DefenseTraceMixin {
    @Shadow @Final private CollisionContext collisionContext;
    @Inject(method="getBlockShape",at=@At("HEAD"),cancellable=true)
    private void classic$throughDefenses(BlockState state,BlockGetter level,BlockPos pos,CallbackInfoReturnable<VoxelShape> callback){
        if((state.getBlock() instanceof DoorBlock||state.is(Content.BROKEN_DOOR.get()))&&collisionContext instanceof EntityCollisionContext context&&VanillaArsenal.throughDefenses(context.getEntity()))callback.setReturnValue(Shapes.empty());
    }
}
