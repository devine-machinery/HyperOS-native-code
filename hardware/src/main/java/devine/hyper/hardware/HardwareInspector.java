package devine.hyper.hardware;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Read-only fixed-path diagnostic probes. Invoke off the UI thread.
 * No privilege escalation, vendor binder calls or arbitrary path access.
 */
public final class HardwareInspector {
    private HardwareInspector() {}
    public enum Node {
        UFS_HEALTH("/sys/devices/virtual/mi_memory/mi_memory_device/ufshcd0/dump_health_desc"),
        UFS_DEVICE("/sys/devices/virtual/mi_memory/mi_memory_device/ufshcd0/dump_device_desc"),
        DISPLAY_DRM("/sys/class/drm/card0-DSI-1/panel_info"),
        DISPLAY_MI("/sys/class/mi_display/disp-DSI-0/panel_info"),
        CIT_CHOOSE_CONFIG("/odm/etc/cit_choose_config.json"),
        CIT_PARAM_CONFIG("/odm/etc/cit_param_config.json");
        public final String path;
        Node(String p){path=p;}
    }
    public enum Status { OK, UNAVAILABLE, DENIED, IO_ERROR, TOO_LARGE }
    public static final class Reading {
        public final Node node; public final Status status; public final String text;
        Reading(Node n,Status s,String t){node=n;status=s;text=t;}
    }
    public static Reading read(Node node) {
        Objects.requireNonNull(node);
        // Keep file contents local; they can contain hardware identifiers.
        try (InputStream in=new FileInputStream(node.path);
             ByteArrayOutputStream out=new ByteArrayOutputStream()) {
            byte[] buf=new byte[4096];int n;
            while((n=in.read(buf))!=-1) {
                if(out.size()+n>262144)return new Reading(node,Status.TOO_LARGE,"");
                out.write(buf,0,n);
            }
            return new Reading(node,Status.OK,new String(out.toByteArray(),StandardCharsets.UTF_8));
        } catch(SecurityException e){return new Reading(node,Status.DENIED,"");}
          catch(FileNotFoundException e){
            // Java/Android can report ENOENT and EACCES as the same exception.
            String msg=String.valueOf(e.getMessage()).toLowerCase(Locale.ROOT);
            return new Reading(node,msg.contains("eacces")||msg.contains("permission denied")?
                Status.DENIED:Status.UNAVAILABLE,"");
        } catch(IOException e){return new Reading(node,Status.IO_ERROR,"");}
    }
}
