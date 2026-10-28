package me.cryo.zombieroolclassic;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraftforge.registries.ForgeRegistries;
import wily.legacy.client.screen.*;
import java.util.*;

/** Standalone creative catalogue. It never depends on Legacy's creative tab listings. */
public final class ClassicCatalog extends PanelBackgroundScreen {
    private record Cell(ItemStack stack,int x,int y,Button button){}
    private final List<Cell> cells=new ArrayList<>();
    private String query="",status="";
    private int category,page,pages=1;
    public ClassicCatalog(Screen parent){super(parent,s->Panel.centered(s,()->Math.min(380,s.width-12),()->Math.min(320,s.height-12)),Component.literal("ZombieRool Classic"));}
    public static void open(Screen parent){var mc=Minecraft.getInstance();if(mc.player!=null&&mc.player.isCreative()&&!ClientState.active)mc.setScreen(new ClassicCatalog(parent));}
    private Button button(String title,int x,int y,int width,Runnable action){return addRenderableWidget(Button.builder(Component.literal(title),b->action.run()).bounds(x,y,width,20).build());}
    @Override protected void init(){
        super.init();cells.clear();int x=panel.x+12,w=panel.width-24;
        var search=new EditBox(font,x,panel.y+30,w,18,Component.literal("Rechercher"));search.setMaxLength(80);search.setValue(query);search.setHint(Component.literal("Rechercher un item Classic…"));addRenderableWidget(search);search.setResponder(value->{query=value;page=0;grid();});
        String[] titles={"Armes","Création","Texture kit"};for(int i=0;i<titles.length;i++){final int index=i;button(titles[i],x+i*w/3,panel.y+53,w/3-2,()->{category=index;page=0;grid();});}
        button("<",x,panel.y+panel.height-29,28,()->{page=Math.max(0,page-1);grid();});
        button(">",panel.x+panel.width-40,panel.y+panel.height-29,28,()->{page=Math.min(pages-1,page+1);grid();});
        button("Fermer",panel.x+panel.width/2-40,panel.y+panel.height-29,80,this::onClose);grid();
    }
    private void grid(){
        for(var cell:cells)removeWidget(cell.button);cells.clear();if(minecraft==null)return;
        var matches=new ArrayList<ItemStack>();String search=query.toLowerCase(Locale.ROOT);
        for(var item:ForgeRegistries.ITEMS.getValues()){
            var id=ForgeRegistries.ITEMS.getKey(item);if(id==null||!id.getNamespace().equals(Content.ID)||id.getPath().equals("custom_gun"))continue;
            boolean gun=item instanceof GunItem||item instanceof GrenadeItem,texture=id.getPath().startsWith("texture_")&&!id.getPath().equals("texture_kit");
            if(search.isBlank()&&(category==0?!gun:category==1?gun||texture:!texture))continue;
            var stack=new ItemStack(item);if(item instanceof GunItem g)stack.setHoverName(Component.literal(GunItem.spec(minecraft.level,stack).name()));
            if(!search.isBlank()&&!id.getPath().contains(search)&&!stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(search))continue;matches.add(stack);
        }
        matches.sort(Comparator.comparing(stack->ForgeRegistries.ITEMS.getKey(stack.getItem()).toString()));
        int columns=Math.max(1,(panel.width-24)/26),rows=Math.max(1,(panel.height-126)/26),count=columns*rows;pages=Math.max(1,(matches.size()+count-1)/count);page=Math.max(0,Math.min(page,pages-1));
        for(int index=0;index<count&&page*count+index<matches.size();index++){
            var stack=matches.get(page*count+index);int x=panel.x+12+(index%columns)*26,y=panel.y+81+(index/columns)*26;
            var button=addRenderableWidget(Button.builder(Component.empty(),b->{Network.catalog(ForgeRegistries.ITEMS.getKey(stack.getItem()).toString(),Screen.hasShiftDown()?64:1);status=stack.getHoverName().getString();}).bounds(x,y,24,24).build());cells.add(new Cell(stack,x,y,button));
        }
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        super.render(g,mx,my,partial);g.drawCenteredString(font,"ZombieRool Classic",panel.x+panel.width/2,panel.y+12,0xFFFFFF);
        for(var cell:cells)g.renderItem(cell.stack,cell.x+4,cell.y+4);
        g.drawString(font,(page+1)+" / "+pages,panel.x+45,panel.y+panel.height-23,0xFFFFFF);
        if(!status.isEmpty())g.drawString(font,font.plainSubstrByWidth("Ajouté : "+status,panel.width-24),panel.x+12,panel.y+panel.height-44,0xFFFFFF);
        for(var cell:cells)if(cell.button.isHovered())g.renderTooltip(font,cell.stack,mx,my);
    }
    @Override public boolean isPauseScreen(){return false;}
}
