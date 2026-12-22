package me.cryo.zombieroolclassic.api;

import net.minecraft.server.level.*;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.*;

/** Events are posted on MinecraftForge.EVENT_BUS on the logical server thread. API v1. */
public final class ClassicEvents {
    private ClassicEvents() {}
    public enum PurchaseKind { MYSTERY_BOX, PACK_A_PUNCH, WEAPON, OBSTACLE, PERK, TRAP }
    @Cancelable public static final class Purchase extends Event {
        private final ServerPlayer player;
        private final PurchaseKind kind;
        private final ItemStack item;
        private int price;
        public Purchase(ServerPlayer player, PurchaseKind kind, int price, ItemStack item) { this.player=player; this.kind=kind; this.price=price; this.item=item.copy(); }
        public ServerPlayer player() { return player; }
        public PurchaseKind kind() { return kind; }
        public ItemStack item() { return item.copy(); }
        public int price() { return price; }
        public void setPrice(int price) { if (price < 0 || price > 100000) throw new IllegalArgumentException("Price 0..100000 required"); this.price=price; }
    }
    public static final class MatchStarted extends Event {
        public final ServerLevel level;
        public MatchStarted(ServerLevel level) { this.level=level; }
    }
    public static final class MatchEnded extends Event {
        public final ServerLevel level;
        public final int finalWave;
        /** The world and player baselines have already been restored when this event fires. */
        public MatchEnded(ServerLevel level, int finalWave) { this.level=level; this.finalWave=finalWave; }
    }
    public static final class Wave extends Event {
        public final ServerLevel level;
        public final int number;
        public final boolean started;
        public Wave(ServerLevel level, int number, boolean started) { this.level=level; this.number=number; this.started=started; }
    }
    public static final class Shot extends Event {
        public final ServerPlayer player;
        public final String weaponId;
        public Shot(ServerPlayer player, String weaponId) { this.player=player; this.weaponId=weaponId; }
    }
    public static final class PlayerEliminated extends Event {
        public final ServerPlayer player;
        public PlayerEliminated(ServerPlayer player) { this.player=player; }
    }
    public static final class PacksReloaded extends Event {
        public final ServerLevel level;
        public final int customGuns;
        public PacksReloaded(ServerLevel level,int customGuns) { this.level=level; this.customGuns=customGuns; }
    }
}
