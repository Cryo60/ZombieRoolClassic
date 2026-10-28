package me.cryo.zombieroolclassic;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.Vec3;
import java.util.*;

public final class MysteryBox {
    private static final Map<ServerLevel,MysteryBox> BOXES=new WeakHashMap<>();
    private record Hidden(BlockState state,CompoundTag entity){}
    private final Map<BlockPos,Hidden> hidden=new LinkedHashMap<>();
    private BlockPos pos,other;
    private List<BlockPos> locations=List.of();
    private int uses,moveThreshold;
    private boolean moving;
    private CompoundTag receipt=new CompoundTag();
    private UUID owner;
    private ItemStack reward=ItemStack.EMPTY;
    private Display.ItemDisplay display;
    private long paidAt;
    private MysteryBox(ServerLevel level,BlockPos pos){this.pos=pos;this.other=pos.relative(ChestBlock.getConnectedDirection(level.getBlockState(pos)));this.moveThreshold=4+level.random.nextInt(9);}
    public static BlockPos canonical(ServerLevel level,BlockPos pos){var state=level.getBlockState(pos);if(state.getBlock() instanceof ChestBlock&&state.getValue(ChestBlock.TYPE)!=ChestType.SINGLE){var other=pos.relative(ChestBlock.getConnectedDirection(state));return pos.compareTo(other)<0?pos:other;}return pos;}
    private static boolean valid(ServerLevel level,BlockPos pos){var state=level.getBlockState(pos);if(!(state.getBlock() instanceof ChestBlock)||state.getValue(ChestBlock.TYPE)==ChestType.SINGLE)return false;var other=level.getBlockState(pos.relative(ChestBlock.getConnectedDirection(state)));return other.is(state.getBlock())&&other.getValue(ChestBlock.TYPE)!=ChestType.SINGLE&&other.getValue(ChestBlock.TYPE)!=state.getValue(ChestBlock.TYPE)&&other.getValue(ChestBlock.FACING)==state.getValue(ChestBlock.FACING);}
    public static void begin(ServerLevel level){
        clear(level);var candidates=new LinkedHashSet<BlockPos>();
        for(var holder:((me.cryo.zombieroolclassic.mixin.ChunkMapAccess)level.getChunkSource().chunkMap).classic$chunks()){
            var chunk=holder.getTickingChunk();if(chunk==null)continue;
            for(var point:chunk.getBlockEntities().keySet())if(valid(level,point))candidates.add(canonical(level,point));
        }
        for(var point:ClassicMap.get(level).mysteryLocations)if(valid(level,point))candidates.add(canonical(level,point));
        if(candidates.isEmpty())return;var choices=new ArrayList<>(candidates);var box=new MysteryBox(level,choices.get(level.random.nextInt(choices.size())));BOXES.put(level,box);box.locations=List.copyOf(candidates);
        for(var root:candidates){
            var second=root.relative(ChestBlock.getConnectedDirection(level.getBlockState(root)));
            for(var point:List.of(root,second)){var entity=level.getBlockEntity(point);box.hidden.put(point,new Hidden(level.getBlockState(point),entity==null?new CompoundTag():entity.saveWithFullMetadata()));ClassicMap.get(level).remember(level,point);}
        }
        for(var point:box.hidden.keySet())if(!point.equals(box.pos)&&!point.equals(box.other))level.setBlock(point,Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState(),2|16|32);
    }
    public static void clear(ServerLevel level){
        var box=BOXES.remove(level);if(box==null)return;box.removeDisplay();level.blockEvent(box.pos,level.getBlockState(box.pos).getBlock(),1,0);
        box.hidden.forEach((point,saved)->level.setBlock(point,saved.state,2|16|32));
        box.hidden.forEach((point,saved)->{var entity=level.getBlockEntity(point);if(entity!=null&&!saved.entity.isEmpty()){entity.load(saved.entity);entity.setChanged();}var state=level.getBlockState(point);level.sendBlockUpdated(point,state,state,3);});
    }
    public static BlockPos activePosition(ServerLevel level){var box=BOXES.get(level);return box==null?null:box.pos;}
    public static Vec3 displayCenter(ServerLevel level){var box=BOXES.get(level);return box==null?Vec3.ZERO:new Vec3((box.pos.getX()+box.other.getX()+1)/2.0,box.pos.getY()+1.35,(box.pos.getZ()+box.other.getZ()+1)/2.0);}
    public static net.minecraft.network.chat.Component prompt(ServerPlayer p,BlockPos point){
        var box=BOXES.get(p.serverLevel());if(box==null||!box.pos.equals(canonical(p.serverLevel(),point)))return net.minecraft.network.chat.Component.translatable("zrc.box.inactive");
        if(box.owner!=null){if(box.moving)return net.minecraft.network.chat.Component.translatable("zrc.box.moving");if(!box.owner.equals(p.getUUID()))return net.minecraft.network.chat.Component.translatable("zrc.box.reserved");return p.level().getGameTime()-box.paidAt<60?net.minecraft.network.chat.Component.translatable("zrc.box.rolling"):net.minecraft.network.chat.Component.translatable("zrc.box.take",box.reward.getHoverName());}
        return net.minecraft.network.chat.Component.translatable("zrc.box.buy",ClassicMap.get(p.serverLevel()).boxPrice);
    }
    private static List<ItemStack> choices(ServerLevel level){var items=new ArrayList<ItemStack>();GunSpec.BUILTIN.keySet().forEach(id->items.add(GunItem.stack(id)));Packs.get(level).custom.keySet().forEach(id->items.add(GunItem.stack(id)));for(var item:List.of(Items.IRON_SWORD,Items.DIAMOND_SWORD,Items.IRON_AXE,Items.DIAMOND_AXE,Items.BOW,Items.CROSSBOW,Items.TRIDENT))items.add(new ItemStack(item));return items;}
    public static void interact(ServerPlayer p,BlockPos point){
        var level=p.serverLevel();var box=BOXES.get(level);if(box==null||!box.pos.equals(canonical(level,point)))return;long age=level.getGameTime()-box.paidAt;
        if(box.owner!=null){if(box.moving||!box.owner.equals(p.getUUID())||age<60)return;Loadout.give(p,box.reward);box.finish(level);return;}
        var pool=choices(level);boolean move=box.locations.size()>1&&box.uses+1>=box.moveThreshold;var result=move?new ItemStack(Items.ENDER_EYE):pool.get(level.random.nextInt(pool.size())).copy();GunItem.prepare(level,result);var before=Loadout.data(p).copy();
        if(!me.cryo.zombieroolclassic.api.ClassicApi.tryPayment(p,me.cryo.zombieroolclassic.api.ClassicEvents.PurchaseKind.MYSTERY_BOX,ClassicMap.get(level).boxPrice,result))return;
        box.receipt=new CompoundTag();for(var key:List.of("flesh","iron","potato","carrot"))box.receipt.putInt(key,Math.max(0,before.getInt(key)-Loadout.data(p).getInt(key)));box.uses++;box.moving=move;box.reward=result;box.owner=p.getUUID();box.paidAt=level.getGameTime();box.display=EntityType.ITEM_DISPLAY.create(level);
        if(box.display!=null){try{box.display.load(TagParser.parseTag("{NoGravity:1b,Invulnerable:1b,billboard:'center',item_display:'gui',transformation:{translation:[0f,0f,0f],scale:[0.7f,0.7f,0.7f],left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f]}}"));}catch(com.mojang.brigadier.exceptions.CommandSyntaxException impossible){throw new IllegalStateException(impossible);}box.display.setPos(displayCenter(level));box.display.getSlot(0).set(result.copy());level.addFreshEntity(box.display);}
        level.blockEvent(box.pos,level.getBlockState(box.pos).getBlock(),1,1);
    }
    public static void tick(ServerLevel level){
        var box=BOXES.get(level);if(box==null)return;var center=displayCenter(level);
        if(level.getGameTime()%20==0)level.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,center.x,center.y,center.z,3,.25,.2,.25,.01);
        if(box.owner==null)return;long age=level.getGameTime()-box.paidAt;if(box.moving&&age>=100){box.relocate(level);return;}if(box.moving&&age>=60&&box.display!=null)box.display.setPos(center.add(0,(age-60)*.03,0));if(age>=260){box.finish(level);return;}
        if(box.display!=null&&age%3==0){var pool=choices(level);box.display.getSlot(0).set((age<60?pool.get(level.random.nextInt(pool.size())):box.reward).copy());}
    }
    private void finish(ServerLevel level){moving=false;owner=null;reward=ItemStack.EMPTY;removeDisplay();level.blockEvent(pos,level.getBlockState(pos).getBlock(),1,0);}
    private void relocate(ServerLevel level){
        var targets=new ArrayList<>(locations);targets.remove(pos);if(targets.isEmpty()){finish(level);return;}
        if(level.getPlayerByUUID(owner) instanceof ServerPlayer buyer){Loadout.credit(buyer,receipt.getInt("flesh"));for(var key:List.of("iron","potato","carrot"))Loadout.data(buyer).putInt(key,Math.min(9999,Loadout.data(buyer).getInt(key)+receipt.getInt(key)));Network.inventory(buyer);}
        BlockPos previous=pos,previousOther=other;finish(level);
        pos=targets.get(level.random.nextInt(targets.size()));other=pos.relative(ChestBlock.getConnectedDirection(hidden.get(pos).state));
        for(var point:List.of(previous,previousOther))level.setBlock(point,Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState(),2|16|32);
        for(var point:List.of(pos,other))level.setBlock(point,hidden.get(point).state,2|16|32);
        for(var point:List.of(pos,other)){var saved=hidden.get(point);var entity=level.getBlockEntity(point);if(entity!=null&&!saved.entity.isEmpty()){entity.load(saved.entity);entity.setChanged();}var state=level.getBlockState(point);level.sendBlockUpdated(point,state,state,3);}
        uses=0;moveThreshold=4+level.random.nextInt(9);receipt=new CompoundTag();
        level.playSound(null,pos,net.minecraft.sounds.SoundEvents.ENDERMAN_TELEPORT,net.minecraft.sounds.SoundSource.BLOCKS,.8f,1);
    }
    private void removeDisplay(){if(display!=null){display.discard();display=null;}}
}
