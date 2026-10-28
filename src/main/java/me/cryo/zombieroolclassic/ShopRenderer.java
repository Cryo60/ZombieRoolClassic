package me.cryo.zombieroolclassic;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.DoorBlock;

public final class ShopRenderer implements BlockEntityRenderer<ShopBlock.Data>{
    public ShopRenderer(BlockEntityRendererProvider.Context context){}
    @Override public void render(ShopBlock.Data data,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        if(data.mimic!=null){pose.pushPose();pose.translate(-.001,-.001,-.001);pose.scale(1.002f,1.002f,1.002f);Minecraft.getInstance().getBlockRenderer().renderSingleBlock(data.mimic,pose,buffers,light,overlay);pose.popPose();}
        if(!data.item.isEmpty()){pose.pushPose();pose.translate(.5,.5,-.015);pose.mulPose(Axis.YP.rotationDegrees(180));pose.scale(.7f,.7f,.03f);Minecraft.getInstance().getItemRenderer().renderStatic(data.item,ItemDisplayContext.FIXED,light,overlay,pose,buffers,data.getLevel(),0);pose.popPose();}
    }
}
