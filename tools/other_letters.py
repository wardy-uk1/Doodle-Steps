"""Letters with accents and short words for the other languages, drawn from the same strokes as the English ones."""
from lib import *
from pics import P, pic, q, U, l
import re
def mark(k,x,b):   # x: middle, b: the bottom of the mark
    return dict(acute=[L(x-14,b,x+26,b-55)],grave=[L(x+14,b,x-26,b-55)],circ=[L(x-48,b,x,b-52,x+48,b)],
        breve=["M%s C%s %s %s"%(pt(x-48,b-48),pt(x-42,b+8),pt(x+42,b+8),pt(x+48,b-48))],
        tilde=["M%s C%s %s %s C%s %s %s"%(pt(x-54,b-8),pt(x-44,b-52),pt(x-18,b-46),pt(x,b-28),pt(x+18,b-10),pt(x+44,b-4),pt(x+54,b-48))],
        two=[O(x-34,b-20,8),O(x+34,b-20,8)],dot=[O(x,b-20,8)],
        cedilla=["M%s L%s C%s %s %s"%(pt(x,450),pt(x,472),pt(x+48,474),pt(x+42,530),pt(x-24,518))],
        ogonek=["M%s C%s %s %s"%(pt(x,450),pt(x-34,476),pt(x-34,522),pt(x+16,516))],comma=[L(x+8,482,x-14,530)])[k]
BIG=dict(U); SMALL=dict(l); WIDE={}
def add(a,A_,base,k,x=0,X=0):
    under=k in("cedilla","ogonek","comma"); s=[SMALL["ı"]] if base=="i" else [l[base]]
    SMALL[a]=list(s[0])+mark(k,x,450 if under else 258); BIG[A_]=list(U[base.upper()])+mark(k,X,450 if under else 120); WIDE[a]=base
SMALL["ı"]=[l["i"][0]]; WIDE["ı"]="i"
for a,A_,b,k,x,X in [("à","À","a","grave",0,0),("á","Á","a","acute",0,0),("â","Â","a","circ",0,0),("ã","Ã","a","tilde",0,0),("ä","Ä","a","two",0,0),("ă","Ă","a","breve",0,0),("ą","Ą","a","ogonek",80,110),
 ("ç","Ç","c","cedilla",10,20),("ć","Ć","c","acute",10,20),("è","È","e","grave",0,0),("é","É","e","acute",0,0),("ê","Ê","e","circ",0,0),("ë","Ë","e","two",0,0),("ę","Ę","e","ogonek",12,80),
 ("ğ","Ğ","g","breve",0,0),("ì","Ì","i","grave",0,0),("í","Í","i","acute",0,0),("î","Î","i","circ",0,0),("ï","Ï","i","two",0,0),("ń","Ń","n","acute",0,0),("ñ","Ñ","n","tilde",0,0),
 ("ò","Ò","o","grave",0,0),("ó","Ó","o","acute",0,0),("ô","Ô","o","circ",0,0),("õ","Õ","o","tilde",0,0),("ö","Ö","o","two",0,0),("ś","Ś","s","acute",0,0),("ș","Ș","s","comma",0,0),("ş","Ş","s","cedilla",0,0),
 ("ț","Ț","t","comma",20,0),("ù","Ù","u","grave",0,0),("ú","Ú","u","acute",0,0),("û","Û","u","circ",0,0),("ü","Ü","u","two",0,0),("ź","Ź","z","acute",0,0),("ż","Ż","z","dot",0,0)]: add(a,A_,b,k,x,X)
