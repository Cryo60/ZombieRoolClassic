package me.cryo.zombieroolclassic.mixin;

import me.cryo.zombieroolclassic.FleshAttraction;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class FleshPhasingMixin {
    @Inject(method="move",at=@At("HEAD"),cancellable=true)
    private void classic$moveThroughBlocks(MoverType type,Vec3 delta,CallbackInfo ci){
        if((Object)this instanceof ItemEntity item&&FleshAttraction.phasing(item)){
            item.setPos(item.getX()+delta.x,item.getY()+delta.y,item.getZ()+delta.z);
            item.setOnGround(false);item.fallDistance=0;ci.cancel();
        }
    }
    @Inject(method="moveTowardsClosestSpace",at=@At("HEAD"),cancellable=true)
    private void classic$ignoreBlockEjection(double x,double y,double z,CallbackInfo ci){
        if((Object)this instanceof ItemEntity item&&FleshAttraction.phasing(item))ci.cancel();
    }
}
