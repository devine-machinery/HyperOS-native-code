package devine.hyper.weather;
import android.content.Context;
import android.net.Uri;
import java.io.*;
import java.util.zip.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** User-provided Xiaomi Weather 18.0.1.5-R only. No proprietary assets are bundled. */
public final class WeatherShaders {
    private static final String PREFIX="assets/flutter_assets/packages/flutter_opengl/assets/";
    private static final String[] NAMES={"bg_transmittance.glsl","bg_skylut.glsl"};
    private static final String[] HASHES={"d5fcea229ceef37f8deb98bc75e79e9965961685852e88bc7a4468bf3ebc2ae9","6632c91552288dfd2d7c461796af5f6ccf86345074289a4176fa35afb96c41c5"};
    private WeatherShaders(){}
    private static byte[] bytes(InputStream stream)throws IOException{ByteArrayOutputStream o=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;while((n=stream.read(b))!=-1){if(o.size()+n>100000)throw new IOException("Shader too large");o.write(b,0,n);}return o.toByteArray();}
    private static void validate(byte[] data,int i)throws IOException{try{if(data==null)throw new IOException("Missing "+NAMES[i]);StringBuilder h=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(data))h.append(String.format(Locale.ROOT,"%02x",b&255));if(!h.toString().equals(HASHES[i]))throw new IOException("Unexpected shader revision: "+NAMES[i]);}catch(java.security.NoSuchAlgorithmException e){throw new IOException(e);}}
    private static File dir(Context c){return new File(c.getFilesDir(),"devine-weather-shaders-v1");}
    private static void save(Context c,byte[][] a)throws IOException{for(int i=0;i<2;i++)validate(a[i],i);File d=dir(c);if(!d.isDirectory()&&!d.mkdirs())throw new IOException("Cannot create shader cache");for(int i=0;i<2;i++)try(FileOutputStream o=new FileOutputStream(new File(d,NAMES[i]))){o.write(a[i]);}}
    public static void importInstalled(Context c)throws Exception{String path=c.getPackageManager().getApplicationInfo("com.miui.weather2",0).sourceDir;byte[][] a=new byte[2][];try(ZipFile z=new ZipFile(path)){for(int i=0;i<2;i++){ZipEntry e=z.getEntry(PREFIX+NAMES[i]);if(e==null)throw new IOException("Missing "+NAMES[i]);try(InputStream in=z.getInputStream(e)){a[i]=bytes(in);}}}save(c,a);}
    public static void importApk(Context c,Uri uri)throws IOException{byte[][] a=new byte[2][];try(InputStream raw=c.getContentResolver().openInputStream(uri)){if(raw==null)throw new IOException("Cannot open APK");try(ZipInputStream z=new ZipInputStream(raw)){ZipEntry e;int found=0;while((e=z.getNextEntry())!=null){for(int i=0;i<2;i++)if(a[i]==null&&e.getName().equals(PREFIX+NAMES[i])){a[i]=bytes(z);found++;}z.closeEntry();if(found==2)break;}}}save(c,a);}
    static String read(Context c,String name)throws IOException{for(int i=0;i<2;i++)if(NAMES[i].equals(name)){try(InputStream in=new FileInputStream(new File(dir(c),name))){byte[] b=bytes(in);validate(b,i);return new String(b,StandardCharsets.UTF_8);}}throw new IOException("Unknown shader");}
    public static boolean ready(Context c){try{for(String n:NAMES)read(c,n);return true;}catch(IOException e){return false;}}
}
