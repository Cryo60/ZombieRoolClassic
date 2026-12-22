package me.cryo.zombieroolclassic;

import com.google.gson.Gson;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;
import java.util.*;

@Mod.EventBusSubscriber(modid = Content.ID, value = Dist.CLIENT)
public final class ClientHooks {
    private static final KeyMapping RELOAD = new KeyMapping("key.zombierool_classic.reload", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.zombierool_classic");
    private static final KeyMapping MENU = new KeyMapping("key.zombierool_classic.menu",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_K,"key.categories.zombierool_classic");
    private static final KeyMapping CATALOG=new KeyMapping("key.zombierool_classic.catalog",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_V,"key.categories.zombierool_classic");
    private static final KeyMapping INTERACT=new KeyMapping("key.zombierool_classic.interact",net.minecraftforge.client.settings.KeyConflictContext.IN_GAME,InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_F,"key.categories.zombierool_classic");
    private static final KeyMapping GRENADE=new KeyMapping("key.zombierool_classic.grenade",net.minecraftforge.client.settings.KeyConflictContext.IN_GAME,InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_G,"key.categories.zombierool_classic");
    private static boolean wasInteracting;
    private static final Set<String> RECEIVED = new HashSet<>();
    private static int expected;
    private static long nextShot;
    private static boolean attackHeld;
    private static ClassicMusic music;
    private static final Map<String,byte[]> ORIGINAL_ASSETS=new HashMap<>();
    public static byte[] texture(int slot){return ORIGINAL_ASSETS.get("textures/block/texture_"+slot+".png");}
    public static byte[] assetBytes(String path){return ORIGINAL_ASSETS.get(path);}
    public static void kitMetadata(String json){ClientState.kit=new Gson().fromJson(json,TextureKit.Metadata.class);if(Minecraft.getInstance().screen instanceof LegacyMenus.Kit kit)kit.refresh();if(Minecraft.getInstance().screen instanceof ClassicCatalog catalog)catalog.refresh();if(Minecraft.getInstance().screen instanceof LegacyMenus.KitSettings settings)settings.refresh();}
    public static void menu(String kind){var mc=Minecraft.getInstance();if(kind.startsWith("trap:"))mc.setScreen(new LegacyMenus.Trap(mc.screen,kind));else if(kind.equals("kit"))mc.setScreen(new LegacyMenus.Kit(mc.screen));else if(kind.startsWith("perk:"))mc.setScreen(new LegacyMenus.Perk(mc.screen,kind));else if(kind.startsWith("spawner:"))mc.setScreen(new LegacyMenus.Spawner(mc.screen,kind));else mc.setScreen(new LegacyMenus(mc.screen));}
    public static void state(Network.State p) {
        boolean changed=ClientState.active!=p.active();ClientState.active = p.active();if(changed){ClientState.showTechnical=false;ClientState.progress=0;ClientState.holding=false;ClientState.prompt=net.minecraft.network.chat.Component.empty();ClientState.perks=ClientState.doublePoints=ClientState.instantKill=0;var mc=Minecraft.getInstance();if(mc.level!=null)mc.levelRenderer.allChanged();} ClientState.wave = p.wave(); ClientState.enemies = p.enemies(); ClientState.wait = p.waitTicks();
        ClientState.fog = p.fog(); ClientState.near = p.near(); ClientState.far = p.far();
    }
    public static void manifest(Network.Manifest p) {
        if(p.count()<0||p.count()>96)return;
        expected=p.count();RECEIVED.clear();ORIGINAL_ASSETS.clear();ClientState.guns.clear();
        ClientState.kit=new Gson().fromJson(p.kit(),TextureKit.Metadata.class);
        var specs=new Gson().fromJson(p.specs(),GunSpec[].class);if(specs.length>64+GunSpec.BUILTIN.size())return;for(var spec:specs)ClientState.guns.put(spec.id(),spec);
        if(Minecraft.getInstance().screen instanceof LegacyMenus.Kit kit)kit.refresh();
        if(Minecraft.getInstance().screen instanceof ClassicCatalog catalog)catalog.refresh();if(Minecraft.getInstance().screen instanceof LegacyMenus.KitSettings settings)settings.refresh();
        if(expected==0)LiveTextures.reconcile(RECEIVED);
    }
    public static void asset(Network.Asset p) {
        try{
            if(!p.path().matches("textures/(block/texture_[0-9]{1,2}|item/pack_[0-9]{1,2})\\.png")||RECEIVED.contains(p.path())||RECEIVED.size()>=expected)return;
            boolean gun=p.path().startsWith("textures/item/");int slot=Integer.parseInt(p.path().substring(p.path().lastIndexOf('_')+1,p.path().length()-4));
            if(gun?(slot<1||slot>64):(slot<0||slot>31))return;
            Packs.validatePng(p.data(),gun);ORIGINAL_ASSETS.put(p.path(),p.data());
            LiveTextures.put(p.path(),p.data(),gun?1:ClientState.kit.opacity()[slot]);RECEIVED.add(p.path());
            if(RECEIVED.size()==expected)LiveTextures.reconcile(RECEIVED);
        }catch(Exception ex){com.mojang.logging.LogUtils.getLogger().warn("Classic live texture update",ex);}
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        while (RELOAD.consumeClick()) if (Minecraft.getInstance().player != null) Network.reload();
        while(MENU.consumeClick())if(Minecraft.getInstance().player!=null&&Minecraft.getInstance().level!=null)menu("main");
        while(CATALOG.consumeClick())ClassicCatalog.open(Minecraft.getInstance().screen);
        var mc=Minecraft.getInstance();LiveTextures.tick();DoorFade.tick();
        boolean mapper=mc.player!=null&&mc.player.isCreative()&&!ClientState.active;if(ClientState.showTechnical!=mapper){ClientState.showTechnical=mapper;if(mc.level!=null)mc.levelRenderer.allChanged();}
        boolean down=mc.options.keyAttack.isDown()||(mc.options.keyAttack.getKey().getType()==InputConstants.Type.MOUSE&&GLFW.glfwGetMouseButton(mc.getWindow().getWindow(),mc.options.keyAttack.getKey().getValue())==GLFW.GLFW_PRESS);
        if(mc.player!=null&&mc.screen==null&&down&&mc.player.getMainHandItem().getItem() instanceof GunItem&&(!attackHeld||GunItem.spec(mc.level,mc.player.getMainHandItem()).automatic()))fire();
        attackHeld=down;
        boolean using=mc.player!=null&&mc.screen==null&&(INTERACT.isDown()||(INTERACT.getKey().getType()==InputConstants.Type.KEYSYM&&InputConstants.isKeyDown(mc.getWindow().getWindow(),INTERACT.getKey().getValue())));if(using){if(!wasInteracting)Network.action(0);else if(mc.level.getGameTime()%4==0)Network.action(1);}else if(wasInteracting&&mc.player!=null)Network.action(2);wasInteracting=using;
        while(GRENADE.consumeClick())if(mc.player!=null&&mc.screen==null)Network.action(3);
        if(ClientState.active&&mc.player!=null){while(mc.options.keySwapOffhand.consumeClick()){}if(mc.options.keyInventory.isDown())mc.options.keyInventory.setDown(false);}
        if(mc.level==null&&music!=null){mc.getSoundManager().stop(music);music=null;}
        if(mc.level!=null&&mc.getSoundManager()!=null&&mc.options.getSoundSourceVolume(net.minecraft.sounds.SoundSource.MUSIC)>0&&(music==null||!mc.getSoundManager().isActive(music))){music=new ClassicMusic();mc.getSoundManager().play(music);}
    }
    private static void fire(){var mc=Minecraft.getInstance();if(mc.player==null||mc.player.isSpectator()||!(mc.player.getMainHandItem().getItem() instanceof GunItem))return;long now=mc.level.getGameTime();if(now<nextShot)return;nextShot=now+GunItem.spec(mc.level,mc.player.getMainHandItem()).cooldown();Network.fire();mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);}
    @SubscribeEvent public static void copyConfigured(InputEvent.InteractionKeyMappingTriggered event){
        var mc=Minecraft.getInstance();if(!event.isPickBlock()||!net.minecraft.client.gui.screens.Screen.hasControlDown()||mc.player==null||!mc.player.isCreative()||mc.level==null||ClientState.active)return;
        if(mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit){var block=mc.level.getBlockState(hit.getBlockPos()).getBlock();if(block instanceof MarkerBlock||block instanceof ShopBlock){event.setCanceled(true);event.setSwingHand(false);Network.pickConfigured(hit.getBlockPos());}}
    }
    @SubscribeEvent public static void attack(InputEvent.InteractionKeyMappingTriggered e){var mc=Minecraft.getInstance();if(e.isAttack()&&mc.player!=null&&mc.player.getMainHandItem().getItem() instanceof GunItem){e.setCanceled(true);e.setSwingHand(false);if(!attackHeld){fire();attackHeld=true;}}}
    @SubscribeEvent public static void music(net.minecraftforge.client.event.sound.PlaySoundEvent e){if(e.getSound()!=null&&e.getSound().getSource()==net.minecraft.sounds.SoundSource.MUSIC&&!e.getSound().getLocation().equals(Content.MUSIC.get().getLocation()))e.setSound(null);}
    @SubscribeEvent public static void fadedDoors(RenderLevelStageEvent event){DoorFade.render(event);}
    @SubscribeEvent public static void screen(ScreenEvent.Opening e){if(ClientState.active&&(e.getNewScreen() instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen||e.getNewScreen() instanceof wily.legacy.client.screen.CreativeModeScreen))e.setCanceled(true);}
    @SubscribeEvent public static void overlay(RenderGuiOverlayEvent.Pre e){if(ClientState.active&&(e.getOverlay().id().equals(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.FOOD_LEVEL.id())||e.getOverlay().id().equals(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.ARMOR_LEVEL.id())))e.setCanceled(true);}
    @SubscribeEvent public static void door(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock e){
        if(ClientState.active && e.getLevel().isClientSide && e.getLevel().getBlockState(e.getPos()).getBlock() instanceof net.minecraft.world.level.block.DoorBlock){
            e.setUseBlock(net.minecraftforge.eventbus.api.Event.Result.DENY);e.setUseItem(net.minecraftforge.eventbus.api.Event.Result.DENY);e.setCanceled(true);e.setCancellationResult(net.minecraft.world.InteractionResult.FAIL);
        }
    }
    @SubscribeEvent public static void scroll(InputEvent.MouseScrollingEvent e){var mc=Minecraft.getInstance();if(ClientState.active&&mc.player!=null&&mc.screen==null){e.setCanceled(true);mc.player.getInventory().selected=Math.floorMod(mc.player.getInventory().selected+(e.getScrollDelta()>0?-1:1),Loadout.clientCapacity());}}
    private static final class ClassicMusic extends net.minecraft.client.resources.sounds.AbstractTickableSoundInstance {
        ClassicMusic(){super(Content.MUSIC.get(),net.minecraft.sounds.SoundSource.MUSIC,net.minecraft.util.RandomSource.create());looping=true;delay=0;relative=true;volume=1;attenuation=net.minecraft.client.resources.sounds.SoundInstance.Attenuation.NONE;}
        @Override public void tick(){}
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e) { ClientState.reset();nextShot=0;attackHeld=false; }
    @SubscribeEvent public static void fogColor(ViewportEvent.ComputeFogColor e) {
        if (ClientState.fog && e.getCamera().getFluidInCamera() == FogType.NONE) { e.setRed(1); e.setGreen(1); e.setBlue(1); }
    }
    @SubscribeEvent public static void fog(ViewportEvent.RenderFog e) {
        if (ClientState.fog && e.getCamera().getFluidInCamera() == FogType.NONE && e.getMode() == FogRenderer.FogMode.FOG_TERRAIN) {
            e.setNearPlaneDistance(ClientState.near); e.setFarPlaneDistance(ClientState.far); e.setCanceled(true);
        }
    }
    @SubscribeEvent public static void hud(RenderGuiEvent.Post e) { ClassicHud.draw(e.getGuiGraphics(),INTERACT.getTranslatedKeyMessage()); }
    @SubscribeEvent public static void creativeButton(ScreenEvent.Init.Post e){var mc=Minecraft.getInstance();if(mc.player!=null&&mc.player.isCreative()&&!ClientState.active&&(e.getScreen() instanceof wily.legacy.client.screen.CreativeModeScreen||e.getScreen() instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen||e.getScreen() instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen))e.addListener(net.minecraft.client.gui.components.Button.builder(Component.literal("Classic"),b->ClassicCatalog.open(e.getScreen())).bounds(8,8,90,20).build());}
    @Mod.EventBusSubscriber(modid = Content.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        @SubscribeEvent public static void reloadListener(RegisterClientReloadListenersEvent e){e.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener)resources->{Minecraft.getInstance().execute(ShopRenderer::clearTextures);});}
        @SubscribeEvent public static void keys(RegisterKeyMappingsEvent e) { e.register(RELOAD);e.register(MENU);e.register(CATALOG);e.register(INTERACT);e.register(GRENADE); }
        @SubscribeEvent public static void setup(net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent e){e.enqueueWork(()->{
            BundledWorlds.install(Minecraft.getInstance().gameDirectory.toPath());
            if(net.minecraftforge.fml.ModList.get().isLoaded("embeddium"))DoorFadeEmbeddium.register();
            wily.factoryapi.util.FactoryGuiElement.HOTBAR.modifiedPost().register(ClassicHud::drawLockedSlots);
            wily.factoryapi.util.FactoryGuiElement.PLAYER_HEALTH.modifiedPost().register(ClassicHud::drawMeters);
            net.minecraft.client.gui.screens.MenuScreens.register(Content.SHOP_MENU.get(),ShopScreen::new);
            for(var item:Content.BLOCKS.getEntries())if(item.getId().getPath().startsWith("texture_")||item==Content.RESTRICT)ItemBlockRenderTypes.setRenderLayer(item.get(),RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(Content.BARRICADE.get(),RenderType.cutout());
            for(var fluid:TextureWater.FLUIDS.getEntries())ItemBlockRenderTypes.setRenderLayer(fluid.get(),RenderType.translucent());
        });}
        @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
            e.registerBlockEntityRenderer(Content.MYSTERY_DATA.get(),MachineRenderers::box);
            e.registerBlockEntityRenderer(Content.PUNCH_DATA.get(),MachineRenderers::punch);
            e.registerBlockEntityRenderer(Content.SHOP_DATA.get(),ShopRenderer::new);
            e.registerBlockEntityRenderer(Content.TRAP_DATA.get(),TrapRenderer::new);
            e.registerEntityRenderer(Content.ZOMBIE.get(), ZombieRenderer::new);
            e.registerEntityRenderer(Content.SPIDER.get(), SpiderRenderer::new);
            e.registerEntityRenderer(Content.EXPLOSIVE.get(), ThrownItemRenderer::new);
        }
        @SubscribeEvent public static void gameplayModels(ModelEvent.BakingCompleted event){
            if(!Boolean.getBoolean("classic.atlasSmoke"))return;
            for(var block:List.of(Content.PERK_MACHINES.get("mule_kick").get(),Content.TRAP_CONTROL.get(),Content.SPIKE_TRAP.get(),Content.ELECTRIC_TRAP.get(),Content.FIRE_TRAP.get()))for(var state:block.getStateDefinition().getPossibleStates()){
                var model=event.getModels().get(net.minecraft.client.renderer.block.BlockModelShaper.stateToModelLocation(state));
                if(model==null||model==event.getModelManager().getMissingModel())throw new IllegalStateException("Missing gameplay block model: "+state);
            }
            com.mojang.logging.LogUtils.getLogger().info("Classic gameplay models smoke passed: Mule Kick and all trap orientations/states");
        }
        @SubscribeEvent public static void stitched(TextureStitchEvent.Post e){if(e.getAtlas().location().equals(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS)){LiveTextures.reupload();LiveTextures.smokeIfRequested();}}
    }
}
