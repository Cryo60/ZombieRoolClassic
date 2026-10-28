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
    private static final String VERSION = "2";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation(Content.ID, "classic"), () -> VERSION, VERSION::equals, VERSION::equals);
    private static final Gson GSON = new Gson();
    public record Reload() {}
    public record Fire() {}
    public record Action(int kind) {}
    public record InventoryState(int flesh,int grenades,int progress){}
    public record State(boolean active, int wave, int enemies, int waitTicks, boolean fog, float near, float far) {}
    public record Manifest(String specs, int count, String kit) {}
    public record Asset(String path, byte[] data) {}
    public record KitRequest(String action,int slot,String value,byte[] png) {}
    public record Menu(String kind) {}
    public record KitMetadata(String json){}
    public static void register() {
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
            var context=c.get();context.enqueueWork(()->{var player=context.getSender();if(player!=null)try{TextureKit.request(player,p);}catch(Exception e){Match.tell(player,"Texture kit : "+e.getMessage());}});context.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(5,Menu.class,(p,b)->b.writeUtf(p.kind,160),b->new Menu(b.readUtf(160)),(p,c)->client(c,()->ClientHooks.menu(p.kind)),Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(6,Fire.class,(p,b)->{},b->new Fire(),(p,c)->{var context=c.get();context.enqueueWork(()->{var player=context.getSender();if(player!=null)GunItem.fire(player);});context.setPacketHandled(true);},Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(7,Action.class,(p,b)->b.writeVarInt(p.kind),b->new Action(b.readVarInt()),(p,c)->{var ctx=c.get();ctx.enqueueWork(()->{var player=ctx.getSender();if(player==null)return;switch(p.kind){case 0->Interaction.use(player,false);case 1->Interaction.use(player,true);case 2->Interaction.release(player);case 3->Interaction.grenade(player);}});ctx.setPacketHandled(true);},Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(8,InventoryState.class,(p,b)->{b.writeVarInt(p.flesh);b.writeVarInt(p.grenades);b.writeVarInt(p.progress);},b->new InventoryState(b.readVarInt(),b.readVarInt(),b.readVarInt()),(p,c)->client(c,()->{ClientState.flesh=p.flesh;ClientState.grenades=p.grenades;ClientState.progress=p.progress;}),Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(9,KitMetadata.class,(p,b)->b.writeUtf(p.json,131072),b->new KitMetadata(b.readUtf(131072)),(p,c)->client(c,()->ClientHooks.kitMetadata(p.json)),Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }
    private static void client(Supplier<net.minecraftforge.network.NetworkEvent.Context> supplier, Runnable work) {
        var context = supplier.get(); context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> work)); context.setPacketHandled(true);
    }
    public static void reload() { CHANNEL.sendToServer(new Reload()); }
    public static void fire(){CHANNEL.sendToServer(new Fire());}
    public static void action(int kind){CHANNEL.sendToServer(new Action(kind));}
    public static void inventory(ServerPlayer p){CHANNEL.send(PacketDistributor.PLAYER.with(()->p),new InventoryState(Loadout.wallet(p),Loadout.grenades(p),Interaction.progress(p)));}
    public static void kit(String action,int slot,String value,byte[] png) {CHANNEL.sendToServer(new KitRequest(action,slot,value,png));}
    public static void menu(ServerPlayer p,String kind){CHANNEL.send(PacketDistributor.PLAYER.with(()->p),new Menu(kind));}
    public static void kitMetadata(ServerPlayer p){CHANNEL.send(PacketDistributor.PLAYER.with(()->p),new KitMetadata(GSON.toJson(TextureKit.metadata(p.serverLevel()))));}
    public static void state(ServerPlayer p, Match match) {
        var map = ClassicMap.get(p.serverLevel());
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new State(match.active, match.wave, match.enemies.size() + match.remaining, match.intermission, map.fogEnabled, map.fogNear, map.fogFar));
    }
    public static void assets(ServerPlayer p) {
        var pack = Packs.get(p.serverLevel());
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Manifest(GSON.toJson(pack.custom.values()), pack.assets.size(),GSON.toJson(TextureKit.metadata(p.serverLevel()))));
        pack.assets.forEach((path,data) -> CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Asset(path,data)));
        state(p, Match.get(p.serverLevel()));
    }
}
