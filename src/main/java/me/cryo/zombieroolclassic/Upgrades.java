package me.cryo.zombieroolclassic;

import net.minecraft.world.item.ItemStack;

public final class Upgrades {
    public static final int MAX_TIER=5,TIER_PRICE=30;
    public static int tier(ItemStack stack){if(!stack.hasTag()||!stack.getTag().getBoolean("ClassicPunched"))return 0;return Math.max(1,Math.min(MAX_TIER,stack.getTag().getInt("ClassicPunchTier")));}
    public static float extraMultiplier(ItemStack stack){return 1+.25f*Math.max(0,tier(stack)-1);}
    public static float multiplier(ItemStack stack){return tier(stack)>0?2*extraMultiplier(stack):1;}
    /** Apply a validated tier without payment, for purchases and creator scripts alike. */
    public static void apply(net.minecraft.server.level.ServerLevel level,ItemStack stack,int tier){
        if(tier<1||tier>MAX_TIER||!Purchases.punchable(stack))throw new IllegalArgumentException("Compatible weapon and tier 1..5 required");
        VanillaArsenal.prepare(stack);
        stack.getOrCreateTag().putBoolean("ClassicPunched",true);stack.getOrCreateTag().putInt("ClassicPunchTier",tier);
        if (!(stack.getItem() instanceof me.cryo.zombieroolclassic.GunItem)) {
            var enchants=net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantments(stack);
            if(stack.getItem() instanceof net.minecraft.world.item.CrossbowItem){
                enchants.merge(net.minecraft.world.item.enchantment.Enchantments.QUICK_CHARGE,3,Math::max);
                enchants.merge(net.minecraft.world.item.enchantment.Enchantments.MULTISHOT,1,Math::max);
                enchants.merge(net.minecraft.world.item.enchantment.Enchantments.PIERCING,tier,Math::max);
            }else enchants.merge(stack.getItem() instanceof net.minecraft.world.item.BowItem?net.minecraft.world.item.enchantment.Enchantments.POWER_ARROWS:net.minecraft.world.item.enchantment.Enchantments.SHARPNESS,4+tier,Math::max);
            net.minecraft.world.item.enchantment.EnchantmentHelper.setEnchantments(enchants,stack);
        }
        if(stack.getItem() instanceof me.cryo.zombieroolclassic.GunItem)me.cryo.zombieroolclassic.GunItem.prepare(level,stack);
        else {String base=stack.getOrCreateTag().getString("ClassicPunchName");if(base.isBlank()){base=stack.getHoverName().getString().replaceAll(" \\[Pack-a-Punch[^\\]]*\\]$","");stack.getTag().putString("ClassicPunchName",base);}stack.setHoverName(net.minecraft.network.chat.Component.literal(base+Upgrades.suffix(stack)).withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE));}
    }
    public static String suffix(ItemStack stack){return tier(stack)>0?" [Pack-a-Punch "+tier(stack)+"/"+MAX_TIER+"]":"";}
    public static net.minecraft.network.chat.Component prompt(net.minecraft.server.level.ServerPlayer p){var stack=p.getMainHandItem();return tier(stack)>=MAX_TIER?net.minecraft.network.chat.Component.translatable("zrc.punch.max"):tier(stack)>0?net.minecraft.network.chat.Component.translatable("zrc.punch.next",tier(stack)+1,TIER_PRICE):net.minecraft.network.chat.Component.translatable("zrc.prompt.punch",ClassicMap.get(p.serverLevel()).punchPrice);}
}
