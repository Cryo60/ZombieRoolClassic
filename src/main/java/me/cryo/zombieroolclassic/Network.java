package me.cryo.zombieroolclassic;

import com.google.gson.Gson;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;
import java.util.*;
import java.util.function.Supplier;

public final class Network {
    private static final String VERSION = "9";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation(Content.ID, "classic"), () -> VERSION, VERSION::equals, VERSION::equals);
    private static final Gson GSON = new Gson();
    public record TrapSettings(net.minecraft.core.BlockPos pos,int channel,int price,int duration,int cooldown){}
    public record Reload() {}
    public record Fire() {}
    public record Action(int kind) {}
    public record InventoryState(int flesh,int grenades,int progress,boolean holding,net.minecraft.network.chat.Component prompt,int perks,int doublePoints,int instantKill,int iron,int carrot,int potato){}
    public record State(boolean active, int wave, int enemies, int waitTicks, boolean fog, float near, float far) {}
    public record Manifest(String specs, int count, String kit) {}
    public record Asset(String path, byte[] data) {}
    public record KitRequest(String action,int slot,String value,byte[] png) {}
    public record Menu(String kind) {}
    public record KitMetadata(String json){}
    public record ShopSettings(int container,net.minecraft.core.BlockPos pos,int price,String channels,int redstone){}
    public record SpawnerSettings(net.minecraft.core.BlockPos pos,String start,String stop){}
    public record CatalogItem(String id,int count){}
    public record PickConfigured(net.minecraft.core.BlockPos pos){}
    public static void register() {
        registerCreatorPackets();
        CHANNEL.registerMessage(14,TrapSettings.class,(p,b)->{b.writeBlockPos(p.pos);b.writeVarInt(p.channel);b.writeVarInt(p.price);b.writeVarInt(p.duration);b.writeVarInt(p.cooldown);},b->new TrapSettings(b.readBlockPos(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt()),(p,c)->{var ctx=c.get();ctx.enqueueWork(()->{var player=ctx.getSender();if(player!=null)try{Traps.configure(player,p.pos,p.channel,p.price,p.duration,p.cooldown);}catch(IllegalArgumentException ex){Match.tell(player,net.minecraft.network.chat.Component.translatable("zrc.trap.invalid"));}});ctx.setPacketHandled(true);},Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(0, Reload.class, (p,b) -> {}, b -> new Reload(), (p,c) -> {
            var context = c.get(); context.enqueueWork(() -> { var player = context.getSender(); if (player != null && !player.isSpectator()) GunItem.reload(player); }); context.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(1, State.class, (p,b) -> { b.writeBoolean(p.active); b.writeVarInt(p.wave); b.writeVarInt(p.enemies); b.writeVarInt(p.waitTicks); b.writeBoolean(p.fog); b.writeFloat(p.near); b.writeFloat(p.far); },
            b -> new State(b.readBoolean(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readBoolean(),b.readFloat(),b.readFloat()), (p,c) -> client(c, () -> ClientHooks.state(p)), Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(2, Manifest.class, (p,b) -> { b.writeUtf(p.specs, 65536); b.writeVarInt(p.count); b.writeUtf(p.kit,131072); }, b -> new Manifest(b.readUtf(65536), b.readVarInt(),b.readUtf(131072)),
            (p,c) -> client(c, () -> ClientHooks.manifest(p)), Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(3, Asset.class, (p,b) -> { b.writeUtf(p.path, 160); b.writeByteArray(p.data); }, b -> new Asset(b.readUtf(160), b.readByteArray(65536)),
            (p,c) -> client(c, () -> ClientHooks.asset(p)), Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(4,KitRequest.class,(p,b)->{b.writeUtf(p.action,16);b.writeVarInt(p.slot);b.writeUtf(p.value,160);b.writeByteArray(p.png);},b->new KitRequest(b.readUtf(16),b.readVarInt(),b.readUtf(160),b.readByteArray(65536)),(p,c)->{
            var context=c.get();context.enqueueWork(()->{var player=context.getSender();if(player!=null)try{TextureKit.request(player,p);}catch(Exception e){Match.tell(player,net.minecraft.network.chat.Component.literal("Texture kit: ").append(Text.of(e.getMessage()==null?"Error":e.getMessage())));}});context.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(5,Menu.class,(p,b)->b.writeUtf(p.kind,160),b->new Menu(b.readUtf(160)),(p,c)->client(c,()->ClientHooks.menu(p.kind)),Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(6,Fire.class,(p,b)->{},b->new Fire(),(p,c)->{var context=c.get();context.enqueueWork(()->{var player=context.getSender();if(player!=null)GunItem.fire(player);});context.setPacketHandled(true);},Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(7,Action.class,(p,b)->b.writeVarInt(p.kind),b->new Action(b.readVarInt()),(p,c)->{var ctx=c.get();ctx.enqueueWork(()->{var player=ctx.getSender();if(player==null)return;switch(p.kind){case 0->Interaction.use(player,false);case 1->Interaction.use(player,true);case 2->Interaction.release(player);case 3->Interaction.grenade(player);}});ctx.setPacketHandled(true);},Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(8,InventoryState.class,(p,b)->{b.writeVarInt(p.flesh);b.writeVarInt(p.grenades);b.writeVarInt(p.progress);b.writeBoolean(p.holding);b.writeComponent(p.prompt);b.writeVarInt(p.perks);b.writeVarInt(p.doublePoints);b.writeVarInt(p.instantKill);b.writeVarInt(p.iron);b.writeVarInt(p.carrot);b.writeVarInt(p.potato);},b->new InventoryState(b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readBoolean(),b.readComponent(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt()),(p,c)->client(c,()->{ClientState.flesh=p.flesh;ClientState.grenades=p.grenades;ClientState.progress=p.progress;ClientState.holding=p.holding;ClientState.prompt=p.prompt;ClientState.perks=p.perks;ClientState.doublePoints=p.doublePoints;ClientState.instantKill=p.instantKill;ClientState.iron=p.iron;ClientState.carrot=p.carrot;ClientState.potato=p.potato;}),Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(9,KitMetadata.class,(p,b)->b.writeUtf(p.json,131072),b->new KitMetadata(b.readUtf(131072)),(p,c)->client(c,()->ClientHooks.kitMetadata(p.json)),Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(10,ShopSettings.class,(p,b)->{b.writeVarInt(p.container);b.writeBlockPos(p.pos);b.writeVarInt(p.price);b.writeUtf(p.channels,128);b.writeVarInt(p.redstone);},b->new ShopSettings(b.readVarInt(),b.readBlockPos(),b.readVarInt(),b.readUtf(128),b.readVarInt()),(p,c)->{
            var ctx=c.get();ctx.enqueueWork(()->{var player=ctx.getSender();if(player==null||!(player.containerMenu instanceof ShopMenu menu)||menu.containerId!=p.container||!menu.pos.equals(p.pos)||!menu.stillValid(player)||p.price<0||p.price>100000||p.redstone<0||p.redstone>2)return;
                try{Channels.parse(p.channels);if(!(player.serverLevel().getBlockEntity(p.pos) instanceof ShopBlock.Data shop))return;
                    var positions=menu.weapon?java.util.List.of(p.pos):ShopBlock.connected(player.serverLevel(),p.pos);if(positions.size()>4096){Match.tell(player,"Obstacle trop grand (4096 blocs maximum).");return;}
                    for(var target:positions)if(player.serverLevel().getBlockEntity(target) instanceof ShopBlock.Data member){member.price=p.price;member.channels=p.channels;member.redstoneMode=p.redstone;member.emitting=false;if(menu.weapon)member.item=menu.selected();member.setChanged();player.serverLevel().updateNeighborsAt(target,member.getBlockState().getBlock());}
                    player.closeContainer();
                }catch(IllegalArgumentException ex){Match.tell(player,"Canaux invalides");}
            });ctx.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }
    private static void registerCreatorPackets(){
        CHANNEL.registerMessage(13,PickConfigured.class,(p,b)->b.writeBlockPos(p.pos),b->new PickConfigured(b.readBlockPos()),(p,c)->{var ctx=c.get();ctx.enqueueWork(()->{var player=ctx.getSender();if(player!=null)ConfiguredBlocks.pick(player,p.pos);});ctx.setPacketHandled(true);},Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(11,SpawnerSettings.class,(p,b)->{b.writeBlockPos(p.pos);b.writeUtf(p.start,128);b.writeUtf(p.stop,128);},b->new SpawnerSettings(b.readBlockPos(),b.readUtf(128),b.readUtf(128)),(p,c)->{
            var context=c.get();context.enqueueWork(()->{var player=context.getSender();if(player==null||!player.isCreative()||!player.hasPermissions(2)||Match.get(player.serverLevel()).active||player.distanceToSqr(p.pos.getX()+.5,p.pos.getY()+.5,p.pos.getZ()+.5)>64||!(player.level().getBlockState(p.pos).getBlock() instanceof MarkerBlock))return;try{Channels.configure(player.serverLevel(),p.pos,p.start,p.stop);}catch(IllegalArgumentException ex){Match.tell(player,Text.of("Canaux invalides").copy().append(": ").append(Text.of(ex.getMessage()==null?"Error":ex.getMessage())));}});context.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(12,CatalogItem.class,(p,b)->{b.writeUtf(p.id,128);b.writeVarInt(p.count);},b->new CatalogItem(b.readUtf(128),b.readVarInt()),(p,c)->{
            var context=c.get();context.enqueueWork(()->{var player=context.getSender();if(player==null||!player.isCreative()||Match.get(player.serverLevel()).active)return;if(p.id.startsWith("gun:")){String gun=p.id.substring(4);if(!Packs.get(player.serverLevel()).custom.containsKey(gun))return;var stack=GunItem.stack(gun);GunItem.prepare(player.serverLevel(),stack);player.getInventory().add(stack);player.inventoryMenu.broadcastChanges();return;}var id=ResourceLocation.tryParse(p.id);if(id==null||!id.getNamespace().equals(Content.ID))return;var item=net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(id);if(item==null||item==net.minecraft.world.item.Items.AIR)return;var stack=new net.minecraft.world.item.ItemStack(item,Math.max(1,Math.min(p.count,item.getMaxStackSize())));GunItem.prepare(player.serverLevel(),stack);player.getInventory().add(stack);player.inventoryMenu.broadcastChanges();});context.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }
    private static void client(Supplier<net.minecraftforge.network.NetworkEvent.Context> supplier, Runnable work) {
        var context = supplier.get(); context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> work)); context.setPacketHandled(true);
    }
    public static void trap(net.minecraft.core.BlockPos pos,int channel,int price,int duration,int cooldown){CHANNEL.sendToServer(new TrapSettings(pos,channel,price,duration,cooldown));}
    public static void reload() { CHANNEL.sendToServer(new Reload()); }
    public static void spawner(net.minecraft.core.BlockPos pos,String start,String stop){CHANNEL.sendToServer(new SpawnerSettings(pos,start,stop));}
    public static void pickConfigured(net.minecraft.core.BlockPos pos){CHANNEL.sendToServer(new PickConfigured(pos));}
    public static void catalog(String id,int count){CHANNEL.sendToServer(new CatalogItem(id,count));}
    public static void fire(){CHANNEL.sendToServer(new Fire());}
    public static void action(int kind){CHANNEL.sendToServer(new Action(kind));}
    public static void shop(int container,net.minecraft.core.BlockPos pos,int price,String channels,int redstone){CHANNEL.sendToServer(new ShopSettings(container,pos,price,channels,redstone));}
    public static void inventory(ServerPlayer p){CHANNEL.send(PacketDistributor.PLAYER.with(()->p),new InventoryState(Loadout.wallet(p),Loadout.grenades(p),Interaction.progress(p),Interaction.holding(p),Interaction.prompt(p),Perks.mask(p),Bonuses.remaining(p.serverLevel(),Bonuses.Kind.DOUBLE_POINTS),Bonuses.remaining(p.serverLevel(),Bonuses.Kind.INSTANT_KILL),Loadout.data(p).getInt("iron"),Loadout.data(p).getInt("carrot"),Loadout.data(p).getInt("potato")));}
    public static void kit(String action,int slot,String value,byte[] png) {CHANNEL.sendToServer(new KitRequest(action,slot,value,png));}
    public static void menu(ServerPlayer p,String kind){CHANNEL.send(PacketDistributor.PLAYER.with(()->p),new Menu(kind));}
    public static void kitMetadata(ServerPlayer p){CHANNEL.send(PacketDistributor.PLAYER.with(()->p),new KitMetadata(GSON.toJson(TextureKit.metadata(p.serverLevel()))));}
    public static void state(ServerPlayer p, Match match) {
        var map = ClassicMap.get(p.serverLevel());
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new State(match.active, match.wave, match.enemies.size() + match.remaining, match.intermission, map.fogEnabled, map.fogNear, map.fogFar));
    }
    public static void assets(ServerPlayer p) {
        var pack = Packs.get(p.serverLevel());
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Manifest(GSON.toJson(pack.definitions.values()), pack.assets.size(),GSON.toJson(TextureKit.metadata(p.serverLevel()))));
        pack.assets.forEach((path,data) -> CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Asset(path,data)));
        state(p, Match.get(p.serverLevel()));
    }
}
