package me.cryo.zombieroolclassic;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import java.util.*;

public final class Channels {
    public static Set<Integer> parse(String text){var result=new LinkedHashSet<Integer>();if(text==null||text.isBlank())return result;if(text.length()>256)throw new IllegalArgumentException("Canaux trop longs");for(String part:text.split(",")){int n=Integer.parseInt(part.trim());if(n<0||n>10000)throw new IllegalArgumentException("Canal 0..10000 requis");result.add(n);}return result;}
    public static boolean active(ServerLevel level,BlockPos pos){var setting=ClassicMap.get(level).spawnerChannels.get(pos);if(setting==null)return true;var open=Match.get(level).unlockedChannels;var start=parse(setting.getString("start"));var stop=parse(setting.getString("stop"));return (start.isEmpty()||start.contains(0)||start.stream().anyMatch(open::contains))&&stop.stream().noneMatch(n->n>0&&open.contains(n));}
    public static void configure(ServerLevel level,BlockPos pos,String start,String stop){parse(start);parse(stop);var tag=new CompoundTag();tag.putString("start",start);tag.putString("stop",stop);ClassicMap.get(level).spawnerChannels.put(pos.immutable(),tag);ClassicMap.get(level).setDirty();}
}
