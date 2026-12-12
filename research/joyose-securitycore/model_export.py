import sys,struct,json,zipfile
from pathlib import Path
import numpy as np
from dex import Dex,U,H
root=Path('/tmp/jresearch/joyose');b=(root/'assets/miwlc_model_250311.tflite').read_bytes()
def f(t,i):
 vt=t-struct.unpack_from('<i',b,t)[0];return t+H(b,vt+4+2*i) if 4+2*i<H(b,vt) and H(b,vt+4+2*i) else None
def off(p):return p+U(b,p)
def vec(t,i):
 a=f(t,i);return (off(a)+4,U(b,off(a))) if a else (0,0)
def tables(t,i):a,n=vec(t,i);return [off(a+4*j) for j in range(n)]
model=U(b,0);buf=tables(model,4);meta=json.loads((root/'tflite_metadata.json').read_text());ts=meta['subgraphs'][0]['tensors'];arrays={}
for x in ts:
 a,n=vec(buf[x['buffer']],0)
 if x['type']==0 and n and n==4*np.prod(x['shape']): arrays[x['name']]=np.frombuffer(b[a:a+n],dtype='<f4').reshape(x['shape']).copy()
print([(k,v.shape) for k,v in arrays.items()]);assert len(arrays)==8
D=Dex(zipfile.ZipFile('/mnt/data/Joyose_2.5.46.apk').read('classes.dex'))
for i,fl,co in D.code:
 if D.methods[i].startswith('Lcom/xiaomi/joyose/miwlc/MiWLCManager;->l('):
  a=co+16;pc=7;off_=a+2*(pc+U(D.b,a+2*(pc+1)));assert H(D.b,off_)==0x300 and U(D.b,off_+4)==31
  arrays['normalization']=np.frombuffer(D.b[off_+8:off_+8+124],dtype='<f4').copy()
np.savez(root/'miwlc_weights.npz',**arrays)
(root/'miwlc_weights.json').write_text(json.dumps({k:v.tolist() for k,v in arrays.items()},indent=2))
