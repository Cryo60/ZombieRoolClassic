package me.cryo.zombieroolclassic;
import net.minecraft.world.item.*;
public final class BonusItem extends Item {
    public final Bonuses.Kind kind;
    public BonusItem(Bonuses.Kind kind){super(new Properties().stacksTo(1));this.kind=kind;}
}
