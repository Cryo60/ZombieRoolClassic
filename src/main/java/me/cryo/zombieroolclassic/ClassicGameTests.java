package me.cryo.zombieroolclassic;

import me.cryo.zombieroolclassic.api.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.gametest.*;
import org.luaj.vm2.LuaError;
import java.util.*;

@GameTestHolder(Content.ID)
@PrefixGameTestTemplate(false)
public final class ClassicGameTests {
    public static final class CancelPurchase {
        @SubscribeEvent public void cancel(ClassicEvents.Purchase e) { e.setCanceled(true); }
    }
    @GameTest(template="empty",timeoutTicks=80,batch="lua_gameplay")
    public static void luaGameplayAndVanillaAttributes(GameTestHelper h){
        var level=h.getLevel();var p=FakePlayerFactory.get(level,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"LuaCreator"));p.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);
        var match=Match.get(level);boolean old=match.active;var pos=h.absolutePos(new BlockPos(1,2,1));
        var budget=new LuaScripts.Budget();var globals=LuaScripts.sandbox(budget);globals.set("classic",LuaScripts.api(level,budget));
        level.players().add(p);
        try{
            level.setBlockAndUpdate(pos,Content.TRAP_CONTROL.get().defaultBlockState());level.setBlockAndUpdate(pos.below(),Blocks.REDSTONE_BLOCK.defaultBlockState());match.active=false;
            globals.set("x",pos.getX());globals.set("y",pos.getY());globals.set("z",pos.getZ());
            budget.reset();globals.load("assert(classic.api_version == 2); assert(classic.configure_trap(x,y,z,88,10,2,3)); assert(classic.trap(x,y,z).price == 10)").call();
            match.active=true;match.participants.add(p.getUUID());Loadout.reset(p);Loadout.credit(p,100);
            var sword=new ItemStack(Items.IRON_SWORD);p.getInventory().setItem(0,sword);p.getInventory().selected=0;
            double original=sword.getAttributeModifiers(EquipmentSlot.MAINHAND).get(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).stream().mapToDouble(m->m.getAmount()).sum();
            budget.reset();globals.load("assert(classic.grant_perk('LuaCreator','mule_kick')); assert(classic.has_perk('LuaCreator','mule_kick')); assert(classic.weapon_slots('LuaCreator') == 3); assert(#classic.perks('LuaCreator') == 1); assert(classic.set_weapon_tier('LuaCreator',5)); assert(classic.weapon('LuaCreator').tier == 5); assert(classic.points('LuaCreator') == 100)").call();
            double upgraded=sword.getAttributeModifiers(EquipmentSlot.MAINHAND).get(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).stream().mapToDouble(m->m.getAmount()).sum();
            h.assertTrue(original==5&&upgraded==16,"Vanilla tier five exposes actual melee attributes including the enchanted damage multiplier");
            h.assertTrue(sword.getAttributeModifiers(EquipmentSlot.OFFHAND).isEmpty(),"Upgrade damage applies only in the main hand");
            h.assertTrue(sword.getAttributeModifiers(EquipmentSlot.MAINHAND).get(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).size()==1,"Upgrade preserves the vanilla damage modifier for one correct tooltip value");
            var damage=new net.minecraftforge.event.entity.living.LivingHurtEvent(Content.ZOMBIE.get().create(level),level.damageSources().playerAttack(p),22);Events.combat(damage);h.assertTrue(damage.getAmount()==22,"Upgraded item damage is not multiplied twice on impact");
            var bow=new ItemStack(Items.BOW);Upgrades.apply(level,bow,5);double ranged=bow.getAttributeModifiers(EquipmentSlot.MAINHAND).get(Content.RANGED_DAMAGE.get()).iterator().next().getAmount();h.assertTrue(ranged==14,"Power IX bow exposes doubled base arrow damage as a ranged attribute");
            var untouched=new ItemStack(Items.IRON_SWORD);h.assertTrue(untouched.getAttributeModifiers(EquipmentSlot.MAINHAND).get(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).stream().mapToDouble(m->m.getAmount()).sum()==5,"Untouched vanilla items retain original attributes");
            budget.reset();globals.load("assert(not classic.set_weapon_tier('LuaCreator',1)); assert(classic.activate_trap('LuaCreator',x,y,z)); assert(classic.trap(x,y,z).active); assert(classic.trap(x,y,z).owner == 'LuaCreator'); assert(classic.points('LuaCreator') == 90); assert(not classic.activate_trap('LuaCreator',x,y,z)); assert(not classic.configure_trap(x,y,z,88,0,2,3)); assert(classic.unlock_channel(99)); assert(classic.channel_unlocked(99))").call();
            sword.setDamageValue(20);budget.reset();globals.load("assert(classic.ammo_bag('LuaCreator')); assert(classic.weapon('LuaCreator').durability == 50); assert(classic.activate_bonus('max_ammo')); assert(classic.weapon('LuaCreator').durability == 60); assert(#classic.weapons() > 0); assert(#classic.players() > 0); assert(classic.redstone_powered(x,y,z)); assert(not classic.punch_powered(x,y,z)); assert(not classic.grant_perk('Absent','mule_kick'))").call();
            budget.reset();globals.load("assert(classic.give('LuaCreator','minecraft:bow')); assert(classic.weapon('LuaCreator',2).id == 'minecraft:bow')").call();
            boolean rejected=false;budget.reset();try{globals.load("classic.set_weapon_tier('LuaCreator',6)").call();}catch(LuaError e){rejected=true;}h.assertTrue(rejected,"Lua refuses invalid weapon tiers");
        }finally{Traps.clear(level);Bonuses.clear(level);Perks.clear(p);Loadout.clearHealth(p);p.getInventory().clearContent();level.players().remove(p);match.participants.remove(p.getUUID());match.unlockedChannels.remove(99);match.active=old;level.removeBlock(pos,false);level.removeBlock(pos.below(),false);}
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=80,batch="mule_upgrades")
    public static void muleKickAndUpgradeTiers(GameTestHelper h){
        var level=h.getLevel();var player=FakePlayerFactory.get(level,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"MuleUpgrade"));player.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);var match=Match.get(level);boolean active=match.active;match.active=true;match.participants.add(player.getUUID());level.players().add(player);
        var pos=h.absolutePos(new BlockPos(1,2,1));int oldPrice=ClassicMap.get(level).punchPrice;ClassicMap.get(level).punchPrice=50;
        try{
            player.getInventory().clearContent();Loadout.reset(player);Loadout.give(player,GunItem.stack("pistol"));Loadout.give(player,GunItem.stack("assault_rifle"));h.assertTrue(Loadout.capacity(player)==2&&Loadout.freeSlot(player)<0,"Base loadout has two weapon slots");
            Perks.grant(player,Perks.Kind.MULE_KICK);Loadout.give(player,new ItemStack(Items.TRIDENT));h.assertTrue(Loadout.capacity(player)==3&&player.getInventory().selected==2&&!Loadout.owned(player,new ItemStack(Items.TRIDENT)).isEmpty(),"Mule Kick gives and finds the third weapon");Loadout.enforce(player);h.assertTrue(player.getInventory().getItem(2).is(Items.TRIDENT),"Inventory enforcement preserves Mule Kick's third slot");
            player.getInventory().selected=2;Loadout.give(player,new ItemStack(Items.BOW));h.assertTrue(player.getInventory().getItem(0).getItem() instanceof GunItem&&player.getInventory().getItem(2).is(Items.BOW),"Fourth weapon replaces only the selected Mule Kick slot");
            player.getInventory().getItem(2).setDamageValue(20);Bonuses.activate(level,Bonuses.Kind.MAX_AMMO,30);h.assertTrue(player.getInventory().getItem(2).getDamageValue()==0,"Max Ammo repairs the third weapon");Perks.clear(player);h.assertTrue(Loadout.capacity(player)==2&&player.getInventory().getItem(2).isEmpty()&&player.getInventory().selected==0,"Losing Mule Kick removes its extra weapon and selection");
            player.getInventory().clearContent();var gun=GunItem.stack("assault_rifle");player.getInventory().setItem(0,gun);Loadout.credit(player,200);level.setBlockAndUpdate(pos,Content.PACK_A_PUNCH.get().defaultBlockState());level.setBlockAndUpdate(pos.below(),Blocks.REDSTONE_BLOCK.defaultBlockState());
            for(int tier=1;tier<=5;tier++){Purchases.punch(player,pos);h.assertTrue(Upgrades.tier(gun)==tier,"Pack-a-Punch buys tier "+tier);}
            h.assertTrue(Loadout.wallet(player)==30&&Upgrades.multiplier(gun)==4,"Initial fifty-flesh Pack plus four thirty-flesh tiers reach x4 damage");Purchases.punch(player,pos);h.assertTrue(Upgrades.tier(gun)==5&&Loadout.wallet(player)==30,"Tier cap never charges for a sixth upgrade");
            var saved=ItemStack.of(gun.save(new net.minecraft.nbt.CompoundTag()));h.assertTrue(Upgrades.tier(saved)==5,"Upgrade tier survives inventory serialization");
            var legacy=GunItem.stack("pistol");legacy.getOrCreateTag().putBoolean("ClassicPunched",true);h.assertTrue(Upgrades.tier(legacy)==1,"Old Pack-a-Punch weapons migrate to tier one");
            player.getInventory().setItem(0,legacy);var cancellation=new CancelPurchase();MinecraftForge.EVENT_BUS.register(cancellation);try{Purchases.punch(player,pos);}finally{MinecraftForge.EVENT_BUS.unregister(cancellation);}h.assertTrue(Upgrades.tier(legacy)==1&&Loadout.wallet(player)==30,"Canceled tier purchase changes neither money nor weapon");
            var sword=new ItemStack(Items.IRON_SWORD);sword.getOrCreateTag().putBoolean("ClassicPunched",true);player.getInventory().setItem(0,sword);Purchases.punch(player,pos);h.assertTrue(Upgrades.tier(sword)==2&&Upgrades.extraMultiplier(sword)==1.25f,"Vanilla weapons can buy extra damage tiers");
            h.assertTrue(net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS,sword)==6,"Second vanilla tier has real Sharpness VI");Loadout.credit(player,300);
            for(int tier=3;tier<=5;tier++){Purchases.punch(player,pos);h.assertTrue(net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS,sword)==4+tier,"Vanilla enchantment progresses at every tier");}
            h.assertTrue(sword.getEnchantmentTags().size()==1,"Repeated upgrades replace enchantments without duplicate entries");
            var bow=new ItemStack(Items.BOW);player.getInventory().setItem(0,bow);for(int tier=1;tier<=5;tier++)Purchases.punch(player,pos);
            h.assertTrue(net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.POWER_ARROWS,bow)==9,"Bow reaches real Power IX at tier five");
        }finally{Perks.clear(player);Loadout.clearHealth(player);level.players().remove(player);match.participants.remove(player.getUUID());match.active=active;Bonuses.clear(level);ClassicMap.get(level).punchPrice=oldPrice;player.getInventory().clearContent();level.removeBlock(pos,false);level.removeBlock(pos.below(),false);}
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=80,batch="traps")
    public static void linkedTrapController(GameTestHelper h) throws Exception {
        var level=h.getLevel();var player=new net.minecraftforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"TrapBuyer")){@Override public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source){return false;}};player.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);var match=Match.get(level);boolean active=match.active;match.active=true;match.participants.add(player.getUUID());
        var teammate=new net.minecraftforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"TrapFriend")){@Override public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source){return false;}};teammate.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);
        var grace=net.minecraft.server.level.ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");grace.setAccessible(true);grace.setInt(player,0);grace.setInt(teammate,0);
        var origin=h.absolutePos(new BlockPos(1,2,1));var spikes=origin.east(5);var electric=origin.east(10).above(3);var fire=origin.east(15);var mobs=new ArrayList<net.minecraft.world.entity.Entity>();
        try{
            for(var cell:BlockPos.betweenClosed(origin.offset(-1,-1,-4),origin.offset(17,7,3)))level.setBlock(cell,Blocks.AIR.defaultBlockState(),2|16|32);
            level.setBlockAndUpdate(origin,Content.TRAP_CONTROL.get().defaultBlockState());level.setBlockAndUpdate(spikes,Content.SPIKE_TRAP.get().defaultBlockState());level.setBlockAndUpdate(electric,Content.ELECTRIC_TRAP.get().defaultBlockState());level.setBlockAndUpdate(fire,Content.FIRE_TRAP.get().defaultBlockState());
            var controller=(Traps.Data)level.getBlockEntity(origin);controller.channel=77;controller.price=17;controller.duration=2;controller.cooldown=3;for(var pos:List.of(spikes,electric,fire))((Traps.Data)level.getBlockEntity(pos)).channel=77;
            level.addNewPlayer(player);level.addNewPlayer(teammate);match.participants.add(teammate.getUUID());Loadout.reset(player);Loadout.reset(teammate);Loadout.credit(player,100);h.assertTrue(!Traps.purchase(player,controller)&&Loadout.wallet(player)==100,"Unpowered controller never charges");level.setBlockAndUpdate(origin.west(),Blocks.REDSTONE_BLOCK.defaultBlockState());
            var cancel=new CancelPurchase();MinecraftForge.EVENT_BUS.register(cancel);try{h.assertTrue(!Traps.purchase(player,controller),"Trap purchase is cancellable through Classic API");}finally{MinecraftForge.EVENT_BUS.unregister(cancel);}h.assertTrue(Loadout.wallet(player)==100,"Canceled activation preserves flesh");
            ((net.minecraft.world.level.storage.ServerLevelData)level.getLevelData()).setGameTime((level.getGameTime()/40+1)*40);
            level.setBlockAndUpdate(electric.below(4),Blocks.STONE.defaultBlockState());
            h.assertTrue(Traps.purchase(player,controller)&&Loadout.wallet(player)==83&&Traps.active(level,77)&&!Traps.active(level,78),"Paid controller activates only its own channel");h.assertTrue(!Traps.purchase(player,controller)&&Loadout.wallet(player)==83,"Repeated activation during an active cycle cannot double charge");
            long start=level.getGameTime();((net.minecraft.world.level.storage.ServerLevelData)level.getLevelData()).setGameTime((start/5+1)*5);
            for(var pos:List.of(spikes,electric,fire)){
                var trap=(Traps.Data)level.getBlockEntity(pos);var target=Content.ZOMBIE.get().create(level);target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(20000);target.setHealth(target.getMaxHealth());target.setNoAi(true);target.setPos(trap.area().getCenter());player.setPos(trap.area().getCenter());player.setHealth(player.getMaxHealth());player.invulnerableTime=0;player.getPersistentData().remove("ClassicTrapHurt");teammate.setPos(trap.area().getCenter());teammate.setHealth(teammate.getMaxHealth());float safeHealth=player.getHealth();float friendHealth=teammate.getHealth();level.addFreshEntity(target);mobs.add(target);trap.tick();h.assertTrue(player.getHealth()==safeHealth-4,"Trap hurts only its activation owner by two hearts: "+trap.kind());h.assertTrue(teammate.getHealth()==friendHealth,"Trap never hurts teammates: "+trap.kind());h.assertTrue(target.isDeadOrDying(),"Lethal enemy damage from "+trap.kind());
                player.setHealth(safeHealth);player.invulnerableTime=0;player.getPersistentData().remove("ClassicTrapHurt");Perks.grant(player,Perks.Kind.PHD_FLOPPER);trap.tick();h.assertTrue(player.getHealth()==safeHealth,"PhD blocks all trap self damage: "+trap.kind());Perks.clear(player);
                var tag=trap.saveWithFullMetadata();var restored=(Traps.Data)net.minecraft.world.level.block.entity.BlockEntity.loadStatic(pos,trap.getBlockState(),tag);h.assertTrue(restored!=null&&restored.channel==77,"Trap channel survives save/load");
            }
            var flame=(Traps.Data)level.getBlockEntity(fire);level.setBlockAndUpdate(fire.north(2),Blocks.STONE.defaultBlockState());h.assertTrue(flame.source().distanceTo(flame.end())<2,"Flame stream stops at the first wall");
            h.assertTrue(Traps.spikeExtension(0,0)==0&&Traps.spikeExtension(10,0)==1&&Traps.spikeExtension(30,0)==0,"Spikes extend, pierce and retract each cycle");
            var tag=controller.saveWithFullMetadata();var restored=(Traps.Data)net.minecraft.world.level.block.entity.BlockEntity.loadStatic(origin,controller.getBlockState(),tag);h.assertTrue(restored.price==17&&restored.duration==2&&restored.cooldown==3,"Controller settings survive save/load");
            level.removeBlock(origin.west(),false);h.assertTrue(!Traps.active(level,77),"Cutting controller power immediately stops its traps");level.setBlockAndUpdate(origin.west(),Blocks.REDSTONE_BLOCK.defaultBlockState());h.assertTrue(!Traps.active(level,77)&&!Traps.purchase(player,controller),"Restoring power does not bypass cooldown or reactivate a paid cycle");
            ((net.minecraft.world.level.storage.ServerLevelData)level.getLevelData()).setGameTime(start+101);h.assertTrue(Traps.purchase(player,controller)&&Loadout.wallet(player)==66,"Controller can be paid again after duration and cooldown");
            Traps.clear(level);h.assertTrue(!Traps.active(level,77),"Match cleanup clears trap cycles");
        }finally{teammate.discard();level.players().remove(teammate);match.participants.remove(teammate.getUUID());Loadout.clearHealth(teammate);mobs.forEach(net.minecraft.world.entity.Entity::discard);Traps.clear(level);Perks.clear(player);Loadout.clearHealth(player);match.participants.remove(player.getUUID());match.active=active;player.discard();level.players().remove(player);for(var pos:List.of(origin,origin.west(),spikes,electric,fire))level.removeBlock(pos,false);}
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=60,batch="custom_weapon_creator")
    public static void creatorWeaponAndPhd(GameTestHelper h) throws Exception {
        var level=h.getLevel();var player=FakePlayerFactory.get(level,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"WeaponCreator"));var match=Match.get(level);boolean active=match.active;match.active=true;match.participants.add(player.getUUID());player.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);
        var root=ClassicMap.folder(level);String id="test_creator_"+UUID.randomUUID().toString().replace("-","");var definition=root.resolve("guns/"+id+".json");var texture=root.resolve("guns/textures/"+id+".png");
        try{
            java.nio.file.Files.createDirectories(texture.getParent());var image=new java.awt.image.BufferedImage(16,16,java.awt.image.BufferedImage.TYPE_INT_ARGB);image.setRGB(3,4,0xFF12AB34);var bytes=new java.io.ByteArrayOutputStream();javax.imageio.ImageIO.write(image,"png",bytes);java.nio.file.Files.write(texture,bytes.toByteArray());java.nio.file.Files.writeString(definition,"{\"id\":\""+id+"\",\"name\":\"Creator Weapon\",\"damage\":19,\"magazine\":13,\"category\":\"smg\",\"automatic\":true}");Packs.reload(level);
            var spec=Packs.get(level).custom.get(id);h.assertTrue(spec!=null&&spec.damage()==19&&spec.magazine()==13&&spec.model()>0,"A map maker's JSON creates a new weapon with its own statistics");h.assertTrue(Arrays.equals(Packs.get(level).assets.get("textures/item/pack_"+spec.model()+".png"),bytes.toByteArray()),"Custom sprite is assigned to the synchronized model asset");var weapon=me.cryo.zombieroolclassic.api.ClassicApi.createWeapon(level,id);h.assertTrue(weapon.is(Content.CUSTOM_GUN.get())&&GunItem.identity(weapon).equals(id)&&weapon.getOrCreateTag().getInt("CustomModelData")==spec.model(),"Custom weapon item carries its identity and texture model");
            Perks.grant(player,Perks.Kind.PHD_FLOPPER);
            for(var source:List.of(level.damageSources().inFire(),level.damageSources().onFire(),level.damageSources().lava(),level.damageSources().hotFloor(),level.damageSources().fall(),level.damageSources().explosion(null,player))){player.setSecondsOnFire(5);var attack=new net.minecraftforge.event.entity.living.LivingAttackEvent(player,source,100);Events.phdAttack(attack);h.assertTrue(attack.isCanceled()&&!player.isOnFire(),"PhD cancels before damage/ignition, including self: "+source.getMsgId());}
            h.assertTrue(!Events.phdProtects(player,level.damageSources().mobAttack(Content.ZOMBIE.get().create(level))),"PhD does not cancel ordinary enemy attacks");
        }finally{java.nio.file.Files.deleteIfExists(definition);java.nio.file.Files.deleteIfExists(texture);Packs.reload(level);Perks.clear(player);match.participants.remove(player.getUUID());match.active=active;}
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=60,batch="stop_and_spawn_regression")
    public static void pizzeriaSpawnsAndMatchStop(GameTestHelper h){
        var level=h.getLevel();var origin=h.absolutePos(new BlockPos(1,2,1));
        for(var cell:BlockPos.betweenClosed(origin.offset(-2,-1,-2),origin.offset(7,5,7)))level.setBlock(cell,Blocks.AIR.defaultBlockState(),2|16|32);
        var zombie=Content.ZOMBIE.get().create(level);var spider=Content.SPIDER.get().create(level);
        level.setBlockAndUpdate(origin.below(),Blocks.QUARTZ_BLOCK.defaultBlockState());level.setBlockAndUpdate(origin,Content.ZOMBIE_SPAWNER.get().defaultBlockState());
        h.assertTrue(EnemySpawns.place(level,zombie,origin)&&zombie.getY()==origin.getY()+1,"Unobstructed spawners retain the previous spawn elevation");
        level.setBlockAndUpdate(origin.above(2),Blocks.QUARTZ_BLOCK.defaultBlockState());
        zombie.moveTo(origin.getX()+.5,origin.getY()+1,origin.getZ()+.5,0,0);h.assertTrue(!level.noCollision(zombie),"Pizzeria quartz ceiling reproduces the rejected old spawn");
        for(var side:java.util.List.of(net.minecraft.core.Direction.EAST,net.minecraft.core.Direction.WEST,net.minecraft.core.Direction.NORTH))for(int y=0;y<3;y++)level.setBlockAndUpdate(origin.relative(side).above(y),Blocks.QUARTZ_BLOCK.defaultBlockState());
        h.assertTrue(EnemySpawns.place(level,zombie,origin)&&zombie.getY()==origin.getY(),"Zombie fits at marker height in Pizzeria's two-block high alcove");
        var match=Match.get(level);Channels.configure(level,origin,"2","0");match.unlockedChannels.clear();h.assertTrue(!Channels.active(level,origin),"Lower spawning never bypasses the locked map channel");match.unlockedChannels.add(2);h.assertTrue(Channels.active(level,origin),"Buying the linked obstacle enables its channel");match.unlockedChannels.clear();
        level.setBlockAndUpdate(origin.above(),Blocks.QUARTZ_BLOCK.defaultBlockState());h.assertTrue(!EnemySpawns.place(level,zombie,origin),"A genuinely blocked marker is rejected instead of spawning inside a wall");
        var crawl=origin.east(4);level.setBlockAndUpdate(crawl.below(),Blocks.QUARTZ_BLOCK.defaultBlockState());level.setBlockAndUpdate(crawl,Content.SPIDER_SPAWNER.get().defaultBlockState());level.setBlockAndUpdate(crawl.above(2),Blocks.QUARTZ_BLOCK.defaultBlockState());h.assertTrue(EnemySpawns.place(level,spider,crawl),"Pizzeria's crawlspace still accepts spiders");
        level.removeBlock(origin,false);h.assertTrue(!EnemySpawns.place(level,zombie,origin),"A stale removed marker cannot continue spawning");zombie.discard();spider.discard();
        for(var pos:java.util.List.of(origin,crawl)){level.removeBlock(pos,false);ClassicMap.get(level).spawnerChannels.remove(pos);}ClassicMap.get(level).setDirty();
        var player=FakePlayerFactory.get(level,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"LastPlayer"));player.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);level.players().add(player);match.participants.add(player.getUUID());match.eliminated.add(player.getUUID());match.active=true;
        var obstacle=origin.east(6);level.setBlockAndUpdate(obstacle,Content.OBSTACLE.get().defaultBlockState());level.setBlockAndUpdate(obstacle.above(),Content.OBSTACLE.get().defaultBlockState());
        var lower=(ShopBlock.Data)level.getBlockEntity(obstacle);var upper=(ShopBlock.Data)level.getBlockEntity(obstacle.above());lower.channels="2";upper.channels="";Loadout.credit(player,100);
        ((ShopBlock)Content.OBSTACLE.get()).purchase(player,obstacle.above(),upper);
        h.assertTrue(match.unlockedChannels.contains(2)&&level.getBlockState(obstacle).isAir()&&level.getBlockState(obstacle.above()).isAir(),"Buying Pizzeria's unconfigured upper obstacle still unlocks channel 2 from its lower members");
        ClassicMap.get(level).restore.remove(obstacle);ClassicMap.get(level).restore.remove(obstacle.above());
        var spawned=new java.util.ArrayList<net.minecraft.world.entity.Entity>();
        for(int i=0;i<128;i++){var mob=i%2==0?Content.ZOMBIE.get().create(level):Content.SPIDER.get().create(level);mob.setNoAi(true);mob.setPos(origin.getX()+i%16,origin.getY()+5,origin.getZ()+i/16);level.addFreshEntity(mob);spawned.add(mob);match.enemies.add(mob.getUUID());}
        var keep=new ItemEntity(level,origin.getX(),origin.getY(),origin.getZ(),new ItemStack(Items.DIAMOND));level.addFreshEntity(keep);
        try{match.tick();h.assertTrue(!match.active&&match.enemies.isEmpty()&&spawned.stream().allMatch(net.minecraft.world.entity.Entity::isRemoved),"Last-player elimination safely removes all 128 enemies without corrupting the entity iterator");h.assertTrue(!keep.isRemoved(),"Unrelated entities survive ordinary enemy cleanup");match.stop();}
        finally{keep.discard();spawned.forEach(net.minecraft.world.entity.Entity::discard);level.players().remove(player);match.participants.remove(player.getUUID());match.eliminated.remove(player.getUUID());match.active=false;}
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=60,batch="weapon_balance")
    public static void worldWeaponBalance(GameTestHelper h) throws Exception {
        var level=h.getLevel();var player=new net.minecraftforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"WeaponBalance")){@Override public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source){return false;}};
        var grace=net.minecraft.server.level.ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");grace.setAccessible(true);grace.setInt(player,0);player.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);
        var match=Match.get(level);boolean active=match.active;match.active=true;match.participants.add(player.getUUID());
        level.addNewPlayer(player);
        var directory=ClassicMap.folder(level).resolve("guns");var file=directory.resolve("assault_rifle.json");Packs.exportWeapons(directory);byte[] original=java.nio.file.Files.readAllBytes(file);
        var previousDifficulty=level.getDifficulty();level.getServer().setDifficulty(net.minecraft.world.Difficulty.NORMAL,true);
        var origin=h.absolutePos(new BlockPos(1,2,1));
        try{
            var json=com.google.gson.JsonParser.parseString(new String(original,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();json.addProperty("damage",17);json.addProperty("magazine",37);json.addProperty("automatic",true);json.addProperty("burst",2);java.nio.file.Files.writeString(file,json.toString());Packs.reload(level);
            var rifle=GunItem.stack("assault_rifle");GunItem.prepare(level,rifle);var spec=GunItem.spec(level,rifle);h.assertTrue(spec.damage()==17&&spec.magazine()==37&&spec.burstLength()==2&&spec.automatic(),"Native AR stats reload from this world's JSON");h.assertTrue(!Packs.get(level).custom.containsKey("assault_rifle")&&Packs.get(level).definitions.containsKey("assault_rifle"),"Native overrides stay out of custom model allocation and duplicate mystery box entries");
            Packs.exportWeapons(directory);h.assertTrue(java.nio.file.Files.readString(file).equals(json.toString()),"World edits are never overwritten by default export");
            json.addProperty("damage",-10);java.nio.file.Files.writeString(file,json.toString());Packs.reload(level);h.assertTrue(GunItem.spec(level,rifle).damage()==GunSpec.BUILTIN.get("assault_rifle").damage(),"Invalid world statistics fall back safely");
            h.assertTrue(GunSpec.BUILTIN.get("assault_rifle").damage()==10&&GunSpec.BUILTIN.get("light_rifle").damage()==8&&GunSpec.BUILTIN.get("lmg").damage()==11,"AR, SMG and LMG have stronger defaults");
            for(var pos:BlockPos.betweenClosed(origin.offset(-4,-1,-4),origin.offset(4,4,4)))level.setBlock(pos,Blocks.AIR.defaultBlockState(),2|16|32);
            json.addProperty("damage",17);json.addProperty("spread",0);json.addProperty("burst",1);java.nio.file.Files.writeString(file,json.toString());Packs.reload(level);
            player.setPos(origin.getX()+.5,origin.getY(),origin.getZ()+.5);player.setYRot(0);player.setXRot(0);player.getInventory().setItem(0,rifle);player.getInventory().selected=0;
            var shotTarget=Content.ZOMBIE.get().create(level);shotTarget.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);shotTarget.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(0);shotTarget.setHealth(200);shotTarget.setNoAi(true);shotTarget.setPos(player.position().add(0,0,3));level.addFreshEntity(shotTarget);GunItem.fire(player);h.assertTrue(Math.abs(shotTarget.getHealth()-183)<.01,"Shots use reloaded world damage rather than native defaults");shotTarget.discard();
            Loadout.applyHealth(player);
            for(String kind:List.of("grenade","rocket","ray")){
                player.invulnerableTime=0;player.setHealth(6);var blast=Content.EXPLOSIVE.get().create(level);var tag=new net.minecraft.nbt.CompoundTag();tag.putBoolean("rocket",!kind.equals("grenade"));tag.putBoolean("ray",kind.equals("ray"));tag.putInt("fuse",1);tag.putFloat("damage",100);tag.putFloat("splashDamage",300);tag.putFloat("splashRadius",4);blast.readAdditionalSaveData(tag);blast.setOwner(player);blast.setPos(player.position().add(0,.5,0));blast.tick();h.assertTrue(Math.abs(player.getHealth()-2)<.01,"Self explosion costs exactly two hearts for "+kind+", health="+player.getHealth());
            }
            Perks.grant(player,Perks.Kind.PHD_FLOPPER);player.setHealth(6);var immuneBlast=Content.EXPLOSIVE.get().create(level);var tag=new net.minecraft.nbt.CompoundTag();tag.putInt("fuse",1);tag.putFloat("damage",100);immuneBlast.readAdditionalSaveData(tag);immuneBlast.setOwner(player);immuneBlast.setPos(player.position().add(0,.5,0));immuneBlast.tick();h.assertTrue(player.getHealth()==6,"PhD still prevents explosion self damage");Perks.clear(player);
            player.setPos(origin.getX()+10,origin.getY(),origin.getZ());
            var direct=Content.ZOMBIE.get().create(level);var nearby=Content.ZOMBIE.get().create(level);
            for(var mob:List.of(direct,nearby)){mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(0);mob.setHealth(200);mob.setNoAi(true);}
            direct.setPos(origin.getX()+.5,origin.getY(),origin.getZ()+.5);nearby.setPos(origin.getX()+2,origin.getY(),origin.getZ()+.5);level.addFreshEntity(direct);level.addFreshEntity(nearby);
            var ray=Content.EXPLOSIVE.get().create(level);tag=new net.minecraft.nbt.CompoundTag();tag.putBoolean("rocket",true);tag.putBoolean("ray",true);tag.putInt("fuse",50);tag.putFloat("damage",12);tag.putFloat("splashDamage",42);tag.putFloat("splashRadius",3);ray.readAdditionalSaveData(tag);ray.setOwner(player);ray.onHit(new net.minecraft.world.phys.EntityHitResult(direct,direct.position().add(0,1,0)));
            h.assertTrue(direct.getHealth()<160&&nearby.getHealth()<180,"Raygun direct hits retain a strong three-block area blast");direct.discard();nearby.discard();
        }finally{java.nio.file.Files.write(file,original);Packs.reload(level);Perks.clear(player);Loadout.clearHealth(player);player.discard();match.participants.remove(player.getUUID());match.active=active;level.getServer().setDifficulty(previousDifficulty,true);}
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=40,batch="door_textures")
    public static void doorAtlasAndLibrary(GameTestHelper h){
        for(int frame=0;frame<100;frame++){
            h.assertTrue(TextureKit.doorRow(16,32,frame,false)==0&&TextureKit.doorRow(16,32,frame,true)==16,"A static door keeps its top and bottom across animation ticks");
            h.assertTrue(TextureKit.doorRow(16,16,frame,false)==0&&TextureKit.doorRow(16,16,frame,true)==0,"Square textures fill both door halves");
        }
        h.assertTrue(TextureKit.doorRow(16,64,1,false)==32&&TextureKit.doorRow(16,64,1,true)==48,"Animated door frames advance as complete pairs");
        String[] names={"world/iron.png",null,"world/door.png"};h.assertTrue(TextureKit.importSlot(names,"world/door.png")==2&&TextureKit.importSlot(names,"world/new.png")==1,"Named selection reuses its texture; new imports use an empty slot");
        h.assertTrue(TextureKit.importSlot(new String[]{"one","two"},"three")==-1,"A full library never replaces another texture silently");
        var base=h.absolutePos(new BlockPos(1,2,1));var level=h.getLevel();var door=Content.BLOCKS.getEntries().stream().filter(b->b.getId().getPath().equals("texture_0_door")).findFirst().orElseThrow().get();
        level.setBlockAndUpdate(base.below(),Blocks.STONE.defaultBlockState());level.setBlock(base,door.defaultBlockState(),2|16|32);level.setBlock(base.above(),door.defaultBlockState().setValue(DoorBlock.HALF,net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER),2|16|32);
        var player=FakePlayerFactory.getMinecraft(level);player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        ((DoorBlock)door).use(level.getBlockState(base),level,base,player,net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(base),net.minecraft.core.Direction.NORTH,base,false));
        h.assertTrue(level.getBlockState(base).getValue(DoorBlock.OPEN)&&level.getBlockState(base.above()).getValue(DoorBlock.OPEN),"Textured door opens both halves together");level.removeBlock(base.above(),false);level.removeBlock(base,false);h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=40,batch="texture_import")
    public static void textureImportDimensions(GameTestHelper h) throws Exception {
        var shortTile=new java.awt.image.BufferedImage(16,15,java.awt.image.BufferedImage.TYPE_INT_ARGB);
        shortTile.setRGB(2,0,0xFFAABBCC);shortTile.setRGB(2,14,0xFF112233);
        var output=new java.io.ByteArrayOutputStream();javax.imageio.ImageIO.write(shortTile,"png",output);var original=output.toByteArray();var imported=Packs.textureImport(original);
        var decoded=javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(imported));
        h.assertTrue(decoded.getWidth()==16&&decoded.getHeight()==16&&decoded.getRGB(2,0)==0xFFAABBCC&&decoded.getRGB(2,15)==0xFF112233,"A 16x15 import repeats its last row without stretching pixels");
        h.assertTrue(java.nio.ByteBuffer.wrap(original).getInt(20)==15,"Source bytes stay unchanged");Packs.validatePng(imported,false);
        var door=new java.awt.image.BufferedImage(16,32,java.awt.image.BufferedImage.TYPE_INT_ARGB);output.reset();javax.imageio.ImageIO.write(door,"png",output);var doorBytes=output.toByteArray();h.assertTrue(java.util.Arrays.equals(doorBytes,Packs.textureImport(doorBytes)),"A valid 16x32 atlas is preserved exactly");
        var invalid=new java.awt.image.BufferedImage(16,13,java.awt.image.BufferedImage.TYPE_INT_ARGB);output.reset();javax.imageio.ImageIO.write(invalid,"png",output);boolean rejected=false;try{Packs.textureImport(output.toByteArray());}catch(java.io.IOException expected){rejected=true;}h.assertTrue(rejected,"Other invalid dimensions are still rejected");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=60,batch="vanilla_interactions")
    public static void vanillaRepairsAndSupplies(GameTestHelper h){
        var level=h.getLevel();var player=FakePlayerFactory.get(level,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"VanillaFixes"));
        var match=Match.get(level);boolean active=match.active;match.active=true;match.participants.add(player.getUUID());level.players().add(player);player.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);
        var base=h.absolutePos(new BlockPos(1,2,1));long clock=level.getGameTime();
        try{
            for(var cell:BlockPos.betweenClosed(base.offset(-1,0,-3),base.offset(1,3,1)))level.setBlock(cell,Blocks.AIR.defaultBlockState(),2|16|32);
            level.setBlockAndUpdate(base.below(),Blocks.STONE.defaultBlockState());
            for(var weapon:List.of(Items.IRON_SWORD,Items.IRON_AXE,Items.TRIDENT,Items.BOW,Items.CROSSBOW))for(boolean broken:List.of(false,true)){
                var lower=Content.BARRICADE.get().defaultBlockState().setValue(Defense.STAGE,1);
                var upper=lower.setValue(DoorBlock.HALF,net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER);
                for(var pos:List.of(base,base.above())){
                    var saved=new net.minecraft.nbt.CompoundTag();saved.put("state",net.minecraft.nbt.NbtUtils.writeBlockState(pos.equals(base)?lower:upper));ClassicMap.get(level).restore.put(pos,saved);
                    level.setBlock(pos,broken?Content.BROKEN_DOOR.get().defaultBlockState():pos.equals(base)?lower:upper,2|16|32);
                }
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(weapon));player.setPos(base.getX()+.5,base.getY(),base.getZ()-2);player.setYRot(0);player.setXRot(10);Interaction.release(player);
                h.assertTrue(Defense.lower(level,Interaction.target(player)).equals(base),"Repair targets the defense while holding "+weapon);
                Interaction.use(player,false);h.assertTrue(Interaction.holding(player),"Repair starts with "+weapon);
                for(int tick=0;tick<8;tick++){((net.minecraft.world.level.storage.ServerLevelData)level.getLevelData()).setGameTime(++clock);Interaction.use(player,true);Interaction.tick(player);}
                for(int tick=0;tick<24;tick++){((net.minecraft.world.level.storage.ServerLevelData)level.getLevelData()).setGameTime(++clock);Interaction.use(player,true);Interaction.tick(player);}
                h.assertTrue(level.getBlockState(base).is(Content.BARRICADE.get())&&(broken||level.getBlockState(base).getValue(Defense.STAGE)>1),"Repair finishes with "+weapon);Interaction.release(player);
            }
            for(var item:List.of(Items.IRON_SWORD,Items.IRON_AXE,Items.BOW,Items.CROSSBOW,Items.TRIDENT,Items.SHIELD)){
                var stack=new ItemStack(item);VanillaArsenal.prepare(stack);stack.setDamageValue(25);player.getInventory().setItem(0,stack);player.getInventory().selected=0;Loadout.data(player).putInt("arrows",48);
                h.assertTrue(Bonuses.ammoBag(player)&&stack.getDamageValue()==15,"Ammo bag repairs ten durability even with full arrows: "+item);
                stack.setDamageValue(5);h.assertTrue(Bonuses.ammoBag(player)&&stack.getDamageValue()==0,"Small repairs clamp at zero");h.assertTrue(!Bonuses.ammoBag(player),"Full durability and ammo leave the bag unconsumed");
                stack.setDamageValue(45);Bonuses.activate(level,Bonuses.Kind.MAX_AMMO,30);h.assertTrue(stack.getDamageValue()==0,"Max Ammo fully repairs "+item);
            }
            player.getInventory().clearContent();var thrownStack=new ItemStack(Items.TRIDENT);VanillaArsenal.prepare(thrownStack);thrownStack.setDamageValue(17);thrownStack.getOrCreateTag().putBoolean("ClassicPunched",true);
            var trident=new net.minecraft.world.entity.projectile.ThrownTrident(level,player,thrownStack);trident.pickup=net.minecraft.world.entity.projectile.AbstractArrow.Pickup.ALLOWED;
            var arrows=Loadout.data(player).getInt("arrows");level.addFreshEntity(trident);
            h.assertTrue(trident.pickup==net.minecraft.world.entity.projectile.AbstractArrow.Pickup.ALLOWED&&Loadout.data(player).getInt("arrows")==arrows,"Thrown tridents retain pickup rights and do not consume arrows");
            var nbt=trident.saveWithoutId(new net.minecraft.nbt.CompoundTag());nbt.putBoolean("inGround",true);nbt.putByte("shake",(byte)0);trident.load(nbt);player.getInventory().setItem(0,new ItemStack(Items.IRON_SWORD));player.getInventory().setItem(1,new ItemStack(Items.BOW));trident.playerTouch(player);
            h.assertTrue(!trident.isRemoved(),"A full two-weapon loadout leaves the trident on the ground instead of losing it");
            player.getInventory().setItem(0,ItemStack.EMPTY);trident.playerTouch(player);Loadout.enforce(player);
            var returned=Loadout.owned(player,new ItemStack(Items.TRIDENT));h.assertTrue(trident.isRemoved()&&!returned.isEmpty()&&returned.getDamageValue()==17&&returned.getOrCreateTag().getBoolean("ClassicPunched"),"Owner recovers the thrown trident with durability and upgrade intact");
            var arrow=new net.minecraft.world.entity.projectile.Arrow(level,player);level.addFreshEntity(arrow);h.assertTrue(arrow.pickup==net.minecraft.world.entity.projectile.AbstractArrow.Pickup.DISALLOWED&&Loadout.data(player).getInt("arrows")==arrows-1,"Ordinary arrows still use virtual ammunition");arrow.discard();
        }finally{
            Interaction.release(player);player.getInventory().clearContent();match.participants.remove(player.getUUID());level.players().remove(player);match.active=active;
            for(var pos:List.of(base,base.above())){level.removeBlock(pos,false);ClassicMap.get(level).restore.remove(pos);}ClassicMap.get(level).setDirty();
        }
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=40,batch="difficulty")
    public static void matchForcesNormal(GameTestHelper h){
        var level=h.getLevel();var server=level.getServer();var previous=level.getDifficulty();boolean locked=server.getWorldData().isDifficultyLocked();
        var player=FakePlayerFactory.get(level,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"DifficultyTest"));
        var origin=h.absolutePos(new BlockPos(1,2,1));var enemy=origin.east(3);
        level.setBlockAndUpdate(origin,Content.PLAYER_SPAWNER.get().defaultBlockState());
        level.setBlockAndUpdate(enemy,Content.ZOMBIE_SPAWNER.get().defaultBlockState());
        Channels.configure(level,enemy,"0","0");player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);level.players().add(player);
        var match=Match.get(level);
        try{
            server.setDifficulty(net.minecraft.world.Difficulty.PEACEFUL,true);server.setDifficultyLocked(true);
            match.start();
            h.assertTrue(match.active&&level.getDifficulty()==net.minecraft.world.Difficulty.NORMAL,"Match starts in Normal even when the world was locked to Peaceful");
        }finally{
            match.stop();level.players().remove(player);server.setDifficulty(previous,true);server.setDifficultyLocked(locked);
            level.removeBlock(origin,false);level.removeBlock(enemy,false);ClassicMap.get(level).spawnerChannels.remove(enemy);ClassicMap.get(level).setDirty();
        }
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=40,batch="machine_support")
    public static void machinesOnAlphaSupport(GameTestHelper h){
        var level=h.getLevel();var player=FakePlayerFactory.getMinecraft(level);
        player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        var origin=h.absolutePos(new BlockPos(1,2,1));
        int x=0;
        for(var support:List.of(Content.ALPHA_ACTIVATOR.get(),Content.ALPHA_RECEPTOR.get())){
            var base=origin.east(x);x+=4;
            level.setBlockAndUpdate(base,support.defaultBlockState());
            h.assertTrue(level.getBlockState(base).getCollisionShape(level,base).isEmpty(),"Alpha support keeps its empty entity collision");
            for(var machine:Content.PERK_MACHINES.values()){
                level.removeBlock(base.above(2),false);level.removeBlock(base.above(),false);
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(machine.get()));
                player.getMainHandItem().getItem().useOn(new net.minecraft.world.item.context.UseOnContext(player,net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(base).add(0,.5,0),net.minecraft.core.Direction.UP,base,false)));
                h.assertTrue(level.getBlockState(base.above()).is(machine.get())&&level.getBlockState(base.above(2)).is(machine.get()),"Perk item places both halves on "+support);
                level.updateNeighborsAt(base,support);
                h.assertTrue(level.getBlockState(base.above()).is(machine.get()),"Machine survives support neighbor updates");
                if(support instanceof AlphaReceptorBlock){
                    level.setBlockAndUpdate(base,level.getBlockState(base).setValue(AlphaReceptorBlock.POWERED,true));
                    h.assertTrue(PerkMachine.powered(level,base.above()),"Receptor below the machine supplies power");
                    level.setBlockAndUpdate(base,level.getBlockState(base).setValue(AlphaReceptorBlock.POWERED,false));
                    h.assertTrue(level.getBlockState(base.above()).is(machine.get())&&!PerkMachine.powered(level,base.above()),"Switching the receptor off preserves the machine");
                }
            }
            level.removeBlock(base.above(2),false);level.removeBlock(base.above(),false);level.removeBlock(base,false);
        }
        player.getInventory().clearContent();h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=60,batch="signals")
    public static void alphaAndPunchPower(GameTestHelper h){
        var level=h.getLevel();var origin=h.absolutePos(new BlockPos(1,2,1));
        var a=origin;var b=origin.east(4);var r=origin.south(4);var punch=r.above();
        level.setBlockAndUpdate(a,Content.ALPHA_ACTIVATOR.get().defaultBlockState());
        level.setBlockAndUpdate(b,Content.ALPHA_ACTIVATOR.get().defaultBlockState());
        level.setBlockAndUpdate(r,Content.ALPHA_RECEPTOR.get().defaultBlockState());
        level.setBlockAndUpdate(punch,Content.PACK_A_PUNCH.get().defaultBlockState());
        h.assertTrue(!ClassicMachines.punchPowered(level,punch),"Unpowered receptor does not power the Pack-a-Punch");
        level.setBlockAndUpdate(a.east(),Blocks.REDSTONE_BLOCK.defaultBlockState());
        h.assertTrue(level.getBlockState(r).getValue(AlphaReceptorBlock.POWERED)&&ClassicMachines.punchPowered(level,punch),"Alpha transmits power to a distant receptor and the machine above it");
        level.setBlockAndUpdate(b.east(),Blocks.REDSTONE_BLOCK.defaultBlockState());
        level.removeBlock(a,false);
        h.assertTrue(level.getBlockState(r).getValue(AlphaReceptorBlock.POWERED),"Removing one input preserves the other powered input");
        var saved=MultiReceptorSavedData.get(level).save(new net.minecraft.nbt.CompoundTag());
        var restored=new MultiReceptorSavedData();restored.load(saved);
        h.assertTrue(restored.isActivated("alpha")&&restored.getActivatorPositions("alpha").contains(b)&&restored.getReceptorPositions("alpha").contains(r),"Signal state and positions survive serialization");
        level.removeBlock(b.east(),false);
        h.assertTrue(!level.getBlockState(r).getValue(AlphaReceptorBlock.POWERED)&&!ClassicMachines.punchPowered(level,punch),"Removing the last power source switches the receptor off");
        level.removeBlock(b,false);level.removeBlock(r,false);level.removeBlock(punch,false);
        var torch=origin.south(8);level.setBlockAndUpdate(torch.below(),Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(torch,Blocks.REDSTONE_TORCH.defaultBlockState());
        level.setBlockAndUpdate(torch.above(),Content.PACK_A_PUNCH.get().defaultBlockState());
        h.assertTrue(ClassicMachines.punchPowered(level,torch.above()),"A lit torch directly under Classic Pack-a-Punch powers the machine");
        level.setBlockAndUpdate(torch.above(),Blocks.ENCHANTING_TABLE.defaultBlockState());
        h.assertTrue(ClassicMachines.punchPowered(level,torch.above()),"Vanilla Pack-a-Punch alias uses the same power detection");
        level.setBlockAndUpdate(torch,Blocks.REDSTONE_TORCH.defaultBlockState().setValue(RedstoneTorchBlock.LIT,false));
        h.assertTrue(!ClassicMachines.punchPowered(level,torch.above()),"An unlit torch cannot power the machine");
        level.setBlockAndUpdate(torch,Blocks.REDSTONE_TORCH.defaultBlockState());
        level.setBlockAndUpdate(torch.above(),Blocks.GLASS.defaultBlockState());
        level.setBlockAndUpdate(torch.above(2),Content.PACK_A_PUNCH.get().defaultBlockState());
        h.assertTrue(!level.hasNeighborSignal(torch.above(2))&&ClassicMachines.punchPowered(level,torch.above(2)),"Torch under a non-conducting support powers the machine, as in ZombieRool");
        level.removeBlock(torch,false);
        h.assertTrue(!ClassicMachines.punchPowered(level,torch.above(2)),"Removing the torch under the support cuts machine power");
        level.removeBlock(torch.above(),false);level.removeBlock(torch.above(2),false);h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=100,batch="navigation")
    public static void navigationContract(GameTestHelper h){
        var level=h.getLevel();var origin=h.absolutePos(new BlockPos(0,1,24));
        for(var pos:BlockPos.betweenClosed(origin,origin.offset(24,9,24)))level.setBlock(pos,pos.getY()==origin.getY()?Blocks.STONE.defaultBlockState():Blocks.AIR.defaultBlockState(),2|16|32);
        var player=FakePlayerFactory.get(level,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"RouteTarget"));player.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);
        var zombie=Content.ZOMBIE.get().create(level);zombie.setPos(origin.getX()+5.5,origin.getY()+1,origin.getZ()+10.5);zombie.setOnGround(true);player.setPos(origin.getX()+11.5,origin.getY()+1,origin.getZ()+10.5);zombie.setTarget(player);
        for(int z=3;z<=18;z++)level.setBlock(origin.offset(8,1,z),Blocks.OAK_FENCE.defaultBlockState(),2|16|32);
        var route=zombie.getNavigation().createPath(player,0);h.assertTrue(route!=null&&route.canReach(),"Find a complete route around a long fence instead of running into it");boolean detour=false;for(int n=0;n<route.getNodeCount();n++)if(route.getNode(n).z<origin.getZ()+3||route.getNode(n).z>origin.getZ()+18)detour=true;h.assertTrue(detour,"Fence route goes around an endpoint");
        var chase=new ClassicChaseGoal(zombie);h.assertTrue(chase.canUse(),"Pursuit starts even behind an obstacle");chase.start();chase.tick();h.assertTrue(chase.canContinueToUse()&&!zombie.getNavigation().isDone(),"Pursuit continues without seeing the player");chase.stop();
        for(int z=3;z<=18;z++)level.setBlock(origin.offset(8,1,z),Blocks.AIR.defaultBlockState(),2|16|32);
        for(var pos:BlockPos.betweenClosed(origin.offset(3,5,6),origin.offset(9,5,14)))level.setBlock(pos,Blocks.STONE.defaultBlockState(),2|16|32);
        for(int x=10;x<=14;x++)for(int y=1;y<=14-x;y++)for(int z=9;z<=11;z++)level.setBlock(origin.offset(x,y,z),Blocks.STONE.defaultBlockState(),2|16|32);
        // Rails force this fixture to test the stairs, rather than vanilla's permitted drops.
        for(int x=3;x<=9;x++)for(int z=6;z<=14;z++)if((x==3||x==9||z==6||z==14)&&!(x==9&&z>=9&&z<=11))level.setBlock(origin.offset(x,6,z),Blocks.OAK_FENCE.defaultBlockState(),2|16|32);
        for(int x=10;x<=13;x++)for(int z:List.of(8,12))for(int y=15-x;y<=16-x;y++)level.setBlock(origin.offset(x,y,z),Blocks.STONE.defaultBlockState(),2|16|32);
        zombie.setPos(origin.getX()+5.5,origin.getY()+6,origin.getZ()+10.5);zombie.setOnGround(true);player.setPos(origin.getX()+5.5,origin.getY()+1,origin.getZ()+10.5);zombie.getNavigation().stop();
        route=zombie.getNavigation().createPath(player,0);h.assertTrue(route!=null&&route.canReach()&&route.getEndNode().y==origin.getY()+1,"Find the stairs down to a player under the platform");boolean stairs=false;for(int n=0;n<route.getNodeCount();n++)if(route.getNode(n).x>=origin.getX()+11)stairs=true;h.assertTrue(stairs,"Vertical route uses the distant descending stairs");
        zombie.getNavigation().moveTo(route,1);var retained=zombie.getNavigation().getPath();Match.chase(zombie);h.assertTrue(zombie.getNavigation().getPath()==retained,"Route maintenance preserves the staircase route");
        var door=origin.offset(19,1,10);level.setBlock(door,Content.BROKEN_DOOR.get().defaultBlockState(),2|16|32);level.setBlock(door.above(),Content.BROKEN_DOOR.get().defaultBlockState(),2|16|32);
        zombie.setPos(door.getX()+.5,door.getY(),door.getZ()-.1);var other=Content.ZOMBIE.get().create(level);other.setPos(door.getX()+.8,door.getY(),door.getZ()-.1);zombie.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);other.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);zombie.push(other);other.push(zombie);
        h.assertTrue(zombie.getDeltaMovement().lengthSqr()==0&&other.getDeltaMovement().lengthSqr()==0,"Two enemies do not shove each other sideways inside a doorway");
        zombie.move(MoverType.SELF,new net.minecraft.world.phys.Vec3(0,0,1.5));other.move(MoverType.SELF,new net.minecraft.world.phys.Vec3(0,0,1.5));h.assertTrue(zombie.getZ()>door.getZ()+1&&other.getZ()>door.getZ()+1,"Both zombies pass through the broken doorway");
        zombie.setPos(origin.getX()+20,origin.getY()+1,origin.getZ()+20);other.setPos(zombie.position().add(.3,0,0));zombie.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);other.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);zombie.push(other);h.assertTrue(zombie.getDeltaMovement().lengthSqr()>0,"Ordinary crowd separation stays enabled away from doors");
        h.assertTrue(Content.BROKEN_DOOR.get().defaultBlockState().getBlockPathType(level,door.above(),zombie)==net.minecraft.world.level.pathfinder.BlockPathTypes.OPEN,"Upper door half is headroom, not a second walkable floor");
        // Regression from zrc_castle: a nearby target requires more than 96 walking steps.
        var longOrigin=origin.offset(0,0,40);
        for(var cell:BlockPos.betweenClosed(longOrigin,longOrigin.offset(56,4,4))){int x=cell.getX()-longOrigin.getX(),y=cell.getY()-longOrigin.getY(),z=cell.getZ()-longOrigin.getZ();boolean wall=x==0||x==56||z==0||z==4||z==2&&x<=54;level.setBlock(cell,y==0||wall&&y<=3?Blocks.STONE.defaultBlockState():Blocks.AIR.defaultBlockState(),2|16|32);}
        zombie.setPos(longOrigin.getX()+1.5,longOrigin.getY()+1,longOrigin.getZ()+1.5);zombie.setOnGround(true);player.setPos(longOrigin.getX()+1.5,longOrigin.getY()+1,longOrigin.getZ()+3.5);zombie.setTarget(player);zombie.getNavigation().stop();zombie.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE).setBaseValue(96);
        h.runAfterDelay(2,()->{
            var start=zombie.blockPosition();var region=new net.minecraft.world.level.PathNavigationRegion(level,start.offset(-112,-112,-112),start.offset(112,112,112));var evaluator=new net.minecraft.world.level.pathfinder.WalkNodeEvaluator();evaluator.setCanPassDoors(true);var finder=new net.minecraft.world.level.pathfinder.PathFinder(evaluator,4096);var shortRoute=finder.findPath(region,zombie,Set.of(player.blockPosition()),96,0,1);
            h.assertTrue(shortRoute==null||!shortRoute.canReach(),"Old 96-block walking limit reproduces the castle dead end");
            zombie.getNavigation().stop();var longRoute=zombie.getNavigation().createPath(player,0);h.assertTrue(longRoute!=null&&longRoute.canReach()&&longRoute.getNodeCount()>96,"Nearby player is reached through a detour longer than 96 steps, even with a saved follow range of 96: nodes="+(longRoute==null?0:longRoute.getNodeCount())+", reached="+(longRoute!=null&&longRoute.canReach())+", end="+(longRoute==null?null:longRoute.getEndNode()));
            h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=40,batch="lighting")
    public static void muzzleLight(GameTestHelper h){
        var level=h.getLevel();var p=FakePlayerFactory.get(level,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"LightTest"));var origin=h.absolutePos(new BlockPos(1,1,1));
        for(var pos:BlockPos.betweenClosed(origin.offset(-1,0,-1),origin.offset(1,3,2)))level.setBlock(pos,Blocks.AIR.defaultBlockState(),2|16|32);
        p.setPos(origin.getX()+.5,origin.getY(),origin.getZ()+.5);p.setYRot(0);p.setXRot(0);var pos=BlockPos.containing(p.getEyePosition().add(p.getLookAngle().scale(.6)));MuzzleFlash.shoot(p);
        h.assertTrue(level.getBlockState(pos).is(Content.MUZZLE_FLASH.get())&&level.getBlockState(pos).getLightEmission(level,pos)==15,"Firing creates real level fifteen light");
        h.runAfterDelay(2,()->h.assertTrue(level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK,pos)>=14&&level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK,pos.east())>0,"Flash light propagates into the surrounding world"));
        h.runAfterDelay(6,()->{h.assertTrue(level.getBlockState(pos).is(Blocks.AIR),"Flash disappears automatically after its scheduled tick");h.succeed();});
    }
    @GameTest(template="empty",timeoutTicks=100,batch="sandbox")
    public static void luaIsolation(GameTestHelper h){
        var budget=new LuaScripts.Budget();var globals=LuaScripts.sandbox(budget);
        for(String key:List.of("os","io","luajava","debug","package","require","load","loadfile","dofile","getmetatable","setmetatable","pcall","xpcall","coroutine","string"))h.assertTrue(globals.get(key).isnil(),"Forbidden Lua capability: "+key);
        h.assertTrue(globals.finder==null&&globals.undumper==null&&globals.STDIN==null,"No resource finder, binary loader or host input");
        for(String code:List.of("while true do end","local s='a'; for i=1,40 do s=s..s end","table.insert({},1); local s='a'; for i=1,40 do s=s..s end","function f(n) return 1+f(n+1) end; f(0)","local t={}; for i=1,5000 do table.insert(t,i) end")){
            var b=new LuaScripts.Budget();var g=LuaScripts.sandbox(b);boolean stopped=false;b.reset();try{g.load(code).call();}catch(LuaScripts.ScriptLimit expected){stopped=true;}h.assertTrue(stopped,"Malicious workload must be stopped: "+code);
        }
        budget.reset();globals.load("local t={}; table.insert(t,2); table.insert(t,3); normal=table.concat(t,','); number='wave '..4").call();
        h.assertTrue(globals.get("normal").tojstring().equals("2,3")&&globals.get("number").tojstring().equals("wave 4"),"Safe Lua tables and numeric concatenation remain usable");
        boolean binary=false;try{globals.load(new java.io.ByteArrayInputStream(new byte[]{27,76,117,97}),"binary","b",globals);}catch(Exception expected){binary=true;}h.assertTrue(binary,"Binary Lua chunks are rejected");
        var old=org.luaj.vm2.LuaString.s_metatable;
        try{var other=new org.luaj.vm2.Globals();var pack=new org.luaj.vm2.LuaTable();pack.set("loaded",new org.luaj.vm2.LuaTable());other.set("package",pack);other.load(new org.luaj.vm2.lib.StringLib());var b=new LuaScripts.Budget();var g=LuaScripts.sandbox(b);boolean stopped=false;b.reset();try{g.load("return ('a'):rep(1000000000)").call();}catch(LuaScripts.ScriptLimit expected){stopped=true;}h.assertTrue(stopped,"Another mod's StringLib must not expose unbounded native allocation");}finally{org.luaj.vm2.LuaString.s_metatable=old;}
        var shared=new LuaScripts.Budget(h.getLevel());var aggregate=LuaScripts.sandbox(shared);var work=aggregate.load("local x=0;for i=1,4000 do x=x+i end");boolean aggregateStopped=false;
        for(int callback=0;callback<20;callback++){shared.reset();try{work.call();}catch(LuaScripts.ScriptLimit expected){aggregateStopped=true;break;}}
        h.assertTrue(aggregateStopped,"Repeated callbacks share a dimension-wide tick budget");
        h.succeed();
    }
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void gameplayContract(GameTestHelper helper) throws Exception {
        var level=helper.getLevel(); var player=FakePlayerFactory.getMinecraft(level);
        player.getInventory().clearContent();
        player.getInventory().add(new ItemStack(Items.ROTTEN_FLESH,12));
        helper.assertTrue(Payment.pay(player,10),"Flesh purchase must succeed");
        helper.assertTrue(Payment.count(player,Items.ROTTEN_FLESH)==2,"Flesh exact price");
        for (var item : List.of(Items.IRON_INGOT,Items.POTATO,Items.CARROT)) {
            player.getInventory().clearContent(); player.getInventory().add(new ItemStack(item,2));
            helper.assertTrue(Payment.pay(player,100000),"One barter item pays any price");
            helper.assertTrue(Payment.count(player,item)==1,"Consume exactly one barter item");
        }
        player.getInventory().clearContent(); helper.assertTrue(!Payment.pay(player,10),"No free purchase");
        player.getInventory().add(new ItemStack(Items.IRON_INGOT,2));
        var cancellation=new CancelPurchase(); MinecraftForge.EVENT_BUS.register(cancellation); Match.get(level).active=true;
        try { helper.assertTrue(!ClassicApi.tryPayment(player,ClassicEvents.PurchaseKind.WEAPON,10,ItemStack.EMPTY),"Canceled purchase rejected"); }
        finally { Match.get(level).active=false; MinecraftForge.EVENT_BUS.unregister(cancellation); }
        helper.assertTrue(Payment.count(player,Items.IRON_INGOT)==2,"Canceled purchase must not charge");

        var zombie=Content.ZOMBIE.get().create(level); zombie.setPos(helper.absolutePos(new BlockPos(1,1,1)).getX(),level.getMinBuildHeight()+100,0);
        helper.assertTrue(!zombie.isSunSensitive(),"No sunlight combustion");
        float health=zombie.getHealth(); zombie.hurt(level.damageSources().inFire(),1);
        helper.assertTrue(zombie.getHealth()<health,"Fire damage remains enabled");
        var restrict=Content.RESTRICT.get().defaultBlockState(); var origin=helper.absolutePos(new BlockPos(1,1,1));
        player.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);
        helper.assertTrue(!restrict.getCollisionShape(level,origin,CollisionContext.of(player)).isEmpty(),"Restrict blocks survival players as an invisible wall");
        helper.assertTrue(restrict.getShape(level,origin,CollisionContext.of(player)).isEmpty(),"Restrict has no survival selection hitbox");
        helper.assertTrue(!restrict.getCollisionShape(level,origin,CollisionContext.of(zombie)).isEmpty(),"Enemies cannot pass Restrict");
        for(var block:List.of(Content.PLAYER_SPAWNER.get(),Content.ZOMBIE_SPAWNER.get(),Content.SPIDER_SPAWNER.get())){var state=block.defaultBlockState();helper.assertTrue(state.getCollisionShape(level,origin,CollisionContext.of(zombie)).isEmpty(),"Spawner never blocks entities");helper.assertTrue(state.getShape(level,origin,CollisionContext.of(player)).isEmpty(),"Spawner has no survival selection hitbox");helper.assertTrue(state.getBlockPathType(level,origin,zombie)==net.minecraft.world.level.pathfinder.BlockPathTypes.OPEN,"Spawner does not obstruct navigation");}
        player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);helper.assertTrue(!restrict.getShape(level,origin,CollisionContext.of(player)).isEmpty(),"Mapper can select Restrict");helper.assertTrue(restrict.getCollisionShape(level,origin,CollisionContext.of(player)).isEmpty(),"Creative mapper crosses Restrict");
        var near=FakePlayerFactory.get(level,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"ClassicNear"));
        var far=FakePlayerFactory.get(level,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"ClassicFar"));
        near.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);far.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);
        near.setPos(zombie.getX()+1000,zombie.getY(),zombie.getZ());far.setPos(zombie.getX()+2000,zombie.getY(),zombie.getZ());
        level.players().add(near);level.players().add(far);
        try{new NearestMapPlayerGoal(zombie).start();helper.assertTrue(zombie.getTarget()==near,"Choose closest player even 1000 blocks away");}
        finally{level.players().remove(near);level.players().remove(far);}

        var budget=new LuaScripts.Budget(); var globals=LuaScripts.sandbox(budget);
        helper.assertTrue(globals.get("os").isnil() && globals.get("io").isnil() && globals.get("luajava").isnil() && globals.get("loadfile").isnil(),"Lua capabilities restricted");
        budget.reset(); globals.load("function on_wave_start(wave) value = wave * 2 end").call();
        budget.reset(); globals.get("on_wave_start").call(org.luaj.vm2.LuaValue.valueOf(3)); helper.assertTrue(globals.get("value").toint()==6,"Lua callbacks execute");
        boolean aborted=false; budget.reset(); try { globals.load("while true do end").call(); } catch(LuaScripts.ScriptLimit expected) { aborted=true; }
        helper.assertTrue(aborted,"Lua infinite loops must be interrupted");
        boolean rejected=false; try { new GunSpec("bad","Bad","beam",1,2,1,1,1,0,false,0); } catch(IllegalArgumentException expected) { rejected=true; }
        helper.assertTrue(rejected,"Gun actions are restricted");
        for(int size : List.of(16,32)) {
            var image=new java.awt.image.BufferedImage(size,size,java.awt.image.BufferedImage.TYPE_INT_ARGB); var out=new java.io.ByteArrayOutputStream(); javax.imageio.ImageIO.write(image,"png",out);
            boolean valid=true; try { Packs.validatePng(out.toByteArray(),true); } catch(java.io.IOException expected) { valid=false; }
            helper.assertTrue(valid==(size==16),"Only 16x16 gun sprites accepted");
        }
        BlockPos solid=origin, chest=origin.east(), added=origin.above();
        level.setBlockAndUpdate(solid,Blocks.GOLD_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(chest,Blocks.CHEST.defaultBlockState());
        level.setBlockAndUpdate(added,Blocks.AIR.defaultBlockState());
        ((ChestBlockEntity)level.getBlockEntity(chest)).setItem(0,new ItemStack(Items.DIAMOND,3));
        level.scheduleTick(solid,Blocks.GOLD_BLOCK,5);
        var originalDrop=new ItemEntity(level,origin.getX()+.5,origin.getY()+1,origin.getZ()+.5,new ItemStack(Items.DIAMOND,2));level.addFreshEntity(originalDrop);var originalId=originalDrop.getUUID();
        var glassPos=origin.offset(4,0,0);
        level.setBlockAndUpdate(glassPos,Blocks.GLASS.defaultBlockState());
        var originalGlassState=level.getBlockState(glassPos);
        // GameTests reuse this world: the new fixture must not inherit a previous test's transient journal rows.
        for(var fixture:List.of(solid,chest,added,glassPos))ClassicMap.get(level).restore.remove(fixture);
        WorldJournal.begin(level);WorldJournal.container(level,chest);
        var spider=Content.SPIDER.get().create(level);spider.setNoAi(true);
        var glassMatch=Match.get(level);boolean wasActive=glassMatch.active;
        var contactScript=ClassicMap.folder(level).resolve("scripts/0000_spider_contact_test.lua");
        java.nio.file.Files.createDirectories(contactScript.getParent());
        var previousScript=java.nio.file.Files.exists(contactScript)?java.nio.file.Files.readAllBytes(contactScript):null;
        try {
            glassMatch.active=true;spider.setPos(glassPos.getX()-spider.getBbWidth()/2,glassPos.getY()+.1,glassPos.getZ()+.5);LuaScripts.enemyContact(spider);
            helper.assertTrue(level.getBlockState(glassPos).is(Blocks.GLASS),"No built-in glass breaking without a map script");
            java.nio.file.Files.writeString(contactScript,java.nio.file.Files.readString(java.nio.file.Path.of("../examples/scripts/spider_glass.lua")));LuaScripts.reload(level);
            level.getGameRules().getRule(GameRules.RULE_MOBGRIEFING).set(false,level.getServer());
            for(var glass:List.of(Blocks.GLASS,Blocks.RED_STAINED_GLASS,Blocks.TINTED_GLASS,Blocks.GLASS_PANE,Blocks.BLUE_STAINED_GLASS_PANE)){
                level.setBlockAndUpdate(glassPos,glass.defaultBlockState());
                double face=level.getBlockState(glassPos).getCollisionShape(level,glassPos).bounds().minX+glassPos.getX();
                spider.setPos(face-spider.getBbWidth()/2-.1,glassPos.getY()+.1,glassPos.getZ()+.5);
                glassMatch.active=true;LuaScripts.enemyContact(spider);
                helper.assertTrue(level.getBlockState(glassPos).is(glass),"Nearby glass survives without contact: "+glass);
                spider.setPos(face-spider.getBbWidth()/2,glassPos.getY()+.1,glassPos.getZ()+.5);
                glassMatch.active=false;LuaScripts.enemyContact(spider);
                helper.assertTrue(level.getBlockState(glassPos).is(glass),"Glass survives outside a match: "+glass);
                glassMatch.active=true;LuaScripts.enemyContact(spider);
                helper.assertTrue(level.getBlockState(glassPos).isAir(),"Spider breaks touching glass even with mobGriefing disabled: "+glass);
            }
            level.setBlockAndUpdate(glassPos,Blocks.STONE.defaultBlockState());
            spider.setPos(glassPos.getX()-spider.getBbWidth()/2,glassPos.getY()+.1,glassPos.getZ()+.5);LuaScripts.enemyContact(spider);
            helper.assertTrue(level.getBlockState(glassPos).is(Blocks.STONE),"Spider leaves other blocks intact");
            level.setBlockAndUpdate(glassPos,Blocks.GLASS.defaultBlockState());zombie.setPos(spider.position());LuaScripts.enemyContact(zombie);helper.assertTrue(level.getBlockState(glassPos).is(Blocks.GLASS),"Lua spider rule does not apply to zombies");
            java.nio.file.Files.writeString(contactScript,"-- disabled");LuaScripts.reload(level);LuaScripts.enemyContact(spider);helper.assertTrue(level.getBlockState(glassPos).is(Blocks.GLASS),"Reload removes the previous script's contact rules");
            spider.setClimbing(true);helper.assertTrue(!spider.onClimbable()&&!spider.isClimbing(),"Classic spiders cannot climb walls");
        } finally { glassMatch.active=wasActive;if(previousScript==null)java.nio.file.Files.deleteIfExists(contactScript);else java.nio.file.Files.write(contactScript,previousScript);LuaScripts.reload(level); }
        level.setBlockAndUpdate(solid,Blocks.DIRT.defaultBlockState());
        level.setBlockAndUpdate(added,Blocks.OBSIDIAN.defaultBlockState());
        ((ChestBlockEntity)level.getBlockEntity(chest)).setItem(0,new ItemStack(Items.CARROT,12));
        originalDrop.setItem(new ItemStack(Items.CARROT,20));
        level.scheduleTick(chest,Blocks.CHEST,10);
        var drop=new ItemEntity(level,origin.getX(),origin.getY()+1,origin.getZ(),new ItemStack(Items.IRON_INGOT)); level.addFreshEntity(drop);
        WorldJournal.restore(level);
        helper.assertTrue(level.getBlockState(glassPos)==originalGlassState,"Restore the original block after spider glass destruction");
        helper.assertTrue(level.getBlockState(solid).is(Blocks.GOLD_BLOCK),"Restore changed blocks without leaving world");
        helper.assertTrue(level.getBlockState(added).isAir(),"Restore newly placed blocks");
        var inventory=(ChestBlockEntity)level.getBlockEntity(chest);
        helper.assertTrue(inventory.getItem(0).is(Items.DIAMOND) && inventory.getItem(0).getCount()==3,"Restore chest inventory without block-state changes");
        helper.assertTrue(drop.isRemoved(),"Remove items generated during game");
        helper.assertTrue(level.getEntity(originalId) instanceof ItemEntity restored && restored.getItem().is(Items.DIAMOND)&&restored.getItem().getCount()==2,"Restore original entity contents");
        helper.assertTrue(level.getBlockTicks().hasScheduledTick(solid,Blocks.GOLD_BLOCK)&&!level.getBlockTicks().hasScheduledTick(chest,Blocks.CHEST),"Restore original scheduled ticks and discard game ticks");
        level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(true,level.getServer()); Match.rules(level);
        helper.assertTrue(!level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT),"Immutable daylight rule");
        helper.assertTrue(level.getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY),"Keep inventory engine rule");
        var attack=new net.minecraftforge.event.entity.living.LivingAttackEvent(player,level.damageSources().playerAttack(near),2);MinecraftForge.EVENT_BUS.post(attack);helper.assertTrue(attack.isCanceled(),"PvP damage canceled");
        var match=Match.get(level);match.active=true;match.participants.add(player.getUUID());Loadout.reset(player);
        Loadout.credit(player,20);helper.assertTrue(Payment.pay(player,12)&&Loadout.wallet(player)==8,"Currency charged without inventory items");
        helper.assertTrue(Loadout.grenades(player)==4,"Start with four grenades");for(int i=0;i<4;i++)helper.assertTrue(Loadout.grenade(player),"Consume grenade");helper.assertTrue(!Loadout.grenade(player),"No fifth grenade");Loadout.wave(player);helper.assertTrue(Loadout.grenades(player)==1,"One grenade restored per wave");
        var gun=GunItem.stack("pistol");var spec=GunItem.spec(level,gun);helper.assertTrue(GunItem.reserve(gun,spec)==spec.magazine()*6,"Virtual reserve equals six magazines");gun.getOrCreateTag().putInt("ClassicReserve",0);gun.getTag().putInt("ClassicAmmo",0);GunItem.refill(player,gun);helper.assertTrue(GunItem.ammo(gun,spec)==spec.magazine()&&GunItem.reserve(gun,spec)==spec.magazine()*6,"Wall refill replenishes all ammo");
        player.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);player.getInventory().setItem(0,gun);player.getInventory().selected=0;gun.getOrCreateTag().putInt("ClassicAmmo",0);GunItem.reload(player);helper.assertTrue(gun.getTag().contains("ClassicReload"),"Reload needs no nugget items");gun.getTag().putLong("ClassicReload",level.getGameTime());((GunItem)gun.getItem()).inventoryTick(gun,level,player,0,true);helper.assertTrue(GunItem.ammo(gun,spec)==spec.magazine()&&GunItem.reserve(gun,spec)==spec.magazine()*5,"Reload transfers one magazine from virtual reserve");
        Channels.configure(level,solid,"7","9");helper.assertTrue(!Channels.active(level,solid),"Spawner locked initially");match.unlockedChannels.add(7);helper.assertTrue(Channels.active(level,solid),"Obstacle channel unlocks spawner");match.unlockedChannels.add(9);helper.assertTrue(!Channels.active(level,solid),"Stop channel disables spawner");match.unlockedChannels.clear();
        var gate=origin.offset(0,0,2);var barricade=Content.BARRICADE.get().defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.HALF,net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER).setValue(Defense.STAGE,0);
        level.setBlock(gate,barricade,2|16|32);level.setBlock(gate.above(),barricade.setValue(net.minecraft.world.level.block.DoorBlock.HALF,net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER),2|16|32);
        player.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);
        helper.assertTrue(barricade.getCollisionShape(level,gate,CollisionContext.of(zombie)).isEmpty(),"Enemy passes breached barricade");helper.assertTrue(!barricade.getCollisionShape(level,gate,CollisionContext.of(player)).isEmpty(),"Player blocked by breached barricade like ZR");
        Defense.repair(player,gate.above());helper.assertTrue(level.getBlockState(gate).getValue(Defense.STAGE)==1&&level.getBlockState(gate.above()).getValue(Defense.STAGE)==1,"Repair adds one stage to both halves");
        var broken=Content.BROKEN_DOOR.get().defaultBlockState();helper.assertTrue(broken.getCollisionShape(level,gate,CollisionContext.of(zombie)).isEmpty()&&!broken.getCollisionShape(level,gate,CollisionContext.of(player)).isEmpty(),"Broken vanilla door passes enemies but blocks players");
        helper.assertTrue(WaveManager.health(15)>WaveManager.health(5)&&WaveManager.speed(15,false)>WaveManager.speed(5,false),"Health and speed scale with wave");
        helper.assertTrue(ClassicExplosive.grenadeDamage(16,100,0,3)==41,"Grenade uses flat plus 25 percent max health");
        helper.assertTrue(ClassicExplosive.grenadeDamage(16,100,2,3)<41,"Grenade damage decreases with distance");
        BlockPos route=origin.offset(12,0,0);
        for(int x=0;x<7;x++)for(int z=-1;z<=1;z++){level.setBlock(route.offset(x,-1,z),Blocks.STONE.defaultBlockState(),2|16|32);for(int y=0;y<3;y++)level.setBlock(route.offset(x,y,z),z==0?Blocks.AIR.defaultBlockState():Content.RESTRICT.get().defaultBlockState(),2|16|32);}
        var doorway=route.offset(3,0,0);var closed=Blocks.OAK_DOOR.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.HALF,net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER);
        level.setBlock(doorway,closed,2|16|32);level.setBlock(doorway.above(),closed.setValue(net.minecraft.world.level.block.DoorBlock.HALF,net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER),2|16|32);
        for(var hand:net.minecraft.world.InteractionHand.values())for(var half:List.of(doorway,doorway.above())){
            var click=new net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock(player,hand,half,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(half),net.minecraft.core.Direction.NORTH,half,false));
            MinecraftForge.EVENT_BUS.post(click);helper.assertTrue(click.isCanceled()&&click.getUseBlock()==net.minecraftforge.eventbus.api.Event.Result.DENY,"Players cannot open either door half with either hand during a match");
        }
        zombie.moveTo(route.getX()+.5,route.getY(),route.getZ()+.5,0,0);zombie.setOnGround(true);var path=zombie.getNavigation().createPath(route.offset(6,0,0),0);helper.assertTrue(path!=null&&path.canReach(),"Closed vanilla door remains in enemy navigation routes");
        helper.assertTrue(WaveManager.spawnInterval(1)>WaveManager.spawnInterval(8)&&WaveManager.breakTicks(level)>=401,"Early waves spawn slowly and the break covers the complete transition sound");
        helper.assertTrue(Content.RESTRICT.get().defaultBlockState().getLightBlock(level,origin)==0&&Content.RESTRICT.get().defaultBlockState().getShadeBrightness(level,origin)==1,"Restrict does not shade or block light");
        var shotStart=new net.minecraft.world.phys.Vec3(doorway.getX()+.5,doorway.getY()+1.2,doorway.getZ()-1);
        var shotEnd=shotStart.add(0,0,3);
        helper.assertTrue(GunItem.bulletTrace(level,shotStart,shotEnd,player).getType()==net.minecraft.world.phys.HitResult.Type.MISS,"Bullets traverse closed vanilla defenses");
        level.setBlock(doorway,Content.BARRICADE.get().defaultBlockState(),2|16|32);level.setBlock(doorway.above(),Content.BARRICADE.get().defaultBlockState().setValue(DoorBlock.HALF,net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER),2|16|32);
        helper.assertTrue(GunItem.bulletTrace(level,shotStart,shotEnd,player).getType()==net.minecraft.world.phys.HitResult.Type.MISS,"Bullets traverse intact barricades");
        zombie.setPos(player.getEyePosition());level.addFreshEntity(zombie);var point=player.getEyePosition().add(0,.1,0);
        helper.assertTrue(GunItem.closestEnemy(level,player,point,point.add(0,0,4))!=null,"An enemy enclosing the ray origin is still hit");
        zombie.discard();
        var ownedDrop=new ItemEntity(level,0,0,0,new ItemStack(Items.ROTTEN_FLESH));ownedDrop.getPersistentData().putUUID("ClassicKillOwner",player.getUUID());
        helper.assertTrue(Loadout.canCollect(player,ownedDrop)&&!Loadout.canCollect(near,ownedDrop),"Only the killer can collect their visible flesh drop");
        var cropDrop = new ItemEntity(level, player.getX(), player.getY(), player.getZ(), new ItemStack(Items.CARROT, 4));
        int carrots = Loadout.data(player).getInt("carrot");
        helper.assertTrue(!Loadout.absorbDrop(player, cropDrop) && Loadout.data(player).getInt("carrot") == carrots,
                "Harvested carrots do not fund purchases");
        cropDrop.getPersistentData().putUUID("ClassicKillOwner", player.getUUID());
        helper.assertTrue(!Loadout.absorbDrop(near, cropDrop) && Loadout.absorbDrop(player, cropDrop)
                && Loadout.data(player).getInt("carrot") == carrots + 4, "Enemy barter loot still credits its owner");
        Loadout.data(player).putInt("carrot", carrots);
        ownedDrop.setPos(player.position().add(3,0,0));var beforePull=ownedDrop.position();helper.assertTrue(FleshAttraction.pull(ownedDrop,player)&&ownedDrop.getDeltaMovement().dot(player.position().subtract(ownedDrop.position()))>0&&ownedDrop.position().equals(beforePull),"Flesh accelerates toward its owner without teleporting or crediting remotely");helper.assertTrue(!FleshAttraction.pull(ownedDrop,near),"Another player cannot attract a reserved drop");
        helper.assertTrue(Content.SPIDER.get().create(level).getPickRadius()>=.35f,"Crawler hit detection extends beyond its small physical body");
        var captured=ClassicMap.get(level);captured.remember(level,doorway);captured.remember(level,doorway.above());
        level.setBlock(doorway,Content.BROKEN_DOOR.get().defaultBlockState(),2|16|32);level.setBlock(doorway.above(),Content.BROKEN_DOOR.get().defaultBlockState(),2|16|32);
        for(int z=-3;z<0;z++)for(int y=0;y<3;y++)level.setBlock(doorway.offset(0,y,z),Blocks.AIR.defaultBlockState(),2|16|32);
        player.setPos(doorway.getX()+.5,doorway.getY(),doorway.getZ()-2);player.setYRot(0);player.setXRot(10);Interaction.use(player,false);
        helper.assertTrue(Interaction.holding(player),"Holding F targets the invisible door: target="+Interaction.target(player)+", eye="+player.getEyePosition()+", look="+player.getLookAngle()+", playing="+Loadout.playing(player));
        player.setYRot(180);player.setXRot(0);
        long time=level.getGameTime();
        for(int step=1;step<=8;step++){((net.minecraft.world.level.storage.ServerLevelData)level.getLevelData()).setGameTime(time+Math.min(30,step*4));Interaction.use(player,true);if(step==7)helper.assertTrue(level.getBlockState(doorway).is(Content.BROKEN_DOOR.get())&&Interaction.progress(player)>800,"Door remains broken until the thirty-tick hold finishes");Interaction.tick(player);}
        helper.assertTrue(!level.getBlockState(doorway).is(Content.BROKEN_DOOR.get()),"A thirty-tick hold repairs the door while looking away");Interaction.release(player);
        match.active=false;match.participants.clear();
        var obstacle=origin.offset(0,0,6);
        for(var pos:List.of(obstacle,obstacle.above(),obstacle.east(),obstacle.east(3)))level.setBlockAndUpdate(pos,Content.OBSTACLE.get().defaultBlockState());
        helper.assertTrue(ShopBlock.connected(level,obstacle).size()==3,"Obstacle groups include only connected obstacle blocks");
        player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);player.setPos(obstacle.getX(),obstacle.getY(),obstacle.getZ());player.getInventory().setItem(0,GunItem.stack("pistol"));level.getServer().getPlayerList().getOps().add(new net.minecraft.server.players.ServerOpListEntry(player.getGameProfile(),2,false));
        helper.assertTrue(Content.RESTRICT.get().defaultBlockState().getShape(level,obstacle,CollisionContext.empty()).bounds()!=null,"Particle engine can safely query technical block bounds");
        helper.assertTrue(Content.RESTRICT.get().defaultBlockState().getShape(level,obstacle,CollisionContext.of(near)).isEmpty(),"Technical markers stay unselectable for adventure players");
        helper.assertTrue(Blocks.OAK_DOOR.defaultBlockState().getCollisionShape(level,obstacle,CollisionContext.of(player)).isEmpty(),"Creative player traverses vanilla doors");
        helper.assertTrue(Content.BARRICADE.get().defaultBlockState().getCollisionShape(level,obstacle,CollisionContext.of(player)).isEmpty()&&Content.BROKEN_DOOR.get().defaultBlockState().getCollisionShape(level,obstacle,CollisionContext.of(player)).isEmpty(),"Creative player traverses both defense door types");
        helper.assertTrue(Content.OBSTACLE.get().defaultBlockState().getCollisionShape(level,obstacle,CollisionContext.of(player)).isEmpty(),"Creative player traverses buyable obstacles");
        var shopData=(ShopBlock.Data)level.getBlockEntity(obstacle);var nextData=(ShopBlock.Data)level.getBlockEntity(obstacle.east());
        for(var material:List.of(Blocks.OAK_FENCE,Blocks.GLASS_PANE,Blocks.IRON_BARS)){
            shopData.mimic=material.defaultBlockState();nextData.mimic=material.defaultBlockState();
            helper.assertTrue(Mimics.connected(level,obstacle,shopData.mimic).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.EAST)&&Mimics.connected(level,obstacle.east(),nextData.mimic).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WEST),"Mimic fence, pane and iron bar connections are mutual");
        }
        var previousMenu=player.containerMenu;player.getInventory().setItem(0,new ItemStack(Blocks.BRICKS));
        ((ShopBlock)Content.OBSTACLE.get()).use(shopData.getBlockState(),level,obstacle,player,net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(obstacle),net.minecraft.core.Direction.NORTH,obstacle,false));
        helper.assertTrue(shopData.mimic.is(Blocks.BRICKS)&&player.containerMenu==previousMenu,"Applying a mimic block does not open its configuration interface");player.getInventory().setItem(0,GunItem.stack("pistol"));
        var menu=new ShopMenu(1,player.getInventory(),obstacle,true,10,"",0,ItemStack.EMPTY);
        helper.assertTrue(menu.stillValid(player),"Mapper can configure shop: creative="+player.isCreative()+", op="+player.hasPermissions(2)+", distance="+player.distanceToSqr(obstacle.getX()+.5,obstacle.getY()+.5,obstacle.getZ()+.5)+", entity="+level.getBlockEntity(obstacle));
        menu.clicked(28,0,net.minecraft.world.inventory.ClickType.PICKUP,player);
        helper.assertTrue(menu.selected().is(Content.GUNS.get("pistol").get())&&player.getInventory().getItem(0).is(Content.GUNS.get("pistol").get()),"Creative weapon slot copies the selected inventory item");
        var placement=origin.offset(24,0,4);for(var cell:List.of(placement,placement.above(),placement.east(),placement.east().above()))level.setBlock(cell,Blocks.AIR.defaultBlockState(),2|16|32);var floor=placement.below();level.setBlockAndUpdate(floor,Blocks.STONE.defaultBlockState());level.setBlock(placement,Blocks.AIR.defaultBlockState(),2|16|32);level.setBlock(placement.above(),Blocks.TALL_GRASS.defaultBlockState(),2|16|32);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Content.BARRICADE.get()));player.setYRot(180);
        player.getMainHandItem().getItem().useOn(new net.minecraft.world.item.context.UseOnContext(player,net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(floor).add(0,.5,0),net.minecraft.core.Direction.UP,floor,false)));
        helper.assertTrue(level.getBlockState(placement).is(Content.BARRICADE.get())&&level.getBlockState(placement.above()).is(Content.BARRICADE.get()),"Actual two-block item placement survives neighbour updates with replaceable vegetation above");
        var paired=placement.east();level.setBlockAndUpdate(paired.below(),Blocks.STONE.defaultBlockState());level.setBlock(paired,Blocks.AIR.defaultBlockState(),2|16|32);level.setBlock(paired.above(),Blocks.AIR.defaultBlockState(),2|16|32);
        player.getMainHandItem().getItem().useOn(new net.minecraft.world.item.context.UseOnContext(player,net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(paired.below()).add(0,.5,0),net.minecraft.core.Direction.UP,paired.below(),false)));
        match.active=true;zombie=Content.ZOMBIE.get().create(level);zombie.setTarget(player);zombie.setPos(placement.getX()+.5,placement.getY(),placement.getZ()+.1);Defense.attack(zombie);((net.minecraft.world.level.storage.ServerLevelData)level.getLevelData()).setGameTime(level.getGameTime()+60);Defense.attack(zombie);
        helper.assertTrue(level.getBlockState(placement).getValue(Defense.STAGE)==4&&level.getBlockState(paired).getValue(Defense.STAGE)==4&&level.getBlockState(paired.above()).getValue(Defense.STAGE)==4,"A zombie removes one shared stage from both barricade leaves and both halves");match.active=false;
        // Ctrl + copy preserves settings through real placement, including SavedData links.
        var copyBase=origin.offset(32,0,0);
        for(var marker:List.of(Content.PLAYER_SPAWNER.get(),Content.ZOMBIE_SPAWNER.get(),Content.SPIDER_SPAWNER.get())){
            var source=copyBase;var destination=copyBase.east(3);level.setBlockAndUpdate(source,marker.defaultBlockState());Channels.configure(level,source,"7,8","9");
            var copied=ConfiguredBlocks.copy(level,source);helper.assertTrue(copied.getTag().getCompound("ClassicSpawnerChannels").getString("start").equals("7,8"),"Spawner copy includes its configured links");
            level.setBlockAndUpdate(destination.below(),Blocks.STONE.defaultBlockState());level.setBlock(destination,Blocks.AIR.defaultBlockState(),2|16|32);player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,copied);
            copied.getItem().useOn(new net.minecraft.world.item.context.UseOnContext(player,net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(destination.below()).add(0,.5,0),net.minecraft.core.Direction.UP,destination.below(),false)));
            var settings=ClassicMap.get(level).spawnerChannels.get(destination);helper.assertTrue(level.getBlockState(destination).is(marker)&&settings!=null&&settings.getString("start").equals("7,8")&&settings.getString("stop").equals("9"),"Placed copied spawner retains both channel lists");
            settings.putString("start","12");helper.assertTrue(ClassicMap.get(level).spawnerChannels.get(source).getString("start").equals("7,8"),"Copied spawner settings do not share mutable state");level.removeBlock(destination,false);level.removeBlock(source,false);
        }
        for(var shop:List.of(Content.OBSTACLE.get(),Content.WEAPON.get())){
            var source=copyBase;var destination=copyBase.east(3);level.setBlockAndUpdate(source,shop.defaultBlockState());var original=(ShopBlock.Data)level.getBlockEntity(source);original.price=321;original.channels="7,8";original.redstoneMode=2;original.emitting=true;original.mimic=Blocks.IRON_BARS.defaultBlockState();original.item=GunItem.stack("magnum");original.from=source.offset(-1,0,0);original.to=source.offset(1,2,0);original.setChanged();
            var copied=ConfiguredBlocks.copy(level,source);level.setBlockAndUpdate(destination.below(),Blocks.STONE.defaultBlockState());level.setBlock(destination,Blocks.AIR.defaultBlockState(),2|16|32);player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,copied);
            copied.getItem().useOn(new net.minecraft.world.item.context.UseOnContext(player,net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(destination.below()).add(0,.5,0),net.minecraft.core.Direction.UP,destination.below(),false)));
            var placed=(ShopBlock.Data)level.getBlockEntity(destination);helper.assertTrue(placed!=null&&placed.price==321&&placed.channels.equals("7,8")&&placed.redstoneMode==2&&!placed.emitting&&placed.mimic.is(Blocks.IRON_BARS)&&GunItem.identity(placed.item).equals("magnum"),"Copied obstacle and wall weapon retain price, channels, mimic, redstone mode and configured gun");
            helper.assertTrue(placed.from.equals(destination.offset(-1,0,0))&&placed.to.equals(destination.offset(1,2,0)),"Copied region follows its new placement instead of targeting the original");
            level.removeBlock(destination,false);level.removeBlock(source,false);
        }
        player.getInventory().clearContent();player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,GunItem.stack("pistol"));
        var map=ClassicMap.get(level);level.setBlockAndUpdate(origin.above(3),Content.PLAYER_SPAWNER.get().defaultBlockState());level.setBlockAndUpdate(origin.east(8),Content.ZOMBIE_SPAWNER.get().defaultBlockState());Channels.configure(level,origin.above(3),"1","0");map.markers.clear();
        var doubles=new HashSet<BlockPos>();
        for(int box=0;box<3;box++){var root=origin.offset(box*3,0,9);var left=Blocks.CHEST.defaultBlockState().setValue(ChestBlock.TYPE,net.minecraft.world.level.block.state.properties.ChestType.LEFT);var other=root.relative(ChestBlock.getConnectedDirection(left));level.setBlock(root,left,2|16|32);level.setBlock(other,left.setValue(ChestBlock.TYPE,net.minecraft.world.level.block.state.properties.ChestType.RIGHT),2|16|32);doubles.add(MysteryBox.canonical(level,root));}
        level.players().add(player);
        try{
            level.getServer().setDifficulty(net.minecraft.world.Difficulty.PEACEFUL,true);level.getServer().setDifficultyLocked(true);
            match.start();helper.assertTrue(level.getDifficulty()==net.minecraft.world.Difficulty.NORMAL,"Starting a match forces Normal even from locked Peaceful");level.getServer().setDifficultyLocked(false);helper.assertTrue(match.active&&match.intermission==100,"Starting a configured match creates its restoration snapshot and enters countdown");
            helper.assertTrue(player.getMaxHealth()==6&&player.getHealth()==6,"A match starts with three full hearts");
            int originalWallet=Loadout.wallet(player);level.getServer().getCommands().getDispatcher().execute("zrc flesh add 125",player.createCommandSourceStack());helper.assertTrue(Loadout.wallet(player)==originalWallet+125,"Flesh command credits the virtual account");
            helper.assertTrue(MysteryBox.activePosition(level)!=null&&level.getBlockState(MysteryBox.activePosition(level)).getBlock() instanceof ChestBlock,"A placed double chest becomes an active mystery box automatically");
            helper.assertTrue(map.positions("player").contains(origin.above(3))&&match.active,"Start repairs a stale marker index and permits a gated player anchor with active enemies");
            int inactive=0;for(var root:doubles)if(!root.equals(MysteryBox.activePosition(level))){helper.assertTrue(level.getBlockState(root).is(Blocks.STRIPPED_SPRUCE_WOOD),"Inactive mystery boxes use stripped spruce wood");inactive++;}helper.assertTrue(inactive+(doubles.contains(MysteryBox.activePosition(level))?1:0)==3,"All newly placed mystery boxes are discovered and masked unless chosen");
            Loadout.credit(player,100);MysteryBox.interact(player,MysteryBox.activePosition(level));var center=MysteryBox.displayCenter(level);
            var previews=level.getEntitiesOfClass(net.minecraft.world.entity.Display.ItemDisplay.class,new net.minecraft.world.phys.AABB(center,center).inflate(2));
            helper.assertTrue(previews.size()==1&&previews.get(0).position().distanceToSqr(center)<.00001,"Mystery preview is an item display at the center above the double chest");
            helper.assertTrue(level.getEntitiesOfClass(net.minecraft.world.entity.decoration.ArmorStand.class,new net.minecraft.world.phys.AABB(center,center).inflate(3)).isEmpty(),"Mystery box creates no armor stands");
            long boxTime=level.getGameTime();((net.minecraft.world.level.storage.ServerLevelData)level.getLevelData()).setGameTime(boxTime+100);MysteryBox.interact(player,MysteryBox.activePosition(level));Loadout.credit(player,1000);var initialBox=MysteryBox.activePosition(level);boolean moved=false;
            for(int attempt=0;attempt<13&&!moved;attempt++){int balance=Loadout.wallet(player);MysteryBox.interact(player,MysteryBox.activePosition(level));((net.minecraft.world.level.storage.ServerLevelData)level.getLevelData()).setGameTime(level.getGameTime()+100);MysteryBox.tick(level);moved=!MysteryBox.activePosition(level).equals(initialBox);if(moved)helper.assertTrue(Loadout.wallet(player)==balance&&level.getBlockState(initialBox).is(Blocks.STRIPPED_SPRUCE_WOOD),"A moving box refunds its roll and masks the old location");else MysteryBox.interact(player,MysteryBox.activePosition(level));}
            helper.assertTrue(moved,"Mystery box relocates during play after the ZR four-to-twelve-use threshold");
            var instant=origin.offset(0,0,16);level.setBlockAndUpdate(instant,Content.WEAPON.get().defaultBlockState());var instantShop=(ShopBlock.Data)level.getBlockEntity(instant);instantShop.item=GunItem.stack("sniper_rifle");instantShop.price=10;
            for(int z=-3;z<0;z++)for(int y=0;y<3;y++)level.setBlock(instant.offset(0,y,z),Blocks.AIR.defaultBlockState(),2|16|32);player.setPos(instant.getX()+.5,instant.getY(),instant.getZ()-2);player.setYRot(0);player.setXRot(25);int walletBefore=Loadout.wallet(player);Interaction.release(player);Interaction.use(player,false);
            helper.assertTrue(!Loadout.owned(player,instantShop.item).isEmpty()&&Loadout.wallet(player)==walletBefore-10&&!Interaction.holding(player),"One F press instantly purchases a wall weapon without a progress hold");Interaction.use(player,true);helper.assertTrue(Loadout.wallet(player)==walletBefore-10,"Holding F after an instant purchase does not pay repeatedly");Interaction.release(player);
            var purchasedWeapon=player.getMainHandItem();instantShop.item=new ItemStack(Content.GRENADE.get());Loadout.data(player).putInt("grenades",1);walletBefore=Loadout.wallet(player);Interaction.use(player,false);Interaction.release(player);
            helper.assertTrue(Loadout.grenades(player)==4&&player.getMainHandItem()==purchasedWeapon&&Loadout.wallet(player)==walletBefore-10,"Wall grenades fully refill the reserve without replacing the held gun");
            walletBefore=Loadout.wallet(player);Interaction.use(player,false);Interaction.release(player);helper.assertTrue(Loadout.wallet(player)==walletBefore,"A full grenade reserve is not charged");
            instantShop.item=GunItem.stack("pistol");var chalkPosition=player.position();player.setPos(instant.getX()+.5,instant.getY(),instant.getZ()+2);player.setYRot(180);player.setXRot(25);Interaction.use(player,false);Interaction.release(player);helper.assertTrue(Loadout.wallet(player)==walletBefore&&Interaction.prompt(player).getString().isEmpty(),"Back of a chalk block has no purchase or purchase prompt");player.setPos(chalkPosition);player.setYRot(0);player.setXRot(25);
            var attributeGun=GunItem.stack("sniper_rifle");GunItem.prepare(level,attributeGun);double attributeDamage=attributeGun.getAttributeModifiers(EquipmentSlot.MAINHAND).get(Content.RANGED_DAMAGE.get()).iterator().next().getAmount();attributeGun.getOrCreateTag().putBoolean("ClassicPunched",true);helper.assertTrue(attributeDamage==GunItem.spec(level,attributeGun).damage()&&attributeGun.getAttributeModifiers(EquipmentSlot.MAINHAND).get(Content.RANGED_DAMAGE.get()).iterator().next().getAmount()==attributeDamage*2,"Gun damage and its upgrade are exposed as ranged attributes");
            var bonusMob=Content.ZOMBIE.get().create(level);bonusMob.setPos(player.position().add(6,0,0));var groundBonus=Bonuses.drop(bonusMob,Content.BONUSES.get(Bonuses.Kind.MAX_AMMO).get(),null);groundBonus.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);level.addFreshEntity(groundBonus);Bonuses.tick(level);helper.assertTrue(!groundBonus.isNoGravity()&&groundBonus.getDeltaMovement().lengthSqr()==0,"Bonus attraction does not reach beyond five blocks");groundBonus.setPos(player.position().add(4,0,0));Bonuses.tick(level);helper.assertTrue(groundBonus.isNoGravity()&&FleshAttraction.phasing(groundBonus)&&groundBonus.getDeltaMovement().x<0&&groundBonus.getDeltaMovement().length()<=.12,"Nearby bonus gently moves out of spawn terrain toward a player");helper.assertTrue(groundBonus.getPersistentData().getLong("ClassicBonusExpires")==level.getGameTime()+600,"Ground bonuses expire after thirty seconds");groundBonus.getPersistentData().putLong("ClassicBonusExpires",level.getGameTime());Bonuses.tick(level);helper.assertTrue(groundBonus.isRemoved(),"Expired ground bonuses disappear without collection");
            var classicBoxPos=origin.offset(20,0,24);var classicBoxOther=classicBoxPos.east();var classicChestState=Content.MYSTERY_BOX.get().defaultBlockState().setValue(ChestBlock.FACING,net.minecraft.core.Direction.NORTH);level.setBlock(classicBoxPos,classicChestState.setValue(ChestBlock.TYPE,net.minecraft.world.level.block.state.properties.ChestType.LEFT),2|16|32);level.setBlock(classicBoxOther,classicChestState.setValue(ChestBlock.TYPE,net.minecraft.world.level.block.state.properties.ChestType.RIGHT),2|16|32);helper.assertTrue(Purchases.doubleChest(player,classicBoxPos)&&level.getBlockEntity(classicBoxPos).getType()==Content.MYSTERY_DATA.get(),"Classic Mystery Box forms a double chest with its own block entity");var savedBox=level.getBlockEntity(classicBoxPos).saveWithFullMetadata();helper.assertTrue(net.minecraft.world.level.block.entity.BlockEntity.loadStatic(classicBoxPos,level.getBlockState(classicBoxPos),savedBox) instanceof ClassicMachines.BoxData,"Classic Mystery Box reloads with its registered identity");
            var classicPunchPos=classicBoxPos.above(3);level.setBlock(classicPunchPos,Content.PACK_A_PUNCH.get().defaultBlockState(),2|16|32);var savedPunch=level.getBlockEntity(classicPunchPos).saveWithFullMetadata();helper.assertTrue(ClassicMachines.punch(level.getBlockState(classicPunchPos))&&net.minecraft.world.level.block.entity.BlockEntity.loadStatic(classicPunchPos,level.getBlockState(classicPunchPos),savedPunch) instanceof ClassicMachines.PunchData,"Classic Pack-a-Punch keeps vanilla geometry and reloads its own block entity");
            // New match mechanics are checked while the restoration journal is active.
            player.setHealth(20);var kept=GunItem.stack("magnum");kept.getOrCreateTag().putInt("ClassicAmmo",3);player.getInventory().setItem(0,kept);player.getInventory().selected=0;Loadout.data(player).putInt("grenades",1);Loadout.wave(player);
            helper.assertTrue(player.getMainHandItem()==kept&&GunItem.ammo(kept,GunItem.spec(level,kept))==3&&Loadout.grenades(player)==2,"Next round preserves weapon and clip, adding one grenade");
            var machinePos=origin.offset(30,0,8);level.setBlockAndUpdate(machinePos.below(),Blocks.STONE.defaultBlockState());level.setBlock(machinePos,Blocks.AIR.defaultBlockState(),2|16|32);level.setBlock(machinePos.above(),Blocks.AIR.defaultBlockState(),2|16|32);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Content.PERK_MACHINES.get("juggernog").get()));
            player.getMainHandItem().getItem().useOn(new net.minecraft.world.item.context.UseOnContext(player,net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(machinePos.below()).add(0,.5,0),net.minecraft.core.Direction.UP,machinePos.below(),false)));
            helper.assertTrue(level.getBlockState(machinePos).getBlock() instanceof PerkMachine&&level.getBlockState(machinePos.above()).getValue(PerkMachine.HALF)==net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER,"Perk item places both halves and survives updates");
            var machine=(PerkMachine)level.getBlockState(machinePos).getBlock();int balance=Loadout.wallet(player);machine.purchase(player,machinePos.above());helper.assertTrue(Loadout.wallet(player)==balance&&!Perks.has(player,Perks.Kind.JUGGERNOG),"Unpowered machine must not charge or grant a perk");
            level.setBlockAndUpdate(machinePos.above().east(),Blocks.REDSTONE_BLOCK.defaultBlockState());helper.assertTrue(PerkMachine.powered(level,machinePos),"Redstone power at the upper half powers the whole machine");machine.purchase(player,machinePos.above());
            helper.assertTrue(player.getMaxHealth()==12&&Perks.has(player,Perks.Kind.JUGGERNOG)&&Loadout.wallet(player)==balance-Perks.price(level,Perks.Kind.JUGGERNOG),"Juggernog grants three extra hearts on top of the starting three");machine.purchase(player,machinePos);helper.assertTrue(Loadout.wallet(player)==balance-Perks.price(level,Perks.Kind.JUGGERNOG),"Duplicate perk does not charge twice");
            level.removeBlock(machinePos.above().east(),false);helper.assertTrue(Perks.has(player,Perks.Kind.JUGGERNOG),"Purchased effect survives a power cut");
            Perks.grant(player,Perks.Kind.SPEED_COLA);helper.assertTrue(player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED)>.1&&Perks.reloadTicks(player,40)==26,"Speed Cola increases speed and shortens reload");
            var damageEvent=new net.minecraftforge.event.entity.living.LivingHurtEvent(Content.ZOMBIE.get().create(level),level.damageSources().playerAttack(player),4);Perks.grant(player,Perks.Kind.DOUBLE_TAP);Events.combat(damageEvent);helper.assertTrue(damageEvent.getAmount()==8,"Double Tap doubles damage");
            Perks.grant(player,Perks.Kind.PHD_FLOPPER);for(var source:List.of(level.damageSources().fall(),level.damageSources().inFire(),level.damageSources().explosion(null,null))){var hit=new net.minecraftforge.event.entity.living.LivingHurtEvent(player,source,9);Events.combat(hit);helper.assertTrue(hit.isCanceled(),"PhD blocks fall, fire and explosion damage");}
            player.getInventory().setItem(0,kept);kept.getOrCreateTag().putInt("ClassicReserve",0);helper.assertTrue(Bonuses.ammoBag(player)&&GunItem.reserve(kept,GunItem.spec(level,kept))==7,"Ammo bag grants one base magazine to the held weapon");
            Bonuses.activate(level,Bonuses.Kind.MAX_AMMO,30);helper.assertTrue(GunItem.ammo(kept,GunItem.spec(level,kept))==7&&GunItem.reserve(kept,GunItem.spec(level,kept))==42&&Loadout.grenades(player)==4,"Max Ammo fills clip, reserve and grenades");
            Bonuses.activate(level,Bonuses.Kind.DOUBLE_POINTS,2);helper.assertTrue(Bonuses.remaining(level,Bonuses.Kind.DOUBLE_POINTS)==40,"Timed bonus starts at configured duration");
            var killed=Content.ZOMBIE.get().create(level);var drops=new java.util.ArrayList<ItemEntity>();Events.drops(new net.minecraftforge.event.entity.living.LivingDropsEvent(killed,level.damageSources().playerAttack(player),drops,0,false));int fleshCount=drops.stream().filter(e->e.getItem().is(Items.ROTTEN_FLESH)).mapToInt(e->e.getItem().getCount()).sum();helper.assertTrue(fleshCount>=2&&fleshCount<=8&&fleshCount%2==0,"Double Points doubles the one-to-four physical flesh drops");
            ((net.minecraft.world.level.storage.ServerLevelData)level.getLevelData()).setGameTime(level.getGameTime()+40);helper.assertTrue(Bonuses.remaining(level,Bonuses.Kind.DOUBLE_POINTS)==0,"Timed bonus expires exactly");
            Bonuses.activate(level,Bonuses.Kind.INSTANT_KILL,30);damageEvent.setAmount(1);Events.combat(damageEvent);helper.assertTrue(damageEvent.getAmount()>1000000,"Instant Kill overrides ordinary hit damage");
            var nukeVictim=Content.ZOMBIE.get().create(level);nukeVictim.setPos(machinePos.getX(),machinePos.getY(),machinePos.getZ());level.addFreshEntity(nukeVictim);int preNuke=Loadout.wallet(player);Bonuses.activate(level,Bonuses.Kind.NUKE,30);helper.assertTrue(!nukeVictim.isAlive()&&Loadout.wallet(player)==preNuke+20,"Nuke clears enemies and credits twenty flesh");
            for(var item:List.of(Items.IRON_SWORD,Items.IRON_AXE,Items.BOW,Items.CROSSBOW,Items.IRON_PICKAXE,Items.IRON_SHOVEL,Items.IRON_HOE,Items.SHIELD)){
                var stack=new ItemStack(item);int vanillaMax=stack.getMaxDamage();helper.assertTrue(vanillaMax!=60,"Untouched vanilla items keep original durability outside match");VanillaArsenal.prepare(stack);helper.assertTrue(stack.getMaxDamage()==60,"Every supported vanilla weapon and shield has sixty durability in Classic");stack.setDamageValue(30);helper.assertTrue(stack.getBarWidth()==7,"Vanilla durability bar reflects Classic limit");
            }
            var defensePos=origin.offset(0,0,24);var originalPosition=player.position();var originalHeld=player.getMainHandItem();player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.IRON_SWORD));
            for(var cell:BlockPos.betweenClosed(defensePos.offset(-1,0,-2),defensePos.offset(1,2,3)))level.setBlock(cell,Blocks.AIR.defaultBlockState(),2|16|32);
            player.setPos(defensePos.getX()+.5,defensePos.getY(),defensePos.getZ()-1);var from=player.getEyePosition();var to=from.add(0,0,3);
            for(var door:List.of(Blocks.OAK_DOOR,Content.BARRICADE.get())){
                var state=door.defaultBlockState();level.setBlock(defensePos,state,2|16|32);level.setBlock(defensePos.above(),state.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.DOUBLE_BLOCK_HALF,net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER),2|16|32);
                helper.assertTrue(level.clip(new net.minecraft.world.level.ClipContext(from,to,net.minecraft.world.level.ClipContext.Block.OUTLINE,net.minecraft.world.level.ClipContext.Fluid.NONE,player)).getType()==net.minecraft.world.phys.HitResult.Type.MISS,"Vanilla melee targeting passes through "+door);
                helper.assertTrue(!level.getBlockState(defensePos).getCollisionShape(level,defensePos,CollisionContext.of(player)).isEmpty(),"Combat targeting leaves door movement collision intact");
                var arrow=new net.minecraft.world.entity.projectile.Arrow(level,player);arrow.setNoGravity(true);var box=level.getBlockState(defensePos.above()).getCollisionShape(level,defensePos.above(),CollisionContext.of(player)).bounds();arrow.setPos(box.move(defensePos.above()).getCenter());arrow.setDeltaMovement(0,0,.05);double arrowZ=arrow.getZ();arrow.tick();arrow.tick();helper.assertTrue(arrow.getZ()>arrowZ+.05,"Vanilla arrows do not embed inside doors and barricades");
                helper.assertTrue(level.clip(new net.minecraft.world.level.ClipContext(from,to,net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,arrow)).getType()==net.minecraft.world.phys.HitResult.Type.MISS,"Vanilla projectile trace passes through "+door);
            }
            level.setBlock(defensePos.above(),Blocks.STONE.defaultBlockState(),2|16|32);helper.assertTrue(level.clip(new net.minecraft.world.level.ClipContext(from,to,net.minecraft.world.level.ClipContext.Block.OUTLINE,net.minecraft.world.level.ClipContext.Fluid.NONE,player)).getType()==net.minecraft.world.phys.HitResult.Type.BLOCK,"Vanilla melee still respects solid walls");player.setPos(originalPosition);player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,originalHeld);
            var distantFlesh=new ItemEntity(level,player.getX()+80,player.getY(),player.getZ(),new ItemStack(Items.ROTTEN_FLESH));distantFlesh.getPersistentData().putUUID("ClassicKillOwner",player.getUUID());helper.assertTrue(FleshAttraction.pull(distantFlesh,player)&&FleshAttraction.phasing(distantFlesh)&&distantFlesh.getDeltaMovement().x<0,"Flesh from a kill eighty blocks away is attracted and phases through terrain");
            var magnet=new ItemEntity(level,player.getX()+.5,player.getY()-4,player.getZ(),new ItemStack(Items.ROTTEN_FLESH));magnet.setDeltaMovement(0,-.2,0);magnet.getPersistentData().putUUID("ClassicKillOwner",player.getUUID());for(int i=0;i<8;i++)FleshAttraction.pull(magnet,player);helper.assertTrue(magnet.isNoGravity()&&magnet.getDeltaMovement().y>0,"Owned flesh rises toward its owner despite its initial fall");
            var savedPosition=player.position();var fleshOrigin=origin.offset(45,1,0);player.setPos(fleshOrigin.getX()+5.5,fleshOrigin.getY(),fleshOrigin.getZ()+.5);
            for(var cell:BlockPos.betweenClosed(fleshOrigin.offset(-1,-1,-1),fleshOrigin.offset(6,2,1)))level.setBlock(cell,cell.getX()==fleshOrigin.getX()+2?Blocks.STONE.defaultBlockState():Blocks.AIR.defaultBlockState(),2|16|32);
            var phasingFlesh=new ItemEntity(level,fleshOrigin.getX()+.5,fleshOrigin.getY()+.5,fleshOrigin.getZ()+.5,new ItemStack(Items.ROTTEN_FLESH));phasingFlesh.getPersistentData().putUUID("ClassicKillOwner",player.getUUID());phasingFlesh.setTarget(player.getUUID());phasingFlesh.setPickUpDelay(100);level.addFreshEntity(phasingFlesh);
            for(int step=0;step<35;step++){FleshAttraction.pull(phasingFlesh,player);phasingFlesh.tick();}
            helper.assertTrue(phasingFlesh.getX()>fleshOrigin.getX()+3&&phasingFlesh.distanceToSqr(player)<2,"Flesh moves through a solid wall across real item ticks to reach its owner");
            helper.assertTrue(!Loadout.canCollect(near,phasingFlesh),"Wall phasing never grants other players pickup rights");player.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);FleshAttraction.tick(level);helper.assertTrue(!phasingFlesh.isNoGravity()&&!FleshAttraction.phasing(phasingFlesh),"Phasing stops when the owner becomes a spectator");player.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);phasingFlesh.discard();player.setPos(savedPosition);
            helper.assertTrue(GunSpec.BUILTIN.get("bullpup_rifle").burstLength()==3&&GunSpec.BUILTIN.get("service_rifle").burstLength()==3&&GunSpec.BUILTIN.get("raygun").action().equals("ray"),"Expanded weapon actions are registered");
            Perks.clear(player);Bonuses.clear(level);
            var burst=GunItem.stack("bullpup_rifle");player.getInventory().setItem(0,burst);player.getCooldowns().removeCooldown(burst.getItem());GunItem.fire(player);
            for(int shot=0;shot<2;shot++){((net.minecraft.world.level.storage.ServerLevelData)level.getLevelData()).setGameTime(level.getGameTime()+2);burst.getItem().inventoryTick(burst,level,player,0,true);}
            helper.assertTrue(GunItem.ammo(burst,GunItem.spec(level,burst))==27,"One bullpup trigger consumes exactly three rounds across server ticks");
            var rayPoint=origin.offset(50,1,20);for(var cell:BlockPos.betweenClosed(rayPoint.offset(-3,-1,-3),rayPoint.offset(3,3,3)))level.setBlock(cell,cell.getY()<rayPoint.getY()?Blocks.STONE.defaultBlockState():Blocks.AIR.defaultBlockState(),2|16|32);
            var direct=Content.ZOMBIE.get().create(level);direct.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100);direct.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(0);direct.setHealth(100);direct.setPos(rayPoint.getX()+.5,rayPoint.getY(),rayPoint.getZ()+.5);level.addFreshEntity(direct);
            var ray=Content.EXPLOSIVE.get().create(level);var rayTag=new net.minecraft.nbt.CompoundTag();rayTag.putBoolean("rocket",true);rayTag.putBoolean("ray",true);rayTag.putInt("fuse",50);rayTag.putFloat("damage",6);ray.readAdditionalSaveData(rayTag);ray.setOwner(player);ray.setPos(direct.position());ray.onHit(new net.minecraft.world.phys.EntityHitResult(direct,direct.position().add(0,1,0)));
            helper.assertTrue(direct.getHealth()<65,"Raygun body impact combines direct damage and the full blast");direct.discard();
            var ground=Content.ZOMBIE.get().create(level);ground.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100);ground.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(0);ground.setHealth(100);ground.setPos(rayPoint.getX()+1.5,rayPoint.getY(),rayPoint.getZ()+.5);level.addFreshEntity(ground);
            var outside=Content.ZOMBIE.get().create(level);outside.setPos(rayPoint.getX()+3.5,rayPoint.getY(),rayPoint.getZ()+.5);level.addFreshEntity(outside);float outsideHealth=outside.getHealth();
            ray=Content.EXPLOSIVE.get().create(level);ray.readAdditionalSaveData(rayTag);ray.setOwner(player);ray.setPos(rayPoint.getX()+.5,rayPoint.getY()+.1,rayPoint.getZ()+.5);ray.onHit(new net.minecraft.world.phys.BlockHitResult(new net.minecraft.world.phys.Vec3(rayPoint.getX()+.5,rayPoint.getY(),rayPoint.getZ()+.5),net.minecraft.core.Direction.UP,rayPoint.below(),false));
            helper.assertTrue(ground.getHealth()<82,"Raygun ground impact deals substantially stronger area damage");ground.discard();helper.assertTrue(outside.getHealth()==outsideHealth,"Raygun blast respects its three-block radius");outside.discard();
            Perks.grant(player,Perks.Kind.JUGGERNOG);Bonuses.activate(level,Bonuses.Kind.INSTANT_KILL,30);
            level.setBlockAndUpdate(solid,Blocks.DIAMOND_BLOCK.defaultBlockState());match.stop();
            helper.assertTrue(player.getMaxHealth()==20&&Perks.mask(player)==0&&Bonuses.remaining(level,Bonuses.Kind.INSTANT_KILL)==0,"Stopping a match removes perk modifiers and bonuses");
            helper.assertTrue(!match.active&&level.getBlockState(solid).is(Blocks.GOLD_BLOCK),"Stopping a started match restores the map in place");
            for(var root:doubles)helper.assertTrue(level.getBlockState(root).is(Blocks.CHEST),"Inactive chests are restored after the match");
        }finally{level.players().remove(player);if(match.active)match.stop();}
        var detached=new net.minecraft.world.level.chunk.LevelChunk(level,new net.minecraft.world.level.ChunkPos(solid));detached.setBlockState(solid,Blocks.CHEST.defaultBlockState(),false);var detachedChest=new ChestBlockEntity(solid,Blocks.CHEST.defaultBlockState());detached.setBlockEntity(detachedChest);detachedChest.setItem(0,new ItemStack(Items.EMERALD,2));
        var cleanMap=ClassicMap.get(level);cleanMap.restore.remove(solid);cleanMap.remember(detached,solid);
        helper.assertTrue(cleanMap.restore.get(solid).getCompound("state").getString("Name").equals("minecraft:chest"),"Chunk-load snapshot reads the supplied chunk without requesting its unfinished future");cleanMap.restore.remove(solid);
        helper.succeed();
    }
}
