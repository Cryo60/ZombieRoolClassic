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
        player.setYRot(180);player.setXRot(0);
        long time=level.getGameTime();
        for(int step=1;step<=15;step++){((net.minecraft.world.level.storage.ServerLevelData)level.getLevelData()).setGameTime(time+step*4);Interaction.use(player,true);if(step==7)helper.assertTrue(Interaction.progress(player)>400,"Door rebuild progress is transmitted throughout the hold");Interaction.tick(player);}
        helper.assertTrue(!level.getBlockState(doorway).is(Content.BROKEN_DOOR.get()),"A sixty-tick hold repairs the door while looking away");Interaction.release(player);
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
            match.start();helper.assertTrue(match.active&&match.intermission==100,"Starting a configured match creates its restoration snapshot and enters countdown");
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
            // New match mechanics are checked while the restoration journal is active.
            player.setHealth(20);var kept=GunItem.stack("magnum");kept.getOrCreateTag().putInt("ClassicAmmo",3);player.getInventory().setItem(0,kept);player.getInventory().selected=0;Loadout.data(player).putInt("grenades",1);Loadout.wave(player);
            helper.assertTrue(player.getMainHandItem()==kept&&GunItem.ammo(kept,GunItem.spec(level,kept))==3&&Loadout.grenades(player)==2,"Next round preserves weapon and clip, adding one grenade");
            var machinePos=origin.offset(30,0,8);level.setBlockAndUpdate(machinePos.below(),Blocks.STONE.defaultBlockState());level.setBlock(machinePos,Blocks.AIR.defaultBlockState(),2|16|32);level.setBlock(machinePos.above(),Blocks.AIR.defaultBlockState(),2|16|32);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Content.PERK_MACHINES.get("juggernog").get()));
            player.getMainHandItem().getItem().useOn(new net.minecraft.world.item.context.UseOnContext(player,net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(machinePos.below()).add(0,.5,0),net.minecraft.core.Direction.UP,machinePos.below(),false)));
            helper.assertTrue(level.getBlockState(machinePos).getBlock() instanceof PerkMachine&&level.getBlockState(machinePos.above()).getValue(PerkMachine.HALF)==net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER,"Perk item places both halves and survives updates");
            var machine=(PerkMachine)level.getBlockState(machinePos).getBlock();int balance=Loadout.wallet(player);machine.purchase(player,machinePos.above());helper.assertTrue(Loadout.wallet(player)==balance&&!Perks.has(player,Perks.Kind.JUGGERNOG),"Unpowered machine must not charge or grant a perk");
            level.setBlockAndUpdate(machinePos.above().east(),Blocks.REDSTONE_BLOCK.defaultBlockState());helper.assertTrue(PerkMachine.powered(level,machinePos),"Redstone power at the upper half powers the whole machine");machine.purchase(player,machinePos.above());
            helper.assertTrue(player.getMaxHealth()==26&&Perks.has(player,Perks.Kind.JUGGERNOG)&&Loadout.wallet(player)==balance-Perks.price(level,Perks.Kind.JUGGERNOG),"Juggernog grants exactly three extra hearts after one payment");machine.purchase(player,machinePos);helper.assertTrue(Loadout.wallet(player)==balance-Perks.price(level,Perks.Kind.JUGGERNOG),"Duplicate perk does not charge twice");
            level.removeBlock(machinePos.above().east(),false);helper.assertTrue(Perks.has(player,Perks.Kind.JUGGERNOG),"Purchased effect survives a power cut");
            Perks.grant(player,Perks.Kind.SPEED_COLA);helper.assertTrue(player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED)>.1&&Perks.reloadTicks(player,40)==26,"Speed Cola increases speed and shortens reload");
            var damageEvent=new net.minecraftforge.event.entity.living.LivingHurtEvent(Content.ZOMBIE.get().create(level),level.damageSources().playerAttack(player),4);Perks.grant(player,Perks.Kind.DOUBLE_TAP);Events.combat(damageEvent);helper.assertTrue(damageEvent.getAmount()==8,"Double Tap doubles damage");
            Perks.grant(player,Perks.Kind.PHD_FLOPPER);for(var source:List.of(level.damageSources().fall(),level.damageSources().inFire(),level.damageSources().explosion(null,null))){var hit=new net.minecraftforge.event.entity.living.LivingHurtEvent(player,source,9);Events.combat(hit);helper.assertTrue(hit.isCanceled(),"PhD blocks fall, fire and explosion damage");}
            player.getInventory().setItem(0,kept);kept.getOrCreateTag().putInt("ClassicReserve",0);helper.assertTrue(Bonuses.ammoBag(player)&&GunItem.reserve(kept,GunItem.spec(level,kept))==7,"Ammo bag grants one base magazine to the held weapon");
            Bonuses.activate(level,Bonuses.Kind.MAX_AMMO,30);helper.assertTrue(GunItem.ammo(kept,GunItem.spec(level,kept))==7&&GunItem.reserve(kept,GunItem.spec(level,kept))==42&&Loadout.grenades(player)==4,"Max Ammo fills clip, reserve and grenades");
            Bonuses.activate(level,Bonuses.Kind.DOUBLE_POINTS,2);helper.assertTrue(Bonuses.remaining(level,Bonuses.Kind.DOUBLE_POINTS)==40,"Timed bonus starts at configured duration");
            var killed=Content.ZOMBIE.get().create(level);var drops=new java.util.ArrayList<ItemEntity>();Events.drops(new net.minecraftforge.event.entity.living.LivingDropsEvent(killed,level.damageSources().playerAttack(player),drops,0,false));helper.assertTrue(drops.stream().filter(e->e.getItem().is(Items.ROTTEN_FLESH)).mapToInt(e->e.getItem().getCount()).sum()==2,"Double Points doubles physical flesh drops");
            ((net.minecraft.world.level.storage.ServerLevelData)level.getLevelData()).setGameTime(level.getGameTime()+40);helper.assertTrue(Bonuses.remaining(level,Bonuses.Kind.DOUBLE_POINTS)==0,"Timed bonus expires exactly");
            Bonuses.activate(level,Bonuses.Kind.INSTANT_KILL,30);damageEvent.setAmount(1);Events.combat(damageEvent);helper.assertTrue(damageEvent.getAmount()>1000000,"Instant Kill overrides ordinary hit damage");
            var nukeVictim=Content.ZOMBIE.get().create(level);nukeVictim.setPos(machinePos.getX(),machinePos.getY(),machinePos.getZ());level.addFreshEntity(nukeVictim);int preNuke=Loadout.wallet(player);Bonuses.activate(level,Bonuses.Kind.NUKE,30);helper.assertTrue(!nukeVictim.isAlive()&&Loadout.wallet(player)==preNuke+20,"Nuke clears enemies and credits twenty flesh");
            for(var item:List.of(Items.IRON_SWORD,Items.IRON_AXE,Items.BOW,Items.CROSSBOW,Items.IRON_PICKAXE,Items.IRON_SHOVEL,Items.IRON_HOE,Items.SHIELD)){
                var stack=new ItemStack(item);int vanillaMax=stack.getMaxDamage();helper.assertTrue(vanillaMax!=60,"Untouched vanilla items keep original durability outside match");VanillaArsenal.prepare(stack);helper.assertTrue(stack.getMaxDamage()==60,"Every supported vanilla weapon and shield has sixty durability in Classic");stack.setDamageValue(30);helper.assertTrue(stack.getBarWidth()==7,"Vanilla durability bar reflects Classic limit");
            }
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
            helper.assertTrue(Math.abs(direct.getHealth()-94)<.01,"Raygun body impact deals its weak six damage once");direct.discard();
            var ground=Content.ZOMBIE.get().create(level);ground.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100);ground.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(0);ground.setHealth(100);ground.setPos(rayPoint.getX()+1.5,rayPoint.getY(),rayPoint.getZ()+.5);level.addFreshEntity(ground);
            var outside=Content.ZOMBIE.get().create(level);outside.setPos(rayPoint.getX()+3.5,rayPoint.getY(),rayPoint.getZ()+.5);level.addFreshEntity(outside);float outsideHealth=outside.getHealth();
            ray=Content.EXPLOSIVE.get().create(level);ray.readAdditionalSaveData(rayTag);ray.setOwner(player);ray.setPos(rayPoint.getX()+.5,rayPoint.getY()+.1,rayPoint.getZ()+.5);ray.onHit(new net.minecraft.world.phys.BlockHitResult(new net.minecraft.world.phys.Vec3(rayPoint.getX()+.5,rayPoint.getY(),rayPoint.getZ()+.5),net.minecraft.core.Direction.UP,rayPoint.below(),false));
            helper.assertTrue(ground.getHealth()<82,"Raygun ground impact deals substantially stronger area damage");ground.discard();helper.assertTrue(outside.getHealth()==outsideHealth,"Raygun explosion no longer hits enemies three blocks away");outside.discard();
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
