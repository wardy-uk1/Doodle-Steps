"""Colour by numbers. Finds the closed shapes in pictures we already have, and gives each one a colour.
Writes assets/numbers.txt (the list) and one n_<id>.txt each. Run by make.py."""
import math, os, collections
from shapes import flat, LineString, Polygon, Point, unary_union
from lib import *
from pages import pl, cir, ls
from shapely.geometry import box, MultiPolygon
from shapely.ops import polygonize, polylabel
from shapely.prepared import prep
from shapely.strtree import STRtree
COL=dict(k="1E2A4A",r="E0392B",o="FF8A1F",y="FFC93C",g="7CC242",G="1F8A5B",b="39B7E8",B="2B62C9",p="8A56C9",P="F277AE",n="8A5A33",s="F2BE98",a="8E99A8",w="FFFFFF",c="FFE9B0",t="2FA7A0",l="FBC4DB",m="8E2A4F",S="BFE6F7",L="CDE8A6",d="5B6878",v="C9B3EA")
FR=box(8,8,792,592)
wave=lambda y,a,n,ph=0:[(x,y+a*math.sin(x/800*n*2*math.pi+ph)) for x in range(0,801,20)]
under=lambda pts:Polygon(list(pts)+[(800,620),(0,620)]).buffer(0)
def cloud(x,y,r): return unary_union([cir(x,y,r),cir(x+r*1.1,y-r*.35,r*1.15),cir(x+2.2*r,y,r)])
def scene(k):
    """Shapes behind the picture, furthest first."""
    if k=="land": return [(FR,"S"),(cir(85,85,46),"y"),(cloud(560,75,26),"w"),(under(wave(430,26,1.2)),"L"),(under(wave(500,16,1.6,2)),"g")]
    if k=="grass": return [(FR,"S"),(cir(715,85,46),"y"),(cloud(70,95,26),"w"),(under(wave(470,14,1.4)),"g")]
    if k=="sea": return [(FR,"S"),(cir(100,95,46),"y"),(cloud(600,90,26),"w"),(under(wave(470,10,5)),"b"),(under(wave(530,10,5,2)),"B")]
    if k=="deep": return [(FR,"b"),(under(wave(320,16,3)),"t"),(under(wave(500,18,1.5)),"c")]+[(unary_union([cir(x,y,13),cir(x+3,y-34,11),cir(x-3,y+34,14),cir(x,y+70,15)]),"G") for x,y in [(70,430),(735,420)]]
    if k=="space": return [(FR,"k"),(cir(100,480,58),"o"),(cir(690,470,44),"p"),(cir(640,300,18),"t")]
    if k=="snow": return [(FR,"B"),(cir(90,90,44),"y"),(under(wave(400,22,1.3,1)),"S"),(under(wave(490,12,1.6)),"w")]
    if k=="party": return [(FR,"v")]+[(Polygon([(400,330)]+[(400+900*math.cos(math.radians(a+j)),330+900*math.sin(math.radians(a+j))) for j in (0,7,15)]),"l") for a in range(0,360,30)]
    if k=="room": return [(FR,"c")]+[(box(x,0,x+66,450),"y") for x in range(60,800,133)]+[(box(0,450,800,600),"n")]
    if k=="table": return [(FR,"S")]+[(box(x*114.3,y*100,x*114.3+114.3,y*100+100),"b") for x in range(7) for y in range(6) if (x+y)%2]
    return [(FR,"S")]
KIDS=[ # id, level, behind, a colour for each step, shapes to correct: x,y,colour
 ("car",1,"land","rrkawy",[]),("house",1,"land","crnbnP",[]),("boat",1,"sea","rnyowB",[]),("rocket",1,"space","wyraoy",[]),("butterfly",1,"grass","kopkP",[]),
 ("ladybird",1,"grass","rkkkwk",[]),("mushroom",1,"grass","rcwnrG",[]),("cupcake",1,"party","bPrPby",[]),("f_icelolly",1,"party","rnyob",[]),("h_snowman",1,"snow","wwkkornkw",[]),
 ("h_gingerbread",1,"party","nwrwr",[]),("rainbow",1,"grass","roywwy",[]),
 ("castle",2,"land","aranyP",[]),("lighthouse",2,"sea","wayrnyd",[(400,300,"r"),(372,445,"r")]),("owl",2,"grass","nnyocsn",[(410,416,"c")]),("train",2,"land","rGkkSwn",[]),("tractor",2,"land","kkGGSa",[]),
 ("parrot",2,"grass","royBnw",[]),("f2_sundae",2,"party","SbPnros",[]),("m_robot1",2,"room","byrPySa",[]),("j_toucan",2,"grass","koywprn",[]),("u_clown",2,"deep","oooowS",[]),
 ("treehouse",3,"land","norsgbnr",[(567,465,"-")]),("mermaid",3,"deep","srspttPS",[(411,356,"p"),(602,474,"p")]),("balloonride",3,"land","rynnnow",[]),("x_basil",3,"land","rygbywky",[]),("fireengine",3,"land","rkaSyyay",[]),
 ("f2_breakfast",3,"table","wwnory",[]),("dress",3,"party","pppyy",[]),("dragon",3,"land","gggLrywo",[(288,95,"y")])]
