package me.cryo.zombieroolclassic;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.LevelResource;
import java.nio.file.Path;
import java.util.*;

public final class ClassicMap extends SavedData {
    public final Map<String, Set<BlockPos>> markers = new HashMap<>();
    public final Map<BlockPos, CompoundTag> restore = new LinkedHashMap<>();
    public final Map<BlockPos,CompoundTag> spawnerChannels=new LinkedHashMap<>();
    public final Set<BlockPos> mysteryLocations=new LinkedHashSet<>();
    public float fogNear = 8, fogFar = 64;
    public boolean fogEnabled;
    public int boxPrice = 10, punchPrice = 50;
    public final Map<String,Integer> perkPrices=new LinkedHashMap<>();
    public final String[] textureNames = new String[32], textureSounds = new String[32];
    public final float[] textureOpacity = new float[32];
    public ClassicMap() { Arrays.fill(textureNames,""); Arrays.fill(textureSounds,"stone"); Arrays.fill(textureOpacity,1); }
    public static ClassicMap get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(ClassicMap::load, ClassicMap::new, "zombierool_classic");
    }
    public static Path folder(ServerLevel level) {
        return level.getServer().getWorldPath(LevelResource.ROOT).resolve(Content.ID);
    }
    public Set<BlockPos> positions(String kind) { return markers.computeIfAbsent(kind, k -> new LinkedHashSet<>()); }
    public void refreshMarkers(ServerLevel level){
        for(var holder:((me.cryo.zombieroolclassic.mixin.ChunkMapAccess)level.getChunkSource().chunkMap).classic$chunks()){
            var chunk=holder.getTickingChunk();if(chunk==null)continue;var chunkPos=chunk.getPos();
            for(var kind:List.of("player","zombie","spider"))positions(kind).removeIf(pos->new net.minecraft.world.level.ChunkPos(pos).equals(chunkPos));
            var sections=chunk.getSections();
            for(int section=0;section<sections.length;section++)if(sections[section].maybeHas(s->s.getBlock() instanceof MarkerBlock)){
                int yBase=level.getSectionYFromSectionIndex(section)*16;
                for(int y=0;y<16;y++)for(int x=0;x<16;x++)for(int z=0;z<16;z++)if(sections[section].getBlockState(x,y,z).getBlock() instanceof MarkerBlock marker)positions(marker.kind).add(new BlockPos(chunkPos.getMinBlockX()+x,yBase+y,chunkPos.getMinBlockZ()+z));
            }
        }setDirty();
    }
    public void marker(String kind, BlockPos pos, boolean add) {
        if (add) positions(kind).add(pos.immutable()); else positions(kind).remove(pos);
        setDirty();
    }
    public static ClassicMap load(CompoundTag tag) {
        var data = new ClassicMap();
        var prices=tag.getCompound("perkPrices");for(var kind:Perks.Kind.values())if(prices.contains(kind.id))data.perkPrices.put(kind.id,Math.max(0,Math.min(100000,prices.getInt(kind.id))));
        for(var entry:tag.getList("channels",Tag.TAG_COMPOUND)){var row=(CompoundTag)entry;data.spawnerChannels.put(BlockPos.of(row.getLong("pos")),row.getCompound("data"));}
        for(var entry:tag.getList("boxes",Tag.TAG_LONG))data.mysteryLocations.add(BlockPos.of(((LongTag)entry).getAsLong()));
        for (String kind : List.of("player", "zombie", "spider")) {
            for (Tag entry : tag.getList(kind, Tag.TAG_LONG)) data.positions(kind).add(BlockPos.of(((LongTag)entry).getAsLong()));
        }
        for (Tag value : tag.getList("restore", Tag.TAG_COMPOUND)) {
            var entry = (CompoundTag)value; data.restore.put(BlockPos.of(entry.getLong("pos")), entry.getCompound("block"));
        }
        if (tag.contains("fogFar")) { data.fogNear = tag.getFloat("fogNear"); data.fogFar = tag.getFloat("fogFar"); }
        data.fogEnabled = tag.getBoolean("fogEnabled");
        if (tag.contains("boxPrice")) data.boxPrice = Math.max(0, tag.getInt("boxPrice"));
        if (tag.contains("punchPrice")) data.punchPrice = Math.max(0, tag.getInt("punchPrice"));
        for (int i=0;i<32;i++) { var slot=tag.getCompound("texture_"+i); if(slot.isEmpty())continue; data.textureNames[i]=slot.getString("name"); data.textureSounds[i]=slot.getString("sound"); data.textureOpacity[i]=Math.max(0,Math.min(1,slot.getFloat("opacity"))); }
        return data;
    }
    @Override public CompoundTag save(CompoundTag tag) {
        var prices=new CompoundTag();perkPrices.forEach(prices::putInt);tag.put("perkPrices",prices);
        var channels=new ListTag();spawnerChannels.forEach((pos,data)->{var row=new CompoundTag();row.putLong("pos",pos.asLong());row.put("data",data);channels.add(row);});tag.put("channels",channels);
        var boxes=new ListTag();mysteryLocations.forEach(pos->boxes.add(LongTag.valueOf(pos.asLong())));tag.put("boxes",boxes);
        markers.forEach((kind, positions) -> { var list = new ListTag(); positions.forEach(p -> list.add(LongTag.valueOf(p.asLong()))); tag.put(kind, list); });
        var list = new ListTag(); restore.forEach((pos, block) -> { var entry = new CompoundTag(); entry.putLong("pos", pos.asLong()); entry.put("block", block.copy()); list.add(entry); }); tag.put("restore", list);
        tag.putFloat("fogNear", fogNear); tag.putFloat("fogFar", fogFar); tag.putBoolean("fogEnabled", fogEnabled);
        tag.putInt("boxPrice", boxPrice); tag.putInt("punchPrice", punchPrice);
        for(int i=0;i<32;i++) { var slot=new CompoundTag(); slot.putString("name",textureNames[i]); slot.putString("sound",textureSounds[i]); slot.putFloat("opacity",textureOpacity[i]); tag.put("texture_"+i,slot); }
        return tag;
    }
    public void remember(ServerLevel level, BlockPos pos) {
        remember(level.getChunkAt(pos),pos);
    }
    public void remember(net.minecraft.world.level.chunk.LevelChunk chunk,BlockPos pos){
        if (restore.containsKey(pos)) return;
        var tag = new CompoundTag(); tag.put("state", NbtUtils.writeBlockState(chunk.getBlockState(pos)));
        var entity = chunk.getBlockEntity(pos); if (entity != null) tag.put("entity", entity.saveWithFullMetadata());
        restore.put(pos.immutable(), tag); setDirty();
    }
    public void restoreBlocks(ServerLevel level) {
        // Copy: replacing marker blocks can update the marker catalogue.
        for (var entry : List.copyOf(restore.entrySet())) {
            level.setBlockAndUpdate(entry.getKey(), NbtUtils.readBlockState(level.holderLookup(net.minecraft.core.registries.Registries.BLOCK), entry.getValue().getCompound("state")));
            var entity = level.getBlockEntity(entry.getKey());
            if (entity != null && entry.getValue().contains("entity")) { entity.load(entry.getValue().getCompound("entity")); entity.setChanged(); }
        }
        restore.clear(); setDirty();
    }
}
