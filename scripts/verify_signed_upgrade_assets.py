#!/usr/bin/env python3
"""Verify Horivya alpha candidate independently, with no signing secrets."""
import argparse,hashlib,subprocess,re,json
from pathlib import Path
p=argparse.ArgumentParser()
for name in ('aapt','apksigner','zipalign'): p.add_argument('--'+name,required=True)
a=p.parse_args()
PKG='com.horivya.app.debug'
CERT='86fe97125eed4389b4d93a21596ecf653dc4359dcba5010477a97446d79cf894'
def command(*args): return subprocess.check_output(args,text=True,stderr=subprocess.STDOUT)
def verify(folder,version,code):
    folder=Path(folder)
    name='Horivya-v'+version+'.apk'
    file=folder/name
    checksum=(folder/(name+'.sha256')).read_text().split()
    sha=hashlib.sha256(file.read_bytes()).hexdigest()
    assert len(checksum)==2 and checksum[0].lower()==sha and checksum[1].lstrip('*')==name,checksum
    badging=command(a.aapt,'dump','badging',str(file))
    m=re.search(r"^package: name='([^']+)' versionCode='([^']+)' versionName='([^']+)'",badging,re.M)
    assert m and m.groups()==(PKG,str(code),version),badging
    assert 'application-debuggable' not in badging
    sig=command(a.apksigner,'verify','--print-certs',str(file))
    digests=re.findall(r'Signer #\d+ certificate SHA-256 digest: ([0-9a-fA-F]+)',sig)
    assert len(digests)==1 and digests[0].lower()==CERT,sig
    if version=='1.1.7': command(a.zipalign,'-c','-P','16','4',str(file))
    return dict(package=PKG,version=version,code=code,sha256=sha,certificateSha256=digests[0],sizeBytes=file.stat().st_size)
old=verify('previous','1.1.6',116)
new=verify('candidate','1.1.7',117)
assert old['sha256']=='368ae9a9952adb1a0c935d7ae433a200e2c54dc178b3722bc1ec3e77b3d35429'
props=dict(line.split('=',1) for line in Path('candidate/candidate.properties').read_text().splitlines())
assert props==dict(versionName='1.1.7',versionCode='117',releaseTag='v1.1.117-alpha',sourceCommit='198982c2d7645c6c67a73566364890580729da4a',certificateSha256=CERT),props
assert old['certificateSha256']==new['certificateSha256']
proof=dict(previous=old,candidate=new,properties=props,sameSigner=True,run=53306189157)
Path('upgrade-evidence/asset-verification.json').write_text(json.dumps(proof,indent=2)+'\n')
print(json.dumps(proof))
