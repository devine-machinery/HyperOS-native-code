#!/usr/bin/env python3
"""Read-only local CIT analysis using existing partial DEX decoder. Trusted APKs only."""
import argparse, hashlib, sys, zipfile
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"joyose-securitycore"))
from dex import Dex

def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("apk",type=Path)
    p.add_argument("--output",type=Path,required=True)
    a=p.parse_args()
    digest=hashlib.sha256(a.apk.read_bytes()).hexdigest()
    if digest!="f4dcf13626f692f4f623594d81af592df1819ea7df8ec97243dde3e9806f99e3":
        p.error("APK SHA-256 mismatch; this tool is scoped to the researched CIT build")
    a.output.mkdir(parents=True,exist_ok=False)
    with zipfile.ZipFile(a.apk) as z:
        d=Dex(z.read("classes.dex"))
    (a.output/"classes.txt").write_text("\n".join(d.classes),encoding="utf-8")
    (a.output/"methods.txt").write_text("\n".join(d.methods),encoding="utf-8")
    with (a.output/"cit_disasm.txt").open("w",encoding="utf-8") as f, (a.output/"refs.tsv").open("w",encoding="utf-8") as r:
        for idx,flags,co in d.code:
            name=d.methods[idx]
            if not co or not name.startswith("Lcom/miui/cit/"):continue
            f.write(f"\nMETHOD {name} flags={flags:x} code_offset=0x{co:x}\n")
            for i,op,raw,ref in d.ins(co):
                f.write(f"{i:04x} {op:24s} {raw:26s} {ref}\n")
                if ref and op.startswith(("invoke","const-string","sget","sput","iget","iput")):
                    r.write(f"{name}\t{i:04x}\t{op}\t{ref.replace(chr(10),' ')}\n")
    print("Classes:",len(d.classes),"methods with code:",sum(bool(c) for _,_,c in d.code))
if __name__=="__main__":main()
