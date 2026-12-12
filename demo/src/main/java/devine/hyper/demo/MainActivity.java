package devine.hyper.demo;

import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import devine.hyper.glass.*;
import devine.hyper.platform.HyperPlatform;

public final class MainActivity extends Activity {
    private GlassHost host; private GlassPanel card,footer; private TextView status;
    private float blur=18,refraction=8,rim=.7f,bloom=.28f,chroma=.8f; private int tint=0x24FFFFFF;
    private final java.util.concurrent.ExecutorService worker=java.util.concurrent.Executors.newSingleThreadExecutor();
    @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(Color.TRANSPARENT);getWindow().setNavigationBarColor(Color.TRANSPARENT);host=new GlassHost(this);host.setCaptureScale(.35f);setContentView(host);host.scene().addView(new Backdrop(this),new FrameLayout.LayoutParams(-1,-1));
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setClipToPadding(false);host.overlay().addView(scroll,new FrameLayout.LayoutParams(-1,-1));LinearLayout column=new LinearLayout(this);column.setOrientation(1);column.setPadding(dp(20),dp(40),dp(20),dp(40));scroll.addView(column,new ScrollView.LayoutParams(-1,-2));
        if(Build.VERSION.SDK_INT>=30)scroll.setOnApplyWindowInsetsListener((v,insets)->{InsetsCompat.apply(column,insets,dp(20),dp(24));return insets;});
        column.addView(text("DEVINE / MATERIALS",13,true));column.addView(text("Soft Glass",42,true));column.addView(text("Independent GPU material · Native ABI Lab",15,false));
        card=new GlassPanel(this);LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,dp(168));cp.topMargin=dp(18);cp.bottomMargin=dp(16);column.addView(card,cp);LinearLayout contents=new LinearLayout(this);contents.setOrientation(1);contents.setGravity(Gravity.CENTER_VERTICAL);contents.setPadding(dp(22),dp(16),dp(22),dp(16));card.addView(contents,new FrameLayout.LayoutParams(-1,-1));contents.addView(text("Atmosphere",32,true));contents.addView(text("Refraction · frosted glass · rim light",14,false));card.setClickable(true);card.setOnClickListener(v->Toast.makeText(this,card.getBackend(),Toast.LENGTH_SHORT).show());
        footer=new GlassPanel(this);column.addView(footer,new LinearLayout.LayoutParams(-1,-2));LinearLayout controls=new LinearLayout(this);controls.setPadding(dp(18),dp(12),dp(18),dp(18));controls.setOrientation(1);footer.addView(controls,new FrameLayout.LayoutParams(-1,-2));controls.addView(text("Material controls",20,true));
        slider(controls,"Blur",64,18,n->{blur=n;apply();});slider(controls,"Refraction",40,8,n->{refraction=n;apply();});slider(controls,"Rim light",100,70,n->{rim=n/100f;apply();});slider(controls,"Bloom",100,28,n->{bloom=n/100f;apply();});slider(controls,"Chromatic dispersion",40,8,n->{chroma=n/10f;apply();});
        LinearLayout row=new LinearLayout(this);controls.addView(row);button(row,"Light",()->{tint=0x24FFFFFF;apply();});button(row,"Dark",()->{tint=0x66302446;apply();});button(row,"Clear",()->{tint=0x12FFFFFF;apply();});
        Switch software=new Switch(this);software.setText("Force CPU fallback");software.setTextColor(Color.WHITE);controls.addView(software);software.setOnCheckedChangeListener((v,on)->host.setForceSoftware(on));
        Switch live=new Switch(this);live.setText("Live backdrop capture (24 FPS cap)");live.setTextColor(Color.WHITE);controls.addView(live);live.setOnCheckedChangeListener((v,on)->host.setLiveRefresh(on,24));
        status=text("Backend: waiting for first frame",12,false);column.addView(status);Button abi=new Button(this);abi.setAllCaps(false);abi.setText("Inspect Xiaomi native ABI");column.addView(abi);abi.setOnClickListener(v->{abi.setEnabled(false);worker.execute(()->{String report=HyperPlatform.report();runOnUiThread(()->{if(isDestroyed())return;abi.setEnabled(true);new android.app.AlertDialog.Builder(this).setTitle("Native ABI · read only").setMessage(report).setPositiveButton("OK",null).show();});});});
        scroll.getViewTreeObserver().addOnScrollChangedListener(()->{card.invalidate();footer.invalidate();});apply();host.postDelayed(new Runnable(){public void run(){if(isDestroyed())return;status.setText("Backend: "+card.getBackend()+" · captures "+host.captureCount()+"\n"+host.lastCaptureError()+" "+card.getShaderError());host.postDelayed(this,700);}},500);
    }
    private void apply(){GlassStyle s=new GlassStyle(28,blur,refraction,rim,bloom,chroma,1.15f,tint);card.setStyle(s);footer.setStyle(s);}
    private TextView text(String s,int size,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(0xfffaf3ff);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private interface Change{void set(int n);}
    private void slider(LinearLayout parent,String name,int max,int value,Change fn){TextView title=text(name+" · "+value,14,false);parent.addView(title);SeekBar bar=new SeekBar(this);bar.setMax(max);bar.setProgress(value);parent.addView(bar);bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int n,boolean user){title.setText(name+" · "+n);fn.set(n);}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});}
    private void button(LinearLayout row,String name,Runnable action){Button b=new Button(this);b.setText(name);b.setAllCaps(false);row.addView(b,new LinearLayout.LayoutParams(0,-2,1));b.setOnClickListener(v->action.run());}
    private int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
    @Override protected void onDestroy(){worker.shutdownNow();super.onDestroy();}
    private static final class InsetsCompat{static void apply(View v,WindowInsets in,int p,int vertical){android.graphics.Insets a=in.getInsets(WindowInsets.Type.systemBars());v.setPadding(p,vertical+a.top,p,vertical+a.bottom);}}
    private static final class Backdrop extends View {
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);Backdrop(Context c){super(c);}
        @Override protected void onDraw(Canvas c){float w=getWidth(),h=getHeight();paint.setShader(new LinearGradient(0,0,w,h,new int[]{0xff222f67,0xff77578d,0xffe6a18d,0xff2b4265},new float[]{0,.38f,.64f,1},Shader.TileMode.CLAMP));c.drawPaint(paint);
            orb(c,w*.78f,h*.23f,w*.52f,0xfffcd3b3);orb(c,w*.12f,h*.62f,w*.58f,0xff98c3f4);orb(c,w*.82f,h*.8f,w*.48f,0xffaa8de0);paint.setShader(null);paint.setColor(0x33FFFFFF);paint.setStrokeWidth(1.5f);for(int i=0;i<8;i++){Path p=new Path();p.moveTo(-w*.1f,h*(.12f+i*.12f));p.cubicTo(w*.2f,h*(.03f+i*.12f),w*.8f,h*(.25f+i*.12f),w*1.1f,h*(.09f+i*.12f));paint.setStyle(Paint.Style.STROKE);c.drawPath(p,paint);}paint.setStyle(Paint.Style.FILL);}
        void orb(Canvas c,float x,float y,float r,int color){paint.setShader(new RadialGradient(x,y,r,new int[]{color,color&0x00ffffff},null,Shader.TileMode.CLAMP));c.drawCircle(x,y,r,paint);}
    }
}
