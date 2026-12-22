package me.cryo.zombieroolclassic;

import com.mojang.blaze3d.platform.NativeImage;
import me.cryo.zombieroolclassic.mixin.AtlasAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.resources.ResourceLocation;
import java.io.*;
import java.util.*;

/** Update reserved atlas regions without rebuilding models, chunks or resource packs. */
public final class LiveTextures {
    private static boolean smokeDone;
    public static void smokeIfRequested(){
        if(smokeDone||!Boolean.getBoolean("classic.atlasSmoke"))return;smokeDone=true;
        var mc=Minecraft.getInstance();
        try(var sample=new NativeImage(16,16,true)){
            for(int y=0;y<16;y++)for(int x=0;x<16;x++)sample.setPixelRGBA(x,y,0xff332211);
            put("textures/block/texture_0.png",sample.asByteArray(),.5f);
            var atlas=mc.getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS);var sprite=atlas.getSprite(new ResourceLocation(Content.ID,"block/texture_0"));
            int width=org.lwjgl.opengl.GL11.glGetTexLevelParameteri(org.lwjgl.opengl.GL11.GL_TEXTURE_2D,0,org.lwjgl.opengl.GL11.GL_TEXTURE_WIDTH),height=org.lwjgl.opengl.GL11.glGetTexLevelParameteri(org.lwjgl.opengl.GL11.GL_TEXTURE_2D,0,org.lwjgl.opengl.GL11.GL_TEXTURE_HEIGHT);
            try(var pixels=new NativeImage(width,height,false)){pixels.downloadTexture(0,false);if(sprite.contents().width()<64||pixels.getPixelRGBA(sprite.getX(),sprite.getY())!=0x80332211)throw new IllegalStateException("Atlas pixel or reserved dimensions mismatch");}
            try(var door=new NativeImage(16,32,true)){
                for(int y=0;y<32;y++)for(int x=0;x<16;x++)door.setPixelRGBA(x,y,y<16?0xff112233:0xffaabbcc);
                put("textures/block/texture_0.png",door.asByteArray(),1);
                for(int pass=0;pass<2;pass++){
                    reupload();atlas.bind();
                    try(var pixels=new NativeImage(width,height,false)){
                        pixels.downloadTexture(0,false);
                        var top=atlas.getSprite(new ResourceLocation(Content.ID,"block/texture_0_door_top"));var bottom=atlas.getSprite(new ResourceLocation(Content.ID,"block/texture_0_door_bottom"));var item=atlas.getSprite(new ResourceLocation(Content.ID,"block/texture_0_door_item"));
                        if(pixels.getPixelRGBA(top.getX(),top.getY())!=0xff112233||pixels.getPixelRGBA(bottom.getX(),bottom.getY())!=0xffaabbcc||item.contents().height()!=128||pixels.getPixelRGBA(item.getX(),item.getY()+64)!=0xffaabbcc)throw new IllegalStateException("Door atlas halves or item mismatch");
                    }
                }
                com.mojang.logging.LogUtils.getLogger().info("Classic door GPU smoke passed: stable top/bottom and complete item after reupload");
            }
            for(var perk:Perks.Kind.values())for(String half:List.of("lower","upper")){
                var id=new ResourceLocation(Content.ID,"block/perk_"+perk.id+"_"+half);var face=atlas.getSprite(id);
                if(!face.contents().name().equals(id)||face.contents().width()!=16||face.contents().height()!=16)throw new IllegalStateException("Missing 16x16 perk face: "+id);
            }
            for(String gun:List.of("battle_rifle","bolt_action_rifle","service_rifle","bullpup_rifle","magnum","raygun")){
                var id=new ResourceLocation(Content.ID,"item/"+gun);var icon=atlas.getSprite(id);if(!icon.contents().name().equals(id)||icon.contents().width()!=16||icon.contents().height()!=16)throw new IllegalStateException("Missing 16x16 gun sprite: "+id);
            }
            for(String item:List.of("trap_control","spike_trap","electric_trap","fire_trap")){
                var id=new ResourceLocation(Content.ID,"item/"+item);var icon=atlas.getSprite(id);int expectedWidth=16;
                if(!icon.contents().name().equals(id)||icon.contents().width()!=expectedWidth||icon.contents().height()!=16)throw new IllegalStateException("Missing gameplay item sprite: "+id);
            }
            try(var stream=mc.getResourceManager().open(new ResourceLocation("ammo","textures/font/rockets.png"));var rockets=NativeImage.read(stream)){if(rockets.getWidth()!=33||rockets.getHeight()!=90)throw new IllegalStateException("Invalid rocket HUD sheet");}
            com.mojang.logging.LogUtils.getLogger().info("Classic asset smoke passed: twelve 16x16 perk faces, four 16x16 trap items, six guns and rocket HUD sheet");
            reconcile(Set.of());com.mojang.logging.LogUtils.getLogger().info("Classic live atlas GPU smoke passed: texture and opacity updated without a resource reload");
        }catch(Exception ex){throw new IllegalStateException("Classic live atlas GPU smoke failed",ex);}
        mc.execute(()->{
            try {
            var screen = new wily.legacy.client.screen.PlayGameScreen(new net.minecraft.client.gui.screens.TitleScreen());
            mc.setScreen(screen);
            var ids = BundledWorlds.worldIds();
            if (!ids.isEmpty()) {
                var tabs = screen.getTabList();
                if (tabs.tabButtons.size()!=4) throw new IllegalStateException("Missing official Classic maps tab");
                tabs.tabButtons.get(3).onPress();
                if (tabs.selectedTab!=3 || screen.getRenderableVList().renderables.size()!=ids.size())
                    throw new IllegalStateException("Official Classic map list did not open");
                com.mojang.logging.LogUtils.getLogger().info("Classic official maps smoke passed: {} entries", ids.size());
            }
            } finally { mc.stop(); }
        });
    }
    private static final Map<String,Source> SOURCES=new HashMap<>();
    private static final class Source implements AutoCloseable {
        final byte[] bytes;final NativeImage image;final float opacity;int frame=-1,doorFrame=-1;
        Source(byte[] bytes,float opacity)throws IOException{this.bytes=bytes;this.opacity=opacity;image=NativeImage.read(new ByteArrayInputStream(bytes));}
        @Override public void close(){image.close();}
    }
    public static void put(String path,byte[] bytes,float opacity)throws IOException{
        var old=SOURCES.get(path);if(old!=null&&old.opacity==opacity&&Arrays.equals(old.bytes,bytes))return;
        var source=new Source(bytes,opacity);SOURCES.put(path,source);if(old!=null)old.close();upload(path,source,true);
        ShopRenderer.clearTextures();
    }
    public static void reconcile(Set<String> received){
        for(String path:List.copyOf(SOURCES.keySet()))if(!received.contains(path)){
            try(var input=Minecraft.getInstance().getResourceManager().open(new ResourceLocation(Content.ID,path))){var source=new Source(input.readAllBytes(),1);upload(path,source,true);source.close();}
            catch(IOException ex){com.mojang.logging.LogUtils.getLogger().warn("Classic default sprite {}",path,ex);}
            SOURCES.remove(path).close();
        }
    }
    public static void reupload(){SOURCES.forEach((path,source)->upload(path,source,true));}
    public static void tick(){SOURCES.forEach((path,source)->{if(source.image.getHeight()>source.image.getWidth())upload(path,source,false);});}
    private static void upload(String path,Source source,boolean force){
        var mc=Minecraft.getInstance();if(mc.level==null&&!force)return;
        int count=Math.max(1,source.image.getHeight()/source.image.getWidth());int frame=(int)((mc.level==null?0:mc.level.getGameTime()/2)%count);if(!force&&frame==source.frame)return;
        String id=path.substring("textures/".length(),path.length()-4);
        int size=source.image.getWidth();
        uploadRegion(id,source,frame*size,size);
        if(path.matches("textures/block/texture_[0-9]+\\.png")){
            int countPairs=Math.max(1,count/2),pair=(int)((mc.level==null?0:mc.level.getGameTime()/2)%countPairs);
            if(force||pair!=source.doorFrame){
            int top=TextureKit.doorRow(size,source.image.getHeight(),pair,false);
            int bottom=TextureKit.doorRow(size,source.image.getHeight(),pair,true);
            uploadRegion(id+"_door_top",source,top,size);
            uploadRegion(id+"_door_bottom",source,bottom,size);
            uploadRegion(id+"_door_item",source,top,count>=2?size*2:size);
            source.doorFrame=pair;
            }
        }
        source.frame=frame;
    }
    private static void uploadRegion(String id,Source source,int offset,int sourceHeight){
        var atlas=Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS);
        var location=new ResourceLocation(Content.ID,id);var sprite=atlas.getSprite(location);
        if(!sprite.contents().name().equals(location)){com.mojang.logging.LogUtils.getLogger().warn("Classic atlas slot absent: {}",id);return;}
        int width=sprite.contents().width(),height=sprite.contents().height(),size=source.image.getWidth();
        NativeImage[] levels=null;
        try{
            var image=new NativeImage(width,height,true);
            for(int y=0;y<height;y++)for(int x=0;x<width;x++){int pixel=source.image.getPixelRGBA(x*size/width,offset+y*sourceHeight/height);image.setPixelRGBA(x,y,(pixel&0xFFFFFF)|(Math.round((pixel>>>24)*source.opacity)<<24));}
            int mip=Math.min(((AtlasAccess)atlas).classic$mipLevel(),31-Integer.numberOfLeadingZeros(Math.min(width,height)));
            levels=MipmapGenerator.generateMipLevels(new NativeImage[]{image},mip);atlas.bind();
            for(int i=0;i<levels.length;i++)levels[i].upload(i,sprite.getX()>>i,sprite.getY()>>i,0,0,levels[i].getWidth(),levels[i].getHeight(),false,false,mip>0,false);
        }finally{if(levels!=null)for(var image:levels)image.close();}
    }
}
