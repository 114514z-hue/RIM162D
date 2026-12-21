package dev.rim162d;

import net.minecraft.client.*;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.*;
import net.minecraft.world.level.levelgen.flat.*;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="rim162d",value=Dist.CLIENT)
public class Tour {
    static int ticks=-1,wait,seen;
    static boolean started;
    static final boolean record=new java.io.File("capture.qa").isFile();
    static int frame=-1;
    @SubscribeEvent public static void render(TickEvent.RenderTickEvent e){
        if(!record||e.phase!=TickEvent.Phase.END||ticks<90||ticks>323)return;
        int time=ticks*2+(e.renderTickTime>.5f?1:0);
        if(time<=frame)return;
        frame=time;
        var mc=Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory,"frame-"+time+".png",mc.getMainRenderTarget(),s->{});
    }
    static final BlockPos POS=new BlockPos(8,82,8);
    static void grab(Minecraft mc,String name){
        Screenshot.grab(mc.gameDirectory,name+".png",mc.getMainRenderTarget(),s->System.out.println("RIM162D preview "+s.getString()));
    }
    @SubscribeEvent public static void sound(PlaySoundEvent e){
        if(e.getSound()!=null && e.getSound().getLocation().getNamespace().equals("rim162d"))
            System.out.println("RIM162D audio "+e.getSound().getLocation()+" tick="+ticks+" xyz="+e.getSound().getX()+","+e.getSound().getY()+","+e.getSound().getZ());
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.END)return;
        Minecraft mc=Minecraft.getInstance();
        if(!started && mc.screen instanceof TitleScreen && mc.getOverlay()==null && ++wait>35){
            started=true;
            mc.options.pauseOnLostFocus=false;mc.options.renderDistance().set(8);mc.options.hideGui=true;
            var settings=new LevelSettings("RIM162D QA",GameType.CREATIVE,false,Difficulty.NORMAL,true,new GameRules(),WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel("RIM162D-"+System.currentTimeMillis(),settings,new WorldOptions(162,false,false),
                    r->{
                        var ocean=new FlatLevelGeneratorSettings(java.util.Optional.empty(),r.registryOrThrow(Registries.BIOME)
                            .getHolderOrThrow(net.minecraft.world.level.biome.Biomes.OCEAN),java.util.List.of());
                        ocean.getLayersInfo().add(new FlatLayerInfo(138,Blocks.SANDSTONE));
                        ocean.getLayersInfo().add(new FlatLayerInfo(4,Blocks.WATER));
                        ocean.updateLayers();
                        return r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value()
                            .createWorldDimensions().replaceOverworldGenerator(r,new FlatLevelSource(ocean));
                    });
            return;
        }
        var server=mc.getSingleplayerServer();
        if(server==null||mc.player==null||mc.level==null||!started)return;
        int t=++ticks;
        if(new java.io.File("detail.qa").isFile()){
            if(t==22){mc.options.hideGui=false;mc.setScreen(new Detail());}
            if(t==36)grab(mc,"detail");
            if(t==48)mc.stop();
            return;
        }
        if(t>320&&t<370)mc.getToasts().clear();
        if(t==8)server.execute(()->{
            ServerLevel l=server.overworld();
            var p=server.getPlayerList().getPlayers().get(0);
            l.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false,server);
            l.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false,server);l.setDayTime(3400);

            for(int x=-12;x<55;x++)for(int z=-12;z<=13;z++)
                l.setBlockAndUpdate(POS.offset(x,-1,z),((z==4||z==-4)&&x%5!=0?Blocks.YELLOW_CONCRETE:(x%9==0||z%9==0)?Blocks.GRAY_CONCRETE:Blocks.POLISHED_ANDESITE).defaultBlockState());
            for(int x=-12;x<55;x++)for(int z:new int[]{-12,13}){
                for(int y=-4;y<0;y++)l.setBlockAndUpdate(POS.offset(x,y,z),Blocks.GRAY_CONCRETE.defaultBlockState());
                if(x%6==0)l.setBlockAndUpdate(POS.offset(x,0,z),Blocks.IRON_BARS.defaultBlockState());
            }
            var w=Regression.place(l,POS);w.owner=p.getUUID();w.name=p.getScoreboardName();
            p.getAbilities().flying=true;p.onUpdateAbilities();
            p.connection.teleport(12.25,84.15,3.45,36,20);
        });
        if(t==100)grab(mc,"station");
        if(t==115)server.execute(()->server.getPlayerList().getPlayers().get(0).connection.teleport(12.6,83.3,3.7,40,8));
        if(t==137)grab(mc,"front");
        if(t==145)server.execute(()->{
            ServerLevel l=server.overworld();
            var mob=EntityType.HUSK.create(l);
            mob.setPos(50.5,82,8.5);mob.setNoAi(true);mob.setPersistenceRequired();
            mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);mob.setHealth(1000);l.addFreshEntity(mob);
            l.getServer().getPlayerList().getPlayers().get(0).connection.teleport(13,83,1,14,4);
        });
        if(t>145&&t<390){
            var w=(Launcher)mc.level.getBlockEntity(POS);
            if(w!=null&&w.aiming&&mc.level.getGameTime()-w.aimTime==9&&t<168)grab(mc,"opening");
            for(var e:mc.level.entitiesForRendering())if(e instanceof Missile f){
                if(f.age==2 && seen==0){grab(mc,"depart");seen++;}
                if(f.age==4 && seen==1){grab(mc,"burn");seen++;}
                if(t>198&&t<224&&f.age==5){
                    double d=mc.player.distanceTo(f);
                    System.out.println("RIM162D visibility "+d+" shouldRender="+f.shouldRenderAtSqrDistance(d*d)+" pos="+f.position());
                    grab(mc,"far");seen++;
                }
                if(t>236&&t<250&&f.age==5)grab(mc,"side");
            }
        }
        if(t==167)server.execute(()->server.getPlayerList().getPlayers().get(0).connection.teleport(4.7,83.55,1.6,-37,7));
        if(t==190)server.execute(()->{
            var l=server.overworld();
            for(int y=0;y<4;y++)for(int z=-2;z<=2;z++)l.setBlockAndUpdate(POS.offset(18,y,z),Blocks.STONE_BRICKS.defaultBlockState());
            server.getPlayerList().getPlayers().get(0).connection.teleport(29,84,record?-33:-65,0,0);
        });
        if(t==225)server.execute(()->{for(int y=0;y<4;y++)for(int z=-2;z<=2;z++)server.overworld().removeBlock(POS.offset(18,y,z),false);});
        if(t==229)server.execute(()->server.getPlayerList().getPlayers().get(0).connection.teleport(29,83,-5,0,4));
        if(t==253)server.execute(()->server.getPlayerList().getPlayers().get(0).connection.teleport(44,83,-3,-26,5));
        if(t==240||t==378||t==416||t==441)server.execute(()->{
            for(var m:server.overworld().getEntitiesOfClass(Mob.class,new net.minecraft.world.phys.AABB(POS).inflate(55)))m.setHealth(1000);
        });
        if(t>=285&&t<297&&t%2==0)grab(mc,"impact"+t);
        if(t==300)server.execute(()->server.getPlayerList().getPlayers().get(0).connection.teleport(13.1,83.6,5.5,57,12));
        if(t==329){
            mc.options.hideGui=false;
            server.execute(()->server.getPlayerList().getPlayers().get(0).openMenu((Launcher)server.overworld().getBlockEntity(POS)));
        }
        if(t==350 && mc.screen instanceof Console c){
            grab(mc,"panel");
            System.out.println("RIM162D GUI title="+c.getTitle().getString()+" ammo="+c.getMenu().get(0)+" reload="+c.getMenu().get(1));
            c.filter.onPress();
        }
        if(t==370&&mc.screen instanceof Console c){
            System.out.println("RIM162D menu mode="+c.getMenu().get(4)+" frames="+seen);
            mc.player.closeContainer();
        }
        if(t==380){
            mc.options.hideGui=true;
            server.execute(()->{
                var l=server.overworld();
                var p=server.getPlayerList().getPlayers().get(0);
                p.connection.teleport(23,90,-20,10,11);
                for(var m:l.getEntitiesOfClass(Mob.class,new net.minecraft.world.phys.AABB(POS).inflate(60)))m.discard();
                var test=EntityType.HUSK.create(l);
                test.setPos(50.5,82,8.5);test.setNoAi(true);test.setPersistenceRequired();
                test.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);test.setHealth(1000);l.addFreshEntity(test);
                for(int i=0;i<12;i++){
                    var w=Regression.place(l,POS.offset(5*(i%4),0,5*(i/4)-6));
                    w.idle=2;
                }
            });
        }
        if(t>=390&&t%10==0){
            int count=0;
            for(var e:mc.level.entitiesForRendering())if(e instanceof Missile)count++;
            System.out.println("RIM162D array tick="+t+" active="+count+" FPS="+mc.getFps()+" ms="+server.getAverageTickTime());
            if(t==420)grab(mc,"array");
        }
        if(t==462)server.execute(()->{
            var l=server.overworld();
            for(var mob:l.getEntitiesOfClass(Mob.class,new net.minecraft.world.phys.AABB(POS).inflate(60)))mob.discard();
        });
        if(t==495){mc.options.hideGui=false;mc.setScreen(new Detail());}
        if(t==506)grab(mc,"detail");
        if(t==514)mc.stop();
    }
    // QA turntable. Render the same production mesh at full light, without smoke or flame.
    static final class Detail extends net.minecraft.client.gui.screens.Screen {
        final Mesh body=Mesh.missile(true);
        Detail(){super(net.minecraft.network.chat.Component.literal("RIM162D"));}
        public boolean isPauseScreen(){return false;}
        public void render(net.minecraft.client.gui.GuiGraphics g,int x,int y,float partial){
            g.fillGradient(0,0,width,height,0xff253747,0xff0a1520);
            g.fill(22,27,width-22,28,0xff566a7b);
            g.fill(22,27,74,28,0xff60f3d0);
            g.drawString(font,"RIM162D",22,13,0xffedf4fc,false);
            g.drawString(font,"ESSM   /   2.2.0",width-22-font.width("ESSM   /   2.2.0"),13,0xffb4d4df,false);
            var p=g.pose();
            for(int i=0;i<2;i++){
                p.pushPose();p.translate(width*.475,height*(i==0?.33:.678),180);
                float k=(width-66)/3.35f;
                p.scale(k,-k,k);
                p.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(i==0?-90:-79));
                p.mulPose(com.mojang.math.Axis.XP.rotationDegrees(i==0?0:-27));
                p.mulPose(com.mojang.math.Axis.YP.rotationDegrees(i==0?0:34));
                body.draw(p,g.bufferSource().getBuffer(Mesh.TYPE),net.minecraft.client.renderer.LightTexture.FULL_BRIGHT);
                p.popPose();
            }
            g.flush();
            g.drawString(font,"01   /   PROFILE",22,38,0xff9eafbc,false);
            g.drawString(font,"02   /   AFT",width-22-font.width("02   /   AFT"),height-21,0xff9eafbc,false);
        }
    }
}
