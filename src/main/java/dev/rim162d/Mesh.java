package dev.rim162d;

import java.util.ArrayList;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;

// Retained local geometry. All material tiles share one 512px atlas and render type.
final class Mesh {
    static final RenderType TYPE=RenderType.entityCutoutNoCull(RIM162D.id("textures/entity/paint.png"));
    static final int PAINT=0xd4d8dc, CAP=0xe0e1df, METAL=0x9fa9b3, EDGE=0x78818b, STEEL=0x54616e,
            BLACK=0x202933, BORE=0x101419, CREAM=0xfffdf7, AMBER=0xeab523, RED=0x803427;
    record V(float x,float y,float z,int c,float nx,float ny,float nz,float u,float v){}
    private final ArrayList<V> vertices=new ArrayList<>();
    int tile;
    Mesh mat(int n){tile=n;return this;}
    static Vec3 v(double x,double y,double z){return new Vec3(x,y,z);}
    void draw(PoseStack p,VertexConsumer buf,int light){
        var m=p.last();
        var pose=m.pose();var normal=m.normal();
        for(int i=0,n=vertices.size();i<n;i++){
            V a=vertices.get(i);int c=a.c;
            float x=a.x,y=a.y,z=a.z,h=a.nx,j=a.ny,k=a.nz;
            buf.vertex(pose.m00()*x+pose.m10()*y+pose.m20()*z+pose.m30(),
                    pose.m01()*x+pose.m11()*y+pose.m21()*z+pose.m31(),
                    pose.m02()*x+pose.m12()*y+pose.m22()*z+pose.m32(),
                    (c>>16&255)/255f,(c>>8&255)/255f,(c&255)/255f,1f,a.u,a.v,
                    OverlayTexture.NO_OVERLAY,(c&0x1000000)!=0?LightTexture.FULL_BRIGHT:light,
                    normal.m00()*h+normal.m10()*j+normal.m20()*k,
                    normal.m01()*h+normal.m11()*j+normal.m21()*k,
                    normal.m02()*h+normal.m12()*j+normal.m22()*k);
        }
    }
    Mesh face(int c,Vec3 a,Vec3 b,Vec3 d,Vec3 e){
        Vec3 n=b.subtract(a).cross(d.subtract(a)).normalize();
        int i=0;
        for(Vec3 x:new Vec3[]{a,b,d,e}){
            float u=((tile%4)*128+((i==1||i==2)?126:2))/512f;
            float w=((tile/4)*128+(i<2?126:2))/512f;
            vertices.add(new V((float)x.x,(float)x.y,(float)x.z,c,(float)n.x,(float)n.y,(float)n.z,u,w));i++;
        }
        return this;
    }
    Mesh box(int c,double x,double y,double z,double X,double Y,double Z){
        Vec3 a=v(x,y,z),b=v(X,y,z),d=v(x,y,Z),e=v(X,y,Z);
        Vec3 A=v(x,Y,z),B=v(X,Y,z),D=v(x,Y,Z),E=v(X,Y,Z);
        return face(c,a,b,e,d).face(c,A,D,E,B).face(c,b,a,A,B).face(c,d,e,E,D).face(c,a,d,D,A).face(c,e,b,B,E);
    }
    Mesh block(int c,double x,double y,double z,double w,double h,double length){
        return box(c,x-w/2,y-h/2,z-length/2,x+w/2,y+h/2,z+length/2);
    }
    // Tapered cylinders in any local direction including chamfers and end caps.
    Mesh tube(int c,int count,Vec3 a,Vec3 b,double r,double R,boolean cap){
        Vec3 dir=b.subtract(a).normalize();
        Vec3 right=dir.cross(Math.abs(dir.y)>.95?v(1,0,0):v(0,1,0)).normalize();
        Vec3 up=dir.cross(right);
        Vec3 prev=right;
        for(int i=1;i<=count;i++){
            double t=i*Math.PI*2/count;
            Vec3 next=right.scale(Math.cos(t)).add(up.scale(Math.sin(t)));
            Vec3 x=a.add(prev.scale(r)),y=a.add(next.scale(r)),X=b.add(prev.scale(R)),Y=b.add(next.scale(R));
            face(c,x,y,Y,X);
            if(cap){face(c,a,y,x,a);face(c,b,X,Y,b);}
            prev=next;
        }
        return this;
    }
    Mesh rod(int c,int n,Vec3 a,Vec3 b,double r){return tube(c,n,a,b,r,r,true);}
    Mesh drum(int c,int n,double lo,double hi,double r,double R){
        return tube(c,n,v(0,lo,0),v(0,hi,0),r,R,true);
    }
    static Vec3 ring(double r,double y,double t){return v(r*Math.cos(t),y,r*Math.sin(t));}
    Mesh band(int c,int n,double y,double Y,double r,double R){
        for(int i=0;i<n;i++){
            double a=2*Math.PI*i/n,b=2*Math.PI*(i+1)/n;
            face(c,ring(r,y,a),ring(R,Y,a),ring(R,Y,b),ring(r,y,b));
        }
        return this;
    }
    // Solid swept surfaces, including leading edge, foot and trailing edge.
    void fin(double t,double lo,double hi,double l,double h,double r,double R,double thickness,int c){
        Vec3 s=ring(thickness,0,t+Math.PI*.5);
        Vec3[] q={ring(r,lo,t),ring(R,l,t),ring(R,h,t),ring(r,hi,t)};
        face(c,q[0].add(s),q[1].add(s),q[2].add(s),q[3].add(s));
        face(c,q[3].subtract(s),q[2].subtract(s),q[1].subtract(s),q[0].subtract(s));
        for(int i=0;i<4;i++){
            Vec3 a=q[i],b=q[(i+1)%4];
            face(METAL,a.subtract(s),b.subtract(s),b.add(s),a.add(s));
        }
    }
    static Mesh missile(boolean close){
        Mesh m=new Mesh();int n=close?20:8;
        // Four long low-profile strakes, swept tail planes and a narrower ivory forebody.
        int hull=0xe1e6e9,nose=0xfff7e3,trim=0x516375;
        m.band(BLACK,n,-1.508,-1.48,.072,.086).band(STEEL,n,-1.48,-1.446,.086,.119)
         .band(METAL,n,-1.446,-1.395,.119,.119).band(hull,n,-1.395,-.98,.119,.119)
         .band(0x803f27,n,-.98,-.92,.119,.119).band(hull,n,-.92,.33,.119,.119)
         .band(METAL,n,.33,.353,.119,.119).band(hull,n,.353,.55,.119,.119)
         .band(PAINT,n,.55,.73,.119,.089).band(CREAM,n,.73,.79,.089,.089)
         .band(AMBER,n,.79,.85,.089,.089).band(CREAM,n,.85,1.065,.089,.089)
         .band(trim,n,1.065,1.092,.089,.089).band(nose,n,1.092,1.23,.089,.084)
         .band(nose,n,1.23,1.37,.084,.067).band(nose,n,1.37,1.487,.067,.033)
         .band(nose,n,1.487,1.54,.033,.001);
        if(close){
            m.band(STEEL,n,-1.504,-1.402,.071,.04).band(BLACK,n,-1.402,-1.397,.04,.001);
            for(double y:new double[]{-1.3,-1.27,-.57,.22,.46})
                m.band(METAL,n,y,y+.012,.120,.120);
        }
        for(int i=0;i<4;i++){
            double t=(i+.5)*Math.PI*.5;
            m.fin(t,-1.15,.65,-1.12,.31,.11,.171,.004,0xfafbf8);
            m.fin(t,-1.468,-1.145,-1.53,-1.376,.107,.265,.0055,0xb6c3cb);
            if(close){
                m.fin(t,-1.12,.31,-1.112,.29,.169,.175,.0035,trim);
                m.fin(t,-1.53,-1.376,-1.527,-1.386,.262,.271,.004,STEEL);
                m.rod(METAL,5,ring(.119,-1.136,t+.24),ring(.119,.33,t+.24),.006);
                m.mat(6).face(CREAM,ring(.121,-.81,t+.40),ring(.121,-.54,t+.40),
                        ring(.121,-.54,t+1.03),ring(.121,-.81,t+1.03)).mat(0);
                for(int j=0;j<5;j++){
                    double a=t+.16+j*.307;
                    m.face(STEEL,ring(.12,.48,a),ring(.12,.495,a),ring(.12,.495,a+.072),ring(.12,.48,a+.072));
                }
            }
        }
        // Bake the revised silhouette once for both LODs. Keep the exhaust anchor fixed.
        for(int i=0;i<m.vertices.size();i++){
            V a=m.vertices.get(i);
            float stretch=a.y>.65f?1.25f:1f;
            float y=.65f+(a.y-.65f)*stretch;
            float xN=a.nx/.84f,yN=a.ny/stretch,zN=a.nz/.84f;
            float norm=(float)Math.sqrt(xN*xN+yN*yN+zN*zN);
            if(norm==0)norm=1;
            m.vertices.set(i,new V(a.x*.84f,y,a.z*.84f,a.c,xN/norm,yN/norm,zN/norm,a.u,a.v));
        }
        return m;
    }
}
