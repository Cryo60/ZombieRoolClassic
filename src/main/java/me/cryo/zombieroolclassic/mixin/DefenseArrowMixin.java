package me.cryo.zombieroolclassic.mixin;

import me.cryo.zombieroolclassic.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(AbstractArrow.class)
public abstract class DefenseArrowMixin {
    @Redirect(method="tick",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/block/state/BlockState;getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/shapes/VoxelShape;"))
    private VoxelShape classic$doNotEmbedInDefense(BlockState state,BlockGetter level,BlockPos pos){
        return (state.getBlock() instanceof DoorBlock||state.is(Content.BROKEN_DOOR.get()))&&VanillaArsenal.throughDefenses((AbstractArrow)(Object)this)?Shapes.empty():state.getCollisionShape(level,pos);
    }
}
