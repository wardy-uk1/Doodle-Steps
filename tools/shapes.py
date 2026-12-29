"""Helpers for building pictures from overlapping shapes: lines hidden behind a nearer shape are removed."""
from lib import *
from pics import P, pic, petals, q, U as BIG, l as SMALL
from shapely.geometry import LineString, Polygon, Point, MultiPoint
from shapely.ops import unary_union, linemerge
import re
class E(str): z=None; hid=False   # z None: a detail that is always fully drawn and hides nothing
def F(p,z=None,hid=False):
    e=E(p); e.z=z; e.hid=hid; return e
def flat(p):
    """Path string to lists of points (one per piece)."""
    out=[]; cur=[]; cmd=''; n=[]
    for k in re.findall(r'[MLCZ]|-?[\d.]+',p):
        if k in 'MLCZ':
            if k=='Z' and cur: cur.append(cur[0])
            cmd=k; continue
        n.append(float(k))
        if cmd=='M' and len(n)==2: 
            if cur: out.append(cur)
            cur=[tuple(n)]; n=[]; cmd='L'
        elif cmd=='L' and len(n)==2: cur.append(tuple(n)); n=[]
        elif cmd=='C' and len(n)==6:
            a=cur[-1]; b,c,d=(n[0],n[1]),(n[2],n[3]),(n[4],n[5]); m=max(4,int((math.dist(a,b)+math.dist(b,c)+math.dist(c,d))/6))
            for i in range(1,m+1):
                t=i/m; s=1-t; cur.append(tuple(s*s*s*a[j]+3*s*s*t*b[j]+3*s*t*t*c[j]+t**3*d[j] for j in (0,1)))
            n=[]
    if cur: out.append(cur)
    return out
def poly(p): return unary_union([Polygon(a).buffer(0) for a in flat(p) if len(a)>3])
def lines(g):
    if g.is_empty: return []
    gs=[x for x in getattr(g,'geoms',[g]) if x.geom_type=='LineString']
    if not gs: return []
    m=linemerge(gs) if len(gs)>1 else gs[0]
    return [x for x in getattr(m,'geoms',[m]) if x.length>9]
def ps(ln): 
    c=list(ln.simplify(.45).coords); s=L(*sum(c[:-1] if c[0]==c[-1] else c,())); return s+(" Z" if c[0]==c[-1] else "")
def outline(g):
    if g.geom_type!='Polygon': g=max(g.geoms,key=lambda a:a.area)
    return ps(LineString(g.exterior.coords))
def e(cx,cy,rx,ry=None,rot=0,z=None): return F(O(cx,cy,rx,ry,rot),z)
def em(cx,cy,rx,ry=None,rot=0,z=None,m=400): return [e(cx,cy,rx,ry,rot,z),e(2*m-cx,cy,rx,ry,-rot,z)]
def b(x,y,w,h,z=None): return F(R(x,y,w,h),z)
def rb(x,y,w,h,r=16,z=None): return F(outline(Polygon([(x+r,y+r),(x+w-r,y+r),(x+w-r,y+h-r),(x+r,y+h-r)]).buffer(r)),z)
def g(z,*a): return F(Z(*a),z)
def gm(z,*a,m=400): return [g(z,*a),g(z,*[2*m-v if i%2==0 else v for i,v in enumerate(a)])]
def c(pts,z=None): return F(SC(pts),z)
def cm(pts,z=None,m=400): return [c(pts,z),c(mir(pts,m),z)]
def o(*pts,z=50): return F(S(list(pts)),z)
def om(*pts,z=50,m=400): return [o(*pts,z=z),o(*mir(list(pts),m),z=z)]
def ln(*a,z=50): return F(L(*a),z)
def lm(*a,z=50,m=400): return [ln(*a,z=z),ln(*[2*m-v if i%2==0 else v for i,v in enumerate(a)],z=z)]
def a(cx,cy,rx,ry,a0,a1,rot=0,z=50): return F(A(cx,cy,rx,ry,a0,a1,rot),z)
def d(x,y,r=8): return e(x,y,r,z=90)
def dm(x,y,r=8,m=400): return [d(x,y,r),d(2*m-x,y,r)]
def sm(x,y,w,h=None): h=h or w*.35; return o((x-w,y),(x-w*.5,y+h*.75),(x,y+h),(x+w*.5,y+h*.75),(x+w,y),z=90)
def tp(pts,rs):
    """A tapering tube along a curve, as a shape."""
    f=flat(S(pts))[0]; ln_=LineString(f); n=max(6,int(ln_.length/9)); ks=[ln_.project(Point(p)) for p in pts]; ks[0]=0; ks[-1]=ln_.length
    cs=[]
    for i in range(n+1):
        k=ln_.length*i/n; p=ln_.interpolate(k); r=rs[-1]
        for j in range(len(ks)-1):
            if ks[j]<=k<=ks[j+1]+1e-6: r=rs[j]+(rs[j+1]-rs[j])*(k-ks[j])/max(1e-6,ks[j+1]-ks[j]); break
        cs.append(p.buffer(max(1.2,r),16))
    return unary_union([unary_union([x,y]).convex_hull for x,y in zip(cs,cs[1:])])
