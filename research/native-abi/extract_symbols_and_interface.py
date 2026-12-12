import struct,lzma,subprocess,pathlib,re
out=pathlib.Path('/mnt/data/HyperOS_Native_ABI')
paths={'system_flutter':'/mnt/data/libhyper_os_flutter.so','weather_flutter':'/tmp/weather/lib/arm64-v8a/libhyper_os_flutter.so','surface':'/mnt/data/libhyper_surface_context.so'}
def run(*a):return subprocess.check_output(a,text=True,errors='replace')
out.mkdir(parents=True,exist_ok=True)
for k,p in paths.items():
 b=pathlib.Path(p).read_bytes(); s=struct.unpack_from('<Q',b,40)[0]; es,n,si=struct.unpack_from('<HHH',b,58); ss=[struct.unpack_from('<IIQQQQIIQQ',b,s+i*es) for i in range(n)]; st=ss[si]; names=b[st[4]:st[4]+st[5]]; sec={names[x[0]:].split(b'\0')[0].decode():x for x in ss}; d=sec['.gnu_debugdata']; debug=out/(k+'.debug.elf');debug.write_bytes(lzma.decompress(b[d[4]:d[4]+d[5]])); sym=run('nm','-S','-n','-C','--defined-only',str(debug)); (out/(k+'.symbols.txt')).write_text(sym); (out/(k+'.dynamic.txt')).write_text(run('nm','-D','-S','-C',p)); (out/(k+'.elf.txt')).write_text(run('readelf','-hSWdnl',p)); print(k,'symbol lines',len(sym.splitlines()));
 if 'flutter' in k:
  m=re.search(r'^([0-9a-f]+)\s+([0-9a-f]+)\s+\w HYPER_FLUTTER_INTERFACE$',run('nm','-D','-S',p),re.M); addr,size=[int(x,16) for x in m.groups()]; section=next(x for x in ss if x[3]<=addr<x[3]+x[5] and x[1]!=8); off=section[4]+addr-section[3]; syms={int(m.group(1),16):m.group(2) for l in sym.splitlines() if (m:=re.match(r'^([0-9a-f]+)\s+(?:[0-9a-f]+\s+)?\w\s+(.+)$',l))}; lines=[]
  for i in range(size//8):
   v=struct.unpack_from('<Q',b,off+8*i)[0]; lines.append(f'{i}\t0x{i*8:x}\t0x{v:x}\t{syms.get(v,"")}')
  (out/(k+'.interface.tsv')).write_text('slot\toffset\traw_value\tsymbol\n'+'\n'.join(lines)+'\n');print(k, size, '\n'.join(lines[:10]))
