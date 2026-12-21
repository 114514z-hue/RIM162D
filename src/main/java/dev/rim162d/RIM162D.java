package dev.rim162d;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.*;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.fml.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;

@Mod(RIM162D.ID)
public class RIM162D {
    public static final String ID = "rim162d";
    static ResourceLocation id(String s) { return new ResourceLocation(ID,s); }
    static final DeferredRegister<Block> BLOCKS=DeferredRegister.create(ForgeRegistries.BLOCKS,ID);
    static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,ID);
    static final DeferredRegister<BlockEntityType<?>> TILES=DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES,ID);
    static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(ForgeRegistries.ENTITY_TYPES,ID);
    static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(ForgeRegistries.MENU_TYPES,ID);
    static final DeferredRegister<SoundEvent> SOUNDS=DeferredRegister.create(ForgeRegistries.SOUND_EVENTS,ID);
    public static final RegistryObject<Block> STATION=BLOCKS.register("mk29",Station::new);
    static final RegistryObject<Item> KIT=ITEMS.register("mk29",()->new Kit(STATION.get()));
    public static final RegistryObject<BlockEntityType<Launcher>> TILE=TILES.register("mk29",()->
            BlockEntityType.Builder.of(Launcher::new, STATION.get()).build(null));
    public static final RegistryObject<EntityType<Missile>> MISSILE=TYPES.register("missile",()->
            EntityType.Builder.<Missile>of(Missile::new,MobCategory.MISC).sized(.32f,.32f).noSave()
                    .clientTrackingRange(22).updateInterval(2).setShouldReceiveVelocityUpdates(false).build("rim162d:missile"));
    public static final RegistryObject<MenuType<Panel>> PANEL=MENUS.register("panel",()->new MenuType<>(Panel::new,FeatureFlags.DEFAULT_FLAGS));
    static RegistryObject<SoundEvent> sound(String s) {return SOUNDS.register(s,()->SoundEvent.createVariableRangeEvent(id(s)));}
    static final RegistryObject<SoundEvent> LAUNCH=sound("launch");
    static final DeferredRegister<net.minecraft.core.particles.ParticleType<?>> FX=DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES,ID);
    static final RegistryObject<net.minecraft.core.particles.SimpleParticleType> IMPACT=FX.register("impact",()->new net.minecraft.core.particles.SimpleParticleType(true));
    static final RegistryObject<net.minecraft.core.particles.SimpleParticleType> SMOKE=FX.register("smoke",()->new net.minecraft.core.particles.SimpleParticleType(false));
    public RIM162D(){
        var bus=FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(bus); ITEMS.register(bus); TILES.register(bus);
        TYPES.register(bus); MENUS.register(bus); SOUNDS.register(bus); FX.register(bus);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(Legacy::mappings);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(Missile::finishFrame);
        bus.addListener(this::creative);
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, Settings.SERVER);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, Settings.CLIENT);
    }
    void creative(BuildCreativeModeTabContentsEvent e){
        if(e.getTabKey()==CreativeModeTabs.REDSTONE_BLOCKS) e.accept(KIT.get());
    }
}

