package me.cryo.zombieroolclassic;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.Blocks;
import java.util.*;

public final class ShopRenderer implements BlockEntityRenderer<ShopBlock.Data>{
    private static final Map<ResourceLocation,ResourceLocation> CHALK=new HashMap<>();
    public ShopRenderer(BlockEntityRendererProvider.Context context){}
    public static void clearTextures(){var manager=Minecraft.getInstance().getTextureManager();CHALK.values().forEach(manager::release);CHALK.clear();}
    private static ResourceLocation outline(ResourceLocation sprite){
        if(CHALK.containsKey(sprite))return CHALK.get(sprite);
        var mc=Minecraft.getInstance();var path=new ResourceLocation(sprite.getNamespace(),"textures/"+sprite.getPath()+".png");
        var live=sprite.getNamespace().equals(Content.ID)?ClientHooks.assetBytes(path.getPath()):null;
        try(var input=live==null?mc.getResourceManager().open(path):new java.io.ByteArrayInputStream(live);var original=NativeImage.read(input)){
            int width=original.getWidth(),height=Math.min(width,original.getHeight());var image=new NativeImage(width,height,true);
            for(int y=0;y<height;y++)for(int x=0;x<width;x++){
                boolean solid=(original.getPixelRGBA(x,y)>>>24)>64,edge=false;
                if(solid)for(int[] offset:new int[][]{{-1,0},{1,0},{0,-1},{0,1}}){int nx=x+offset[0],ny=y+offset[1];if(nx<0||nx>=width||ny<0||ny>=height||(original.getPixelRGBA(nx,ny)>>>24)<=64){edge=true;break;}}
                image.setPixelRGBA(x,y,edge?0xFFFFFFFF:0);
            }
            var id=mc.getTextureManager().register("classic_chalk",new DynamicTexture(image));CHALK.put(sprite,id);return id;
        }catch(Exception ex){return null;}
    }
    @Override public void render(ShopBlock.Data data,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        var mc=Minecraft.getInstance();var level=data.getLevel();if(level==null)return;
        // Sample exposed neighbours too: the mimic is no longer baked inside an opaque cube.
        int block=LightTexture.block(light),sky=LightTexture.sky(light);
        for(var direction:net.minecraft.core.Direction.values()){int sample=LevelRenderer.getLightColor(level,data.getBlockPos().relative(direction));block=Math.max(block,LightTexture.block(sample));sky=Math.max(sky,LightTexture.sky(sample));}
        int exposed=LightTexture.pack(block,sky);
        var mimic=data.mimic==null?(data.getBlockState().getBlock()==Content.WEAPON.get()?Blocks.STONE:Blocks.IRON_BLOCK).defaultBlockState():data.mimic;
        mimic=Mimics.connected(level,data.getBlockPos(),mimic);
        mc.getBlockRenderer().renderSingleBlock(mimic,pose,buffers,exposed,overlay);
        if(data.getBlockState().getBlock()!=Content.WEAPON.get()||data.item.isEmpty())return;
        var model=mc.getItemRenderer().getModel(data.item,level,mc.player,0);
        var texture=outline(model.getParticleIcon().contents().name());
        var facing=data.getBlockState().getValue(ShopBlock.FACING);
        pose.pushPose();
        pose.translate(.5+facing.getStepX()*.502,.5,.5+facing.getStepZ()*.502);
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-facing.toYRot()));
        pose.scale(.8f,.8f,1);
        if(texture!=null){
            // Opaque chalk pixels should write depth. The alpha test discards the background.
            var vertices=buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
            var transform=pose.last();
            int chalkLight=LightTexture.FULL_BRIGHT;
            vertices.vertex(transform.pose(),-.5f,-.5f,0).color(255,255,255,255).uv(0,1).overlayCoords(overlay).uv2(chalkLight).normal(transform.normal(),0,0,1).endVertex();
            vertices.vertex(transform.pose(),.5f,-.5f,0).color(255,255,255,255).uv(1,1).overlayCoords(overlay).uv2(chalkLight).normal(transform.normal(),0,0,1).endVertex();
            vertices.vertex(transform.pose(),.5f,.5f,0).color(255,255,255,255).uv(1,0).overlayCoords(overlay).uv2(chalkLight).normal(transform.normal(),0,0,1).endVertex();
            vertices.vertex(transform.pose(),-.5f,.5f,0).color(255,255,255,255).uv(0,0).overlayCoords(overlay).uv2(chalkLight).normal(transform.normal(),0,0,1).endVertex();
        }else mc.getItemRenderer().renderStatic(data.item,ItemDisplayContext.FIXED,exposed,overlay,pose,buffers,level,0);
        pose.popPose();
    }
}
