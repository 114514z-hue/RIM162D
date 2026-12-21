package dev.rim162d;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;

public final class Missile extends Entity implements IEntityAdditionalSpawnData {
    Vec3 port=Vec3.ZERO,axis=Vec3.ZERO,goal=Vec3.ZERO;
    int duration,age,targetId,mode;
    net.minecraft.core.BlockPos origin;
    UUID owner;
    String name;
    LivingEntity target;
    long expires,advanced;
    // A tracked projectile may enter a loaded but non-ticking chunk. Advance its animation once,
    // without advancing other entities, keeping chunks alive, or retaining unloaded dimensions.
    private static final java.util.Map<ServerLevel,java.util.List<java.lang.ref.WeakReference<Missile>>> flights=new java.util.WeakHashMap<>();
    static void finishFrame(net.minecraftforge.event.TickEvent.LevelTickEvent event){
        if(event.phase!=net.minecraftforge.event.TickEvent.Phase.END || !(event.level instanceof ServerLevel l))return;
        var group=flights.get(l);
        if(group==null || group.isEmpty())return;
        for(int i=group.size()-1;i>=0;i--){
            Missile m=group.get(i).get();
            if(m==null||m.isRemoved()||!m.isAddedToWorld()){group.remove(i);continue;}
            if(m.advanced<l.getGameTime()){
                if(!l.hasChunkAt(m.blockPosition()))m.discard();
                else m.advance(l);
            }
        }
    }
    boolean loopTried,direct;
    Vec3 correction,offset=Vec3.ZERO;
    public Missile(EntityType<? extends Missile> type,Level l){super(type,l);noPhysics=true;}
    Missile(ServerLevel l,Vec3 port,Vec3 dir,LivingEntity e,Launcher w){
        this(RIM162D.MISSILE.get(),l);
        this.port=port;axis=dir;goal=e.getBoundingBox().getCenter();target=e;targetId=e.getId();
        direct=w.direct;origin=w.getBlockPos();owner=w.owner;name=w.name;mode=w.mode;
        duration=flightTicks(port,goal);
        advanced=l.getGameTime();expires=advanced+duration+4;
        flights.computeIfAbsent(l,k->new java.util.ArrayList<>()).add(new java.lang.ref.WeakReference<>(this));
        setPos(at(0));
    }
    // Vanilla derives the draw radius from bounding-box size. This entity is narrow but long.
    @Override public boolean shouldRenderAtSqrDistance(double d){return d<336*336;}
    @Override public AABB getBoundingBoxForCulling(){return getBoundingBox().inflate(3.5);}
    // Block-space animation keyframes, not a physics model.
    static int flightTicks(Vec3 port,Vec3 end){
        return 2+Math.max(4,(int)Math.ceil(port.distanceTo(end)/Math.min(7.6,1.8*Settings.speed.get())));
    }
    static Vec3 curve(Vec3 port,Vec3 dir,Vec3 end,double u,boolean direct){
        double span=Math.min(22,Math.max(4,port.distanceTo(end)*.38));
        Vec3 start=port.add(dir.scale(1.65));
        if(direct)return start.lerp(end,u);
        boolean low=dir.y<.30;
        Vec3 a=start.add(dir.scale(low?Math.min(6,span):span*(1+.56*dir.y)));
        Vec3 b=start.lerp(end,.68).add(0,low?2.5:Math.max(5,span*(.38+dir.y)),0);
        double v=1-u;
        return start.scale(v*v*v).add(a.scale(3*v*v*u)).add(b.scale(3*v*u*u)).add(end.scale(u*u*u));
    }
    Vec3 at(double t){
        if(t<=2)return port.add(axis.scale(-1.35+.65*t+.425*t*t));
        return curve(port,axis,goal,Math.min(1,(t-2)/Math.max(1,duration-2)),direct);
    }
    Vec3 facing(double t){
        if(t<=2)return axis;
        return at(Math.min(duration,t+.12)).subtract(at(Math.min(duration-.12,t-.12))).normalize();
    }
    static boolean clear(ServerLevel l,Vec3 port,Vec3 dir,LivingEntity e,boolean direct){
        Vec3 end=e.getBoundingBox().getCenter(),last=port.subtract(dir.scale(1.35));
        int steps=flightTicks(port,end)-2;
        if(port.y>=l.getMaxBuildHeight())return false;
        if(direct && end.subtract(port).dot(dir)<1.65)return false;
        for(int i=0;i<=steps;i++){
            Vec3 next=curve(port,dir,end,i/(double)steps,direct);
            if(next.y>=l.getMaxBuildHeight()||!Rules.clear(l,last,next,e))return false;
            last=next;
        }
        return true;
    }
    @Override public void tick(){
        super.tick();
        if(level().isClientSide){
            Vec3 previous=position();
            ++age;
            if(level().getEntity(targetId) instanceof LivingEntity e && e.isAlive()){
                Vec3 now=e.getBoundingBox().getCenter();
                if(now.distanceToSqr(goal)<64)goal=now;
            }
            Vec3 next=at(age);
            if(correction!=null){
                // Resolve packet jitter against nearby animation frames. Do not snap back a full tick.
                Vec3 reference=next;
                for(int i=Math.max(0,age-3);i<=Math.min(duration,age+1);i++){
                    Vec3 candidate=at(i);
                    if(candidate.distanceToSqr(correction)<reference.distanceToSqr(correction))reference=candidate;
                }
                Vec3 residual=correction.subtract(reference);
                if(residual.lengthSqr()<36)offset=offset.lerp(residual,.55);
                else if(age<duration)offset=correction.subtract(next);
                correction=null;
            }
            if(offset.lengthSqr()>.001){
                next=next.add(offset);offset=offset.scale(.79);
            }
            setPos(next);
            if(age<=duration)Effects.step(this,previous);
            if(age>duration+12)discard();
            return;
        }
        advance((ServerLevel)level());
    }
    private void advance(ServerLevel l){
        if(advanced>=l.getGameTime())return;
        advanced=l.getGameTime();
        if(l.getGameTime()>expires || target==null || target.level()!=l || !target.isAlive() ||
                !l.hasChunkAt(target.blockPosition()) || target.distanceToSqr(port)>336*336 || ++age>duration){
            discard();return;
        }
        Vec3 now=target.getBoundingBox().getCenter();
        if(now.distanceToSqr(goal)>64){discard();return;}
        goal=now;
        Vec3 next=at(age);
        if(next.y>=l.getMaxBuildHeight()||!Rules.clear(l,position(),next,this)){discard();return;}
        setPos(next);
        if(age==duration){
            if(Rules.eligible(l,target,owner,name,mode) && l.hasChunkAt(origin) && Rules.reachable(l,origin,Rules.covered(l,origin),target)){
                // The hit is a coordinate-bearing world packet. Independent of client-side missile lifetime and position.
                var packet=new ClientboundLevelParticlesPacket(RIM162D.IMPACT.get(),true,next.x,next.y,next.z,0,0,0,0,1);
                for(var p:l.players())if(p.distanceToSqr(next)<336*336)p.connection.send(packet);
                affect(l);
            }
            discard();
        }
    }
    private void affect(ServerLevel l){
        double radius=Settings.radius.get();
        for(LivingEntity m:l.getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(radius))){
            Vec3 center=m.getBoundingBox().getCenter();
            float amount=Rules.amount(center.distanceTo(position()));
            if(amount>0&&Rules.eligible(l,m,owner,name,mode)&&Rules.clear(l,position(),center,this))
                m.hurt(l.damageSources().magic(),amount);
        }
    }
    public void lerpTo(double x,double y,double z,float yaw,float pitch,int steps,boolean teleport){
        correction=new Vec3(x,y,z);
    }
    public Packet<ClientGamePacketListener> getAddEntityPacket(){return NetworkHooks.getEntitySpawningPacket(this);}
    static void write(FriendlyByteBuf b,Vec3 p){b.writeDouble(p.x).writeDouble(p.y).writeDouble(p.z);}
    static Vec3 read(FriendlyByteBuf b){return new Vec3(b.readDouble(),b.readDouble(),b.readDouble());}
    public void writeSpawnData(FriendlyByteBuf b){
        write(b,port);write(b,goal);write(b,axis);
        b.writeVarInt(age);b.writeVarInt(duration);b.writeVarInt(targetId);b.writeBoolean(direct);
    }
    public void readSpawnData(FriendlyByteBuf b){
        port=read(b);goal=read(b);axis=read(b);age=b.readVarInt();duration=b.readVarInt();targetId=b.readVarInt();direct=b.readBoolean();
        setPos(at(age));setOldPosAndRot();
    }
    protected void defineSynchedData(){}
    protected void addAdditionalSaveData(CompoundTag t){}
    protected void readAdditionalSaveData(CompoundTag t){}
}
