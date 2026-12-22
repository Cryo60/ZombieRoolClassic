package me.cryo.zombieroolclassic;

import java.util.*;
/** Plain data only, safe to reference from common item code on a dedicated server. */
public final class ClientState {
    public static boolean active, fog;
    public static volatile boolean showTechnical;
    public static int wave, enemies, wait;
    public static int flesh,grenades,progress,perks,doublePoints,instantKill;
    public static int iron,carrot,potato;
    public static boolean holding;
    public static net.minecraft.network.chat.Component prompt=net.minecraft.network.chat.Component.empty();
    public static float near = 8, far = 64;
    public static final Map<String, GunSpec> guns = new LinkedHashMap<>();
    public static TextureKit.Metadata kit = new TextureKit.Metadata(new String[32],new String[32],new float[32],java.util.List.of());
    public static void reset() { active = false; fog = false; showTechnical=false;holding=false;prompt=net.minecraft.network.chat.Component.empty();iron=carrot=potato=0;perks=doublePoints=instantKill=0;progress=flesh=grenades=0;guns.clear(); wave = enemies = wait = 0; }
}