def lines_of(steps): return [[LineString(p) for q in ps for p in flat(q) if len(p)>1] for _,ps in steps]
def faces_of(lns): return [f for f in polygonize(unary_union(lns)) if f.area>12]
def longer(x,d=3.5):
    """Lines that almost touch: a little longer at each end, only for finding the closed shapes."""
    c=list(x.coords)
    if x.is_ring or len(c)<2: return x
    def e(a,b): h=math.hypot(a[0]-b[0],a[1]-b[1]) or 1; return (a[0]+(a[0]-b[0])/h*d,a[1]+(a[1]-b[1])/h*d)
    return LineString([e(c[0],c[1])]+c+[e(c[-1],c[-2])])
def kid(P,i,lv,bg,cols,fix):
    p=next(x for x in P if x[0]==i); st=p[4]; assert len(cols)==len(st),(i,len(st),len(cols))
    ln=lines_of(st); allp=sum(ln,[]); far=[longer(x,16 if i=="rainbow" else 3.5) for x in allp]; own=[]
    for k,l in enumerate(ln):
        for x in l:
            q=Polygon(x.coords).buffer(0) if len(x.coords)>3 else None
            if q is not None and q.area>30: own.append((q.area*(1 if x.is_ring or Point(x.coords[0]).distance(Point(x.coords[-1]))<4 else 1.02),q,k))
    body=unary_union(faces_of(far)) ; holes=[Point(x,y) for x,y,c in fix if c=="-"]
    if holes: body=body.difference(unary_union([f for f in faces_of(far) if any(f.contains(h) for h in holes)]))
    sc=scene(bg); cov=body; out=list(allp); find=list(far); grow=FR.buffer(.5)
    for q,c in reversed(sc):
        q=q.intersection(FR)
        for x in ls(q): 
            if q.equals(FR): z=[x]
            else: z=ls(x.intersection(FR.buffer(-.05)).difference(cov.buffer(-.4)))
            out+=z; find+=[longer(y,1.5) for y in z]
        cov=cov.union(q)
    F=[]
    for f in polygonize(unary_union([x.intersection(FR.buffer(.5)) for x in find])):
        if f.area<12: continue
        r=f.representative_point(); c=next((c for x,y,c in fix if c!="-" and f.contains(Point(x,y))),None)
        if c is None:
            if body.contains(r):
                o=sorted([(a,k) for a,q,k in own if q.contains(r)]); 
                if o: c=cols[o[0][1]]
                else: e=f.exterior.buffer(1.5); c=cols[max(range(len(ln)),key=lambda k:sum(x.intersection(e).length for x in ln[k]))]
            else: c=next((c for q,c in reversed(sc) if q.contains(r)),"S")
        F.append((f,c))
    return p[1],F,out
