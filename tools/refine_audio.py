#!/usr/bin/env python3
"""Remaster verified field-audition material; never use excerpts as production originals."""
import argparse
import hashlib
import json
from pathlib import Path
import re
import subprocess
import tempfile
import numpy as np

RATE = 48000
# Existing calibrated playback trims: raw targets compensate for them.
SOURCES = {
    'sea': (578524, 'SamsterBirdies', 'Calm ocean waves', -16.9, -0.6, True, 0),
    'waterfall': (321886, 'nsmusic', 'Waterfall', -17.0, -0.5, False, 0),
    'rain': (687087, 'deadrobotmusic', 'Tahoe Rain 1', -16.4, -1.1, False, 10000),
    'wind': (547922, 'greysound', 'Outdoor ambience', -19.9, 0., False, 8500),
    'train': (341207, 'Yoyodaman234', 'Train interior ambience', -16.1, -1.4, False, 8500),
}

def ff(*args):
    return subprocess.run(['ffmpeg','-nostdin','-hide_banner','-y',*map(str,args)], check=True,capture_output=True,timeout=120)

def decode(path, lp=0):
    filters = ['highpass=f=40'] if lp else []
    if lp: filters.append(f'lowpass=f={lp}')
    args = ['-af',','.join(filters)] if filters else []
    return np.frombuffer(ff('-i',path,*args,'-ac',2,'-ar',RATE,'-f','f32le','-').stdout,np.float32).reshape(-1,2).astype(np.float64)

def measure(path):
    t=ff('-i',path,'-af','ebur128=peak=true','-f','null','-').stderr.decode()
    return {'lufs':float(re.findall(r'I:\s+(-?[\d.]+) LUFS',t)[-1]),'lra':float(re.findall(r'LRA:\s+([\d.]+) LU',t)[-1]),'dbtp':float(re.findall(r'Peak:\s+(-?[\d.]+) dBFS',t)[-1])}

def balance(x):
    power=np.mean(x*x,axis=0)
    if min(power)<1e-10: raise ValueError('silent channel')
    return x*np.sqrt(min(power)/power)

def stereo_db(x):
    power=np.mean(x*x,axis=0)
    return float(10*np.log10(power[0]/power[1]))

def tame_surge(x):
    # Circular, slow, stereo-linked 2:1 envelope correction, bounded to +/- 4 dB.
    count=max(1,len(x)//RATE)
    edges=np.linspace(0,len(x),count+1,dtype=int)
    db=np.array([10*np.log10(max(1e-12,np.mean(x[a:b]**2))) for a,b in zip(edges[:-1],edges[1:])])
    gain=np.clip((np.median(db)-db)*.5,-4,4)
    gain=sum(np.roll(gain,k)*w for k,w in [(-2,.1),(-1,.2),(0,.4),(1,.2),(2,.1)])
    centres=(edges[:-1]+edges[1:])/2
    g=np.interp(np.arange(len(x)),np.r_[centres[-1]-len(x),centres,centres[0]+len(x)],np.r_[gain[-1],gain,gain[0]])
    return x*10**(g[:,None]/20)

def overlap(x, seconds):
    n=int(seconds*RATE)
    if len(x)<2*n+RATE: raise ValueError('too short for overlap')
    y=x[:-n].copy(); t=np.linspace(0,np.pi/2,n)[:,None]
    y[:n]=y[:n]*np.sin(t)+x[-n:]*np.cos(t)
    return y

def master(path,out,target,surge=False,lp=0,excerpt=False):
    before=measure(path); x=decode(path,lp); before['balance_db']=round(stereo_db(x),2)
    if excerpt: x=overlap(x,6)
    x-=x.mean(axis=0)
    if surge: x=tame_surge(x)
    x=balance(x)
    if not excerpt: x=overlap(x,.05)
    with tempfile.TemporaryDirectory() as work:
        raw=Path(work)/'audio.f32'; x.astype(np.float32).tofile(raw)
        pcm=Path(work)/'audio.wav'; ff('-f','f32le','-ar',RATE,'-ac',2,'-i',raw,'-c:a','pcm_f32le',pcm)
        m=measure(pcm); gain=target-m['lufs']
        # Limit only peaks, not the steady bed; leave codec headroom.
        for attempt in range(5):
            ff('-i',pcm,'-af',f'volume={gain}dB,alimiter=limit=0.65:attack=5:release=80:level=false:latency=true','-c:a','libvorbis','-q:a',3,out)
            after=measure(out)
            if after['dbtp']<=-2 and abs(after['lufs']-target)<=0.5: break
            gain+=min(target-after['lufs'],max(0.,-2-after['dbtp'])) if after['dbtp']<=-2 else -after['dbtp']-2.2
        else:
            if after['dbtp']>-2: raise ValueError('true peak exceeds ceiling')
    y=decode(out); after['balance_db']=round(stereo_db(y),2)
    after['seconds']=round(len(y)/RATE,2)
    after['bytes']=out.stat().st_size
    if abs(after['balance_db'])>.5 or after['bytes']>=2_000_000 or not np.isfinite(y).all(): raise ValueError('master failed quality gates')
    if abs(after['lufs']-target)>1: raise ValueError(f'headroom prevents loudness match: {after}')
    return before,after

def main():
    p=argparse.ArgumentParser(); p.add_argument('--masters',type=Path,required=True); p.add_argument('--comparison',type=Path,required=True); p.add_argument('--out',type=Path,required=True); a=p.parse_args(); a.out.mkdir(parents=True,exist_ok=True)
    entries=[]; errors=[]
    for sound,(sid,author,title,target,trim,surge,lp) in SOURCES.items():
        long=a.masters/f'{sound}.ogg'; excerpt=not long.is_file(); src=a.comparison/f'{sound}-{sid}.wav' if excerpt else long
        dest=a.out/f'{sound}.ogg'
        try:
            before,after=master(src,dest,target,surge,lp,excerpt)
            entries.append(dict(sound=sound,id=sid,author=author,title=title,source='30-second level-matched lossy excerpt; audition only' if excerpt else 'previous lossy preview master; audition only',before=before,**after,target_lufs=target,trim_db=trim,playback_lufs=round(after['lufs']+trim,1),sha256=hashlib.sha256(dest.read_bytes()).hexdigest()))
            print(sound,before,after,flush=True)
        except (OSError,ValueError,subprocess.SubprocessError) as e:
            dest.unlink(missing_ok=True); errors.append(f'{sound}: {e}'); print(errors[-1],flush=True)
    (a.out/'candidate-report.json').write_text(json.dumps({'candidates':entries,'errors':errors},indent=2)+'\n')
    return int(bool(errors))
if __name__=='__main__': raise SystemExit(main())
