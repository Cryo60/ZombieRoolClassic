package me.cryo.zombieroolclassic.api;

import me.cryo.zombieroolclassic.*;
import net.minecraft.server.level.*;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import java.util.*;

/** Stable entry point for addons. Public mutable implementation collections are not API. */
public final class ClassicApi {
    public static final int API_VERSION = 1;
    public record GameState(boolean active, int wave, int remainingEnemies, int intermissionTicks,
                            Set<UUID> participants, Set<UUID> eliminated) {
        public GameState { participants=Set.copyOf(participants); eliminated=Set.copyOf(eliminated); }
    }
    private ClassicApi() {}
    private static void serverThread(ServerLevel level) {
        if (!level.getServer().isSameThread()) throw new IllegalStateException("Call ClassicApi on the server thread (server.execute)");
    }
    public static GameState state(ServerLevel level) {
        serverThread(level); var m=Match.get(level);
        return new GameState(m.active,m.wave,m.remaining+m.enemies.size(),m.intermission,m.participants,m.eliminated);
    }
    public static void start(ServerLevel level) { serverThread(level); Match.get(level).start(); }
    public static void stop(ServerLevel level) { serverThread(level); Match.get(level).stop(); }
    public static List<GunSpec> weapons(ServerLevel level) {
        serverThread(level); var result=new ArrayList<>(GunSpec.BUILTIN.values()); result.addAll(Packs.get(level).custom.values()); return List.copyOf(result);
    }
    public static ItemStack createWeapon(ServerLevel level,String id) {
        serverThread(level);
        if (!GunSpec.BUILTIN.containsKey(id) && !Packs.get(level).custom.containsKey(id)) throw new IllegalArgumentException("Unknown Classic weapon: " + id);
        var stack=GunItem.stack(id); GunItem.prepare(level,stack); return stack;
    }
    public static void reloadPacks(ServerLevel level) { serverThread(level); Packs.reload(level); }
    public static boolean grantPerk(ServerPlayer p,Perks.Kind kind){serverThread(p.serverLevel());boolean granted=Perks.grant(p,Objects.requireNonNull(kind));Network.inventory(p);return granted;}
    public static Set<Perks.Kind> perks(ServerPlayer p){serverThread(p.serverLevel());var result=EnumSet.noneOf(Perks.Kind.class);for(var kind:Perks.Kind.values())if(Perks.has(p,kind))result.add(kind);return Set.copyOf(result);}
    public static void activateBonus(ServerLevel level,Bonuses.Kind kind,int seconds){serverThread(level);Bonuses.activate(level,Objects.requireNonNull(kind),seconds);}
    public static int bonusTicks(ServerLevel level,Bonuses.Kind kind){serverThread(level);return Bonuses.remaining(level,Objects.requireNonNull(kind));}
    public static int points(ServerPlayer p){serverThread(p.serverLevel());return Loadout.wallet(p);}
    public static void addPoints(ServerPlayer p,int amount){serverThread(p.serverLevel());Loadout.credit(p,amount);Network.inventory(p);}
    public static Set<Integer> unlockedChannels(ServerLevel level){serverThread(level);return Set.copyOf(Match.get(level).unlockedChannels);}
    public static void unlockChannels(ServerLevel level,String channels){serverThread(level);if(!Match.get(level).active)throw new IllegalStateException("No running match");Match.get(level).unlockedChannels.addAll(Channels.parse(channels));}
    public static void whiteFog(ServerLevel level,boolean enabled,float near,float far) {
        serverThread(level);
        if (!Float.isFinite(near) || !Float.isFinite(far) || near < 0 || far <= near || far > 512) throw new IllegalArgumentException("Fog requires 0 <= near < far <= 512");
        var map=ClassicMap.get(level); map.fogEnabled=enabled; map.fogNear=near; map.fogFar=far; map.setDirty(); Match.get(level).sync();
    }
    /** Authorize and charge once. Call only after validating the purchase's outcome. */
    public static boolean tryPayment(ServerPlayer player,ClassicEvents.PurchaseKind kind,int price,ItemStack result) {
        serverThread(player.serverLevel());
        if (player.isSpectator() || !Match.get(player.serverLevel()).active || price < 0 || price > 100000) return false;
        var event=new ClassicEvents.Purchase(player,Objects.requireNonNull(kind),price,result);
        return !MinecraftForge.EVENT_BUS.post(event) && Payment.pay(player,event.price());
    }
}
