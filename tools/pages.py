"""Building blocks for the detailed colouring pages. Shapes are laid down back to front, like cut paper: each one hides what is behind it."""
from lib import *
from shapes import flat, ps, tp, LineString, Polygon, Point, unary_union
from shapely.geometry import box, MultiLineString
from shapely.affinity import rotate, translate, scale as sc_
from shapely.prepared import prep
import random
FRAME=box(10,10,790,590)
def pl(p): # path string or points to polygon
    if isinstance(p,str): return unary_union([Polygon(a).buffer(0) for a in flat(p) if len(a)>3])
    return Polygon(p).buffer(0)
def sm_(pts): return pl(SC(list(pts)))
def cir(x,y,r,ry=None,rot=0): return pl(O(x,y,r,ry or r,rot))
def cur(*pts): return LineString(flat(S(list(pts)))[0])
def seg(*a): return LineString(list(zip(a[::2],a[1::2])))
def arc(*a): return LineString(flat(A(*a))[0])
def pol(x,y,r,k): return (x+r*math.cos(math.radians(k)),y+r*math.sin(math.radians(k)))
def ls(g):
    if g.is_empty: return []
    if g.geom_type=='LineString': return [g]
    if g.geom_type=='LinearRing': return [LineString(g.coords)]
    if g.geom_type=='Polygon': return [LineString(g.exterior.coords)]+[LineString(i.coords) for i in g.interiors]
    return sum([ls(x) for x in getattr(g,'geoms',[])],[])
class Page:
    def __init__(s,frame=True): s.it=[]; s.frame=frame
    def add(s,p,*dec,edge=True,inset=0):
        """A shape and the lines inside it."""
        if isinstance(p,(str,list)): p=pl(p)
        d=[]; q=p.buffer(-inset) if inset else p; pq=prep(q)
        def put(x):
            if isinstance(x,(list,tuple)):
                for y in x: put(y)
                return
            y=pl(x).boundary if isinstance(x,str) else (x.boundary if x.geom_type in('Polygon','MultiPolygon') else x)
            if y.is_empty or not pq.intersects(y): return
            d.extend(ls(y if pq.contains(y) else y.intersection(q)))
        put(dec)
        s.it.append((p,(ls(p.boundary) if edge else [])+d)); return p
    def lines(s,*xs): s.it.append((Polygon(),sum([ls(x.boundary if x.geom_type=='Polygon' else x) for x in xs],[])))
    def out(s):
        cov=Polygon(); res=[]
        for p,l in reversed(s.it):
            pc=cov.buffer(-.3) if not cov.is_empty else cov; pp=prep(pc); fr=prep(FRAME)
            for x in l:
                if not fr.contains(x): x=x.intersection(FRAME)
                if not cov.is_empty and pp.intersects(x):
                    if pp.contains(x): continue
                    x=x.difference(pc)
                res+=[y for y in ls(x) if y.length>5]
            if not p.is_empty: cov=cov.union(p.buffer(.05))
        if s.frame: res.append(LineString(FRAME.exterior.coords))
        from shapely.ops import linemerge
        o_=[]
        for y in res:
            c=list(y.simplify(.35).coords)
            if len(c)>1: o_.append(L(*sum([list(a) for a in (c[:-1] if c[0]==c[-1] and len(c)>3 else c)],[]))+(" Z" if c[0]==c[-1] and len(c)>3 else ""))
        return o_
# ---- fillings
def conc(p,gap,n=1): return [p.buffer(-gap*i) for i in range(1,n+1) if not p.buffer(-gap*i).is_empty]
def grid(p,gap,m=0): 
    a,b_,c,d=p.bounds; return a-m,b_-m,c+m,d+m
def hatch(p,ang=0,gap=12):
    x,y=p.centroid.x,p.centroid.y; a,b_,c,d=p.bounds; R_=math.hypot(c-a,d-b_)
    return [rotate(seg(x-R_,y+k*gap,x+R_,y+k*gap),ang,origin=(x,y)) for k in range(-int(R_/gap),int(R_/gap)+1)]
