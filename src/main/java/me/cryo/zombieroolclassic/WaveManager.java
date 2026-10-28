package me.cryo.zombieroolclassic;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Classic's bounded wave scaling, independent of the original mod. */
public final class WaveManager {
    public static double health(int wave){return wave<=9?10+8*Math.max(0,wave-1):Math.min(20000,74*Math.pow(1.1,wave-9));}
    public static double speed(int wave,boolean spider){return Math.min(spider?.38:.34,(spider?.25:.20)+Math.max(0,wave-1)*.006);}
    public static int count(int wave,int players){return Math.min(1000,(6+3*Math.max(0,wave-1))*Math.max(1,players));}
    public static void apply(Mob mob,int wave){mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health(wave));mob.setHealth(mob.getMaxHealth());mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(speed(wave,mob instanceof ClassicSpider));}
}
