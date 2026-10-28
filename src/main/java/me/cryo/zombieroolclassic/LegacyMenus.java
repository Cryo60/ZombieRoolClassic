package me.cryo.zombieroolclassic;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.*;
import wily.legacy.client.screen.*;
import java.nio.file.*;
import java.util.*;

/** Native Legacy4J panels and vertical navigation, including controller focus and tooltips. */
@OnlyIn(Dist.CLIENT)
public class LegacyMenus extends PanelVListScreen {
    public LegacyMenus(Screen parent){
        super(parent,s->Panel.centered(s,()->280,()->Math.min(260,s.height-16)),Component.literal("ZombieRool Classic"));
        renderableVList.addRenderable(Button.builder(Component.literal("Démarrer une partie"),b->{command("zrc start");Minecraft.getInstance().setScreen(null);}).build());
        renderableVList.addRenderable(Button.builder(Component.literal("Terminer et restaurer la map"),b->{command("zrc stop");Minecraft.getInstance().setScreen(null);}).build());
        renderableVList.addRenderable(Button.builder(Component.literal("Texture kit"),b->Network.kit("open",0,"",new byte[0])).build());
        renderableVList.addRenderable(Button.builder(Component.literal("Brouillard blanc : 8 → 64"),b->command("zrc fog 8 64")).build());
        renderableVList.addRenderable(Button.builder(Component.literal("Désactiver le brouillard"),b->command("zrc fog off")).build());
        renderableVList.addRenderable(Button.builder(Component.literal("Recharger les packs et scripts"),b->command("zrc reload")).build());
        renderableVList.addRenderable(Button.builder(Component.literal("État de la partie"),b->command("zrc status")).build());
        renderableVList.addRenderable(Button.builder(Component.literal("Retour au jeu"),b->Minecraft.getInstance().setScreen(null)).build());
    }
    static void command(String command){var p=Minecraft.getInstance().player;if(p!=null)p.connection.sendCommand(command);}
    @Override public boolean isPauseScreen(){return false;}

    public static final class Spawner extends PanelBackgroundScreen {
        private final String settings;
        public Spawner(Screen parent,String settings){super(parent,s->Panel.centered(s,()->300,()->190),Component.literal("Canaux du spawner"));this.settings=settings;}
        @Override protected void init(){super.init();String[] parts=settings.split(":",-1);int x=panel.x+12,y=panel.y+30,w=panel.width-24;var start=new EditBox(font,x,y,w,20,Component.literal("Canaux de départ"));start.setValue(parts.length>1?parts[1]:"0");start.setMaxLength(128);addRenderableWidget(start);var stop=new EditBox(font,x,y+48,w,20,Component.literal("Canaux d'arrêt"));stop.setValue(parts.length>2?parts[2]:"0");stop.setMaxLength(128);addRenderableWidget(stop);addRenderableWidget(Button.builder(Component.literal("Enregistrer"),b->{command("zrc spawner \""+start.getValue()+"\" \""+stop.getValue()+"\"");onClose();}).bounds(x,y+87,w,20).build());}
        @Override public void render(GuiGraphics g,int mx,int my,float t){super.render(g,mx,my,t);g.drawString(font,"Départ (0 = actif dès le début)",panel.x+12,panel.y+16,0xFFFFFF);g.drawString(font,"Arrêt (0 = aucun)",panel.x+12,panel.y+62,0xFFFFFF);}
        @Override public boolean isPauseScreen(){return false;}
    }

