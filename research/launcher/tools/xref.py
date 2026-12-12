import numpy as np,re,struct,bisect,collections,sys
v=sys.argv[1]; p=f'/tmp/hl/{v}/libapp.so'; b=open(p,'rb').read(); rows=[]
for l in open(p+'.sym'):
 m=re.match(r'\s*\d+:\s+(\w+)\s+(\d+)\s+FUNC\s+\S+\s+\S+\s+\S+\s+(.*)',l)
 if m and int(m[2]):rows.append((int(m[1],16),int(m[2]),m[3]))
rows.sort(); starts=[a for a,s,n in rows]; targets={a:n for a,s,n in rows if re.search(r'^DeviceConfig.isUltraModel|^DeviceLevelV2\.|^SfAnimConfig\.|^SfAnimDelegate.canUseSfMode|^SfAnimAgent.isSfAnimSupported|^RemoteAnimationManager.isMergeAnimationSupport|^LandscapeRotationUtils.sfRotationAnimationEnabled',n)}
h=struct.unpack_from('<16sHHIQQQIHHHHHH',b)
for i in range(h[10]):
 t,fl,fo,va,pa,fs,ms,al=struct.unpack_from('<IIQQQQQQ',b,h[5]+i*h[9]);
 if t!=1 or not(fl&1):continue
 w=np.frombuffer(b,dtype='<u4',offset=fo,count=fs//4); idx=np.flatnonzero((w&0xfc000000)==0x94000000); imm=(w[idx]&0x3ffffff).astype(np.int64); imm=np.where(imm&0x2000000,imm-0x4000000,imm); addr=va+idx*4; dest=addr+imm*4
 for x,y in zip(addr[np.isin(dest,list(targets))],dest[np.isin(dest,list(targets))]):
  a,s,n=rows[bisect.bisect_right(starts,x)-1]
  if x<a+s:print(f'{targets[y]}\t0x{y:x}\t{n}\t0x{a:x}\t0x{x:x}')
