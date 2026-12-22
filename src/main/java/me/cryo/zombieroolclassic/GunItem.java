package me.cryo.zombieroolclassic;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.*;
import java.util.*;

public final class GunItem extends Item {
    private static final UUID DAMAGE_ATTRIBUTE=UUID.fromString("498e7b8b-5ab5-401e-afbd-038c9e374ad4");
    @Override public com.google.common.collect.Multimap<net.minecraft.world.entity.ai.attributes.Attribute,net.minecraft.world.entity.ai.attributes.AttributeModifier> getAttributeModifiers(EquipmentSlot slot,ItemStack stack){
        if(slot!=EquipmentSlot.MAINHAND)return super.getAttributeModifiers(slot,stack);
        double damage=stack.getOrCreateTag().contains("ClassicBaseDamage")?stack.getTag().getDouble("ClassicBaseDamage"):spec(null,stack).damage();damage*=Upgrades.multiplier(stack);
        return com.google.common.collect.ImmutableMultimap.of(Content.RANGED_DAMAGE.get(),new net.minecraft.world.entity.ai.attributes.AttributeModifier(DAMAGE_ATTRIBUTE,"Classic ranged damage",damage,net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION));
    }
    public final String id;
    public GunItem(String id) { super(new Item.Properties().stacksTo(1)); this.id = id; }
    public static String identity(ItemStack stack) { return stack.getTag() != null && stack.getTag().contains("ClassicGun") ? stack.getTag().getString("ClassicGun") : ((GunItem)stack.getItem()).id; }
    public static GunSpec spec(Level level, ItemStack stack) {
        String id = identity(stack);
        var custom = level instanceof ServerLevel server ? Packs.get(server).definitions : ClientState.guns;
        return custom.getOrDefault(id, GunSpec.BUILTIN.getOrDefault(id, GunSpec.BUILTIN.get("pistol")));
    }
    public static ItemStack stack(String id) {
        var result = new ItemStack(Content.GUNS.containsKey(id) ? Content.GUNS.get(id).get() : Content.CUSTOM_GUN.get());
        result.getOrCreateTag().putString("ClassicGun", id);
        return result;
    }
    public static void prepare(ServerLevel level, ItemStack stack) {
        if (!(stack.getItem() instanceof GunItem)) return;
        stack.getOrCreateTag().putDouble("ClassicBaseDamage",spec(level,stack).damage());
        var spec = spec(level, stack); stack.setHoverName((GunSpec.BUILTIN.containsKey(spec.id())?Component.translatable("item."+Content.ID+"."+spec.id()):Component.literal(spec.name())).append(Upgrades.suffix(stack)));
        if (spec.model() > 0) stack.getOrCreateTag().putInt("CustomModelData", spec.model());
    }
    public static int ammo(ItemStack stack, GunSpec spec) { return Math.max(0, Math.min(spec.magazine(), stack.getOrCreateTag().contains("ClassicAmmo") ? stack.getTag().getInt("ClassicAmmo") : spec.magazine())); }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return InteractionResultHolder.pass(player.getItemInHand(hand));
    }
    @Override public int getUseDuration(ItemStack stack) { return 72000; }
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.NONE; }
    @Override public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        // Firing is exclusively driven by the attack input packet (left click).
    }
    public static void reload(ServerPlayer p) {
        var stack = p.getMainHandItem(); if (!(stack.getItem() instanceof GunItem)) return;
        var spec = spec(p.level(), stack);
        if (ammo(stack, spec) >= spec.magazine() || stack.getOrCreateTag().contains("ClassicReload")) return;
        int available=reserve(stack,spec);
        if (!p.isCreative() && available == 0) { Match.tell(p,"Réserve vide : rachète des munitions au mur."); return; }
        int ticks=Perks.reloadTicks(p,spec.reloadTicks());stack.getOrCreateTag().putInt("ClassicReloadTicks",ticks);
        stack.getOrCreateTag().putLong("ClassicReload", p.level().getGameTime() + ticks);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.PLAYERS, .5f, 1.5f);
    }
    @Override public void inventoryTick(ItemStack stack, Level level, Entity owner, int slot, boolean selected) {
        if (!(owner instanceof ServerPlayer p)) return;
        prepare(p.serverLevel(), stack);
        var tag=stack.getOrCreateTag();
        if(!selected||tag.contains("ClassicReload")){tag.remove("ClassicBurst");}
        else if(tag.getInt("ClassicBurst")>0&&level.getGameTime()>=tag.getLong("ClassicBurstAt")){
            if(ammo(stack,spec(level,stack))>0||p.isCreative())shoot(p,stack,true);
            else tag.remove("ClassicBurst");
        }
        if (stack.getOrCreateTag().contains("ClassicReload") && level.getGameTime() >= stack.getTag().getLong("ClassicReload")) {
            var spec = spec(level, stack);
            int needed = spec.magazine() - ammo(stack, spec), n = p.isCreative() ? needed : Math.min(needed, reserve(stack,spec));
            if (n > 0) { if (!p.isCreative()) stack.getOrCreateTag().putInt("ClassicReserve",reserve(stack,spec)-n); stack.getOrCreateTag().putInt("ClassicAmmo", ammo(stack, spec) + n); }
            stack.getOrCreateTag().remove("ClassicReload");
        }
    }
    private static void shoot(ServerPlayer p, ItemStack stack) {shoot(p,stack,false);}
    private static void shoot(ServerPlayer p,ItemStack stack,boolean burst) {
        if ((!burst&&p.getCooldowns().isOnCooldown(stack.getItem())) || stack.getOrCreateTag().contains("ClassicReload")) return;
        var spec = spec(p.level(), stack);
        if (ammo(stack, spec) == 0 && !p.isCreative()) { reload(p); return; }
        if(!burst){p.getCooldowns().addCooldown(stack.getItem(), spec.cooldown());stack.getOrCreateTag().putInt("ClassicBurst",spec.burstLength()-1);}
        else stack.getOrCreateTag().putInt("ClassicBurst",stack.getOrCreateTag().getInt("ClassicBurst")-1);
        stack.getOrCreateTag().putLong("ClassicBurstAt",p.level().getGameTime()+2);
        if (!p.isCreative()) stack.getOrCreateTag().putInt("ClassicAmmo", ammo(stack, spec) - 1);
        var level = p.serverLevel(); float damage = spec.damage() * Upgrades.multiplier(stack);
        MuzzleFlash.shoot(p);
        if (spec.action().equals("rocket")) ClassicExplosive.launch(p,true,damage,spec.splashDamage()*Upgrades.multiplier(stack),spec.splashRadius());
        else if(spec.action().equals("ray"))ClassicExplosive.launchRay(p,damage,spec.splashDamage()*Upgrades.multiplier(stack),spec.splashRadius());
        else {
            Vec3 from = p.getEyePosition(), look = p.getLookAngle();
            double spread = spec.spread() * .017453;
            look = look.add(p.getRandom().nextGaussian() * spread, p.getRandom().nextGaussian() * spread, p.getRandom().nextGaussian() * spread).normalize();
            Vec3 to = from.add(look.scale(spec.range()));
            var block = bulletTrace(level,from,to,p);
            if (block.getType() != HitResult.Type.MISS) to = block.getLocation();
            var hit = closestEnemy(level,p,from,to);
            if (hit != null && hit.getEntity() instanceof LivingEntity target) {
                target.invulnerableTime = 0; target.hurt(level.damageSources().playerAttack(p), damage);
                level.sendParticles(ParticleTypes.CRIT, hit.getLocation().x, hit.getLocation().y, hit.getLocation().z, 3, .1, .1, .1, .02);
            }
            Vec3 flash = from.add(look.scale(.7));
            level.sendParticles(ParticleTypes.SMOKE, flash.x, flash.y, flash.z, 2, .03, .03, .03, .01);
        }
        if(ammo(stack,spec)==0&&!p.isCreative())reload(p);
        level.playSound(null, p.blockPosition(), stack.getOrCreateTag().getBoolean("ClassicPunched")?Content.UPGRADED_SHOT.get():spec.action().equals("rocket") ? SoundEvents.FIREWORK_ROCKET_LAUNCH : SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, .6f, spec.id().equals("sniper_rifle") ? .7f : 1.5f);
        LuaScripts.fire(level, "on_shot", Match.get(level).wave, p.getGameProfile().getName());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new me.cryo.zombieroolclassic.api.ClassicEvents.Shot(p,spec.id()));
    }
    public static void fire(ServerPlayer player){var stack=player.getMainHandItem();if(!player.isSpectator()&&stack.getItem() instanceof GunItem)shoot(player,stack);}
    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
    }
    public static int reserve(ItemStack stack,GunSpec spec){return Math.max(0,Math.min(spec.magazine()*6,stack.getOrCreateTag().contains("ClassicReserve")?stack.getTag().getInt("ClassicReserve"):spec.magazine()*6));}
    public static BlockHitResult bulletTrace(Level level,Vec3 from,Vec3 to,Entity shooter){
        var context=new ClipContext(from,to,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,shooter){
            @Override public net.minecraft.world.phys.shapes.VoxelShape getBlockShape(net.minecraft.world.level.block.state.BlockState state,BlockGetter getter,net.minecraft.core.BlockPos pos){
                if(state.getBlock() instanceof net.minecraft.world.level.block.DoorBlock||state.is(Content.BROKEN_DOOR.get())||state.getBlock() instanceof TechnicalBlock)return net.minecraft.world.phys.shapes.Shapes.empty();
                return super.getBlockShape(state,getter,pos);
            }
        };return level.clip(context);
    }
    public static EntityHitResult closestEnemy(Level level,Entity shooter,Vec3 from,Vec3 to){
        EntityHitResult nearest=null;double distance=from.distanceToSqr(to)+.0001;
        for(var enemy:level.getEntities(shooter,new AABB(from,to).inflate(1),e->Content.enemy(e)&&e.isAlive()&&e.isPickable())){
            var bounds=enemy.getBoundingBox().inflate(enemy.getPickRadius());var point=bounds.contains(from)?Optional.of(from):bounds.clip(from,to);
            if(point.isPresent()&&from.distanceToSqr(point.get())<distance){distance=from.distanceToSqr(point.get());nearest=new EntityHitResult(enemy,point.get());}
        }return nearest;
    }
    public static void refill(ServerPlayer p,ItemStack stack){if(!(stack.getItem() instanceof GunItem))return;var spec=spec(p.level(),stack);stack.getOrCreateTag().putInt("ClassicAmmo",spec.magazine());stack.getOrCreateTag().putInt("ClassicReserve",spec.magazine()*6);stack.getTag().remove("ClassicReload");}
    @Override public boolean isFoil(ItemStack stack) { return stack.hasTag() && stack.getTag().getBoolean("ClassicPunched"); }
}
