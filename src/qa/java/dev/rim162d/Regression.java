package dev.rim162d;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.*;
import net.minecraftforge.gametest.*;
import java.util.*;

@GameTestHolder("rim162d")
@PrefixGameTestTemplate(false)
public class Regression {
    static Launcher place(ServerLevel l,BlockPos p){
        var s=RIM162D.STATION.get().defaultBlockState();
        l.setBlockAndUpdate(p,s);
        l.setBlockAndUpdate(p.above(),s.setValue(Station.HALF,DoubleBlockHalf.UPPER));
        return (Launcher) l.getBlockEntity(p);
    }
    // Only one Forge tick hook. Do not mutate its scheduler from within its own iterator.
    private static final Map<Long,Runnable> timeline=new HashMap<>();
    private static Runnable watch;
    static void at(long tick,Runnable job){timeline.put(tick,job);}
    @GameTest(template="deck",timeoutTicks=1800)
    public static void battery(GameTestHelper h){
        ServerLevel l=h.getLevel();
        BlockPos p=h.absolutePos(new BlockPos(4,260,8));
        for(int k=0;k<=14;k++)l.setChunkForced((p.getX()>>4)+k,p.getZ()>>4,true);
        timeline.clear();watch=null;
        h.onEachTick(()->{
            Runnable job=timeline.remove(h.getTick());
            if(job!=null)job.run();
            if(watch!=null)watch.run();
        });
        at(h.getTick()+2,()->waitForChunks(h,l,p));
    }
    static void waitForChunks(GameTestHelper h,ServerLevel l,BlockPos p){
        for(int k=0;k<=14;k++){
            var q=p.east(k*16);
            if(!l.isPositionEntityTicking(q)||!l.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(q))){
                at(h.getTick()+5,()->waitForChunks(h,l,p));
                return;
            }
        }
        BlockPos goal=p.east(15);
        for(Entity e:l.getEntitiesOfClass(Mob.class,new AABB(p).inflate(256))) e.discard();
        l.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false,l.getServer());
        l.setDayTime(18000);l.setWeatherParameters(10000,0,false,false);
        for(int x=-2;x<20;x++)for(int z=-3;z<10;z++)l.setBlockAndUpdate(p.offset(x,-1,z),Blocks.STONE.defaultBlockState());
        Launcher w=place(l,p);
        var player=h.makeMockPlayer();
        var mob=h.spawn(EntityType.HUSK,19,260,8);mob.setNoAi(true);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);mob.setHealth(1000);
        var dog=h.spawn(EntityType.WOLF,19,260,9);dog.tame(player);dog.setNoAi(true);
        float hp=dog.getHealth();
        var ender=h.spawn(EntityType.ENDERMAN,8,260,12);
        h.assertTrue(Rules.eligible(l,ender,null,"",0),"enderman");
        h.assertTrue(!Rules.eligible(l,player,null,"",0)&&!Rules.eligible(l,dog,null,"",0),"protected");
        ender.discard();
        h.assertTrue(Rules.amount(0)==200 && Rules.amount(2)==200 && Rules.amount(4)==100 && Rules.amount(6)==0,"falloff");
        l.setBlockAndUpdate(goal.above(4),Blocks.STONE.defaultBlockState());
        h.assertTrue(!Rules.exposed(l,mob),"underground");
        l.removeBlock(goal.above(4),false);
        h.assertTrue(Rules.exposed(l,mob),"surface "+mob.position()+" height="+l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,goal.getX(),goal.getZ()));
        for(int z=-3;z<=9;z++)for(int y=0;y<3;y++)l.setBlockAndUpdate(p.offset(7,y,z),Blocks.STONE.defaultBlockState());
        h.assertTrue(!Rules.clear(l,Vec3.atCenterOf(p.above()),mob.position(),mob),"direct sight");
        for(int dz=-2;dz<=2;dz++)for(int dx=-2;dx<=4;dx++)l.setBlockAndUpdate(p.offset(dx,3,dz),Blocks.GLASS.defaultBlockState());
        for(int z=-3;z<=9;z++)for(int y=0;y<4;y++)l.setBlockAndUpdate(p.offset(4,y,z),Blocks.GLASS.defaultBlockState());
        w.enabled=false;
        at(h.getTick()+10,()->{
        w.enabled=true;
        w.idle=0;Launcher.run(l,p,w.getBlockState(),w);
        System.out.println("RIM162D blocked test state="+w.status()+" aim="+w.aiming+" blocked="+w.blocked+" id="+(l.getEntity(mob.getId())!=null)+" nearby="+Launcher.Scan.nearby(l,p,256).length+" owner="+w.owner);
        h.assertTrue(w.ammo==8 && w.blocked && !w.aiming,"blocked port");
        for(int z=-3;z<=9;z++)for(int y=0;y<4;y++)l.removeBlock(p.offset(4,y,z),false);
        for(int dz=-2;dz<=2;dz++)for(int dx=-2;dx<=4;dx++)l.removeBlock(p.offset(dx,3,dz),false);
        l.setBlockAndUpdate(goal.east(),Blocks.CHEST.defaultBlockState());
        var box=(net.minecraft.world.level.block.entity.ChestBlockEntity)l.getBlockEntity(goal.east());
        box.setItem(0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,3));
        w.owner=player.getUUID();
        var first=new Mirror(1,player.getInventory(),w);
        var second=new Mirror(2,h.makeMockSurvivalPlayer().getInventory(),w);
        var menu=first.server;
        player.setPos(Vec3.atCenterOf(p.west()));
        h.assertTrue(menu.clickMenuButton(player,1)&&menu.get(4)==1,"menu");
        w.owner=UUID.randomUUID();h.assertTrue(!menu.clickMenuButton(player,0),"access");
        w.owner=player.getUUID();
        w.idle=0;
        List<Integer> shots=new ArrayList<>();
        int[] last={8};
        watch=()->{
            int tick=(int)h.getTick();
            h.assertTrue(first.matches() && second.matches(),"two menu streams tick="+tick);
            if(w.ammo!=last[0]){
                if(w.ammo<last[0])shots.add(tick);
                last[0]=w.ammo;
                if(w.ammo==3){
                    h.assertTrue(mob.getHealth()==200 && !w.direct,"200 damage x4 via arc");
                    mob.setHealth(1000);
                }
                if(w.ammo==0){
                    h.assertTrue(w.reload==160,"reload start");w.enabled=false;
                    var restored=new Launcher(p,w.getBlockState());restored.load(w.saveWithoutMetadata());
                    h.assertTrue(restored.reload==160&&restored.mode==1&&restored.owner.equals(w.owner),"NBT");
                }
                if(w.ammo==8){
                    System.out.println("RIM162D cycle "+shots+" full="+tick+" mob="+mob.getHealth()+" pet="+dog.getHealth());
                    h.assertTrue(shots.size()==8&&tick-shots.get(7)==160,"reload");
                    for(int i=1;i<8;i++)h.assertTrue(shots.get(i)-shots.get(i-1)==20,"interval");
                    h.assertTrue(mob.getHealth()==200 && dog.getHealth()==hp,"damage & allies");
                    h.assertTrue(l.getBlockEntity(goal.east())==box&&box.getItem(0).getCount()==3,"chest");
                    for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++){
                        h.assertTrue(l.getBlockState(goal.offset(x,-1,z)).is(Blocks.STONE),"terrain");
                        h.assertTrue(!l.getBlockState(goal.offset(x,0,z)).is(Blocks.FIRE),"fire");
                    }
                    h.assertTrue(l.getEntitiesOfClass(Missile.class,new AABB(p).inflate(30)).isEmpty(),"cleanup");
                    watch=null;stress(h,l,p,mob);
                }
            }
        };
        });
    }
    static void stress(GameTestHelper h,ServerLevel l,BlockPos p,Mob mob){
        List<Launcher> bank=new ArrayList<>();
        for(int x=0;x<4;x++)for(int z=2;z<8;z++)bank.add(place(l,p.offset(x,0,z)));
        long start=System.nanoTime();
        for(Launcher w:bank){w.idle=0;Launcher.run(l,w.getBlockPos(),w.getBlockState(),w);}
        System.out.println("RIM162D 24 stations initial scan ms="+(System.nanoTime()-start)/1e6);
        h.assertTrue(bank.stream().allMatch(w->w.aiming),"24 launches, fired="+bank.stream().filter(w->w.aiming).count()+" blocked="+bank.stream().filter(w->w.blocked).count()+" pos="+mob.position()+" exposed="+Rules.exposed(l,mob));
        at(h.getTick()+14,()->{
            h.assertTrue(bank.stream().allMatch(w->w.ammo==7),"all 24 fired");
            for(Launcher w:bank)w.enabled=false;
        });
        at(h.getTick()+50,()->{
            h.assertTrue(l.getEntitiesOfClass(Missile.class,new AABB(p).inflate(32)).isEmpty(),"stress cleanup");
            l.removeBlock(p.above(),false);
            h.assertTrue(l.getBlockState(p).isAir(),"two-part removal");
            indoor(h,l,p);
        });
    }
    static void indoor(GameTestHelper h,ServerLevel l,BlockPos p){
        for(var e:l.getEntitiesOfClass(Mob.class,new AABB(p).inflate(256)))e.discard();
        for(int z=-3;z<=9;z++)for(int y=0;y<3;y++)l.removeBlock(p.offset(7,y,z),false);
        var player=h.makeMockPlayer();
        player.setPos(Vec3.atCenterOf(p.west(2)));
        var hand=net.minecraft.world.InteractionHand.MAIN_HAND;
        player.setItemInHand(hand,new net.minecraft.world.item.ItemStack(RIM162D.KIT.get()));
        var hit=new BlockHitResult(Vec3.atBottomCenterOf(p),net.minecraft.core.Direction.UP,p.below(),false);
        var use=new net.minecraft.world.item.context.UseOnContext(player,hand,hit);
        h.assertTrue(RIM162D.KIT.get().useOn(use).consumesAction(),"place via item");
        var w=(Launcher)l.getBlockEntity(p);
        h.assertTrue(w.owner.equals(player.getUUID()) && w.enabled && w.mode==0,"owner & defaults");
        for(int x=-2;x<=18;x++)for(int z=-2;z<=1;z++)l.setBlockAndUpdate(p.offset(x,4,z),Blocks.STONE.defaultBlockState());
        // Keep entities from distant newly loaded chunks out of this isolated test chamber.
        for(int x=-3;x<=19;x++)for(int z=-4;z<=2;z++)
            l.setBlockAndUpdate(p.offset(x,-1,z),Blocks.STONE.defaultBlockState());

        var enemy=h.spawn(EntityType.HUSK,19,260,8);enemy.setNoAi(true);
        h.assertTrue(!Rules.exposed(l,enemy)&&Rules.covered(l,p),"old sky filter rejects indoor mob");
        long t=h.getTick();
        at(t+36,()->{
            h.assertTrue(!enemy.isAlive()&&w.ammo==7,"automatic indoor hostile ammo="+w.ammo+" state="+w.status());
            var custom=Fixture.TYPE.create(l);
            custom.setPos(Vec3.atBottomCenterOf(p.east(13)));
            l.addFreshEntity(custom);
            h.assertTrue(!Rules.eligible(l,custom,w.owner,w.name,1)&&Rules.eligible(l,custom,w.owner,w.name,0),"custom filter");
            at(t+72,()->{
                h.assertTrue(!custom.isAlive()&&w.ammo==6,"automatic indoor modded non-Mob");
                System.out.println("RIM162D indoor placed=true hostile=true moddedLiving=true ammo="+w.ammo+" tilt="+w.tilt);
                h.assertTrue(w.direct && w.tilt<0,"low pitch and direct priority");
                for(int x=-2;x<=18;x++)for(int z=-2;z<=1;z++)l.removeBlock(p.offset(x,4,z),false);
                var high=EntityType.HUSK.create(l);
                high.setNoAi(true);high.setNoGravity(true);high.setPersistenceRequired();
                high.setPos(Vec3.atCenterOf(p.above(24)));
                l.addFreshEntity(high);
                at(t+108,()->{
                    h.assertTrue(!high.isAlive() && w.direct && w.tilt>83,"overhead "+w.tilt);
                    System.out.println("RIM162D overhead tilt="+w.tilt+" ammo="+w.ammo);
                    w.enabled=false;
                    distanceTest(h,l,p,w);
                });
            });
        });
    }
    static void distanceTest(GameTestHelper h,ServerLevel l,BlockPos p,Launcher w){
        long t=h.getTick();
        for(int k=0;k<=13;k++){
            var probe=p.east(k*16);
            if(!l.isPositionEntityTicking(probe)||!l.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(probe))){
                at(t+5,()->distanceTest(h,l,p,w));
                return;
            }
        }
        for(var m:l.getEntitiesOfClass(Mob.class,new AABB(p).inflate(256)))m.discard();
        w.enabled=true;
        var distant=EntityType.HUSK.create(l);
        distant.setNoAi(true);distant.setNoGravity(true);distant.setPersistenceRequired();
        distant.setPos(Vec3.atCenterOf(p.east(208).above(4)));
        h.assertTrue(l.hasChunkAt(distant.blockPosition()),"test needs loaded chunk");
        h.assertTrue(l.addFreshEntity(distant),"spawn distant");
        at(t+14,()->System.out.println("RIM162D check range="+Settings.range.get()+" pos="+p+" goal="+distant.position()+" id="+(l.getEntity(distant.getId())!=null)+" reachable="+Rules.reachable(l,p,false,distant)+" state="+w.status()+" ammo="+w.ammo+" alive="+distant.isAlive()));
        at(t+29,()->w.enabled=false);
        at(t+70,()->{
            h.assertTrue(!distant.isAlive() && w.direct && w.ammo==4,"208 blocks ammo="+w.ammo+" state="+w.status());
            System.out.println("RIM162D direct 208 blocks hit=true ammo="+w.ammo+" tilt="+w.tilt);
            for(int k=0;k<=14;k++)l.setChunkForced((p.getX()>>4)+k,p.getZ()>>4,false);
            h.succeed();
        });
    }
}
