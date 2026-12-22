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
    /** An Error is deliberate: Lua protected calls must never swallow a host quota. */
    public static final class ScriptLimit extends Error { public ScriptLimit(String message){super(message);} }
    public static final class Budget extends DebugLib {
        private record Frame(LuaClosure closure,LuaValue[] stack){}
        private final ArrayList<Frame> frames=new ArrayList<>();
        private int remaining,apiCalls,nativeCalls,writes,allocations;
        private final ServerLevel level;
        private final Map<String,List<java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState>>> contactRules=new HashMap<>();
        public Budget(){this(null);}
        Budget(ServerLevel level){this.level=level;}
        private long deadline,stringBytes;
        public void reset(){remaining=20000;apiCalls=0;nativeCalls=0;deadline=System.nanoTime()+50_000_000;frames.clear();}
        public void api(){if(++apiCalls>16||(level!=null&&++quota(level)[3]>64))throw new ScriptLimit("Classic API quota exceeded");}
        private void nativeCall(){if(++nativeCalls>128||(level!=null&&++quota(level)[4]>512)||System.nanoTime()>deadline)throw new ScriptLimit("Classic native-call quota exceeded");}
        @Override public void onCall(LuaFunction f){if(frames.size()>=64)throw new ScriptLimit("Classic call depth exceeded");frames.add(new Frame(null,null));}
        @Override public void onCall(LuaClosure c,Varargs args,LuaValue[] stack){if(frames.size()>=64)throw new ScriptLimit("Classic call depth exceeded");frames.add(new Frame(c,stack));}
        @Override public void onReturn(){if(!frames.isEmpty())frames.remove(frames.size()-1);}
        @Override public String traceback(int level){return "Classic sandbox";}
        @Override public void onInstruction(int pc,Varargs v,int top){
            if(--remaining<=0||(level!=null&&++quota(level)[2]>80000)||System.nanoTime()>deadline)throw new ScriptLimit("Classic execution budget exceeded");
            if(frames.isEmpty())throw new ScriptLimit("Missing sandbox frame");
            Frame frame=null;for(int i=frames.size()-1;i>=0;i--)if(frames.get(i).closure!=null){frame=frames.get(i);break;}if(frame==null)throw new ScriptLimit("Missing Lua closure frame");
            int instruction=frame.closure.p.code[pc],op=Lua.GET_OPCODE(instruction);var stack=frame.stack;
            if(op==Lua.OP_CONCAT){long bytes=0;for(int i=Lua.GETARG_B(instruction);i<=Lua.GETARG_C(instruction);i++){var value=stack[i];bytes+=value instanceof LuaString?value.rawlen():32;}if(bytes>65536||(stringBytes+=bytes)>4*1024*1024)throw new ScriptLimit("Classic string memory budget exceeded");}
            if((op==Lua.OP_NEWTABLE||op==Lua.OP_CLOSURE)&&++allocations>4096)throw new ScriptLimit("Classic table allocation budget exceeded");
            if((op==Lua.OP_SETTABLE||op==Lua.OP_SETTABUP||op==Lua.OP_SETLIST)&&(writes+=(op==Lua.OP_SETLIST?50:1))>65536)throw new ScriptLimit("Classic table write budget exceeded");
            // String metatables are static in LuaJ and may have been installed by another mod.
            if((op==Lua.OP_GETTABLE||op==Lua.OP_SELF)&&stack[Lua.GETARG_B(instruction)] instanceof LuaString)throw new ScriptLimit("String methods are unavailable in Classic");
        }
    }
    public static Globals sandbox(Budget budget){
        var globals=new Globals();globals.load(new BaseLib());
        // MathLib expects package.loaded at initialization; this table contains no loader.
        var placeholder=new LuaTable();placeholder.set("loaded",new LuaTable());globals.set("package",placeholder);globals.load(new JseMathLib());
        globals.debuglib=budget;LuaC.install(globals);globals.finder=null;globals.undumper=null;globals.STDIN=null;globals.STDOUT=null;globals.STDERR=null;
        for(String key:List.of("debug","dofile","loadfile","load","collectgarbage","print","require","module","package","io","os","luajava","getmetatable","setmetatable","pcall","xpcall","unpack","rawset","rawget","rawequal","coroutine","string"))globals.set(key,LuaValue.NIL);
        var table=new LuaTable();
        table.set("insert",new VarArgFunction(){@Override public Varargs invoke(Varargs a){budget.nativeCall();var t=a.arg1().checktable();int n=t.rawlen();if(n>=4096||a.narg()!=2)throw new LuaError("Classic table.insert supports append only (4096 entries)");if(++budget.writes>65536)throw new ScriptLimit("Classic table write budget exceeded");t.rawset(n+1,a.arg(2));return NIL;}});
        table.set("remove",new OneArgFunction(){@Override public LuaValue call(LuaValue value){budget.nativeCall();var t=value.checktable();int n=t.rawlen();if(n>4096)throw new ScriptLimit("Classic table is too large");if(n==0)return NIL;var last=t.rawget(n);t.rawset(n,NIL);return last;}});
        table.set("concat",new VarArgFunction(){@Override public Varargs invoke(Varargs a){budget.nativeCall();var t=a.arg1().checktable();int n=t.rawlen();if(n>4096)throw new ScriptLimit("Classic table is too large");String sep=a.arg(2).optjstring("");var result=new StringBuilder();for(int i=1;i<=n;i++){String part=t.rawget(i).checkjstring();if((long)result.length()+part.length()+sep.length()>65536)throw new ScriptLimit("Classic string limit exceeded");if(i>1)result.append(sep);result.append(part);}budget.stringBytes+=result.length();if(budget.stringBytes>4*1024*1024)throw new ScriptLimit("Classic string memory budget exceeded");return LuaValue.valueOf(result.toString());}});
        globals.set("table",table);return globals;
    }
    public static void clear() { LOADED.clear(); THROTTLE.clear(); }
    public static void reload(ServerLevel level) {
        var scripts = new ArrayList<Script>();
        Path dir = ClassicMap.folder(level).resolve("scripts");
        try {
            Files.createDirectories(dir);
            if(!dir.toRealPath().startsWith(level.getServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).toRealPath()))throw new java.io.IOException("Scripts directory escapes world directory");
            try (var files = Files.list(dir)) {
                for (Path file : files.filter(p -> p.getFileName().toString().endsWith(".lua") && Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS)).sorted().limit(8).toList()) try {
                    if (Files.size(file) > 65536) throw new IllegalArgumentException("Script trop grand (64 Kio maximum)");
                    var budget = new Budget(level); var globals = sandbox(budget); globals.set("classic", api(level,budget)); budget.reset();
                    byte[] source;try(var input=Files.newInputStream(file,LinkOption.NOFOLLOW_LINKS)){source=input.readNBytes(65537);}
                    if(source.length>65536||source.length>0&&source[0]==27)throw new IllegalArgumentException("Only text scripts up to 64 KiB are accepted");
                    var chunk=globals.load(new java.io.StringReader(new String(source,java.nio.charset.StandardCharsets.UTF_8)), file.getFileName().toString());budget.reset();chunk.call(); scripts.add(new Script(globals, budget));
                } catch (ScriptLimit | StackOverflowError | Exception e) { com.mojang.logging.LogUtils.getLogger().warn("Script Classic {} désactivé : {}", file.getFileName(), e.getMessage()); }
            }
        } catch (java.io.IOException e) { com.mojang.logging.LogUtils.getLogger().warn("Chargement Lua Classic", e); }
        LOADED.put(level, scripts);
    }
    static LuaTable api(ServerLevel level,Budget budget) {
        var table = new LuaTable();
        table.set("api_version",LuaValue.valueOf(2));
        table.set("break_on_contact",new TwoArgFunction(){@Override public LuaValue call(LuaValue kind,LuaValue selectors){
            budget.api();String enemy=kind.checkjstring();
            if(!Set.of("spider","zombie").contains(enemy))throw new LuaError("Expected spider or zombie");
            var entries=selectors.checktable();if(entries.rawlen()>64)throw new LuaError("At most 64 block selectors");
            var rules=new ArrayList<java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState>>();
            for(int i=1;i<=entries.rawlen();i++){
                String selector=entries.get(i).checkjstring();boolean tag=selector.startsWith("#");
                var id=ResourceLocation.tryParse(tag?selector.substring(1):selector);
                if(id==null)throw new LuaError("Invalid block selector");
                if(tag){var key=net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK,id);rules.add(state->state.is(key));}
                else {if(!ForgeRegistries.BLOCKS.containsKey(id))throw new LuaError("Unknown block: "+id);var block=ForgeRegistries.BLOCKS.getValue(id);rules.add(state->state.is(block));}
            }
            budget.contactRules.put(enemy,List.copyOf(rules));return NIL;
        }});
        table.set("wave",new ZeroArgFunction() { @Override public LuaValue call() { budget.api();return LuaValue.valueOf(Match.get(level).wave); }});
        table.set("enemies",new ZeroArgFunction() { @Override public LuaValue call() { budget.api();var m=Match.get(level); return LuaValue.valueOf(m.remaining+m.enemies.size()); }});
        table.set("message", new OneArgFunction() { @Override public LuaValue call(LuaValue text) {
            budget.api();String value = text.checkjstring(); if (value.length() > 256) throw new LuaError("Message trop long");
            level.players().forEach(p -> p.sendSystemMessage(Component.literal(value))); return LuaValue.NIL;
        }});
        table.set("give", new VarArgFunction() { @Override public Varargs invoke(Varargs args) {
            budget.api();String playerName = args.arg(1).checkjstring(), id = args.arg(2).checkjstring(); int count = args.arg(3).optint(1);
            if (count < 1 || count > 64) throw new LuaError("Quantité 1 à 64 requise");
            var player = level.players().stream().filter(p -> p.getGameProfile().getName().equals(playerName)).findFirst().orElse(null);
            if (player == null || player.isSpectator()) return LuaValue.FALSE;
            ItemStack stack;
            if (GunSpec.BUILTIN.containsKey(id) || Packs.get(level).custom.containsKey(id)) { stack = GunItem.stack(id); count = 1; }
            else {
                ResourceLocation key = ResourceLocation.tryParse(id); Item item = key == null ? Items.AIR : ForgeRegistries.ITEMS.getValue(key);
                if (item == null || (!VanillaArsenal.supports(new ItemStack(item))&&!Set.of(Items.ROTTEN_FLESH, Items.ARROW, Items.IRON_INGOT, Items.POTATO, Items.CARROT, Content.GRENADE.get()).contains(item))) throw new LuaError("Item non autorisé dans Classic");
                stack = new ItemStack(item);
            }
            stack.setCount(Math.min(count, stack.getMaxStackSize())); GunItem.prepare(level, stack);VanillaArsenal.prepare(stack);
            if(Loadout.playing(player)){if(!Loadout.absorb(player,stack))Loadout.give(player,stack);return LuaValue.TRUE;}
            return LuaValue.valueOf(Payment.room(player, stack) && player.getInventory().add(stack));
        }});
        LuaGameplay.install(table,level,budget);
        return table;
    }
    /** Lua declares map-local contact rules; the engine evaluates their collision shapes. */
    public static void enemyContact(net.minecraft.world.entity.Mob mob){
        if(!(mob.level() instanceof ServerLevel level)||!mob.isAlive()||!Content.enemy(mob)||!Match.get(level).active)return;
        if(!LOADED.containsKey(level))reload(level);
        String kind=mob instanceof ClassicSpider?"spider":"zombie";
        var rules=new ArrayList<java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState>>();
        for(var script:LOADED.get(level))rules.addAll(script.budget.contactRules.getOrDefault(kind,List.of()));
        if(rules.isEmpty())return;
        var contact=mob.getBoundingBox().inflate(.01);
        for(var pos:net.minecraft.core.BlockPos.betweenClosed(net.minecraft.core.BlockPos.containing(contact.minX,contact.minY,contact.minZ),net.minecraft.core.BlockPos.containing(contact.maxX,contact.maxY,contact.maxZ))){
            var state=level.getBlockState(pos);if(rules.stream().noneMatch(rule->rule.test(state)))continue;
            for(var box:state.getCollisionShape(level,pos,net.minecraft.world.phys.shapes.CollisionContext.of(mob)).toAabbs())if(box.move(pos).intersects(contact)){level.destroyBlock(pos,false,mob);break;}
        }
    }
    private static long[] quota(ServerLevel level){
        var quota=THROTTLE.computeIfAbsent(level,k->new long[]{-1,0,0,0,0});
        if(quota[0]!=level.getGameTime()){Arrays.fill(quota,0);quota[0]=level.getGameTime();}return quota;
    }
    public static void fire(ServerLevel level, String event, int wave, String player) {
        var quota=quota(level);
        if (++quota[1] > 32) return;
        if (!LOADED.containsKey(level)) reload(level);
        var scripts = LOADED.get(level);
        for (var iterator = scripts.iterator(); iterator.hasNext();) {
            var script = iterator.next(); var callback = script.globals.get(event); if (!callback.isfunction()) continue;
            try { script.budget.reset(); callback.call(LuaValue.valueOf(wave), LuaValue.valueOf(player)); }
            catch (ScriptLimit | StackOverflowError | Exception e) { iterator.remove(); com.mojang.logging.LogUtils.getLogger().warn("Callback {} désactivé : {}", event, e.getMessage()); }
        }
    }
}
