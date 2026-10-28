package me.cryo.zombieroolclassic;

import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;

public final class ClassicZombie extends Zombie {
    public ClassicZombie(EntityType<? extends Zombie> type, Level level) { super(type, level); setPersistenceRequired(); }
    @Override protected void registerGoals() {
        super.registerGoals();
        targetSelector.removeAllGoals(goal -> true);
        targetSelector.addGoal(0, new NearestMapPlayerGoal(this));
    }
    @Override protected boolean isSunSensitive() { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && tickCount % 20 == 0) Match.chase(this);
    }
}
