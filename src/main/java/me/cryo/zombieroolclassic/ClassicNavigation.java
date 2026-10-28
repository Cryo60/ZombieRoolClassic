package me.cryo.zombieroolclassic;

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
}
