package me.cryo.zombieroolclassic;

import me.cryo.zombieroolclassic.mixin.ChunkMapAccess;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.ticks.SavedTick;
import java.util.*;

/** Persistent first-write journal: restore in the running world, never replace live region files. */
public final class WorldJournal extends SavedData {
    private boolean active, restoring;
    private CompoundTag map = new CompoundTag();
    private long dayTime;
    private int rainTime, thunderTime;
    private boolean rain, thunder;
    private final Map<Long, CompoundTag> chunks = new LinkedHashMap<>();
    private final Map<UUID, CompoundTag> entities = new LinkedHashMap<>(), players = new LinkedHashMap<>();
    private final Set<UUID> created = new HashSet<>();
    public static WorldJournal get(ServerLevel level) { return level.getDataStorage().computeIfAbsent(WorldJournal::load, WorldJournal::new, "classic_match_journal"); }
    private static boolean recording(ServerLevel level) { var journal = get(level); return journal.active && !journal.restoring; }
    public static void begin(ServerLevel level) {
        var journal = get(level);
        if (journal.active) restore(level);
        journal.map = ClassicMap.get(level).save(new CompoundTag()).copy(); journal.dayTime = level.getDayTime();
        journal.rain = level.isRaining(); journal.thunder = level.isThundering();
        var data = (net.minecraft.world.level.storage.ServerLevelData)level.getLevelData(); journal.rainTime = data.getRainTime(); journal.thunderTime = data.getThunderTime();
        journal.active = true;
        for (var holder : ((ChunkMapAccess)level.getChunkSource().chunkMap).classic$chunks()) {
            var loaded = holder.getTickingChunk(); if (loaded != null) chunk(level, loaded);
        }
        for (var entity : level.getAllEntities()) {
            if (entity instanceof ServerPlayer p) rememberPlayer(level,p);
            else if (!Content.enemy(entity)) journal.rememberEntity(entity);
        }
        journal.setDirty(); level.getDataStorage().save();
    }
    public static void rememberPlayer(ServerLevel level, ServerPlayer p) {
        var journal = get(level); if (!journal.active || journal.players.containsKey(p.getUUID())) return;
        var tag = p.saveWithoutId(new CompoundTag()); tag.putInt("ClassicGameMode", p.gameMode.getGameModeForPlayer().getId()); journal.players.put(p.getUUID(), tag); journal.setDirty();
    }
    private void rememberEntity(Entity entity) {
        if (entity instanceof net.minecraft.world.entity.player.Player || created.contains(entity.getUUID()) || entities.containsKey(entity.getUUID()) || entity.isPassenger()) return;
        var tag = new CompoundTag(); if (entity.save(tag)) { entities.put(entity.getUUID(), tag); setDirty(); }
    }
    public static void entityJoined(ServerLevel level, Entity entity, boolean fromDisk) {
        var journal = get(level);
        if (journal.restoring) { if (!fromDisk && !journal.entities.containsKey(entity.getUUID()) && !(entity instanceof net.minecraft.world.entity.player.Player)) journal.created.add(entity.getUUID()); return; }
        if (!journal.active || entity instanceof net.minecraft.world.entity.player.Player) return;
        if (fromDisk) journal.rememberEntity(entity); else journal.created.add(entity.getUUID()); journal.setDirty();
    }
    public static void container(ServerLevel level, BlockPos pos) {
        if (recording(level) && level.getBlockEntity(pos) != null) ClassicMap.get(level).remember(level,pos);
    }
    public static void chunk(ServerLevel level, LevelChunk chunk) {
        if (!recording(level)) return;
        var journal = get(level); long key = chunk.getPos().toLong(); if (journal.chunks.containsKey(key)) return;
        var data = new CompoundTag();
        data.put("blocks", ((net.minecraft.world.ticks.LevelChunkTicks<net.minecraft.world.level.block.Block>)chunk.getBlockTicks()).save(level.getGameTime(), b -> BuiltInRegistries.BLOCK.getKey(b).toString()));
        data.put("fluids", ((net.minecraft.world.ticks.LevelChunkTicks<net.minecraft.world.level.material.Fluid>)chunk.getFluidTicks()).save(level.getGameTime(), f -> BuiltInRegistries.FLUID.getKey(f).toString()));
        journal.chunks.put(key, data);
        // ChunkEvent.Load runs before the chunk's future is completed. Reading through
        // Level.getBlockState here would wait for that same future on the server thread.
        for (var pos : Set.copyOf(chunk.getBlockEntitiesPos())) if(chunk.getBlockEntity(pos)!=null)ClassicMap.get(level).remember(chunk,pos);
        journal.setDirty();
    }
    public static void changing(ServerLevel level, LevelChunk chunk, BlockPos pos, net.minecraft.world.level.block.state.BlockState next) {
        if (!recording(level) || chunk.getBlockState(pos) == next) return;
        chunk(level,chunk); ClassicMap.get(level).remember(chunk,pos);
    }
    public static void recover(ServerLevel level) { if (get(level).active) restore(level); }
    public static boolean rejectStaleEntity(ServerLevel level, Entity entity, boolean fromDisk) {
        var journal = get(level);
        if (!journal.active && fromDisk && journal.created.remove(entity.getUUID())) { journal.setDirty(); return true; }
        return false;
    }
    public static void restore(ServerLevel level) {
        var journal = get(level); if (!journal.active) return;
        journal.restoring = true;
        try {
            for (var p : level.players()) p.closeContainer();
            var current = ClassicMap.get(level);
            // Set every state without neighbour cascades, then restore all block-entity NBT.
            var rows = List.copyOf(current.restore.entrySet());
            for (var row : rows) {
                var state = NbtUtils.readBlockState(level.holderLookup(Registries.BLOCK), row.getValue().getCompound("state"));
                level.setBlock(row.getKey(), state, 2 | 16 | 32);
            }
            for (var row : rows) {
                var be = level.getBlockEntity(row.getKey());
                if (be != null && row.getValue().contains("entity")) { be.load(row.getValue().getCompound("entity")); be.setChanged(); }
                var state = level.getBlockState(row.getKey()); level.sendBlockUpdated(row.getKey(),state,state,3);
            }
            for (var row : journal.chunks.entrySet()) {
                var pos = new ChunkPos(row.getKey()); level.getChunk(pos.x,pos.z);
                var area = new BoundingBox(pos.getMinBlockX(),level.getMinBuildHeight(),pos.getMinBlockZ(),pos.getMaxBlockX(),level.getMaxBuildHeight()-1,pos.getMaxBlockZ());
                level.getBlockTicks().clearArea(area); level.getFluidTicks().clearArea(area);
                SavedTick.loadTickList(row.getValue().getList("blocks",Tag.TAG_COMPOUND), name -> BuiltInRegistries.BLOCK.getOptional(new net.minecraft.resources.ResourceLocation(name)), pos,
                    tick -> level.getBlockTicks().schedule(tick.unpack(level.getGameTime(),level.nextSubTickCount())));
                SavedTick.loadTickList(row.getValue().getList("fluids",Tag.TAG_COMPOUND), name -> BuiltInRegistries.FLUID.getOptional(new net.minecraft.resources.ResourceLocation(name)), pos,
                    tick -> level.getFluidTicks().schedule(tick.unpack(level.getGameTime(),level.nextSubTickCount())));
            }
            for (var entity : List.copyOf(com.google.common.collect.Lists.newArrayList(level.getAllEntities())))
                if (!(entity instanceof net.minecraft.world.entity.player.Player) && (journal.created.contains(entity.getUUID()) || journal.entities.containsKey(entity.getUUID()) || Content.enemy(entity))) entity.discard();
            for (var tag : journal.entities.values()) {
                var loaded = EntityType.loadEntityRecursive(tag.copy(),level,e -> e);
                if (loaded != null) { level.getChunkAt(loaded.blockPosition()); level.addFreshEntityWithPassengers(loaded); }
            }
            level.setDayTime(journal.dayTime); level.setWeatherParameters(journal.rainTime,journal.thunderTime,journal.rain,journal.thunder);
            var restoredMap=ClassicMap.load(journal.map);restoredMap.setDirty();level.getDataStorage().set("zombierool_classic",restoredMap);
            journal.active = false;
            for (var p : List.copyOf(level.players())) restorePlayer(level,p);
            journal.chunks.clear(); journal.entities.clear(); journal.setDirty();
        } finally { journal.restoring = false; }
    }
    public static void restorePlayer(ServerLevel level, ServerPlayer p) {
        var journal = get(level); if (journal.active) return;
        var tag = journal.players.remove(p.getUUID()); if (tag == null) return;
        if(p.isDeadOrDying())p=level.getServer().getPlayerList().respawn(p,false);
        p.getInventory().load(tag.getList("Inventory",Tag.TAG_COMPOUND));
        p.getEnderChestInventory().fromTag(tag.getList("EnderItems",Tag.TAG_COMPOUND));
        p.setGameMode(net.minecraft.world.level.GameType.byId(tag.getInt("ClassicGameMode")));
        var pos = tag.getList("Pos",Tag.TAG_DOUBLE); var rot = tag.getList("Rotation",Tag.TAG_FLOAT);
        if (pos.size() == 3) p.teleportTo(level,pos.getDouble(0),pos.getDouble(1),pos.getDouble(2),rot.getFloat(0),rot.getFloat(1));
        p.setHealth(Math.max(1,tag.getFloat("Health"))); p.totalExperience = tag.getInt("XpTotal"); p.setExperienceLevels(tag.getInt("XpLevel")); p.experienceProgress = tag.getFloat("XpP");
        p.getFoodData().readAdditionalSaveData(tag); p.clearFire(); p.getInventory().setChanged(); p.inventoryMenu.broadcastChanges(); journal.setDirty();
        p.removeAllEffects();for(var value:tag.getList("ActiveEffects",Tag.TAG_COMPOUND)){var effect=net.minecraft.world.effect.MobEffectInstance.load((CompoundTag)value);if(effect!=null)p.addEffect(effect);}
        p.setAbsorptionAmount(tag.getFloat("AbsorptionAmount"));p.getAbilities().loadSaveData(tag);p.onUpdateAbilities();p.getInventory().selected=Math.max(0,Math.min(8,tag.getInt("SelectedItemSlot")));
    }
    public static WorldJournal load(CompoundTag tag) {
        var j = new WorldJournal(); j.active = tag.getBoolean("active"); j.map = tag.getCompound("map"); j.dayTime = tag.getLong("day");
        j.rain = tag.getBoolean("rain"); j.thunder = tag.getBoolean("thunder"); j.rainTime = tag.getInt("rainTime"); j.thunderTime = tag.getInt("thunderTime");
        for (var value : tag.getList("chunks",Tag.TAG_COMPOUND)) { var row=(CompoundTag)value; j.chunks.put(row.getLong("pos"),row.getCompound("data")); }
        for (String key : tag.getCompound("entities").getAllKeys()) j.entities.put(UUID.fromString(key),tag.getCompound("entities").getCompound(key));
        for (String key : tag.getCompound("players").getAllKeys()) j.players.put(UUID.fromString(key),tag.getCompound("players").getCompound(key));
        for (var value : tag.getList("created",Tag.TAG_STRING)) j.created.add(UUID.fromString(value.getAsString())); return j;
    }
    @Override public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("active",active); tag.put("map",map); tag.putLong("day",dayTime); tag.putBoolean("rain",rain); tag.putBoolean("thunder",thunder); tag.putInt("rainTime",rainTime); tag.putInt("thunderTime",thunderTime);
        var chunkList = new ListTag(); chunks.forEach((pos,data) -> { var row=new CompoundTag(); row.putLong("pos",pos); row.put("data",data); chunkList.add(row); }); tag.put("chunks",chunkList);
        var entityTag = new CompoundTag(); entities.forEach((id,data) -> entityTag.put(id.toString(),data)); tag.put("entities",entityTag);
        var playerTag = new CompoundTag(); players.forEach((id,data) -> playerTag.put(id.toString(),data)); tag.put("players",playerTag);
        var ids = new ListTag(); created.forEach(id -> ids.add(StringTag.valueOf(id.toString()))); tag.put("created",ids); return tag;
    }
}
