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
            for(var perk:Perks.Kind.values())for(String half:List.of("lower","upper")){
                var id=new ResourceLocation(Content.ID,"block/perk_"+perk.id+"_"+half);var face=atlas.getSprite(id);
                if(!face.contents().name().equals(id)||face.contents().width()!=16||face.contents().height()!=16)throw new IllegalStateException("Missing 16x16 perk face: "+id);
            }
            for(String gun:List.of("battle_rifle","bolt_action_rifle","service_rifle","bullpup_rifle","magnum","raygun")){
                var id=new ResourceLocation(Content.ID,"item/"+gun);var icon=atlas.getSprite(id);if(!icon.contents().name().equals(id)||icon.contents().width()!=16||icon.contents().height()!=16)throw new IllegalStateException("Missing 16x16 gun sprite: "+id);
            }
            try(var stream=mc.getResourceManager().open(new ResourceLocation("ammo","textures/font/rockets.png"));var rockets=NativeImage.read(stream)){if(rockets.getWidth()!=33||rockets.getHeight()!=90)throw new IllegalStateException("Invalid rocket HUD sheet");}
            com.mojang.logging.LogUtils.getLogger().info("Classic asset smoke passed: ten 16x16 perk faces, six 16x16 guns and rocket HUD sheet");
            reconcile(Set.of());com.mojang.logging.LogUtils.getLogger().info("Classic live atlas GPU smoke passed: texture and opacity updated without a resource reload");
        }catch(Exception ex){throw new IllegalStateException("Classic live atlas GPU smoke failed",ex);}
        mc.execute(mc::stop);
    }
    private static final Map<String,Source> SOURCES=new HashMap<>();
    private static final class Source implements AutoCloseable {
        final byte[] bytes;final NativeImage image;final float opacity;int frame=-1;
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
        var atlas=mc.getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS);var id=new ResourceLocation(Content.ID,path.substring("textures/".length(),path.length()-4));var sprite=atlas.getSprite(id);
        if(!sprite.contents().name().equals(id)){com.mojang.logging.LogUtils.getLogger().warn("Classic atlas slot absent: {}",id);return;}
        int width=sprite.contents().width(),height=sprite.contents().height(),size=source.image.getWidth();
        NativeImage[] levels=null;
        try{
            var image=new NativeImage(width,height,true);
            for(int y=0;y<height;y++)for(int x=0;x<width;x++){int pixel=source.image.getPixelRGBA(x*size/width,frame*size+y*size/height);image.setPixelRGBA(x,y,(pixel&0xFFFFFF)|(Math.round((pixel>>>24)*source.opacity)<<24));}
            int mip=Math.min(((AtlasAccess)atlas).classic$mipLevel(),31-Integer.numberOfLeadingZeros(Math.min(width,height)));
            levels=MipmapGenerator.generateMipLevels(new NativeImage[]{image},mip);atlas.bind();
            for(int i=0;i<levels.length;i++)levels[i].upload(i,sprite.getX()>>i,sprite.getY()>>i,0,0,levels[i].getWidth(),levels[i].getHeight(),false,false,mip>0,false);
            source.frame=frame;
        }finally{if(levels!=null)for(var image:levels)image.close();}
    }
}
