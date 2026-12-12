#!/usr/bin/env python3
"""Reflect exact SPIR-V member offsets; correlate with GLSL fields by order."""
import argparse, pathlib, struct, re, json

def reflect(path):
    b=path.read_bytes();w=struct.unpack('<%dI'%(len(b)//4),b);i=5;dec={};mem={};ty={};var={};caps=[]
    assert w[0]==0x07230203
    while i<len(w):
        n=w[i]>>16;o=w[i]&65535
        if n<1 or i+n>len(w):raise ValueError('bad SPIR-V instruction')
        a=w[i+1:i+n];i+=n
        if o==17:caps.append(a[0])
        if o==71:dec.setdefault(a[0],{})[a[1]]=a[2:]
        if o==72:mem.setdefault(a[0],{}).setdefault(a[1],{})[a[2]]=a[3:]
        if o in (21,22,23,24,25,26,27,28,29,30,32):ty[a[0]]=(o,a[1:])
        if o==59:var[a[1]]=(a[0],a[2])
    def typename(t):
        op,a=ty[t]
        if op==21:return ('int' if a[1] else 'uint') if a[0]==32 else 'int'+str(a[0])
        if op==22:return 'float' if a[0]==32 else 'float'+str(a[0])
        if op==23:return {'float':'vec','int':'ivec','uint':'uvec'}.get(typename(a[0]),typename(a[0])+'vec')+str(a[1])
        if op==24:
            op2,aa=ty[a[0]];return 'mat'+str(a[1])+'x'+str(aa[1])
        return 'type_'+str(op)
    blocks=[];bindings=[]
    for id,d in dec.items():
        if 33 not in d or id not in var:continue
        t,storage=var[id];pointee=ty[t][1][1];binding=d[33][0];setno=d.get(34,(0,))[0]
        bindings.append(dict(id=id,set=setno,binding=binding,storage=storage))
        if ty.get(pointee,(None,))[0]==30:
            fields=[]
            for k,mt in enumerate(ty[pointee][1]):
                md=mem.get(pointee,{}).get(k,{})
                fields.append(dict(index=k,type=typename(mt),offset=md.get(35,(None,))[0],matrix_stride=md.get(7,(None,))[0]))
            blocks.append(dict(binding=binding,set=setno,fields=fields))
    return dict(capabilities=caps,bindings=bindings,blocks=blocks)

def main(root):
    result={}
    for name in ('mi_glass_sdf.fragment','mi_glass_v13_f16.fragment','mi_glass_v13_f16_legacy.fragment','mi_ltc_v2.fragment'):
        f=next(root.glob(name+'.spirv.*.spv'));g=next(root.glob(name+'.300_es.*.glsl'));r=reflect(f)
        blocks=re.findall(r'uniform\s+\w+\s*\{(.*?)\}',g.read_text(),re.S)
        for block,src in zip(r['blocks'],blocks):
            names=[line.strip().split()[-1].strip(';') for line in src.splitlines() if ';' in line]
            if len(names)==len(block['fields']):
                for field,n in zip(block['fields'],names):field['glsl_name_by_order']=n
        result[name]=r
    (root/'uniform_layouts.json').write_text(json.dumps(result,indent=2));print({k:[len(b['fields']) for b in v['blocks']] for k,v in result.items()})
if __name__=='__main__':
    a=argparse.ArgumentParser(description=__doc__);a.add_argument('directory',type=pathlib.Path);main(a.parse_args().directory)
