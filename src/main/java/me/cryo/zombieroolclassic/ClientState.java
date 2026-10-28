package me.cryo.zombieroolclassic;

import java.util.*;
/** Plain data only, safe to reference from common item code on a dedicated server. */
public final class ClientState {
    public static boolean active, fog;
    public static volatile boolean showTechnical;
    public static int wave, enemies, wait;
    public static int flesh,grenades,progress;
    public static boolean holding;
    public static String prompt="";
    public static float near = 8, far = 64;
    public static final Map<String, GunSpec> guns = new LinkedHashMap<>();
    public static TextureKit.Metadata kit = new TextureKit.Metadata(new String[32],new String[32],new float[32],java.util.List.of());
    public static void reset() { active = false; fog = false; showTechnical=false;holding=false;prompt="";progress=flesh=grenades=0;guns.clear(); wave = enemies = wait = 0; }
}
