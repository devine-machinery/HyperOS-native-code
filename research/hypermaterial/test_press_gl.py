#!/usr/bin/env python3
"""Run the locally extracted original fragment shader in Mesa EGL. No vendor code bundled."""
import ctypes as C, pathlib, os, struct, sys, hashlib
os.environ.setdefault('EGL_PLATFORM','surfaceless')
path=pathlib.Path(sys.argv[1])
raw=path.read_bytes()
assert hashlib.sha256(raw).hexdigest()=='c790aee5c40bf242155ab89ff50d126602bcb079cb039d0cccdebcc3a715d63a'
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
frag=raw.decode()
vert='#version 300 es\nvoid main(){vec2 p=vec2(float((gl_VertexID<<1)&2),float(gl_VertexID&2));gl_Position=vec4(p*2.-1.,0.,1.);}'
p=cp();attach(p,shader(vert,0x8B31));attach(p,shader(frag,0x8B30));link(p);ok=I();piv(p,0x8B82,C.byref(ok));msg=C.create_string_buffer(8192);pil(p,len(msg),None,msg);assert ok.value,msg.value
print('PASS original press shader compile/link')
use=gl('glUseProgram',None,U);idx=gl('glGetUniformBlockIndex',U,U,C.c_char_p);block=gl('glUniformBlockBinding',None,U,U,U);blockiv=gl('glGetActiveUniformBlockiv',None,U,U,U,C.POINTER(I));gen=gl('glGenBuffers',None,I,C.POINTER(U));bindbuf=gl('glBindBuffer',None,U,U);buf=gl('glBufferData',None,U,C.c_ssize_t,P,U);bindbase=gl('glBindBufferBase',None,U,U,U);vp=gl('glViewport',None,I,I,I,I);draw=gl('glDrawArrays',None,U,I,I);read=gl('glReadPixels',None,I,I,I,I,U,U,P);err=gl('glGetError',U);vao=U();gl('glGenVertexArrays',None,I,C.byref(vao))(1,C.byref(vao));gl('glBindVertexArray',None,U)(vao)
use(p);bi=idx(p,b'UBO');assert bi!=0xffffffff;sz=I();blockiv(p,bi,0x8A40,C.byref(sz));assert sz.value==80,sz.value;block(p,bi,0);bo=U();gen(1,C.byref(bo));bindbuf(0x8A11,bo);bindbase(0x8A11,0,bo);vp(0,0,128,192)
def render(strength):
 values=[.8,.7,1.,1.,64.,96.,112.,160.,0.,0.,12.,12.,10.,4.,strength,.2,.4,.2,20.]
 data=struct.pack('<19fi',*values,0);raw=C.create_string_buffer(data);buf(0x8A11,len(data),raw,0x88E8);draw(4,0,3);out=(C.c_ubyte*(128*192*4))();read(0,0,128,192,0x1908,0x1401,out);assert err()==0;return bytes(out)
a=render(.1);b=render(.9);assert a!=b and len(set(b[3::4]))>10;print('PASS original press shader pixel output; responds to strength; UBO size',sz.value)
getstr=gl('glGetString',C.c_char_p,U);ext=getstr(0x1F03).decode();print('FP16 original shader extensions available:',[x for x in ('GL_AMD_gpu_shader_half_float','GL_NV_gpu_shader5') if x in ext])
