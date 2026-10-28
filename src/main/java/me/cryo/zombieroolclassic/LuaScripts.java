package me.cryo.zombieroolclassic;

import net.minecraft.server.level.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.resources.ResourceLocation;
import org.luaj.vm2.*;
import org.luaj.vm2.compiler.LuaC;
import org.luaj.vm2.lib.*;
import org.luaj.vm2.lib.jse.JseMathLib;
import java.nio.file.*;
import java.util.*;

public final class LuaScripts {
    private record Script(Globals globals, Budget budget) {}
    private static final Map<ServerLevel, List<Script>> LOADED = new WeakHashMap<>();
    private static final Map<ServerLevel, long[]> THROTTLE = new WeakHashMap<>();
    public static final class Budget extends DebugLib {
        private int remaining;
        public void reset() { remaining = 20000; }
        @Override public void onInstruction(int pc, Varargs v, int top) {
            if (--remaining <= 0) throw new LuaError("Classic : limite de 20000 instructions dépassée");
            super.onInstruction(pc, v, top);
        }
    }
    public static Globals sandbox(Budget budget) {
        var globals = new Globals(); globals.load(new BaseLib()); globals.load(new PackageLib()); globals.load(new TableLib()); globals.load(new JseMathLib()); globals.load(budget);
        LoadState.install(globals); LuaC.install(globals);
        for (String key : List.of("debug", "dofile", "loadfile", "load", "collectgarbage", "print", "require", "module", "package", "io", "os", "luajava", "getmetatable", "setmetatable")) globals.set(key, LuaValue.NIL);
        return globals;
    }
    public static void clear() { LOADED.clear(); THROTTLE.clear(); }
    public static void reload(ServerLevel level) {
        var scripts = new ArrayList<Script>();
        Path dir = ClassicMap.folder(level).resolve("scripts");
        try {
            Files.createDirectories(dir);
            try (var files = Files.list(dir)) {
                for (Path file : files.filter(p -> p.getFileName().toString().endsWith(".lua") && !Files.isSymbolicLink(p)).sorted().limit(8).toList()) try {
                    if (Files.size(file) > 65536) throw new IllegalArgumentException("Script trop grand (64 Kio maximum)");
                    var budget = new Budget(); var globals = sandbox(budget); globals.set("classic", api(level)); budget.reset();
                    globals.load(Files.readString(file), file.getFileName().toString()).call(); scripts.add(new Script(globals, budget));
                } catch (Exception e) { com.mojang.logging.LogUtils.getLogger().warn("Script Classic {} désactivé : {}", file.getFileName(), e.getMessage()); }
            }
        } catch (java.io.IOException e) { com.mojang.logging.LogUtils.getLogger().warn("Chargement Lua Classic", e); }
        LOADED.put(level, scripts);
    }
    private static LuaTable api(ServerLevel level) {
        var table = new LuaTable();
        table.set("api_version",LuaValue.valueOf(1));
        table.set("wave",new ZeroArgFunction() { @Override public LuaValue call() { return LuaValue.valueOf(Match.get(level).wave); }});
        table.set("enemies",new ZeroArgFunction() { @Override public LuaValue call() { var m=Match.get(level); return LuaValue.valueOf(m.remaining+m.enemies.size()); }});
        table.set("message", new OneArgFunction() { @Override public LuaValue call(LuaValue text) {
            String value = text.checkjstring(); if (value.length() > 256) throw new LuaError("Message trop long");
            level.players().forEach(p -> p.sendSystemMessage(Component.literal(value))); return LuaValue.NIL;
        }});
        table.set("give", new VarArgFunction() { @Override public Varargs invoke(Varargs args) {
            String playerName = args.arg(1).checkjstring(), id = args.arg(2).checkjstring(); int count = args.arg(3).optint(1);
            if (count < 1 || count > 64) throw new LuaError("Quantité 1 à 64 requise");
            var player = level.players().stream().filter(p -> p.getGameProfile().getName().equals(playerName)).findFirst().orElse(null);
            if (player == null || player.isSpectator()) return LuaValue.FALSE;
            ItemStack stack;
            if (GunSpec.BUILTIN.containsKey(id) || Packs.get(level).custom.containsKey(id)) { stack = GunItem.stack(id); count = 1; }
            else {
                ResourceLocation key = ResourceLocation.tryParse(id); Item item = key == null ? Items.AIR : ForgeRegistries.ITEMS.getValue(key);
                if (item == null || !Set.of(Items.ROTTEN_FLESH, Items.IRON_NUGGET, Items.GUNPOWDER, Items.ARROW, Items.IRON_INGOT, Items.POTATO, Items.CARROT, Content.GRENADE.get()).contains(item)) throw new LuaError("Item non autorisé dans Classic");
                stack = new ItemStack(item);
            }
            stack.setCount(Math.min(count, stack.getMaxStackSize())); GunItem.prepare(level, stack);
            if(Loadout.playing(player)){if(!Loadout.absorb(player,stack))Loadout.give(player,stack);return LuaValue.TRUE;}
            return LuaValue.valueOf(Payment.room(player, stack) && player.getInventory().add(stack));
        }});
        return table;
    }
    public static void fire(ServerLevel level, String event, int wave, String player) {
        var quota = THROTTLE.computeIfAbsent(level, k -> new long[]{-1,0});
        if (quota[0] != level.getGameTime()) { quota[0] = level.getGameTime(); quota[1] = 0; }
        if (++quota[1] > 32) return;
        if (!LOADED.containsKey(level)) reload(level);
        var scripts = LOADED.get(level);
        for (var iterator = scripts.iterator(); iterator.hasNext();) {
            var script = iterator.next(); var callback = script.globals.get(event); if (!callback.isfunction()) continue;
            try { script.budget.reset(); callback.call(LuaValue.valueOf(wave), LuaValue.valueOf(player)); }
            catch (Exception e) { iterator.remove(); com.mojang.logging.LogUtils.getLogger().warn("Callback {} désactivé : {}", event, e.getMessage()); }
        }
    }
}
