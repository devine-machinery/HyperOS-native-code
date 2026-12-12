package devine.hyper.lab;

import android.graphics.Bitmap;
import java.nio.*;
import static android.opengl.GLES30.*;

/** Isolated two-pass optical probe. Original source loaded from user's firmware.
 * Tests native FP16 if possible, otherwise changes arithmetic precision to FP32.
 * Synthetic inputs, not the original launcher configuration. Requires current GLES 3 EGL context.
 */
final class OriginalOpticsProbe {
    private static final int W=128,H=192,R=28,EDGE=14,TILE=R+10;
    private static final String VERT="#version 300 es\nprecision highp float;out vec2 v_texcoord;out vec3 v_screen_pos;void main(){vec2 p=vec2(float((gl_VertexID<<1)&2),float(gl_VertexID&2));v_texcoord=p;v_screen_pos=vec3(p*vec2(128.,192.),1.);gl_Position=vec4(p*2.-1.,0.,1.);}";
    static final class Result {final Bitmap bitmap;final String info;Result(Bitmap b,String i){bitmap=b;info=i;}}
    static Result render(String sdf,String optics,boolean nativeFp16) {
        if(nativeFp16)try{return draw(sdf,optics,"Original FP16");}catch(RuntimeException e){while(glGetError()!=GL_NO_ERROR){}}
        return draw(convert(sdf),convert(optics),"FP32-adapted Xiaomi shaders");
    }
    private static String convert(String src){
        String out=src.replaceFirst("(?s)#if defined\\(GL_AMD_gpu_shader_half_float\\).*?#endif\\n","");
        String[] a={"float16_t","f16vec2","f16vec3","f16vec4","f16mat2","f16mat3","f16mat4"};
        String[] b={"float","vec2","vec3","vec4","mat2","mat3","mat4"};
        for(int i=0;i<a.length;i++)out=out.replaceAll("\\b"+a[i]+"\\b",b[i]);
        return out;
    }
    private static void check(boolean ok,String msg){if(!ok)throw new IllegalStateException(msg);}
    private static int shader(int kind,String source){int id=glCreateShader(kind);glShaderSource(id,source);glCompileShader(id);int[] ok=new int[1];glGetShaderiv(id,GL_COMPILE_STATUS,ok,0);if(ok[0]!=1){String s=glGetShaderInfoLog(id);glDeleteShader(id);throw new IllegalStateException(s);}return id;}
    private static int program(String frag){int v=0,f=0,p=0;boolean success=false;try{v=shader(GL_VERTEX_SHADER,VERT);f=shader(GL_FRAGMENT_SHADER,frag);p=glCreateProgram();glAttachShader(p,v);glAttachShader(p,f);glLinkProgram(p);int[] ok=new int[1];glGetProgramiv(p,GL_LINK_STATUS,ok,0);check(ok[0]==1,glGetProgramInfoLog(p));success=true;return p;}finally{if(v!=0)glDeleteShader(v);if(f!=0)glDeleteShader(f);if(!success&&p!=0)glDeleteProgram(p);}}
    private static ByteBuffer bytes(int n){return ByteBuffer.allocateDirect(n).order(ByteOrder.nativeOrder());}
    private static void floats(ByteBuffer b,int off,float... values){for(int i=0;i<values.length;i++)b.putFloat(off+4*i,values[i]);}
    private static void ubo(int program,String name,ByteBuffer data){
        glUseProgram(program);int block=glGetUniformBlockIndex(program,name);check(block!=GL_INVALID_INDEX,name+" absent");int[] n=new int[1];glGetActiveUniformBlockiv(program,block,GL_UNIFORM_BLOCK_DATA_SIZE,n,0);check(n[0]==data.capacity(),name+" size "+n[0]+" expected "+data.capacity());glUniformBlockBinding(program,block,0);data.position(0);glBufferData(GL_UNIFORM_BUFFER,data.capacity(),data,GL_DYNAMIC_DRAW);
    }
    private static void texture(int id,int w,int h,int format,int type,ByteBuffer data){glBindTexture(GL_TEXTURE_2D,id);glTexImage2D(GL_TEXTURE_2D,0,format,w,h,0,GL_RGBA,type,data);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);}
    private static void bind(int program,String name,int unit,int texture){glActiveTexture(GL_TEXTURE0+unit);glBindTexture(GL_TEXTURE_2D,texture);glUniform1i(glGetUniformLocation(program,name),unit);}
    private static Result draw(String sdfSource,String opticsSource,String mode){
        int sdf=0,opt=0;int[] fbo=new int[1],bo=new int[1],tex=new int[3];
        try{
            sdf=program(sdfSource);opt=program(opticsSource);
            glGenBuffers(1,bo,0);glBindBuffer(GL_UNIFORM_BUFFER,bo[0]);glBindBufferBase(GL_UNIFORM_BUFFER,0,bo[0]);
            glGenTextures(3,tex,0);glActiveTexture(GL_TEXTURE0);texture(tex[0],TILE,TILE,GL_RGBA16F,GL_FLOAT,null);
            glGenFramebuffers(1,fbo,0);glBindFramebuffer(GL_FRAMEBUFFER,fbo[0]);glFramebufferTexture2D(GL_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_TEXTURE_2D,tex[0],0);
            check(glCheckFramebufferStatus(GL_FRAMEBUFFER)==GL_FRAMEBUFFER_COMPLETE,"RGBA16F framebuffer unsupported");
            ByteBuffer sd=bytes(32);floats(sd,0,W,H,R);floats(sd,16,EDGE,1,1);sd.putInt(28,0);
            glDisable(GL_BLEND);ubo(sdf,"PushConstants",sd);glViewport(0,0,TILE,TILE);glDrawArrays(GL_TRIANGLES,0,3);check(glGetError()==GL_NO_ERROR,"SDF render error");
            glBindFramebuffer(GL_FRAMEBUFFER,0);
            ByteBuffer bg=bytes(W*H*4);for(int y=0;y<H;y++)for(int x=0;x<W;x++){bg.put((byte)(x*255/(W-1)));bg.put((byte)(y*255/(H-1)));bg.put((byte)(70+150*((x/12+y/12)%2)));bg.put((byte)255);}bg.flip();
            texture(tex[1],W,H,GL_RGBA8,GL_UNSIGNED_BYTE,bg);
            ByteBuffer white=bytes(4);white.putInt(-1);white.flip();texture(tex[2],1,1,GL_RGBA8,GL_UNSIGNED_BYTE,white);
            glUseProgram(opt);bind(opt,"uSdfTex",0,tex[0]);bind(opt,"uMaskTex",1,tex[2]);bind(opt,"uRefractTex",2,tex[1]);
            byte[] a=optical(opt,1.05f),b=optical(opt,1.7f);int changed=0,visible=0;int[] pixels=new int[W*H];
            for(int y=0;y<H;y++)for(int x=0;x<W;x++){
                int i=(y*W+x)*4;boolean differs=false;for(int k=0;k<4;k++)if(a[i+k]!=b[i+k])differs=true;if(differs)changed++;
                int alpha=b[i+3]&255;if(alpha>0)visible++;
                int rr=alpha==0?0:Math.min(255,((b[i]&255)*255+alpha/2)/alpha),gg=alpha==0?0:Math.min(255,((b[i+1]&255)*255+alpha/2)/alpha),bb=alpha==0?0:Math.min(255,((b[i+2]&255)*255+alpha/2)/alpha);
                pixels[(H-1-y)*W+x]=(alpha<<24)|(rr<<16)|(gg<<8)|bb;
            }
            check(changed>0&&visible>1000,"Optical output test failed");return new Result(Bitmap.createBitmap(pixels,W,H,Bitmap.Config.ARGB_8888),mode+" · SDF + refraction passed · "+changed+" pixels change with IOR\nSynthetic background and material parameters. Not full Xiaomi Impeller.");
        }finally{glBindFramebuffer(GL_FRAMEBUFFER,0);glActiveTexture(GL_TEXTURE0);if(sdf!=0)glDeleteProgram(sdf);if(opt!=0)glDeleteProgram(opt);glDeleteFramebuffers(1,fbo,0);glDeleteTextures(3,tex,0);glDeleteBuffers(1,bo,0);}
    }
    private static byte[] optical(int p,float ior){
        ByteBuffer b=bytes(368);
        // Offsets independently reflected from SPIR-V OpMemberDecorate. Presets are experimental.
        floats(b,0,0,0);floats(b,16,W,H,R);floats(b,28,EDGE,1,22,8);
        floats(b,48,-.4f,.8f,.4f);floats(b,60,.5f,.25f,1,1,ior,.3f,.25f,1);
        floats(b,96,.8f,.85f,1,.1f);floats(b,112,.02f,1,1,1);
        floats(b,128,1f/W,1f/H,1,1);floats(b,152,.06f);floats(b,160,1,0);floats(b,208,0,0,1);
        ubo(p,"UBO",b);glViewport(0,0,W,H);glDrawArrays(GL_TRIANGLES,0,3);
        ByteBuffer result=bytes(W*H*4);glReadPixels(0,0,W,H,GL_RGBA,GL_UNSIGNED_BYTE,result);check(glGetError()==GL_NO_ERROR,"Optical pixel read failed");byte[] out=new byte[W*H*4];result.position(0);result.get(out);return out;
    }
}
