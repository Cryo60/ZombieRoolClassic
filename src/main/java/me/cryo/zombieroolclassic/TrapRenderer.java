package me.cryo.zombieroolclassic;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** Continuous geometry for extending spikes and ceiling-to-floor electric arcs. */
public final class TrapRenderer implements BlockEntityRenderer<Traps.Data> {
    private static final ResourceLocation STEEL=new ResourceLocation("minecraft","textures/block/iron_block.png");
    public TrapRenderer(BlockEntityRendererProvider.Context context){}
    @Override public int getViewDistance(){return 64;}
    @Override public void render(Traps.Data data,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        var level=data.getLevel();if(level==null||!data.getBlockState().getValue(Traps.TrapBlock.POWERED))return;
        long time=level.getGameTime();
        if(data.kind()==Traps.Kind.SPIKES){
            float height=Traps.spikeExtension(time,partial)*1.2f;if(height<=.001f)return;
            var vertices=buffers.getBuffer(RenderType.entitySolid(STEEL));
            for(int x=0;x<3;x++)for(int z=0;z<3;z++){
                float cx=.2f+x*.3f,cz=.2f+z*.3f,r=.075f,y=.125f;
                float[][] corners={{cx-r,y,cz-r},{cx-r,y,cz+r},{cx+r,y,cz+r},{cx+r,y,cz-r}};
                for(int side=0;side<4;side++){
                    var a=corners[side];var b=corners[(side+1)%4];
                    var normal=new Vec3(b[0]-a[0],0,b[2]-a[2]).cross(new Vec3(cx-a[0],height,cz-a[2])).normalize();
                    steel(vertices,pose,a[0],y,a[2],0,1,light,overlay,normal);
                    steel(vertices,pose,b[0],y,b[2],1,1,light,overlay,normal);
                    steel(vertices,pose,cx,y+height,cz,.5f,0,light,overlay,normal);
                    steel(vertices,pose,cx,y+height,cz,.5f,0,light,overlay,normal);
                }
            }
        }else if(data.kind()==Traps.Kind.ELECTRIC){
            var vertices=buffers.getBuffer(RenderType.lightning());
            var start=data.source().subtract(Vec3.atLowerCornerOf(data.getBlockPos()));
            var end=data.end().subtract(Vec3.atLowerCornerOf(data.getBlockPos()));
            var random=new java.util.Random(data.getBlockPos().asLong()^(time/2)*341873128712L);
            for(int arc=0;arc<3;arc++){
                var offset=new Vec3((arc-1)*.27,0,0);var from=start.add(offset);int steps=Math.max(2,(int)(start.distanceTo(end)*3));
                for(int i=1;i<=steps;i++){
                    var to=start.lerp(end,i/(double)steps).add(offset);
                    if(i<steps)to=to.add((random.nextDouble()-.5)*.35,0,(random.nextDouble()-.5)*.35);
                    ribbon(vertices,pose,from,to,.055f,30,150,255,130);
                    ribbon(vertices,pose,from,to,.018f,210,250,255,255);from=to;
                }
            }
        }
    }
    private static void steel(VertexConsumer v,PoseStack p,float x,float y,float z,float u,float w,int light,int overlay,Vec3 n){
        v.vertex(p.last().pose(),x,y,z).color(220,230,240,255).uv(u,w).overlayCoords(overlay).uv2(light).normal(p.last().normal(),(float)n.x,(float)n.y,(float)n.z).endVertex();
    }
    private static void ribbon(VertexConsumer v,PoseStack p,Vec3 a,Vec3 b,float width,int r,int g,int blue,int alpha){
        for(var offset:new Vec3[]{new Vec3(width,0,0),new Vec3(0,0,width)}){
            for(var point:new Vec3[]{a.subtract(offset),a.add(offset),b.add(offset),b.subtract(offset)})
                v.vertex(p.last().pose(),(float)point.x,(float)point.y,(float)point.z).color(r,g,blue,alpha).endVertex();
        }
    }
}
