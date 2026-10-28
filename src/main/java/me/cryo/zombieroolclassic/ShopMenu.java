package me.cryo.zombieroolclassic;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

/** A creative copy slot: choosing an item never consumes the mapper's inventory. */
public final class ShopMenu extends AbstractContainerMenu {
    public final BlockPos pos;
    public final boolean weapon;
    public final int price, redstone;
    public final String channels;
    private final SimpleContainer display = new SimpleContainer(1);

    public ShopMenu(int id, Inventory inventory, FriendlyByteBuf data) {
        this(id, inventory, data.readBlockPos(), data.readBoolean(), data.readVarInt(), data.readUtf(128), data.readVarInt(), data.readItem());
    }
    public ShopMenu(int id, Inventory inventory, BlockPos pos, boolean weapon, int price, String channels, int redstone, ItemStack item) {
        super(Content.SHOP_MENU.get(), id);
        this.pos=pos;this.weapon=weapon;this.price=price;this.channels=channels;this.redstone=redstone;
        display.setItem(0,item.copyWithCount(1));
        if(weapon) {
            addSlot(new Slot(display,0,187,40){@Override public boolean mayPickup(Player player){return false;}});
            for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(inventory,9+row*9+col,48+col*18,143+row*18));
            for(int col=0;col<9;col++)addSlot(new Slot(inventory,col,48+col*18,201));
        }
    }
    @Override public boolean stillValid(Player player){return player.isCreative()&&player.hasPermissions(2)&&player.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)<=64&&player.level().getBlockEntity(pos) instanceof ShopBlock.Data;}
    @Override public void clicked(int slot,int button,ClickType type,Player player){
        if(!weapon||!stillValid(player))return;
        if(slot>0&&slot<slots.size())display.setItem(0,getSlot(slot).getItem().copyWithCount(1));
        else if(slot==0)display.setItem(0,getCarried().copyWithCount(1));
        broadcastChanges();
    }
    @Override public ItemStack quickMoveStack(Player player,int slot){clicked(slot,0,ClickType.QUICK_MOVE,player);return ItemStack.EMPTY;}
    public ItemStack selected(){return display.getItem(0).copyWithCount(1);}
}
