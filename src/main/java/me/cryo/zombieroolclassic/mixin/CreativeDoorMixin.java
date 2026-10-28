package me.cryo.zombieroolclassic.mixin;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.shapes.*;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(DoorBlock.class)
public abstract class CreativeDoorMixin extends Block {
    protected CreativeDoorMixin(BlockBehaviour.Properties properties){super(properties);}
    @Override public VoxelShape getCollisionShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){
        if(context instanceof EntityCollisionContext hit&&hit.getEntity() instanceof Player p&&(p.isCreative()||p.isSpectator()))return Shapes.empty();
        return super.getCollisionShape(state,level,pos,context);
    }
}
