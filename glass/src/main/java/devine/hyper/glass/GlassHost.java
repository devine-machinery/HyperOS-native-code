package devine.hyper.glass;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import java.util.ArrayList;

/** A background scene and a separate overlay. All methods run on the UI thread. */
public final class GlassHost extends FrameLayout {
    private final FrameLayout scene,overlay;
    private final ArrayList<GlassPanel> panels=new ArrayList<>();
    private Bitmap snapshot; private Canvas target; private int[] pixels,scratch;
    private boolean dirty=true, live=false, forceSoftware=false;
    private int fps=24; private float scale=.30f;
    private long lastCapture=0, generation=0; private String error="";
    private final ViewTreeObserver.OnPreDrawListener listener=()->{captureIfNeeded();return true;};
    public GlassHost(Context context){super(context);scene=new FrameLayout(context);overlay=new FrameLayout(context);addView(scene,new LayoutParams(-1,-1));addView(overlay,new LayoutParams(-1,-1));scene.setBackgroundColor(Color.rgb(38,42,58));}
    public FrameLayout scene(){return scene;}
    public FrameLayout overlay(){return overlay;}
    public void setCaptureScale(float value){if(!Float.isFinite(value))throw new IllegalArgumentException("scale");scale=Math.max(.15f,Math.min(.6f,value));refresh();}
    public void setLiveRefresh(boolean enabled,int maxFps){live=enabled;fps=Math.max(1,Math.min(60,maxFps));refresh();}
    public void setForceSoftware(boolean enabled){forceSoftware=enabled;refresh();}
    boolean usesSoftware(){return forceSoftware||Build.VERSION.SDK_INT<33||!isHardwareAccelerated();}
    public void refresh(){dirty=true;postInvalidateOnAnimation();}
    public String lastCaptureError(){return error;}
    public long captureCount(){return generation;}
    Bitmap snapshot(){return snapshot;}
    float scaleX(){return snapshot==null?1:snapshot.getWidth()/(float)Math.max(1,scene.getWidth());}
    float scaleY(){return snapshot==null?1:snapshot.getHeight()/(float)Math.max(1,scene.getHeight());}
    void attach(GlassPanel p){if(!panels.contains(p)){panels.add(p);refresh();}}
    void detach(GlassPanel p){panels.remove(p);}
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();getViewTreeObserver().addOnPreDrawListener(listener);refresh();}
    @Override protected void onDetachedFromWindow(){if(getViewTreeObserver().isAlive())getViewTreeObserver().removeOnPreDrawListener(listener);snapshot=null;target=null;pixels=null;scratch=null;dirty=true;super.onDetachedFromWindow();}
    @Override protected void onSizeChanged(int w,int h,int oldw,int oldh){super.onSizeChanged(w,h,oldw,oldh);refresh();}
    private void captureIfNeeded(){
        if(panels.isEmpty()||!isShown()||getWindowVisibility()!=View.VISIBLE||scene.getWidth()<1||scene.getHeight()<1||(!dirty&&!live))return;
        long now=SystemClock.uptimeMillis(); long interval=Math.max(1,1000/fps);
        if(!dirty&&now-lastCapture<interval){if(live)postInvalidateDelayed(interval-(now-lastCapture));return;}
        int w=Math.max(1,Math.round(scene.getWidth()*scale)),h=Math.max(1,Math.round(scene.getHeight()*scale));
        double cap=Math.min(1,Math.sqrt(220000.0/((double)w*h)));w=Math.max(1,(int)(w*cap));h=Math.max(1,(int)(h*cap));
        try{
            if(snapshot==null||snapshot.getWidth()!=w||snapshot.getHeight()!=h){snapshot=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);target=new Canvas(snapshot);pixels=null;scratch=null;}
            snapshot.eraseColor(Color.rgb(38,42,58));int saved=target.save();try{target.scale(w/(float)scene.getWidth(),h/(float)scene.getHeight());scene.draw(target);}finally{target.restoreToCount(saved);}
            if(usesSoftware()){if(pixels==null||pixels.length!=w*h){pixels=new int[w*h];scratch=new int[w*h];}snapshot.getPixels(pixels,0,w,0,0,w,h);int r=Math.max(1,Math.round(12*getResources().getDisplayMetrics().density*w/scene.getWidth()));BoxBlur.apply(pixels,scratch,w,h,r);snapshot.setPixels(pixels,0,w,0,0,w,h);}
            generation++;error="";
        }catch(RuntimeException ex){snapshot=null;target=null;error=ex.getClass().getSimpleName()+": "+ex.getMessage();}
        dirty=false;lastCapture=now;
        for(GlassPanel p:new ArrayList<>(panels))p.invalidate();
        if(live)postInvalidateDelayed(interval);
    }
    void originFor(View panel,int[] out){int[] origin=new int[2];scene.getLocationInWindow(origin);panel.getLocationInWindow(out);out[0]-=origin[0];out[1]-=origin[1];}
}