def cross(p,ang=45,gap=16): return hatch(p,ang,gap)+hatch(p,ang+90,gap)
def wavy(p,gap=14,amp=5,wl=36,ang=0):
    x,y=p.centroid.x,p.centroid.y; a,b_,c,d=p.bounds; R_=math.hypot(c-a,d-b_)+amp+4; o_=[]
    for k in range(-int(R_/gap)-1,int(R_/gap)+2):
        o_.append(rotate(LineString([(x-R_+t_*4,y+k*gap+amp*math.sin((t_*4)/wl*2*math.pi)) for t_ in range(int(R_/2)+2)]),ang,origin=(x,y)))
    return o_
def scales(p,r=14,ang=0,rib=False):
    x,y=p.centroid.x,p.centroid.y; a,b_,c,d=p.bounds; R_=math.hypot(c-a,d-b_)/2+r*2; o_=[]; n=int(R_/r)+1
    for j in range(-n,n+1):
        for i in range(-n//2-1,n//2+2):
            cx=x+i*2*r+(r if j%2 else 0); cy=y+j*r; o_.append(rotate(arc(cx,cy,r,r,0,180),ang,origin=(x,y)))
            if rib: o_.append(rotate(arc(cx,cy,r*.5,r*.5,0,180),ang,origin=(x,y)))
    return o_
def spots(p,gap=16,r=4,inset=3):
    a,b_,c,d=p.bounds; q=prep(p.buffer(-inset-r)); o_=[]; j=0; y=b_
    while y<d:
        x=a+(gap/2 if j%2 else 0)
        while x<c:
            if q.contains(Point(x,y)): o_.append(cir(x,y,r))
            x+=gap
        y+=gap*.87; j+=1
    return o_
def bricks(p,w=24,h=12):
    a,b_,c,d=p.bounds; o_=[]; y=b_; j=0
    while y<d:
        o_.append(seg(a,y,c,y)); x=a+(w/2 if j%2 else 0)
        while x<c: o_.append(seg(x,y,x,y+h)); x+=w
        y+=h; j+=1
    return o_
def honey(p,r=11):
    a,b_,c,d=p.bounds; o_=[]; i=0; x=a
    while x<c+r:
        y=b_+(r*.866 if i%2 else 0)
        while y<d+r: o_.append(LineString([pol(x,y,r,60*k) for k in range(7)])); y+=r*1.732
        x+=r*1.5; i+=1
    return o_
def tri(p,g_=18): return hatch(p,0,g_*.866)+hatch(p,60,g_*.866)+hatch(p,120,g_*.866)
def swirl(x,y,r,turn=2.2,a0=0,d=1): return LineString([pol(x,y,r*(1-t_/140),a0+d*360*turn*t_/140) for t_ in range(134)])
def blooms(p,gap=26,r=9,seed=1):
    a,b_,c,d=p.bounds; q=prep(p.buffer(-r)); o_=[]; j=0; y=b_+4
    while y<d:
        x=a+(gap/2 if j%2 else 0)
        while x<c:
            if q.contains(Point(x,y)): o_+=[cir(*pol(x,y,r*.62,72*k+j*20),r*.4) .difference(cir(x,y,r*.34)) for k in range(5)]+[cir(x,y,r*.34)]
            x+=gap
        y+=gap*.87; j+=1
    return o_
def tangle(p,k):
    """One of a dozen hand-drawn looking fillings."""
    if p.is_empty or p.area<30: return []
    k%=12; f=[lambda:conc(p,6,6),lambda:hatch(p,30,9),lambda:scales(p,10),lambda:spots(p,17,5),lambda:cross(p,45,14),lambda:wavy(p,11,4,30),lambda:bricks(p,22,11),lambda:honey(p,10),
        lambda:tri(p,20),lambda:hatch(p,-45,16)+spots(p,16,2.6),lambda:blooms(p,25,9),lambda:scales(p,13,180,True)][k]; return f()
# every filling stays inside its own shape
def _in(f_):
    def g_(p,*a,**k):
        if p.is_empty: return []
        q=prep(p); o_=[]
        for x in f_(p,*a,**k):
            x=x.boundary if x.geom_type in('Polygon','MultiPolygon') else x
            if q.contains(x): o_.append(x)
            elif q.intersects(x): o_+=ls(x.intersection(p))
        return o_
    return g_
scales=_in(scales); hatch=_in(hatch); wavy=_in(wavy); honey=_in(honey); bricks=_in(bricks)
# ---- plants
def leafp(x,y,l,w,ang,bend=0): 
    pts=[(0,0),(l*.25,-w*.42),(l*.55,-w*.5),(l*.82,-w*.24),(l,bend*.5),(l*.82,w*.24),(l*.55,w*.5),(l*.25,w*.42)]
    g=pl(L(0,0)+" C%s %s %s C%s %s %s Z"%(pt(l*.25,-w*.75),pt(l*.7,-w*.62),pt(l,bend),pt(l*.7,w*.62),pt(l*.25,w*.75),pt(0,0))); return translate(rotate(g,ang,origin=(0,0)),x,y)
def leaf(P_,x,y,l,w,ang,k=0,n=5):
    q=leafp(x,y,l,w,ang); T=lambda *c:[translate(rotate(z_,ang,origin=(0,0)),x,y) for z_ in c]; mid=T(seg(0,0,l*.96,0)); v=[]
    if k==0: v=sum([T(seg(l*i/(n+1),0,l*i/(n+1)+w*.45,-w*.6),seg(l*i/(n+1),0,l*i/(n+1)+w*.45,w*.6)) for i in range(1,n+1)],[])
    elif k==1: v=[leafp(*pol(x,y,l*.14,ang),l*.7,w*.55,ang)]
    elif k==2: mid=[]; v=0 or spots(q,11,3)
    elif k==3: v=conc(q,5,3); mid=[]
    P_.add(q,mid,v); return q
def petalp(x,y,r0,r1,w,ang,tip=0.0):
    l=r1-r0; g=pl(L(0,0)+" C%s %s %s C%s %s %s Z"%(pt(l*.3,-w*.75),pt(l*(.92-tip*.25),-w*(.72-tip*.4)),pt(l,0),pt(l*(.92-tip*.25),w*(.72-tip*.4)),pt(l*.3,w*.75),pt(0,0)))
    return translate(rotate(translate(g,r0,0),ang,origin=(0,0)),x,y)
def flower(P_,x,y,r,n=8,rot=0,k=0,rows=2,tip=.0):
    for j in range(rows):
        R_=r*(1-.3*j); w=2*math.pi*R_*.62/n*1.25
        for i in range(n):
            q_=rot+360*(i+(.5 if j%2 else 0))/n; q=petalp(x,y,r*.12,R_,w,q_,tip); d=[]
            if k==0: d=[petalp(x,y,r*.2,R_*.78,w*.5,q_,tip)]
            elif k==1: d=[seg(*pol(x,y,r*.2,q_),*pol(x,y,R_*.8,q_)),seg(*pol(x,y,r*.2,q_),*pol(x,y,R_*.72,q_-11*8/n)),seg(*pol(x,y,r*.2,q_),*pol(x,y,R_*.72,q_+11*8/n))]
            elif k==2: d=[cir(*pol(x,y,R_*.72,q_),r*.07),arc(*pol(x,y,R_*.5,q_),r*.1,r*.1,q_-90,q_+90)]
            P_.add(q,d)
    c=cir(x,y,r*.27); P_.add(c,cir(x,y,r*.18),[cir(*pol(x,y,r*.225,360*i/12),r*.03) for i in range(12)] if r>38 else [],cross(cir(x,y,r*.18),45,max(5,r*.09)) if k!=2 and r>30 else [])
def rose(P_,x,y,r,rot=0):
    for j,(R_,n) in enumerate([(1,6),(.8,5),(.6,5),(.42,4),(.26,3)]):
        for i in range(n):
            q_=rot+j*31+360*i/n; cx,cy=pol(x,y,r*R_*.5,q_); q=cir(cx,cy,r*R_*.56,r*R_*.62,q_); P_.add(q,arc(cx,cy,r*R_*.44,r*R_*.49,-65,65,q_) if j<4 else [])
    P_.add(cir(x,y,r*.13),swirl(x,y,r*.12,1.6,rot))
def tulip(P_,x,y,r,rot=0):
    T=lambda g_:rotate(g_,rot,origin=(x,y))
    for s in (-1,1): P_.add(T(pl(L(x,y+r)+" C%s %s %s C%s %s %s Z"%(pt(x+s*r*1.0,y+r*.7),pt(x+s*r*.95,y-r*.2),pt(x+s*r*.72,y-r),pt(x+s*r*.4,y-r*.4),pt(x,y),pt(x,y+r)))),T(cur((x+s*r*.15,y+r*.8),(x+s*r*.62,y+r*.2),(x+s*r*.68,y-r*.7))))
    q=T(petalp(x,y+r,0,r*2,r*1.05,-90,.6)); P_.add(q,T(petalp(x,y+r*.8,0,r*1.45,r*.55,-90,.6)),T(seg(x,y+r*.8,x,y-r*.5)))
def berry(P_,x,y,r): P_.add(cir(x,y,r),arc(x,y,r*.6,r*.6,180,270))
def stem(P_,pts,w=5): P_.add(tp(pts,[w/2]*len(pts)))
# ---- mandalas: rings are given from the middle outwards and drawn from the outside in
def mandala(P_,x,y,rings,rot=-90):
    r=0; R_=[]
    for g_ in rings: R_.append((r,)+g_); r+=g_[1]
    for r0,kind,h,n,*z in reversed(R_):
        r1=r0+h; st=360/n if n else 0; off=z[0]*st if z else 0; w=2*math.pi*(r0+h*.6)/n if n else 0
        if kind=='band': P_.add(cir(x,y,r1),cir(x,y,r0) if r0>2 else []); continue
        if kind=='petal':
            for i in range(n): q_=rot+off+i*st; P_.add(petalp(x,y,r0*.72,r1,w*1.12,q_,.5),petalp(x,y,r0*.9,r1-h*.17,w*.72,q_,.5),petalp(x,y,r0,r1-h*.42,w*.36,q_,.5),cir(*pol(x,y,r1-h*.25,q_),min(4,h*.07)) if h>30 else [])
        elif kind=='round':
            for i in range(n): q_=rot+off+i*st; c_=pol(x,y,r0+h*.42,q_); P_.add(cir(*c_,w*.56,h*.58,q_+90),cir(*c_,w*.4,h*.42,q_+90),cir(*c_,w*.2,h*.21,q_+90))
        elif kind=='spike':
            for i in range(n): q_=rot+off+i*st; a=[pol(x,y,r0*.9,q_-st*.5),pol(x,y,r1,q_),pol(x,y,r0*.9,q_+st*.5)]; t_=Polygon(a+[(x,y)]); P_.add(t_,conc(t_,max(4,h*.12),2),cir(*pol(x,y,r0+h*.35,q_),min(5,h*.12)))
        elif kind=='heart':
            for i in range(n): q_=rot+off+i*st; hs=min(h*.52,w*.5); hh=rotate(pl(heart(*pol(x,y,r0+h*.5,q_),hs)),q_+90,origin=pol(x,y,r0+h*.5,q_)); P_.add(hh,conc(hh,hs*.24,2))
            P_.it.insert(len(P_.it)-n,(cir(x,y,r1),ls(cir(x,y,r1).boundary)))
        elif kind=='bead':
            P_.add(cir(x,y,r1),[cir(*pol(x,y,r0+h/2,rot+off+i*st),min(h*.36,w*.42)) for i in range(n)],cir(x,y,r0))
        elif kind=='ray':
            P_.add(cir(x,y,r1),[seg(*pol(x,y,r0,rot+off+i*st),*pol(x,y,r1,rot+off+i*st)) for i in range(n)],[arc(*pol(x,y,r1-3,rot+off+(i+.5)*st),w*.3,w*.3,rot+off+(i+.5)*st+90,rot+off+(i+.5)*st+270) for i in range(n)] if h>14 else [])
        elif kind=='zig':
            P_.add(cir(x,y,r1),LineString([pol(x,y,r1 if i%2 else r0,rot+off+i*st/2) for i in range(2*n+1)]),[cir(*pol(x,y,r0+h*.32,rot+off+(i)*st+st*.5*1),0.1) for i in ()],[cir(*pol(x,y,r0+h*.27,rot+off+(i+.5)*st-st*.5),min(h*.14,w*.12)) for i in range(n)])
        elif kind=='leaf':
            for i in range(n):
                q_=rot+off+i*st; b_=pol(x,y,r0*.94,q_)
                for s in (-1,1): leaf(P_,*b_,h*.92,w*.3,q_+s*min(34,st*.62),1)
                leaf(P_,*b_,h*1.05,w*.34,q_,0,4)
