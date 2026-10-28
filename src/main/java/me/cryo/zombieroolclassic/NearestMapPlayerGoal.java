package me.cryo.zombieroolclassic;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import java.util.EnumSet;

/** Global target selection; vanilla navigation and attacks still handle movement. */
public final class NearestMapPlayerGoal extends Goal {
    private final Mob mob;
    public NearestMapPlayerGoal(Mob mob) { this.mob = mob; setFlags(EnumSet.of(Flag.TARGET)); }
    @Override public boolean canUse() { return true; }
    @Override public boolean canContinueToUse() { return true; }
    @Override public boolean requiresUpdateEveryTick() { return true; }
    @Override public void start() { select(); }
    @Override public void tick() { if (mob.tickCount % 10 == 0) select(); }
    private void select() {
        Player closest = null; double distance = Double.MAX_VALUE;
        for (Player player : mob.level().players()) {
            if (!player.isAlive() || player.isCreative() || player.isSpectator()) continue;
            double d = mob.distanceToSqr(player);
            if (d < distance) { distance = d; closest = player; }
        }
        mob.setTarget(closest);
    }
}
