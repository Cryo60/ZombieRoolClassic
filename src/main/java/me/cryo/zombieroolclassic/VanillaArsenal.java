package me.cryo.zombieroolclassic;
import net.minecraft.world.item.*;
public final class VanillaArsenal {
    public static boolean supports(ItemStack s){var i=s.getItem();return net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(i).getNamespace().equals("minecraft")&&(i instanceof SwordItem||i instanceof DiggerItem||i instanceof BowItem||i instanceof CrossbowItem||i instanceof ShieldItem||i instanceof TridentItem);}
    public static void prepare(ItemStack s){if(s.isEmpty()||!supports(s)||s.getOrCreateTag().getBoolean("ClassicDurability"))return;int maximum=s.getMaxDamage(),damage=s.getDamageValue();s.getOrCreateTag().putBoolean("ClassicDurability",true);s.setDamageValue(Math.min(59,maximum>0?damage*60/maximum:0));}
}
