package me.cryo.zombieroolclassic;

import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.level.Level;

public final class ClassicSpider extends Spider {
    public ClassicSpider(EntityType<? extends Spider> type, Level level) { super(type, level); setPersistenceRequired(); }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LeapAtTargetGoal(this, .55f));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
        goalSelector.addGoal(3, new RandomLookAroundGoal(this));
        targetSelector.addGoal(0, new NearestMapPlayerGoal(this));
    }
    @Override public void push(Entity other){if(Content.enemy(other)&&Defense.nearDoor(this))return;super.push(other);}
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public float getPickRadius(){return .35f;}
    @Override public boolean onClimbable(){return false;}
    @Override public void setClimbing(boolean climbing){super.setClimbing(false);}
    @Override public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && tickCount % 20 == 0) Match.chase(this);
    }
}
