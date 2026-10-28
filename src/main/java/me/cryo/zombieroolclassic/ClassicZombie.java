package me.cryo.zombieroolclassic;

import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;

public final class ClassicZombie extends Zombie {
    public ClassicZombie(EntityType<? extends Zombie> type, Level level) { super(type, level); setPersistenceRequired();getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE).setBaseValue(96); }
    @Override protected void registerGoals() {
        super.registerGoals();
        goalSelector.removeAllGoals(goal->goal instanceof net.minecraft.world.entity.ai.goal.MeleeAttackGoal||goal instanceof net.minecraft.world.entity.ai.goal.MoveThroughVillageGoal||goal instanceof net.minecraft.world.entity.ai.goal.RemoveBlockGoal);
        goalSelector.addGoal(2,new ClassicChaseGoal(this));
        targetSelector.removeAllGoals(goal -> true);
        targetSelector.addGoal(0, new NearestMapPlayerGoal(this));
    }
    @Override protected net.minecraft.world.entity.ai.navigation.PathNavigation createNavigation(Level level){return new ClassicNavigation(this,level);}
    @Override public void push(Entity other){if(Content.enemy(other)&&Defense.nearDoor(this))return;super.push(other);}
    @Override protected boolean isSunSensitive() { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && tickCount % 20 == 0) Match.chase(this);
    }
}
