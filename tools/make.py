"""Writes the picture files the app uses. Run from the project folder: python3 tools/make.py"""
import sys, os, re, importlib
sys.path.insert(0,os.path.dirname(__file__)); sys.dont_write_bytecode=True
from pics import P, ST
for m in ("more_animals","more_worlds","more_things","more_places","more_learning"):
    if os.path.exists(os.path.join(os.path.dirname(__file__),m+".py")): importlib.import_module(m)
ids=[p[0] for p in P]; assert len(ids)==len(set(ids)),[i for i in ids if ids.count(i)>1]
for i,n,g_,lv,st in P:
    assert st and 1<=lv<=3,i
    for cap,ps in st:
        assert ps and cap,i
        v=[float(x) for p in ps for x in re.findall(r'-?[\d.]+',p)]
        if not(min(v[::2])>=5 and max(v[::2])<=795 and min(v[1::2])>=3 and max(v[1::2])<=597): print("off the page:",i,cap,min(v[::2]),max(v[::2]),min(v[1::2]),max(v[1::2]))
o=[]
for i,n,g_,lv,st in P:
    o.append("#%s|%s|%s|%d"%(i,n,g_,lv))
    for c,ps in st: o.append("="+c); o+=[str(p) for p in ps]
open("app/src/main/assets/pictures.txt","w").write("\n".join(o)+"\n")
o=[]
for n,ps in ST: o.append("#"+n); o+=["%s %s"%x for x in ps]
open("app/src/main/assets/stickers.txt","w").write("\n".join(o)+"\n")
from collections import Counter; print(dict(Counter(p[2] for p in P)),len(P))
if len(sys.argv)>2:
    col=["#d33","#e80","#2a2","#08c","#63c","#c3a","#555","#084","#a60"]; sel=[p for p in P if p[2]==sys.argv[1]]
    h="<body style='margin:0;font:13px sans-serif;display:grid;grid-template-columns:repeat(5,1fr)'>"
    for i,n,g_,lv,st in sel[-int(sys.argv[3]) if len(sys.argv)>3 else 0:]: h+="<div style='border:1px solid #ccc'>%s<svg viewBox='0 0 800 600' style='width:100%%;display:block' fill=none stroke-width=7 stroke-linecap=round stroke-linejoin=round>%s</svg></div>"%(n,"".join("<path stroke='%s' d='%s'/>"%(col[k%9],p) for k,(c,ps) in enumerate(st) for p in ps))
    open("/tmp/%s.html"%sys.argv[2],"w").write(h)
