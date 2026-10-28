package me.cryo.zombieroolclassic;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.*;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.common.SoundActions;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.*;
import net.minecraftforge.registries.*;
import java.util.*;
import java.util.function.Consumer;

public final class TextureWater {
    public static final DeferredRegister<FluidType> TYPES=DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES,Content.ID);
    public static final DeferredRegister<Fluid> FLUIDS=DeferredRegister.create(ForgeRegistries.FLUIDS,Content.ID);
    public static final List<RegistryObject<? extends Fluid>> SOURCES=new ArrayList<>();
    public static void register(IEventBus bus) {
        for(int slot=0;slot<32;slot++) {
            final int i=slot;String name="texture_"+i;
            var type=TYPES.register(name,()->new FluidType(FluidType.Properties.create().density(1000).viscosity(1000).canSwim(true).canDrown(true).supportsBoating(true).sound(SoundActions.BUCKET_FILL,SoundEvents.BUCKET_FILL).sound(SoundActions.BUCKET_EMPTY,SoundEvents.BUCKET_EMPTY)) {
                @Override public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer){consumer.accept(new IClientFluidTypeExtensions(){
                    @Override public ResourceLocation getStillTexture(){return new ResourceLocation(Content.ID,"block/texture_"+i);}
                    @Override public ResourceLocation getFlowingTexture(){return getStillTexture();}
                });}
            });
            var holder=new Holder();
            var source=FLUIDS.register(name,()->new ForgeFlowingFluid.Source(holder.properties));
            var flowing=FLUIDS.register(name+"_flowing",()->new ForgeFlowingFluid.Flowing(holder.properties));
            var block=Content.BLOCKS.register(name+"_water",()->new LiquidBlock(source,BlockBehaviour.Properties.copy(Blocks.WATER)));
            var bucket=Content.ITEMS.register(name+"_bucket",()->new BucketItem(source,new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
            holder.properties=new ForgeFlowingFluid.Properties(type,source,flowing).bucket(bucket).block(block).tickRate(5).slopeFindDistance(4).levelDecreasePerBlock(1);
            SOURCES.add(source);
        }
        TYPES.register(bus);FLUIDS.register(bus);
    }
    private static final class Holder {ForgeFlowingFluid.Properties properties;}
}
