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
    if version=='1.1.8': command(a.zipalign,'-c','-P','16','4',str(file))
    return dict(package=PKG,version=version,code=code,sha256=sha,certificateSha256=digests[0],sizeBytes=file.stat().st_size)
old=verify('previous','1.1.7',117)
new=verify('candidate','1.1.8',118)
assert old['sha256']=='25290cef27dd811f01087a2166c18805a3ee2fee4af6bcc369b7c12031cfcec1'
props=dict(line.split('=',1) for line in Path('candidate/candidate.properties').read_text().splitlines())
assert props==dict(versionName='1.1.8',versionCode='118',releaseTag='v1.1.118-alpha',sourceCommit='9698e7dfcc7f88184ebab1b2d28b3cfa5fc6f927',certificateSha256=CERT),props
assert new['sha256']=='d4d2c92a52c3b4ed2f2179eb3df654e8e2747ed0ceb4e87940b572996a757298'
assert old['certificateSha256']==new['certificateSha256']
proof=dict(previous=old,candidate=new,properties=props,sameSigner=True,run=53334945282)
Path('upgrade-evidence/asset-verification.json').write_text(json.dumps(proof,indent=2)+'\n')
print(json.dumps(proof))
