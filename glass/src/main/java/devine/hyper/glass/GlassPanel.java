package devine.hyper.glass;

import android.content.Context;
import android.graphics.*;
import android.os.Build;
import android.view.View;
import android.view.ViewParent;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;

/** Glass material behind normal child views. Place in GlassHost.overlay(), never in scene(). */
public final class GlassPanel extends FrameLayout {
    private final Paint fill=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG),line=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect=new RectF(); private final int[] origin=new int[2];
    private GlassStyle style=GlassStyle.softLight(); private GlassHost host; private Object gpu;
    private boolean gpuFailed=false; private String backend="Tint only"; private String gpuError="";
    public GlassPanel(Context c){super(c);setWillNotDraw(false);setClipToOutline(true);setOutlineProvider(new ViewOutlineProvider(){@Override public void getOutline(View view,Outline out){out.setRoundRect(0,0,getWidth(),getHeight(),radius());}});}
    public void setStyle(GlassStyle value){if(value==null)throw new NullPointerException("style");style=value;invalidateOutline();invalidate();}
    public GlassStyle getStyle(){return style;}
    public String getBackend(){return backend;}
    public String getShaderError(){return gpuError;}
    private float density(){return getResources().getDisplayMetrics().density;}
    private float radius(){return Math.min(style.corner*density(),Math.min(getWidth(),getHeight())*.5f);}
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();ViewParent p=getParent();while(p instanceof View){if(p instanceof GlassHost){GlassHost candidate=(GlassHost)p;ViewParent a=getParent();while(a instanceof View&&a!=candidate.overlay()&&a!=candidate.scene())a=a.getParent();if(a==candidate.overlay()){host=candidate;host.attach(this);}break;}p=p.getParent();}}
    @Override protected void onDetachedFromWindow(){if(host!=null)host.detach(this);host=null;gpu=null;gpuFailed=false;gpuError="";fill.setShader(null);super.onDetachedFromWindow();}
    @Override protected void drawableStateChanged(){super.drawableStateChanged();invalidate();}
    @Override protected void onDraw(Canvas c){super.onDraw(c);if(getWidth()==0||getHeight()==0)return;rect.set(0,0,getWidth(),getHeight());float r=radius();fill.setShader(null);fill.setColor(Color.WHITE);fill.setAlpha(255);
        Bitmap bitmap=host==null?null:host.snapshot();boolean done=false;
        if(bitmap!=null){host.originFor(this,origin);BitmapShader source=new BitmapShader(bitmap,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);
            if(Build.VERSION.SDK_INT>=33&&c.isHardwareAccelerated()&&!host.usesSoftware()&&!gpuFailed){try{if(gpu==null)gpu=new GlassGpu33();((GlassGpu33)gpu).configure(fill,source,origin,host.scaleX(),host.scaleY(),getWidth(),getHeight(),density(),style,isPressed());c.drawRoundRect(rect,r,r,fill);done=true;backend="AGSL / GPU";}catch(RuntimeException|LinkageError e){gpuFailed=true;gpuError=e.toString();fill.setShader(null);}}
            if(!done){Matrix m=new Matrix();m.setScale(1/host.scaleX(),1/host.scaleY());m.postTranslate(-origin[0],-origin[1]);source.setLocalMatrix(m);fill.setShader(source);c.drawRoundRect(rect,r,r,fill);fill.setShader(null);fill.setColor(style.tint);c.drawRoundRect(rect,r,r,fill);backend=host.usesSoftware()?"CPU shared blur":"Snapshot + tint (GPU fallback)";done=true;}
        }
        if(!done){int a=Math.max(180,Color.alpha(style.tint));fill.setColor(Color.argb(a,Color.red(style.tint),Color.green(style.tint),Color.blue(style.tint)));c.drawRoundRect(rect,r,r,fill);backend="Tint only";}
        fill.setShader(null);line.setStyle(Paint.Style.STROKE);line.setStrokeWidth(Math.max(1,density()*.65f));line.setShader(new LinearGradient(0,0,getWidth(),getHeight(),new int[]{Color.argb((int)(180*style.rim),255,255,255),Color.argb((int)(38*style.rim),255,255,255),Color.argb((int)(95*style.rim),255,255,255)},new float[]{0,.55f,1},Shader.TileMode.CLAMP));float inset=line.getStrokeWidth()/2;rect.inset(inset,inset);c.drawRoundRect(rect,Math.max(0,r-inset),Math.max(0,r-inset),line);line.setShader(null);
    }
}
