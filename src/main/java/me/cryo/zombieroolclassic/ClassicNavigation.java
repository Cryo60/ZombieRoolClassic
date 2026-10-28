package me.cryo.zombieroolclassic;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.*;

/** Vanilla ground routes, with enough search nodes for detours and stairways. */
public final class ClassicNavigation extends GroundPathNavigation {
    public ClassicNavigation(Mob mob,Level level){super(mob,level);setCanFloat(true);}
    @Override protected PathFinder createPathFinder(int ignored){
        nodeEvaluator=new WalkNodeEvaluator();nodeEvaluator.setCanPassDoors(true);
        return new PathFinder(nodeEvaluator,4096);
    }
    @Override protected Path createPath(Set<BlockPos> targets,int padding,boolean offset,int accuracy,float range){
        // Vanilla also uses FOLLOW_RANGE as the total permitted walking distance.
        // A player behind a nearby wall can require a much longer route via another floor.
        // Keep the node budget bounded, but allow these detours even on older saved mobs.
        return super.createPath(targets,padding,offset,accuracy,Math.max(range,192));
    }
}
