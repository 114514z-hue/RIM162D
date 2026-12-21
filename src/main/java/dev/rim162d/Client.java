package dev.rim162d;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid="rim162d",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public final class Client {
    @SubscribeEvent public static void setup(FMLClientSetupEvent e){
        e.enqueueWork(()->MenuScreens.register(RIM162D.PANEL.get(),Console::new));
    }
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers e){
        e.registerBlockEntityRenderer(RIM162D.TILE.get(),c->new Mk29());
        e.registerEntityRenderer(RIM162D.MISSILE.get(),Flight::new);
    }
    static class InventoryModel extends BlockEntityWithoutLevelRenderer{
        InventoryModel(){super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),Minecraft.getInstance().getEntityModels());}
        @Override public void renderByItem(ItemStack item,ItemDisplayContext c,PoseStack p,MultiBufferSource src,int light,int ov){
            Mk29.draw(null,0,Mk29.MID,p,src,light);
        }
    }
    static class Flight extends EntityRenderer<Missile>{
        static final ResourceLocation TEX=RIM162D.id("textures/entity/paint.png");
        final Mesh near=Mesh.missile(true),far=Mesh.missile(false);
        final Mesh jet=new Mesh().band(0x1ff8251,12,-1.44,-.64,.001,.09)
            .band(0x1ffba6a,12,-.64,-.21,.09,.118)
            .band(0x1fff8cd,12,-.21,0,.118,.069)
            .band(0x1fff6c9,12,-.89,-.15,.001,.135);
        Flight(EntityRendererProvider.Context context){super(context);}
        public ResourceLocation getTextureLocation(Missile m){return TEX;}
        @Override public void render(Missile m,float yaw,float pt,PoseStack p,MultiBufferSource source,int light){
            double t=Mth.clamp(m.age-1+pt,0,m.duration);
            if(m.age>m.duration+1)return;
            Vec3 d=m.facing(t);
            double distance=Effects.camera().distanceTo(m.position());
            p.pushPose();
            p.mulPose(Axis.YP.rotation((float)Math.atan2(d.x,d.z)));
            p.mulPose(Axis.XP.rotation((float)Math.acos(Mth.clamp(d.y,-1,1))));
            float width=(float)Mth.clamp(distance/70,1,2.15);
            p.scale(width,1,width);
            VertexConsumer buf=source.getBuffer(Mesh.TYPE);
            (distance<36?near:far).draw(p,buf,light);
            if(t>=2.03){
                p.translate(0,-1.492,0);
                p.scale(.84f,1.22f+.16f*Mth.sin((float)t*4.52f),.84f);jet.draw(p,buf,light);
            }else{
                p.translate(0,-3.43-m.at(t).subtract(m.port).dot(m.axis),0);
                p.scale(1.75f,1.9f,1.75f);jet.draw(p,buf,light);
            }
            p.popPose();
        }
    }
}
