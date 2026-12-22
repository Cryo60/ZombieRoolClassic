package me.cryo.zombieroolclassic;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;
import java.util.*;
import java.util.function.Supplier;

public final class Content {
    public static final String ID = ZombieRoolClassic.MOD_ID;
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ID);
    public static final DeferredRegister<net.minecraft.world.entity.ai.attributes.Attribute> ATTRIBUTES=DeferredRegister.create(ForgeRegistries.ATTRIBUTES,ID);
    public static final RegistryObject<net.minecraft.world.entity.ai.attributes.Attribute> RANGED_DAMAGE=ATTRIBUTES.register("ranged_damage",()->new net.minecraft.world.entity.ai.attributes.RangedAttribute("attribute.name.zombierool_classic.ranged_damage",0,0,10000).setSyncable(true));
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ID);
    public static final DeferredRegister<net.minecraft.sounds.SoundEvent> SOUNDS=DeferredRegister.create(ForgeRegistries.SOUND_EVENTS,ID);
    public static final RegistryObject<net.minecraft.sounds.SoundEvent> MUSIC=sound("zombie_soundtrack"),BUY=sound("buy"),EXPLOSION=sound("explosion_old"),UPGRADED_SHOT=sound("gun_fire_upgraded"),START=sound("start_zombie");
    private static RegistryObject<net.minecraft.sounds.SoundEvent> sound(String id){return SOUNDS.register(id,()->net.minecraft.sounds.SoundEvent.createVariableRangeEvent(new net.minecraft.resources.ResourceLocation(ID,id)));}
    public static final RegistryObject<net.minecraft.sounds.SoundEvent> NEXT_WAVE=sound("next_wave_zombie");
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(net.minecraft.core.registries.Registries.CREATIVE_MODE_TAB, ID);
    public static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS=DeferredRegister.create(ForgeRegistries.MENU_TYPES,ID);
    public static final RegistryObject<net.minecraft.world.inventory.MenuType<ShopMenu>> SHOP_MENU=MENUS.register("shop",()->net.minecraftforge.common.extensions.IForgeMenuType.create(ShopMenu::new));
    public static final Map<String, RegistryObject<Item>> GUNS = new LinkedHashMap<>();
    public static final Map<Bonuses.Kind,RegistryObject<Item>> BONUSES=new EnumMap<>(Bonuses.Kind.class);
    public static final RegistryObject<Item> AMMO_BAG=ITEMS.register("ammo_bag",()->new BonusItem(null));
    public static final RegistryObject<Item> CUSTOM_GUN = ITEMS.register("custom_gun", () -> new GunItem("custom"));
    public static final RegistryObject<Item> GRENADE = ITEMS.register("grenade", GrenadeItem::new);
    public static final RegistryObject<Item> TEXTURE_KIT = ITEMS.register("texture_kit",()->new Item(new Item.Properties().stacksTo(1)){
        @Override public net.minecraft.world.InteractionResultHolder<ItemStack> use(net.minecraft.world.level.Level level,net.minecraft.world.entity.player.Player p,net.minecraft.world.InteractionHand hand){
            if(p instanceof net.minecraft.server.level.ServerPlayer player && p.isCreative() && p.hasPermissions(2)){Network.kitMetadata(player);Network.menu(player,"kit");}
            return net.minecraft.world.InteractionResultHolder.sidedSuccess(p.getItemInHand(hand),level.isClientSide);
        }
    });
    public static final Map<String,RegistryObject<Block>> PERK_MACHINES=new LinkedHashMap<>();
    public static final RegistryObject<Block> MUZZLE_FLASH=BLOCKS.register("muzzle_flash",MuzzleFlash::new);
    public static final RegistryObject<Block> PLAYER_SPAWNER = block("player_spawner", () -> new MarkerBlock("player"));
    public static final RegistryObject<Block> ZOMBIE_SPAWNER = block("zombie_spawner", () -> new MarkerBlock("zombie"));
    public static final RegistryObject<Block> SPIDER_SPAWNER = block("spider_spawner", () -> new MarkerBlock("spider"));
    public static final RegistryObject<Block> RESTRICT = block("restrict", RestrictBlock::new);
    public static final RegistryObject<Block> BARRICADE=block("barricaded_door",Defense.Barricade::new);
    public static final RegistryObject<Block> BROKEN_DOOR=BLOCKS.register("broken_door",Defense.BrokenDoor::new);
    public static final RegistryObject<Block> OBSTACLE = block("buyable_obstacle", () -> new ShopBlock(false));
    public static final RegistryObject<Block> WEAPON = block("buyable_weapon", () -> new ShopBlock(true));
    public static final RegistryObject<Block> TRAP_CONTROL=block("trap_control",()->new Traps.TrapBlock(Traps.Kind.CONTROL));
    public static final RegistryObject<Block> SPIKE_TRAP=block("spike_trap",()->new Traps.TrapBlock(Traps.Kind.SPIKES));
    public static final RegistryObject<Block> ELECTRIC_TRAP=block("electric_trap",()->new Traps.TrapBlock(Traps.Kind.ELECTRIC));
    public static final RegistryObject<Block> FIRE_TRAP=block("fire_trap",()->new Traps.TrapBlock(Traps.Kind.FIRE));
    public static final RegistryObject<BlockEntityType<Traps.Data>> TRAP_DATA=BLOCK_ENTITIES.register("trap",()->BlockEntityType.Builder.of(Traps.Data::new,TRAP_CONTROL.get(),SPIKE_TRAP.get(),ELECTRIC_TRAP.get(),FIRE_TRAP.get()).build(null));
    public static final RegistryObject<Block> MYSTERY_BOX=machine("mystery_box",ClassicMachines.Box::new);
    public static final RegistryObject<Block> ALPHA_ACTIVATOR=block("alpha_activator",AlphaActivatorBlock::new);
    public static final RegistryObject<Block> ALPHA_RECEPTOR=block("alpha_receptor",AlphaReceptorBlock::new);
    public static final RegistryObject<Block> PACK_A_PUNCH=machine("pack_a_punch",ClassicMachines.Punch::new);
    public static final RegistryObject<BlockEntityType<ClassicMachines.BoxData>> MYSTERY_DATA=BLOCK_ENTITIES.register("mystery_box",()->BlockEntityType.Builder.of(ClassicMachines.BoxData::new,MYSTERY_BOX.get()).build(null));
    public static final RegistryObject<BlockEntityType<ClassicMachines.PunchData>> PUNCH_DATA=BLOCK_ENTITIES.register("pack_a_punch",()->BlockEntityType.Builder.of(ClassicMachines.PunchData::new,PACK_A_PUNCH.get()).build(null));
    public static final RegistryObject<BlockEntityType<ShopBlock.Data>> SHOP_DATA = BLOCK_ENTITIES.register("shop",
        () -> BlockEntityType.Builder.of(ShopBlock.Data::new, OBSTACLE.get(), WEAPON.get()).build(null));
    public static final RegistryObject<EntityType<ClassicZombie>> ZOMBIE = ENTITIES.register("zombie",
        () -> EntityType.Builder.of(ClassicZombie::new, MobCategory.MONSTER).sized(.6f, 1.95f).clientTrackingRange(10).build(ID + ":zombie"));
    public static final RegistryObject<EntityType<ClassicSpider>> SPIDER = ENTITIES.register("spider",
        () -> EntityType.Builder.of(ClassicSpider::new, MobCategory.MONSTER).sized(.9f, .45f).clientTrackingRange(10).build(ID + ":spider"));
    public static final RegistryObject<EntityType<ClassicExplosive>> EXPLOSIVE = ENTITIES.register("explosive",
        () -> EntityType.Builder.<ClassicExplosive>of(ClassicExplosive::new, MobCategory.MISC).sized(.25f, .25f).clientTrackingRange(8).updateInterval(2).build(ID + ":explosive"));
    public static final int TEXTURE_SLOTS = 32;
    public static final List<RegistryObject<Block>> TEXTURE_BLOCKS = new ArrayList<>();
    static {
        for (String name : List.of("pistol", "assault_rifle", "heavy_rifle", "light_rifle", "sniper_rifle", "rocket_launcher", "battle_rifle", "bolt_action_rifle", "raygun", "service_rifle", "bullpup_rifle", "magnum", "smg", "lmg")) {
            GUNS.put(name, ITEMS.register(name, () -> new GunItem(name)));
        }
        for(var bonus:Bonuses.Kind.values())BONUSES.put(bonus,ITEMS.register(bonus.id()+"_bonus",()->new BonusItem(bonus)));
        for(var kind:Perks.Kind.values())PERK_MACHINES.put(kind.id,block(kind.id+"_machine",()->new PerkMachine(kind)));
        for (int i = 0; i < TEXTURE_SLOTS; i++) {
            final int slot=i;
            String name = "texture_" + i;
            var cube = block(name, () -> TextureBlocks.cube(slot,false));
            TEXTURE_BLOCKS.add(cube);
            block(name + "_stairs", () -> TextureBlocks.stairs(slot,() -> cube.get().defaultBlockState()));
            block(name + "_slab", () -> TextureBlocks.slab(slot));
            block(name + "_fence", () -> TextureBlocks.fence(slot));
            block(name + "_wall", () -> TextureBlocks.wall(slot));
            block(name + "_pane", () -> TextureBlocks.pane(slot));
            block(name + "_door", () -> TextureBlocks.door(slot));
            block(name + "_head", () -> TextureBlocks.cube(slot,true));
            ITEMS.register(name+"_item",()->new Item(new Item.Properties()));
        }
        TABS.register("classic", () -> CreativeModeTab.builder().title(Component.literal("ZombieRool Classic"))
            .icon(() -> new ItemStack(GUNS.get("pistol").get())).displayItems((params, out) -> {
                PERK_MACHINES.values().forEach(b->out.accept(b.get()));GUNS.values().forEach(g -> out.accept(g.get())); out.accept(GRENADE.get());out.accept(TEXTURE_KIT.get());
                for (var b : List.of(PLAYER_SPAWNER, ZOMBIE_SPAWNER, SPIDER_SPAWNER, RESTRICT, OBSTACLE, WEAPON,BARRICADE,MYSTERY_BOX,PACK_A_PUNCH,ALPHA_ACTIVATOR,ALPHA_RECEPTOR,TRAP_CONTROL,SPIKE_TRAP,ELECTRIC_TRAP,FIRE_TRAP)) out.accept(b.get());
                for(var b:BLOCKS.getEntries())if(!b.getId().getPath().endsWith("_water")&&TextureKit.registeredTexture(b.get().asItem()))out.accept(TextureKit.catalogStack(b.get().asItem()));
            }).build());
    }
    private static BlockBehaviour.Properties decor() { return BlockBehaviour.Properties.of().strength(2).sound(SoundType.STONE); }
    private static RegistryObject<Block> machine(String name,Supplier<Block> factory){var block=BLOCKS.register(name,factory);ITEMS.register(name,()->new BlockItem(block.get(),new Item.Properties()){
        @Override public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer){consumer.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions(){@Override public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer(){return MachineRenderers.itemRenderer();}});}
    });return block;}
    private static RegistryObject<Block> block(String name, Supplier<Block> factory) {
        var result = BLOCKS.register(name, factory);
        ITEMS.register(name, () -> (result.get() instanceof DoorBlock||result.get() instanceof PerkMachine)?new DoubleHighBlockItem(result.get(),new Item.Properties()):new BlockItem(result.get(), new Item.Properties()));
        return result;
    }
    public static void register(IEventBus bus) {
        ATTRIBUTES.register(bus);
        TextureWater.register(bus);MENUS.register(bus);
        ITEMS.register(bus); BLOCKS.register(bus); ENTITIES.register(bus); BLOCK_ENTITIES.register(bus); TABS.register(bus);SOUNDS.register(bus);
        bus.addListener(Content::attributes);
        bus.addListener((net.minecraftforge.event.entity.EntityAttributeModificationEvent event)->event.add(EntityType.PLAYER,RANGED_DAMAGE.get()));
    }
    private static void attributes(EntityAttributeCreationEvent e) {
        e.put(ZOMBIE.get(), ClassicZombie.createAttributes().build());
        e.put(SPIDER.get(), ClassicSpider.createAttributes().build());
    }
    public static boolean enemy(Entity e) { return e instanceof ClassicZombie || e instanceof ClassicSpider; }
}
