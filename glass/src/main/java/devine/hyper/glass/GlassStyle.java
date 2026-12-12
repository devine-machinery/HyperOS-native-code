package devine.hyper.glass;

/** Immutable material parameters. All distances in dp. This is not Xiaomi's private ABI. */
public final class GlassStyle {
    public final float corner, blur, refraction, rim, bloom, chromatic, saturation;
    public final int tint;
    public GlassStyle(float corner, float blur, float refraction, float rim, float bloom, float chromatic, float saturation, int tint) {
        this.corner=range(corner,0,180); this.blur=range(blur,0,64); this.refraction=range(refraction,0,40);
        this.rim=range(rim,0,1); this.bloom=range(bloom,0,1); this.chromatic=range(chromatic,0,4);
        this.saturation=range(saturation,0,2); this.tint=tint;
    }
    private static float range(float n,float a,float b){if(!Float.isFinite(n))throw new IllegalArgumentException("non-finite material value");return Math.max(a,Math.min(b,n));}
    public static GlassStyle softLight(){return new GlassStyle(28,18,8,.7f,.28f,.8f,1.15f,0x24FFFFFF);}
    public static GlassStyle dark(){return new GlassStyle(28,24,7,.55f,.15f,.5f,1.05f,0x66302446);}
    public static GlassStyle clear(){return new GlassStyle(24,5,12,.8f,.3f,1.4f,1.05f,0x12FFFFFF);}
    public GlassStyle withOptics(float blur,float refraction,float rim,float bloom,float chromatic){return new GlassStyle(corner,blur,refraction,rim,bloom,chromatic,saturation,tint);}
    public GlassStyle withTint(int color){return new GlassStyle(corner,blur,refraction,rim,bloom,chromatic,saturation,color);}
}
