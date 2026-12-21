package dev.rim162d;

import java.lang.ref.WeakReference;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.core.particles.*;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.eventbus.api.SubscribeEvent;

@Mod.EventBusSubscriber(modid="rim162d",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public final class Effects {
    private static final List<WeakReference<Loop>> voices=new ArrayList<>();
    private static final long[] last={-10,-10,-10};
    static final SoundEvent DRIVE=SoundEvent.createVariableRangeEvent(RIM162D.id("drive")),PASS=SoundEvent.createVariableRangeEvent(RIM162D.id("pass")),
            BURST=SoundEvent.createVariableRangeEvent(RIM162D.id("burst"));
    static SpriteSet clouds,flash;
    private static long frame=-1;
    private static int budget;
    static Vec3 camera(){return Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();}
    @SubscribeEvent public static void register(RegisterParticleProvidersEvent e){
        e.registerSpriteSet(RIM162D.SMOKE.get(),sprites->{
            clouds=sprites;
            return (type,l,x,y,z,vx,vy,vz)->new Puff(l,new Vec3(x,y,z),vx,vy,vz,.28f,14,0);
        });
        e.registerSpriteSet(RIM162D.IMPACT.get(),sprites->{
            flash=sprites;
            return (type,l,x,y,z,vx,vy,vz)->burst(l,new Vec3(x,y,z));
        });
    }
    static int quality(Vec3 p){
        double d=camera().distanceToSqr(p);
        return Math.max(1,Settings.quality.get().ordinal()+1-(d>6400?1:0));
    }
    static void add(ClientLevel l,Vec3 p,double x,double y,double z,float size,int life,int kind){
        long t=l.getGameTime();
        if(frame!=t){frame=t;budget=42*(Settings.quality.get().ordinal()+1);}
        if(budget<=0)return;
        budget--;
        Minecraft.getInstance().particleEngine.add(new Puff(l,p,x,y,z,size,life,kind));
    }
    static void cue(ClientLevel l,int index,Vec3 p,SoundEvent sound,float vol){
        long t=l.getGameTime();
        if(Math.abs(t-last[index])<2 || camera().distanceToSqr(p)>112*112)return;
        last[index]=t;
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(sound,SoundSource.BLOCKS,vol,
                .97f+l.random.nextFloat()*.06f,l.random,p.x,p.y,p.z));
    }
    static void step(Missile f,Vec3 prev){
        ClientLevel l=(ClientLevel)f.level();
        int t=f.age,q=quality(f.position());
        var r=l.random;
        if(t==1){
            cue(l,0,f.port,RIM162D.LAUNCH.get(),.68f);
            Vec3 back=f.port.subtract(f.axis.scale(3.48));
            for(int i=0;i<4*q;i++){
                double speed=.11+r.nextDouble()*.28;
                add(l,back.subtract(f.axis.scale(r.nextDouble()*1.95)),-f.axis.x*speed+r.nextGaussian()*.06,
                        .028+r.nextDouble()*.056,-f.axis.z*speed+r.nextGaussian()*.06,.31f+r.nextFloat()*.26f,11+r.nextInt(9),0);
            }
            add(l,back,0,0,0,.57f,3,1);
        }
        if(!f.loopTried && t>=3 && camera().distanceToSqr(f.position())<42*42){
            f.loopTried=true;
            voices.removeIf(w->{var v=w.get();return v==null||v.isStopped()||v.f.isRemoved();});
            if(voices.size()<4){
                Loop loop=new Loop(f);voices.add(new WeakReference<>(loop));
                Minecraft.getInstance().getSoundManager().play(loop);
            }
        }
        if(t<2)return;
        Vec3 a=f.position().subtract(f.facing(t).scale(1.45));
        Vec3 b=t==2?f.port:prev.subtract(f.facing(t-1).scale(1.45));
        double length=a.distanceTo(b);
        int count=Math.min(2+q*3,Math.max(1,(int)Math.ceil(length*(.46+q*.32))));
        double wind=l.getGameTime()*.025;
        double wx=.021*Math.sin(wind)+.009,wz=.017*Math.cos(wind*.76);
        for(int i=0;i<count;i++){
            double u=(i+r.nextDouble()*.5)/count;
            Vec3 p=b.lerp(a,u);
            double ripple=.014*Math.sin((t+u)*2.6);
            add(l,p,wx+ripple+r.nextGaussian()*.012,.006+r.nextDouble()*.012,wz-ripple+r.nextGaussian()*.012,
                    .24f+r.nextFloat()*.124f,11+r.nextInt(8)+q,3);
        }
        if(t<=3)for(int i=0;i<q;i++)add(l,f.port,r.nextGaussian()*.055,r.nextDouble()*.075,r.nextGaussian()*.055,.28f,14,0);
    }
    static Particle burst(ClientLevel l,Vec3 pos){
        int q=quality(pos);
        cue(l,1,pos,BURST,.56f);
        var r=l.random;
        for(int i=0;i<q*5;i++){
            Vec3 d=new Vec3(r.nextGaussian(),r.nextGaussian(),r.nextGaussian()).normalize();
            add(l,pos.add(d.scale(.6)),d.x*.12,d.y*.12+.035,d.z*.12,.53f+r.nextFloat()*.38f,18+r.nextInt(17),2);
            add(l,pos,d.x*.36,d.y*.36,d.z*.36,.073f,6+r.nextInt(5),1);
            if(i<q*3)add(l,pos.add(d),d.x*.08,d.y*.08,d.z*.08,1.07f,7+r.nextInt(7),1);
        }
        return new Puff(l,pos,0,0,0,2.61f,8,1);
    }
    static class Puff extends TextureSheetParticle{
        final int kind;
        final float size;
        Puff(ClientLevel l,Vec3 p,double u,double v,double w,float size,int life,int kind){
            super(l,p.x,p.y,p.z);
            this.size=size;this.kind=kind;quadSize=size;lifetime=life;
            hasPhysics=false;xd=u;yd=v;zd=w;
            oRoll=roll=random.nextFloat()*6.28f;
            pickSprite(kind==1?flash:clouds);
            float c=(kind==2?.30f:.924f)+random.nextFloat()*.07f;
            setColor(c,c,c*.985f);alpha=kind==1?1:.78f;
        }
        public ParticleRenderType getRenderType(){return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;}
        public int getLightColor(float t){return kind==1?0xf000f0:super.getLightColor(t);}
        public void tick(){
            if(kind==3||kind==0){
                yd+=.00135;xd*=.986;zd*=.986;
            }
            super.tick();
            float u=(float)age/lifetime;roll+=.017f;
            if(kind==1){quadSize=size*(1.05f+.28f*u);alpha=1-u*u;setColor(1,.89f-.63f*u,.51f-.49f*u);}
            else {quadSize=size*(1+(kind==3?1.65f:1.92f)*u);alpha=(kind==3?.36f:kind==0?.47f:.74f)*(1-u)*(1-u*.66f);}
        }
    }
    static final class Loop extends AbstractTickableSoundInstance {
        final Missile f;
        Loop(Missile f){super(PASS,SoundSource.BLOCKS,RandomSource.create());this.f=f;looping=true;volume=.26f;tick();}
        public void tick(){
            if(f.isRemoved()||Minecraft.getInstance().level!=f.level()||f.age>=f.duration){stop();return;}
            x=f.getX();y=f.getY();z=f.getZ();pitch=1.14f-.28f*f.age/f.duration;
        }
    }
}