BIG["İ"]=list(U["I"])+mark("dot",0,120)
SMALL["ł"]=list(l["l"])+[L(-42,330,42,272)]; BIG["Ł"]=list(U["L"])+[L(-118,335,-14,268)]; WIDE["ł"]="l"
SMALL["œ"]=[A(-70,370,68,80,-90,-450),"M2 370 L130 370"+A(66,370,64,80,0,-315)[len("M130 370"):]]; BIG["Œ"]=[A(-55,300,100,150,-90,-450),L(45,150,45,450),L(45,150,150,150),L(45,300,130,300),L(45,450,150,450)]
SMALL["ß"]=["M-62 450 L-62 235 C-62 130 66 130 66 212 C66 262 14 268 14 298 C70 300 92 345 88 385 C82 462 18 462 -8 436"]
ABC=dict(fr="aàâbcçdeéèêëfghiîïjklmnoôœpqrstuùûvwxyz",es="aábcdeéfghiíjklmnñoópqrstuúüvwxyz",de="aäbcdefghijklmnoöpqrsßtuüvwxyz",it="aàbcdeéèfghiìjklmnoòpqrstuùvwxyz",
 pl="aąbcćdeęfghijklłmnńoóprsśtuwyzźż",pt="aáâãàbcçdeéêfghiíjklmnoóôõpqrstuúvwxyz",ro="aăâbcdefghiîjklmnopqrsștțuvwxyz",tr="abcçdefgğhıijklmnoöprsştuüvyz")
big={"ı":"I","œ":"Œ"}
def up(c): return big.get(c) or c.upper()
extra=[]
for a in ABC.values():
    for c in a:
        if c not in "abcdefghijklmnopqrstuvwxyz" and c not in extra: extra.append(c)
for c in extra:
    who=",".join(k for k,a in ABC.items() if c in a); i="l_%04x"%ord(c)
    if c=="ß": pic(i,"ß","Letters",1,("Write ß",[q(p,400) for p in SMALL[c]])); P[-1]=(*P[-1],who); continue
    pic(i,up(c)+" "+c,"Letters",1,("Big "+up(c),[q(p,205 if c=="œ" else 235) for p in BIG[up(c)]]),("Little "+c,[q(p,610 if c=="œ" else 565) for p in SMALL[c]])); P[-1]=(*P[-1],who)
pic("l_i_tr","İ i","Letters",1,("Big İ",[q(p,235) for p in BIG["İ"]]),("Little i",[q(p,565) for p in l["i"]])); P[-1]=(*P[-1],"tr")
WORDS=dict(fr="chat lune main loup papa maman vélo fée été bébé mère forêt école garçon œuf pomme",es="sol pan pez gato casa mano mesa luna pato amor león mamá papá niño árbol araña",
 de="Hund Ball Baum Haus Mond Brot Mama Papa Bär Tür Fuß süß grün Käse Löwe Apfel",it="tè ape gatto cane sole luna casa pane mela mano lupo papà mamma nonna città fiore",
 pl="kot dom las pies mama tata ryba lody mysz miś żaba słoń łódź pająk ręka źrebię",pt="sol lua céu cão pai mãe mão pão avó avô gato casa bola maçã leão peixe",
 ro="cal urs lup ou măr țap casă lună mamă tată soare câine pâine pește floare școală",tr="ev at top kuş gül süt kedi anne baba balık ağaç ışık köpek çiçek güneş şeker")
adv=dict(m=250,w=240,i=60,j=80,l=60,t=130,f=130,r=125,**{"œ":290,"ł":95,"ß":200})
def width(c): 
    if c.isupper(): return {"L":210,"M":290,"T":250,"I":70}.get(c,245)
    if c in "îïì": return 110
    return adv.get(c) or adv.get(WIDE.get(c,c),190)
for lang,ws in WORDS.items():
    for w in ws.split():
        a=[width(c) for c in w]; sc=min(1.0,700/sum(a)); x=400-sum(a)*sc/2; st=[]
        for c,b in zip(w,a): st.append(("Write "+c,[q(p,x+b*sc/2,0,sc) for p in (BIG if c.isupper() else SMALL)[c]])); x+=b*sc
        pic("w_%s_%s"%(lang,"".join(c if c.isascii() else "%04x"%ord(c) for c in w)),w,"Words",1 if len(w)<4 else 2 if len(w)==4 else 3,*st); P[-1]=(*P[-1],lang)
# English words are only for English, and some letters are not in every alphabet
for n,p in enumerate(P):
    if len(p)==5 and p[2]=="Words": P[n]=(*p,"en")
    if len(p)==5 and p[2]=="Letters":
        no=[k for k,a in ABC.items() if p[0][2:] not in a or (k=="tr" and p[0]=="l_i")]
        if no: P[n]=(*p,"-"+",".join(no))
