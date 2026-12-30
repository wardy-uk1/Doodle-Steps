"""Writes the picture files the app uses. Run from the project folder: python3 tools/make.py"""
import sys, os, re, importlib
sys.path.insert(0,os.path.dirname(__file__)); sys.dont_write_bytecode=True
from pics import P, ST
for m in ("more_animals","more_worlds","more_things","more_places","more_learning","other_letters","more_food","more_sport","more_sea","more_holidays","more_people","more_pets","more_jungle","more_monsters","more_faces","more_music","more_toys","more_famous","more_patterns","more_3d","more_food2","more_detail"):
    if os.path.exists(os.path.join(os.path.dirname(__file__),m+".py")): importlib.import_module(m)
ids=[p[0] for p in P]; assert len(ids)==len(set(ids)),[i for i in ids if ids.count(i)>1]
for i,n,g_,lv,st,*w in P:
    assert st and 1<=lv<=3,i
    for cap,ps in st:
        assert ps and cap,i
        v=[float(x) for p in ps for x in re.findall(r'-?[\d.]+',p)]
        if not(min(v[::2])>=5 and max(v[::2])<=795 and min(v[1::2])>=3 and max(v[1::2])<=597): print("off the page:",i,cap,min(v[::2]),max(v[::2]),min(v[1::2]),max(v[1::2]))
o=[]; PAGES=[p for p in P if p[0].startswith("z_")]
for p in PAGES: # detailed pages: a file each, read only when opened
    assert len(p[4])==1; open("app/src/main/assets/%s.txt"%p[0],"w").write("\n".join(map(str,p[4][0][1]))+"\n")
for i,n,g_,lv,st,*w in P:
    if i.startswith("z_"): o+=["|".join(["#"+i,n,g_,str(lv)]),"="+st[0][0],"@"]; continue
    o.append("|".join(["#"+i,n,g_,str(lv)]+w))
    for c,ps in st: o.append("="+c); o+=[str(p) for p in ps]
open("app/src/main/assets/pictures.txt","w").write("\n".join(o)+"\n")
o=[]
for n,ps in ST: o.append("#"+n); o+=["%s %s"%x for x in ps]
open("app/src/main/assets/stickers.txt","w").write("\n".join(o)+"\n")
# ---- puzzles, made from the same pictures
import by_numbers, dots
for q in os.listdir("app/src/main/assets"):
    if q.startswith("n_"): os.remove("app/src/main/assets/"+q)
Q=[(p[0],p[1],p[2],p[3],[(a,[str(x) for x in b]) for a,b in p[4]]) for p in P]; print(len(by_numbers.build(Q,"app/src/main/assets")),"by numbers,",len(dots.build(Q,"app/src/main/assets")),"dot to dots")
# ---- the other languages: one file each, English and translation on a line
here=os.path.dirname(os.path.abspath(__file__)); T={}; codes=None
for f in ("app","names","steps1","steps2","steps3","new1","new2","new3","new4","new5","new6"):
    if not os.path.exists(os.path.join(here,"lang",f+".txt")): continue
    for ln in open(os.path.join(here,"lang",f+".txt"),encoding="utf-8"):
        c=ln.rstrip("\n").split("|")
        if ln[0]=="#" or not ln.strip(): continue
        if c[0]=="en": codes=c[1:]; continue
        assert len(c)==9 and all(x.strip()==x and x for x in c),ln
        for k in c[0].split(">")[0].split(",") if ">" in c[0] else [""]:
            key=k+">"+c[0].split(">")[1] if k else c[0]
            assert key not in T,key
            T[key]=c[1:]
            if k: assert any(p[1]==k and any(s[0]==c[0].split(">")[1] for s in p[4]) for p in P),key
plain=("Letters","Words","Numbers")
for p in P:
    if p[2] not in plain: assert p[1] in T,("no translation",p[1])
    for s in p[4]: assert s[0] in T or re.sub(" \\S$"," {0}",s[0]) in T,("no translation",s[0])
for k,v in T.items():
    for x in v: assert ("{0}" in x)==("{0}" in k),(k,x)
for n,code in enumerate(codes): open("app/src/main/assets/%s.txt"%code,"w",encoding="utf-8").write("".join("%s\t%s\n"%(k,v[n]) for k,v in T.items()))
print(len(T),"lines in",len(codes),"languages")
from collections import Counter; print(dict(Counter(p[2] for p in P)),len(P))
if len(sys.argv)>2:
    col=["#d33","#e80","#2a2","#08c","#63c","#c3a","#555","#084","#a60"]; sel=[p for p in P if p[2]==sys.argv[1]]
    h="<body style='margin:0;font:13px sans-serif;display:grid;grid-template-columns:repeat(5,1fr)'>"
    for i,n,g_,lv,st,*w in sel[-int(sys.argv[3]) if len(sys.argv)>3 else 0:]: h+="<div style='border:1px solid #ccc'>%s<svg viewBox='0 0 800 600' style='width:100%%;display:block' fill=none stroke-width=7 stroke-linecap=round stroke-linejoin=round>%s</svg></div>"%(n,"".join("<path stroke='%s' d='%s'/>"%(col[k%9],p) for k,(c,ps) in enumerate(st) for p in ps))
    open("/tmp/%s.html"%sys.argv[2],"w").write(h)
