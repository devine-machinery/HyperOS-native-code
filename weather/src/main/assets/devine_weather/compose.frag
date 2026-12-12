#version 300 es
precision highp float;
in vec2 vUv;out vec4 fragColor;
uniform sampler2D sky;
uniform float time, elevation, moisture, aspect;
uniform int mode;
float hash(vec2 p){return fract(sin(dot(p,vec2(127.1,311.7)))*43758.5453);}
float noise(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return mix(mix(hash(i),hash(i+vec2(1,0)),f.x),mix(hash(i+vec2(0,1)),hash(i+1.),f.x),f.y);}
float fbm(vec2 p){float s=0.,a=.5;for(int i=0;i<4;i++){s+=a*noise(p);p=p*2.03+13.;a*=.5;}return s;}
void main(){
 vec2 uv=vUv; float theta=mix(.025,1.35,uv.y); float sy=(sqrt(theta/(1.5707963))+.1015625)/1.1015625;
 vec3 c=texture(sky,vec2(.5,sy)).rgb;float day=smoothstep(-.17,.13,elevation);
 vec3 night=mix(vec3(.045,.065,.13),vec3(.008,.015,.05),uv.y);
 c=mix(night,max(c,vec3(.015,.025,.05)),day); 
 float star=step(.998,hash(floor(uv*vec2(390.,700.))))*(1.-day);c+=star*vec3(.65,.72,1.);
 vec2 p=vec2(uv.x*aspect,uv.y);float speed=mode==3||mode==6?.11:.025;
 float clouds=fbm(p*vec2(7.,10.)+vec2(time*speed,0));float cover=mode==0?.72:mode==1?.47:.29;
 float mask=smoothstep(cover,cover+.16,clouds)*smoothstep(.0,.3,uv.y);
 vec3 cloud=mix(vec3(.12,.15,.23),vec3(.79,.83,.88),day);if(mode>=2)cloud*=.66;
 c=mix(c,cloud,mask*(mode==0?.18:.85));
 if(mode==5||mode==7)c=mix(c,mode==7?vec3(.65,.49,.32):vec3(.57,.61,.66),.48+.17*moisture);
 if(mode==3||mode==6){vec2 q=vec2(uv.x*90.+uv.y*8.,uv.y*30.+time*9.);vec2 f=fract(q);float rain=step(.94,hash(floor(q)))*(1.-smoothstep(0.,.12,abs(f.x-.5)))*smoothstep(.2,.8,f.y);c+=rain*vec3(.42,.55,.72);}
 if(mode==4){vec2 q=uv*vec2(45.,60.)+vec2(sin(time*.4)*.7,time*.6);vec2 f=fract(q)-.5;float flake=step(.87,hash(floor(q)))*(1.-smoothstep(.045,.15,length(f)));c=mix(c,vec3(.92,.95,1.),flake*.85);}
 if(mode==6){float flash=pow(max(0.,sin(time*.61+sin(time*.31)*3.)),40.)*.2;c+=flash;}
 float sun=exp(-length(vec2((uv.x-.67)*aspect,uv.y-clamp(elevation*.6+.09,.03,.92)))*20.);if(mode<=1)c+=sun*day*vec3(.45,.32,.13);
 fragColor=vec4(clamp(c,0.,1.),1.);
}
