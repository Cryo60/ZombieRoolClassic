package me.cryo.zombieroolclassic;

/** Deliberately small vocabulary for Classic gun packs. */
public record GunSpec(String id, String name, String action, float damage, int cooldown, int magazine,
                      int reloadTicks, float range, float spread, boolean automatic, int model) {
    public GunSpec {
        if (!id.matches("[a-z0-9_]{1,48}") || name == null || name.length() > 80 || !java.util.Set.of("hitscan", "rocket", "ray").contains(action)) throw new IllegalArgumentException("Invalid weapon identity/action");
        if (!Float.isFinite(damage) || damage <= 0 || damage > 100 || cooldown < 2 || cooldown > 200 || magazine < 1 || magazine > 100
            || reloadTicks < 1 || reloadTicks > 200 || !Float.isFinite(range) || range < 1 || range > 128 || !Float.isFinite(spread) || spread < 0 || spread > 15)
            throw new IllegalArgumentException("Weapon statistics outside Classic limits");
    }
    public static final java.util.Map<String, GunSpec> BUILTIN = new java.util.LinkedHashMap<>();
    static {
        add("pistol", "Pistol", "hitscan", 6, 8, 8, 24, 48, .5f, false);
        add("assault_rifle", "Assault Rifle", "hitscan", 5, 4, 24, 40, 64, 1.2f, true);
        add("heavy_rifle", "Heavy Rifle", "hitscan", 10, 12, 10, 44, 72, .8f, false);
        add("light_rifle", "Light Rifle", "hitscan", 4, 3, 20, 28, 48, 1.5f, true);
        add("sniper_rifle", "Sniper Rifle", "hitscan", 24, 24, 5, 50, 128, .1f, false);
        add("battle_rifle", "Battle Rifle", "hitscan", 12, 12, 8, 40, 88, .5f, false);
        add("bolt_action_rifle", "Bolt Action Rifle", "hitscan", 26, 22, 5, 44, 112, .15f, false);
        add("service_rifle", "Service Rifle", "hitscan", 5, 12, 30, 40, 80, .7f, false);
        add("bullpup_rifle", "Bullpup Rifle", "hitscan", 5, 12, 30, 36, 64, 1, false);
        add("magnum", "Magnum", "hitscan", 24, 14, 7, 36, 64, .6f, false);
        add("raygun", "Raygun", "ray", 6, 8, 20, 40, 80, 0, false);
        add("rocket_launcher", "Rocket Launcher", "rocket", 18, 30, 1, 60, 96, 0, false);
    }
    public int burstLength(){return id.equals("bullpup_rifle")||id.equals("service_rifle")?3:1;}
    private static void add(String id, String name, String action, float damage, int delay, int clip, int reload, float range, float spread, boolean auto) {
        BUILTIN.put(id, new GunSpec(id, name, action, damage, delay, clip, reload, range, spread, auto, 0));
    }
}
