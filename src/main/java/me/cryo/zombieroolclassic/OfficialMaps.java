package me.cryo.zombieroolclassic;

import java.io.IOException;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.network.chat.Component;
import wily.legacy.client.screen.LegacyTabButton;
import wily.legacy.client.screen.PlayGameScreen;
import wily.legacy.client.screen.RenderableVList;

public final class OfficialMaps {
    private OfficialMaps() {}

    public static void init(PlayGameScreen screen) {
        var tabs = screen.getTabList();
        var ids = BundledWorlds.worldIds();
        if (tabs.tabButtons.size() != 3 || ids.isEmpty()) return;
        var list = new RenderableVList(screen);
        for (String id : ids) {
            String name = id.startsWith("zrc_") ? id.substring(4) : id;
            String title = name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1);
            list.addRenderable(Button.builder(Component.literal(title), button -> open(screen, id, button)).build());
        }
        screen.getRenderableVLists().add(list);
        tabs.tabButtons.get(2).type = LegacyTabButton.Type.MIDDLE;
        tabs.add(31, LegacyTabButton.Type.RIGHT, Component.translatable("zrc.maps.official"), button -> {
            var minecraft = Minecraft.getInstance();
            screen.resize(minecraft, screen.width, screen.height);
        });
    }

    public static java.util.List<net.minecraft.world.level.storage.LevelSummary> personalSaves(
            java.util.List<net.minecraft.world.level.storage.LevelSummary> levels) {
        var officialIds = BundledWorlds.worldIds();
        return levels.stream().filter(level -> !officialIds.contains(level.getLevelId())).toList();
    }

    private static void open(PlayGameScreen screen, String id, Button button) {
        var minecraft = Minecraft.getInstance();
        try {
            BundledWorlds.prepare(minecraft.gameDirectory.toPath(), id);
            new WorldOpenFlows(minecraft, minecraft.getLevelSource()).loadLevel(screen, id);
        } catch (IOException ex) {
            com.mojang.logging.LogUtils.getLogger().warn("Could not open official Classic map {}", id, ex);
            button.setMessage(Component.translatable("zrc.maps.open_failed", id));
        }
    }
}
