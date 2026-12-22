package me.cryo.zombieroolclassic;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Keep Legacy's hotbar, XP and hearts; replace just the two survival meters. */
public final class ClassicHud {
    private static final ResourceLocation BULLETS=new ResourceLocation("ammo","textures/font/bullets.png");
    private static final ResourceLocation ROCKETS=new ResourceLocation("ammo","textures/font/rockets.png");
    private static final ResourceLocation GRENADES=new ResourceLocation("ammo","textures/font/grenades.png");
    private static boolean visible(){var mc=Minecraft.getInstance();return ClientState.active&&mc.player!=null&&!mc.player.isSpectator()&&!mc.options.hideGui;}
    /** Called inside Factory API's transformed hotbar, before its matrix is restored. */
    public static void drawLockedSlots(GuiGraphics g){
        if(!visible())return;int left=g.guiWidth()/2-90,y=g.guiHeight()-18;
        for(int slot=Loadout.clientCapacity();slot<9;slot++){int x=left+slot*20+4;for(int pixel=0;pixel<10;pixel++){
            g.fill(x+pixel,y+pixel,x+pixel+2,y+pixel+2,0xFFFF3333);
            g.fill(x+pixel,y+9-pixel,x+pixel+2,y+11-pixel,0xFFFF3333);
        }}
    }
    /** Shares the exact scale, translation and opacity of Legacy's health element. */
    public static void drawMeters(GuiGraphics g){
        var mc=Minecraft.getInstance();if(!visible())return;
        int center=g.guiWidth()/2,height=g.guiHeight();var stack=mc.player.getMainHandItem();
        if(stack.getItem() instanceof GunItem){
            var spec=GunItem.spec(mc.level,stack);int ammo=GunItem.ammo(stack,spec),reserve=GunItem.reserve(stack,spec);
            String loaded=Integer.toString(ammo),total=Integer.toString(reserve);
            int left=center+10,right=center+91,barLeft=left+mc.font.width(loaded)+3,barRight=right-mc.font.width(total)-3;
            g.drawString(mc.font,loaded,left,height-39,0xFFFFFF);g.drawString(mc.font,total,right-mc.font.width(total),height-39,0xFFFFFF);
            drawAmmo(g,barLeft,height-40,Math.max(12,barRight-barLeft),ammo,spec.magazine(),!spec.action().equals("hitscan"));
        }
        // Draw the bitmap directly: font ascent must not move the armor replacement.
        int count=Math.max(0,Math.min(4,ClientState.grenades));
        g.pose().pushPose();int heartRows=(int)Math.ceil(mc.player.getMaxHealth()/20f);g.pose().translate(center-91,height-50-Math.max(0,heartRows-1)*10,0);g.pose().scale(.6f,.6f,1);
        g.blit(GRENADES,0,0,0,count*15,41,15,41,75);g.pose().popPose();
    }
    public static void draw(GuiGraphics g,Component interactKey){
        var mc=Minecraft.getInstance();if(!ClientState.active||mc.player==null||mc.options.hideGui)return;
        int width=g.guiWidth(),height=g.guiHeight(),center=width/2;
        g.drawString(mc.font,Component.translatable("zrc.hud.wave",ClientState.wave),8,8,0xFFFFFF);
        g.drawString(mc.font,Component.translatable("zrc.hud.flesh",ClientState.flesh),8,21,0xFFE0CC88);
        int barterY=62;var barterItems=new net.minecraft.world.item.Item[]{net.minecraft.world.item.Items.IRON_INGOT,net.minecraft.world.item.Items.CARROT,net.minecraft.world.item.Items.POTATO};int[] barterCounts={ClientState.iron,ClientState.carrot,ClientState.potato};for(int i=0;i<3;i++)if(barterCounts[i]>0){g.renderItem(new net.minecraft.world.item.ItemStack(barterItems[i]),8,barterY);g.drawString(mc.font,"× "+barterCounts[i],28,barterY+4,0xFFFFFF);barterY+=18;}
        int perkY=8;
        int[] colors={0xFFFF5555,0xFFFFFF55,0xFF55FF55,0xFFDD77FF,0xFFFFAA55,0xFF66CC88};
        for(var perk:Perks.Kind.values())if((ClientState.perks&1<<perk.ordinal())!=0){var name=perk.title();g.drawString(mc.font,name,width-mc.font.width(name)-8,perkY,colors[perk.ordinal()]);perkY+=12;}
        if(ClientState.doublePoints>0){var text=Component.translatable("zrc.hud.bonus",Component.translatable("item.zombierool_classic.double_points_bonus"),(ClientState.doublePoints+19)/20);g.drawString(mc.font,text,8,36,0xFFFFDD55);}
        if(ClientState.instantKill>0){var text=Component.translatable("zrc.hud.bonus",Component.translatable("item.zombierool_classic.instant_kill_bonus"),(ClientState.instantKill+19)/20);g.drawString(mc.font,text,8,48,0xFFFFDD55);}
        if(mc.screen==null&&!ClientState.prompt.getString().isBlank()){
            String prompt=ClientState.prompt.getString().replace("[F]","["+interactKey.getString()+"]");
            int y=height/2+28;
            float scale=Math.min(1f,(width-24f)/Math.max(1,mc.font.width(prompt)));
            g.pose().pushPose();g.pose().translate(center,y,0);g.pose().scale(scale,scale,1);g.drawCenteredString(mc.font,prompt,0,0,0xFFFFFF);g.pose().popPose();
            if(ClientState.holding){int x=center-60;g.fill(x,y+15,x+120,y+23,0xCC141414);g.renderOutline(x,y+15,120,8,0xFFAAAAAA);g.fill(x+1,y+16,x+1+Math.min(118,ClientState.progress*118/1000),y+22,0xFFEEEEEE);}
        }
    }
    public static void drawAmmo(GuiGraphics g,int x,int y,int width,int loaded,int capacity,boolean energy){
        capacity=Math.max(1,capacity);
        // One sprite per cartridge, including partial magazines; no rounding to ten states.
        if(energy){
            int cells=capacity,filled=Math.max(0,Math.min(capacity,loaded));
            g.pose().pushPose();g.pose().translate(x,y,0);g.pose().scale(width/(cells*8f),.5f,1);
            for(int cell=0;cell<cells;cell++)g.blit(ROCKETS,cell*8,0,0,cell<filled?72:0,8,18,33,90);
            g.pose().popPose();return;
        }
        g.pose().pushPose();g.pose().translate(x,y,0);g.pose().scale(width/(capacity*6f),.5f,1);
        for(int bullet=0;bullet<capacity;bullet++)g.blit(BULLETS,bullet*6,0,0,bullet<loaded?170:0,6,17,61,187);
        g.pose().popPose();
    }
}
