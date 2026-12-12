#!/usr/bin/env python3
"""Compile an equivalent GLSL translation of our AGSL math on Mesa. NOT an AGSL/Android test."""
import ctypes as C, pathlib, os, re
os.environ.setdefault('EGL_PLATFORM','surfaceless')
root=pathlib.Path(__file__).resolve().parents[1]
E=C.CDLL('libEGL.so.1'); P=C.c_void_p; I=C.c_int; U=C.c_uint; F=C.c_float

def api(name,ret,*args):
 f=getattr(E,name);f.restype=ret;f.argtypes=args;return f
get=api('eglGetDisplay',P,P);init=api('eglInitialize',U,P,C.POINTER(I),C.POINTER(I));bind=api('eglBindAPI',U,U);choose=api('eglChooseConfig',U,P,C.POINTER(I),C.POINTER(P),I,C.POINTER(I));create=api('eglCreateContext',P,P,P,P,C.POINTER(I));pbuffer=api('eglCreatePbufferSurface',P,P,P,C.POINTER(I));make=api('eglMakeCurrent',U,P,P,P,P);proc=api('eglGetProcAddress',P,C.c_char_p)
d=get(None);major=I();minor=I();assert init(d,C.byref(major),C.byref(minor));assert bind(0x30a0)
attr=(I*13)(0x3040,0x40,0x3033,1,0x3024,8,0x3023,8,0x3022,8,0x3021,8,0x3038);cfg=P();n=I();assert choose(d,attr,C.byref(cfg),1,C.byref(n)) and n.value
ctx=create(d,cfg,None,(I*3)(0x3098,3,0x3038));s=pbuffer(d,cfg,(I*5)(0x3057,128,0x3056,192,0x3038));assert ctx and s and make(d,s,s,ctx)
def gl(name,ret,*args):
 a=proc(name.encode());assert a,name;return C.CFUNCTYPE(ret,*args)(a)
cs=gl('glCreateShader',U,U);ss=gl('glShaderSource',None,U,I,C.POINTER(C.c_char_p),P);comp=gl('glCompileShader',None,U);siv=gl('glGetShaderiv',None,U,U,C.POINTER(I));sil=gl('glGetShaderInfoLog',None,U,I,P,P);cp=gl('glCreateProgram',U);attach=gl('glAttachShader',None,U,U);link=gl('glLinkProgram',None,U);piv=gl('glGetProgramiv',None,U,U,C.POINTER(I));pil=gl('glGetProgramInfoLog',None,U,I,P,P)
def shader(src,typ):
 a=cs(typ);b=C.c_char_p(src.encode());ss(a,1,C.byref(b),None);comp(a);ok=I();siv(a,0x8B81,C.byref(ok));msg=C.create_string_buffer(8192);sil(a,len(msg),None,msg);assert ok.value,msg.value;return a
text=(root/'glass/src/main/java/devine/hyper/glass/GlassGpu33.java').read_text().split('"""')[1]
text=text.replace('uniform shader backdrop;','uniform sampler2D backdrop;').replace('backdrop.eval((p+origin)*sampleScale)','texture(backdrop,(p+origin)*sampleScale/vec2(textureSize(backdrop,0)))').replace('main(float2 p)','glassMain(float2 p)')
for src,dst in [('float2','vec2'),('float4','vec4'),('half3','vec3'),('half4','vec4'),('half','float')]:text=re.sub(r'\b'+src+r'\b',dst,text)
frag='#version 300 es\nprecision highp float;\nout vec4 fragColor;\n'+text+'\nvoid main(){fragColor=glassMain(gl_FragCoord.xy);}\n'
vert='#version 300 es\nvoid main(){vec2 p=vec2(float((gl_VertexID<<1)&2),float(gl_VertexID&2));gl_Position=vec4(p*2.-1.,0.,1.);}'
p=cp();attach(p,shader(vert,0x8B31));attach(p,shader(frag,0x8B30));link(p);ok=I();piv(p,0x8B82,C.byref(ok));msg=C.create_string_buffer(8192);pil(p,len(msg),None,msg);assert ok.value,msg.value
print('PASS GLSL translation compile/link (not AGSL)')
use=gl('glUseProgram',None,U);loc=gl('glGetUniformLocation',I,U,C.c_char_p);uf=gl('glUniform1f',None,I,F);u2=gl('glUniform2f',None,I,F,F);u4=gl('glUniform4f',None,I,F,F,F,F);ui=gl('glUniform1i',None,I,I);gen=gl('glGenTextures',None,I,C.POINTER(U));bt=gl('glBindTexture',None,U,U);img=gl('glTexImage2D',None,U,I,I,I,I,I,U,U,P);param=gl('glTexParameteri',None,U,U,I);vp=gl('glViewport',None,I,I,I,I);draw=gl('glDrawArrays',None,U,I,I);read=gl('glReadPixels',None,I,I,I,I,U,U,P);err=gl('glGetError',U);vao=U();gl('glGenVertexArrays',None,I,C.POINTER(U))(1,C.byref(vao));gl('glBindVertexArray',None,U)(vao)
w,h=128,192;pixels=bytes(c for y in range(h) for x in range(w) for c in (x*2,y,((x+y)//8%2)*180+30,255));data=(C.c_ubyte*len(pixels)).from_buffer_copy(pixels)
t=U();gen(1,C.byref(t));bt(0x0de1,t);img(0x0de1,0,0x8058,w,h,0,0x1908,0x1401,data)
for k,v in [(0x2801,0x2601),(0x2800,0x2601),(0x2802,0x812f),(0x2803,0x812f)]:param(0x0de1,k,v)
use(p);vp(0,0,w,h)
def f(name,v):uf(loc(p,name.encode()),v)
ui(loc(p,b'backdrop'),0);u2(loc(p,b'origin'),0,0);u2(loc(p,b'sampleScale'),1,1);u2(loc(p,b'size'),w,h);u4(loc(p,b'tint'),1,1,1,.14)
for k,v in [('radius',28),('blur',18),('refractionPx',8),('rim',.7),('bloom',.28),('chroma',.8),('saturation',1.15),('pressed',0)]:f(k,v)
def render():
 draw(4,0,3);out=(C.c_ubyte*(w*h*4))();read(0,0,w,h,0x1908,0x1401,out);assert err()==0;return bytes(out)
a=render();f('refractionPx',35);b=render();assert a!=b and len(set(a[0::4]))>20 and all(x==255 for x in a[3::4]);print('PASS GLSL optical parameter changes output; opaque alpha')
