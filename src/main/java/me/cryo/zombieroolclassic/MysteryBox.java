package me.cryo.zombieroolclassic;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.ChestType;
import java.util.*;

public final class MysteryBox {
    private static final Map<ServerLevel,MysteryBox> BOXES=new WeakHashMap<>();
    public static BlockPos canonical(ServerLevel level,BlockPos pos){var state=level.getBlockState(pos);if(state.getBlock() instanceof ChestBlock&&state.getValue(ChestBlock.TYPE)!=ChestType.SINGLE){var other=pos.relative(ChestBlock.getConnectedDirection(state));return pos.compareTo(other)<0?pos:other;}return pos;}
    public static void begin(ServerLevel level){
        clear(level);var map=ClassicMap.get(level);var candidates=new LinkedHashSet<BlockPos>();
        for(var holder:((me.cryo.zombieroolclassic.mixin.ChunkMapAccess)level.getChunkSource().chunkMap).classic$chunks()){
            var chunk=holder.getTickingChunk();if(chunk==null)continue;
            for(var pos:chunk.getBlockEntities().keySet()){var state=level.getBlockState(pos);if(state.getBlock() instanceof ChestBlock&&state.getValue(ChestBlock.TYPE)!=ChestType.SINGLE)candidates.add(canonical(level,pos));}
        }
        for(var pos:map.mysteryLocations){var state=level.getBlockState(pos);if(state.getBlock() instanceof ChestBlock&&state.getValue(ChestBlock.TYPE)!=ChestType.SINGLE)candidates.add(canonical(level,pos));}
        if(!candidates.isEmpty()){var choices=new ArrayList<>(candidates);var box=new MysteryBox(choices.get(level.random.nextInt(choices.size())));BOXES.put(level,box);box.label=EntityType.ARMOR_STAND.create(level);if(box.label!=null){box.label.setInvisible(true);box.label.setNoGravity(true);box.label.setInvulnerable(true);box.label.setCustomName(net.minecraft.network.chat.Component.literal("Mystery Box").withStyle(net.minecraft.ChatFormatting.AQUA));box.label.setCustomNameVisible(true);box.label.setPos(box.pos.getX()+.5,box.pos.getY()+.3,box.pos.getZ()+.5);var tag=new net.minecraft.nbt.CompoundTag();tag.putBoolean("Marker",true);box.label.readAdditionalSaveData(tag);level.addFreshEntity(box.label);}}
    }
    public static void clear(ServerLevel level){var old=BOXES.remove(level);if(old!=null){old.removeDisplay();if(old.label!=null)old.label.discard();level.blockEvent(old.pos,level.getBlockState(old.pos).getBlock(),1,0);}}
    private final BlockPos pos;
    private UUID owner;
    private ItemStack reward=ItemStack.EMPTY;
    private ArmorStand display;
    private ArmorStand label;
    private long paidAt;
    private MysteryBox(BlockPos pos){this.pos=pos;}
    public static BlockPos activePosition(ServerLevel level){var box=BOXES.get(level);return box==null?null:box.pos;}
    public static String prompt(ServerPlayer p,BlockPos pos){var box=BOXES.get(p.serverLevel());if(box==null||!box.pos.equals(canonical(p.serverLevel(),pos)))return "Mystery Box inactive";if(box.owner!=null){if(!box.owner.equals(p.getUUID()))return "Weapon reserved for its buyer";return p.level().getGameTime()-box.paidAt<60?"Rolling…":"Press [F] to take "+box.reward.getHoverName().getString();}return "Press [F] for a Random Weapon [Cost: "+ClassicMap.get(p.serverLevel()).boxPrice+"]";}
    private static List<ItemStack> choices(ServerLevel level){var items=new ArrayList<ItemStack>();GunSpec.BUILTIN.keySet().forEach(id->items.add(GunItem.stack(id)));Packs.get(level).custom.keySet().forEach(id->items.add(GunItem.stack(id)));for(var item:List.of(Items.IRON_SWORD,Items.DIAMOND_SWORD,Items.IRON_AXE,Items.DIAMOND_AXE,Items.BOW,Items.CROSSBOW,Items.TRIDENT))items.add(new ItemStack(item));return items;}
    public static void interact(ServerPlayer p,BlockPos point){var level=p.serverLevel();var box=BOXES.get(level);if(box==null||!box.pos.equals(canonical(level,point))){Match.tell(p,"Cette Mystery Box est inactive.");return;}long age=level.getGameTime()-box.paidAt;
        if(box.owner!=null){if(!box.owner.equals(p.getUUID())){Match.tell(p,"Cette arme attend son acheteur.");return;}if(age<60){Match.tell(p,"Tirage en cours…");return;}Loadout.give(p,box.reward);box.owner=null;box.reward=ItemStack.EMPTY;box.removeDisplay();level.blockEvent(box.pos,level.getBlockState(box.pos).getBlock(),1,0);return;}
        var pool=choices(level);var result=pool.get(level.random.nextInt(pool.size())).copy();GunItem.prepare(level,result);
        if(!me.cryo.zombieroolclassic.api.ClassicApi.tryPayment(p,me.cryo.zombieroolclassic.api.ClassicEvents.PurchaseKind.MYSTERY_BOX,ClassicMap.get(level).boxPrice,result))return;
        box.reward=result;box.owner=p.getUUID();box.paidAt=level.getGameTime();box.display=EntityType.ARMOR_STAND.create(level);if(box.display!=null){box.display.setInvisible(true);box.display.setNoGravity(true);var marker=new net.minecraft.nbt.CompoundTag();marker.putBoolean("Marker",true);box.display.readAdditionalSaveData(marker);box.display.setInvisible(true);box.display.setNoGravity(true);box.display.setInvulnerable(true);box.display.setPos(box.pos.getX()+.5,box.pos.getY()+.2,box.pos.getZ()+.5);level.addFreshEntity(box.display);}
        level.blockEvent(box.pos,level.getBlockState(box.pos).getBlock(),1,1);
    }
    public static void tick(ServerLevel level){var box=BOXES.get(level);if(box==null)return;if(level.getGameTime()%20==0)level.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,box.pos.getX()+.5,box.pos.getY()+1.2,box.pos.getZ()+.5,2,.1,.2,.1,.01);
        if(box.owner==null)return;long age=level.getGameTime()-box.paidAt;
        if(age>=260){box.owner=null;box.reward=ItemStack.EMPTY;box.removeDisplay();level.blockEvent(box.pos,level.getBlockState(box.pos).getBlock(),1,0);return;}
        if(box.display!=null&&age%3==0){var pool=choices(level);var item=age<60?pool.get(level.random.nextInt(pool.size())):box.reward;box.display.setItemSlot(EquipmentSlot.HEAD,item.copy());box.display.setYRot((float)(age<60?age*12:0));}
    }
    private void removeDisplay(){if(display!=null){display.discard();display=null;}}
}
