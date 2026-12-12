#!/usr/bin/env python3
"""Read-only local extractor. Archive labels are not proof of pipeline pairing."""
import argparse, hashlib, json, pathlib, re, struct

def extract(path, out):
    b=path.read_bytes();out.mkdir(parents=True,exist_ok=True);rows=[]
    for m in re.finditer(rb'(?<![A-Za-z0-9_])(?:mi_glass_sdf|mi_glass_v13_f16(?:_legacy)?|texture_fill_glass)\x00',b):
        p=m.start();name=m.group()[:-1].decode();n=len(name)
        if p<4 or struct.unpack_from('<I',b,p-4)[0]!=n:continue
        h=(p+n+4)&~3
        for delta in (12,16,20,24):
            q=h+delta;length=struct.unpack_from('<I',b,q-4)[0];data=b[q:q+length]
            if not 20<=length<=100000 or len(data)!=length:continue
            if data.startswith(b'#version '):
                if b'\x00' in data:continue
                fmt=data.splitlines()[0].decode().replace('#version ','').replace(' ','_');stage='vertex' if b'gl_Position' in data else 'fragment';ext='glsl'
            elif data.startswith(b'\x03\x02\x23\x07'):
                if len(data)%4:continue
                j=20;ep=None;valid=True
                while j<len(data):
                    w=struct.unpack_from('<I',data,j)[0];c=w>>16;o=w&65535
                    if not c or j+c*4>len(data):valid=False;break
                    if o==15:ep=struct.unpack_from('<I',data,j+4)[0]
                    j+=c*4
                if not valid or ep not in (0,4):continue
                fmt='spirv';stage='vertex' if ep==0 else 'fragment';ext='spv'
            else:continue
            file=f'{name}.{stage}.{fmt}.{q:x}.{ext}';(out/file).write_bytes(data)
            rows.append(dict(name=name,stage=stage,format=fmt,offset=hex(q),size=length,sha256=hashlib.sha256(data).hexdigest(),file=file));break
    (out/'shader_index.json').write_text(json.dumps(rows,indent=2));return rows
if __name__=='__main__':
    a=argparse.ArgumentParser(description=__doc__);a.add_argument('engine',type=pathlib.Path);a.add_argument('output',type=pathlib.Path);p=a.parse_args();print('Extracted',len(extract(p.engine,p.output)),'shader records')
