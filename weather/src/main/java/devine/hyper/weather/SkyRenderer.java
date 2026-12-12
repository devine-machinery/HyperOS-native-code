package devine.hyper.weather;

import android.content.Context;
import android.opengl.*;
import android.view.Surface;
import java.io.*;
import java.nio.charset.StandardCharsets;
import static android.opengl.GLES30.*;

/** Own EGL host running unmodified Xiaomi LUT shaders; no private surface ABI. */
public final class SkyRenderer implements AutoCloseable {
    final Context context; EGLDisplay display=EGL14.EGL_NO_DISPLAY; EGLContext egl=EGL14.EGL_NO_CONTEXT; EGLSurface surface=EGL14.EGL_NO_SURFACE;
    int trans,sky,compose,transTex,skyTex,fbo,vao; int width,height; float oldHum=-1,oldElevation=100; long start=android.os.SystemClock.elapsedRealtime();
    public SkyRenderer(Context c){context=c.getApplicationContext();}
    public void open(Surface s,int w,int h) throws IOException {
        if(w<1||h<1||s==null||!s.isValid())throw new IllegalArgumentException("surface"); if(display!=EGL14.EGL_NO_DISPLAY)throw new IllegalStateException("Already open");
        width=w;height=h;display=EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);check(display!=EGL14.EGL_NO_DISPLAY,"display");int[] versions=new int[2];check(EGL14.eglInitialize(display,versions,0,versions,1),"initialize");
        int[] attrs={EGL14.EGL_RENDERABLE_TYPE,0x40,EGL14.EGL_SURFACE_TYPE,EGL14.EGL_WINDOW_BIT,EGL14.EGL_RED_SIZE,8,EGL14.EGL_GREEN_SIZE,8,EGL14.EGL_BLUE_SIZE,8,EGL14.EGL_NONE};
        EGLConfig[] cfg=new EGLConfig[1];int[] count=new int[1];check(EGL14.eglChooseConfig(display,attrs,0,cfg,0,1,count,0)&&count[0]>0,"config");
        egl=EGL14.eglCreateContext(display,cfg[0],EGL14.EGL_NO_CONTEXT,new int[]{EGL14.EGL_CONTEXT_CLIENT_VERSION,3,EGL14.EGL_NONE},0);check(egl!=EGL14.EGL_NO_CONTEXT,"context");
        surface=EGL14.eglCreateWindowSurface(display,cfg[0],s,new int[]{EGL14.EGL_NONE},0);check(surface!=EGL14.EGL_NO_SURFACE,"surface");check(EGL14.eglMakeCurrent(display,surface,surface,egl),"current");EGL14.eglSwapInterval(display,1);
        String vert=asset("devine_weather/fullscreen.vert");trans=program(vert,WeatherShaders.read(context,"bg_transmittance.glsl"));sky=program(vert,WeatherShaders.read(context,"bg_skylut.glsl"));compose=program(vert,asset("devine_weather/compose.frag"));
        int[] ids=new int[1];glGenVertexArrays(1,ids,0);vao=ids[0];glBindVertexArray(vao);glGenFramebuffers(1,ids,0);fbo=ids[0];transTex=texture(128,128);skyTex=texture(16,256);glDisable(GL_DEPTH_TEST);glDisable(GL_BLEND);glDisable(GL_CULL_FACE);
    }
    void check(boolean ok,String where){if(!ok)throw new IllegalStateException("EGL "+where+" 0x"+Integer.toHexString(EGL14.eglGetError()));}
    String asset(String name)throws IOException{try(InputStream in=context.getAssets().open(name);ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1)out.write(b,0,n);return new String(out.toByteArray(),StandardCharsets.UTF_8);}}
    int shader(int type,String src){int sh=glCreateShader(type);glShaderSource(sh,src);glCompileShader(sh);int[] ok=new int[1];glGetShaderiv(sh,GL_COMPILE_STATUS,ok,0);if(ok[0]==0){String err=glGetShaderInfoLog(sh);glDeleteShader(sh);throw new IllegalStateException(err);}return sh;}
    int program(String v,String f){int a=shader(GL_VERTEX_SHADER,v),b=shader(GL_FRAGMENT_SHADER,f),p=glCreateProgram();glAttachShader(p,a);glAttachShader(p,b);glLinkProgram(p);glDeleteShader(a);glDeleteShader(b);int[] ok=new int[1];glGetProgramiv(p,GL_LINK_STATUS,ok,0);if(ok[0]==0){String err=glGetProgramInfoLog(p);glDeleteProgram(p);throw new IllegalStateException(err);}return p;}
    int texture(int w,int h){int[] a=new int[1];glGenTextures(1,a,0);glBindTexture(GL_TEXTURE_2D,a[0]);glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,w,h,0,GL_RGBA,GL_UNSIGNED_BYTE,null);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);return a[0];}
    void target(int tex,int w,int h){glBindFramebuffer(GL_FRAMEBUFFER,fbo);glFramebufferTexture2D(GL_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_TEXTURE_2D,tex,0);if(glCheckFramebufferStatus(GL_FRAMEBUFFER)!=GL_FRAMEBUFFER_COMPLETE)throw new IllegalStateException("LUT framebuffer incomplete");glViewport(0,0,w,h);}
    void f(int p,String n,float v){glUniform1f(glGetUniformLocation(p,n),v);}void i(int p,String n,int v){glUniform1i(glGetUniformLocation(p,n),v);}void v3(int p,String n,float x,float y,float z){glUniform3f(glGetUniformLocation(p,n),x,y,z);}
    void bind(int p,String n,int tex){glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_2D,tex);i(p,n,0);}
    // Calibrated approximate Earth parameters in kilometers, NOT Xiaomi's recovered native constants.
    void atmosphere(int p,float hum){v3(p,"ScatterRayleigh",.005802f,.013558f,.0331f);f(p,"HDensityRayleigh",8f);f(p,"ScatterMie",.003f+.009f*hum);f(p,"AsymmetryMie",.76f);f(p,"AbsorbMie",.0004f+.001f*hum);f(p,"HDensityMie",1.2f);v3(p,"AbsorbOzone",.00065f,.00188f,.000085f);f(p,"OzoneCenterHeight",25f);f(p,"OzoneThickness",15f);f(p,"PlanetRadius",6360f);f(p,"AtmosphereRadius",6460f);}
    void luts(float hum,float elevation){
        if(Math.abs(hum-oldHum)>.025f){target(transTex,128,128);glUseProgram(trans);atmosphere(trans,hum);glDrawArrays(GL_TRIANGLES,0,3);oldHum=hum;oldElevation=100;}
        if(Math.abs(elevation-oldElevation)>.0075f){target(skyTex,16,256);glUseProgram(sky);atmosphere(sky,hum);bind(sky,"Transmittance",transTex);v3(sky,"AtmosEyePosition",0,.05f,0);i(sky,"MarchStepCount",24);
            v3(sky,"SunDirection",0,(float)(Math.max(0,Math.asin(Math.max(-1,Math.min(1,elevation))))/Math.PI),0);v3(sky,"SunIntensity",17,17,17);
            f(sky,"POSTCOLOR_A",1);f(sky,"POSTCOLOR_B",.08f);f(sky,"POSTCOLOR_C",1);f(sky,"POSTCOLOR_D",.2f);f(sky,"POSTCOLOR_E",1);glDrawArrays(GL_TRIANGLES,0,3);oldElevation=elevation;}
    }
    public void draw(int mode,float hum,float elevation){if(mode<0||mode>7||!Float.isFinite(hum)||!Float.isFinite(elevation))throw new IllegalArgumentException("Weather inputs");hum=Math.max(0,Math.min(1,hum));elevation=Math.max(-1,Math.min(1,elevation));luts(hum,elevation);glBindFramebuffer(GL_FRAMEBUFFER,0);glViewport(0,0,width,height);glUseProgram(compose);bind(compose,"sky",skyTex);f(compose,"time",(android.os.SystemClock.elapsedRealtime()-start)/1000f);f(compose,"elevation",elevation);f(compose,"moisture",hum);f(compose,"aspect",width/(float)Math.max(1,height));i(compose,"mode",mode);glDrawArrays(GL_TRIANGLES,0,3);check(EGL14.eglSwapBuffers(display,surface),"swap");}
    @Override public void close(){if(display!=EGL14.EGL_NO_DISPLAY){if(egl!=EGL14.EGL_NO_CONTEXT&&surface!=EGL14.EGL_NO_SURFACE){EGL14.eglMakeCurrent(display,surface,surface,egl);glDeleteProgram(trans);glDeleteProgram(sky);glDeleteProgram(compose);glDeleteTextures(2,new int[]{transTex,skyTex},0);glDeleteFramebuffers(1,new int[]{fbo},0);glDeleteVertexArrays(1,new int[]{vao},0);}EGL14.eglMakeCurrent(display,EGL14.EGL_NO_SURFACE,EGL14.EGL_NO_SURFACE,EGL14.EGL_NO_CONTEXT);if(surface!=EGL14.EGL_NO_SURFACE)EGL14.eglDestroySurface(display,surface);if(egl!=EGL14.EGL_NO_CONTEXT)EGL14.eglDestroyContext(display,egl);EGL14.eglTerminate(display);EGL14.eglReleaseThread();}display=EGL14.EGL_NO_DISPLAY;surface=EGL14.EGL_NO_SURFACE;egl=EGL14.EGL_NO_CONTEXT;}
}
