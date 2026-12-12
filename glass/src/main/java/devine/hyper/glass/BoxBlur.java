package devine.hyper.glass;

/** O(w*h) separable, clamped RGB blur for opaque backdrop snapshots. */
final class BoxBlur {
    private BoxBlur(){}
    static void apply(int[] pixels,int[] scratch,int w,int h,int radius){
        if(w<1||h<1||pixels.length<w*h||scratch.length<w*h||pixels==scratch)throw new IllegalArgumentException("bad buffers");
        if(radius<=0)return; int r=Math.min(radius,64), n=2*r+1;
        for(int y=0;y<h;y++){
            int base=y*w, sr=0,sg=0,sb=0;
            for(int i=-r;i<=r;i++){int c=pixels[base+clamp(i,w)];sr+=(c>>>16)&255;sg+=(c>>>8)&255;sb+=c&255;}
            for(int x=0;x<w;x++){scratch[base+x]=0xff000000|((sr/n)<<16)|((sg/n)<<8)|(sb/n);int a=pixels[base+clamp(x-r,w)],b=pixels[base+clamp(x+r+1,w)];sr+=((b>>>16)&255)-((a>>>16)&255);sg+=((b>>>8)&255)-((a>>>8)&255);sb+=(b&255)-(a&255);}
        }
        for(int x=0;x<w;x++){
            int sr=0,sg=0,sb=0;
            for(int i=-r;i<=r;i++){int c=scratch[clamp(i,h)*w+x];sr+=(c>>>16)&255;sg+=(c>>>8)&255;sb+=c&255;}
            for(int y=0;y<h;y++){pixels[y*w+x]=0xff000000|((sr/n)<<16)|((sg/n)<<8)|(sb/n);int a=scratch[clamp(y-r,h)*w+x],b=scratch[clamp(y+r+1,h)*w+x];sr+=((b>>>16)&255)-((a>>>16)&255);sg+=((b>>>8)&255)-((a>>>8)&255);sb+=(b&255)-(a&255);}
        }
    }
    private static int clamp(int x,int n){return Math.max(0,Math.min(n-1,x));}
}
