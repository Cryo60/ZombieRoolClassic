package me.cryo.zombieroolclassic;

import com.google.gson.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.fml.loading.FMLPaths;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;

public final class Packs {
    private static final Map<ServerLevel, Packs> LOADED = new WeakHashMap<>();
    public final Map<String,GunSpec> definitions=new LinkedHashMap<>(GunSpec.BUILTIN);
    public final Map<String, GunSpec> custom = new LinkedHashMap<>();
    public final Map<String, byte[]> assets = new LinkedHashMap<>();
    public static Packs get(ServerLevel level) { return LOADED.computeIfAbsent(level, Packs::load); }
    public static void clear() { LOADED.clear(); }
    public static void reload(ServerLevel level) {
        LOADED.put(level, load(level)); LuaScripts.reload(level);
        for (var player : level.players()) Network.assets(player);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new me.cryo.zombieroolclassic.api.ClassicEvents.PacksReloaded(level,get(level).custom.size()));
    }
    public static byte[] png(Path file, boolean gun) throws IOException {
        if (Files.isSymbolicLink(file) || Files.size(file) > 65536) throw new IOException("PNG trop grand ou lien symbolique");
        byte[] bytes = Files.readAllBytes(file); validatePng(bytes, gun); return bytes;
    }
    /** Import a nearly square tile without stretching its pixel art or changing the source file. */
    public static byte[] textureImport(Path file) throws IOException {
        if(Files.isSymbolicLink(file)||Files.size(file)>65536)throw new IOException("PNG trop grand ou lien symbolique");
        return textureImport(Files.readAllBytes(file));
    }
    public static byte[] textureImport(byte[] bytes) throws IOException {
        if(bytes.length>=33&&bytes.length<=65536&&ByteBuffer.wrap(bytes).getLong()==0x89504E470D0A1A0AL){
            var header=ByteBuffer.wrap(bytes);int width=header.getInt(16),height=header.getInt(20);
            if((width==16||width==32||width==64)&&height==width-1){
                var image=javax.imageio.ImageIO.read(new ByteArrayInputStream(bytes));
                if(image==null||image.getWidth()!=width||image.getHeight()!=height)throw new IOException("PNG illisible");
                var tile=new java.awt.image.BufferedImage(width,width,java.awt.image.BufferedImage.TYPE_INT_ARGB);
                for(int y=0;y<width;y++)for(int x=0;x<width;x++)tile.setRGB(x,y,image.getRGB(x,Math.min(y,height-1)));
                var output=new ByteArrayOutputStream();javax.imageio.ImageIO.write(tile,"png",output);bytes=output.toByteArray();
            }
        }
        validatePng(bytes,false);return bytes;
    }
    public static void validatePng(byte[] bytes, boolean gun) throws IOException {
        if (bytes.length < 33 || bytes.length > 65536 || ByteBuffer.wrap(bytes).getLong() != 0x89504E470D0A1A0AL) throw new IOException("PNG invalide");
        var data = ByteBuffer.wrap(bytes); int width = data.getInt(16), height = data.getInt(20);
        if (gun ? width != 16 || height != 16 : (width != 16 && width != 32 && width != 64) || height < width || height % width != 0 || height > width*64) throw new IOException(gun ? "Les armes doivent mesurer exactement 16x16" : "Texture 16, 32 ou 64 pixels, 64 frames maximum");
        // Decode as well: a forged IHDR must not masquerade as a valid asset.
        var decoded = javax.imageio.ImageIO.read(new ByteArrayInputStream(bytes));
        if (decoded == null || decoded.getWidth() != width || decoded.getHeight() != height) throw new IOException("PNG illisible");
    }
    public static boolean safeId(String name) { return name != null && name.matches("[a-z0-9_]{1,48}"); }
    private static Packs load(ServerLevel level) {
        var result = new Packs(); Path root = ClassicMap.folder(level);
        try {
            Files.createDirectories(root.resolve("guns/textures")); Files.createDirectories(root.resolve("texture_kit")); Files.createDirectories(root.resolve("scripts"));
            exportPresets();
            exportWeapons(root.resolve("guns"));
            try (var stream = Files.list(root.resolve("guns"))) {
                var files = stream.filter(p -> p.getFileName().toString().endsWith(".json") && !Files.isSymbolicLink(p)).sorted().limit(64+GunSpec.BUILTIN.size()).toList();
                var seen=new HashSet<String>();
                for (Path file : files) try {
                    if (Files.size(file) > 16384) throw new IOException("Définition trop grande");
                    var json = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                    String id = json.get("id").getAsString();
                    if(!safeId(id)||!seen.add(id))throw new IOException("Identité réservée ou dupliquée");
                    var builtin=GunSpec.BUILTIN.get(id);int model=builtin==null?result.custom.size()+1:0;
                    if(builtin==null&&result.custom.size()>=64)throw new IOException("64 armes personnalisées maximum");
                    var spec=readWeapon(json,builtin,model);
                    if(builtin==null){byte[] texture=png(root.resolve("guns/textures/"+id+".png"),true);result.custom.put(id,spec);result.assets.put("textures/item/pack_"+model+".png",texture);}
                    result.definitions.put(id,spec);
                } catch (Exception e) { com.mojang.logging.LogUtils.getLogger().warn("Classic refuse le pack {} : {}", file.getFileName(), e.getMessage()); }
            }
            for (int slot = 0; slot < Content.TEXTURE_SLOTS; slot++) {
                Path file = root.resolve("texture_kit/slot_" + slot + ".png");
                if (Files.isRegularFile(file)) try { result.assets.put("textures/block/texture_" + slot + ".png", png(file, false)); }
                catch (IOException e) { com.mojang.logging.LogUtils.getLogger().warn("Texture kit slot {} : {}", slot, e.getMessage()); }
            }
        } catch (IOException e) { com.mojang.logging.LogUtils.getLogger().error("Impossible de charger les packs Classic", e); }
        return result;
    }
    public static GunSpec readWeapon(JsonObject json,GunSpec fallback,int model){
        String id=json.get("id").getAsString(),action=string(json,"action",fallback==null?"hitscan":fallback.action());
        float damage=number(json,"damage",fallback==null?6:fallback.damage());
        var defaults=new GunSpec(id,string(json,"name",fallback==null?id:fallback.name()),action,damage,integer(json,"cooldown",fallback==null?8:fallback.cooldown()),integer(json,"magazine",fallback==null?8:fallback.magazine()),integer(json,"reload_ticks",fallback==null?30:fallback.reloadTicks()),number(json,"range",fallback==null?48:fallback.range()),number(json,"spread",fallback==null?1:fallback.spread()),json.has("automatic")?json.get("automatic").getAsBoolean():fallback!=null&&fallback.automatic(),model);
        return new GunSpec(id,defaults.name(),action,damage,defaults.cooldown(),defaults.magazine(),defaults.reloadTicks(),defaults.range(),defaults.spread(),defaults.automatic(),model,string(json,"category",fallback==null?defaults.category():fallback.category()),integer(json,"burst",fallback==null?defaults.burstLength():fallback.burstLength()),number(json,"splash_damage",fallback==null?defaults.splashDamage():fallback.splashDamage()),number(json,"splash_radius",fallback==null?defaults.splashRadius():fallback.splashRadius()));
    }
    public static void exportWeapons(Path directory)throws IOException{
        Files.createDirectories(directory);
        var gson=new GsonBuilder().setPrettyPrinting().create();
        for(var spec:GunSpec.BUILTIN.values()){
            Path file=directory.resolve(spec.id()+".json");if(Files.exists(file))continue;
            var json=new JsonObject();json.addProperty("id",spec.id());json.addProperty("name",spec.name());json.addProperty("category",spec.category());json.addProperty("action",spec.action());json.addProperty("damage",spec.damage());json.addProperty("cooldown",spec.cooldown());json.addProperty("magazine",spec.magazine());json.addProperty("reload_ticks",spec.reloadTicks());json.addProperty("range",spec.range());json.addProperty("spread",spec.spread());json.addProperty("automatic",spec.automatic());json.addProperty("burst",spec.burstLength());json.addProperty("splash_damage",spec.splashDamage());json.addProperty("splash_radius",spec.splashRadius());
            Files.writeString(file,gson.toJson(json)+System.lineSeparator(),java.nio.charset.StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW);
        }
    }
    private static String string(JsonObject json, String key, String fallback) { return json.has(key) ? json.get(key).getAsString() : fallback; }
    private static float number(JsonObject json, String key, float fallback) { return json.has(key) ? json.get(key).getAsFloat() : fallback; }
    private static int integer(JsonObject json, String key, int fallback) { return json.has(key) ? json.get(key).getAsInt() : fallback; }
    public static void installTexture(ServerLevel level, int slot, String file) throws IOException {
        if (slot < 0 || slot >= Content.TEXTURE_SLOTS || !file.matches("[a-zA-Z0-9_./-]{1,160}") || file.contains("..")) throw new IOException("Chemin ou slot invalide");
        Path base = FMLPaths.CONFIGDIR.get().resolve(Content.ID).resolve("presets").toAbsolutePath().normalize();
        Path source = base.resolve(file).normalize();
        if (!source.startsWith(base) || !source.toRealPath().startsWith(base.toRealPath())) throw new IOException("Texture hors des presets");
        byte[] bytes = png(source, false);
        Path output = ClassicMap.folder(level).resolve("texture_kit/slot_" + slot + ".png"); Files.createDirectories(output.getParent()); Files.write(output, bytes);
        reload(level);
    }
    public static void exportPresets() throws IOException {
        Path base = FMLPaths.CONFIGDIR.get().resolve(Content.ID).resolve("presets/zombierool"); Files.createDirectories(base);
        try (var index = Packs.class.getResourceAsStream("/assets/" + Content.ID + "/presets/zombierool/index.json")) {
            if (index == null) return;
            for (var entry : JsonParser.parseReader(new InputStreamReader(index, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonArray()) {
                String name = entry.getAsString(); if (!name.matches("[a-zA-Z0-9_-]+\\.png")) continue;
                Path output = base.resolve(name); if (Files.exists(output)) continue;
                try (var input = Packs.class.getResourceAsStream("/assets/" + Content.ID + "/presets/zombierool/" + name)) {
                    if (input != null) Files.copy(input, output);
                }
            }
        }
    }
}
