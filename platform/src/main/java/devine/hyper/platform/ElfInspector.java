package devine.hyper.platform;

import java.io.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Read-only ELF64 LE AArch64 symbol inspection. Never loads or executes a library. */
public final class ElfInspector {
    private ElfInspector(){}
    public static final class Result {
        public final long interfaceBytes,declaredBytes;
        public final Set<String> exports;
        Result(long size,long declared,Set<String> names){interfaceBytes=size;declaredBytes=declared;exports=Collections.unmodifiableSet(names);}
        public boolean hasFlutterInterface(){return interfaceBytes>=8&&interfaceBytes==declaredBytes&&interfaceBytes%8==0;}
        public long flutterSlots(){return hasFlutterInterface()?interfaceBytes/8-1:0;}
        @Override public String toString(){return "HYPER_FLUTTER_INTERFACE size="+interfaceBytes+", header="+declaredBytes+", function slots="+flutterSlots()+", dynamic exports="+exports.size();}
    }
    private static ByteBuffer read(RandomAccessFile f,long off,int n)throws IOException{if(off<0||n<0||off>f.length()||n>f.length()-off)throw new IOException("ELF range out of bounds");byte[] b=new byte[n];f.seek(off);f.readFully(b);return ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN);}
    private static final class Section {int type,link;long addr,off,size,entry;Section(ByteBuffer b){type=b.getInt(4);addr=b.getLong(16);off=b.getLong(24);size=b.getLong(32);link=b.getInt(40);entry=b.getLong(56);}}
    public static Result inspect(File file)throws IOException {
        try(RandomAccessFile f=new RandomAccessFile(file,"r")){
            ByteBuffer h=read(f,0,64);if(h.getInt(0)!=0x464c457f||h.get(4)!=2||h.get(5)!=1||Short.toUnsignedInt(h.getShort(18))!=183)throw new IOException("Expected ELF64 little-endian AArch64");
            long shoff=h.getLong(40);int stride=Short.toUnsignedInt(h.getShort(58)),count=Short.toUnsignedInt(h.getShort(60));if(stride<64||count<1||count>4096)throw new IOException("Unsupported ELF section table");
            Section[] s=new Section[count];for(int i=0;i<count;i++)s[i]=new Section(read(f,Math.addExact(shoff,(long)i*stride),64));
            long size=0,declared=0;Set<String> exports=new TreeSet<>();
            for(Section sec:s){if(sec.type!=11)continue;if(sec.link<0||sec.link>=count||sec.entry<24||sec.size<0||sec.size/sec.entry>200000)throw new IOException("Invalid DYNSYM");Section str=s[sec.link];if(str.size<0||str.size>32*1024*1024)throw new IOException("Invalid string table");byte[] names=read(f,str.off,(int)str.size).array();
                for(long i=0;i<sec.size/sec.entry;i++){ByteBuffer sym=read(f,Math.addExact(sec.off,i*sec.entry),24);int no=sym.getInt(0),info=Byte.toUnsignedInt(sym.get(4)),ndx=Short.toUnsignedInt(sym.getShort(6));if(ndx==0||(info>>>4)==0||no<0||no>=names.length)continue;int end=no;while(end<names.length&&names[end]!=0&&end-no<4096)end++;if(end==names.length||end-no>=4096)continue;String name=new String(names,no,end-no,StandardCharsets.UTF_8);exports.add(name);
                    if(name.equals("HYPER_FLUTTER_INTERFACE")){size=sym.getLong(16);if(ndx<count){Section owner=s[ndx];long delta=sym.getLong(8)-owner.addr;if(delta>=0&&owner.size>=8&&delta<=owner.size-8)declared=read(f,Math.addExact(owner.off,delta),8).getLong(0);}}
                }
            }
            return new Result(size,declared,exports);
        }catch(ArithmeticException e){throw new IOException("ELF arithmetic overflow",e);}
    }
}