# ---- grown-up pages: shapes that match by symmetry get the same colour
LAT={"tiles":(130,130,10,40),"cubes":(46*1.732*2,46*3,10,20),"fans":(111,74,10,60),"quilt":(780,580,10,10)}
GROWN=[("grand","yorpPtBkS"),("lotus","PlpvtSyB"),("star","SyroBPtm"),("hearts","lrPmyopv"),("leaves","gGLtyonS"),("many","roygtBpP"),("tiles","BSytorwb"),("cubes","tyPB"),("fans","kyrtco"),("quilt","rcBtyPgp")]
def grown(P,i,pal):
    p=next(x for x in P if x[0]=="z_"+i); fixed={}; lns=[LineString(q) for s in p[4][0][1] for q in flat(s) if len(q)>1]
    fs=faces_of(lns); fs=sorted([f for f in fs if f.area>20],key=lambda f:-f.area); keys=[]; seen=[]
    for f in fs:
        x,y=f.centroid.x,f.centroid.y; ar=round(math.log(f.area)*4)
        if i in LAT:
            a,b,x0,y0=LAT[i]; k=(round(((x-x0+2)%a)/8),round(((y-y0+2)%b)/8)) if f.area>60 else ("s",)
            if i=="cubes":
                j=min(range(-1,10),key=lambda j:min(math.hypot(x-(n*79.67+(39.84 if j%2 else 0)+10),y-(j*69+20)) for n in range(-1,12))); n=min(range(-1,12),key=lambda n:abs(x-(n*79.67+(39.84 if j%2 else 0)+10)))
                ang=math.degrees(math.atan2(y-(j*69+20),x-(n*79.67+(39.84 if j%2 else 0)+10))); u=0 if -150<ang<-30 else 1 if -30<=ang<90 else 2; dot=len(f.exterior.coords)>14; k=(u,j%3,dot); fixed[k]="c" if dot else ("ytG","lPm","SbB")[j%3][u]
            if i=="quilt": u=int((x-10)//156); v=int((y-10)//145); w=round(math.hypot(x-(88+u*156),y-(82.5+v*145))/9); k=((u*3+v*5)%10,w,ar//2)
        elif i=="many" and False: u=round((x-107.5)/195); v=round((y-106.7)/193.3); d=math.hypot(x-107.5-u*195,y-106.7-v*193.3); k=(round(d/5),(u+v)%3) if d<95 else ("f",ar//3)
        else:
            # the same distance from the middle and about the same size: one of a set
            if i=="many": u=max(0,min(3,round((x-107.5)/195))); v=max(0,min(2,round((y-106.7)/193.3))); d=math.hypot(x-107.5-u*195,y-106.7-v*193.3); out=d>100; g=(u+v)%3
            else: d=math.hypot(x-400,y-300); out=d>292; g=0
            if out: d=0; g="out"
            k=next((s for s in seen if s[0]==g and abs(s[1]-d)<7 and abs(math.log(f.area/s[2]))<(.5 if out else .42)),None)
            if k is None: k=(g,d,f.area); seen.append(k)
        keys.append(k)
    t=STRtree(fs); nb=collections.defaultdict(set); area=collections.Counter()
    for a,f in enumerate(fs):
        area[keys[a]]+=f.area
        for b in t.query(f.buffer(.5)):
            if b!=a and fs[b].buffer(.5).intersection(f).area>4: nb[keys[a]].add(keys[b])
    c={}; use=collections.Counter()
    for k,_ in area.most_common():
        if k in fixed: c[k]=fixed[k]; continue
        bad=collections.Counter(c[q] for q in nb[k] if q in c and q!=k); x=min(pal,key=lambda q:(bad[q]*1e6+use[q]*1.0+pal.index(q))); c[k]=x; use[x]+=area[k]
    return p[1],[(f,c[k]) for f,k in zip(fs,keys)],lns
def write(i,name,lv,F,lns,small,out):
    order=[c for c,_ in collections.Counter({c:0 for c in ""}).items()]; tot=collections.Counter()
    rows=[]
    for f,c in F:
        f=f.simplify(.4); f=f if f.geom_type=="Polygon" and f.is_valid else f.buffer(0)
        if f.is_empty or f.geom_type!="Polygon": continue
        try: q=polylabel(f,1.0)
        except Exception: q=f.representative_point()
        r=q.distance(f.boundary)
        if small>5: # keep the number off any loose lines inside the shape
            g=f.difference(unary_union([x for x in lns if x.intersects(f)]).buffer(3)); b=None
            for z in getattr(g,"geoms",[g]):
                if z.is_empty or z.area<60: continue
                w=polylabel(z,1.0); e=w.distance(z.boundary)
                if b is None or e>b[1]: b=(w,e)
            if b and b[1]>7.5: q=b[0]; r=max(b[1],small)
        rows.append((f,c,q.x,q.y,r)); 
        if c!="w" and r>=small: tot[c]+=1
    pal=[c for c in COL if tot[c]]; rows.sort(key=lambda r:-r[0].area)
    T=[" ".join(COL[c] for c in pal)]
    for f,c,x,y,r in rows:
        d="".join("M"+" L".join(pt(*q) for q in ring.coords[:-1])+" Z" for ring in [f.exterior]+list(f.interiors))
        T.append("%d %s %s %s %s"%(pal.index(c)+1,fz(x),fz(y),fz(r),d) if c in pal and r>=small else "0 %s %s"%(COL[c],d))
    for x in lns if small>5 else []: # the detailed ones are drawn from their shapes
        x=x.simplify(.3); co=list(x.coords); T.append("- "+L(*sum([list(a) for a in co],[])))
    open(os.path.join(out,"n_%s.txt"%i),"w").write("\n".join(T)+"\n"); n=sum(tot.values())
    return "%s|%s|%d|%d"%(i,name,lv,n)
fz=f
def build(P,out):
    rows=[]
    for a in KIDS: n,F,ln=kid(P,*a); rows.append(write(a[0],n,a[1],F,ln,6.5,out))
    for i,pal in GROWN: n,F,ln=grown(P,i,pal); rows.append(write(i,n,3,F,ln,4.6,out))
    open(os.path.join(out,"numbers.txt"),"w").write("\n".join(rows)+"\n"); return rows
if __name__=="__main__":
    import sys; sys.argv=["x"]
