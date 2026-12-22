package me.cryo.zombieroolclassic;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import java.util.*;

/** Client-only visual effect. Physical collisions and server block states stay intact. */
public final class DoorFade {
    private static final Map<BlockPos,Integer> NEAR=new HashMap<>();
    private static volatile Set<BlockPos> faded=Set.of();
    private static net.minecraft.client.multiplayer.ClientLevel world;
    static boolean fadeable(net.minecraft.world.level.block.state.BlockState state){return state.getBlock() instanceof DoorBlock && !(state.getBlock() instanceof Defense.Barricade);}
    public static boolean hidden(BlockPos pos){return faded.contains(pos);}
    public static void tick(){
        var mc=Minecraft.getInstance();
        if(world!=mc.level){world=mc.level;NEAR.clear();faded=Set.of();}
        var next=new HashSet<BlockPos>();var nearby=new HashSet<BlockPos>();
        if(ClientState.active&&mc.level!=null&&mc.player!=null&&!mc.player.isSpectator()){
            var center=mc.player.blockPosition();
            for(var pos:BlockPos.betweenClosed(center.offset(-3,-2,-3),center.offset(3,3,3)))if(fadeable(mc.level.getBlockState(pos))&&new net.minecraft.world.phys.AABB(pos).distanceToSqr(mc.player.position())<=6.25){var key=pos.immutable();nearby.add(key);int ticks=NEAR.merge(key,1,(a,b)->Math.min(40,a+b));if(ticks>=40)next.add(key);}
        }
        NEAR.keySet().retainAll(nearby);
        if(!next.equals(faded)){
            var changed=new HashSet<>(faded);changed.addAll(next);var previous=faded;faded=Set.copyOf(next);
            if(mc.level!=null)for(var pos:changed)if(previous.contains(pos)!=next.contains(pos))mc.levelRenderer.setBlocksDirty(pos.getX(),pos.getY(),pos.getZ(),pos.getX(),pos.getY(),pos.getZ());
        }
    }
    public static void render(RenderLevelStageEvent event){
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS||faded.isEmpty())return;
        var mc=Minecraft.getInstance();if(mc.level==null)return;
        var pose=event.getPoseStack();var camera=event.getCamera().getPosition();var buffers=mc.renderBuffers().bufferSource();
        var type=RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS);
        MultiBufferSource translucent=ignored->new AlphaConsumer(buffers.getBuffer(type));
        for(var pos:faded){var state=mc.level.getBlockState(pos);if(!fadeable(state))continue;pose.pushPose();pose.translate(pos.getX()-camera.x,pos.getY()-camera.y,pos.getZ()-camera.z);mc.getBlockRenderer().renderSingleBlock(state,pose,translucent,LevelRenderer.getLightColor(mc.level,pos),OverlayTexture.NO_OVERLAY);pose.popPose();}
        buffers.endBatch(type);
    }
    private record AlphaConsumer(VertexConsumer delegate) implements VertexConsumer {
        public VertexConsumer vertex(double x,double y,double z){delegate.vertex(x,y,z);return this;}
        public VertexConsumer color(int r,int g,int b,int a){delegate.color(r,g,b,Math.round(a*.22f));return this;}
        public VertexConsumer uv(float u,float v){delegate.uv(u,v);return this;}
        public VertexConsumer overlayCoords(int u,int v){delegate.overlayCoords(u,v);return this;}
        public VertexConsumer uv2(int u,int v){delegate.uv2(u,v);return this;}
        public VertexConsumer normal(float x,float y,float z){delegate.normal(x,y,z);return this;}
        public void endVertex(){delegate.endVertex();}
        public void defaultColor(int r,int g,int b,int a){delegate.defaultColor(r,g,b,Math.round(a*.22f));}
        public void unsetDefaultColor(){delegate.unsetDefaultColor();}
    }
}
