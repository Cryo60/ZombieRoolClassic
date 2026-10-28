package me.cryo.zombieroolclassic.mixin;
import me.cryo.zombieroolclassic.VanillaArsenal;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(ItemStack.class)
public abstract class ClassicDurabilityMixin {
    private boolean classic$limited(){var s=(ItemStack)(Object)this;return s.hasTag()&&s.getTag().getBoolean("ClassicDurability")&&VanillaArsenal.supports(s);}
    @Inject(method="getMaxDamage",at=@At("HEAD"),cancellable=true) private void maximum(CallbackInfoReturnable<Integer> c){if(classic$limited())c.setReturnValue(60);}
    @Inject(method="getBarWidth",at=@At("HEAD"),cancellable=true) private void width(CallbackInfoReturnable<Integer> c){if(classic$limited())c.setReturnValue(Math.max(0,Math.round(13-((ItemStack)(Object)this).getDamageValue()*13f/60)));}
    @Inject(method="getBarColor",at=@At("HEAD"),cancellable=true) private void color(CallbackInfoReturnable<Integer> c){if(classic$limited())c.setReturnValue(net.minecraft.util.Mth.hsvToRgb(Math.max(0,(60-((ItemStack)(Object)this).getDamageValue())/60f)/3f,1,1));}
}
