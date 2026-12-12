import struct as s,zipfile,glob,os,re,json,collections
from pathlib import Path
U=lambda b,o:s.unpack_from('<I',b,o)[0]
H=lambda b,o:s.unpack_from('<H',b,o)[0]
def leb(b,o):
 r=0;n=0
 while True:
  x=b[o];o+=1;r|=(x&127)<<n;n+=7
  if x<128:return r,o
class Dex:
 def __init__(self,b):
  self.b=b; self.strings=[b[leb(b,U(b,o))[1]:].split(b'\0',1)[0].decode('utf-8','replace') for o in self.items(56,4)]
  self.types=[self.strings[U(b,o)] for o in self.items(64,4)]
  self.protos=[]
  for o in self.items(72,12):
   x=U(b,o+8);self.protos.append('('+''.join(self.types[H(b,x+4+2*i)] for i in range(U(b,x)))+')'+self.types[U(b,o+4)] if x else '()'+self.types[U(b,o+4)])
  self.fields=[self.types[H(b,o)]+'->'+self.strings[U(b,o+4)]+':'+self.types[H(b,o+2)] for o in self.items(80,8)]
  self.methods=[self.types[H(b,o)]+'->'+self.strings[U(b,o+4)]+self.protos[H(b,o+2)] for o in self.items(88,8)]
  self.classes=[];self.code=[]
  for o in self.items(96,32):
   c=self.types[U(b,o)];self.classes.append(c);a=U(b,o+24)
   if not a:continue
   counts=[]
   for _ in range(4):v,a=leb(b,a);counts.append(v)
   for count in counts[:2]:
    for _ in range(count):_,a=leb(b,a);_,a=leb(b,a)
   for count in counts[2:]:
    idx=0
    for _ in range(count):
     d,a=leb(b,a);idx+=d;flags,a=leb(b,a);co,a=leb(b,a)
     self.code.append((idx,flags,co))
 def items(self,o,w):return range(U(self.b,o+4),U(self.b,o+4)+U(self.b,o)*w,w)
 def ins(self,co):
  b=self.b; n=U(b,co+12);v=s.unpack_from('<'+'H'*n,b,co+16);i=0
  while i<n:
   a=v[i]; op=a&255;hi=a>>8;w=1;ref='';name=OP.get(op,f'op_{op:02x}')
   if op==0 and hi:
    if hi==1:w=4+2*v[i+1]
    elif hi==2:w=2+4*v[i+1]
    elif hi==3:w=4+(v[i+1]*(v[i+2]+(v[i+3]<<16))+1)//2
   elif op in {2,5,8,0x13,0x15,0x16,0x19,0x1a,0x1c,0x1f,0x20,0x22,0x23,0x29} or 0x2d<=op<=0x3d or 0x44<=op<=0x6d or 0x90<=op<=0xaf or 0xd0<=op<=0xe2 or op in {0xfe,0xff}:w=2
   elif op in {3,6,9,0x14,0x17,0x1b,0x24,0x25,0x26,0x2a,0x2b,0x2c,0xfc,0xfd} or 0x6e<=op<=0x72 or 0x74<=op<=0x78:w=3
   elif op==0x18:w=5
   elif op in {0xfa,0xfb}:w=4
   if i+w>n:break
   try:
    if op==0x1a:ref=repr(self.strings[v[i+1]])
    elif op==0x1b:ref=repr(self.strings[v[i+1]+(v[i+2]<<16)])
    elif op in {0x1c,0x1f,0x20,0x22,0x23,0x24,0x25}:ref=self.types[v[i+1]]
    elif 0x52<=op<=0x6d:ref=self.fields[v[i+1]]
    elif 0x6e<=op<=0x72 or 0x74<=op<=0x78 or op in {0xfa,0xfb}:ref=self.methods[v[i+1]]
    elif op==0x12:ref=f'v{hi&15}, {(hi>>4)-16 if hi&128 else hi>>4}'
    elif op in {0x13,0x16}:ref=f'v{hi}, {s.unpack("<h",s.pack("<H",v[i+1]))[0]}'
    elif op in {0x14,0x17}:ref=f'v{hi}, {s.unpack("<i",s.pack("<HH",*v[i+1:i+3]))[0]}'
    elif op in {0x15,0x19}:ref=f'v{hi}, high16=0x{v[i+1]:04x}'
    elif 0x32<=op<=0x3d or op==0x29:ref=f'-> {i+s.unpack("<h",s.pack("<H",v[i+1]))[0]:04x}'
    elif op==0x28:ref=f'-> {i+(hi-256 if hi>=128 else hi):04x}'
   except IndexError:ref='INVALID INDEX'
   yield i,name,' '.join(f'{x:04x}' for x in v[i:i+w]),ref
   i+=w
