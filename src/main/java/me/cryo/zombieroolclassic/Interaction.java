package me.cryo.zombieroolclassic;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import java.util.*;

public final class Interaction {
    private enum Kind { REPAIR, SHOP, PUNCH }
    private record Hold(BlockPos pos,Kind kind,long start,long refreshed,int duration){}
    private static final Map<UUID,Hold> HOLDS=new HashMap<>();
    private static final Set<UUID> COMPLETED=new HashSet<>();
    public static void clear(ServerLevel level){level.players().forEach(p->release(p));}
    private static BlockHitResult interactionTrace(ServerPlayer p,Vec3 end){
        return p.level().clip(new net.minecraft.world.level.ClipContext(p.getEyePosition(),end,net.minecraft.world.level.ClipContext.Block.OUTLINE,net.minecraft.world.level.ClipContext.Fluid.NONE,p){
            @Override public net.minecraft.world.phys.shapes.VoxelShape getBlockShape(net.minecraft.world.level.block.state.BlockState state,net.minecraft.world.level.BlockGetter level,BlockPos pos){
                // Interaction must see defenses even when the held weapon attacks through them.
                return state.getShape(level,pos,net.minecraft.world.phys.shapes.CollisionContext.of(p));
            }
        });
    }
    public static BlockPos target(ServerPlayer p){var hit=interactionTrace(p,p.getEyePosition().add(p.getLookAngle().scale(4.5)));return hit.getType()==HitResult.Type.BLOCK?hit.getBlockPos():null;}
    private static Kind kind(ServerPlayer p,BlockPos pos){var level=p.serverLevel();if(Defense.repairable(level,pos))return Kind.REPAIR;if(level.getBlockEntity(pos) instanceof ShopBlock.Data)return Kind.SHOP;if(ClassicMachines.punch(level.getBlockState(pos)))return Kind.PUNCH;return null;}
    public static void use(ServerPlayer p,boolean held){
        if(!Loadout.playing(p)||p.isSpectator()||!p.isAlive())return;
        var current=HOLDS.get(p.getUUID());long clock=p.level().getGameTime();
        if(held&&current!=null&&current.kind==Kind.REPAIR){
            if(repairInRange(p,current.pos)&&clock-current.refreshed<=12)HOLDS.put(p.getUUID(),new Hold(current.pos,current.kind,current.start,clock,current.duration));
            else HOLDS.remove(p.getUUID());return;
        }
        var pos=target(p);if(pos==null){HOLDS.remove(p.getUUID());return;}
        if(COMPLETED.contains(p.getUUID()))return;
        if(p.serverLevel().getBlockState(pos).getBlock() instanceof PerkMachine machine){if(!held){machine.purchase(p,pos);COMPLETED.add(p.getUUID());}return;}
        if(p.serverLevel().getBlockEntity(pos) instanceof Traps.Data trap&&trap.kind()==Traps.Kind.CONTROL){if(!held){Traps.purchase(p,trap);COMPLETED.add(p.getUUID());}return;}
        if(Purchases.doubleChest(p,pos)){if(!held){MysteryBox.interact(p,pos);COMPLETED.add(p.getUUID());}return;}
        var kind=kind(p,pos);if(kind==null){HOLDS.remove(p.getUUID());return;}
        if(kind!=Kind.REPAIR){
            HOLDS.remove(p.getUUID());if(held)return;
            if(kind==Kind.SHOP&&p.serverLevel().getBlockEntity(pos) instanceof ShopBlock.Data data&&data.getBlockState().getBlock() instanceof ShopBlock block)block.purchase(p,pos,data);
            else if(kind==Kind.PUNCH)Purchases.punch(p,pos);
            COMPLETED.add(p.getUUID());return;
        }
        if(kind==Kind.REPAIR)pos=Defense.lower(p.serverLevel(),pos);
        int duration=kind==Kind.REPAIR?(p.serverLevel().getBlockState(pos).is(Content.BARRICADE.get())?10:30):20;
        long now=p.level().getGameTime();var old=HOLDS.get(p.getUUID());
        HOLDS.put(p.getUUID(),new Hold(pos,kind,old!=null&&old.kind==kind&&old.pos.equals(pos)&&now-old.refreshed<=12?old.start:now,now,duration));
    }
    private static boolean repairInRange(ServerPlayer p,BlockPos pos){
        if(!Defense.repairable(p.serverLevel(),pos))return false;
        Vec3 point=Vec3.atCenterOf(pos).add(0,.5,0);if(p.getEyePosition().distanceToSqr(point)>4.5*4.5)return false;
        var hit=interactionTrace(p,point);
        return hit.getType()==HitResult.Type.MISS||Defense.lower(p.serverLevel(),hit.getBlockPos()).equals(pos);
    }
    public static void release(ServerPlayer p){HOLDS.remove(p.getUUID());COMPLETED.remove(p.getUUID());}
    public static boolean holding(ServerPlayer p){return HOLDS.containsKey(p.getUUID());}
    public static int progress(ServerPlayer p){var hold=HOLDS.get(p.getUUID());return hold==null?0:(int)Math.min(1000,Math.max(0,p.level().getGameTime()-hold.start)*1000/hold.duration);}
    public static void tick(ServerPlayer p){
        var h=HOLDS.get(p.getUUID());if(h==null)return;long now=p.level().getGameTime();var pos=target(p);
        if(!Loadout.playing(p)||p.isSpectator()||!p.isAlive()||now-h.refreshed>12||(h.kind==Kind.REPAIR?!repairInRange(p,h.pos):pos==null||!pos.equals(h.pos)||kind(p,pos)!=h.kind)){HOLDS.remove(p.getUUID());return;}
        if(now-h.start<h.duration)return;
        switch(h.kind){
            case REPAIR -> {Defense.repair(p,h.pos);if(Defense.repairable(p.serverLevel(),h.pos))HOLDS.put(p.getUUID(),new Hold(h.pos,h.kind,now,h.refreshed,h.duration));else HOLDS.remove(p.getUUID());}
            case SHOP -> {if(p.serverLevel().getBlockEntity(h.pos) instanceof ShopBlock.Data data&&data.getBlockState().getBlock() instanceof ShopBlock block)block.purchase(p,h.pos,data);HOLDS.remove(p.getUUID());COMPLETED.add(p.getUUID());}
            case PUNCH -> {Purchases.punch(p,h.pos);HOLDS.remove(p.getUUID());COMPLETED.add(p.getUUID());}
        }
    }
    public static Component prompt(ServerPlayer p){
        if(!Loadout.playing(p)||p.isSpectator())return Component.empty();var hold=HOLDS.get(p.getUUID());if(hold!=null&&hold.kind==Kind.REPAIR)return Component.translatable("zrc.prompt.rebuild");var pos=target(p);if(pos==null)return Component.empty();var level=p.serverLevel();var state=level.getBlockState(pos);
        if(level.getBlockEntity(pos) instanceof Traps.Data trap&&trap.kind()==Traps.Kind.CONTROL)return Traps.prompt(p,trap);
        if(state.getBlock() instanceof PerkMachine machine)return Perks.has(p,machine.kind)?Component.translatable("zrc.perk.owned",machine.kind.title()):!PerkMachine.powered(level,pos)?Component.translatable("zrc.perk.power"):Component.translatable("zrc.perk.buy",machine.kind.title(),Perks.price(level,machine.kind));
        if(Defense.repairable(level,pos))return Component.translatable("zrc.prompt.rebuild");
        if(level.getBlockEntity(pos) instanceof ShopBlock.Data data&&state.getBlock() instanceof ShopBlock block){
            if(!block.weapon)return Component.translatable("zrc.prompt.obstacle",data.price);
            if(!ShopBlock.facesChalk(p,pos))return Component.empty();
            if(data.item.isEmpty())return Component.translatable("zrc.prompt.empty_weapon");
            var owned=Loadout.owned(p,data.item);int cost=data.price+(!owned.isEmpty()&&owned.getOrCreateTag().getBoolean("ClassicPunched")?ClassicMap.get(level).punchPrice:0);
            return Component.translatable(owned.isEmpty()?"zrc.prompt.weapon":"zrc.prompt.refill",data.item.getHoverName(),cost);
        }
        if(Purchases.doubleChest(p,pos))return MysteryBox.prompt(p,pos);
        if(ClassicMachines.punch(state))return ClassicMachines.punchPowered(level,pos)?Upgrades.prompt(p):Component.translatable("zrc.prompt.power");
        return Component.empty();
    }
    public static void grenade(ServerPlayer p){if(!Loadout.playing(p)||p.isSpectator()||p.getCooldowns().isOnCooldown(Content.GRENADE.get()))return;if(Loadout.grenade(p)){ClassicExplosive.launch(p,false,16);p.getCooldowns().addCooldown(Content.GRENADE.get(),12);}}
}
