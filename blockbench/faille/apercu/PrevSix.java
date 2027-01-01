package team.useless.therift.dimension.client;
import com.mojang.blaze3d.vertex.*;
import java.awt.*; import java.awt.image.BufferedImage; import org.joml.*;
public class PrevSix {
    static float[] v(java.nio.ByteBuffer b, int i) { int o = i * 16; return new float[]{b.getFloat(o), b.getFloat(o + 4), b.get(o + 12) & 255, b.get(o + 13) & 255, b.get(o + 14) & 255, b.get(o + 15) & 255}; }
    static void tri(float[][] im, int w, int h, float[] p, float[] q, float[] r) {
        float s = 3.2f; float ax=w/2f+p[0]*s, ay=h/2f-p[1]*s, bx=w/2f+q[0]*s, by=h/2f-q[1]*s, cx=w/2f+r[0]*s, cy=h/2f-r[1]*s, d=(by-cy)*(ax-cx)+(cx-bx)*(ay-cy);
        if (java.lang.Math.abs(d) < 1e-6) return;
        for (int y=(int)java.lang.Math.max(0,java.lang.Math.min(ay,java.lang.Math.min(by,cy))); y<=java.lang.Math.min(h-1,java.lang.Math.max(ay,java.lang.Math.max(by,cy))); y++)
        for (int x=(int)java.lang.Math.max(0,java.lang.Math.min(ax,java.lang.Math.min(bx,cx))); x<=java.lang.Math.min(w-1,java.lang.Math.max(ax,java.lang.Math.max(bx,cx))); x++) {
            float X=x+.5f,Y=y+.5f,l1=((by-cy)*(X-cx)+(cx-bx)*(Y-cy))/d,l2=((cy-ay)*(X-cx)+(ax-cx)*(Y-cy))/d,l3=1-l1-l2;
            if (l1<0||l2<0||l3<=0) continue;
            float al=(l1*p[5]+l2*q[5]+l3*r[5])/255; float[] c=im[y*w+x];
            for (int k=0;k<3;k++) c[k]=c[k]*(1-al)+(l1*p[2+k]+l2*q[2+k]+l3*r[2+k])*al;
        }
    }
    public static void main(String[] a) throws Exception {
        final int[] ages = {12, 34, 50, 76, 92, -40}; final int w=900,h=560;
        final BufferedImage out=new BufferedImage(w*3,h*2,1); final Graphics2D g=out.createGraphics();
        for (int n=0;n<ages.length;n++) {
            final float[][] im=new float[w*h][]; for (int i=0;i<w*h;i++) im[i]=new float[]{0x4A,0x30,0x68};
            final BufferBuilder b=new BufferBuilder(new ByteBufferBuilder(1<<22), VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            GazeClient.eye(b,new Matrix4f(),new Vector3f(),new Vector3f(1,0,0),new Vector3f(0,1,0),java.lang.Math.abs(ages[n]),ages[n]>0,40+ages[n]);
            final MeshData m=b.build(); final java.nio.ByteBuffer bb=m.vertexBuffer().order(java.nio.ByteOrder.nativeOrder());
            for (int i=0;i<m.drawState().vertexCount();i+=4) { tri(im,w,h,v(bb,i),v(bb,i+1),v(bb,i+2)); tri(im,w,h,v(bb,i),v(bb,i+2),v(bb,i+3)); }
            final BufferedImage t=new BufferedImage(w,h,1); for (int i=0;i<w*h;i++) t.setRGB(i%w,i/w,(int)im[i][0]<<16|(int)im[i][1]<<8|(int)im[i][2]);
            g.drawImage(t,n%3*w,n/3*h,null); g.setColor(Color.WHITE); g.setFont(g.getFont().deriveFont(30f)); g.drawString(ages[n]>0?String.format("%.1f s",ages[n]/20f):"il se referme",n%3*w+10,n/3*h+34);
        }
        javax.imageio.ImageIO.write(out,"png",new java.io.File(a[0]));
    }
}