OP={}
def seq(i,st):OP.update({i+j:v for j,v in enumerate(st.split())})
seq(0,'nop move move/from16 move/16 move-wide move-wide/from16 move-wide/16 move-object move-object/from16 move-object/16 move-result move-result-wide move-result-object move-exception return-void return return-wide return-object const/4 const/16 const const/high16 const-wide/16 const-wide/32 const-wide const-wide/high16 const-string const-string/jumbo const-class monitor-enter monitor-exit check-cast instance-of array-length new-instance new-array filled-new-array filled-new-array/range fill-array-data throw goto goto/16 goto/32 packed-switch sparse-switch cmpl-float cmpg-float cmpl-double cmpg-double cmp-long if-eq if-ne if-lt if-ge if-gt if-le if-eqz if-nez if-ltz if-gez if-gtz if-lez')
for base,prefix in [(0x44,'aget'),(0x4b,'aput'),(0x52,'iget'),(0x59,'iput'),(0x60,'sget'),(0x67,'sput')]:seq(base,' '.join(prefix+x for x in ['','-wide','-object','-boolean','-byte','-char','-short']))
seq(0x6e,'invoke-virtual invoke-super invoke-direct invoke-static invoke-interface');seq(0x74,'invoke-virtual/range invoke-super/range invoke-direct/range invoke-static/range invoke-interface/range')
seq(0x7b,'neg-int not-int neg-long not-long neg-float neg-double int-to-long int-to-float int-to-double long-to-int long-to-float long-to-double float-to-int float-to-long float-to-double double-to-int double-to-long double-to-float int-to-byte int-to-char int-to-short')
for base,suf in [(0x90,''),(0xb0,'/2addr')]:seq(base,' '.join(x+suf for t,ops in [('int','add sub mul div rem and or xor shl shr ushr'),('long','add sub mul div rem and or xor shl shr ushr'),('float','add sub mul div rem'),('double','add sub mul div rem')] for x in [a+'-'+t for a in ops.split()]))
seq(0xd0,'add-int/lit16 rsub-int mul-int/lit16 div-int/lit16 rem-int/lit16 and-int/lit16 or-int/lit16 xor-int/lit16 add-int/lit8 rsub-int/lit8 mul-int/lit8 div-int/lit8 rem-int/lit8 and-int/lit8 or-int/lit8 xor-int/lit8 shl-int/lit8 shr-int/lit8 ushr-int/lit8')
if __name__=='__main__':
 for name,path in [('joyose','/mnt/data/Joyose_2.5.46.apk'),('plugin','/mnt/data/系统功能组件_4.4.6.1-4-261130.apk')]:
  out=Path('/tmp/jresearch')/name;out.mkdir(exist_ok=True,parents=True);z=zipfile.ZipFile(path);d=Dex(z.read('classes.dex'))
  print(name,len(d.classes),len(d.code),sum(bool(c) for _,_,c in d.code))
  (out/'classes.txt').write_text('\n'.join(d.classes));(out/'strings.txt').write_text('\n'.join(d.strings));(out/'methods.txt').write_text('\n'.join(d.methods));(out/'fields.txt').write_text('\n'.join(d.fields))
  with (out/'dex_disasm.txt').open('w') as f,(out/'references.tsv').open('w') as r:
   for idx,flags,co in d.code:
    m=d.methods[idx];f.write(f'\nMETHOD {m} flags={flags:x} code_offset=0x{co:x}\n')
    if not co:continue
    for i,op,raw,ref in d.ins(co):
     f.write(f'{i:04x} {op:24s} {raw:26s} {ref}\n')
     if ref and (op.startswith(('invoke','const-string','sget','sput','iget','iput'))):r.write(f'{m}\t{i:04x}\t{op}\t{ref.replace(chr(10)," ")}\n')
  for n in z.namelist():
   if n.startswith('assets/') or n.startswith('lib/') or n=='AndroidManifest.xml':z.extract(n,out)