    @OnlyIn(Dist.CLIENT)
    public static final class Shop extends PanelBackgroundScreen {
        private int price;
        private final String initialPos;
        private EditBox from,to,channels;
        public Shop(Screen parent,String settings){super(parent,s->Panel.centered(s,()->300,()->Math.min(260,s.height-16)),Component.literal("Achat Classic"));String[] parts=settings.split(":");price=Integer.parseInt(parts[1]);initialPos=parts[2]+" "+parts[3]+" "+parts[4];}
        private void button(String title,int x,int y,int w,Runnable action){addRenderableWidget(Button.builder(Component.literal(title),b->action.run()).bounds(x,y,w,20).build());}
        private void price(int delta){price=Math.max(0,Math.min(100000,price+delta));command("zrc shop price "+price);rebuildWidgets();}
        @Override protected void init(){super.init();int x=panel.x+12,y=panel.y+30,w=panel.width-24;
            button("-10",x,y,w/4-3,()->price(-10));button("-1",x+w/4,y,w/4-3,()->price(-1));button("+1",x+w/2,y,w/4-3,()->price(1));button("+10",x+3*w/4,y,w/4-3,()->price(10));
            button("Vendre l'item tenu en main",x,y+25,w,()->command("zrc shop item"));
            String oldFrom=from==null?initialPos:from.getValue(),oldTo=to==null?initialPos:to.getValue();
            from=new EditBox(font,x,y+65,w,18,Component.literal("Début de l'obstacle : x y z"));from.setMaxLength(80);from.setValue(oldFrom);addRenderableWidget(from);
            to=new EditBox(font,x,y+90,w,18,Component.literal("Fin de l'obstacle : x y z"));to.setMaxLength(80);to.setValue(oldTo);addRenderableWidget(to);
            button("Définir la zone de l'obstacle",x,y+115,w,()->command("zrc shop region "+from.getValue()+" "+to.getValue()));
            channels=new EditBox(font,x,y+140,w/2-4,18,Component.literal("Canaux à déverrouiller"));channels.setHint(Component.literal("Canaux : 1,2,3"));channels.setMaxLength(128);addRenderableWidget(channels);
            button("Canaux",x+w/2,y+140,w/2,()->command("zrc shop channels \""+channels.getValue()+"\""));
            button("Retour",x,panel.y+panel.height-32,w,this::onClose);
        }
        @Override public void render(GuiGraphics g,int mx,int my,float partial){super.render(g,mx,my,partial);g.drawCenteredString(font,"Prix : "+price+" chairs putréfiées",panel.x+panel.width/2,panel.y+13,0xFFFFFF);}
        @Override public boolean isPauseScreen(){return false;}
    }

