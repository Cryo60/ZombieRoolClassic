package me.cryo.zombieroolclassic;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import wily.legacy.client.screen.Panel;

public final class ShopScreen extends AbstractContainerScreen<ShopMenu> {
    private final Panel panel;
    private EditBox price,channels;
    private int redstone;
    private String error="";
    public ShopScreen(ShopMenu menu,Inventory inventory,Component title){
        super(menu,inventory,title);imageWidth=256;imageHeight=menu.weapon?240:154;
        panel=Panel.centered(this,imageWidth,imageHeight);redstone=menu.redstone;
    }
    @Override protected void init(){
        super.init();panel.init();
        price=new EditBox(font,leftPos+95,topPos+38,70,20,Component.literal("Prix"));price.setMaxLength(6);price.setValue(Integer.toString(menu.price));price.setFilter(s->s.matches("[0-9]*"));addRenderableWidget(price);
        if(menu.weapon){
            addRenderableWidget(CycleButton.<Integer>builder(mode->Component.literal(switch(mode){case 1->"Continu";case 2->"Impulsion";default->"Désactivé";})).withValues(0,1,2).withInitialValue(redstone).create(leftPos+25,topPos+69,206,20,Component.literal("Redstone"),(b,value)->redstone=value));
        }else{
            channels=new EditBox(font,leftPos+95,topPos+70,136,20,Component.literal("Canaux"));channels.setMaxLength(128);channels.setValue(menu.channels);channels.setHint(Component.literal("1,2,3"));addRenderableWidget(channels);
        }
        addRenderableWidget(Button.builder(Component.literal("Enregistrer"),b->{
            try{int amount=Integer.parseInt(price.getValue());if(amount>100000)throw new IllegalArgumentException();if(channels!=null)Channels.parse(channels.getValue());Network.shop(menu.containerId,menu.pos,amount,channels==null?"":channels.getValue(),redstone);}
            catch(IllegalArgumentException ex){error="Prix ou canaux invalides";}
        }).bounds(leftPos+60,topPos+104,136,20).build());
    }
    @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){panel.render(g,mx,my,partial);if(menu.weapon)for(var slot:menu.slots){int x=leftPos+slot.x-1,y=topPos+slot.y-1;g.fill(x,y,x+18,y+18,0xFF373737);g.fill(x+1,y+1,x+17,y+17,0xFF8B8B8B);g.fill(x+1,y+17,x+18,y+18,0xFFFFFFFF);g.fill(x+17,y+1,x+18,y+18,0xFFFFFFFF);}}
    @Override protected void renderLabels(GuiGraphics g,int mx,int my){
        g.drawCenteredString(font,menu.weapon?"Arme murale":"Obstacle achetable",imageWidth/2,14,0xFFFFFF);
        g.drawString(font,"Prix",25,44,0xFFFFFF);
        if(menu.weapon){g.drawString(font,"Arme",180,28,0xFFFFFF);g.drawString(font,"Choisir une arme dans l'inventaire",25,129,0xFFFFFF);}
        else g.drawString(font,"Canaux",25,76,0xFFFFFF);
        if(!error.isEmpty())g.drawString(font,error,25,menu.weapon?225:135,0xFFFF6666);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){renderBackground(g);super.render(g,mx,my,partial);renderTooltip(g,mx,my);}
    @Override public boolean isPauseScreen(){return false;}
}
