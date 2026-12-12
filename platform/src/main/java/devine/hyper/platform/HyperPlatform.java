package devine.hyper.platform;
import java.io.*;
import android.os.Build;

/** Explicitly distinguishes static evidence from runtime availability. */
public final class HyperPlatform {
    private HyperPlatform(){}
    public static String report(){StringBuilder s=new StringBuilder("Android API "+Build.VERSION.SDK_INT+" · "+Build.MANUFACTURER+" "+Build.MODEL+"\n");
        for(String lib:new String[]{"libhyper_os_flutter.so","libhyper_surface_context.so","libhyper_os_ui_public.so"}){File found=null;for(String root:new String[]{"/system_ext/lib64/","/system/lib64/","/product/lib64/","/vendor/lib64/"}){File f=new File(root+lib);if(f.isFile()&&f.canRead()){found=f;break;}}
            s.append(lib).append(": ");if(found==null){s.append("not readable in app context\n");continue;}
            try{ElfInspector.Result r=ElfInspector.inspect(found);s.append(found).append("\n").append(r).append("\n");if(r.exports.contains("createOnlineSurfaceViewWithPosition"))s.append("surface creation export found\n");if(r.exports.contains("HyperFullDecoder_GetAbiVersion"))s.append("decoder ABI getter found\n");}catch(IOException|RuntimeException e){s.append(e.getMessage()).append("\n");}}
        return s.append("Static inspection only; native rendering not enabled.").toString();}
}