    @OnlyIn(Dist.CLIENT)
    public static final class Kit extends PanelBackgroundScreen {
        private static int selected;
        private int page;
        private int shapeIndex;
        private String folder="";
        private EditBox destination;
        private String status="";
        public Kit(Screen parent){super(parent,s->Panel.centered(s,()->Math.min(540,s.width-16),()->Math.min(310,s.height-16)),Component.literal("Texture kit"));}
        private Button button(String label,int x,int y,int width,int height,Runnable action){return addRenderableWidget(Button.builder(Component.literal(label),b->action.run()).bounds(x,y,width,height).build());}
        public void refresh(){if(minecraft!=null)rebuildWidgets();}
        private static String parent(String name){int i=name.lastIndexOf('/');return i<0?"":name.substring(0,i);}
        @Override protected void init(){
            super.init();int x=panel.x+10,y=panel.y+12,w=panel.width-20,left=Math.min(210,w/2),right=x+left+10,rw=w-left-10;
            String typed=destination==null?"":destination.getValue();
            button("< Slot",x,y,55,20,()->{selected=Math.floorMod(selected-1,32);refresh();});
            button("Slot "+(selected+1),x+58,y,70,20,()->{});
            button("Slot >",x+131,y,left-131,20,()->{selected=(selected+1)%32;refresh();});
            button("Dossier parent",x,y+25,left,18,()->{folder=parent(folder);page=0;refresh();});
            var entries=new TreeSet<String>();String prefix=folder.isEmpty()?"":folder+"/";
            for(String file:ClientState.kit.catalog())if(file.startsWith(prefix)){
                String rest=file.substring(prefix.length());int slash=rest.indexOf('/');entries.add(slash<0?file:prefix+rest.substring(0,slash)+"/");
            }
            var rows=new ArrayList<>(entries);int count=Math.max(3,(panel.height-116)/21),pages=Math.max(1,(rows.size()+count-1)/count);page=Math.max(0,Math.min(page,pages-1));
            for(int i=0;i<count&&page*count+i<rows.size();i++){
                String name=rows.get(page*count+i);boolean directory=name.endsWith("/");String shortName=name.substring(prefix.length());
                button((directory?"[+] ":"")+shortName,x,y+47+i*21,left,20,()->{
                    if(directory){folder=name.substring(0,name.length()-1);page=0;refresh();}else Network.kit("apply",selected,name,new byte[0]);
                });
            }
            int bottom=panel.y+panel.height-55;
            button("<",x,bottom,30,20,()->{page--;refresh();});button((page+1)+" / "+pages,x+34,bottom,left-68,20,()->{});button(">",x+left-30,bottom,30,20,()->{page++;refresh();});
            if(rw<230){button("Forme : "+TextureKit.SHAPES.get(shapeIndex),right,y+25,rw,20,()->{shapeIndex=(shapeIndex+1)%TextureKit.SHAPES.size();refresh();});button("Obtenir la forme",right,y+49,rw,20,()->Network.kit("give",selected,TextureKit.SHAPES.get(shapeIndex),new byte[0]));}
            else for(int i=0;i<TextureKit.SHAPES.size();i++){
                String shape=TextureKit.SHAPES.get(i);int bx=right+(i%5)*(rw/5),by=y+25+(i/5)*23;
                button(switch(shape){case "cube"->"Cube";case "stairs"->"Escalier";case "slab"->"Dalle";case "fence"->"Barrière";case "wall"->"Muret";case "pane"->"Vitre";case "door"->"Porte";case "head"->"Tête";case "water"->"Eau";default->"Item";},bx,by,rw/5-2,20,()->Network.kit("give",selected,shape,new byte[0]));
            }
            button("Son : "+ClientState.kit.sounds()[selected],right,y+75,rw,20,()->{var sounds=new ArrayList<>(TextureKit.SOUNDS.keySet());int index=sounds.indexOf(ClientState.kit.sounds()[selected]);Network.kit("sound",selected,sounds.get((index+1)%sounds.size()),new byte[0]);});
            button("Opacité : "+Math.round(ClientState.kit.opacity()[selected]*100)+"%",right,y+99,rw,20,()->{float value=Math.round((ClientState.kit.opacity()[selected]-.1f)*10)/10f;if(value<0)value=1;Network.kit("opacity",selected,Float.toString(value),new byte[0]);});
            button("Éditeur de pixels / atlas",right,y+123,rw,20,()->minecraft.setScreen(new PixelEditor(this,selected)));
            destination=new EditBox(font,right,y+148,rw,18,Component.literal("Dossier"));destination.setHint(Component.literal("Nom du dossier"));destination.setMaxLength(128);destination.setValue(typed);addRenderableWidget(destination);
            button("Créer dossier",right,y+170,rw/2-2,20,()->Network.kit("mkdir",selected,destination.getValue(),new byte[0]));
            button("Déplacer",right+rw/2+2,y+170,rw/2-2,20,()->Network.kit("move",selected,destination.getValue(),new byte[0]));
            button("Retour",x,panel.y+panel.height-30,w,20,this::onClose);
        }
        @Override public void onFilesDrop(List<Path> paths){
            int slot=selected;
            for(Path path:paths.stream().limit(32).toList())try{
                byte[] bytes=Packs.png(path,false);String name=path.getFileName().toString().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_.-]","_");
                String target=folder.startsWith("world/")?folder.substring(6)+"/"+name:name;
                Network.kit("upload",slot,target,bytes);slot=(slot+1)%32;status="Import envoyé";
            }catch(Exception e){status=e.getMessage();}
        }
        @Override public void render(GuiGraphics g,int mx,int my,float partial){super.render(g,mx,my,partial);String name=ClientState.kit.names()[selected];g.drawString(font,font.plainSubstrByWidth(name==null?"":name,panel.width-30),panel.x+12,panel.y-12,0xFFFFFF);if(!status.isEmpty())g.drawString(font,font.plainSubstrByWidth(status,panel.width-20),panel.x+10,panel.y+panel.height+3,0xFFFFFF);}
        @Override public boolean isPauseScreen(){return false;}
    }

    @OnlyIn(Dist.CLIENT)
    public static final class PixelEditor extends PanelBackgroundScreen {
        private final int slot;
        private java.awt.image.BufferedImage image;
        private int frame,color=0xFFFFFFFF,cell,canvasX,canvasY,paletteColumns;
        private EditBox filename,hex;
        private String error="";
        private static final int[] PALETTE={0xFFFFFFFF,0xFF000000,0xFF808080,0xFFC0C0C0,0xFF804020,0xFF402000,0xFFFF0000,0xFFFF8000,0xFFFFFF00,0xFF008000,0xFF00FF00,0xFF00FFFF,0xFF0000FF,0xFF8000FF,0xFFFF80C0,0x00000000};
        public PixelEditor(Screen parent,int slot){super(parent,s->Panel.centered(s,()->Math.min(440,s.width-16),()->Math.min(330,s.height-16)),Component.literal("Éditeur de pixels"));this.slot=slot;
            byte[] data=ClientHooks.texture(slot);try{if(data!=null)image=javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(data));}catch(java.io.IOException ignored){}
            if(image==null)image=new java.awt.image.BufferedImage(32,32,java.awt.image.BufferedImage.TYPE_INT_ARGB);
        }
        private void button(String title,int x,int y,int w,Runnable run){addRenderableWidget(Button.builder(Component.literal(title),b->run.run()).bounds(x,y,w,20).build());}
        @Override protected void init(){super.init();int x=panel.x+12,y=panel.y+12,right=x+Math.min(205,panel.width/2),w=panel.x+panel.width-right-12;
            cell=Math.max(1,Math.min((panel.width/2-20)/image.getWidth(),(panel.height-70)/image.getWidth()));canvasX=x;canvasY=y+24;
            filename=new EditBox(font,right,y,w,18,Component.literal("Nom"));filename.setValue("custom/texture_"+(slot+1));filename.setMaxLength(128);addRenderableWidget(filename);
            hex=new EditBox(font,right,y+24,w,18,Component.literal("Couleur ARGB"));hex.setValue("FFFFFFFF");hex.setMaxLength(8);hex.setResponder(value->{try{color=(int)Long.parseLong(value,16);}catch(NumberFormatException ignored){}});addRenderableWidget(hex);
            paletteColumns=panel.height<290?8:4;
            for(int i=0;i<PALETTE.length;i++){final int c=PALETTE[i];button("■",right+(i%paletteColumns)*(w/paletteColumns),y+49+(i/paletteColumns)*22,w/paletteColumns-2,()->{color=c;hex.setValue(String.format("%08X",c));});}
            int controls=y+49+(16/paletteColumns)*22+4;
            button("Frame <",right,controls,w/2-2,()->frame=Math.floorMod(frame-1,image.getHeight()/image.getWidth()));button("Frame >",right+w/2,controls,w/2,()->frame=(frame+1)%(image.getHeight()/image.getWidth()));
            button("Dupliquer la frame",right,controls+23,w,()->{
                if(image.getHeight()/image.getWidth()>=64)return;var copy=new java.awt.image.BufferedImage(image.getWidth(),image.getHeight()+image.getWidth(),java.awt.image.BufferedImage.TYPE_INT_ARGB);var g=copy.createGraphics();g.drawImage(image,0,0,null);g.drawImage(image.getSubimage(0,frame*image.getWidth(),image.getWidth(),image.getWidth()),0,image.getHeight(),null);g.dispose();image=copy;frame=image.getHeight()/image.getWidth()-1;
            });
            button("Enregistrer",right,panel.y+panel.height-50,w,()->{try{var out=new java.io.ByteArrayOutputStream();javax.imageio.ImageIO.write(image,"png",out);Packs.validatePng(out.toByteArray(),false);Network.kit("upload",slot,filename.getValue(),out.toByteArray());onClose();}catch(Exception e){error=e.getMessage();}});
            button("Retour",x,panel.y+panel.height-26,panel.width-24,this::onClose);
        }
        private boolean paint(double mx,double my){int x=(int)(mx-canvasX)/cell,y=(int)(my-canvasY)/cell;if(mx<canvasX||my<canvasY||x<0||y<0||x>=image.getWidth()||y>=image.getWidth())return false;image.setRGB(x,y+frame*image.getWidth(),color);return true;}
        @Override public boolean mouseClicked(double x,double y,int button){return button==0&&paint(x,y)||super.mouseClicked(x,y,button);}
        @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){return button==0&&paint(x,y)||super.mouseDragged(x,y,button,dx,dy);}
        @Override public void onFilesDrop(List<Path> files){if(files.isEmpty())return;try{byte[] bytes=Packs.png(files.get(0),false);image=javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(bytes));frame=0;rebuildWidgets();}catch(Exception e){error=e.getMessage();}}
        @Override public void render(GuiGraphics g,int mx,int my,float partial){super.render(g,mx,my,partial);for(int y=0;y<image.getWidth();y++)for(int x=0;x<image.getWidth();x++){int left=canvasX+x*cell,top=canvasY+y*cell;g.fill(left,top,left+cell,top+cell,(x+y)%2==0?0xFFAAAAAA:0xFF666666);g.fill(left,top,left+cell,top+cell,image.getRGB(x,y+frame*image.getWidth()));}int right=panel.x+12+Math.min(205,panel.width/2),w=panel.x+panel.width-right-12;for(int i=0;i<PALETTE.length;i++){int x=right+(i%paletteColumns)*(w/paletteColumns)+3,y=panel.y+12+49+(i/paletteColumns)*22+4;g.fill(x,y,x+w/paletteColumns-8,y+12,PALETTE[i]==0?0xFF777777:PALETTE[i]);}g.drawString(font,"Frame "+(frame+1)+" / "+image.getHeight()/image.getWidth(),canvasX,canvasY-14,0xFFFFFF);if(!error.isEmpty())g.drawString(font,error,panel.x+12,panel.y+panel.height+3,0xFF8888);}
        @Override public boolean isPauseScreen(){return false;}
    }
}
