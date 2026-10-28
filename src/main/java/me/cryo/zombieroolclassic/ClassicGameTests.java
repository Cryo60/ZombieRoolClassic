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
        helper.assertTrue(restrict.getCollisionShape(level,origin,CollisionContext.of(player)).isEmpty(),"Players pass Restrict");
        helper.assertTrue(!restrict.getCollisionShape(level,origin,CollisionContext.of(zombie)).isEmpty(),"Enemies cannot pass Restrict");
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
        helper.succeed();
    }
}
