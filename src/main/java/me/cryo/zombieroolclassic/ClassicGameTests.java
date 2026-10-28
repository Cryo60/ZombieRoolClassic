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
        boolean aborted=false; budget.reset(); try { globals.load("while true do end").call(); } catch(LuaError expected) { aborted=true; }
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
        WorldJournal.begin(level);
        level.setBlockAndUpdate(solid,Blocks.DIRT.defaultBlockState());
        level.setBlockAndUpdate(added,Blocks.OBSIDIAN.defaultBlockState());
        ((ChestBlockEntity)level.getBlockEntity(chest)).setItem(0,new ItemStack(Items.CARROT,12));
        originalDrop.setItem(new ItemStack(Items.CARROT,20));
        level.scheduleTick(chest,Blocks.CHEST,10);
        var drop=new ItemEntity(level,origin.getX(),origin.getY()+1,origin.getZ(),new ItemStack(Items.IRON_INGOT)); level.addFreshEntity(drop);
        WorldJournal.restore(level);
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
        ownedDrop.setPos(player.position().add(3,0,0));var beforePull=ownedDrop.position();helper.assertTrue(FleshAttraction.pull(ownedDrop,player)&&ownedDrop.getDeltaMovement().dot(player.position().subtract(ownedDrop.position()))>0&&ownedDrop.position().equals(beforePull),"Flesh accelerates toward its owner without teleporting or crediting remotely");helper.assertTrue(!FleshAttraction.pull(ownedDrop,near),"Another player cannot attract a reserved drop");
        helper.assertTrue(Content.SPIDER.get().create(level).getPickRadius()>=.35f,"Crawler hit detection extends beyond its small physical body");
        var captured=ClassicMap.get(level);captured.remember(level,doorway);captured.remember(level,doorway.above());
        level.setBlock(doorway,Content.BROKEN_DOOR.get().defaultBlockState(),2|16|32);level.setBlock(doorway.above(),Content.BROKEN_DOOR.get().defaultBlockState(),2|16|32);
        for(int z=-3;z<0;z++)for(int y=0;y<3;y++)level.setBlock(doorway.offset(0,y,z),Blocks.AIR.defaultBlockState(),2|16|32);
        player.setPos(doorway.getX()+.5,doorway.getY(),doorway.getZ()-2);player.setYRot(0);player.setXRot(10);Interaction.use(player,false);
        helper.assertTrue(Interaction.holding(player),"Holding F targets the invisible door: target="+Interaction.target(player)+", eye="+player.getEyePosition()+", look="+player.getLookAngle()+", playing="+Loadout.playing(player));
        long time=level.getGameTime();
        for(int step=1;step<=15;step++){((net.minecraft.world.level.storage.ServerLevelData)level.getLevelData()).setGameTime(time+step*4);Interaction.use(player,true);if(step==7)helper.assertTrue(Interaction.progress(player)>400,"Door rebuild progress is transmitted throughout the hold");Interaction.tick(player);}
        helper.assertTrue(!level.getBlockState(doorway).is(Content.BROKEN_DOOR.get()),"A sixty-tick hold repairs the broken door");Interaction.release(player);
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
        var map=ClassicMap.get(level);level.setBlockAndUpdate(origin.above(3),Content.PLAYER_SPAWNER.get().defaultBlockState());level.setBlockAndUpdate(origin.east(8),Content.ZOMBIE_SPAWNER.get().defaultBlockState());Channels.configure(level,origin.above(3),"1","0");map.markers.clear();
        var doubles=new HashSet<BlockPos>();
        for(int box=0;box<3;box++){var root=origin.offset(box*3,0,9);var left=Blocks.CHEST.defaultBlockState().setValue(ChestBlock.TYPE,net.minecraft.world.level.block.state.properties.ChestType.LEFT);var other=root.relative(ChestBlock.getConnectedDirection(left));level.setBlock(root,left,2|16|32);level.setBlock(other,left.setValue(ChestBlock.TYPE,net.minecraft.world.level.block.state.properties.ChestType.RIGHT),2|16|32);doubles.add(MysteryBox.canonical(level,root));}
        level.players().add(player);
        try{
            match.start();helper.assertTrue(match.active&&match.intermission==100,"Starting a configured match creates its restoration snapshot and enters countdown");
            int originalWallet=Loadout.wallet(player);level.getServer().getCommands().getDispatcher().execute("zrc flesh add 125",player.createCommandSourceStack());helper.assertTrue(Loadout.wallet(player)==originalWallet+125,"Flesh command credits the virtual account");
            helper.assertTrue(doubles.contains(MysteryBox.activePosition(level)),"A placed double chest becomes an active mystery box automatically");
            helper.assertTrue(map.positions("player").contains(origin.above(3))&&match.active,"Start repairs a stale marker index and permits a gated player anchor with active enemies");
            int inactive=0;for(var root:doubles)if(!root.equals(MysteryBox.activePosition(level))){helper.assertTrue(level.getBlockState(root).is(Blocks.STRIPPED_SPRUCE_WOOD),"Inactive mystery boxes use stripped spruce wood");inactive++;}helper.assertTrue(inactive==2,"Exactly two of three mystery boxes are masked");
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
            level.setBlockAndUpdate(solid,Blocks.DIAMOND_BLOCK.defaultBlockState());match.stop();
            helper.assertTrue(!match.active&&level.getBlockState(solid).is(Blocks.GOLD_BLOCK),"Stopping a started match restores the map in place");
            for(var root:doubles)helper.assertTrue(level.getBlockState(root).is(Blocks.CHEST),"Inactive chests are restored after the match");
        }finally{level.players().remove(player);if(match.active)match.stop();}
        var detached=new net.minecraft.world.level.chunk.LevelChunk(level,new net.minecraft.world.level.ChunkPos(solid));detached.setBlockState(solid,Blocks.CHEST.defaultBlockState(),false);var detachedChest=new ChestBlockEntity(solid,Blocks.CHEST.defaultBlockState());detached.setBlockEntity(detachedChest);detachedChest.setItem(0,new ItemStack(Items.EMERALD,2));
        var cleanMap=ClassicMap.get(level);cleanMap.restore.remove(solid);cleanMap.remember(detached,solid);
        helper.assertTrue(cleanMap.restore.get(solid).getCompound("state").getString("Name").equals("minecraft:chest"),"Chunk-load snapshot reads the supplied chunk without requesting its unfinished future");cleanMap.restore.remove(solid);
        helper.succeed();
    }
}
