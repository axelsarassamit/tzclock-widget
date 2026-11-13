"""Native continuous weather scenes using the AI Studio palette and original SVG paths.
Animators run in the launcher, not through repeated widget updates or image frames.
"""
from pathlib import Path
import xml.etree.ElementTree as E
A='http://schemas.android.com/apk/res/android';P='http://schemas.android.com/aapt'
E.register_namespace('android',A);E.register_namespace('aapt',P)
RES=Path(__file__).resolve().parents[1]/'app/src/main/res'
CLOUD='M46 76h126c17.7 0 32-13.4 32-30 0-15.4-12.3-28.1-28-29.8C171.2 6.8 158.6 0 144 0c-16.8 0-31.3 9.7-37.9 23.8C101.4 20.8 95.8 19 89.8 19c-14.2 0-26 10.3-28.4 23.8C44.4 44.3 31 57.5 31 73.5c0 .9 0 1.7.1 2.5H46z'
MOON='M42.6 43.4c-9.9 0-18-8-18-18 0-5.4 2.4-10.3 6.2-13.6C21.5 13 14.3 20.9 14.3 30.5c0 10.5 8.5 19 19 19 7.8 0 14.5-4.7 17.4-11.4-2.4 3.2-5.1 5.3-8.1 5.3z'
PALETTES={'clear_day':['#0D4782','#1B6EC2','#48A3E8'],'clear_night':['#040712','#0A1128','#172347'],'partly_cloudy':['#1B3B61','#315982','#567B9C'],'cloudy':['#212C3B','#344154','#465468'],'rain':['#0C1524','#17273E','#243852'],'thunderstorm':['#070514','#140F2B','#211842'],'snow':['#192638','#2D425C','#4B6584'],'fog':['#1A2431','#2F3D4D','#475769']}
def node(parent,tag,**values):return E.SubElement(parent,tag,{f'{{{A}}}{k}':str(v) for k,v in values.items()})
def circle(x,y,r):return f'M{x-r},{y} a{r},{r} 0 1,0 {r*2},0 a{r},{r} 0 1,0 {-r*2},0'
def path(parent,data,**values):return node(parent,'path',pathData=data,**values)
def gradient(path,colors,radial=None,vertical=False):
 attr=E.SubElement(path,f'{{{P}}}attr',{'name':'android:fillColor'})
 if radial:g=node(attr,'gradient',type='radial',centerX=radial[0],centerY=radial[1],gradientRadius=radial[2])
 else:g=node(attr,'gradient',type='linear',startX=0 if vertical else 189,startY=0 if vertical else -88,endX=0 if vertical else 411,endY=300 if vertical else 388)
 for offset,color in colors:node(g,'item',offset=offset,color=color)
