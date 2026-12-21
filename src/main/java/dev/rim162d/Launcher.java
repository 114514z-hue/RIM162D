package dev.rim162d;

import java.util.UUID;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

public final class Launcher extends BlockEntity implements MenuProvider {
    static final int CAPACITY=8, SLEW=10;
    static final double PIVOT=2.17, FRONT=1.78, BACK=-1.64;
    boolean direct;
    // IDs only. Blocked groups resume on a later tick without pinning entities or chunks.
    private int[] queue=new int[0];
    private int cursor,count;
    private void collect(ServerLevel l, BlockPos p, int range, Vec3 center){
        var batch=new java.util.ArrayList<LivingEntity>();
        for(int id:Scan.nearby(l,p,range)){
            Entity entity=l.getEntity(id);
            if(entity instanceof LivingEntity e && e.distanceToSqr(center)<=range*range
                    && Rules.eligible(l,e,owner,name,mode)) batch.add(e);
        }
        batch.sort(java.util.Comparator.comparingDouble(e->e.distanceToSqr(center)));
        cursor=0;count=batch.size();
        if(count>queue.length)queue=new int[count+8];
        for(int i=0;i<count;i++)queue[i]=batch.get(i).getId();
    }
    // Adjacent installations share one broad query for eight ticks. Never cache a Level in a value.
    static final class Scan {
        private record Entry(long time,int range,int[] ids){}
        private static final java.util.Map<ServerLevel,java.util.Map<Long,Entry>> levels=new java.util.WeakHashMap<>();
        static int[] nearby(ServerLevel l,BlockPos p,int range){
            int x=(p.getX()+32)>>6,z=(p.getZ()+32)>>6;
            long key=net.minecraft.world.level.ChunkPos.asLong(x,z),now=l.getGameTime();
            var cells=levels.computeIfAbsent(l,k->new java.util.HashMap<>());
            Entry hit=cells.get(key);
            if(hit!=null && hit.range>=range && now-hit.time<8)return hit.ids;
            if(cells.size()>=128)cells.clear();
            double r=range+36;
            var area=new AABB(64*x-r,l.getMinBuildHeight(),64*z-r,64*x+r,l.getMaxBuildHeight(),64*z+r);
            var found=l.getEntitiesOfClass(LivingEntity.class,area);
            int[] ids=new int[found.size()];
            for(int i=0;i<ids.length;i++)ids[i]=found.get(i).getId();
            cells.put(key,new Entry(now,range,ids));
            return ids;
        }
    }
    static float pitch(Vec3 delta,int slot){
        double h=Math.sqrt(Math.max(0,delta.horizontalDistanceSqr()-dx(slot)*dx(slot)));
        double offset=Math.asin(dy(slot)/Math.max(.5,Math.hypot(h,delta.y)));
        return (float)Math.max(-42,Math.min(89,Math.toDegrees(Math.atan2(delta.y,h)-offset)));
    }
    private static final float[] LIFTS={15,32,54,76};
    UUID owner;
    String name="";
    int ammo=CAPACITY,reload,delay,mode,idle;
    boolean enabled=true,blocked,aiming,covered;
    long shot=-100,aimTime=-100,heard=Long.MIN_VALUE;
    float yaw=180,oldYaw=180,tilt=5,oldTilt=5;
    int cell=-1, pending=-1;
    public Launcher(BlockPos pos,BlockState s){
        super(RIM162D.TILE.get(),pos,s);
        idle=Math.floorMod(pos.hashCode(),10);
    }
    public AABB getRenderBoundingBox(){return new AABB(worldPosition).inflate(2.7,4.5,2.7);}
    public Component getDisplayName(){return Component.translatable("block.rim162d.mk29");}
    public AbstractContainerMenu createMenu(int i,Inventory inv,Player p){return new Panel(i,inv,this);}
    boolean canEdit(Player p){return owner==null || p.getUUID().equals(owner) || p.hasPermissions(2);}
    int status(){return !enabled?0:reload>0?1:blocked?2:aiming?5:delay>0?3:covered?6:4;}
    void sync(){
        setChanged();
        level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),2);
    }
    // Model and entity spawn use identical local coordinates, including each tube offset.
    static double dx(int i){return ((i&1)==0?-1:1)*((i&2)==0?.625:1.255);}
    static double dy(int i){return i<4?.315:-.315;}
    static Vec3 transform(BlockPos p,int i,float yaw,float tilt,double z){
        return new Vec3(dx(i),dy(i),z).xRot((float)Math.toRadians(tilt)).yRot((float)Math.toRadians(yaw))
                .add(p.getX()+.5,p.getY()+PIVOT,p.getZ()+.5);
    }
    static Vec3 axis(float yaw,float tilt){
        return new Vec3(0,0,1).xRot((float)Math.toRadians(tilt)).yRot((float)Math.toRadians(yaw));
    }
    static void run(Level level,BlockPos p,BlockState s,Launcher w){
        if(w.reload>0){
            if(--w.reload==0){w.ammo=CAPACITY; w.sync();}
            else if((w.reload&15)==0)w.setChanged();
        }
        if(w.delay>0)--w.delay;
        if(!w.enabled||w.reload>0){
            w.count=w.cursor=0;
            if(w.aiming){w.aiming=false;w.pending=-1;w.sync();}
            return;
        }
        ServerLevel l=(ServerLevel)level;
        if(w.aiming){
            if(l.getGameTime()-w.aimTime<SLEW||w.delay>0)return;
            w.aiming=false;
            Entity selected=l.getEntity(w.pending); w.pending=-1;
            int i=CAPACITY-w.ammo;
            Vec3 port=transform(p,i,w.yaw,w.tilt,FRONT);
            Vec3 dir=axis(w.yaw,w.tilt);
            if(selected instanceof LivingEntity m && m.distanceToSqr(Vec3.atCenterOf(p))<=Math.pow(Settings.range.get(),2)
                    && Rules.eligible(l,m,w.owner,w.name,w.mode)&&Rules.reachable(l,p,Rules.covered(l,p),m)&&Missile.clear(l,port,dir,m,w.direct)
                    && l.addFreshEntity(new Missile(l,port,dir,m,w))){
                w.shot=l.getGameTime();w.cell=i;w.delay=20;
                if(--w.ammo==0)w.reload=160;
            }
            w.sync();return;
        }
        if(w.delay>SLEW)return;
        if(w.idle>0){--w.idle;return;}
        if(!level.getBlockState(p.above()).is(s.getBlock()))return;
        int slot=CAPACITY-w.ammo,range=Settings.range.get();
        Vec3 center=Vec3.atCenterOf(p);
        LivingEntity best=null;
        w.covered=Rules.covered(l,p);
        boolean obstruction=w.cursor>0 && w.blocked;
        if(w.cursor>=w.count){
            w.collect(l,p,range,center);
            obstruction=false;
        }
        float yaw=0,tilt=0;
        int budget=3, limit=Math.min(w.count,w.cursor+24);
        while(w.cursor<limit && budget>0){
            Entity candidate=l.getEntity(w.queue[w.cursor++]);
            if(!(candidate instanceof LivingEntity e) || !e.isAlive() || e.distanceToSqr(center)>range*range
                    || !Rules.reachable(l,p,w.covered,e))continue;
            --budget;
            Vec3 delta=e.getBoundingBox().getCenter().subtract(center.add(0,PIVOT-.5,0));
            double horizontal=Math.sqrt(delta.horizontalDistanceSqr());
            double correction=Math.asin(dx(slot)/Math.max(2.6,horizontal));
            float a=(float)Math.toDegrees(Math.atan2(delta.x,delta.z)-correction);
            float b=pitch(delta,slot);
            Vec3 port=transform(p,slot,a,b,FRONT);
            Vec3 heading=axis(a,b);
            boolean direct=delta.lengthSqr()>12 && Missile.clear(l,port,heading,e,true);
            if(!direct){
                boolean ok=false;
                for(float lift:LIFTS){
                    float test=Math.min(87,Math.max(lift,b+lift));
                    if(Missile.clear(l,transform(p,slot,a,test,FRONT),axis(a,test),e,false)){
                        b=test;ok=true;break;
                    }
                    if(test==87)break;
                }
                if(!ok){obstruction=true;continue;}
            }
            best=e;yaw=a;tilt=b;w.direct=direct;break;
        }
        w.blocked=best==null&&obstruction;
        if(best==null && w.cursor>=w.count)w.idle=obstruction?19:9;
        if(best!=null)w.cursor=w.count=0;
        if(best!=null){
            w.oldYaw=w.yaw; w.oldTilt=w.tilt;
            w.yaw=yaw;w.tilt=tilt;w.pending=best.getId();w.aiming=true;
            w.aimTime=l.getGameTime();w.idle=0;w.sync();
        }
    }
    public CompoundTag getUpdateTag(){
        var t=new CompoundTag();
        t.putBoolean("Off",!enabled); t.putLong("Shot",shot);t.putInt("Cell",cell);t.putInt("Ammo",ammo);
        t.putFloat("Yaw",yaw); t.putFloat("OldYaw",oldYaw); t.putFloat("Tilt",tilt);t.putFloat("OldTilt",oldTilt);
        t.putLong("AimTime",aimTime);t.putBoolean("Aiming",aiming);
        return t;
    }
    public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
    protected void saveAdditional(CompoundTag t){
        super.saveAdditional(t);t.merge(getUpdateTag());
        if(owner!=null)t.putUUID("Owner",owner);
        t.putString("Name",name);t.putInt("Reload",reload);t.putInt("Delay",delay);t.putInt("Mode",mode);
    }
    public void load(CompoundTag t){
        super.load(t);enabled=!t.getBoolean("Off");shot=t.contains("Shot")?t.getLong("Shot"):-100;
        cell=t.getInt("Cell");aimTime=t.getLong("AimTime");
        if(t.contains("Yaw")){
            yaw=t.getFloat("Yaw");oldYaw=t.getFloat("OldYaw");tilt=t.getFloat("Tilt");oldTilt=t.getFloat("OldTilt");
        }
        aiming=t.getBoolean("Aiming") && !t.contains("Delay");
        ammo=t.contains("Ammo")?Math.max(0,Math.min(CAPACITY,t.getInt("Ammo"))):CAPACITY;
        reload=ammo==0?Math.max(1,Math.min(160,t.getInt("Reload"))):0;
        delay=Math.max(0,Math.min(20,t.getInt("Delay")));mode=t.getInt("Mode")&1;
        owner=t.hasUUID("Owner")?t.getUUID("Owner"):null;name=t.getString("Name");
        count=cursor=0;idle=Math.floorMod(worldPosition.hashCode(),10);
    }
}
