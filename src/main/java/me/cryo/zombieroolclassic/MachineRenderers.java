package me.cryo.zombieroolclassic;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;

/** Reuse the original vanilla models, textures and animations with a vertex color tint. */
public final class MachineRenderers {
    public static BlockEntityRenderer<ClassicMachines.BoxData> box(BlockEntityRendererProvider.Context context){
        var vanilla=new ChestRenderer<ClassicMachines.BoxData>(context);
        return (data,partial,pose,buffers,light,overlay)->vanilla.render(data,partial,pose,tint(buffers,.38f,.72f,1),light,overlay);
    }
    public static BlockEntityRenderer<ClassicMachines.PunchData> punch(BlockEntityRendererProvider.Context context){
        var book=new EnchantTableRenderer(context);
        return (data,partial,pose,buffers,light,overlay)->{
            var colored=tint(buffers,.8f,.4f,1);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(Blocks.ENCHANTING_TABLE.defaultBlockState(),pose,colored,light,overlay);
            book.render(data,partial,pose,colored,light,overlay);
        };
    }
    private static BlockEntityWithoutLevelRenderer items;
    public static BlockEntityWithoutLevelRenderer itemRenderer(){
        if(items==null){var mc=Minecraft.getInstance();items=new BlockEntityWithoutLevelRenderer(mc.getBlockEntityRenderDispatcher(),mc.getEntityModels()){
            @Override public void renderByItem(ItemStack stack,ItemDisplayContext display,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
                if(stack.is(Content.MYSTERY_BOX.get().asItem()))mc.getBlockEntityRenderDispatcher().renderItem(new ClassicMachines.BoxData(net.minecraft.core.BlockPos.ZERO,Content.MYSTERY_BOX.get().defaultBlockState()),pose,buffers,light,overlay);
                else if(stack.is(Content.PACK_A_PUNCH.get().asItem()))mc.getBlockRenderer().renderSingleBlock(Blocks.ENCHANTING_TABLE.defaultBlockState(),pose,tint(buffers,.8f,.4f,1),light,overlay);
            }
        };}return items;
    }
    private static MultiBufferSource tint(MultiBufferSource buffers,float red,float green,float blue){return type->new Tint(buffers.getBuffer(type),red,green,blue);}
    private record Tint(VertexConsumer delegate,float red,float green,float blue) implements VertexConsumer {
        public VertexConsumer vertex(double x,double y,double z){delegate.vertex(x,y,z);return this;}
        public VertexConsumer color(int r,int g,int b,int a){delegate.color(Math.round(r*red),Math.round(g*green),Math.round(b*blue),a);return this;}
        public VertexConsumer uv(float u,float v){delegate.uv(u,v);return this;}
        public VertexConsumer overlayCoords(int u,int v){delegate.overlayCoords(u,v);return this;}
        public VertexConsumer uv2(int u,int v){delegate.uv2(u,v);return this;}
        public VertexConsumer normal(float x,float y,float z){delegate.normal(x,y,z);return this;}
        public void endVertex(){delegate.endVertex();}
        public void defaultColor(int r,int g,int b,int a){delegate.defaultColor(Math.round(r*red),Math.round(g*green),Math.round(b*blue),a);}
        public void unsetDefaultColor(){delegate.unsetDefaultColor();}
    }
}
