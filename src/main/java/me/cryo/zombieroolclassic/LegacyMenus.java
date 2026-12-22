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
        super(parent,s->Panel.centered(s,()->280,()->Math.min(260,s.height-16)),Text.of("ZombieRool Classic"));
        renderableVList.addRenderable(Button.builder(Text.of("Démarrer une partie"),b->{command("zrc start");Minecraft.getInstance().setScreen(null);}).build());
        renderableVList.addRenderable(Button.builder(Text.of("Terminer et restaurer la map"),b->{command("zrc stop");Minecraft.getInstance().setScreen(null);}).build());
        renderableVList.addRenderable(Button.builder(Text.of("Texture kit"),b->Network.kit("open",0,"",new byte[0])).build());
        renderableVList.addRenderable(Button.builder(Text.of("Catalogue créatif Classic"),b->ClassicCatalog.open(this)).build());
        renderableVList.addRenderable(Button.builder(Text.of("Brouillard blanc : 8 → 64"),b->command("zrc fog 8 64")).build());
        renderableVList.addRenderable(Button.builder(Text.of("Désactiver le brouillard"),b->command("zrc fog off")).build());
        renderableVList.addRenderable(Button.builder(Text.of("Recharger les packs et scripts"),b->command("zrc reload")).build());
        renderableVList.addRenderable(Button.builder(Text.of("État de la partie"),b->command("zrc status")).build());
        renderableVList.addRenderable(Button.builder(Text.of("Retour au jeu"),b->Minecraft.getInstance().setScreen(null)).build());
    }
    static void command(String command){var p=Minecraft.getInstance().player;if(p!=null)p.connection.sendCommand(command);}
    @Override public boolean isPauseScreen(){return false;}

    public static final class Perk extends PanelBackgroundScreen {
        private final String id;private final int cost;
        public Perk(Screen parent,String settings){super(parent,s->Panel.centered(s,()->280,()->135),Component.translatable("zrc.perk.settings"));var parts=settings.split(":");id=parts[1];cost=Integer.parseInt(parts[2]);}
        @Override protected void init(){super.init();var price=new EditBox(font,panel.x+15,panel.y+42,panel.width-30,20,Component.translatable("zrc.ui.price"));price.setMaxLength(6);price.setFilter(s->s.matches("[0-9]*"));price.setValue(Integer.toString(cost));addRenderableWidget(price);addRenderableWidget(Button.builder(Component.translatable("zrc.ui.save"),b->{try{int value=Integer.parseInt(price.getValue());if(value>100000)return;command("zrc perk price "+id+" "+value);onClose();}catch(NumberFormatException ignored){}}).bounds(panel.x+15,panel.y+85,panel.width-30,20).build());}
        @Override public void render(GuiGraphics g,int mx,int my,float t){super.render(g,mx,my,t);g.drawCenteredString(font,Component.translatable("zrc.perk.price_for_all",Component.translatable("perk.zombierool_classic."+id)),panel.x+panel.width/2,panel.y+22,0xFFFFFF);}
        @Override public boolean isPauseScreen(){return false;}
    }

    public static final class Spawner extends PanelBackgroundScreen {
        private final String settings;
        public Spawner(Screen parent,String settings){super(parent,s->Panel.centered(s,()->300,()->190),Text.of("Canaux du spawner"));this.settings=settings;}
        @Override protected void init(){super.init();String[] parts=settings.split(":",-1);int x=panel.x+12,y=panel.y+30,w=panel.width-24;var start=new EditBox(font,x,y,w,20,Text.of("Canaux de départ"));start.setValue(parts.length>4?parts[4]:"0");start.setMaxLength(128);addRenderableWidget(start);var stop=new EditBox(font,x,y+48,w,20,Text.of("Canaux d'arrêt"));stop.setValue(parts.length>5?parts[5]:"0");stop.setMaxLength(128);addRenderableWidget(stop);addRenderableWidget(Button.builder(Text.of("Enregistrer"),b->{Network.spawner(new net.minecraft.core.BlockPos(Integer.parseInt(parts[1]),Integer.parseInt(parts[2]),Integer.parseInt(parts[3])),start.getValue(),stop.getValue());onClose();}).bounds(x,y+87,w,20).build());}
        @Override public void render(GuiGraphics g,int mx,int my,float t){super.render(g,mx,my,t);g.drawString(font,Text.of("Départ (0 = actif dès le début)"),panel.x+12,panel.y+16,0xFFFFFF);g.drawString(font,Text.of("Arrêt (0 = aucun)"),panel.x+12,panel.y+62,0xFFFFFF);}
        @Override public boolean isPauseScreen(){return false;}
    }

    @OnlyIn(Dist.CLIENT)
    public static final class Trap extends PanelBackgroundScreen {
        private final String[] settings;
        private String error="";
        public Trap(Screen parent,String settings){super(parent,s->Panel.centered(s,()->Math.min(330,s.width-16),()->Math.min(255,s.height-16)),Text.of("zrc.trap.settings"));this.settings=settings.split(":");}
        private EditBox field(String key,String value,int y){var field=new EditBox(font,panel.x+panel.width/2,y,panel.width/2-12,18,Text.of(key));field.setMaxLength(6);field.setFilter(s->s.matches("[0-9]*"));field.setValue(value);addRenderableWidget(field);return field;}
        @Override protected void init(){
            super.init();boolean control=Boolean.parseBoolean(settings[4]);int y=panel.y+28;
            var channel=field("zrc.trap.channel",settings[5],y);var price=control?field("zrc.ui.price",settings[6],y+28):null;
            var duration=control?field("zrc.trap.duration",settings[7],y+56):null;var cooldown=control?field("zrc.trap.delay",settings[8],y+84):null;
            addRenderableWidget(Button.builder(Text.of("Enregistrer"),b->{try{Network.trap(new net.minecraft.core.BlockPos(Integer.parseInt(settings[1]),Integer.parseInt(settings[2]),Integer.parseInt(settings[3])),Integer.parseInt(channel.getValue()),control?Integer.parseInt(price.getValue()):10,control?Integer.parseInt(duration.getValue()):30,control?Integer.parseInt(cooldown.getValue()):30);onClose();}catch(NumberFormatException ex){error=Text.string("zrc.trap.invalid");}}).bounds(panel.x+12,panel.y+panel.height-52,panel.width-24,20).build());
            addRenderableWidget(Button.builder(Text.of("Retour"),b->onClose()).bounds(panel.x+12,panel.y+panel.height-28,panel.width-24,20).build());
        }
        @Override public void render(GuiGraphics g,int mx,int my,float partial){super.render(g,mx,my,partial);String[] labels={"zrc.trap.channel","zrc.ui.price","zrc.trap.duration","zrc.trap.delay"};for(int i=0;i<(Boolean.parseBoolean(settings[4])?4:1);i++)g.drawString(font,Text.of(labels[i]),panel.x+12,panel.y+32+i*28,0xFFFFFF);if(!error.isEmpty())g.drawString(font,error,panel.x+12,panel.y+panel.height-68,0xFF8888);}
    }

    @OnlyIn(Dist.CLIENT)
    public static final class Kit extends PanelBackgroundScreen {
        private static int selected;
        private int page;
        private String folder="world",status="";
        public Kit(Screen parent){super(parent,s->Panel.centered(s,()->Math.min(540,s.width-16),()->Math.min(310,s.height-16)),Text.of("Texture kit"));}
        private Button button(String label,int x,int y,int width,int height,Runnable action){return addRenderableWidget(Button.builder(Text.of(label),b->action.run()).bounds(x,y,width,height).build());}
        public void refresh(){if(minecraft!=null)rebuildWidgets();}
        private String shapeName(String shape){return Text.string(switch(shape){case "cube"->"Cube";case "stairs"->"Escalier";case "slab"->"Dalle";case "fence"->"Barrière";case "wall"->"Muret";case "pane"->"Vitre";case "door"->"Porte";case "head"->"Tête";case "water"->"Eau";default->"Item";});}
        private boolean hasSelection(){var name=ClientState.kit.names()[selected];return name!=null&&!name.isBlank();}
        private void select(String name){
            int slot=TextureKit.importSlot(ClientState.kit.names(),name);
            if(slot<0){status=Text.string("zrc.kit.full");return;}
            selected=slot;Network.kit("apply",selected,name,new byte[0]);
        }
        private void importFiles(){
            try(var stack=org.lwjgl.system.MemoryStack.stackPush()){
                var filters=stack.mallocPointer(1);filters.put(stack.UTF8("*.png")).flip();
                String files=org.lwjgl.util.tinyfd.TinyFileDialogs.tinyfd_openFileDialog(Text.string("zrc.kit.import"),"",filters,"PNG",true);
                if(files!=null)onFilesDrop(Arrays.stream(files.split("\\|" )).map(Path::of).toList());
            }
        }
        @Override protected void init(){
            super.init();int x=panel.x+10,y=panel.y+12,w=panel.width-20,left=Math.min(210,w/2),right=x+left+10,rw=w-left-10;
            button("zrc.kit.mine",x,y,left/2-2,20,()->{folder="world";page=0;refresh();});
            button("ZombieRool",x+left/2+2,y,left/2-2,20,()->{folder="zombierool";page=0;refresh();});
            button("zrc.kit.import",x,y+24,left,20,this::importFiles);
            button(Text.string("Dossier parent"),x,y+48,left,18,()->{int slash=folder.lastIndexOf('/');if(slash>0)folder=folder.substring(0,slash);page=0;refresh();});
            var entries=new TreeSet<String>();String prefix=folder+"/";
            for(String file:ClientState.kit.catalog())if(file.startsWith(prefix)){String rest=file.substring(prefix.length());int slash=rest.indexOf('/');entries.add(slash<0?file:prefix+rest.substring(0,slash)+"/");}
            var rows=new ArrayList<>(entries);int count=Math.max(1,(panel.height-150)/20),pages=Math.max(1,(rows.size()+count-1)/count);page=Math.max(0,Math.min(page,pages-1));
            for(int i=0;i<count&&page*count+i<rows.size();i++){
                String name=rows.get(page*count+i);boolean directory=name.endsWith("/");String label=name.substring(prefix.length());
                if(!directory)label=label.replaceFirst("\\.png$","");
                var row=button((directory?"[+] ":name.equals(ClientState.kit.names()[selected])?"> ":"")+font.plainSubstrByWidth(label,left-18),x,y+72+i*20,left,18,()->{if(directory){folder=name.substring(0,name.length()-1);page=0;refresh();}else select(name);});
                row.setTooltip(Tooltip.create(Component.literal(name)));
            }
            int bottom=panel.y+panel.height-68;
            button("<",x,bottom,30,18,()->{page--;refresh();}).active=page>0;button((page+1)+" / "+pages,x+34,bottom,left-68,18,()->{});button(">",x+left-30,bottom,30,18,()->{page++;refresh();}).active=page+1<pages;
            for(int i=0;i<TextureKit.SHAPES.size();i++){
                String shape=TextureKit.SHAPES.get(i);var give=button(shapeName(shape),right+(i%3)*(rw/3),y+80+(i/3)*20,rw/3-2,18,()->Network.kit("give",selected,shape,new byte[0]));give.active=hasSelection();give.setTooltip(Tooltip.create(Component.translatable("zrc.kit.give",shapeName(shape))));
            }
            button("zrc.kit.settings",right,y+164,rw/2-2,20,()->minecraft.setScreen(new KitSettings(this,selected))).active=hasSelection();
            button(Text.string("Éditeur de pixels / atlas"),right+rw/2+2,y+164,rw/2-2,20,()->minecraft.setScreen(new PixelEditor(this,selected)));
            button(Text.string("Retour"),x,panel.y+panel.height-26,w,20,this::onClose);
        }
        @Override public void onFilesDrop(List<Path> paths){
            var names=ClientState.kit.names().clone();int imported=0;String importFolder=folder;
            for(Path path:paths.stream().limit(16).toList())try{
                byte[] bytes=Packs.textureImport(path);String name=path.getFileName().toString().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_.-]","_");
                String destination=importFolder.startsWith("world/")?importFolder.substring(6)+"/"+name:name;
                int slot=TextureKit.importSlot(names,"world/"+destination);if(slot<0){status=Text.string("zrc.kit.full");break;}
                Network.kit("upload",slot,destination,bytes);names[slot]="world/"+destination;if(imported++==0)selected=slot;folder="world";status=Text.string("Import envoyé");
            }catch(Exception e){status=Text.string(e.getMessage()==null?"Error":e.getMessage());}
        }
        @Override public void render(GuiGraphics g,int mx,int my,float partial){
            super.render(g,mx,my,partial);int left=Math.min(210,(panel.width-20)/2),right=panel.x+20+left,rw=panel.width-30-left,y=panel.y+12;
            String name=ClientState.kit.names()[selected];if(name==null||name.isBlank())name=Text.string("zrc.kit.choose");else{name=name.substring(name.lastIndexOf('/')+1).replaceFirst("\\.png$","");}
            g.drawString(font,font.plainSubstrByWidth(name,rw),right,y,0xFFFFFF);
            if(hasSelection()){
                g.pose().pushPose();g.pose().translate(right,y+22,0);g.pose().scale(2,2,1);g.renderItem(new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new ResourceLocation(Content.ID,"texture_"+selected))),0,0);g.renderItem(new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new ResourceLocation(Content.ID,"texture_"+selected+"_door"))),24,0);g.pose().popPose();
                byte[] bytes=ClientHooks.assetBytes("textures/block/texture_"+selected+".png");boolean door=bytes!=null&&java.nio.ByteBuffer.wrap(bytes).getInt(20)==java.nio.ByteBuffer.wrap(bytes).getInt(16)*2;
                g.drawString(font,Text.of(door?"zrc.kit.door_layout":"zrc.kit.forms"),right,y+62,0xCCCCCC);
            }else g.drawWordWrap(font,Text.of("zrc.kit.help"),right,y+25,rw,0xCCCCCC);
            if(!status.isEmpty())g.drawString(font,font.plainSubstrByWidth(status,panel.width-20),panel.x+10,panel.y+panel.height-43,0xFFFFFF);
        }
        @Override public boolean isPauseScreen(){return false;}
    }
    @OnlyIn(Dist.CLIENT)
    public static final class KitSettings extends PanelBackgroundScreen {
        private final int slot;
        public KitSettings(Screen parent,int slot){super(parent,s->Panel.centered(s,()->Math.min(420,s.width-16),()->Math.min(270,s.height-16)),Text.of("zrc.kit.settings"));this.slot=slot;}
        private Button button(String title,int x,int y,int w,Runnable action){return addRenderableWidget(Button.builder(Text.of(title),b->action.run()).bounds(x,y,w,20).build());}
        @Override protected void init(){
            super.init();int x=panel.x+12,y=panel.y+22,w=panel.width-24;
            button(Text.string("Son : ")+ClientState.kit.sounds()[slot],x,y,w,()->{var sounds=new ArrayList<>(TextureKit.SOUNDS.keySet());int index=sounds.indexOf(ClientState.kit.sounds()[slot]);Network.kit("sound",slot,sounds.get((index+1)%sounds.size()),new byte[0]);});
            button(Text.string("Opacité : ")+Math.round(ClientState.kit.opacity()[slot]*100)+"%",x,y+26,w,()->{float value=Math.round((ClientState.kit.opacity()[slot]-.1f)*10)/10f;if(value<0)value=1;Network.kit("opacity",slot,Float.toString(value),new byte[0]);});
            var destination=new EditBox(font,x,y+60,w,20,Text.of("Dossier"));destination.setHint(Text.of("Nom du dossier"));destination.setMaxLength(128);addRenderableWidget(destination);
            button(Text.string("Créer dossier"),x,y+86,w/2-2,()->Network.kit("mkdir",slot,destination.getValue(),new byte[0]));button(Text.string("Déplacer"),x+w/2+2,y+86,w/2-2,()->Network.kit("move",slot,destination.getValue(),new byte[0]));
            button(Text.string("Retour"),x,panel.y+panel.height-28,w,this::onClose);
        }
        public void refresh(){rebuildWidgets();}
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
        public PixelEditor(Screen parent,int slot){super(parent,s->Panel.centered(s,()->Math.min(440,s.width-16),()->Math.min(330,s.height-16)),Text.of("Éditeur de pixels"));this.slot=slot;
            byte[] data=ClientHooks.texture(slot);try{if(data!=null)image=javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(data));}catch(java.io.IOException ignored){}
            if(image==null)image=new java.awt.image.BufferedImage(32,32,java.awt.image.BufferedImage.TYPE_INT_ARGB);
        }
        private boolean door(){return image.getHeight()==image.getWidth()*2;}
        private int viewHeight(){return door()?image.getHeight():image.getWidth();}
        private int viewOffset(){return door()?0:frame*image.getWidth();}
        private void button(String title,int x,int y,int w,Runnable run){addRenderableWidget(Button.builder(Text.of(title),b->run.run()).bounds(x,y,w,20).build());}
        @Override protected void init(){super.init();int x=panel.x+12,y=panel.y+12,right=x+Math.min(205,panel.width/2),w=panel.x+panel.width-right-12;
            cell=Math.max(1,Math.min((panel.width/2-20)/image.getWidth(),(panel.height-70)/viewHeight()));canvasX=x;canvasY=y+24;
            filename=new EditBox(font,right,y,w,18,Text.of("Nom"));String selectedName=ClientState.kit.names()[slot];filename.setValue(selectedName!=null&&selectedName.startsWith("world/")?selectedName.substring(6).replaceFirst("\\.png$",""):"custom/texture_"+(slot+1));filename.setMaxLength(128);addRenderableWidget(filename);
            hex=new EditBox(font,right,y+24,w,18,Text.of("Couleur ARGB"));hex.setValue("FFFFFFFF");hex.setMaxLength(8);hex.setResponder(value->{try{color=(int)Long.parseLong(value,16);}catch(NumberFormatException ignored){}});addRenderableWidget(hex);
            paletteColumns=panel.height<290?8:4;
            for(int i=0;i<PALETTE.length;i++){final int c=PALETTE[i];button("■",right+(i%paletteColumns)*(w/paletteColumns),y+49+(i/paletteColumns)*22,w/paletteColumns-2,()->{color=c;hex.setValue(String.format("%08X",c));});}
            int controls=y+49+(16/paletteColumns)*22+4;
            if(!door()){
            button("Frame <",right,controls,w/2-2,()->frame=Math.floorMod(frame-1,image.getHeight()/image.getWidth()));button("Frame >",right+w/2,controls,w/2,()->frame=(frame+1)%(image.getHeight()/image.getWidth()));
            button(Text.string("Dupliquer la frame"),right,controls+23,w,()->{
                if(door()||image.getHeight()/image.getWidth()>=64)return;var copy=new java.awt.image.BufferedImage(image.getWidth(),image.getHeight()+image.getWidth(),java.awt.image.BufferedImage.TYPE_INT_ARGB);var g=copy.createGraphics();g.drawImage(image,0,0,null);g.drawImage(image.getSubimage(0,frame*image.getWidth(),image.getWidth(),image.getWidth()),0,image.getHeight(),null);g.dispose();image=copy;frame=image.getHeight()/image.getWidth()-1;
            });
            }
            button(Text.string("Enregistrer"),right,panel.y+panel.height-50,w,()->{try{var out=new java.io.ByteArrayOutputStream();javax.imageio.ImageIO.write(image,"png",out);Packs.validatePng(out.toByteArray(),false);Network.kit("upload",slot,filename.getValue(),out.toByteArray());onClose();}catch(Exception e){error=Text.string(e.getMessage()==null?"Error":e.getMessage());}});
            button(Text.string("Retour"),x,panel.y+panel.height-26,panel.width-24,this::onClose);
        }
        private boolean paint(double mx,double my){int x=(int)(mx-canvasX)/cell,y=(int)(my-canvasY)/cell;if(mx<canvasX||my<canvasY||x<0||y<0||x>=image.getWidth()||y>=viewHeight())return false;image.setRGB(x,y+viewOffset(),color);return true;}
        @Override public boolean mouseClicked(double x,double y,int button){return button==0&&paint(x,y)||super.mouseClicked(x,y,button);}
        @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){return button==0&&paint(x,y)||super.mouseDragged(x,y,button,dx,dy);}
        @Override public void onFilesDrop(List<Path> files){if(files.isEmpty())return;try{byte[] bytes=Packs.textureImport(files.get(0));image=javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(bytes));frame=0;rebuildWidgets();}catch(Exception e){error=Text.string(e.getMessage()==null?"Error":e.getMessage());}}
        @Override public void render(GuiGraphics g,int mx,int my,float partial){super.render(g,mx,my,partial);for(int y=0;y<viewHeight();y++)for(int x=0;x<image.getWidth();x++){int left=canvasX+x*cell,top=canvasY+y*cell;g.fill(left,top,left+cell,top+cell,(x+y)%2==0?0xFFAAAAAA:0xFF666666);g.fill(left,top,left+cell,top+cell,image.getRGB(x,y+viewOffset()));}int right=panel.x+12+Math.min(205,panel.width/2),w=panel.x+panel.width-right-12;for(int i=0;i<PALETTE.length;i++){int x=right+(i%paletteColumns)*(w/paletteColumns)+3,y=panel.y+12+49+(i/paletteColumns)*22+4;g.fill(x,y,x+w/paletteColumns-8,y+12,PALETTE[i]==0?0xFF777777:PALETTE[i]);}g.drawString(font,door()?Text.string("zrc.kit.door_layout"):"Frame "+(frame+1)+" / "+image.getHeight()/image.getWidth(),canvasX,canvasY-14,0xFFFFFF);if(!error.isEmpty())g.drawString(font,error,panel.x+12,panel.y+panel.height+3,0xFF8888);}
        @Override public boolean isPauseScreen(){return false;}
    }
}
