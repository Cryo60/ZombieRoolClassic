package me.cryo.zombieroolclassic;

import com.google.gson.Gson;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.*;
import net.minecraft.server.packs.repository.*;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import org.lwjgl.glfw.GLFW;
import java.nio.file.*;
import java.util.*;

@Mod.EventBusSubscriber(modid = Content.ID, value = Dist.CLIENT)
public final class ClientHooks {
    private static final KeyMapping RELOAD = new KeyMapping("key.zombierool_classic.reload", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.zombierool_classic");
    private static final KeyMapping MENU = new KeyMapping("key.zombierool_classic.menu",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_K,"key.categories.zombierool_classic");
    private static final KeyMapping INTERACT=new KeyMapping("key.zombierool_classic.interact",net.minecraftforge.client.settings.KeyConflictContext.IN_GAME,InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_F,"key.categories.zombierool_classic");
    private static final KeyMapping GRENADE=new KeyMapping("key.zombierool_classic.grenade",net.minecraftforge.client.settings.KeyConflictContext.IN_GAME,InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_G,"key.categories.zombierool_classic");
    private static boolean wasInteracting;
    private static final Path PACK = FMLPaths.CONFIGDIR.get().resolve(Content.ID).resolve("world-pack");
    private static final Set<String> RECEIVED = new HashSet<>();
    private static int expected;
    private static long nextShot;
    private static boolean attackHeld;
    private static ClassicMusic music;
    private static final Map<String,byte[]> ORIGINAL_ASSETS=new HashMap<>();
    public static byte[] texture(int slot){return ORIGINAL_ASSETS.get("textures/block/texture_"+slot+".png");}
    public static void kitMetadata(String json){ClientState.kit=new Gson().fromJson(json,TextureKit.Metadata.class);if(Minecraft.getInstance().screen instanceof LegacyMenus.Kit kit)kit.refresh();}
    public static void menu(String kind){var mc=Minecraft.getInstance();if(kind.equals("kit"))mc.setScreen(new LegacyMenus.Kit(mc.screen));else if(kind.startsWith("shop:"))mc.setScreen(new LegacyMenus.Shop(mc.screen,kind));else if(kind.startsWith("spawner:"))mc.setScreen(new LegacyMenus.Spawner(mc.screen,kind));else mc.setScreen(new LegacyMenus(mc.screen));}
    public static void state(Network.State p) {
        ClientState.active = p.active(); ClientState.wave = p.wave(); ClientState.enemies = p.enemies(); ClientState.wait = p.waitTicks();
        ClientState.fog = p.fog(); ClientState.near = p.near(); ClientState.far = p.far();
    }
    public static void manifest(Network.Manifest p) {
        try {
            if (p.count() < 0 || p.count() > 96) return;
            expected = p.count(); RECEIVED.clear(); ClientState.guns.clear(); ORIGINAL_ASSETS.clear();
            ClientState.kit=new Gson().fromJson(p.kit(),TextureKit.Metadata.class);
            if(Minecraft.getInstance().screen instanceof LegacyMenus.Kit kit)kit.refresh();
            GunSpec[] specs = new Gson().fromJson(p.specs(), GunSpec[].class);
            if (specs.length > 64) return;
            for (var spec : specs) ClientState.guns.put(spec.id(), spec);
            Files.createDirectories(PACK); Files.writeString(PACK.resolve("pack.mcmeta"), "{\"pack\":{\"pack_format\":15,\"description\":\"ZombieRool Classic — monde\"}}");
            for (int i = 0; i < 32; i++) Files.deleteIfExists(PACK.resolve("assets/" + Content.ID + "/textures/block/texture_" + i + ".png"));
            for (int i = 1; i <= 64; i++) {Files.deleteIfExists(PACK.resolve("assets/" + Content.ID + "/textures/item/pack_" + i + ".png"));Files.deleteIfExists(PACK.resolve("assets/"+Content.ID+"/models/item/pack_"+i+".json"));}
            if (expected == 0) refresh();
        } catch (Exception e) { com.mojang.logging.LogUtils.getLogger().warn("Classic world pack",e); }
    }
    public static void asset(Network.Asset p) {
        try {
            if (!p.path().matches("textures/(block/texture_[0-9]{1,2}|item/pack_[0-9]{1,2})\\.png") || RECEIVED.contains(p.path()) || RECEIVED.size() >= expected) return;
            Packs.validatePng(p.data(), p.path().startsWith("textures/item/"));
            ORIGINAL_ASSETS.put(p.path(),p.data());
            byte[] output=p.data();
            if(p.path().startsWith("textures/block/")) {
                int slot=Integer.parseInt(p.path().substring(p.path().lastIndexOf('_')+1,p.path().length()-4));
                float opacity=ClientState.kit.opacity()[slot];
                if(opacity<1){var image=javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(output));for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++){int color=image.getRGB(x,y);image.setRGB(x,y,(Math.round((color>>>24)*opacity)<<24)|(color&0xFFFFFF));}var bytes=new java.io.ByteArrayOutputStream();javax.imageio.ImageIO.write(image,"png",bytes);output=bytes.toByteArray();}
            }
            Path target = PACK.resolve("assets/" + Content.ID).resolve(p.path()); Files.createDirectories(target.getParent()); Files.write(target,output);
            if(p.path().startsWith("textures/item/")){String name=p.path().substring(p.path().lastIndexOf('/')+1,p.path().length()-4);Path model=PACK.resolve("assets/"+Content.ID+"/models/item/"+name+".json");Files.createDirectories(model.getParent());Files.writeString(model,"{\"parent\":\"minecraft:item/handheld\",\"textures\":{\"layer0\":\""+Content.ID+":item/"+name+"\"}}");}
            Path animation=target.resolveSibling(target.getFileName()+".mcmeta");
            var header=java.nio.ByteBuffer.wrap(p.data());if(header.getInt(20)>header.getInt(16))Files.writeString(animation,"{\"animation\":{\"frametime\":2}}");else Files.deleteIfExists(animation);
            RECEIVED.add(p.path());
            if (RECEIVED.size() == expected) refresh();
        } catch (Exception e) { com.mojang.logging.LogUtils.getLogger().warn("Classic asset rejeté",e); }
    }
    private static void refresh() {
        var minecraft = Minecraft.getInstance(); minecraft.getResourcePackRepository().reload(); minecraft.getResourcePackRepository().addPack("classic_world"); minecraft.reloadResourcePacks();
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        while (RELOAD.consumeClick()) if (Minecraft.getInstance().player != null) Network.reload();
        while(MENU.consumeClick())if(Minecraft.getInstance().player!=null&&Minecraft.getInstance().level!=null)menu("main");
        var mc=Minecraft.getInstance();
        boolean mapper=mc.player!=null&&mc.player.isCreative();if(ClientState.showTechnical!=mapper){ClientState.showTechnical=mapper;if(mc.level!=null)mc.levelRenderer.allChanged();}
        boolean down=mc.options.keyAttack.isDown();
        if(mc.player!=null&&mc.screen==null&&down&&mc.player.getMainHandItem().getItem() instanceof GunItem&&(!attackHeld||GunItem.spec(mc.level,mc.player.getMainHandItem()).automatic()))fire();
        attackHeld=down;
        boolean using=mc.player!=null&&mc.screen==null&&INTERACT.isDown();if(using){if(!wasInteracting)Network.action(0);else if(mc.level.getGameTime()%4==0)Network.action(1);}else if(wasInteracting&&mc.player!=null)Network.action(2);wasInteracting=using;
        while(GRENADE.consumeClick())if(mc.player!=null&&mc.screen==null)Network.action(3);
        if(ClientState.active&&mc.player!=null){while(mc.options.keySwapOffhand.consumeClick()){}if(mc.options.keyInventory.isDown())mc.options.keyInventory.setDown(false);}
        if(mc.level==null&&music!=null){mc.getSoundManager().stop(music);music=null;}
        if(mc.level!=null&&mc.getSoundManager()!=null&&mc.options.getSoundSourceVolume(net.minecraft.sounds.SoundSource.MUSIC)>0&&(music==null||!mc.getSoundManager().isActive(music))){music=new ClassicMusic();mc.getSoundManager().play(music);}
    }
    private static void fire(){var mc=Minecraft.getInstance();if(mc.player==null||mc.player.isSpectator()||!(mc.player.getMainHandItem().getItem() instanceof GunItem))return;long now=mc.level.getGameTime();if(now<nextShot)return;nextShot=now+GunItem.spec(mc.level,mc.player.getMainHandItem()).cooldown();Network.fire();mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);}
    @SubscribeEvent public static void attack(InputEvent.InteractionKeyMappingTriggered e){var mc=Minecraft.getInstance();if(e.isAttack()&&mc.player!=null&&mc.player.getMainHandItem().getItem() instanceof GunItem){e.setCanceled(true);e.setSwingHand(false);if(!attackHeld){fire();attackHeld=true;}}}
    @SubscribeEvent public static void music(net.minecraftforge.client.event.sound.PlaySoundEvent e){if(e.getSound()!=null&&e.getSound().getSource()==net.minecraft.sounds.SoundSource.MUSIC&&!e.getSound().getLocation().equals(Content.MUSIC.get().getLocation()))e.setSound(null);}
    @SubscribeEvent public static void screen(ScreenEvent.Opening e){if(ClientState.active&&(e.getNewScreen() instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen||e.getNewScreen() instanceof wily.legacy.client.screen.CreativeModeScreen))e.setCanceled(true);else if(e.getNewScreen() instanceof wily.legacy.client.screen.CreativeModeScreen)ensureCreativeTab();}
    private static void ensureCreativeTab(){try{var id=new ResourceLocation(Content.ID,"classic");var resources=Minecraft.getInstance().getResourceManager();var resource=resources.getResource(new ResourceLocation(Content.ID,"creative_tab_listing.json"));if(resource.isEmpty())return;try(var reader=resource.get().openAsReader()){for(var json:com.google.gson.JsonParser.parseReader(reader).getAsJsonArray()){var decoded=wily.legacy.client.LegacyCreativeTabListing.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE,json);decoded.resultOrPartial(message->com.mojang.logging.LogUtils.getLogger().error("Classic creative tab: {}",message)).ifPresent(tab->wily.legacy.client.LegacyCreativeTabListing.map.put(id,tab));}}}catch(Exception ex){com.mojang.logging.LogUtils.getLogger().error("Classic creative tab registration",ex);}}
    @SubscribeEvent public static void overlay(RenderGuiOverlayEvent.Pre e){if(ClientState.active&&(e.getOverlay().id().equals(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.FOOD_LEVEL.id())||e.getOverlay().id().equals(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.HOTBAR.id())))e.setCanceled(true);}
    @SubscribeEvent public static void scroll(InputEvent.MouseScrollingEvent e){var mc=Minecraft.getInstance();if(ClientState.active&&mc.player!=null&&mc.screen==null){e.setCanceled(true);mc.player.getInventory().selected=1-Math.min(1,mc.player.getInventory().selected);}}
    private static final class ClassicMusic extends net.minecraft.client.resources.sounds.AbstractTickableSoundInstance {
        ClassicMusic(){super(Content.MUSIC.get(),net.minecraft.sounds.SoundSource.MUSIC,net.minecraft.util.RandomSource.create());looping=true;delay=0;relative=true;volume=1;attenuation=net.minecraft.client.resources.sounds.SoundInstance.Attenuation.NONE;}
        @Override public void tick(){}
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e) { ClientState.reset();nextShot=0;attackHeld=false; }
    @SubscribeEvent public static void login(ClientPlayerNetworkEvent.LoggingIn e){ensureCreativeTab();}
    @SubscribeEvent public static void fogColor(ViewportEvent.ComputeFogColor e) {
        if (ClientState.fog && e.getCamera().getFluidInCamera() == FogType.NONE) { e.setRed(1); e.setGreen(1); e.setBlue(1); }
    }
    @SubscribeEvent public static void fog(ViewportEvent.RenderFog e) {
        if (ClientState.fog && e.getCamera().getFluidInCamera() == FogType.NONE && e.getMode() == FogRenderer.FogMode.FOG_TERRAIN) {
            e.setNearPlaneDistance(ClientState.near); e.setFarPlaneDistance(ClientState.far); e.setCanceled(true);
        }
    }
    @SubscribeEvent public static void hud(RenderGuiEvent.Post e) {
        var mc = Minecraft.getInstance(); if (!ClientState.active || mc.options.hideGui) return;
        String text = "Manche " + ClientState.wave + "  |  " + ClientState.enemies + " ennemis";
        if (ClientState.wait > 0) text += "  |  " + (ClientState.wait + 19) / 20 + "s";
        e.getGuiGraphics().drawString(mc.font, text, 8, 8, 0xFFFFFF);
        var g=e.getGuiGraphics();int width=mc.getWindow().getGuiScaledWidth(),height=mc.getWindow().getGuiScaledHeight();int left=width/2-90,y=height-25;
        for(int i=0;i<9;i++){int x=left+i*20;g.fill(x,y,x+19,y+20,0xCC222222);if(i<2){if(mc.player!=null){g.renderItem(mc.player.getInventory().getItem(i),x+2,y+2);if(mc.player.getInventory().selected==i)g.renderOutline(x,y,19,20,0xFFFFFFFF);}}else {g.drawString(mc.font,"✕",x+5,y+6,0xFFFF3333);}}
        if(mc.player!=null){var stack=mc.player.getMainHandItem();if(stack.getItem() instanceof GunItem){var spec=GunItem.spec(mc.level,stack);int ammo=GunItem.ammo(stack,spec);var glyph=Component.literal(String.valueOf((char)(0xE000+Math.round(ammo*10f/spec.magazine())))).withStyle(s->s.withFont(new ResourceLocation("ammo","bar")));int gw=mc.font.width(glyph),bx=width/2+20,by=height-55;g.drawString(mc.font,Integer.toString(ammo),bx-8-mc.font.width(Integer.toString(ammo)),by,0xFFFFFF);g.drawString(mc.font,glyph,bx,by,0xFFFFFF);g.drawString(mc.font,Integer.toString(GunItem.reserve(stack,spec)),bx+gw+8,by,0xFFFFFF);}}
        var grenades=Component.literal(String.valueOf((char)(0xE100+Math.max(0,Math.min(4,ClientState.grenades))))).withStyle(s->s.withFont(new ResourceLocation("ammo","bar")));g.drawString(mc.font,grenades,width/2-85,height-52,0xFFFFFF);g.drawString(mc.font,"Chair : "+ClientState.flesh,8,24,0xFFE0CC88);
        if(wasInteracting&&ClientState.progress>0){int bx=width/2-50,by=height/2+30;g.fill(bx,by,bx+100,by+7,0xCC222222);g.fill(bx,by,bx+Math.min(100,ClientState.progress*100/60),by+7,0xFFDDDDDD);g.drawCenteredString(mc.font,"Maintenir F : réparer",width/2,by+10,0xFFFFFF);}
    }
    @Mod.EventBusSubscriber(modid = Content.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        @SubscribeEvent public static void reloadListener(RegisterClientReloadListenersEvent e){e.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener)resources->ensureCreativeTab());}
        @SubscribeEvent public static void keys(RegisterKeyMappingsEvent e) { e.register(RELOAD);e.register(MENU);e.register(INTERACT);e.register(GRENADE); }
        @SubscribeEvent public static void setup(net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent e){e.enqueueWork(()->{
            for(var item:Content.BLOCKS.getEntries())if(item.getId().getPath().startsWith("texture_")||item==Content.RESTRICT)ItemBlockRenderTypes.setRenderLayer(item.get(),RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(Content.BARRICADE.get(),RenderType.cutout());
            for(var fluid:TextureWater.FLUIDS.getEntries())ItemBlockRenderTypes.setRenderLayer(fluid.get(),RenderType.translucent());
        });}
        @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
            e.registerBlockEntityRenderer(Content.SHOP_DATA.get(),ShopRenderer::new);
            e.registerEntityRenderer(Content.ZOMBIE.get(), ZombieRenderer::new);
            e.registerEntityRenderer(Content.SPIDER.get(), SpiderRenderer::new);
            e.registerEntityRenderer(Content.EXPLOSIVE.get(), ThrownItemRenderer::new);
        }
        @SubscribeEvent public static void packs(AddPackFindersEvent e) {
            if (e.getPackType() != PackType.CLIENT_RESOURCES) return;
            e.addRepositorySource(out -> {
                if (!Files.isRegularFile(PACK.resolve("pack.mcmeta"))) return;
                var pack = Pack.readMetaAndCreate("classic_world", Component.literal("Classic : textures du monde"), true,
                    id -> new PathPackResources(id, PACK, false), PackType.CLIENT_RESOURCES, Pack.Position.TOP, PackSource.BUILT_IN);
                if (pack != null) out.accept(pack);
            });
        }
    }
}
