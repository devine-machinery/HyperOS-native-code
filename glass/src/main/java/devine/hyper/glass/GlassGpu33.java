package devine.hyper.glass;

import android.graphics.BitmapShader;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RuntimeShader;

/** API 33+ only; independently authored AGSL, NOT extracted Xiaomi code. */
final class GlassGpu33 {
    static final String CODE="""
        uniform shader backdrop;
        uniform float2 origin;
        uniform float2 sampleScale;
        uniform float2 size;
        uniform float radius;
        uniform float blur;
        uniform float refractionPx;
        uniform float rim;
        uniform float bloom;
        uniform float chroma;
        uniform float saturation;
        uniform float4 tint;
        uniform float pressed;
        float sdf(float2 p){float2 q=abs(p-size*0.5)-(size*0.5-radius);return length(max(q,float2(0.0)))+min(max(q.x,q.y),0.0)-radius;}
        half3 at(float2 p){return backdrop.eval((p+origin)*sampleScale).rgb;}
        half3 mainBlur(float2 p,float b){
            half3 sum=at(p)*0.28;
            sum+=(at(p+float2(b,0.0))+at(p-float2(b,0.0))+at(p+float2(0.0,b))+at(p-float2(0.0,b)))*0.12;
            sum+=(at(p+float2(b,b))+at(p+float2(-b,b))+at(p+float2(b,-b))+at(p-float2(b,b)))*0.06;
            return sum;
        }
        half4 main(float2 p){
            float d=sdf(p);
            float2 g=float2(sdf(p+float2(1.0,0.0))-sdf(p-float2(1.0,0.0)),sdf(p+float2(0.0,1.0))-sdf(p-float2(0.0,1.0)));
            float2 n=g/max(length(g),0.001);
            float edge=1.0-smoothstep(0.0,max(1.0,radius*0.8),-d);
            float2 bend=-n*refractionPx*edge*edge*(1.0+pressed*0.25);
            float2 q=p+bend;
            half3 c=mainBlur(q,blur*0.5);
            c.r=mix(c.r,at(q+n*chroma*edge).r,half(edge*0.25));
            c.b=mix(c.b,at(q-n*chroma*edge).b,half(edge*0.25));
            half gray=dot(c,half3(0.2126,0.7152,0.0722));
            c=mix(half3(gray),c,half(saturation));
            c=mix(c,half3(tint.rgb),half(tint.a));
            float directional=0.25+0.75*max(0.0,dot(n,float2(-0.45,-0.893)));
            float edgeLight=exp(min(0.0,d)/2.0)*rim*directional;
            float glow=edge*edge*bloom*(0.2+directional*0.55);
            c+=half3((edgeLight+glow)*0.65+pressed*0.025);
            return half4(clamp(c,half3(0.0),half3(1.0)),1.0);
        }
        """;
    private final RuntimeShader shader=new RuntimeShader(CODE);
    void configure(Paint paint,BitmapShader source,int[] origin,float sx,float sy,float w,float h,float density,GlassStyle s,boolean pressed){
        shader.setInputShader("backdrop",source);
        shader.setFloatUniform("origin",origin[0],origin[1]);shader.setFloatUniform("sampleScale",sx,sy);shader.setFloatUniform("size",w,h);
        shader.setFloatUniform("radius",Math.min(s.corner*density,Math.min(w,h)*.5f));shader.setFloatUniform("blur",s.blur*density);
        shader.setFloatUniform("refractionPx",s.refraction*density);shader.setFloatUniform("rim",s.rim);shader.setFloatUniform("bloom",s.bloom);
        shader.setFloatUniform("chroma",s.chromatic*density);shader.setFloatUniform("saturation",s.saturation);
        shader.setFloatUniform("tint",Color.red(s.tint)/255f,Color.green(s.tint)/255f,Color.blue(s.tint)/255f,Color.alpha(s.tint)/255f);
        shader.setFloatUniform("pressed",pressed?1f:0f);paint.setShader(shader);
    }
}
