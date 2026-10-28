package me.cryo.zombieroolclassic;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.common.Mod;

@Mod(ZombieRoolClassic.MOD_ID)
public final class ZombieRoolClassic {
    public static final String MOD_ID = "zombierool_classic";

    public ZombieRoolClassic() {
        LogUtils.getLogger().info("ZombieRool Classic initialized with Legacy4J");
    }
}
