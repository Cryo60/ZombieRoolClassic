package me.cryo.zombieroolclassic.mixin;

import java.util.List;
import me.cryo.zombieroolclassic.OfficialMaps;
import net.minecraft.world.level.storage.LevelSummary;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import wily.legacy.client.screen.PlayGameScreen;
import wily.legacy.client.screen.SaveRenderableList;

@Mixin(value = SaveRenderableList.class, remap = false)
public abstract class OfficialSaveListMixin {
    @ModifyVariable(method = "fillLevels", at = @At("HEAD"), argsOnly = true)
    private List<LevelSummary> classic$keepOfficialMapsInTheirTab(List<LevelSummary> levels) {
        var list = (SaveRenderableList) (Object) this;
        return list.getScreen() instanceof PlayGameScreen ? OfficialMaps.personalSaves(levels) : levels;
    }
}
