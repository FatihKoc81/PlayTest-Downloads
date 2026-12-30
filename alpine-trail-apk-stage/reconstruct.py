from pathlib import Path
from zipfile import ZipFile
import hashlib,json,zlib,sys
stage=Path(sys.argv[1]); template=Path(sys.argv[2]); out=Path(sys.argv[3])
meta=json.loads((stage/"manifest.json").read_text())
assert meta["apk_sha256"]=="81116bbc2f77d7326062df9a8d92de1cc18cffb1428d52b0dd3dbf875fd9d743"
assert meta["apk_size"]==84193872
assert hashlib.sha256(template.read_bytes()).hexdigest()==meta["template_sha256"]=="1814b37b1cb96da6ea6215fefeba2fe48c352f6c1c1a082493dc2bd2031cb023"
delta=b"".join(p.read_bytes() for p in sorted(stage.glob("apk-delta-*.bin")))
assert len(delta)==meta["delta_size"] and hashlib.sha256(delta).hexdigest()==meta["delta_sha256"]
parts=meta["parts"]; pos=cursor=0
with out.open("wb") as target,ZipFile(template) as official:
 for part in parts:
  off=part["offset"];n=off-pos
  assert n>=0
  target.write(delta[cursor:cursor+n]);cursor+=n
  data=official.read(part["name"])
  compressor=zlib.compressobj(6,zlib.DEFLATED,-15)
  raw=compressor.compress(data)+compressor.flush()
  assert len(raw)==part["size"] and hashlib.sha256(raw).hexdigest()==part["sha256"],part["name"]
  target.write(raw);pos=off+len(raw)
 target.write(delta[cursor:])
assert out.stat().st_size==84193872
assert hashlib.sha256(out.read_bytes()).hexdigest()==meta["apk_sha256"]
print("PASS exact original signed APK SHA256 and size")
