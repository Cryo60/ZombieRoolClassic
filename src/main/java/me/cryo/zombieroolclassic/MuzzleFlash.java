package me.cryo.zombieroolclassic;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Three-tick world light: visible to every client, removed by a saved vanilla block tick. */
public final class MuzzleFlash extends AirBlock {
    public MuzzleFlash(){super(Properties.of().noCollission().noOcclusion().replaceable().noLootTable().lightLevel(s->15));}
    public static void shoot(ServerPlayer p){
        var level=p.serverLevel();Vec3 eye=p.getEyePosition();
        for(var pos:java.util.List.of(BlockPos.containing(eye.add(p.getLookAngle().scale(.6))),BlockPos.containing(eye),p.blockPosition())){
            var state=level.getBlockState(pos);
            if(state.is(Content.MUZZLE_FLASH.get()))return;
            if(!state.is(Blocks.AIR))continue;
            level.setBlock(pos,Content.MUZZLE_FLASH.get().defaultBlockState(),2|16|32);
            level.scheduleTick(pos,Content.MUZZLE_FLASH.get(),3);return;
        }
    }
    @Override public void tick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random){if(level.getBlockState(pos).is(this))level.setBlock(pos,Blocks.AIR.defaultBlockState(),2|16|32);}
}
