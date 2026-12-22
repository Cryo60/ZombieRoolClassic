package me.cryo.zombieroolclassic;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.SoundType;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.ForgeRegistries;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public final class TextureKit {
    /** Door atlases contain top then bottom; two rows form one complete door frame. */
    public static int doorRow(int width,int height,int frame,boolean bottom){return height>=width*2?(Math.floorMod(frame,Math.max(1,height/(width*2)))*2+(bottom?1:0))*width:0;}
    public static int importSlot(String[] names,String name){for(int i=0;i<names.length;i++)if(name.equals(names[i]))return i;for(int i=0;i<names.length;i++)if(names[i]==null||names[i].isBlank())return i;return -1;}

    public static int textureSlot(Item item){var id=ForgeRegistries.ITEMS.getKey(item);if(id==null||!id.getNamespace().equals(Content.ID)||!id.getPath().matches("texture_[0-9]+(?:_.*)?"))return -1;return Integer.parseInt(id.getPath().split("_")[1]);}
    public static boolean registeredTexture(Item item){int slot=textureSlot(item);return slot>=0&&slot<ClientState.kit.names().length&&ClientState.kit.names()[slot]!=null&&!ClientState.kit.names()[slot].isBlank();}
    public static ItemStack catalogStack(Item item){var stack=new ItemStack(item);if(registeredTexture(item)){var path=ForgeRegistries.ITEMS.getKey(item).getPath();int slot=textureSlot(item);String shape=path.substring(("texture_"+slot).length());stack.setHoverName(net.minecraft.network.chat.Component.literal(ClientState.kit.names()[slot]+(shape.isEmpty()?"":" · "+shape.substring(1))));}return stack;}
    public static final List<String> SHAPES=List.of("cube","stairs","slab","fence","wall","pane","door","head","water","item");
    public static final Map<String,SoundType> SOUNDS=new LinkedHashMap<>();
    static {
        SOUNDS.put("stone",SoundType.STONE); SOUNDS.put("wood",SoundType.WOOD); SOUNDS.put("gravel",SoundType.GRAVEL); SOUNDS.put("grass",SoundType.GRASS);
        SOUNDS.put("metal",SoundType.METAL); SOUNDS.put("glass",SoundType.GLASS); SOUNDS.put("wool",SoundType.WOOL); SOUNDS.put("sand",SoundType.SAND);
        SOUNDS.put("snow",SoundType.SNOW); SOUNDS.put("mud",SoundType.MUD); SOUNDS.put("deepslate",SoundType.DEEPSLATE); SOUNDS.put("netherrack",SoundType.NETHERRACK);
        SOUNDS.put("amethyst",SoundType.AMETHYST); SOUNDS.put("slime",SoundType.SLIME_BLOCK); SOUNDS.put("honey",SoundType.HONEY_BLOCK); SOUNDS.put("moss",SoundType.MOSS);
        SOUNDS.put("sculk",SoundType.SCULK); SOUNDS.put("cherry_wood",SoundType.CHERRY_WOOD); SOUNDS.put("nether_wood",SoundType.NETHER_WOOD);
        SOUNDS.put("bamboo",SoundType.BAMBOO_WOOD); SOUNDS.put("copper",SoundType.COPPER); SOUNDS.put("tuff",SoundType.TUFF); SOUNDS.put("basalt",SoundType.BASALT);
        SOUNDS.put("lantern",SoundType.LANTERN); SOUNDS.put("anvil",SoundType.ANVIL); SOUNDS.put("wet_grass",SoundType.WET_GRASS);
    }
    public record Metadata(String[] names,String[] sounds,float[] opacity,List<String> catalog) {}
    public static Metadata metadata(ServerLevel level) {
        var map=ClassicMap.get(level); var names=new TreeSet<String>();
        try {
            Packs.exportPresets();
            Path presets=FMLPaths.CONFIGDIR.get().resolve(Content.ID).resolve("presets");
            try(var input=TextureKit.class.getResourceAsStream("/assets/"+Content.ID+"/presets/zombierool/index.json")){if(input!=null)for(var entry:com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(input,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonArray())names.add("zombierool/"+entry.getAsString());}
            Path world=ClassicMap.folder(level).resolve("texture_kit/catalog"); Files.createDirectories(world);
            try(var walk=Files.walk(world)) { walk.filter(Files::isRegularFile).filter(p->p.toString().endsWith(".png")&&!Files.isSymbolicLink(p)).limit(1024).forEach(p->names.add("world/"+world.relativize(p).toString().replace('\\','/'))); }
        } catch(IOException e) { com.mojang.logging.LogUtils.getLogger().warn("Catalogue texture kit",e); }
        return new Metadata(map.textureNames.clone(),map.textureSounds.clone(),map.textureOpacity.clone(),List.copyOf(names));
    }
    public static SoundType sound(net.minecraft.world.level.BlockGetter getter,int slot) {
        String id=getter instanceof ServerLevel level ? ClassicMap.get(level).textureSounds[slot] : ClientState.kit.sounds()[slot];
        return SOUNDS.getOrDefault(id,SoundType.STONE);
    }
    private static Path safe(Path base,String name) throws IOException {
        if(name==null || !name.matches("[a-zA-Z0-9_./-]{1,160}") || name.contains("..") || name.startsWith("/")) throw new IOException("Nom de dossier invalide");
        base=base.toAbsolutePath().normalize(); Path output=base.resolve(name).normalize();
        if(!output.startsWith(base))throw new IOException("Chemin hors du catalogue");
        for(Path part=output;part!=null&&part.startsWith(base);part=part.getParent()) if(Files.isSymbolicLink(part))throw new IOException("Lien symbolique interdit");
        return output;
    }
    public static void apply(ServerLevel level,int slot,String name) throws IOException {
        checkSlot(slot); Path source;
        if(name.startsWith("world/"))source=safe(ClassicMap.folder(level).resolve("texture_kit/catalog"),name.substring(6));
        else source=safe(FMLPaths.CONFIGDIR.get().resolve(Content.ID).resolve("presets"),name);
        byte[] png=Packs.png(source,false);
        Path target=ClassicMap.folder(level).resolve("texture_kit/slot_"+slot+".png"); Files.createDirectories(target.getParent()); Files.write(target,png);
        var map=ClassicMap.get(level);map.textureNames[slot]=name;map.setDirty();Packs.reload(level);
    }
    public static void upload(ServerLevel level,int slot,String name,byte[] bytes) throws IOException {
        checkSlot(slot);Packs.validatePng(bytes,false);
        Path target=safe(ClassicMap.folder(level).resolve("texture_kit/catalog"),name.endsWith(".png")?name:name+".png");Files.createDirectories(target.getParent());Files.write(target,bytes);
        String relative=ClassicMap.folder(level).resolve("texture_kit/catalog").toAbsolutePath().normalize().relativize(target).toString().replace('\\','/');apply(level,slot,"world/"+relative);
    }
    public static void folder(ServerLevel level,String name) throws IOException { Files.createDirectories(safe(ClassicMap.folder(level).resolve("texture_kit/catalog"),name)); }
    public static void move(ServerLevel level,int slot,String folder) throws IOException {
        checkSlot(slot);String name=ClassicMap.get(level).textureNames[slot];if(name.isEmpty())throw new IOException("Slot vide");
        Path root=ClassicMap.folder(level).resolve("texture_kit/catalog");String leaf=name.substring(name.lastIndexOf('/')+1);String next=folder.isBlank()?leaf:folder+"/"+leaf;
        Path target=safe(root,next); if(Files.exists(target))throw new IOException("Texture déjà existante");
        byte[] bytes=Packs.png(ClassicMap.folder(level).resolve("texture_kit/slot_"+slot+".png"),false);Files.createDirectories(target.getParent());Files.write(target,bytes);
        if(name.startsWith("world/")) {
            Path source=safe(root,name.substring(6));
            if(!source.equals(target))Files.deleteIfExists(source);
            var map=ClassicMap.get(level);for(int i=0;i<32;i++)if(map.textureNames[i].equals(name))map.textureNames[i]="world/"+next;
        }
        apply(level,slot,"world/"+next);
    }
    public static void give(ServerPlayer player,int slot,String shape) {
        checkSlot(slot);if(!SHAPES.contains(shape))throw new IllegalArgumentException("Forme inconnue");
        String id="texture_"+slot+(shape.equals("cube")?"":shape.equals("water")?"_bucket":"_"+shape);
        Item item=ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(Content.ID,id));if(item==null||item==Items.AIR)throw new IllegalArgumentException("Forme indisponible");
        var stack=new ItemStack(item,shape.equals("water")?1:64);if(Payment.room(player,stack))player.getInventory().add(stack);
    }
    public static void checkSlot(int slot) { if(slot<0||slot>=32)throw new IllegalArgumentException("Slot 0..31 requis"); }
    public static void request(ServerPlayer player,Network.KitRequest p) throws IOException {
        if(!player.hasPermissions(2)||!player.isCreative()||Match.get(player.serverLevel()).active) return;
        long now=player.level().getGameTime();var data=player.getPersistentData();long clock=data.getLong("ClassicEditClock");
        int count=now==clock?data.getInt("ClassicEditCount")+1:1;if(count>16)return;data.putLong("ClassicEditClock",now);data.putInt("ClassicEditCount",count);
        var level=player.serverLevel();checkSlot(p.slot());var map=ClassicMap.get(level);
        switch(p.action()) {
            case "open" -> { Network.kitMetadata(player);Network.menu(player,"kit"); }
            case "apply" -> apply(level,p.slot(),p.value());
            case "upload" -> upload(level,p.slot(),p.value(),p.png());
            case "give" -> give(player,p.slot(),p.value());
            case "mkdir" -> {folder(level,p.value());Network.assets(player);}
            case "move" -> move(level,p.slot(),p.value());
            case "sound" -> {if(!SOUNDS.containsKey(p.value()))throw new IOException("Son inconnu");map.textureSounds[p.slot()]=p.value();map.setDirty();Network.assets(player);}
            case "opacity" -> {float value=Float.parseFloat(p.value());if(!Float.isFinite(value)||value<0||value>1)throw new IOException("Opacité 0..1 requise");map.textureOpacity[p.slot()]=value;map.setDirty();Packs.reload(level);}
            default -> throw new IOException("Action inconnue");
        }
    }
}
