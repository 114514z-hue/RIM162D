package dev.rim162d;

import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.*;
import net.minecraftforge.api.distmarker.Dist;

// Simulates a custom creature that doesn't use Minecraft's Mob AI hierarchy.
@Mod.EventBusSubscriber(modid="rim162d",value=Dist.DEDICATED_SERVER,bus=Mod.EventBusSubscriber.Bus.MOD)
public class Fixture extends LivingEntity {
    static EntityType<Fixture> TYPE;
    static EntityType<Fixture> createType(){return TYPE=EntityType.Builder.<Fixture>of(Fixture::new,MobCategory.MISC)
            .sized(.7f,1.7f).build("rim162d:fixture");}
    @SubscribeEvent public static void register(RegisterEvent event){
        event.register(ForgeRegistries.Keys.ENTITY_TYPES,RIM162D.id("fixture"),Fixture::createType);
    }
    @SubscribeEvent public static void attributes(EntityAttributeCreationEvent event){
        event.put(TYPE,LivingEntity.createLivingAttributes().build());
    }
    Fixture(EntityType<? extends Fixture> type, Level l){super(type,l);}
    public Iterable<ItemStack> getArmorSlots(){return java.util.List.of();}
    public ItemStack getItemBySlot(EquipmentSlot slot){return ItemStack.EMPTY;}
    public void setItemSlot(EquipmentSlot slot,ItemStack value){}
    public HumanoidArm getMainArm(){return HumanoidArm.RIGHT;}
}
