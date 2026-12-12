#!/usr/bin/env python3
"""Recover packed shader records by resolving FlatBuffers vtable field references."""
import argparse, hashlib, json, pathlib, re, struct

def extract(path, out):
    b=path.read_bytes();out.mkdir(parents=True,exist_ok=True);rows=[]
    for m in re.finditer(rb'#version (?:100|300 es)|\x03\x02\x23\x07',b):
        q=m.start()
        if q<24:continue
        length=struct.unpack_from('<I',b,q-4)[0]
        if not 20<=length<=150000 or q+length>len(b):continue
        for t in (q-12,q-16,q-20,q-24):
            vt=t-struct.unpack_from('<i',b,t)[0]
            if not 0<=vt<=len(b)-10:continue
            sz,ts=struct.unpack_from('<HH',b,vt)
            if sz!=10 or not 12<=ts<=24:continue
            a,nn,dd=struct.unpack_from('<HHH',b,vt+4)
            if not(0<nn<=ts-4 and 0<dd<=ts-4 and (a==0 or a<ts)):continue
            if t+dd+struct.unpack_from('<I',b,t+dd)[0]!=q-4:continue
            n=t+nn+struct.unpack_from('<I',b,t+nn)[0]
            if not 0<=n<=len(b)-4:continue
            count=struct.unpack_from('<I',b,n)[0]
            if not 1<=count<=100 or n+4+count>=len(b) or b[n+4+count]!=0:continue
            name=b[n+4:n+4+count].decode('ascii','replace')
            if not re.fullmatch(r'[a-zA-Z0-9_]+',name):continue
            if not any(k in name for k in ('glass','bloom','ltc','mi_blur','mi_lm_blur','mi_gradient_blur')):break
            stage=b[t+a] if a else 0
            if stage not in (0,1):continue
            stage='vertex' if stage==0 else 'fragment';data=b[q:q+length]
            if data.startswith(b'#version '):
                if b'\x00' in data:continue
                fmt=data.splitlines()[0].decode().replace('#version ','').replace(' ','_');ext='glsl'
            else:
                if len(data)%4:continue
                j=20;ep=None;valid=True
                while j<len(data):
                    w=struct.unpack_from('<I',data,j)[0];c=w>>16;o=w&65535
                    if not c or j+c*4>len(data):valid=False;break
                    if o==15:ep=struct.unpack_from('<I',data,j+4)[0]
                    j+=c*4
                if not valid or ep!=(0 if stage=='vertex' else 4):continue
                fmt='spirv';ext='spv'
            file=f'{name}.{stage}.{fmt}.{q:x}.{ext}';(out/file).write_bytes(data)
            rows.append(dict(name=name,stage=stage,format=fmt,offset=hex(q),size=length,sha256=hashlib.sha256(data).hexdigest(),table=hex(t),name_vector=hex(n),file=file));break
    (out/'shader_index.json').write_text(json.dumps(rows,indent=2));return rows
if __name__=='__main__':
    a=argparse.ArgumentParser(description=__doc__);a.add_argument('engine',type=pathlib.Path);a.add_argument('output',type=pathlib.Path);p=a.parse_args();print('Extracted',len(extract(p.engine,p.output)),'shader records')
