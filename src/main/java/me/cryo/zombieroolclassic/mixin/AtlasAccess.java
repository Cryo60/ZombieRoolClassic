package me.cryo.zombieroolclassic.mixin;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(TextureAtlas.class)
public interface AtlasAccess {
    @Accessor("mipLevel") int classic$mipLevel();
}
