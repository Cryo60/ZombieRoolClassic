package me.cryo.zombieroolclassic;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Difficulty;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.Vec3;
import java.util.*;

public final class Match {
    private static final Map<net.minecraft.resources.ResourceKey<Level>, Match> MATCHES = new HashMap<>();
    private static final TicketType<BlockPos> ENEMY_TICKET = TicketType.create("classic_enemy", BlockPos::compareTo, 60);
    public final ServerLevel level;
    public boolean active;
    public int wave, remaining, intermission;
    private int spawnClock;
    public final Set<UUID> enemies = new HashSet<>(), participants = new HashSet<>(), eliminated = new HashSet<>();
    public final Set<Integer> unlockedChannels=new HashSet<>();
    private final Map<BlockPos, Integer> doorHealth = new HashMap<>();
    private final Set<BlockPos> brokenDoors = new HashSet<>();
    private final Map<UUID, net.minecraft.world.level.GameType> modes = new HashMap<>();
    private Match(ServerLevel level) { this.level = level; }
    public static Match get(ServerLevel level) { return MATCHES.computeIfAbsent(level.dimension(), k -> new Match(level)); }
    public static void clear() { MATCHES.clear(); }
    public static void tell(ServerPlayer p, String text) { p.displayClientMessage(Text.of(text), true); }
    public static void tell(ServerPlayer p,Component text){p.displayClientMessage(text,true);}
    private void announce(String text) { level.players().forEach(p -> p.sendSystemMessage(Component.literal(text))); }
    public static void rules(ServerLevel level) {
        var rules = level.getGameRules(); var server = level.getServer();
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, server);
        rules.getRule(GameRules.RULE_KEEPINVENTORY).set(true, server);
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
        rules.getRule(GameRules.RULE_DOFIRETICK).set(false, server);
        rules.getRule(GameRules.RULE_MOBGRIEFING).set(false, server);
        rules.getRule(GameRules.RULE_DO_IMMEDIATE_RESPAWN).set(true,server);
        server.setPvpAllowed(false);
        for (var entity : com.google.common.collect.Lists.newArrayList(level.getAllEntities())) if (entity instanceof Mob && !Content.enemy(entity)) entity.discard();
    }
    public void start() {
        var map = ClassicMap.get(level);
        if (active) throw new IllegalStateException("Une partie est déjà en cours.");
        map.refreshMarkers(level);
        if (map.positions("player").isEmpty() || (map.positions("zombie").isEmpty() && map.positions("spider").isEmpty()))
            throw new IllegalStateException("Pose au moins un Player Spawner et un spawner ennemi.");
        unlockedChannels.clear();
        if(java.util.stream.Stream.concat(map.positions("zombie").stream(),map.positions("spider").stream()).noneMatch(pos->Channels.active(level,pos)))throw new IllegalStateException("Aucun Zombie/Spider Spawner actif au départ (canal 0).");
        for (var p : level.players()) if (p.isAlive()&&!p.isSpectator()) { participants.add(p.getUUID()); modes.put(p.getUUID(), p.gameMode.getGameModeForPlayer()); }
        if (participants.isEmpty()) throw new IllegalStateException("Aucun joueur disponible.");
        level.getServer().setDifficulty(Difficulty.NORMAL, true);
        WorldJournal.begin(level);
        Bonuses.clear(level);active = true; wave = 0; remaining = 0; intermission = 100; spawnClock = 0;
        doorHealth.clear(); brokenDoors.clear();unlockedChannels.clear();MysteryBox.begin(level);
        for (var p : level.players()) if (participants.contains(p.getUUID())) equip(p);
        LuaScripts.fire(level, "on_game_start", 0, ""); net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new me.cryo.zombieroolclassic.api.ClassicEvents.MatchStarted(level)); sync();
        for(var p:level.players())p.playNotifySound(Content.START.get(),net.minecraft.sounds.SoundSource.PLAYERS,1,1);
    }
    private void equip(ServerPlayer p) {
        p.getInventory().clearContent(); p.setGameMode(GameType.ADVENTURE); p.setHealth(p.getMaxHealth());
        p.getFoodData().eat(20, 1); p.clearFire(); p.removeAllEffects();
        Loadout.reset(p);p.setHealth(p.getMaxHealth());var pistol=GunItem.stack("pistol");GunItem.prepare(level,pistol);p.getInventory().setItem(0,pistol);
        var positions = new ArrayList<>(ClassicMap.get(level).positions("player"));
        positions.removeIf(pos->!Channels.active(level,pos));
        // A map must remain startable even if its only player anchor is gated.
        // Enemy channel locks remain strict; this fallback never unlocks a channel.
        if(positions.isEmpty())positions.addAll(ClassicMap.get(level).positions("player"));
        var pos = positions.get(Math.floorMod(p.getUUID().hashCode(), positions.size()));
        level.getChunkAt(pos); p.teleportTo(level, pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5, p.getYRot(), 0);
    }
    public void tick() {
        if (!active) return;
        MysteryBox.tick(level);
        for(var p:level.players()){Loadout.enforce(p);Interaction.tick(p);if(level.getGameTime()%2==0)Network.inventory(p);}
        participants.removeIf(id -> { var p = level.getServer().getPlayerList().getPlayer(id); return p == null || p.level() != level; });
        if (participants.isEmpty() || level.players().stream().noneMatch(p -> participants.contains(p.getUUID()) && !eliminated.contains(p.getUUID()) && p.isAlive() && !p.isSpectator())) {
            stop(); return;
        }
        if (level.getGameTime() % 20 == 0) sync();
        if (intermission > 0) { if (--intermission == 0) nextWave(); return; }
        if (remaining > 0 && ++spawnClock >= WaveManager.spawnInterval(wave)) { spawnClock = 0; if (enemies.size() < Math.min(100, 24 * participants.size()) && spawn()) remaining--; }
        // Dead entities are removed by the death event; keep unloaded entities counted.
        if (remaining == 0 && enemies.isEmpty()) {
            intermission = WaveManager.breakTicks(level); for(var player:level.players())player.playNotifySound(Content.NEXT_WAVE.get(),net.minecraft.sounds.SoundSource.PLAYERS,1,1); sync(); LuaScripts.fire(level, "on_wave_end", wave, ""); net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new me.cryo.zombieroolclassic.api.ClassicEvents.Wave(level,wave,false));
        }
    }
    private void nextWave() {
        wave++;
        for (UUID id : List.copyOf(eliminated)) {
            var p = level.getServer().getPlayerList().getPlayer(id);
            if (p != null && p.level() == level && p.isAlive()) equip(p);
        }
        eliminated.clear();
        for(var p:level.players())if(participants.contains(p.getUUID())&&!p.isSpectator())Loadout.wave(p);
        remaining = WaveManager.count(wave,participants.size());
        LuaScripts.fire(level, "on_wave_start", wave, ""); net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new me.cryo.zombieroolclassic.api.ClassicEvents.Wave(level,wave,true)); sync();
    }
    private boolean spawn() {
        var map = ClassicMap.get(level);
        boolean spider = !map.positions("spider").isEmpty() && (map.positions("zombie").isEmpty() || level.random.nextInt(4) == 0);
        var points = new ArrayList<>(map.positions(spider ? "spider" : "zombie"));
        points.removeIf(pos->!Channels.active(level,pos));
        if(points.isEmpty()){points.addAll(map.positions(spider?"zombie":"spider"));points.removeIf(pos->!Channels.active(level,pos));spider=!spider;}
        if (points.isEmpty()) return false;
        Collections.shuffle(points, new Random(level.random.nextLong()));
        for (BlockPos point : points) {
            level.getChunkAt(point);
            Mob mob = spider ? Content.SPIDER.get().create(level) : Content.ZOMBIE.get().create(level);
            if (mob == null) return false;
            if (!EnemySpawns.place(level,mob,point)) { mob.discard(); continue; }
            WaveManager.apply(mob,wave);
            mob.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(mob instanceof ClassicZombie?96:64);
            mob.getPersistentData().putBoolean("ClassicWave", true);
            keepTicking(level, mob.blockPosition());
            if (level.addFreshEntity(mob)) { enemies.add(mob.getUUID()); return true; }
        }
        return false;
    }
    public void died(ServerPlayer p) {
        p.getInventory().clearContent(); p.setExperienceLevels(0); p.setExperiencePoints(0);
        if (!active) return;
        Perks.clear(p);eliminated.add(p.getUUID());
        tell(p, "Éliminé : retour à la prochaine manche."); LuaScripts.fire(level, "on_player_death", wave, p.getGameProfile().getName()); sync();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new me.cryo.zombieroolclassic.api.ClassicEvents.PlayerEliminated(p));
    }
    public void joined(ServerPlayer p) {
        if (!active) {
            var map = ClassicMap.get(level);
            if (!map.positions("player").isEmpty()
                    && (!map.positions("zombie").isEmpty() || !map.positions("spider").isEmpty())) {
                p.sendSystemMessage(Component.translatable("zrc.chat.start_hint",
                        Component.keybind("key.zombierool_classic.menu"),
                        Component.translatable("zrc.ui.start_game")));
            }
            return;
        }
        WorldJournal.rememberPlayer(level,p);
        participants.add(p.getUUID()); modes.putIfAbsent(p.getUUID(), p.gameMode.getGameModeForPlayer()); eliminated.add(p.getUUID());
        p.getInventory().clearContent(); p.setGameMode(GameType.SPECTATOR); sync();
    }
    public void stop() {
        if (!active) {WorldJournal.recover(level);sync();return;}
        active = false;
        MysteryBox.clear(level);Interaction.clear(level);Bonuses.clear(level);Traps.clear(level);
        level.players().forEach(Perks::clear);
        level.players().forEach(Loadout::clearHealth);
        for (var entity : com.google.common.collect.Lists.newArrayList(level.getAllEntities())) if (Content.enemy(entity)) entity.discard();
        WorldJournal.restore(level);
        enemies.clear(); participants.clear(); eliminated.clear(); modes.clear();unlockedChannels.clear(); remaining = 0; intermission = 0; doorHealth.clear(); brokenDoors.clear(); sync();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new me.cryo.zombieroolclassic.api.ClassicEvents.MatchEnded(level,wave));
    }
    public void killed(LivingEntity entity) { enemies.remove(entity.getUUID()); }
    private static void keepTicking(ServerLevel level, BlockPos pos) {
        level.getChunkSource().addRegionTicket(ENEMY_TICKET, new ChunkPos(pos), 2, pos);
    }
    public static void chase(Mob mob) {
        if (!(mob.level() instanceof ServerLevel level)) return;
        keepTicking(level, mob.blockPosition());
        var target = mob.getTarget(); if (target == null) return;
        // Keep the actual route loaded without replacing it with a straight-line waypoint.
        var path=mob.getNavigation().getPath();if(path!=null&&!path.isDone())keepTicking(level,path.getNextNodePos());
        Defense.attack(mob);
    }
    private void attackDoor(Mob mob) {
        if (!active || mob.getTarget() == null) return;
        Vec3 toward = mob.getTarget().position().subtract(mob.position()).normalize();
        for (int i = 0; i < 3; i++) {
            BlockPos pos = BlockPos.containing(mob.position().add(toward.scale(1.0 + i * .4)));
            var state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof DoorBlock) || state.getValue(DoorBlock.OPEN)) continue;
            if (state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER) pos = pos.below();
            var map = ClassicMap.get(level); map.remember(level, pos); map.remember(level, pos.above());
            int hp = doorHealth.getOrDefault(pos, 6) - 1; doorHealth.put(pos.immutable(), hp);
            level.levelEvent(1019, pos, 0);
            if (hp <= 0) { brokenDoors.add(pos.immutable()); level.removeBlock(pos.above(), false); level.removeBlock(pos, false); }
            return;
        }
    }
    public boolean repair(ServerPlayer player, BlockPos pos) {
        var state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof DoorBlock)) return false;
        if (state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER) pos = pos.below();
        if (doorHealth.getOrDefault(pos, 6) >= 6) return false;
        doorHealth.put(pos.immutable(), 6); player.getInventory().add(new ItemStack(Items.ROTTEN_FLESH)); tell(player, "Défense réparée (+1 chair putréfiée)."); return true;
    }
    private void restoreDoors() {
        var map = ClassicMap.get(level);
        for (BlockPos pos : brokenDoors) for (BlockPos part : List.of(pos, pos.above())) {
            var saved = map.restore.get(part);
            if (saved != null) level.setBlockAndUpdate(part, net.minecraft.nbt.NbtUtils.readBlockState(level.holderLookup(net.minecraft.core.registries.Registries.BLOCK), saved.getCompound("state")));
        }
        brokenDoors.clear(); doorHealth.clear();
    }
    public void sync() { for (var p : level.players()) Network.state(p, this); }
}
