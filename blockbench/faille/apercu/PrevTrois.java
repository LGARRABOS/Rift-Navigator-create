package team.useless.therift.dimension.client;
import com.mojang.blaze3d.vertex.*; import java.awt.image.BufferedImage; import java.lang.reflect.*; import java.util.function.*; import org.joml.*; import net.minecraft.util.Mth;
public class PrevTrois {
    static float[][] im; static int W, H; static final int S = 2;
    static void tri(float[] p, float[] q, float[] r) {
        float ax=p[0]*S,ay=p[1]*S,bx=q[0]*S,by=q[1]*S,cx=r[0]*S,cy=r[1]*S,d=(by-cy)*(ax-cx)+(cx-bx)*(ay-cy); if (java.lang.Math.abs(d)<1e-6) return;
        int w=W*S,h=H*S;
        for (int y=(int)java.lang.Math.max(0,java.lang.Math.min(ay,java.lang.Math.min(by,cy)));y<=java.lang.Math.min(h-1,java.lang.Math.max(ay,java.lang.Math.max(by,cy)));y++)
        for (int x=(int)java.lang.Math.max(0,java.lang.Math.min(ax,java.lang.Math.min(bx,cx)));x<=java.lang.Math.min(w-1,java.lang.Math.max(ax,java.lang.Math.max(bx,cx)));x++) {
            float X=x+.5f,Y=y+.5f,l1=((by-cy)*(X-cx)+(cx-bx)*(Y-cy))/d,l2=((cy-ay)*(X-cx)+(ax-cx)*(Y-cy))/d,l3=1-l1-l2; if (l1<0||l2<0||l3<=0) continue;
            float al=(l1*p[5]+l2*q[5]+l3*r[5])/255; float[] c=im[y*w+x]; for (int k=0;k<3;k++) c[k]=c[k]*(1-al)+(l1*p[2+k]+l2*q[2+k]+l3*r[2+k])*al;
        }
    }
    static float[] pt(float x,float y,int c){return new float[]{x,y,c>>16&255,c>>8&255,c&255,c>>>24};}
    static void quads(Consumer<BufferBuilder> c) {
        BufferBuilder b=new BufferBuilder(new ByteBufferBuilder(1<<22),VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_COLOR); c.accept(b); MeshData m=b.build(); if(m==null)return;
        var bb=m.vertexBuffer().order(java.nio.ByteOrder.nativeOrder());
        for (int i=0;i<m.drawState().vertexCount();i+=4){ float[][] v=new float[4][]; for(int k=0;k<4;k++)v[k]=PrevSix.v(bb,i+k); tri(v[0],v[1],v[2]); tri(v[0],v[2],v[3]); }
    }
    static void rect(float x0,float y0,float x1,float y1,int c0,int c1){ tri(pt(x0,y0,c0),pt(x1,y0,c0),pt(x1,y1,c1)); tri(pt(x0,y0,c0),pt(x1,y1,c1),pt(x0,y1,c1)); }
    static int argb(float a,int rgb){return (int)(Mth.clamp(a,0,1)*255)<<24|rgb;}
    static Object call(String n,Object... a)throws Exception{ for(Method m:RiftPassage.class.getDeclaredMethods()) if(m.getName().equals(n)&&m.getParameterCount()==a.length){m.setAccessible(true);return m.invoke(null,a);} throw new Error(n);}
    static void tunnel(float s,float red)throws Exception{ int R=48,N=96; float w=W,h=H,reach=(float)java.lang.Math.hypot(w,h)/2*1.15f,ox=Mth.sin(s*.7f)*w*.07f,oy=Mth.cos(s*.5f)*h*.05f,tr=s*6; int f=Mth.floor(tr);
        float[] px=new float[2*N+2],py=new float[2*N+2];int[] c=new int[2*N+2]; call("ring",0,f,tr-f,s,red,w/2,h/2,ox,oy,reach,px,py,c,0);
        for(int k=0;k<R;k++){int a=(k&1)*(N+1),b=((k+1)&1)*(N+1);call("ring",k+1,f,tr-f,s,red,w/2,h/2,ox,oy,reach,px,py,c,b);for(int j=0;j<N;j++){tri(pt(px[a+j],py[a+j],c[a+j]),pt(px[b+j],py[b+j],c[b+j]),pt(px[a+j+1],py[a+j+1],c[a+j+1]));tri(pt(px[a+j+1],py[a+j+1],c[a+j+1]),pt(px[b+j],py[b+j],c[b+j]),pt(px[b+j+1],py[b+j+1],c[b+j+1]));}}
        int hole=0xFF000000|(int)call("mix",0x281E5F,0x50060C,red); for(int j=0;j<N;j++)tri(pt(w/2+ox,h/2+oy,hole),pt(px[j],py[j],c[j]),pt(px[j+1],py[j+1],c[j+1])); }
    static void start(int bg){im=new float[W*S*H*S][];for(int i=0;i<im.length;i++)im[i]=new float[]{bg>>16&255,bg>>8&255,bg&255};}
    static BufferedImage out; static void put(int n,int cols){for(int y=0;y<H*S;y++)for(int x=0;x<W*S;x++){float[] c=im[y*W*S+x];out.setRGB(n%cols*W*S+x,n/cols*H*S+y,(int)c[0]<<16|(int)c[1]<<8|(int)c[2]);}}
    static void sheet(int n,int cols){out=new BufferedImage(W*S*cols,H*S*((n+cols-1)/cols),1);} static void save(String f)throws Exception{javax.imageio.ImageIO.write(out,"png",new java.io.File(f));}
    static void eye(float t,float left,float open){ int u=1,cx=W/2,cy=java.lang.Math.max(H/5,(13+6)*u+4); float o=RiftSmooth(t/40)*left;
        rect(0,0,W,H*.75f,argb(.88f*o,0x07030D),argb(.12f*o,0x1A0830)); rect(0,H*.75f,W,H,argb(.12f*o,0x1A0830),argb(.45f*o,0x1A0830));
        float age=java.lang.Math.min(1,t/40)*110*left,sc=.7f*u; try{Method g=RiftVoiceOverlay.class.getDeclaredMethod("glass",BufferBuilder.class,Matrix4f.class,int.class,int.class,float.class,float.class,float.class,float.class);g.setAccessible(true);
        quads(b->{try{((BrokenSky)g.invoke(null,b,new Matrix4f(),cx,cy,sc,age,t,t)).behind();}catch(Exception e){throw new RuntimeException(e);}});
        float born=RiftSmooth((t-13)/27),rev=java.lang.Math.min(1,2.5f*born*left); int half=java.lang.Math.round(27*u*rev);
        if(rev>0&&open>0){ G.x0=cx-half;G.x1=cx+half+u;RiftVoiceOverlay.drawEye(G.make(),cx,cy,u,t,open*born);}
        quads(b->{try{((BrokenSky)g.invoke(null,b,new Matrix4f(),cx,cy,sc,age,t,t)).front();}catch(Exception e){throw new RuntimeException(e);}});}catch(Exception e){throw new RuntimeException(e);}
        for(int i=0;i<2;i++) rect(W/2f-110+i*20,cy+20*u+4+i*15,W/2f+110-i*20,cy+20*u+12+i*15,argb(o*.5f,0xF0C8FF),argb(o*.5f,0xF0C8FF)); }
    static float RiftSmooth(float x){return GazeClient.smooth(x);}
    public static void main(String[] a)throws Exception{ W=427;H=240;
        float[] v={1.85f,2.4f,2.95f,3.2f,3.45f,3.9f,4.3f,6f}; sheet(v.length,3); for(int n=0;n<v.length;n++){start(0);float s=v[n],red=(float)call("smooth",(s-3.1f)/.5f);tunnel(s,red);quads(b->RiftPassage.shatter(b,new Matrix4f(),W,H,s));float fl=s<3.1f?0:1-Mth.clamp((s-3.1f)/.35f,0,1);rect(0,0,W,H,argb(150*fl/255,0xFFE0E8),argb(150*fl/255,0xFFE0E8));put(n,3);} save(a[0]+"_vortex.png");
        float[] e={6,14,22,30,40,120,-12,-22}; sheet(e.length,3); for(int n=0;n<e.length;n++){start(0x3A3550);if(e[n]>0)eye(e[n],1,1);else{float l=1-RiftSmooth(-e[n]/30);eye(200-e[n],l,java.lang.Math.max(0,1.7f*l-.7f));}put(n,3);} save(a[0]+"_voix.png");
        float[] c={0.8f,2,4,7,10,12.5f}; sheet(6,3); float k=H/2f/(float)java.lang.Math.tan(java.lang.Math.toRadians(35))/92; for(int n=0;n<6;n++){start(0x3C3048);float t=c[n];rect(210,-1,213,240,argb(t<6?.9f:0,0xE8E0FF),argb(t<6?.9f:0,0xE8E0FF));quads(b->RiftStormClient.crack(b,new Matrix4f(),new Vector3f(W/2f,75,0),new Vector3f(k,0,0),new Vector3f(0,-k,0),t,1.1f,1));put(n,3);} save(a[0]+"_eclair.png"); }

    static class G extends net.minecraft.client.gui.GuiGraphics { static int x0,x1; G(){super(null,null);}
        static G make()throws Exception{var f=Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe");f.setAccessible(true);return (G)((sun.misc.Unsafe)f.get(null)).allocateInstance(G.class);}
        public void fill(int a,int y0,int b,int y1,int c){a=java.lang.Math.max(a,x0);b=java.lang.Math.min(b,x1);if(b>a)rect(a,y0,b,y1,c,c);} }
}
