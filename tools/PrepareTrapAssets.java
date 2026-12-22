import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
/** Crop transparent margins and fit generated flat sprites to Minecraft's 16x16 grid. */
public class PrepareTrapAssets {
 public static void main(String[] args) throws Exception {
  for(String id:new String[]{"trap_control","spike_trap","electric_trap","fire_trap"}){
   var source=ImageIO.read(new File("local-assets/texture/traps/"+id+".png"));
   int left=source.getWidth(),top=source.getHeight(),right=-1,bottom=-1;
   for(int y=0;y<source.getHeight();y++)for(int x=0;x<source.getWidth();x++)if((source.getRGB(x,y)>>>24)>=192){left=Math.min(left,x);right=Math.max(right,x);top=Math.min(top,y);bottom=Math.max(bottom,y);}
   if(right<left)throw new IllegalArgumentException("Empty sprite: "+id);
   int width=right-left+1,height=bottom-top+1;double scale=14.0/Math.max(width,height);
   int targetWidth=Math.max(1,(int)Math.round(width*scale)),targetHeight=Math.max(1,(int)Math.round(height*scale));
   var icon=new BufferedImage(16,16,BufferedImage.TYPE_INT_ARGB);
   for(int y=0;y<targetHeight;y++)for(int x=0;x<targetWidth;x++)icon.setRGB((16-targetWidth)/2+x,(16-targetHeight)/2+y,source.getRGB(left+Math.min(width-1,(int)((x+.5)*width/targetWidth)),top+Math.min(height-1,(int)((y+.5)*height/targetHeight))));
   ImageIO.write(icon,"png",new File("src/main/resources/assets/zombierool_classic/textures/item/"+id+".png"));
  }
 }
}
