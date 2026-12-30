"""Dot to dot: the outline of a picture we already have, as numbered dots, with the inside lines already drawn. Writes assets/dots.txt."""
import math, os
from by_numbers import lines_of, faces_of, longer, ls
from shapes import LineString, Polygon, Point, unary_union
from lib import *
EASY="s_star:10 fish:16 mushroom:14 h_tree:15 rocketship:18 whale:18 house:12 cat:20 duck:20 f_icelolly:12 car:24 snail:20 rabbit:22 tulip:16".split()
MID="shark:38 penguin:34 lighthouse:36 castle:44 dolphin:38 teddy:44 plane:40 turtle:38 rockinghorse:46 pumpkin:34 flamingo:42 submarine:40 butterfly:44 longneck:40".split()
HARD="dragon:90 phoenix:100 parasaur:86 stego:96 trex:90 wingedhorse:104 x_towerbridge:88 x_palace:84 spino:100 mermaid:88 brachio:80 x_eiffel:92".split()
WIDE={'elephant':16,'u_seahorse':16,'parasaur':3.5,'trex':16,'snail':16,'brachio':16}
def ring(p):
    extra=WIDE.get(p[0],3.5)
    st=p[4]; allp=sum(lines_of(st),[]); fs=faces_of([longer(x,extra) for x in allp]); u=unary_union([f.buffer(1.2) for f in fs]); u=max(getattr(u,'geoms',[u]),key=lambda g:g.area); return Polygon(u.exterior).buffer(-1.2),allp
def choose(q,n):
    c=LineString(q.exterior.coords); T=c.length; lo,hi=.2,60
    for _ in range(30):
        m=(lo+hi)/2; k=len(q.exterior.simplify(m).coords)-1
        if k>n*.8: lo=m
        else: hi=m
    gap=max(T/n*.42,15); ds=[]
    for x in sorted(c.project(Point(a)) for a in q.exterior.simplify(hi).coords[:-1]):
        if all(min(abs(x-y),T-abs(x-y))>gap for y in ds): ds.append(x)
    while len(ds)<n:
        ds.sort(); g=[((ds[(i+1)%len(ds)]-ds[i])%T or T,ds[i]) for i in range(len(ds))]; b,a=max(g)
        if b<gap*2: break
        ds.append((a+b/2)%T)
    ds.sort(); pts=[c.interpolate(x) for x in ds]; pts=[(a.x,a.y) for a in pts]
    if Polygon(pts).exterior.is_ccw: pts=pts[::-1] # screen y points down, so this goes round clockwise
    pts=pts[::-1] if sum(x0*y1-x1*y0 for (x0,y0),(x1,y1) in zip(pts,pts[1:]+pts[:1]))<0 else pts
    i=min(range(len(pts)),key=lambda i:pts[i][1]); return pts[i:]+pts[:i]
def build(P,out):
    T=[]; rows=[]
    for lv,l in ((1,EASY),(2,MID),(3,HARD)):
        for e in l:
            i,n=e.split(":"); p=next(x for x in P if x[0]==i); q,allp=ring(p); pts=choose(q,int(n)); edge=q.exterior.buffer(3.5); ins=[]
            for x in allp: ins+=[y for y in ls(x.difference(edge)) if y.length>6]
            T.append("#%s|%s|%d"%(i,p[1],lv)); T.append("D "+" ".join(pt(*a) for a in pts))
            for y in ins: T.append(L(*sum([list(a) for a in y.simplify(.4).coords],[])))
            rows.append((i,len(pts),pts,ins))
    open(os.path.join(out,"dots.txt"),"w").write("\n".join(T)+"\n"); return rows
