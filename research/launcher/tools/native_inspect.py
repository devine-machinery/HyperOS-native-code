import re,subprocess,sys,bisect
v=sys.argv[1]; p=f'/tmp/hl/{v}/libapp_launcher.so'; a={}; rows=[]
for l in subprocess.check_output(['readelf','-Ws','--demangle=rust',p+'.debug'],text=True).splitlines():
 m=re.match(r'\s*\d+:\s+(\w+)\s+(\d+)\s+FUNC\s+\S+\s+\S+\s+\S+\s+(.*)',l)
 if m:a[int(m[1],16)]=m[3];rows.append((int(m[1],16),int(m[2]),m[3]))
for n in sys.argv[2:]:
 for x,z,k in rows:
  if (n.startswith('0x') and x==int(n,16)) or (not n.startswith('0x') and k.endswith(n)):
   print('\n###',k,hex(x),z)
   s=subprocess.check_output(['llvm-objdump','-d','--no-show-raw-insn',f'--start-address={x}',f'--stop-address={x+z}',p],text=True)
   for l in s.splitlines():
    if re.match(r'\s*[0-9a-f]+:',l):
     m=re.search(r'\b(?:bl|b)\s+0x([0-9a-f]+)',l); print(l,(' ; '+a.get(int(m[1],16),'?')) if m else '')
