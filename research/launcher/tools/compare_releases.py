import zipfile,glob,os,lzma,subprocess,re,collections,json
from pathlib import Path
D=Path('/tmp/launchdiff')
z={v:zipfile.ZipFile(glob.glob('/mnt/data/*RELEASE-8.01.03.'+v+'-*.apk')[0]) for v in ['311','338','1029']}
for v,f in z.items():
 p=D/v;p.mkdir(exist_ok=True,parents=True)
 print(v,os.path.getsize(f.filename),len(f.namelist()))
 for n in f.namelist():
  if n.endswith('.so'):
   q=p/Path(n).name;q.write_bytes(f.read(n));print(n,q.stat().st_size)
   s=q.with_suffix('.xz');r=subprocess.run(['objcopy','--dump-section','.gnu_debugdata='+str(s),str(q),'/tmp/launchdiff/dummy'],capture_output=True)
   if not s.exists():
    out=subprocess.check_output(['readelf','-SW',str(q)],text=True);m=re.search(r'\.gnu_debugdata\s+\S+\s+\S+\s+([0-9a-f]+)\s+([0-9a-f]+)',out)
    if m: s.write_bytes(q.read_bytes()[int(m[1],16):int(m[1],16)+int(m[2],16)])
   if s.exists():
    dbg=q.with_suffix('.debug');dbg.write_bytes(lzma.decompress(s.read_bytes())); sy=subprocess.check_output(['readelf','-Ws',str(dbg)],text=True);q.with_suffix('.sym').write_text(sy);print('symbols',len(sy.splitlines()))
   with open(q.with_suffix('.str'),'w') as o:subprocess.run(['strings','-a','-n','6',str(q)],stdout=o)
  elif re.search('pubspec.lock|build.info|build_info',n,re.I):
   print(n, f.read(n)[:350]);(p/Path(n).name).write_bytes(f.read(n))
for a,b in [('311','1029'),('338','1029')]:
 x={i.filename:i for i in z[a].infolist()};y={i.filename:i for i in z[b].infolist()}; print(a,b,'added',sorted(y.keys()-x.keys()),'removed',sorted(x.keys()-y.keys()),'changed', [k for k in x.keys()&y.keys() if x[k].CRC!=y[k].CRC])
