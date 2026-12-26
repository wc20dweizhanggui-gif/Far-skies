import numpy as np,subprocess
from pathlib import Path
sr=44100;t=np.arange(round(sr*6.78))/sr
rng=np.random.default_rng(74562128)
def env(start,attack,release,end):
 return np.clip((t-start)/attack,0,1)*np.clip((end-t)/release,0,1)
def sound(freq,phase=0):return np.sin(2*np.pi*freq*t+phase)
def note(at,freq,decay,weight):
 u=np.maximum(0,t-at)
 return (sound(freq)+.42*sound(freq*2.004)+.12*sound(freq*3.01))*np.exp(-u*decay)*np.minimum(u*64,1)*weight
def channel(k):
 a=sound(55)*.32+sound(82.41)*.17
 for i,f in enumerate([110,164.8138,220,293.665,329.63,493.883]):a+=(sound(f*(1+k*.0016),i)+.55*sound(f*(1-k*.0027),i*2))*.067*env(i*.14,1.15,1.5,4.02)
 for i,f in enumerate([220,329.63,440,554.36,659.255,987.767,1318.51]):
  a+=note(4.035+i*.115+k*.007,f,1.34,.11)
  a+=.06*sound(f*(1-k*.0018),i)*env(3.91,.5,1.82,6.7)
 white=rng.normal(0,1,len(t))
 def smooth(n):return np.convolve(white,np.hanning(n)/np.sqrt(n),'same')
 a+=smooth(240)*(.23*env(.05,.38,1.2,2.25)+.29*env(3.7,.39,.83,5.55))
 a+=smooth(24)*.095*env(1.8,2.3,.36,4.41)
 phase=np.cumsum((54+145*np.clip((t-1.1)/2.83,0,1)**3)/sr)*2*np.pi
 a+=(np.sin(phase)+np.sin(phase*2.007)*.36)*env(0,.88,.15,4.11)
 a+=np.sin(2*np.pi*(44*t-6*np.maximum(t-4.1,0)**2))*.34*env(4,.07,.7,5.33)
 return np.tanh(a*1.5)*env(0,.19,1.45,6.75)
data=(np.stack([channel(-1),channel(1)],axis=1)*23600).astype('<i2')
p=Path('resources/assets/farskies/sounds/transit.ogg');p.parent.mkdir(parents=True,exist_ok=True)
subprocess.run(['ffmpeg','-loglevel','error','-y','-f','s16le','-ar',str(sr),'-ac','2','-i','-','-c:a','libvorbis','-q:a','5',str(p)],input=data.tobytes(),check=True)
