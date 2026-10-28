import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
/** Nearest-neighbour integration of generated front art into 16x16 block faces. Run from project root. */
public class PreparePerkAssets {
 public static void main(String[] args) throws Exception {
  for(String id:new String[]{"juggernog","double_tap","speed_cola","phd_flopper","vulture_aid"}){
   var source=ImageIO.read(new File("local-assets/texture/perks/"+id+".png"));
   var front=new BufferedImage(16,32,BufferedImage.TYPE_INT_ARGB);
   for(int y=0;y<32;y++)for(int x=0;x<16;x++)front.setRGB(x,y,source.getRGB(Math.min(source.getWidth()-1,(int)((x+.5)*source.getWidth()/16)),Math.min(source.getHeight()-1,(int)((y+.5)*source.getHeight()/32))));
   for(int half=0;half<2;half++)ImageIO.write(front.getSubimage(0,half*16,16,16),"png",new File("src/main/resources/assets/zombierool_classic/textures/block/perk_"+id+"_"+(half==0?"upper":"lower")+".png"));
  }
 }
}
