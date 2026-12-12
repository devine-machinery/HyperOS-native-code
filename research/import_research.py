#!/usr/bin/env python3
"""Import the original Devine research bundle locally; never pushes or executes its contents."""
import argparse, hashlib, io, json, zipfile
from pathlib import Path, PurePosixPath

ARCHIVES = {
    'HyperLauncher_Animation_Analysis.zip': ('launcher-animation', '5a9959d2c0137e8c5a5c3b8c7945276d3bb384ea5bdd32d2cb120349ad43e27a'),
    'HyperLauncher_SurfaceFlinger_DeviceLevelV2.zip': ('launcher-sf-v2', '0226aca802067b91537b7026f60626ee71c965af68e297013cd50a432e38b8d6'),
    'Devine_Joyose_SecurityCore_Research.zip': ('joyose-securitycore', '98c08f8011d6546b3d4e927b15b15ac4f7dc103e93585f74bc1c9e16a859f9ff'),
    'HyperOS_Weather_18.0.1.5_Research.zip': ('weather', 'd935074e4f1abb5c99f7a562a82f1e9fe50fee5543cf570eb8ea121a2dd102fa'),
    'HyperGallery_5.4.3.12_Research.zip': ('gallery', '56bdd20b9b9ec6948b0ed7c1c380943ba3e60541920c7506e33369ded81ef1e9'),
    'HyperOS_Native_ABI_Research.zip': ('native-abi', '1f826a182356b3f4318c9f9526b8c480b52ba64aa0b705a09cabad45c70f6a53'),
    'DevineHyperSDK_v0.1-alpha.zip': ('sdk-original', 'ce82cad1c54c1a448126eb164dfff315144a341d930a97dfb068bce26aa01e77'),
    'DevineWeatherWallpaper_v0.1-alpha.zip': ('wallpaper-original', '22a55bedb4e102aa9c1c1c794e556b15e9d27e4d3fb981d97e0b5670ecc48101'),
}
CODE = {'.py','.rs','.dart','.cpp','.h','.java','.kt','.cmd','.sh','.gradle','.pro','.yml','.vert','.frag','.xml'}

def category(p, group):
    # Skip vendor assets, binaries, model weights, and duplicate nested archive.
    if any(x in {'assets','jniLibs'} for x in p.parts):
        if group not in {'sdk-original','wallpaper-original'} or 'xiaomi' in p.parts or 'jniLibs' in p.parts:
            return 'excluded'
    if p.suffix.lower() in {'.so','.apk','.jar','.zip','.npz','.tflite','.icc','.ttf','.prof','.profm','.webp','.idf','.glsl','.comp','.xsd'} or 'weights' in p.name:
        return 'excluded'
    if p.name == 'AndroidManifest.xml' and group == 'joyose-securitycore':
        return 'excluded'
    if p.name.lower().startswith('readme') or p.name == 'reconstructed.java.txt' or (p.suffix == '.md' and 'reconstructed' in p.parts) or (p.name == '.gitignore' and group == 'sdk-original'):
        return 'source'
    if p.suffix in CODE and ('lib' not in p.parts or group in {'sdk-original','wallpaper-original'}):
        if p.suffix == '.xml' and group not in {'sdk-original','wallpaper-original'}:
            return 'derived'
        return 'source'
    if p.name == 'CMakeLists.txt' and group == 'wallpaper-original':
        return 'source'
    if p.suffix.lower() in {'.txt','.tsv','.asm','.json','.xml'}:
        return 'derived'
    return 'excluded'

def main():
    ap=argparse.ArgumentParser(description=__doc__)
    ap.add_argument('bundle', type=Path)
    ap.add_argument('--output', type=Path, default=Path('research/local-archive'))
    ap.add_argument('--include-derived', action='store_true', help='Include disassembly, symbol tables and extracted strings for local research; review rights before redistribution.')
    args=ap.parse_args()
    root=args.output.resolve()
    if root.exists():
        ap.error('Output already exists; choose an empty new path to avoid overwriting files.')
    with zipfile.ZipFile(args.bundle) as outer:
        checked=[]
        for name,(group,expected) in ARCHIVES.items():
            data=outer.read(name)
            if hashlib.sha256(data).hexdigest()!=expected: raise ValueError(f'Hash mismatch: {name}')
            checked.append((group,data))
        root.mkdir(parents=True)
        manifest=[]
        for group,data in checked:
            with zipfile.ZipFile(io.BytesIO(data)) as archive:
                for info in archive.infolist():
                    if info.is_dir(): continue
                    p=PurePosixPath(info.filename)
                    if p.is_absolute() or '..' in p.parts or '\\' in info.filename or ':' in info.filename:
                        raise ValueError(f'Unsafe archive path: {info.filename}')
                    kind=category(p,group)
                    if kind=='excluded' or (kind=='derived' and not args.include_derived): continue
                    dest=root/group/Path(*p.parts)
                    dest.parent.mkdir(parents=True,exist_ok=True)
                    payload=archive.read(info)
                    with dest.open('xb') as f: f.write(payload)
                    manifest.append({'path':dest.relative_to(root).as_posix(),'kind':kind,'bytes':len(payload),'sha256':hashlib.sha256(payload).hexdigest()})
        (root/'MANIFEST.json').write_text(json.dumps(manifest,indent=2)+'\n',encoding='utf-8')
        print(f'Imported {len(manifest)} files ({sum(x["bytes"] for x in manifest):,} bytes) to {root}')
if __name__=='__main__': main()
