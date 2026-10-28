package me.cryo.zombieroolclassic;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.world.item.ItemStack;

/** Server-authoritative Ctrl + pick-block, including SavedData-backed spawner links. */
public final class ConfiguredBlocks {
    public static ItemStack copy(ServerLevel level,BlockPos pos){
        var block=level.getBlockState(pos).getBlock();
        if(!(block instanceof MarkerBlock)&&!(block instanceof ShopBlock))return ItemStack.EMPTY;
        var stack=new ItemStack(block);
        if(block instanceof MarkerBlock){
            var settings=ClassicMap.get(level).spawnerChannels.get(pos);
            var channels=settings==null?new CompoundTag():settings.copy();
            if(settings==null){channels.putString("start","0");channels.putString("stop","0");}
            stack.getOrCreateTag().put("ClassicSpawnerChannels",channels);
        }else if(level.getBlockEntity(pos) instanceof ShopBlock.Data data){
            data.saveToItem(stack);
            // Preserve region shape at the new placement, rather than linking to the old region.
            var tag=stack.getTag().getCompound("BlockEntityTag");tag.putBoolean("emitting",false);
            if(data.from!=null){tag.remove("from");tag.putLong("ClassicFromOffset",data.from.subtract(pos).asLong());}
            if(data.to!=null){tag.remove("to");tag.putLong("ClassicToOffset",data.to.subtract(pos).asLong());}
        }
        return stack;
    }
    public static void pick(ServerPlayer player,BlockPos pos){
        if(!player.isCreative()||!player.hasPermissions(2)||Match.get(player.serverLevel()).active||player.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)>64||!player.serverLevel().hasChunkAt(pos))return;
        var copy=copy(player.serverLevel(),pos);if(copy.isEmpty())return;
        player.getInventory().setPickedItem(copy);player.getInventory().setChanged();
        player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(player.getInventory().selected));
        player.inventoryMenu.broadcastChanges();
    }
}
