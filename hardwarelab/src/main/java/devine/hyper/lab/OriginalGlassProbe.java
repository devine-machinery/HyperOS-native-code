package devine.hyper.lab;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.opengl.*;
import java.io.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.Locale;
import static android.opengl.GLES30.*;

/** Executes only the known shader bytes, never loads the vendor ELF as executable code. */
public final class OriginalGlassProbe {
    private static final long OFFSET=0x3502a0L;
    private static final int LENGTH=1999;
    private static final String HASH="c790aee5c40bf242155ab89ff50d126602bcb079cb039d0cccdebcc3a715d63a";
    private static final String VERT="#version 300 es\nvoid main(){vec2 p=vec2(float((gl_VertexID<<1)&2),float(gl_VertexID&2));gl_Position=vec4(p*2.-1.,0.,1.);}";
    public static final class Result {public final Bitmap bitmap;public final String info;Result(Bitmap b,String i){bitmap=b;info=i;}}
    private static String load(InputStream in,long skip,int length,String hash)throws Exception{
        long left=skip;while(left>0){long n=in.skip(left);if(n==0){if(in.read()==-1)throw new EOFException("ELF shorter than researched shader offset");n=1;}left-=n;}
        byte[] raw=new byte[length];new DataInputStream(in).readFully(raw);
        StringBuilder h=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))h.append(String.format(Locale.ROOT,"%02x",b&255));
        if(!h.toString().equals(hash))throw new IOException("Shader SHA-256 mismatch. Choose the exact system Flutter build used for this research.");
        return new String(raw,StandardCharsets.UTF_8);
    }
    private static String[] readShaders(InputStream in)throws Exception{
        long sdf=0x355f08L,optics=0x35fe44L;
        return new String[]{load(in,OFFSET,LENGTH,HASH),
            load(in,sdf-OFFSET-LENGTH,17773,"6d16c03e78c07a33ddce52243147d33126ae72c7b91f29d602d286b4a6693683"),
            load(in,optics-sdf-17773,20986,"52a526ed26e1d4c77e1d25b7279ee5b8c25f16dbb1ac860052e2fe5fe05a74ba")};
    }
    public static Result run(Context c,Uri uri)throws Exception{
        String[] shaders=null;
        if(uri!=null){try(InputStream in=c.getContentResolver().openInputStream(uri)){if(in==null)throw new IOException("Cannot open selected file");shaders=readShaders(in);}}
        else {
            for(String path:new String[]{"/system_ext/lib64/libhyper_os_flutter.so","/system/lib64/libhyper_os_flutter.so","/product/lib64/libhyper_os_flutter.so"}) {
                try(InputStream in=new FileInputStream(path)){shaders=readShaders(in);break;}catch(IOException|SecurityException ignored){}
            }
            if(shaders==null)throw new IOException("Exact system shaders not readable; import your own libhyper_os_flutter.so.");
        }
        return render(shaders);
    }
    private static void require(boolean b,String msg){if(!b)throw new IllegalStateException(msg);}
    private static int compile(int kind,String source){int id=glCreateShader(kind);glShaderSource(id,source);glCompileShader(id);int[] ok=new int[1];glGetShaderiv(id,GL_COMPILE_STATUS,ok,0);if(ok[0]!=1){String log=glGetShaderInfoLog(id);glDeleteShader(id);throw new IllegalStateException(log);}return id;}
    private static Result render(String[] shaders){
        EGLDisplay d=EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);EGLContext ctx=EGL14.EGL_NO_CONTEXT;EGLSurface surf=EGL14.EGL_NO_SURFACE;
        int p=0,v=0,f=0;int[] buffer=new int[1],vao=new int[1];boolean current=false,initialized=false;
        final int w=256,h=192;
        try{
            int[] versions=new int[2];require(d!=EGL14.EGL_NO_DISPLAY&&EGL14.eglInitialize(d,versions,0,versions,1),"EGL init");initialized=true;
            int[] attr={EGL14.EGL_RENDERABLE_TYPE,0x40,EGL14.EGL_SURFACE_TYPE,EGL14.EGL_PBUFFER_BIT,EGL14.EGL_RED_SIZE,8,EGL14.EGL_GREEN_SIZE,8,EGL14.EGL_BLUE_SIZE,8,EGL14.EGL_ALPHA_SIZE,8,EGL14.EGL_NONE};
            EGLConfig[] cfg=new EGLConfig[1];int[] count=new int[1];require(EGL14.eglChooseConfig(d,attr,0,cfg,0,1,count,0)&&count[0]>0,"EGL config");
            ctx=EGL14.eglCreateContext(d,cfg[0],EGL14.EGL_NO_CONTEXT,new int[]{EGL14.EGL_CONTEXT_CLIENT_VERSION,3,EGL14.EGL_NONE},0);require(ctx!=EGL14.EGL_NO_CONTEXT,"GLES3 context");
            surf=EGL14.eglCreatePbufferSurface(d,cfg[0],new int[]{EGL14.EGL_WIDTH,w,EGL14.EGL_HEIGHT,h,EGL14.EGL_NONE},0);
            require(surf!=EGL14.EGL_NO_SURFACE&&EGL14.eglMakeCurrent(d,surf,surf,ctx),"EGL pbuffer");current=true;
            v=compile(GL_VERTEX_SHADER,VERT);f=compile(GL_FRAGMENT_SHADER,shaders[0]);p=glCreateProgram();glAttachShader(p,v);glAttachShader(p,f);glLinkProgram(p);int[] ok=new int[1];glGetProgramiv(p,GL_LINK_STATUS,ok,0);require(ok[0]==1,glGetProgramInfoLog(p));
            int block=glGetUniformBlockIndex(p,"UBO");require(block!=GL_INVALID_INDEX,"UBO absent");int[] size=new int[1];glGetActiveUniformBlockiv(p,block,GL_UNIFORM_BLOCK_DATA_SIZE,size,0);require(size[0]==80,"Unexpected UBO size "+size[0]);glUniformBlockBinding(p,block,0);
            glGenVertexArrays(1,vao,0);glBindVertexArray(vao[0]);glGenBuffers(1,buffer,0);glBindBuffer(GL_UNIFORM_BUFFER,buffer[0]);glBindBufferBase(GL_UNIFORM_BUFFER,0,buffer[0]);glUseProgram(p);glViewport(0,0,w,h);
            byte[] a=draw(w,h,.10f),b=draw(w,h,.90f);require(!java.util.Arrays.equals(a,b),"Shader output did not respond to changed strength");
            int[] pixels=new int[w*h];for(int y=0;y<h;y++)for(int x=0;x<w;x++){int i=((h-1-y)*w+x)*4;pixels[y*w+x]=0xff000000|((b[i]&255)<<16)|((b[i+1]&255)<<8)|(b[i+2]&255);}
            Bitmap bitmap=Bitmap.createBitmap(pixels,w,h,Bitmap.Config.ARGB_8888);
            String ex=String.valueOf(glGetString(GL_EXTENSIONS));boolean fp16=ex.contains("GL_AMD_gpu_shader_half_float")||ex.contains("GL_NV_gpu_shader5");
            String info="Xiaomi mi_ltc_v2: SHA-256 OK · compile/link OK · UBO 80 B · pixel response OK\n"+glGetString(GL_RENDERER)+"\nLegacy FP16 GLSL extension: "+(fp16?"present":"not advertised");
            try {
                OriginalOpticsProbe.Result optics=OriginalOpticsProbe.render(shaders[1],shaders[2],fp16);
                bitmap.recycle();
                return new Result(optics.bitmap,info+"\n"+optics.info);
            } catch(RuntimeException e) {
                return new Result(bitmap,info+"\nOptical probe unavailable: "+e.getMessage()+"\nShowing original press-light pass.");
            }
        }finally{
            if(current){if(p!=0)glDeleteProgram(p);if(v!=0)glDeleteShader(v);if(f!=0)glDeleteShader(f);glDeleteBuffers(1,buffer,0);glDeleteVertexArrays(1,vao,0);EGL14.eglMakeCurrent(d,EGL14.EGL_NO_SURFACE,EGL14.EGL_NO_SURFACE,EGL14.EGL_NO_CONTEXT);}
            if(surf!=EGL14.EGL_NO_SURFACE)EGL14.eglDestroySurface(d,surf);if(ctx!=EGL14.EGL_NO_CONTEXT)EGL14.eglDestroyContext(d,ctx);
            // Do not eglTerminate the process-wide display while Android HWUI is using it.
            if(initialized)EGL14.eglReleaseThread();
        }
    }
    private static byte[] draw(int w,int h,float strength){
        ByteBuffer data=ByteBuffer.allocateDirect(80).order(ByteOrder.nativeOrder());
        for(float n:new float[]{.84f,.72f,1f,1f,w/2f,h/2f,w*.9f,h*.8f,0,0,12,12,10,4,strength,.2f,.4f,.2f,20})data.putFloat(n);
        data.putInt(0);data.flip();glBufferData(GL_UNIFORM_BUFFER,80,data,GL_DYNAMIC_DRAW);
        glClearColor(.055f,.065f,.12f,1f);glClear(GL_COLOR_BUFFER_BIT);glEnable(GL_BLEND);glBlendFunc(GL_ONE,GL_ONE_MINUS_SRC_ALPHA);glDrawArrays(GL_TRIANGLES,0,3);
        ByteBuffer out=ByteBuffer.allocateDirect(w*h*4);glReadPixels(0,0,w,h,GL_RGBA,GL_UNSIGNED_BYTE,out);require(glGetError()==GL_NO_ERROR,"GL pixel read failed");byte[] b=new byte[w*h*4];out.position(0);out.get(b);return b;
    }
}
