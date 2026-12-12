import re,subprocess,collections,os
D='/tmp/hl/338/libapp.so'; S={}; A={}
for l in open(D+'.sym'):
 m=re.match(r'\s*\d+:\s+(\w+)\s+(\d+)\s+FUNC\s+\S+\s+\S+\s+\S+\s+(.*)',l)
 if m:a=int(m[1],16);S[m[3]]=(a,int(m[2]));A[a]=m[3]
def dis(n):
 a,z=S[n]; print('\n###',n,hex(a),z); t=subprocess.check_output(['llvm-objdump','-D','--no-show-raw-insn',f'--start-address={a}',f'--stop-address={a+z}',D],text=True)
 for l in t.splitlines():
  if re.match(r'\s*[0-9a-f]+:',l):
   m=re.search(r'\b(?:bl|b)\s+0x([0-9a-f]+)',l); print(l.split(' <')[0], (' ; '+A.get(int(m[1],16),'?')) if m else '')
if __name__=='__main__':
 import sys
 for n in sys.argv[1:]:dis(n)
