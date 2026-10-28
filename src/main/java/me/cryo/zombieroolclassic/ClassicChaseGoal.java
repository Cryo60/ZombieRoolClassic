package me.cryo.zombieroolclassic;

import net.minecraft.world.entity.ai.goal.ZombieAttackGoal;
import net.minecraft.world.entity.monster.Zombie;

/** Preserve vanilla attacks while pursuing hidden targets and retrying incomplete routes. */
public final class ClassicChaseGoal extends ZombieAttackGoal {
    private final Zombie zombie;
    public ClassicChaseGoal(Zombie zombie){super(zombie,1,true);this.zombie=zombie;}
    @Override public void tick(){
        super.tick();
        if((zombie.tickCount+zombie.getId())%40!=0||zombie.getTarget()==null)return;
        var nav=zombie.getNavigation();var path=nav.getPath();
        if(nav.isDone()||path==null||!path.canReach()){
            nav.stop();nav.moveTo(zombie.getTarget(),1);
        }
    }
}
