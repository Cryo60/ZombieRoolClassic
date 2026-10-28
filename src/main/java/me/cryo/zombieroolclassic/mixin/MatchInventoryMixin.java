package me.cryo.zombieroolclassic.mixin;
import me.cryo.zombieroolclassic.Loadout;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.network.protocol.game.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class MatchInventoryMixin {
    @Shadow public ServerPlayer player;
    @Inject(method="handlePlayerAction",at=@At("HEAD"),cancellable=true)
    private void classic$actions(ServerboundPlayerActionPacket packet,CallbackInfo ci){if(player.server.isSameThread()&&Loadout.playing(player)&&switch(packet.getAction()){case SWAP_ITEM_WITH_OFFHAND,DROP_ITEM,DROP_ALL_ITEMS->true;default->false;})ci.cancel();}
    @Inject(method="handleContainerClick",at=@At("HEAD"),cancellable=true)
    private void classic$inventory(ServerboundContainerClickPacket packet,CallbackInfo ci){if(player.server.isSameThread()&&Loadout.playing(player))ci.cancel();}
}
