package me.cryo.zombieroolclassic.mixin;

import me.cryo.zombieroolclassic.GunItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemInHandRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(ItemInHandRenderer.class)
public abstract class ReloadHandMixin {
    @ModifyArg(method="renderArmWithItem",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/ItemInHandRenderer;applyItemArmTransform(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/HumanoidArm;F)V"),index=2)
    private float classic$lower(float original){
        var mc=Minecraft.getInstance();if(mc.player==null||mc.level==null)return original;var stack=mc.player.getMainHandItem();
        if(!(stack.getItem() instanceof GunItem)||stack.getTag()==null||!stack.getTag().contains("ClassicReload"))return original;
        double remaining=stack.getTag().getLong("ClassicReload")-(mc.level.getGameTime()+mc.getFrameTime());
        double elapsed=(stack.getTag().contains("ClassicReloadTicks")?stack.getTag().getInt("ClassicReloadTicks"):GunItem.spec(mc.level,stack).reloadTicks())-remaining;
        float amount=(float)Math.max(0,Math.min(1,Math.min(elapsed/4,remaining/4)));
        amount=amount*amount*(3-2*amount);return original+amount*3;
    }
}
