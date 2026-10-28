package me.cryo.zombieroolclassic.mixin;

import me.cryo.zombieroolclassic.ClientHooks;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Legacy snapshots its listing in the screen constructor, before Forge's Opening event. */
@Mixin(value = wily.legacy.client.LegacyCreativeTabListing.class, remap = false)
public abstract class LegacyCreativeMixin {
    @Inject(method = "rebuildVanillaCreativeTabsItems", at = @At("HEAD"), remap = false)
    private static void classic$listing(Minecraft minecraft, CallbackInfo ci) {
        ClientHooks.ensureCreativeTab();
    }
}
