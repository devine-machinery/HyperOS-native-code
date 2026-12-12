package devine.hyper.glass;
import devine.hyper.platform.ElfInspector;
import java.io.*;
import java.util.Arrays;
public class HostTest {
  static void check(boolean b,String m){if(!b)throw new AssertionError(m);System.out.println("PASS "+m);}
  public static void main(String[] args)throws Exception{
    GlassStyle s=GlassStyle.softLight();check(s.corner==28&&s.blur==18,"glass preset");
    check(s.withOptics(100,-3,2,-1,20).blur==64,"material bounds");
    try{new GlassStyle(Float.NaN,0,0,0,0,0,0,0);throw new AssertionError();}catch(IllegalArgumentException ok){System.out.println("PASS non-finite rejected");}
    int[] solid=new int[63];Arrays.fill(solid,0xffab1743);BoxBlur.apply(solid,new int[63],9,7,9);check(Arrays.stream(solid).allMatch(c->c==0xffab1743),"constant image invariant");
    int[] impulse={0xff000000,0xffffffff,0xff000000};BoxBlur.apply(impulse,new int[3],3,1,1);check(Arrays.equals(impulse,new int[]{0xff555555,0xff555555,0xff555555}),"box blur impulse");
    if(args.length>=3){ElfInspector.Result a=ElfInspector.inspect(new File(args[0])),b=ElfInspector.inspect(new File(args[1])),c=ElfInspector.inspect(new File(args[2]));check(a.hasFlutterInterface()&&a.flutterSlots()==79,"system engine ABI: "+a);check(b.hasFlutterInterface()&&b.flutterSlots()==80,"weather engine ABI: "+b);check(c.exports.contains("createOnlineSurfaceViewWithPosition")&&c.exports.contains("HyperFullDecoder_GetAbiVersion"),"surface exports");}
    File malformed=File.createTempFile("invalid-elf",".tmp");try{try(FileOutputStream f=new FileOutputStream(malformed)){f.write(new byte[64]);}try{ElfInspector.inspect(malformed);throw new AssertionError();}catch(IOException ok){System.out.println("PASS invalid ELF rejected");}}finally{malformed.delete();}
  }
}
