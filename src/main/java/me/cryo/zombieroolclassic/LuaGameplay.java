package me.cryo.zombieroolclassic;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.item.*;
import org.luaj.vm2.*;
import org.luaj.vm2.lib.VarArgFunction;
import java.util.*;

/** World-local creator operations. Only scalar values and copied Lua tables cross the sandbox. */
final class LuaGameplay {
    private interface Operation { LuaValue call(Varargs args); }
    private static void bind(LuaTable api,String name,LuaScripts.Budget budget,Operation operation){
        api.set(name,new VarArgFunction(){@Override public Varargs invoke(Varargs args){budget.api();try{return operation.call(args);}catch(IllegalArgumentException ex){throw new LuaError(ex.getMessage());}}});
    }
    private static ServerPlayer player(ServerLevel level,LuaValue name){
        String value=name.checkjstring();return level.players().stream().filter(p->p.getGameProfile().getName().equals(value)&&Loadout.playing(p)&&!p.isSpectator()&&p.isAlive()).findFirst().orElse(null);
    }
    private static Perks.Kind perk(LuaValue value){String id=value.checkjstring();for(var perk:Perks.Kind.values())if(perk.id.equals(id))return perk;throw new LuaError("Unknown perk: "+id);}
    private static Bonuses.Kind bonus(LuaValue value){String id=value.checkjstring();for(var bonus:Bonuses.Kind.values())if(bonus.id().equals(id))return bonus;throw new LuaError("Unknown bonus: "+id);}
    private static int integer(LuaValue value,int min,int max){int n=value.checkint();if(!value.isnumber()||value.todouble()!=n||n<min||n>max)throw new LuaError("Integer "+min+".."+max+" required");return n;}
    private static ItemStack weapon(ServerPlayer p,LuaValue index){int slot=index.isnil()?p==null?1:p.getInventory().selected+1:integer(index,1,3);return p==null||slot>Loadout.capacity(p)?ItemStack.EMPTY:p.getInventory().getItem(slot-1);}
    private static BlockPos pos(ServerLevel level,Varargs a,int offset){
        var pos=new BlockPos(integer(a.arg(offset),-30000000,30000000),integer(a.arg(offset+1),level.getMinBuildHeight(),level.getMaxBuildHeight()-1),integer(a.arg(offset+2),-30000000,30000000));return pos;
    }
    private static Traps.Data trap(ServerLevel level,BlockPos pos){return level.hasChunkAt(pos)&&level.getBlockEntity(pos) instanceof Traps.Data data?data:null;}
    private static void sync(ServerPlayer p){p.getInventory().setChanged();Network.inventory(p);}
    static void install(LuaTable api,ServerLevel level,LuaScripts.Budget budget){
        api.set("api_version",LuaValue.valueOf(2));
        bind(api,"players",budget,a->{var result=new LuaTable();int i=1;for(var p:level.players())if(Loadout.playing(p)&&!p.isSpectator()&&p.isAlive())result.set(i++,p.getGameProfile().getName());return result;});
        bind(api,"points",budget,a->{var p=player(level,a.arg1());return p==null?LuaValue.NIL:LuaValue.valueOf(Loadout.wallet(p));});
        bind(api,"add_points",budget,a->{var p=player(level,a.arg1());int count=integer(a.arg(2),-1000000,1000000);if(p==null)return LuaValue.FALSE;me.cryo.zombieroolclassic.api.ClassicApi.addPoints(p,count);return LuaValue.TRUE;});
        bind(api,"has_perk",budget,a->{var kind=perk(a.arg(2));var p=player(level,a.arg1());return LuaValue.valueOf(p!=null&&Perks.has(p,kind));});
        bind(api,"grant_perk",budget,a->{var kind=perk(a.arg(2));var p=player(level,a.arg1());return LuaValue.valueOf(p!=null&&me.cryo.zombieroolclassic.api.ClassicApi.grantPerk(p,kind));});
        bind(api,"perks",budget,a->{var result=new LuaTable();var p=player(level,a.arg1());int i=1;if(p!=null)for(var kind:Perks.Kind.values())if(Perks.has(p,kind))result.set(i++,kind.id);return result;});
        bind(api,"weapon_slots",budget,a->{var p=player(level,a.arg1());return p==null?LuaValue.NIL:LuaValue.valueOf(Loadout.capacity(p));});
        bind(api,"weapon",budget,a->{var p=player(level,a.arg1());var stack=weapon(p,a.arg(2));if(stack.isEmpty())return LuaValue.NIL;var result=new LuaTable();
            result.set("id",stack.getItem() instanceof GunItem?GunItem.identity(stack):net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem()).toString());
            result.set("tier",Upgrades.tier(stack));result.set("durability",stack.isDamageableItem()?stack.getMaxDamage()-stack.getDamageValue():0);result.set("max_durability",stack.getMaxDamage());
            result.set("damage_multiplier",LuaValue.valueOf(stack.getItem() instanceof GunItem?Upgrades.multiplier(stack):Upgrades.extraMultiplier(stack)));
            if(stack.getItem() instanceof GunItem){var spec=GunItem.spec(level,stack);result.set("damage",LuaValue.valueOf(spec.damage()*Upgrades.multiplier(stack)));result.set("splash_damage",LuaValue.valueOf(spec.splashDamage()*Upgrades.multiplier(stack)));}
            return result;
        });
        bind(api,"set_weapon_tier",budget,a->{var p=player(level,a.arg1());int tier=integer(a.arg(2),1,5);var stack=weapon(p,a.arg(3));if(p==null||!Purchases.punchable(stack)||tier<Upgrades.tier(stack))return LuaValue.FALSE;Upgrades.apply(level,stack,tier);sync(p);return LuaValue.TRUE;});
        bind(api,"ammo_bag",budget,a->{var p=player(level,a.arg1());if(p==null)return LuaValue.FALSE;boolean changed=Bonuses.ammoBag(p);if(changed)sync(p);return LuaValue.valueOf(changed);});
        bind(api,"activate_bonus",budget,a->{var kind=bonus(a.arg1());int seconds=a.arg(2).isnil()?30:integer(a.arg(2),1,3600);if(!Match.get(level).active)return LuaValue.FALSE;Bonuses.activate(level,kind,seconds);return LuaValue.TRUE;});
        bind(api,"bonus_ticks",budget,a->LuaValue.valueOf(Bonuses.remaining(level,bonus(a.arg1()))));
        bind(api,"channel_unlocked",budget,a->LuaValue.valueOf(Match.get(level).unlockedChannels.contains(integer(a.arg1(),1,10000))));
        bind(api,"unlock_channel",budget,a->{int channel=integer(a.arg1(),1,10000);if(!Match.get(level).active)return LuaValue.FALSE;return LuaValue.valueOf(Match.get(level).unlockedChannels.add(channel));});
        bind(api,"trap",budget,a->{var data=trap(level,pos(level,a,1));if(data==null)return LuaValue.NIL;var result=new LuaTable();result.set("kind",data.kind().name().toLowerCase(Locale.ROOT));result.set("channel",data.channel);result.set("price",data.price);result.set("duration",data.duration);result.set("cooldown",data.cooldown);result.set("active",LuaValue.valueOf(Traps.active(level,data.channel)));result.set("cooldown_ticks",LuaValue.valueOf(Traps.cooldownTicks(level,data.channel)));var owner=Traps.owner(level,data.channel);if(owner!=null){result.set("owner_uuid",owner.toString());var p=level.getPlayerByUUID(owner);if(p!=null)result.set("owner",p.getGameProfile().getName());}return result;});
        bind(api,"configure_trap",budget,a->{var pos=pos(level,a,1);if(Match.get(level).active||trap(level,pos)==null)return LuaValue.FALSE;Traps.configure(level,pos,integer(a.arg(4),1,10000),integer(a.arg(5),0,100000),integer(a.arg(6),1,300),integer(a.arg(7),0,600));return LuaValue.TRUE;});
        bind(api,"activate_trap",budget,a->{var p=player(level,a.arg1());var data=trap(level,pos(level,a,2));return LuaValue.valueOf(p!=null&&data!=null&&Traps.purchase(p,data));});
        bind(api,"alpha_powered",budget,a->LuaValue.valueOf(MultiReceptorState.isActivated(level,"alpha")));
        bind(api,"redstone_powered",budget,a->{var pos=pos(level,a,1);return LuaValue.valueOf(level.hasChunkAt(pos)&&level.hasNeighborSignal(pos));});
        bind(api,"punch_powered",budget,a->{var pos=pos(level,a,1);return LuaValue.valueOf(level.hasChunkAt(pos)&&ClassicMachines.punch(level.getBlockState(pos))&&ClassicMachines.punchPowered(level,pos));});
        bind(api,"weapons",budget,a->{var result=new LuaTable();int i=1;for(var spec:Packs.get(level).definitions.values()){var entry=new LuaTable();entry.set("id",spec.id());entry.set("damage",LuaValue.valueOf(spec.damage()));entry.set("magazine",spec.magazine());entry.set("name",spec.name());entry.set("action",spec.action());entry.set("category",spec.category());entry.set("cooldown",spec.cooldown());entry.set("reload_ticks",spec.reloadTicks());entry.set("range",LuaValue.valueOf(spec.range()));entry.set("spread",LuaValue.valueOf(spec.spread()));entry.set("automatic",LuaValue.valueOf(spec.automatic()));entry.set("burst",spec.burstLength());entry.set("splash_radius",LuaValue.valueOf(spec.splashRadius()));entry.set("splash_damage",LuaValue.valueOf(spec.splashDamage()));result.set(i++,entry);}return result;});
    }
}