def group(parent,name,**v):return node(parent,'group',name=name,**v)
for condition,palette in PALETTES.items():
 vector=E.Element('vector',{f'{{{A}}}{k}':v for k,v in dict(width='600dp',height='300dp',viewportWidth='600',viewportHeight='300').items()})
 targets={}
 def anim(name,prop,start,end,duration,reverse=False,delay=0,keys=None,ease=False):
  targets.setdefault(name,[]).append(dict(prop=prop,start=start,end=end,duration=duration,reverse=reverse,delay=delay,keys=keys,ease=ease))
 sky=path(vector,'M0,0 H600 V300 H0 Z');gradient(sky,list(zip([0,.52,1],palette)))
 def glow(name,x,y,r,colors):
  p=path(vector,circle(x,y,r),name=name);gradient(p,colors,(x,y,r));return p
 def cloud(i,x,y,width,color,alpha,duration,reverse=False):
  start=x+width*(.1 if reverse else -.12);end=x+width*(-.12 if reverse else .1)
  g=group(vector,f'cloud{i}',translateX=start,translateY=y,scaleX=width/220,scaleY=width/220)
  path(g,CLOUD,fillColor=color,fillAlpha=alpha)
  anim(f'cloud{i}','translateX',start,end,duration//2,True,ease=True)
 if condition in ['clear_day','partly_cloudy']:
  glow('sunBloom',552,40,150,[(0,'#70FFDF80'),(.45,'#35FDBA74'),(1,'#00FDBA74')])
  glow('sunCore',552,40,28,[(0,'#F2FFFADE'),(.55,'#BFFDE047'),(1,'#00FBBF24')])
  anim('sunCore','fillAlpha',.6,1,1000,True,ease=True)
  rays=group(vector,'sunRays',pivotX=536,pivotY=64)
  for i in range(12):
   g=group(rays,f'ray{i}',pivotX=536,pivotY=64,rotation=i*30)
   path(g,'M532,-56 H540 V-8 H532 Z',fillColor='#FDE68A',fillAlpha=.3)
  anim('sunRays','rotation',0,360,36000)
 if condition=='clear_night':
  glow('nebula',80,40,200,[(0,'#306366F1'),(1,'#006366F1')])
  glow('moonGlow',560,36,42,[(0,'#44BAE6FD'),(1,'#00BAE6FD')])
  moon=group(vector,'moon',translateX=540,translateY=16,scaleX=.625,scaleY=.625)
  path(moon,MOON,fillColor='#E6FEF3C7')
  for i in range(24):
   x=((i*4.3+(i%5)*3.1)%96+2)*6;y=((i*7.1+(i%3)*5.2)%68+4)*3
   g=group(vector,f'star{i}',translateX=x,translateY=y,scaleX=.85,scaleY=.85)
   path(g,circle(0,0,(1.5+i%3*.9)/2),name=f'starDot{i}',fillColor='#FFFFFF',fillAlpha=.25)
   duration=int((2.2+i%5*.7)*500);delay=int((i*.37%2.8)*1000)
   anim(f'starDot{i}','fillAlpha',.25,1,duration,True,delay,ease=True)
   for prop in ['scaleX','scaleY']:anim(f'star{i}',prop,.85,1.2,duration,True,delay,ease=True)
 if condition=='partly_cloudy':
  cloud(0,-24,8,224,'#FFFFFF',.34,18000);cloud(1,408,32,192,'#F1F5F9',.42,24000,True);cloud(2,200,188,176,'#E0F2FE',.2,28000)
 if condition=='cloudy':
  cloud(0,-32,-16,256,'#E2E8F0',.32,22000);cloud(1,360,16,240,'#CBD5E1',.28,26000,True);cloud(2,150,56,224,'#F1F5F9',.22,30000)
 if condition in ['rain','thunderstorm']:
  storm=condition=='thunderstorm'
  cloud(0,-32 if storm else -24,-24,288 if storm else 256,'#64748B' if storm else '#94A3B8',.42 if storm else .3,16000 if storm else 20000)
  cloud(1,344 if storm else 360,-16,256 if storm else 240,'#A5B4FC' if storm else '#CBD5E1',.3 if storm else .24,21000 if storm else 25000,True)
  for i in range(36 if storm else 28):
   x=(i*(2.9 if storm else 3.7)+(i%3)*(1.2 if storm else 1.4))%(104 if storm else 102)*6
   y=(i*67%340)-20;phase=(y+40)/360;fraction=(320-y)/360
   x0=x+18-60*phase
   g=group(vector,f'drop{i}',translateX=x0,translateY=y)
   length=(18 if storm else 14)+(i%4)*(8 if storm else 7)
   p=path(g,f'M0,0 L1.5,0 L-5.5,{length} L-7,{length} Z',fillColor='#BAE6FD' if storm else '#93C5FD',fillAlpha=.45+i%4*.14 if storm else .35+i%4*.15)
   duration=int((.38+i%5*.08 if storm else .52+i%5*.11)*1000)
   anim(f'drop{i}','translateY',y,y,duration,keys=[(0,y),(fraction,320),(min(.9999,fraction+.0001),-40),(1,y)])
   anim(f'drop{i}','translateX',x0,x0,duration,keys=[(0,x0),(fraction,x-42),(min(.9999,fraction+.0001),x+18),(1,x0)])
  if storm:
   path(vector,'M0,0 H600 V300 H0 Z',name='flash',fillColor='#4DC7D2FE',fillAlpha=0)
   g=group(vector,'boltPosition',translateX=496,translateY=8,scaleX=.8,scaleY=.8)
   path(g,'M42,0 L18,54 H36 L24,116 L62,48 H42 Z',name='bolt',fillColor='#FEF3C7',fillAlpha=0)
   keys=[(0,0),(.72,0),(.73,.85),(.75,.15),(.76,0),(.77,.95),(.8,0),(1,0)]
   for name in ['flash','bolt']:anim(name,'fillAlpha',0,0,5500,keys=keys)
 if condition=='snow':
  cloud(0,0,-24,256,'#E2E8F0',.22,28000)
  for i in range(28):
   x=(i*3.6+i%4*1.5)%98*6;y=i*83%300;fraction=(310-y)/320
   g=group(vector,f'flake{i}',translateX=x,translateY=y)
   path(g,circle(0,0,(3+i%4*1.8)/2),fillColor='#FFFFFF',fillAlpha=.45+i%4*.14)
   duration=int((2.8+i%6*.7)*1000)
   anim(f'flake{i}','translateY',y,y,duration,keys=[(0,y),(fraction,310),(min(.9999,fraction+.0001),-10),(1,y)])
   anim(f'flake{i}','translateX',x-10,x+14,duration//2,True,ease=True)
 if condition=='fog':
  for i,(y,scale,duration,color) in enumerate([(42,.12,13000,'#80CBD5E1'),(120,.105,16000,'#78E2E8F0'),(260,.085,19000,'#70F1F5F9')]):
   g=group(vector,f'fog{i}',translateX=300,translateY=y,scaleX=1.1,scaleY=scale)
   p=path(g,circle(0,0,370),name=f'fogPaint{i}',fillAlpha=.35);gradient(p,[(0,color),(.55,color),(1,'#00CBD5E1')],(0,0,370))
   anim(f'fog{i}','translateX',265,335,duration//2,True,ease=True)
   anim(f'fogPaint{i}','fillAlpha',.35,.65,duration//2,True,ease=True)
 scrim=path(vector,'M0,0 H600 V300 H0 Z');gradient(scrim,[(0,'#26000000'),(.5,'#33000000'),(1,'#73000000')],vertical=True)
 selector=E.Element('animated-selector')
 node(selector,'item',id='@+id/weather_idle',state_window_focused='false',drawable=f'@drawable/weather_{condition}_vector')
 node(selector,'item',id='@+id/weather_focused',state_window_focused='true',drawable=f'@drawable/weather_{condition}_vector')
 transition=node(selector,'transition',fromId='@id/weather_idle',toId='@id/weather_focused',reversible='false')
 av=node(transition,'animated-vector',drawable=f'@drawable/weather_{condition}_vector')
 for name,animations in targets.items():
  target=node(av,'target',name=name);attr=E.SubElement(target,f'{{{P}}}attr',{'name':'android:animation'});aset=node(attr,'set',ordering='together')
  for data in animations:
   attrs=dict(duration=data['duration'],repeatCount=-1,repeatMode='reverse' if data['reverse'] else 'restart',startOffset=data['delay'],interpolator='@android:interpolator/fast_out_slow_in' if data['ease'] else '@android:interpolator/linear')
   if data['keys'] is None:node(aset,'objectAnimator',propertyName=data['prop'],valueFrom=data['start'],valueTo=data['end'],valueType='floatType',**attrs)
   else:
    obj=node(aset,'objectAnimator',**attrs);holder=node(obj,'propertyValuesHolder',propertyName=data['prop'],valueType='floatType')
    for fraction,value in data['keys']:node(holder,'keyframe',fraction=fraction,value=value)
 for name,root in [(f'weather_{condition}_vector.xml',vector),(f'weather_{condition}_live.xml',selector)]:
  E.indent(root,space='    ');E.ElementTree(root).write(RES/'drawable'/name,encoding='utf-8',xml_declaration=True)
 # Remove the experimental frame-based implementation; only native vectors ship.
 for extra in [RES/'drawable-v28'/f'weather_{condition}_live.xml',RES/'drawable-nodpi-v28'/f'weather_{condition}_motion.webp']:
  if extra.exists():extra.unlink()
 print(condition,len(targets),'native animated targets')