def t(pts,rs,z=None): return F(outline(tp(pts,rs)),z)
def tube(pts,w,z=None): return t(pts,[w/2]*len(pts),z)
def blob(z,*cs): return F(outline(unary_union([Point(x,y).buffer(r) for x,y,r in cs])),z)
def puff(cx,cy,r,z=None,n=9,ry=None): return F(scal(cx,cy,r,n,r*.28,ry),z)
def join_(parts,r=9,z=0):
    """Melts shapes into one outline and hands back which stretch belongs to which caption."""
    gs=[(cap,x if not isinstance(x,str) else poly(x)) for cap,xs in parts for x in xs]
    al=unary_union([x for _,x in gs]); al=al.buffer(r).buffer(-r)
    if al.geom_type!='Polygon': al=max(al.geoms,key=lambda k:k.area)
    ex=LineString(al.exterior.coords); n=int(ex.length/4); pts=[ex.interpolate(ex.length*i/n) for i in range(n)]
    bs=[(cap,x.boundary) for cap,x in gs]; lab=[min(bs,key=lambda k:k[1].distance(p))[0] for p in pts]
    for _ in range(3):   # absorb slivers
        runs=[]; 
        for i,v in enumerate(lab):
            if runs and runs[-1][0]==v: runs[-1][2]=i
            else: runs.append([v,i,i])
        for j,(v,i,k) in enumerate(runs):
            if k-i<7 and len(runs)>1: 
                for m in range(i,k+1): lab[m]=runs[j-1][0]
    s=next((i for i in range(n) if lab[i]!=lab[i-1]),0); order=list(range(s,n))+list(range(s)); out={cap:[] for cap,_ in parts}; run=[]; last=None
    for i in order+[s]:
        if last is not None and (lab[i]!=last or i==s and run): run.append(i); out[last].append(run); run=[]
        run.append(i); last=lab[i]
    st=[]
    for cap,_ in parts:
        w=[F(ps(LineString([(pts[i].x,pts[i].y) for i in ru])),z) for ru in out[cap] if len(ru)>3]
        if w: st.append((cap,w))
    whole=F(outline(al),z,True); st[0][1].append(whole); return st
def whole(st): return next(x for _,w in st for x in w if getattr(x,'hid',False))
def clip(p,shape): return [F(ps(x),60) for f in flat(p) for x in lines(LineString(f).intersection(poly(shape)))]
def fx(p,m=800): 
    out=[]; k=0
    for w in re.findall(r'[MLCZ]|-?[\d.]+',p):
        if w in 'MLCZ': out.append(w); continue
        out.append(f(m-float(w)) if k%2==0 else w); k+=1
    r=""
    for w in out: r+=(" " if r and not r[-1] in "MLC" else "")+w
    return r
def scene(id,name,group,lv,*steps,flip=False):
    al=[(x if isinstance(x,E) else F(x,50)) for _,xs in steps for x in xs]; occ=[(x.z,poly(x)) for x in al if x.endswith("Z") and x.z is not None]
    res=[]
    for cap,xs in steps:
        w=[]
        for x in xs:
            z=x.z if isinstance(x,E) else 50
            if getattr(x,'hid',False): continue
            near=[k for zz,k in occ if z is not None and zz>z]
            if near:
                cov=unary_union(near).buffer(-.6); fl=[LineString(k) for k in flat(x)]
                if any(k.intersects(cov) for k in fl): w+=[ps(y) for k in fl for y in lines(k.difference(cov))]; continue
            w.append(str(x))
        if w: res.append((cap,[fx(k) if flip else k for k in w]))
    pic(id,name,group,lv,*res)
