package me.cryo.zombieroolclassic.mixin;
import me.cryo.zombieroolclassic.WorldJournal;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelChunk.class)
public abstract class LevelChunkJournalMixin {
    @Shadow @Final Level level;
    @Inject(method = "setBlockState", at = @At("HEAD"))
    private void classic$remember(BlockPos pos, BlockState state, boolean moving, CallbackInfoReturnable<BlockState> ci) {
        if (level instanceof ServerLevel server) WorldJournal.changing(server, (LevelChunk)(Object)this, pos, state);
    }
}
