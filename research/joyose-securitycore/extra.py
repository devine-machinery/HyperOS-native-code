import sys,struct as s,zipfile,collections,xml.etree.ElementTree as ET,json
from pathlib import Path
from dex import U,H
# Android binary XML
for root in [Path('/tmp/jresearch/joyose'),Path('/tmp/jresearch/plugin')]:
 b=(root/'AndroidManifest.xml').read_bytes();o=8;strings=[];stack=[];tree=None
 while o+8<=len(b):
  t,hs,sz=s.unpack_from('<HHI',b,o)
  if not sz:break
  if t==1:
   count,_,flags,start,_=s.unpack_from('<5I',b,o+8)
   def length8(p):return (((b[p]&127)<<8)|b[p+1],p+2) if b[p]&128 else (b[p],p+1)
   for i in range(count):
    p=o+start+U(b,o+hs+4*i)
    if flags&256:_,p=length8(p);n,p=length8(p);strings.append(b[p:p+n].decode('utf8','replace'))
    else:
     n=H(b,p);p+=2
     if n&32768:n=((n&32767)<<16)|H(b,p);p+=2
     strings.append(b[p:p+2*n].decode('utf-16le','replace'))
  if t==0x102:
   ns,n,ast,asz,ac,*_=s.unpack_from('<II6H',b,o+16);e=ET.Element(strings[n]);
   for i in range(ac):
    p=o+16+ast+i*asz;ns,n,raw,_,_,typ,data=s.unpack_from('<IIIHBBI',b,p)
    name=('android:' if ns!=0xffffffff else '')+strings[n]
    value=strings[raw] if raw!=0xffffffff else strings[data] if typ==3 else ('true' if data else 'false') if typ==18 else str(data) if typ in [16,17] else f'@0x{data:08x}' if typ==1 else f'0x{data:08x}'
    e.set(name,value)
   if stack:stack[-1].append(e)
   else:tree=e
   stack.append(e)
  elif t==0x103:stack.pop()
  o+=sz
 ET.indent(tree);(root/'manifest_decoded.xml').write_text(ET.tostring(tree,encoding='unicode'));print(root.name,tree.attrib);print('components',collections.Counter(e.tag for e in tree.iter()));print('exported',[(e.tag,e.get('android:name'),e.get('android:permission')) for e in tree.iter() if e.get('android:exported')=='true'][:65])
# FlatBuffers TFLite schema fields (model subgraphs, buffers, tensors)
for p in Path('/tmp/jresearch').glob('*/assets/*.tflite'):
 b=p.read_bytes()
 def f(t,i):
  vt=t-s.unpack_from('<i',b,t)[0];return t+H(b,vt+4+2*i) if 4+2*i<H(b,vt) and H(b,vt+4+2*i) else None
 def off(p):return p+U(b,p)
 def vec(t,i):
  a=f(t,i);return (off(a)+4,U(b,off(a))) if a else (0,0)
 def tables(t,i):a,n=vec(t,i);return [off(a+4*j) for j in range(n)]
 def ints(t,i):a,n=vec(t,i);return [s.unpack_from('<i',b,a+4*j)[0] for j in range(n)]
 def st(t,i):a=f(t,i);return b[off(a)+4:off(a)+4+U(b,off(a))].decode('utf8','replace') if a else ''
 def scalar(t,i,default=0):a=f(t,i);return U(b,a) if a else default
 model=U(b,0);desc={'file':str(p.name),'size':len(b),'identifier':b[4:8].decode(),'version':scalar(model,0),'description':st(model,3),'opcodes':[],'subgraphs':[]}
 for t in tables(model,1):desc['opcodes'].append({'builtin_code':scalar(t,3,b[f(t,0)] if f(t,0) else 0),'custom_code':st(t,1),'version':scalar(t,2,1)})
 for t in tables(model,2):
  tensors=[]
  for x in tables(t,0):tensors.append({'name':st(x,3),'shape':ints(x,0),'type':b[f(x,1)] if f(x,1) else 0,'buffer':scalar(x,2)})
  desc['subgraphs'].append({'name':st(t,4),'inputs':[tensors[i] for i in ints(t,1)],'outputs':[tensors[i] for i in ints(t,2)],'operators':len(tables(t,3)),'tensors':tensors})
 (p.parent.parent/'tflite_metadata.json').write_text(json.dumps(desc,indent=2));print(p.name,len(b),desc['opcodes'],[(x['name'],x['inputs'],x['outputs'],x['operators']) for x in desc['subgraphs']][:4])
