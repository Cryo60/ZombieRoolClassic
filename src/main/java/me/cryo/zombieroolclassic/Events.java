package me.cryo.zombieroolclassic;

import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraftforge.event.*;
import net.minecraftforge.event.entity.*;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.level.*;
import net.minecraftforge.event.server.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Content.ID)
public final class Events {
    @SubscribeEvent public static void vanillaAttributes(net.minecraftforge.event.ItemAttributeModifierEvent event){VanillaArsenal.attributes(event);}
    @SubscribeEvent public static void enemyContact(LivingEvent.LivingTickEvent event){if(event.getEntity() instanceof Mob mob&&Content.enemy(mob))LuaScripts.enemyContact(mob);}
    @SubscribeEvent public static void starting(ServerAboutToStartEvent event) { Match.clear(); Packs.clear(); LuaScripts.clear();Traps.clear(); }
    @SubscribeEvent public static void started(ServerStartedEvent event) {
        for (ServerLevel level : event.getServer().getAllLevels()) { Match.rules(level); WorldJournal.recover(level); }
    }
    @SubscribeEvent public static void stopped(ServerStoppedEvent event) { Match.clear(); Packs.clear(); LuaScripts.clear();Traps.clear(); }
    @SubscribeEvent public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        if (level.getGameTime() % 20 == 0) Match.rules(level);
        Match.get(level).tick();
        FleshAttraction.tick(level);
        Bonuses.tick(level);
    }
    @SubscribeEvent public static void join(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (WorldJournal.rejectStaleEntity(level,event.getEntity(),event.loadedFromDisk())) { event.setCanceled(true); return; }
        if (event.getEntity() instanceof Mob && !Content.enemy(event.getEntity())) { event.setCanceled(true); return; }
        WorldJournal.entityJoined(level, event.getEntity(), event.loadedFromDisk());
    }
    @SubscribeEvent public static void chunk(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && event.getChunk() instanceof net.minecraft.world.level.chunk.LevelChunk chunk) WorldJournal.chunk(level, chunk);
    }
    @SubscribeEvent public static void death(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) Match.get(player.serverLevel()).died(player);
        if (Content.enemy(event.getEntity()) && event.getEntity().level() instanceof ServerLevel level) Match.get(level).killed(event.getEntity());
    }
    @SubscribeEvent public static void drops(LivingDropsEvent event) {
        if (Content.enemy(event.getEntity())) {
            event.getDrops().clear();
            if(event.getSource().getEntity() instanceof ServerPlayer killer){
                var mob=event.getEntity();int count=1+mob.getRandom().nextInt(4);if(Bonuses.remaining(killer.serverLevel(),Bonuses.Kind.DOUBLE_POINTS)>0)count*=2;
                var flesh=new ItemEntity(mob.level(),mob.getX(),mob.getY()+.25,mob.getZ(),new ItemStack(Items.ROTTEN_FLESH,count));
                flesh.getPersistentData().putUUID("ClassicKillOwner",killer.getUUID());flesh.setTarget(killer.getUUID());flesh.setDefaultPickUpDelay();event.getDrops().add(flesh);
                if(mob.getRandom().nextFloat()<.1f){var barter=java.util.List.of(Items.CARROT,Items.IRON_INGOT,Items.POTATO);var drop=new ItemEntity(mob.level(),mob.getX(),mob.getY()+.25,mob.getZ(),new ItemStack(barter.get(mob.getRandom().nextInt(barter.size()))));drop.getPersistentData().putUUID("ClassicKillOwner",killer.getUUID());drop.setTarget(killer.getUUID());drop.setDefaultPickUpDelay();event.getDrops().add(drop);}
                if(Loadout.playing(killer)){if(killer.getRandom().nextFloat()<.05f){var values=Bonuses.Kind.values();event.getDrops().add(Bonuses.drop(mob,Content.BONUSES.get(values[killer.getRandom().nextInt(values.length)]).get(),null));}
                if(Perks.has(killer,Perks.Kind.VULTURE_AID)&&killer.getRandom().nextFloat()<.2f)event.getDrops().add(Bonuses.drop(mob,Content.AMMO_BAG.get(),killer));}
            }
        }
        if (event.getEntity() instanceof Player) event.getDrops().clear();
    }
    public static boolean phdProtects(ServerPlayer p,net.minecraft.world.damagesource.DamageSource source){return Perks.has(p,Perks.Kind.PHD_FLOPPER)&&(source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION)||source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE)||source.is(net.minecraft.tags.DamageTypeTags.IS_FALL));}
    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void phdAttack(LivingAttackEvent event){if(event.getEntity() instanceof ServerPlayer p&&phdProtects(p,event.getSource())){p.clearFire();event.setCanceled(true);}}
    @SubscribeEvent public static void pvp(LivingAttackEvent event) {
        if (event.getEntity() instanceof Player && event.getSource().getEntity() instanceof Player owner&&owner!=event.getEntity()) event.setCanceled(true);
    }
    @SubscribeEvent(priority=EventPriority.HIGH) public static void combat(LivingHurtEvent event){
        if(event.getEntity() instanceof ServerPlayer p&&Perks.has(p,Perks.Kind.PHD_FLOPPER)){
            if(phdProtects(p,event.getSource())){p.clearFire();event.setCanceled(true);return;}
        }
        if(Content.enemy(event.getEntity())&&event.getSource().getEntity() instanceof ServerPlayer p&&Loadout.playing(p)){
            if(Bonuses.remaining(p.serverLevel(),Bonuses.Kind.INSTANT_KILL)>0)event.setAmount(Float.MAX_VALUE/4);
            else {
                if(Perks.has(p,Perks.Kind.DOUBLE_TAP))event.setAmount(event.getAmount()*2);
                var direct=event.getSource().getDirectEntity();
                if(direct instanceof net.minecraft.world.entity.projectile.Projectile&&direct.getPersistentData().contains("ClassicVanillaTierMultiplier"))event.setAmount(event.getAmount()*direct.getPersistentData().getFloat("ClassicVanillaTierMultiplier"));

            }
        }
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) { Perks.clear(p);Loadout.clearHealth(p);WorldJournal.restorePlayer(p.serverLevel(),p); Match.get(p.serverLevel()).joined(p); Network.assets(p); }
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event){if(event.getEntity() instanceof ServerPlayer p)Perks.clear(p);}
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            var match = Match.get(p.serverLevel());
            if(match.active&&match.participants.contains(p.getUUID()))Loadout.applyHealth(p);
            if (match.active && match.eliminated.contains(p.getUUID())) p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
            Network.assets(p);
        }
    }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) Network.assets(p);
    }
    @SubscribeEvent public static void interact(PlayerInteractEvent.RightClickBlock event) {
        // Block both hands before vanilla DoorBlock.use toggles OPEN. Repairs use F.
        if (event.getLevel() instanceof ServerLevel doorLevel && Match.get(doorLevel).active && doorLevel.getBlockState(event.getPos()).getBlock() instanceof DoorBlock) {
            event.setUseBlock(net.minecraftforge.eventbus.api.Event.Result.DENY);
            event.setUseItem(net.minecraftforge.eventbus.api.Event.Result.DENY);
            event.setCanceled(true);
            event.setCancellationResult(net.minecraft.world.InteractionResult.FAIL);
            return;
        }
        if(event.getEntity() instanceof ServerPlayer mapper&&mapper.isCreative()&&mapper.hasPermissions(2)&&mapper.isShiftKeyDown()&&Purchases.doubleChest(mapper,event.getPos())){var map=ClassicMap.get(mapper.serverLevel());var root=MysteryBox.canonical(mapper.serverLevel(),event.getPos());if(!map.mysteryLocations.remove(root))map.mysteryLocations.add(root);map.setDirty();Match.tell(mapper,map.mysteryLocations.contains(root)?"Emplacement Mystery Box ajouté":"Emplacement Mystery Box retiré");event.setCanceled(true);return;}
        if (!(event.getEntity() instanceof ServerPlayer p) || p.isCreative() || event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        var level = p.serverLevel(); var state = level.getBlockState(event.getPos());
        if(Match.get(level).active&&(Purchases.doubleChest(p,event.getPos())||ClassicMachines.punch(state)||state.getBlock() instanceof DoorBlock))event.setCanceled(true);
        WorldJournal.container(level, event.getPos());
    }
    @SubscribeEvent public static void drop(net.minecraftforge.event.entity.item.ItemTossEvent e){if(e.getPlayer() instanceof ServerPlayer p&&Loadout.playing(p)){e.setCanceled(true);Loadout.give(p,e.getEntity().getItem());}}
    @SubscribeEvent public static void xp(LivingExperienceDropEvent e){if(Content.enemy(e.getEntity()))e.setDroppedExperience(0);}
    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void pickup(EntityItemPickupEvent e){
        if(!Loadout.canCollect(e.getEntity(),e.getItem())){e.setCanceled(true);return;}
        if(e.getEntity() instanceof ServerPlayer p&&Loadout.playing(p)){if(Bonuses.pickup(p,e.getItem())){e.setCanceled(true);return;}int count=e.getItem().getItem().getCount();if(Loadout.absorbDrop(p,e.getItem())){p.take(e.getItem(),count);e.getItem().discard();}e.setCanceled(true);}
    }
    @SubscribeEvent public static void vanillaTierProjectile(EntityJoinLevelEvent e){if(e.getEntity() instanceof net.minecraft.world.entity.projectile.Projectile projectile&&projectile.getOwner() instanceof ServerPlayer p&&Loadout.playing(p)&&VanillaArsenal.supports(p.getMainHandItem()))projectile.getPersistentData().putFloat("ClassicVanillaTierMultiplier",Upgrades.extraMultiplier(p.getMainHandItem()));}
    @SubscribeEvent public static void arrow(EntityJoinLevelEvent e){if(e.getEntity() instanceof net.minecraft.world.entity.projectile.AbstractArrow arrow&&!(arrow instanceof net.minecraft.world.entity.projectile.ThrownTrident)&&arrow.getOwner() instanceof ServerPlayer p&&Loadout.playing(p)){var data=Loadout.data(p);data.putInt("arrows",Math.max(0,data.getInt("arrows")-1));arrow.pickup=net.minecraft.world.entity.projectile.AbstractArrow.Pickup.DISALLOWED;}}
    @SubscribeEvent public static void commands(RegisterCommandsEvent event) { ClassicCommands.register(event.getDispatcher()); }
    @SubscribeEvent public static void immutableRules(net.minecraftforge.event.CommandEvent event) {
        String[] words=event.getParseResults().getReader().getString().trim().split("\\s+");
        if(words.length<3||!words[0].equals("gamerule"))return;
        var fixed=java.util.Map.of("doDaylightCycle","false","keepInventory","true","doMobSpawning","false","doFireTick","false","mobGriefing","false","doImmediateRespawn","true");
        if(fixed.containsKey(words[1])&&!fixed.get(words[1]).equals(words[2])){event.setCanceled(true);event.getParseResults().getContext().getSource().sendFailure(net.minecraft.network.chat.Component.translatable("zrc.rule.fixed",words[1],fixed.get(words[1])));}
    }
}
