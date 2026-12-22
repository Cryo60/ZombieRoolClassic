package me.cryo.zombieroolclassic;
import net.minecraft.world.item.*;
public final class VanillaArsenal {
    public static boolean throughDefenses(net.minecraft.world.entity.Entity entity){
        net.minecraft.world.entity.player.Player player=null;
        if(entity instanceof net.minecraft.world.entity.projectile.Projectile projectile&&projectile.getOwner() instanceof net.minecraft.world.entity.player.Player owner)player=owner;
        else if(entity instanceof net.minecraft.world.entity.player.Player owner){var item=owner.getMainHandItem().getItem();if(item instanceof SwordItem||item instanceof DiggerItem||item instanceof TridentItem)player=owner;}
        return player!=null&&(player.level().isClientSide?ClientState.active:player instanceof net.minecraft.server.level.ServerPlayer server&&Loadout.playing(server));
    }
    public static boolean supports(ItemStack s){var i=s.getItem();return net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(i).getNamespace().equals("minecraft")&&(i instanceof SwordItem||i instanceof DiggerItem||i instanceof BowItem||i instanceof CrossbowItem||i instanceof ShieldItem||i instanceof TridentItem);}
    public static void prepare(ItemStack s){if(s.isEmpty()||!supports(s)||s.getOrCreateTag().getBoolean("ClassicDurability"))return;int maximum=s.getMaxDamage(),damage=s.getDamageValue();s.getOrCreateTag().putBoolean("ClassicDurability",true);s.setDamageValue(Math.min(59,maximum>0?damage*60/maximum:0));}
    private static final java.util.UUID TIER_DAMAGE=java.util.UUID.fromString("cc4962e4-522a-48d4-921a-d3dc981f631b"),RANGED_DAMAGE=java.util.UUID.fromString("cc4962e4-522a-48d4-921a-d3dc981f631c");
    public static void attributes(net.minecraftforge.event.ItemAttributeModifierEvent event){
        var stack=event.getItemStack();
        if(event.getSlotType()!=net.minecraft.world.entity.EquipmentSlot.MAINHAND||!supports(stack)||(!stack.hasTag()||(!stack.getTag().getBoolean("ClassicDurability")&&Upgrades.tier(stack)==0)))return;
        var item=stack.getItem();double multiplier=Upgrades.extraMultiplier(stack);
        if(item instanceof SwordItem||item instanceof DiggerItem||item instanceof TridentItem){
            // Vanilla adds the player's base point and the enchantment after the item modifier.
            double base=1;
            for(var modifier:event.getModifiers().get(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE))if(modifier.getOperation()==net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION)base+=modifier.getAmount();
            double enchant=net.minecraft.world.item.enchantment.EnchantmentHelper.getDamageBonus(stack,net.minecraft.world.entity.MobType.UNDEFINED);
            var attribute=net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE;
            var original=event.getModifiers().get(attribute).stream().filter(m->m.getId().equals(java.util.UUID.fromString("cb3f55d3-645c-4f38-a497-9c13a33db5cf"))).findFirst().orElse(null);
            if(multiplier>1&&original!=null){
                event.removeModifier(attribute,original);
                event.addModifier(attribute,new net.minecraft.world.entity.ai.attributes.AttributeModifier(original.getId(),original.getName(),original.getAmount()+(base+enchant)*(multiplier-1),original.getOperation()));
            }else if(multiplier>1)event.addModifier(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE,new net.minecraft.world.entity.ai.attributes.AttributeModifier(TIER_DAMAGE,"Classic upgrade damage",(base+enchant)*(multiplier-1),net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION));
        }
        if(item instanceof BowItem||item instanceof CrossbowItem||item instanceof TridentItem){
            int power=net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.POWER_ARROWS,stack);
            double damage=item instanceof TridentItem?8:item instanceof BowItem?2+(power>0?.5*power+.5:0):2;
            event.addModifier(Content.RANGED_DAMAGE.get(),new net.minecraft.world.entity.ai.attributes.AttributeModifier(RANGED_DAMAGE,"Classic ranged damage",damage*multiplier,net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION));
        }
    }
}
