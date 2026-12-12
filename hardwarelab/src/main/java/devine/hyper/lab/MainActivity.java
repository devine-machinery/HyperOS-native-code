package devine.hyper.lab;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.hardware.camera2.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import devine.hyper.glass.*;
import devine.hyper.hardware.*;
import devine.hyper.platform.HyperPlatform;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;

public final class MainActivity extends Activity {
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Handler timer=new Handler(Looper.getMainLooper());
    private GlassHost host;private LinearLayout root,body,nav;private ScrollView scroll;
    private final ArrayList<GlassPanel> panels=new ArrayList<>();
    private TextView batteryText,overviewText,thermalText,backendText;private int selected=0;private boolean active;
    private boolean dark=false;private String probeInfo="Оригинальный шейдер ещё не проверен";private Bitmap sample;
    private final int WHITE=0xfff7f1ff,MUTED=0xffd0c8e4,ACCENT=0xffd1baff;
    @Override public void onCreate(Bundle b){
        super.onCreate(b);getWindow().setStatusBarColor(Color.TRANSPARENT);getWindow().setNavigationBarColor(Color.TRANSPARENT);
        host=new GlassHost(this);host.setCaptureScale(.35f);setContentView(host);
        host.scene().addView(new Backdrop(this),new FrameLayout.LayoutParams(-1,-1));
        root=new LinearLayout(this);root.setOrientation(1);host.overlay().addView(root,new FrameLayout.LayoutParams(-1,-1));
        root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(dp(18),i.getSystemWindowInsetTop()+dp(8),dp(18),i.getSystemWindowInsetBottom()+dp(10));return i;});
        TextView eyebrow=text("DEVINE MACHINERY   /   HARDWARE",12,ACCENT,true);root.addView(eyebrow);
        root.addView(text("Hardware Lab",35,WHITE,true));
        root.addView(text(Build.MANUFACTURER+" "+Build.MODEL+"  ·  Android "+Build.VERSION.RELEASE,14,MUTED,false));
        scroll=new ScrollView(this);scroll.setClipToPadding(false);scroll.setFillViewport(false);LinearLayout.LayoutParams sc=new LinearLayout.LayoutParams(-1,0,1);sc.topMargin=dp(12);root.addView(scroll,sc);
        body=new LinearLayout(this);body.setOrientation(1);body.setPadding(0,0,0,dp(12));scroll.addView(body,new ScrollView.LayoutParams(-1,-2));
        GlassPanel bar=new GlassPanel(this);bar.setStyle(GlassStyle.softLight());root.addView(bar,new LinearLayout.LayoutParams(-1,dp(65)));nav=new LinearLayout(this);nav.setGravity(Gravity.CENTER);bar.addView(nav,new FrameLayout.LayoutParams(-1,-1));
        String[] names={"Обзор","Батарея","Железо","Glass"};for(int i=0;i<names.length;i++){final int tab=i;TextView v=text(names[i],13,WHITE,true);v.setGravity(Gravity.CENTER);v.setClickable(true);v.setPadding(dp(4),dp(14),dp(4),dp(14));nav.addView(v,new LinearLayout.LayoutParams(0,-1,1));v.setOnClickListener(x->show(tab));}
        scroll.getViewTreeObserver().addOnScrollChangedListener(()->{for(GlassPanel p:panels)p.invalidate();});
        show(0);root.requestApplyInsets();
    }
    @Override protected void onResume(){super.onResume();active=true;timer.removeCallbacks(tick);timer.post(tick);}
    @Override protected void onPause(){active=false;timer.removeCallbacks(tick);super.onPause();}
    @Override protected void onDestroy(){worker.shutdownNow();timer.removeCallbacksAndMessages(null);super.onDestroy();}
    private final Runnable tick=new Runnable(){public void run(){if(!active)return;refreshLive();timer.postDelayed(this,1500);}};
    private void show(int n){selected=n;body.removeAllViews();panels.clear();batteryText=overviewText=thermalText=backendText=null;
        for(int i=0;i<nav.getChildCount();i++){TextView v=(TextView)nav.getChildAt(i);v.setTextColor(i==n?0xffead9ff:MUTED);GradientDrawable bg=new GradientDrawable();bg.setCornerRadius(dp(19));bg.setColor(i==n?0x35ffffff:0x00ffffff);v.setBackground(bg);}
        if(n==0)overview();else if(n==1)battery();else if(n==2)hardware();else glass();
        scroll.scrollTo(0,0);host.refresh();refreshLive();
    }
    private void overview(){
        LinearLayout c=card("УСТРОЙСТВО",Build.MODEL);c.addView(text(Build.DEVICE+"  ·  "+Build.HARDWARE,15,MUTED,false));
        if(Build.VERSION.SDK_INT>=31)c.addView(text(Build.SOC_MANUFACTURER+" "+Build.SOC_MODEL,17,WHITE,true));
        c.addView(text("API "+Build.VERSION.SDK_INT+"  ·  "+String.join(", ",Build.SUPPORTED_ABIS),14,MUTED,false));
        LinearLayout mem=card("СИСТЕМА","Ресурсы");overviewText=text("",18,WHITE,false);mem.addView(overviewText);thermalText=text("",14,MUTED,false);mem.addView(thermalText);
        LinearLayout info=card("ДИАГНОСТИКА","HyperOS Platform");info.addView(text("Нативный ABI и доступность системных библиотек — только чтение.",14,MUTED,false));
        button(info,"Проверить нативный ABI",()->async(info,"Проверяю…",()->HyperPlatform.report()));
        LinearLayout g=card("ГРАФИКА","Devine Glass");backendText=text("Проверка рендерера…",14,MUTED,false);g.addView(backendText);button(g,"Открыть лабораторию стекла",()->show(3));
    }
    private void battery(){
        LinearLayout c=card("АККУМУЛЯТОР","Телеметрия");batteryText=text("",19,WHITE,false);c.addView(batteryText);
        LinearLayout soh=card("CIT / SOH","Калькулятор двух ячеек");soh.addView(text("Не измеряет износ автоматически. Введи реальные значения fuel gauge, если они доступны.",13,MUTED,false));
        EditText first=field(soh,"SOH FG1, %");EditText second=field(soh,"SOH FG2, %");EditText cap1=field(soh,"Ёмкость FG1");EditText cap2=field(soh,"Ёмкость FG2");TextView result=text("Нет входных данных",18,WHITE,true);soh.addView(result);
        button(soh,"Рассчитать",()->{try{int value=BatteryHealth.calculate(null,Integer.parseInt(first.getText().toString()),Integer.parseInt(second.getText().toString()),"1","1",Float.parseFloat(cap1.getText().toString()),Float.parseFloat(cap2.getText().toString()));result.setText(value<0?"Недопустимые данные":"SOH по модели CIT: "+value+"%");}catch(RuntimeException e){result.setText("Заполни все четыре поля");}});
    }
    private void hardware(){
        LinearLayout ufs=card("НАКОПИТЕЛЬ","UFS Health");ufs.addView(text("Заводские A/B life codes — интервалы использованного ресурса, не точное здоровье.",13,MUTED,false));
        button(ufs,"Прочитать UFS-узлы",()->async(ufs,"Чтение…",()->nodes(HardwareInspector.Node.UFS_HEALTH,HardwareInspector.Node.UFS_DEVICE)));
        EditText hex=field(ufs,"Код UFS (hex, например 02)");hex.setInputType(android.text.InputType.TYPE_CLASS_TEXT);TextView decoded=text("",16,WHITE,true);ufs.addView(decoded);button(ufs,"Декодировать",()->{StorageHealth.Estimate e=StorageHealth.decodeHex(hex.getText().toString());decoded.setText(e.state==StorageHealth.State.RANGE?e.lowerUsedPercent+"–"+e.upperUsedPercent+"% использовано":e.state==StorageHealth.State.EXCEEDED?"Ресурс превышен":"Нет достоверного значения");});
        LinearLayout cam=card("КАМЕРЫ","Camera2");button(cam,"Список камер",()->async(cam,"Чтение…",this::cameras));
        LinearLayout sensors=card("ДАТЧИКИ","Sensor inventory");button(sensors,"Список сенсоров",()->async(sensors,"Чтение…",this::sensors));
        LinearLayout display=card("ДИСПЛЕЙ","Панель");android.util.DisplayMetrics dm=getResources().getDisplayMetrics();display.addView(text(dm.widthPixels+" × "+dm.heightPixels+" px · "+dm.densityDpi+" dpi",16,WHITE,false));button(display,"Проверить panel_info",()->async(display,"Чтение…",()->nodes(HardwareInspector.Node.DISPLAY_DRM,HardwareInspector.Node.DISPLAY_MI)));
        LinearLayout cpu=card("CPU","Частоты кластеров");button(cpu,"Прочитать текущие частоты",()->async(cpu,"Чтение…",this::frequencies));
    }
    private void glass(){
        LinearLayout c=card("MATERIAL ENGINE","Soft Glass");backendText=text("Совместимый backend — не оригинальный Impeller",14,MUTED,false);c.addView(backendText);
        Switch toggle=new Switch(this);toggle.setText("Тёмный материал");toggle.setTextColor(WHITE);toggle.setChecked(dark);c.addView(toggle);toggle.setOnCheckedChangeListener((v,b)->{dark=b;for(GlassPanel p:panels)p.setStyle(dark?GlassStyle.dark():GlassStyle.softLight());host.refresh();});
        LinearLayout p=card("XIAOMI / ORIGINAL PASS","Press Light");p.addView(text("Неизменённый GLSL из твоей прошивки. Оригинальный световой проход и двухпроходный тест SDF + оптики. FP32-адаптация при отсутствии FP16.",14,MUTED,false));TextView status=text(probeInfo,12,MUTED,false);p.addView(status);
        ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.FIT_CENTER);if(sample!=null)image.setImageBitmap(sample);p.addView(image,new LinearLayout.LayoutParams(-1,dp(165)));
        button(p,"Проверить системный Flutter Engine",()->runProbe(null,status,image));button(p,"Импортировать libhyper_os_flutter.so",()->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("*/*");startActivityForResult(i,72);});
        LinearLayout abi=card("RESEARCH","Нативный HyperMaterial");abi.addView(text("initGlass V1–V7 · 60 shader records · 320-byte filter\nТест оригинальных шейдеров на локальном EGL; полная интеграция Impeller/Vulkan ещё не выполнена.",14,MUTED,false));
    }
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==72&&result==RESULT_OK&&data!=null&&data.getData()!=null){probeInfo="Проверяю импортированный шейдер…";show(3);runProbe(data.getData(),null,null);}}
    private void runProbe(android.net.Uri uri,TextView status,ImageView image){probeInfo="Проверяю оригинальный GLSL…";if(status!=null)status.setText(probeInfo);worker.execute(()->{OriginalGlassProbe.Result result=null;String info;try{result=OriginalGlassProbe.run(this,uri);info=result.info;}catch(Exception e){info="Недоступно: "+e.getMessage();}final OriginalGlassProbe.Result r=result;final String msg=info;runOnUiThread(()->{if(isDestroyed())return;probeInfo=msg;if(r!=null)sample=r.bitmap;if(selected==3)show(3);});});}
    private void refreshLive(){
        if(overviewText!=null){ActivityManager am=getSystemService(ActivityManager.class);ActivityManager.MemoryInfo m=new ActivityManager.MemoryInfo();am.getMemoryInfo(m);overviewText.setText("RAM  "+fmtGiB(m.totalMem-m.availMem)+" / "+fmtGiB(m.totalMem)+" GiB\nCPU  "+Runtime.getRuntime().availableProcessors()+" доступных JVM ядер");}
        if(thermalText!=null){PowerManager p=getSystemService(PowerManager.class);thermalText.setText(Build.VERSION.SDK_INT>=29?"Thermal status: "+thermal(p.getCurrentThermalStatus()):"Thermal API недоступен");}
        if(batteryText!=null){Intent i=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));BatteryManager b=getSystemService(BatteryManager.class);if(i==null||b==null){batteryText.setText("Нет данных");}else{
            int level=i.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),scale=i.getIntExtra(BatteryManager.EXTRA_SCALE,-1),temp=i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,Integer.MIN_VALUE),mv=i.getIntExtra(BatteryManager.EXTRA_VOLTAGE,-1);
            long current=b.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW),counter=b.getLongProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER);
            batteryText.setText((level>=0&&scale>0?Math.round(level*100f/scale)+"%":"—")+"\nТемпература: "+(temp==Integer.MIN_VALUE?"—":String.format(Locale.ROOT,"%.1f °C",temp/10f))+"\nНапряжение: "+(mv>0?String.format(Locale.ROOT,"%.3f V",mv/1000f):"—")+"\nТок: "+(current==Long.MIN_VALUE?"—":String.format(Locale.ROOT,"%+.0f mA",current/1000.0))+"\nCharge counter: "+(counter==Long.MIN_VALUE?"—":String.format(Locale.ROOT,"%.0f mAh",counter/1000.0))+"\nCharge counter не является SOH.");}}
        if(backendText!=null&&!panels.isEmpty())backendText.setText("Интерфейс: "+panels.get(0).getBackend()+"\nЗахватов фона: "+host.captureCount()+"\n"+panels.get(0).getShaderError());
    }
    private static String thermal(int x){String[] s={"NONE","LIGHT","MODERATE","SEVERE","CRITICAL","EMERGENCY","SHUTDOWN"};return x>=0&&x<s.length?s[x]:"UNKNOWN";}
    private static String fmtGiB(long bytes){return String.format(Locale.ROOT,"%.2f",bytes/1073741824.0);}
    private String nodes(HardwareInspector.Node... list){StringBuilder s=new StringBuilder();for(HardwareInspector.Node n:list){HardwareInspector.Reading r=HardwareInspector.read(n);s.append(n.name()).append(" · ").append(r.status).append('\n');if(r.status==HardwareInspector.Status.OK){String v=r.text;s.append(v.substring(0,Math.min(v.length(),3500))).append('\n');}}return s.append("Локальная диагностика. Перед публикацией проверь аппаратные идентификаторы.").toString();}
    private String cameras()throws Exception{CameraManager m=getSystemService(CameraManager.class);StringBuilder s=new StringBuilder();for(String id:m.getCameraIdList()){CameraCharacteristics c=m.getCameraCharacteristics(id);Integer facing=c.get(CameraCharacteristics.LENS_FACING);s.append("ID ").append(id).append(" · ").append(facing==null?"unknown":facing==CameraCharacteristics.LENS_FACING_BACK?"back":facing==CameraCharacteristics.LENS_FACING_FRONT?"front":"external").append('\n');s.append("Focal lengths mm: ").append(Arrays.toString(c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS))).append('\n');s.append("Sensor: ").append(c.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE)).append('\n');if(Build.VERSION.SDK_INT>=28)s.append("Physical IDs: ").append(c.getPhysicalCameraIds()).append('\n');}return s.length()==0?"Нет доступных камер":s.toString();}
    private String sensors(){SensorManager m=getSystemService(SensorManager.class);StringBuilder s=new StringBuilder();for(Sensor a:m.getSensorList(Sensor.TYPE_ALL))s.append(a.getName()).append(" · ").append(a.getVendor()).append(" · type ").append(a.getType()).append('\n');return s.toString();}
    private String frequencies(){StringBuilder s=new StringBuilder();for(int i=0;i<32;i++){File f=new File("/sys/devices/system/cpu/cpu"+i+"/cpufreq/scaling_cur_freq");try(BufferedReader r=new BufferedReader(new FileReader(f))){String value=r.readLine();if(value!=null)s.append("CPU ").append(i).append(": ").append(value).append(" kHz\n");}catch(IOException|SecurityException ignored){}}return s.length()==0?"Узлы частот недоступны обычному приложению":s.toString();}
    private interface Query{String run()throws Exception;}
    private void async(LinearLayout card,String waiting,Query q){TextView output=text(waiting,13,MUTED,false);card.addView(output);worker.execute(()->{String v;try{v=q.run();}catch(Exception e){v="Недоступно: "+e.getMessage();}final String result=v;runOnUiThread(()->{if(!isDestroyed()){output.setText(result);host.refresh();}});});}
    private LinearLayout card(String kicker,String title){GlassPanel p=new GlassPanel(this);p.setStyle(dark?GlassStyle.dark():GlassStyle.softLight());LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(13);body.addView(p,lp);panels.add(p);LinearLayout c=new LinearLayout(this);c.setOrientation(1);c.setPadding(dp(19),dp(15),dp(19),dp(18));p.addView(c,new FrameLayout.LayoutParams(-1,-2));c.addView(text(kicker,11,ACCENT,true));c.addView(text(title,25,WHITE,true));return c;}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,dp(3),0,dp(5));if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private EditText field(LinearLayout p,String hint){EditText e=new EditText(this);e.setSingleLine();e.setTextColor(WHITE);e.setHintTextColor(MUTED);e.setHint(hint);e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);p.addView(e,new LinearLayout.LayoutParams(-1,dp(49)));return e;}
    private void button(LinearLayout p,String title,Runnable fn){TextView b=text(title,14,WHITE,true);b.setGravity(Gravity.CENTER);b.setClickable(true);b.setFocusable(true);GradientDrawable bg=new GradientDrawable();bg.setColor(0x35ffffff);bg.setCornerRadius(dp(18));bg.setStroke(dp(1),0x38ffffff);b.setBackground(bg);LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(-1,dp(49));l.topMargin=dp(9);p.addView(b,l);b.setOnClickListener(v->fn.run());}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private static final class Backdrop extends View {
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);Backdrop(Context c){super(c);}
        @Override protected void onDraw(Canvas c){float w=getWidth(),h=getHeight();if(w<1||h<1)return;p.setShader(new LinearGradient(0,0,w,h,new int[]{0xff111a35,0xff483957,0xff604856,0xff1a3348},new float[]{0,.38f,.65f,1},Shader.TileMode.CLAMP));c.drawPaint(p);orb(c,w*.9f,h*.18f,w*.7f,0xff856abb);orb(c,w*.1f,h*.56f,w*.77f,0xff577ca5);orb(c,w*.92f,h*.85f,w*.5f,0xffa3688e);p.setShader(null);}
        void orb(Canvas c,float x,float y,float r,int color){p.setShader(new RadialGradient(x,y,r,new int[]{color,color&0xffffff},null,Shader.TileMode.CLAMP));c.drawCircle(x,y,r,p);}
    }
}
