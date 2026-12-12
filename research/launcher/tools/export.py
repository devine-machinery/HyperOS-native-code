# ARM64 export; input layout /tmp/hl/{311,338}, with .sym and .str dumps.
# Direct B/BL only, no claim of complete call graph or recovered source.
import re,collections,struct,ctypes as C,os,sys,hashlib,subprocess,pathlib
root=pathlib.Path(sys.argv[1]);out=pathlib.Path(sys.argv[2]);out.mkdir(exist_ok=True,parents=True)
lib=C.CDLL('libLLVM.so.19.1')
for n in ['TargetInfo','Target','TargetMC','Disassembler']:getattr(lib,'LLVMInitializeAArch64'+n)()
lib.LLVMCreateDisasm.argtypes=[C.c_char_p,C.c_void_p,C.c_int,C.c_void_p,C.c_void_p];lib.LLVMCreateDisasm.restype=C.c_void_p
ctx=lib.LLVMCreateDisasm(b'aarch64-linux-gnu',None,0,None,None)
lib.LLVMDisasmInstruction.argtypes=[C.c_void_p,C.c_void_p,C.c_uint64,C.c_uint64,C.c_void_p,C.c_size_t];lib.LLVMDisasmInstruction.restype=C.c_size_t
buf=C.create_string_buffer(512)
pat=re.compile(r'sf.?anim|surface.?control|surface.?flinger|device.?level|computility|comp.?utility|device.?performance|isUltraModel|supportsStackStyle|LaunchLogPause|LandscapeRotationUtils|beginSfSlide|buildSideSlideHoldPreference|_loadKeyShortcutSettings|FolderClingGetxController.onInit|StackIndicatorState.didChangeAppLifecycleState|MultipleSplitIconWidget._buildBackground|PairShortcutIconWidget.buildIconWidget|FolmeAnimationDriver|RemoteAnimationManager|WindowTransitionAgent|FrameSyncLayerSwitch|SfWindowAnim|SfAppOnlyEligibility|RemoteSurfaceController|DeviceModelChecker|DeviceConfig|MultiSpring|HeroFlight|pre.?startup|turbo.?sched|CpuBooster',re.I)
np=re.compile(r'sf_anim|SfAnim|SurfaceControl|surface_control|surfaceflinger|device_level|DeviceLevel|computility|comp_utility|window_transition|merge_animation|pre_startup|turbo_sched|booster|boost_rules|remote_transition|system_settings::get_string|landscape_rotation',re.I)
rx=re.compile(r'\s*\d+:\s+(\w+)\s+(\d+)\s+FUNC\s+\S+\s+\S+\s+\S+\s+(.*)')
def load(v,ln):
 p=root/v/ln;b=p.read_bytes(); seg=[]
 hdr=struct.unpack_from('<16sHHIQQQIHHHHHH',b)
 for i in range(hdr[10]):
  t,fl,fo,va,pa,fs,ms,al=struct.unpack_from('<IIQQQQQQ',b,hdr[5]+i*hdr[9]);
  if t==1:seg.append((va,va+fs,fo))
 def code(a,s):
  for lo,hi,fo in seg:
   if lo<=a and a+s<=hi:return b[fo+a-lo:fo+a-lo+s]
  return b''
 lines=open(str(p)+'.sym',errors='replace').read().splitlines();rows=[];dem={}
 if ln=='libapp_launcher.so':
  ds=subprocess.check_output(['readelf','-Ws','--demangle=rust',str(p)+'.debug'],text=True,errors='replace');(out/v/'rust_demangled_symbols.txt').write_text(ds)
  for l in ds.splitlines():
   m=rx.match(l)
   if m:dem[(int(m[1],16),int(m[2]))]=m[3]
 for l in lines:
  m=rx.match(l)
  if m and int(m[2]):
   a,s,n=int(m[1],16),int(m[2]),m[3];rows.append((a,s,n,dem.get((a,s),n)))
 return rows,code
