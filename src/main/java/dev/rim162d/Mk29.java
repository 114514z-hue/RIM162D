package dev.rim162d;

import static dev.rim162d.Mesh.*;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class Mk29 implements BlockEntityRenderer<Launcher> {
    // Local Z is the long axis of the boxes. The pedestal, yoke and pods have different pivots.
    static final double P=Launcher.PIVOT,F=Launcher.FRONT,B=Launcher.BACK;
    static final int[] SIGNS={-1,1};
    static final Model FULL=new Model(2),MID=new Model(1),FAR=new Model(0);
    static final class Model {
        final Mesh base=new Mesh(),stand=new Mesh(),pods=new Mesh(),front=new Mesh(),rear=new Mesh(),round=new Mesh();
        final int level;
        Model(int quality){
            level=quality;
            if(level<2){simplified();return;}
            int n=16;
            base.drum(STEEL,n,0,.069,1.02,1.02).drum(METAL,n,.07,.161,1,.959)
                .drum(EDGE,n,.163,.217,.774,.774).drum(BLACK,n,.218,.25,.73,.73)
                .drum(PAINT,n,.251,.32,.735,.705);
            if(level>0){
                for(int i=0;i<12;i++){
                    Vec3 a=ring(.881,.161,i*Math.PI/6);
                    base.rod(STEEL,6,a,a.add(0,.041,0),.028);
                }
                for(int i=0;i<8;i++){
                    Vec3 a=ring(.73,.21,i*Math.PI/4);
                    base.rod(CAP,6,a,a.add(0,.032,0),.023);
                }
            }
            stand.drum(PAINT,n,.32,.47,.655,.52).drum(METAL,n,.47,1.18,.514,.392)
                .drum(EDGE,n,1.18,1.24,.385,.385).block(PAINT,0,1.59,0,.495,1.08,.665)
                .rod(EDGE,n,v(-.32,P,0),v(.32,P,0),.405)
                .rod(METAL,n,v(-.36,P,0),v(.36,P,0),.359);
            stand.mat(1).block(PAINT,0,.884,-.428,.58,.67,.31).mat(0)
                .block(STEEL,0,.884,-.601,.523,.595,.051)
                .mat(2).block(CAP,0,.884,-.637,.50,.575,.036).mat(0);
            if(level>0){
                stand.block(PAINT,0,1.49,.38,.424,.55,.207)
                    .mat(4).block(CREAM,0,1.52,.49,.31,.205,.019).mat(0);
                for(int s:SIGNS){
                    stand.rod(STEEL,8,v(.13*s,.45,.484),v(.13*s,1.207,.325),.038)
                         .rod(METAL,8,v(.13*s,.68,.449),v(.13*s,1.246,.34),.023)
                         .block(METAL,.212*s,1.47,.18,.064,.83,.356);
                    Vec3 a=v(.16*s,1.105,-.45);
                    for(int j=0;j<6;j++){
                        double t=j/5.;
                        Vec3 b=v(.16*s,1.11+.84*t,-.445-.223*Math.sin(Math.PI*t));
                        stand.rod(STEEL,6,a,b,.026);a=b;
                    }
                }
            }
            pods.rod(PAINT,n,v(-.42,0,0),v(.42,0,0),.353);
            pods.block(METAL,0,.29,0,.59,.17,.9).mat(1).block(PAINT,0,.406,0,.451,.12,.752).mat(0);
            for(int s:SIGNS)pod(s);
            for(int i=0;i<8;i++)mouth(Launcher.dx(i),Launcher.dy(i),i);
            // A single faceted weather cover per opening. Each pivots about its outer rim.
            door(front,true);door(rear,false);
            round.tube(CREAM,n,v(0,0,-.355),v(0,0,-.21),.074,.067,false)
                 .tube(CREAM,n,v(0,0,-.21),v(0,0,-.083),.067,.039,false)
                 .tube(CREAM,n,v(0,0,-.083),v(0,0,0),.039,.0025,false);
        }
        // Keep the same pivots and door poses when small hardware becomes sub-pixel.
        private void simplified(){
            int n=level==1?12:8;
            base.drum(METAL,n,0,.16,1,.967).drum(STEEL,n,.16,.25,.75,.75);
            stand.drum(PAINT,n,.25,1.28,.598,.36).block(PAINT,0,1.61,0,.493,1,.633);
            if(level==1){
                for(int i=0;i<10;i++){
                    Vec3 b=ring(.875,.16,i*Math.PI/5);
                    base.block(STEEL,b.x,b.y,b.z,.064,.05,.064);
                }
                stand.block(METAL,0,1.2,0,.79,.065,.79);
                for(int side:SIGNS){
                    double x=side*1.636;
                    for(double z:new double[]{-1.285,.81})pods.block(CAP,x,.19,z,.062,.13,.32);
                    pods.mat(4).block(CREAM,x,-.295,-1.17,.04,.18,.205).mat(0);
                }
            }
            if(level==1)stand.mat(2).block(CAP,0,.884,-.436,.49,.574,.29).mat(0);
            pods.block(EDGE,0,0,0,.62,.67,.75);
            for(int sign:SIGNS){
                double x=.94*sign;
                pods.mat(1).block(PAINT,x,0,.055,1.342,1.302,3.307).mat(0);
                for(double z:new double[]{F-.049,B+.049}){
                    pods.block(METAL,x,0,z,1.384,1.372,.1);
                    pods.block(STEEL,x,0,z+(z>0?.052:-.052),1.25,1.25,.012);
                }
                if(level>0){
                    pods.mat(3).block(CREAM,sign*1.62,-.276,.62,.023,.197,.409).mat(0);
                    for(int k:SIGNS)pods.block(CAP,x,k*.659,.04,1.358,.04,3.18);
                }
            }
            for(int i=0;i<8;i++){
                double x=Launcher.dx(i),y=Launcher.dy(i);
                for(int sign:SIGNS){
                    double z=sign>0?F+.017:B-.017;
                    pods.face(BORE,v(x-.26,y-.26,z),v(x+.26,y-.26,z),v(x+.26,y+.26,z),v(x-.26,y+.26,z));
                }
            }
            for(Mesh lid:new Mesh[]{front,rear}){
                if(level==1){
                    lid.block(METAL,0,-.292,.011,.59,.592,.027);
                    lid.block(EDGE,0,-.045,.065,.266,.048,.045);
                }
                Vec3 tip=v(0,-.292,.165);
                Vec3[] p={v(-.287,-.578,.026),v(.287,-.578,.026),v(.287,-.006,.026),v(-.287,-.006,.026)};
                for(int i=0;i<4;i++)lid.face(i==0?METAL:PAINT,p[i],p[(i+1)%4],tip,tip);
            }
            round.tube(CREAM,6,v(0,0,-.19),v(0,0,0),.075,.002,false);
        }
        private void pod(int side){
            double x=side*.94;
            pods.block(METAL,x,0,.023,1.322,1.32,3.18)
                .mat(1).block(PAINT,x,0,.03,1.334,1.27,3.12).mat(0);
            for(int s:SIGNS){
                pods.block(CAP,x,.643*s,.03,1.34,.069,3.21);
                pods.block(EDGE,x+.64*s,0,.03,.041,1.373,3.25);
                pods.block(PAINT,x+.64*s,.688,.03,.075,.037,3.174);
            }
            for(double z:new double[]{B+.055,F-.098}){
                pods.block(EDGE,x,0,z,1.366,1.371,.103)
                    .block(PAINT,x,0,z-.005,1.392,1.399,.064);
            }
            if(level<1)return;
            // Long side panels, raised lips and latch hardware.
            pods.mat(1).block(PAINT,side*1.615,0,.025,.04,1.232,3.025).mat(0);
            for(int s:SIGNS){
                pods.block(CAP,side*1.644,.583*s,.03,.036,.036,3.015);
                pods.block(METAL,x+.493*s,.695,.03,.071,.043,3.039);
                for(double z:new double[]{-1.353,1.385}){
                    pods.block(METAL,side*1.659,.485*s,z,.064,.13,.123)
                        .block(CAP,side*1.701,.485*s,z,.043,.059,.157);
                }
            }
            for(double z:new double[]{-.74,.62}){
                pods.block(METAL,side*1.651,.018,z,.048,.108,.3)
                    .block(CAP,side*1.682,.038,z,.023,.059,.237);
                pods.mat(2).block(CAP,x,.693,z,.71,.035,.733).mat(0);
            }
            pods.mat(3).block(CREAM,side*1.642,-.276,.62,.012,.197,.409)
                .mat(4).block(CREAM,side*1.642,-.294,-1.17,.013,.18,.204).mat(0);
            if(level==1)return;
            // Stiffeners, lifting handles, hinge barrels and cable raceways.
            for(int s:SIGNS){
                for(int j=0;j<6;j++){
                    double z=-1.392+j*.562;
                    pods.block(EDGE,side*1.668,.586*s,z,.016,.025,.025);
                }
                for(double z:new double[]{-1.12,1.14}){
                    double xx=x+s*.465;
                    pods.rod(METAL,8,v(xx,.699,z-.072),v(xx,.777,z-.072),.019)
                        .rod(METAL,8,v(xx,.699,z+.072),v(xx,.777,z+.072),.019)
                        .rod(CAP,8,v(xx,.777,z-.072),v(xx,.777,z+.072),.019);
                }
            }
            for(double z:new double[]{-1.28,-.32,.31,1.28}){
                pods.block(PAINT,side*1.65,-.548,z,.07,.105,.125)
                    .rod(STEEL,6,v(side*1.688,-.548,z-.076),v(side*1.688,-.548,z+.076),.021);
            }
            pods.rod(EDGE,8,v(side*.261,.435,-1.4),v(side*.261,.435,1.42),.039);
            for(int k=-1;k<2;k++)pods.block(METAL,side*.25,.435,k*1.24,.099,.095,.056);
        }
        private void mouth(double x,double y,int index){
            for(int s:SIGNS){
                double z=s>0?F:B;
                pods.block(BLACK,x,y,z-.059*s,.612,.612,.106);
                if(level>0){
                    int n=12;
                    // One dark recess instead of four hidden end caps per bore.
                    double frontZ=z+.027*s;
                    pods.face(BORE,v(x-.265,y-.265,frontZ),v(x+.265,y-.265,frontZ),
                            v(x+.265,y+.265,frontZ),v(x-.265,y+.265,frontZ));
                    for(int a:SIGNS){
                        pods.block(CAP,x+a*.303,y,z,.027,.626,.104);
                        pods.block(CAP,x,y+a*.303,z,.62,.027,.104);
                    }
                    if(level==2)for(int a:SIGNS)for(int b:SIGNS)
                        pods.block(EDGE,x+a*.268,y+b*.268,z+.027*s,.031,.031,.03);
                }
            }
        }
        private void door(Mesh lid,boolean bow){
            lid.block(METAL,0,-.292,.017,.566,.568,.047)
               .block(PAINT,0,-.292,.049,.543,.541,.04);
            Vec3 tip=v(0,-.292,bow?.124:.165);
            Vec3[] p={v(-.263,-.555,.069),v(.263,-.555,.069),v(.263,-.029,.069),v(-.263,-.029,.069)};
            for(int i=0;i<4;i++)lid.face(i==2?CAP:i==0?METAL:PAINT,p[i],p[(i+1)%4],tip,tip);
            if(level>0){
                for(int s:SIGNS){
                    lid.block(EDGE,s*.173,-.032,.061,.104,.089,.075);
                    lid.block(METAL,s*.173,0,.064,.132,.057,.057);
                }
                lid.block(STEEL,0,-.551,.063,.103,.049,.043);
            }
        }
    }
    public int getViewDistance(){return 144;}
    static float ease(double x){x=Mth.clamp(x,0,1);return (float)(x*x*(3-2*x));}
    public void render(Launcher w,float pt,PoseStack p,MultiBufferSource source,int light,int overlay){
        double d=w.getBlockPos().distToCenterSqr(Effects.camera());
        if(w.aiming&&w.heard!=w.aimTime&&d<32*32){
            w.heard=w.aimTime;
            if(w.getLevel().getGameTime()-w.aimTime<3 && (Math.abs(w.oldYaw-w.yaw)>3||Math.abs(w.oldTilt-w.tilt)>3))
                Effects.cue((net.minecraft.client.multiplayer.ClientLevel)w.getLevel(),2,Vec3.atCenterOf(w.getBlockPos().above()),Effects.DRIVE,.36f);
        }
        var top=w.getBlockPos().above(2);
        if(w.getLevel().hasChunkAt(top)) light=LevelRenderer.getLightColor(w.getLevel(),top);
        draw(w,w.getLevel().getGameTime()+ (double)pt,d<6*6?FULL:d<36*36?MID:FAR,p,source,light);
    }
    static void draw(Launcher w,double now,Model m,PoseStack p,MultiBufferSource source,int light){
        float yaw=218,tilt=12;
        double sinceAim=0,age=0;
        if(w!=null){
            sinceAim=now-w.aimTime;age=now-w.shot;
            float k=ease(sinceAim/(Launcher.SLEW-2));
            yaw=w.oldYaw+Mth.wrapDegrees(w.yaw-w.oldYaw)*k;
            tilt=Mth.lerp(k,w.oldTilt,w.tilt);
        }
        VertexConsumer b=source.getBuffer(Mesh.TYPE);
        p.pushPose();p.translate(.5,0,.5);
        m.base.draw(p,b,light);
        p.mulPose(Axis.YP.rotationDegrees(yaw));
        m.stand.draw(p,b,light);
        p.translate(0,P,0);p.mulPose(Axis.XP.rotationDegrees(-tilt));
        m.pods.draw(p,b,light);
        for(int i=0;i<8;i++){
            boolean spent=w!=null && i<8-w.ammo;
            boolean firing=w!=null&&w.aiming&&i==8-w.ammo;
            float open=spent?1:firing?ease((sinceAim-5)/4):0;
            float release=spent?(w.cell==i?ease((age+.2)/5.5):1):0;
            boolean reloading=w!=null&&w.ammo==0&&age>=144;
            if(spent&&!reloading&&(i!=w.cell||age>6))continue;
            if(reloading)open=release=1-ease((age-144)/14);
            p.pushPose();p.translate(Launcher.dx(i),Launcher.dy(i),0);
            if(i>=4)p.mulPose(Axis.ZP.rotationDegrees(180));
            if(firing&&open>0){
                p.pushPose();p.translate(0,0,F+.10);m.round.draw(p,b,light);p.popPose();
            }
            if(!spent && !firing){
                p.pushPose();p.translate(0,.295,F+.037);m.front.draw(p,b,light);p.popPose();
                p.translate(0,.295,B-.037);p.mulPose(Axis.YP.rotationDegrees(180));m.rear.draw(p,b,light);
                p.popPose();continue;
            }
            p.pushPose();p.translate(0,.295,F+.037);p.mulPose(Axis.XP.rotationDegrees(-111*open));
            if(spent&&!reloading){
                float peel=w.cell==i?ease(age/5):1;
                p.translate(0,-.93*peel,.23*peel);
                p.mulPose(Axis.ZP.rotationDegrees(peel*125));
                if(peel<1)p.scale(1-peel,1-peel,1-peel);
            }
            if(reloading)p.scale(1-open+.0001f,1-open+.0001f,1-open+.0001f);
            if(!spent||reloading||w.cell==i&&age<5)m.front.draw(p,b,light);p.popPose();
            p.translate(0,.295,B-.037);p.mulPose(Axis.YP.rotationDegrees(180));
            if(!reloading){
                p.translate(.59*release,.15*release,1.94*release);
                p.mulPose(Axis.XP.rotationDegrees(-268*release));
                p.mulPose(Axis.ZP.rotationDegrees(151*release));
            }
            float size=Math.max(.001f,1-(reloading?release:ease((release-.54)/.46)));
            p.scale(size,size,size);
            if(release<1)m.rear.draw(p,b,light);p.popPose();
        }
        p.popPose();
    }
}