summary=[]
for v in ['311','338']:(out/v).mkdir(exist_ok=True)
for ln,p in [('libapp.so',pat),('libapp_launcher.so',np),('libnative_widget_sdk.so',np),('libresources_frb.so',np)]:
 data={v:load(v,ln) for v in ['311','338']}; selected={};maps={}; stem=ln[:-3]
 for v,(rows,code) in data.items():
  addr={a:d for a,s,n,d in rows};maps[v]=collections.defaultdict(list)
  for a,s,n,d in rows:maps[v][d].append((a,s))
  selected[v]=[(a,s,n,d) for a,s,n,d in rows if p.search(n) or p.search(d)]
  with open(out/v/(stem+'_assembly.txt'),'w') as asm,open(out/v/(stem+'_catalog.tsv'),'w') as cat,open(out/v/(stem+'_direct_calls.tsv'),'w') as calls:
   cat.write('address\tsize\tsha256\tname\tdemangled_name\n');calls.write('caller_address\tinstruction_address\ttarget_address\tcaller\ttarget\n')
   for a,s,n,d in selected[v]:
    b=code(a,s);cat.write(f'0x{a:x}\t{s}\t{hashlib.sha256(b).hexdigest()}\t{n}\t{d}\n');asm.write(f'\n### {d} @ 0x{a:x}, {s} bytes\n')
    if not b:asm.write('unmapped\n');continue
    arr=C.create_string_buffer(b);base=C.addressof(arr)
    for i in range(0,len(b)-3,4):
     w=struct.unpack_from('<I',b,i)[0];l=lib.LLVMDisasmInstruction(ctx,base+i,len(b)-i,a+i,buf,512);t=buf.value.decode() if l else '.word';ann=''
     if w&0x7c000000==0x14000000:
      im=w&0x3ffffff;im=im-(1<<26) if im&(1<<25) else im;dest=a+i+im*4;ann=f' ; target=0x{dest:x} {addr.get(dest, "")}';calls.write(f'0x{a:x}\t0x{a+i:x}\t0x{dest:x}\t{d}\t{addr.get(dest, "")}\n')
     asm.write(f'{a+i:08x}: {w:08x} {t}{ann}\n')
  (out/v/(stem+'_all_symbols.txt')).write_text(open(root/v/(ln+'.sym'),errors='replace').read())
  with open(out/v/(stem+'_relevant_strings.txt'),'w') as f:
   for line in open(root/v/(ln+'.str'),errors='replace'):
    if re.search(r'sf.?anim|surface.?flinger|surface.?control|device.?level|computility|comp.?utility|ultra|parallel|turbo.?sched|boost|merge.?anim|remote_to_recents|pre.?startup|low.?ram|low.?memory|frame.?sync|same frame|coalesced|microtask flush|skip SF|canUseSfMode|dada|side.?slide',line,re.I):f.write(line)
 with open(out/(stem+'_compare.tsv'),'w') as f:
  f.write('name\taddress_311\tsize_311\taddress_338\tsize_338\tstatus\n')
  names={d for v in ['311','338'] for a,s,n,d in selected[v]};counter=collections.Counter()
  for d in sorted(names):
   o=maps['311'][d];n=maps['338'][d];status='ambiguous_name';a=s=b=t=''
   if len(o)==1:a,s=o[0]
   if len(n)==1:b,t=n[0]
   if not o:status='new_name'
   elif not n:status='removed_name'
   elif len(o)==len(n)==1:status='identical_bytes' if data['311'][1](a,s)==data['338'][1](b,t) else 'different_bytes'
   counter[status]+=1;f.write(f'{d}\t{hex(a) if a!="" else ""}\t{s}\t{hex(b) if b!="" else ""}\t{t}\t{status}\n')
 summary.append((ln,len(selected['311']),len(selected['338']),dict(counter))); print(summary[-1],flush=True)
(out/'counts.txt').write_text('\n'.join(map(str,summary)))
