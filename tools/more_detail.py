"""Detailed Colouring: intricate pages for teenagers and adults. These open ready to colour, so each is one step."""
from pages import *
from pics import pic
G="Detailed Colouring"; C="Colour it in"
def done(i,n,P_): pic("z_"+i,n,G,3,(C,P_.out()))
def corners(P_,k=0):
    for x,y,a_ in [(10,10,45),(790,10,135),(790,590,225),(10,590,315)]:
        for q in (-38,38,-13,13): leaf(P_,x,y,118 if abs(q)>20 else 140,30,a_+q,k,4)
        P_.add(cir(x,y,48),conc(cir(x,y,48),12,2),[seg(*pol(x,y,24,j*15),*pol(x,y,36,j*15)) for j in range(24)])
def back(P_,*d): P_.add(FRAME,*d)
def M(g_,x=400): return sc_(g_,-1,1,origin=(x,0))
# 1-6 mandalas
P=Page(); corners(P); mandala(P,400,300,[('band',14,0),('petal',44,8),('band',7,0),('ray',16,32),('round',42,16),('band',7,0),('bead',16,36),('petal',62,16,.5),('spike',40,32),('band',10,0),('bead',20,48)]); done("grand","Grand Mandala",P)
P=Page(); back(P,[cir(400,300,r) for r in (310,340,370,400,430,460,490)]); mandala(P,400,300,[('band',20,0),('ray',14,24),('petal',46,8),('petal',46,8,.5),('band',8,0),('bead',16,28),('petal',72,12),('petal',62,24,.5)]); done("lotus","Water Lily Mandala",P)
P=Page(); corners(P,1); mandala(P,400,300,[('band',16,0),('spike',50,8),('band',8,0),('zig',22,24),('spike',56,12),('band',8,0),('round',36,24),('spike',56,24,.5),('band',10,0),('ray',22,72)]); done("star","Starburst Mandala",P)
P=Page(); corners(P,3); mandala(P,400,300,[('band',12,0),('heart',50,6),('band',8,0),('bead',16,24),('heart',58,12),('band',8,0),('zig',20,36),('heart',56,18),('band',8,0),('round',44,36)]); done("hearts","Mandala of Hearts",P)
P=Page(); back(P,scales(FRAME,30)); mandala(P,400,300,[('band',16,0),('ray',14,20),('leaf',60,8),('band',8,0),('bead',16,32),('leaf',78,12),('band',8,0),('zig',18,40),('round',36,30),('band',8,0)]); done("leaves","Leaf Mandala",P)
P=Page(); 
for i in range(5):
    for j in range(4): x,y=10+i*195,10+j*193.3; flower(P,x,y,52,8,i*30,(i+j)%3,2)
for i in range(4):
    for j in range(3):
        x,y=107.5+i*195,106.7+j*193.3; mandala(P,x,y,[('band',10,0),(('petal','spike','round')[(i+j)%3],36,8),('band',6,0),('bead',14,20),(('petal','round','petal')[(i+2*j)%3],27,16,.5)])
done("many","Twelve Little Mandalas",P)
# 7 owl
P=Page(); back(P)
for x,y,l,q in [(60,60,130,40),(740,60,130,140),(90,150,110,10),(710,150,110,170),(150,30,110,70),(650,30,110,110),(40,300,110,-20),(760,300,110,200),(60,420,120,20),(740,420,120,160)]: leaf(P,x,y,l,44,q,(x//10)%3)
stem(P,[(0,520),(200,505),(400,515),(600,500),(800,520)],38)
for x,q in [(90,70),(170,100),(250,75),(560,105),(640,75),(720,100)]: leaf(P,x,522,70,30,q,1)
body=sm_([(400,120),(480,130),(555,200),(575,330),(520,470),(400,530),(280,470),(225,330),(245,200),(320,130)])
P.add(body); belly=sm_([(400,240),(480,270),(500,380),(460,480),(400,510),(340,480),(300,380),(320,270)]); P.add(belly,scales(belly,17,0,True))
wing=sm_([(245,220),(300,250),(320,360),(300,460),(250,480),(200,400),(205,290)]); 
for w in (wing,M(wing)): P.add(w,conc(w,9),scales(w.buffer(-9),13))
head=sm_([(400,85),(470,80),(545,35),(550,130),(530,230),(400,265),(270,230),(250,130),(255,35),(330,80)]); P.add(head,conc(head,8),[seg(400,90,400+s*k,140-abs(k)*.2) for k in (12,30,48) for s in (-1,1)])
for s in (-1,1):
    x=400+s*72; e_=cir(x,165,74); P.add(e_,cir(x,165,56),[seg(*pol(x,165,56,k*15),*pol(x,165,74,k*15)) for k in range(24)],cir(x,165,42),[cir(*pol(x,165,49,k*30),5) for k in range(12)],cir(x,165,26),cir(x-6,157,8))
P.add([(400,170),(425,200),(400,245),(375,200)],seg(400,170,400,245))
for x in (330,360,440,470): P.add(sm_([(x-12,500),(x+12,500),(x+12,535),(x,550),(x-12,535)]))
done("owl","Owl on a Branch",P)
# 8 cat
P=Page(); back(P,wavy(box(10,10,790,440),34,10,130)); rug=cir(400,520,360,62); P.add(rug,conc(rug,14,2),[seg(400+(x-400),470,400+(x-400)*1.1,575) for x in range(80,740,26)]); 
tail=tp([(560,500),(660,480),(700,380),(660,290),(600,300),(610,350)],[26,28,26,24,20,12]); P.add(tail,[seg(x,y,x+dx,y+dy) for x,y,dx,dy in [(590,460,20,80),(630,440,30,80),(655,420,70,50),(660,380,70,0),(655,345,70,-25),(645,325,50,-60),(610,270,20,60)]])
body=sm_([(400,260),(500,300),(560,420),(570,520),(500,550),(300,550),(230,520),(240,420),(300,300)]); P.add(body,conc(body,10)); 
for s in (-1,1):
    h=cir(400+s*110,470,66,76); P.add(h,conc(h,9),swirl(400+s*110,470,52,2.6,0 if s>0 else 180,s)); q=cir(400+s*110,540,56,22); P.add(q,[arc(400+s*110+k,540,5,16,-90,90) for k in (-22,0,22)])
chest=sm_([(400,280),(460,310),(450,420),(440,540),(360,540),(350,420),(340,310)]); P.add(chest,scales(chest,13)); 
for s in (-1,1): q=cir(400+s*30,545,32,20); P.add(q,seg(400+s*22,535,400+s*22,565),seg(400+s*38,535,400+s*38,565))
for s in (-1,1): ear=pl([(400+s*40,110),(400+s*130,20),(400+s*150,170)]); P.add(ear,conc(ear,11,2),hatch(ear.buffer(-22),60*s,9))
head=sm_([(400,85),(500,105),(555,190),(520,280),(400,320),(280,280),(245,190),(300,105)]); P.add(head)
top=pl([(400,80),(350,85),(385,170),(415,170),(450,85)]); P.add(top.intersection(head),hatch(top,90,11)); 
for s in (-1,1):
    x=400+s*66; ch=cir(400+s*100,250,38,28); P.add(ch.intersection(head.buffer(-3)),spots(ch,14,3.5)); P.add(cir(x,185,42,34),cir(x,185,30,26),cir(x,185,9,24),[seg(*pol(x,185,30,k*30),*pol(x,185,42,k*30)) for k in range(12)])
    P.lines(*[seg(400+s*60,250+k*8,400+s*215,235+k*26) for k in (-1,0,1)])
P.add(pl(heart(400,238,17))); P.add(cir(382,268,24,18),spots(cir(382,268,24,18),11,2)); P.add(cir(418,268,24,18),spots(cir(418,268,24,18),11,2)); flower(P,400,330,34,8,0,1,1)
done("cat","Patterned Cat",P)
# 9 elephant
P=Page(); back(P); P.add(box(10,470,790,590),scales(box(10,470,790,590),24,180,True)); mandala(P,600,110,[('band',26,0),('ray',14,24),('spike',34,16),('spike',30,16,.5)])
leg=lambda x,w=78:sm_([(x,380),(x+w,380),(x+w-4,480),(x+w+4,545),(x-4,545),(x+4,480)])
P.it.append((cir(0,0,.1),[]))
for x in (300,560): q=leg(x); P.add(q,hatch(q,0,18))
body=sm_([(300,200),(430,160),(590,180),(690,270),(700,390),(640,450),(480,455),(330,440),(260,330)]); P.add(body,conc(body,9))
P.add(tp([(692,300),(725,370),(715,440)],[8,7,5])); P.add(sm_([(708,430),(728,440),(726,485),(712,490),(702,470)]),seg(714,440,714,490))
for x in (380,610): q=leg(x); P.add(q,[seg(x-10,500,x+95,500),seg(x-10,484,x+95,484)],[cir(x+13+k*17,492,5) for k in range(4)],hatch(q.intersection(box(0,380,800,484)),45,16)); P.add(box(x-2,524,x+82,547),[arc(x+12+k*20,547,9,16,180,360) for k in range(4)])
rug=sm_([(400,150),(600,165),(650,250),(645,370),(520,395),(395,375),(380,250)]); P.add(rug,conc(rug,12,2),[cir(*[(b_.x,b_.y) for b_ in [rug.buffer(-6).exterior.interpolate(k*18)]][0],3.6) for k in range(int(rug.buffer(-6).exterior.length/18))]); mandala(P,515,275,[('band',14,0),('petal',34,8),('band',6,0),('bead',14,24)])
for k in range(9): x=400+k*29; P.add(pl([(x-9,385+(k%2)*4),(x+9,385+(k%2)*4),(x+4,425),(x-4,425)]),seg(x,390,x,425))
trunk=tp([(200,260),(150,360),(140,460),(90,500),(60,460)],[62,42,30,22,15]); P.add(trunk,[seg(*a,*b) for a,b in []],hatch(trunk,-12,15))
head=sm_([(250,120),(340,150),(370,260),(320,360),(230,370),(160,300),(170,180)]); P.add(head); P.add(sm_([(195,350),(235,350),(215,430),(160,450),(150,440),(190,410)]))
cap=sm_([(250,112),(320,135),(300,190),(250,240),(205,190),(185,150)]); P.add(cap,conc(cap,9,2),cir(250,165,14),cir(250,165,6)); P.add(cir(215,275,16,12),cir(215,275,6)); 
ear=sm_([(330,150),(430,150),(470,230),(440,350),(370,400),(320,330),(300,240)]); P.add(ear,conc(ear,10,2),scales(ear.buffer(-20),15,0,True))
done("elephant","Festival Elephant",P)
# 10 peacock
P=Page(); back(P); P.add(box(10,520,790,590),bricks(box(10,520,790,590),60,23))
for r,n,w in [(470,17,70),(370,15,62),(275,13,50)]:
    for i in range(n):
        q_=-180-14+(208)*i/(n-1); q=petalp(400,470,90,r,w*1.35,q_,-.2); c=pol(400,470,r-w*.62,q_); P.add(q,seg(*pol(400,470,90,q_),*pol(400,470,r-w*1.2,q_)),[cir(*c,w*.52,w*.4,q_),cir(*c,w*.36,w*.27,q_),pl(heart(*c,w*.17))],[seg(*pol(400,470,a_,q_),*pol(400,470,a_+22,q_+s*9)) for a_ in range(130,int(r-w*1.4),17) for s in (-1,1)])
body=sm_([(400,190),(430,215),(432,290),(470,370),(480,470),(440,540),(400,560),(360,540),(320,470),(330,370),(368,290),(370,215)]); P.add(body,scales(body,12,180)); 
for s in (-1,1): w=sm_([(400+s*85,370),(400+s*95,460),(400+s*60,535),(400+s*42,470),(400+s*50,390)]); P.add(w,conc(w,7,2)); P.add(tp([(400+s*22,545),(400+s*24,580)],[4,4]))
for k in (-32,-16,0,16,32): x,y=pol(400,175,62,-90+k); P.lines(seg(400,160,x,y)); P.add(cir(x,y,7))
hd=cir(400,185,34,32); P.add(hd,arc(400,210,40,26,200,340)); 
for s in (-1,1): P.add(cir(400+s*14,180,8,9),cir(400+s*14,180,3.5))
P.add([(392,190),(408,190),(400,212)]); done("peacock","Royal Peacock",P)
# 11 fish
P=Page(); back(P,wavy(FRAME,40,9,120)); 
for x,y,r in [(80,90,24),(130,50,14),(60,150,12),(700,70,20),(740,120,12),(90,500,18),(140,545,11),(660,540,20),(720,500,12)]: P.add(cir(x,y,r),arc(x,y,r*.6,r*.6,180,270))
tl=sm_([(560,300),(640,220),(740,130),(760,190),(715,300),(760,410),(740,470),(640,380)]); P.add(tl,conc(tl,10,2),[seg(560,300,780,300+k*24) for k in range(-7,8)])
for pts,f in [([(250,190),(300,90),(420,50),(540,90),(570,210),(400,240)],-1),([(300,410),(330,500),(420,540),(500,500),(520,400),(400,380)],1)]:
    fin=sm_(pts); P.add(fin,conc(fin,9),[seg(420,300,*pol(420,300,300,f*90+k*9)) for k in range(-9,10)])
body=sm_([(90,300),(170,200),(300,140),(450,150),(560,220),(600,300),(560,380),(450,450),(300,460),(170,400)]); P.add(body); 
bands=[(210,280,'s'),(280,330,'t'),(330,400,'h'),(400,450,'c'),(450,530,'s'),(530,620,'t')]
for i,(x0,x1,k) in enumerate(bands):
    q=pl([(x0+20*math.sin((y-300)/80),y) for y in range(100,501,20)]+[(x1+20*math.sin((y-300)/80),y) for y in range(500,99,-20)]).intersection(body); P.add(q,{'s':scales(q,14,90),'t':spots(q,20,6),'h':hatch(q,35,12),'c':conc(q,8,3)}[k])
P.add(cir(175,275,36),cir(175,275,25),cir(175,275,12),cir(170,270,4)); P.lines(cur((95,310),(130,330),(150,325)),cur((225,225),(245,300),(225,380)))
pf=sm_([(330,310),(420,280),(470,310),(460,360),(400,380)]); P.add(pf,conc(pf,8),[seg(330,320,480,280+k*16) for k in range(8)]); done("fish","Patterned Fish",P)
# 12 butterfly
P=Page(); corners(P,0)
for s in (0,1):
    f=(lambda g_:M(g_)) if s else (lambda g_:g_)
    lo=f(sm_([(395,320),(300,330),(190,380),(160,480),(230,560),(320,540),(380,440)])); P.add(lo,conc(lo,12,2),[f(cir(*a)) for a in [(200,480,18),(240,520,15),(290,520,12)]],[f(cir(*a)) for a in [(200,480,9),(240,520,7)]]); li=lo.buffer(-24); P.add(li.difference(f(unary_union([cir(200,480,22),cir(240,520,19)]))),scales(li,14)) 
    up=f(sm_([(395,300),(330,170),(220,70),(100,60),(50,150),(90,280),(200,345),(330,335)])); P.add(up,conc(up,12)); q=up.buffer(-12); P.add(q,[f(cir(*a)) for a in [(95,125,17),(80,175,14),(105,230,17),(150,275,14),(135,90,13)]],[f(cir(*a)) for a in [(95,125,8),(80,175,6),(105,230,8),(150,275,6)]])
    n=f(sm_([(385,295),(320,190),(230,110),(160,110),(130,170),(160,240),(240,300),(330,315)])); P.add(n,conc(n,9)); vs=[f(seg(390,300,*pol(390,300,340,k))) for k in (188,200,211,221,231)]; P.add(n.buffer(-9),vs)
    t_=f(petalp(385,298,40,170,50,213)); P.add(t_,conc(t_,9,2)); t_=f(petalp(385,298,60,150,30,194)); P.add(t_,conc(t_,7,2)); mx,my=(235,175); mandala(P,(800-mx) if s else mx,my,[('band',8,0),('petal',24,8),('bead',11,16)])
P.add(sm_([(400,230),(418,280),(416,380),(400,490),(384,380),(382,280)]),[seg(370,y,430,y) for y in range(270,480,14)]); P.add(cir(400,215,20),cir(392,211,5),cir(408,211,5))
for s in (-1,1): P.add(tp([(400+s*8,200),(400+s*30,140),(400+s*70,110)],[3,3,3])); P.add(cir(400+s*76,106,9))
done("butterfly","Patterned Butterfly",P)
# 13 turtle
P=Page(); back(P,wavy(FRAME,30,8,110,15))
for a_,l,w in [(-150,190,80),(-32,190,80),(150,150,64),(33,150,64)]:
    bx,by=pol(400,310,150,a_); q=leafp(*pol(400,310,120,a_),l+40,w*1.25,a_+(18 if a_ in(-32,150) else -18)); P.add(q,conc(q,8),scales(q.buffer(-8),14,a_,False))
hd=sm_([(610,250),(690,235),(750,280),(750,330),(690,370),(610,360)]); P.add(hd,honey(hd,15)); P.add(cir(705,285,15),cir(708,285,7)); P.add(cir(705,328,13),cir(708,328,6))
P.add([(195,290),(120,305),(195,330)],seg(195,310,120,305))
sh=cir(400,305,235,190); P.add(sh,cir(400,305,212,168),[seg(*pol(400,305,150,k*12),*pol(400,305,260,k*12)) for k in range(30)]); inn=cir(400,305,212,168); P.add(inn)
def hexa(x,y,r): return pl([pol(x,y,r,60*k) for k in range(6)])
for x,y in [(400,305)]+[(400+108*math.cos(math.radians(60*k+30)),305+108*math.sin(math.radians(60*k+30))) for k in range(6)]+[(400+s*188,305+t_*0) for s in(-1,1) for t_ in(0,)]+[(400+s*188,305+t_*108) for s in(-1,1) for t_ in(-1,1)]:
    q=hexa(x,y,60).intersection(inn); P.add(q,conc(q,8,2)); 
    if q.area>7000: mandala(P,x,y,[('band',7,0),('petal',26,6)],30)
done("turtle","Jewelled Turtle",P)
# 14 koi
P=Page(); back(P,[cir(x,y,r) for x,y in [(150,480),(650,110),(400,300)] for r in range(30,190,26)])
def koi(x,y,l,rot,k):
    T=lambda g_:translate(rotate(sc_(g_,l/200,l/200,origin=(0,0)),rot,origin=(0,0)),x,y)
    for s in (-1,1):
        f_=sm_([(25,s*28),(0,s*75),(-35,s*88),(-20,s*45),(-5,s*25)]); P.add(T(f_),[T(seg(20,s*22,-45+j*14,s*95)) for j in range(6)])
        f_=sm_([(-45,s*18),(-65,s*45),(-85,s*48),(-70,s*15)]); P.add(T(f_),[T(seg(-45,s*12,-95+j*12,s*52)) for j in range(4)])
    f_=sm_([(-85,0),(-120,-30),(-165,-50),(-150,-15),(-175,8),(-150,25),(-160,55),(-115,25)]); P.add(T(f_),[T(seg(-85,0,-185,j*13)) for j in range(-5,6)])
    b_=sm_([(100,0),(85,-24),(40,-36),(-20,-30),(-90,-8),(-90,8),(-20,30),(40,36),(85,24)]); P.add(T(b_),[T(z_) for z_ in scales(b_.intersection(box(-95,-50,52,50)),11,90)]); 
    P.add(T(b_.intersection(box(48,-50,120,50))),T(arc(48,0,14,36,-90,90))); P.add(T(sm_([(30,0),(0,-10),(-40,-5),(-40,5),(0,10)])),[T(seg(j,-10,j-6,10)) for j in (-30,-18,-6,6)])
    for s in (-1,1): P.add(T(cir(78,s*17,5)))
def pad(x,y,r,a_): q=pl(LineString([(x,y)]+[pol(x,y,r,a_+k*10) for k in range(33)]+[(x,y)]).coords[:]); P.add(q,conc(q,8),[seg(x,y,*pol(x,y,r-8,a_+k*32)) for k in range(1,10)])
koi(260,190,225,35,0); koi(540,400,250,205,1); koi(610,190,170,120,2)
for a in [(90,90,70,20),(700,500,76,200),(400,520,60,300),(170,420,80,250),(740,60,60,100),(60,560,60,10),(420,70,50,60)]: pad(*a)
flower(P,185,410,62,9,0,0,3,.6); flower(P,690,505,54,8,10,0,3,.6); flower(P,95,95,44,8,0,0,2,.6); done("koi","Koi Pond",P)
# 15 stained glass window
P=Page(); back(P,bricks(FRAME,64,30)); arch=pl("M170 580 L170 260 C170 90 330 40 400 20 C470 40 630 90 630 260 L630 580 Z"); P.add(arch,conc(arch,12,2)); inn=arch.buffer(-24); P.add(inn,tri(inn,46))
mandala(P,400,215,[('band',20,0),('petal',44,8),('band',8,0),('round',36,12),('band',8,0),('bead',18,24)])
for i,x in enumerate((198,335,472)):
    w=130; q=pl("M%d 556 L%d 430 C%d 370 %d 350 %d 345 C%d 350 %d 370 %d 430 L%d 556 Z"%(x,x,x,x+40,x+65,x+90,x+w,x+w,x+w)).intersection(inn); P.add(q,conc(q,8)); q=q.buffer(-8); P.add(q,cross(q,45,30)); stem(P,[(x+65,556),(x+65,450)],7); leaf(P,x+65,530,46,22,-30,1); leaf(P,x+65,530,46,22,-150,1); (tulip(P,x+65,430,30) if i!=1 else rose(P,x+65,430,36))
done("window","Stained Glass Window",P)
# 16 stained glass sunset
P=Page(); sky=box(10,10,790,340); P.add(sky,[seg(400,340,*pol(400,340,560,-180+k*10)) for k in range(19)],[cir(400,340,r) for r in (150,215,290,370,460)]); s_=cir(400,340,95); P.add(s_,conc(s_,22,3),[seg(400,340,*pol(400,340,95,-180+k*20)) for k in range(10)])
for pts,g_ in [([(10,300),(120,190),(200,250),(290,170),(390,290),(500,345),(10,345)],44),([(790,300),(700,160),(620,240),(560,200),(450,345),(790,345)],44)]: q=pl(pts); P.add(q,tri(q,g_))
sea=box(10,340,790,590); P.add(sea,[LineString([(x,365+j*33+(9+j)*math.sin(x/(26+j*4)+j)) for x in range(0,801,8)]) for j in range(7)],[seg(400+k*16,340,400+k*62,600) for k in range(-7,8)])
for x,y,k in [(230,430,1.25),(590,480,1.6)]:
    P.add([(x-60*k,y),(x+60*k,y),(x+40*k,y+26*k),(x-40*k,y+26*k)],seg(x-60*k,y+12*k,x+60*k,y+12*k),[seg(x+j*20*k,y,x+j*16*k,y+30*k) for j in (-2,-1,0,1,2)]); a=pl([(x-3*k,y-6*k),(x-3*k,y-120*k),(x-55*k,y-6*k)]); P.add(a,hatch(a,0,18*k)); a=pl([(x+4*k,y-6*k),(x+4*k,y-105*k),(x+48*k,y-6*k)]); P.add(a,hatch(a,30,18*k))
done("sunset","Stained Glass Sunset",P)
# 17 flower garden
P=Page(); random.seed(4); back(P)
for i in range(46): leaf(P,random.uniform(0,800),random.uniform(0,600),random.uniform(90,130),36,random.uniform(0,360),i%4)
pts=[(110,110,86),(300,80,66),(480,120,84),(690,90,88),(60,300,62),(220,265,88),(400,300,92),(590,285,88),(745,290,64),(110,480,90),(300,470,74),(480,490,86),(680,480,94),(200,570,44),(385,565,46),(580,580,46),(590,165,36),(205,165,34),(390,195,36),(305,370,34),(500,385,38),(30,195,40),(760,190,34)]
for i,(x,y,r) in enumerate(pts): (rose(P,x,y,r*.86,i*20) if i%4==1 or i==6 else flower(P,x,y,r,(8,10,6,12)[i%4],i*11,i%3,3 if r>70 else 2,(0,.5,.2)[i%3]))
done("garden","Flower Garden",P)
# 18 vase
P=Page(); w_=box(10,10,790,440); back(P); P.add(w_,cross(w_,45,44),spots(w_.buffer(0),0.1+31.1*2,6) if 0 else []); t_=box(10,440,790,590); P.add(t_,[seg(400+k*50,440,400+k*95,600) for k in range(-9,10)],seg(10,480,790,480),seg(10,530,790,530))
for x,y,l,q in [(400,330,230,-160),(400,330,230,-20),(400,330,250,-135),(400,330,250,-45),(400,330,190,-178),(400,330,190,-2),(400,330,250,-110),(400,330,250,-70),(400,330,200,165),(400,330,200,15)]: leaf(P,x,y,l,58,q,0,7)
for i,(x,y,r) in enumerate([(230,120,54),(400,75,56),(570,120,54),(180,240,48),(620,240,48),(310,170,64),(490,170,64),(270,290,52),(530,290,52),(400,260,78)]): (rose(P,x,y,r*.95,i*15) if i in(5,6,3,4) else flower(P,x,y,r,(8,10,12)[i%3],i*9,i%3,2+(r>60),.3))
v=sm_([(330,330),(470,330),(455,370),(510,440),(490,530),(440,565),(360,565),(310,530),(290,440),(345,370)]); P.add(v,seg(200,385,600,385),seg(200,405,600,405),[cir(330+k*20,395,7) for k in range(8)],seg(200,505,600,505),seg(200,522,600,522),LineString([(280+k*14,505 if k%2 else 522) for k in range(18)]))
for x in (335,400,465): mandala(P,x,455,[('band',6,0),('petal',20,8),('band',5,0)])
P.add(cir(400,332,74,13)); done("vase","Vase of Flowers",P)
# 19 succulents
P=Page(); back(P,bricks(box(10,10,790,590),80,37))
def pot(x,y,w,h,k): 
    q=pl([(x-w/2,y),(x+w/2,y),(x+w*.38,y+h),(x-w*.38,y+h)]); P.add(q,[tangle(q,k)]); P.add(box(x-w*.56,y-14,x+w*.56,y+8),[seg(x-w*.56+j*12,y-14,x-w*.56+j*12,y+8) for j in range(1,int(w*1.12/12))] if k%2 else seg(x-w*.56,y-3,x+w*.56,y-3))
def succ(x,y,r,n=9):
    for j,R_ in enumerate((1,.8,.6,.42,.26)):
        for i in range(n-j): q_=j*23+360*i/(n-j); P.add(petalp(x,y,0,r*R_,r*R_*.75,q_,.8),arc(*pol(x,y,r*R_*.62,q_),r*.09,r*.16,-90,90,q_) if j<3 else [])
def cact(x,y,w,h,k=0): q=box(x-w/2+w/2-.1,y-h+w/2,x+w/2-w/2+.1,y).buffer(w/2); P.add(q,[cur((x,y-h),(x+(j)*w*.32,y-h*.5),(x+j*w*.2,y+w/2)) for j in (-1.2,-.4,.4,1.2)],[seg(x+j*w*.3-4,y-m*18,x+j*w*.3+4,y-m*18-5) for j in (-1,0,1) for m in range(int(h/18)-1)] if k else [])
for x,y in [(0,0)]: pass
P.add(box(10,280,790,302)); P.add(box(10,568,790,590),[seg(x,568,x+12,590) for x in range(40,790,60)])
for i in range(11): leaf(P,455+(i%5-2)*8,205,120-abs(i-5)*6,26,-90+(i-5)*17,1)
cact(110,190,66,130,1); cact(65,190,30,70); cact(158,180,30,60); flower(P,110,62,24,8,0,1,1); succ(275,170,82); succ(655,175,66,8); pot(110,215,130,62,1); pot(275,215,140,62,7); pot(455,215,120,62,11); pot(655,215,150,62,5)
for i in range(9): a=-90+(i-4)*19; P.add(petalp(150,480,0,190-abs(i-4)*14,34,a,.7),[seg(*pol(150,480,40+m*17,a-3),*pol(150,480,40+m*17,a+3)) for m in range(6)])
cact(350,460,86,130,1); flower(P,350,330,34,10,0,1,2); cact(300,470,36,62); cact(402,470,36,72); succ(545,440,92,10)
for x,y in [(700,470),(700,430),(700,390),(700,350)]: P.add(cir(x,y,34,26),[arc(x+j*11,y,6,24,90,270) for j in (-2,-1,0,1,2)])
P.add(cir(664,400,24,18),spots(cir(664,400,24,18),12,3)); P.add(cir(738,432,24,18),spots(cir(738,432,24,18),12,3)); pot(150,492,160,74,2); pot(350,492,150,74,10); pot(545,492,170,74,8); pot(705,492,120,74,6); done("succulents","Shelf of Succulents",P)
# 20 street
P=Page(); sky=box(10,10,790,420); P.add(sky,wavy(sky,46,10,170)); P.add(cir(690,75,42),conc(cir(690,75,42),10,3)); x=10; random.seed(9)
def win(x,y,w,h,k):
    P.add(box(x-5,y-5,x+w+5,y+h+5)); q=box(x,y,x+w,y+h); P.add(q,seg(x+w/2,y,x+w/2,y+h),seg(x,y+h*.45,x+w,y+h*.45)); 
    if k==1: P.add(box(x-8,y+h-2,x+w+8,y+h+12),[seg(x-8+j*8,y+h-2,x-8+j*8,y+h+12) for j in range(1,int((w+16)/8))]); [P.add(cir(x+j*(w/3),y+h-6,7),cir(x+j*(w/3),y+h-6,2.5)) for j in range(4)]
    if k==2: P.add(box(x-16,y-5,x-5,y+h+5),[seg(x-16,y+j*8,x-5,y+j*8) for j in range(9)]); P.add(box(x+w+5,y-5,x+w+16,y+h+5),[seg(x+w+5,y+j*8,x+w+16,y+j*8) for j in range(9)])
    if k==3: P.add(pl(A(x+w/2,y-4,w/2+5,18,180,360)+" Z"),[seg(x+w/2,y-4,*pol(x+w/2,y-4,40,-j*30)) for j in range(1,6)])
for i,(w,h,rf) in enumerate([(126,300,0),(118,350,1),(136,280,2),(120,370,0),(140,310,1),(140,340,2)]):
    y=520-h; q=box(x,y,x+w,520); d_=[bricks(q,26,13),hatch(q,0,14),[],hatch(q,90,20),bricks(q,34,17),[]][i]
    if rf==0: r_=pl([(x-4,y),(x+w/2,y-72),(x+w+4,y)]); P.add(r_,scales(r_,10)); P.add(cir(x+w/2,y-26,13),cir(x+w/2,y-26,7)) 
    elif rf==1: r_=pl([(x,y),(x,y-22),(x+w*.2,y-22),(x+w*.2,y-46),(x+w*.35,y-46),(x+w*.35,y-68),(x+w*.65,y-68),(x+w*.65,y-46),(x+w*.8,y-46),(x+w*.8,y-22),(x+w,y-22),(x+w,y)]); P.add(r_,conc(r_,7)); P.add(cir(x+w/2,y-34,14),cir(x+w/2,y-34,8))
    else: r_=pl("M%d %d C%d %d %d %d %d %d C%d %d %d %d %d %d Z"%(x,y,x+4,y-40,x+w*.25,y-34,x+w/2,y-74,x+w*.75,y-34,x+w-4,y-40,x+w,y)); P.add(r_,conc(r_,8)); P.add(pl(heart(x+w/2,y-24,12)))
    P.add(q,d_); P.add(box(x,y,x+w,y+12),[seg(x+j*10,y,x+j*10,y+12) for j in range(1,14)]); yy=y+28
    while yy<400: [win(x+w*c_-15,yy,30,44,(i+int(c_*4))%4 if i!=0 else 1) for c_ in ((.27,.73) if w<130 else (.25,.75))]; yy+=74
    P.add(box(x+4,430,x+w-4,520)); aw=pl([(x+2,430),(x+w-2,430),(x+w+2,452),(x-2,452)]); 
    dx=x+(14 if i%2 else w-46); P.add(box(dx,462,dx+32,520),box(dx+6,468,dx+26,488),cir(dx+26,496,2.6)); wx=x+(54 if i%2 else 12); P.add(box(wx,464,wx+w-68,508),[seg(wx+(w-68)*j/3,464,wx+(w-68)*j/3,508) for j in (1,2)],seg(wx,486,wx+w-68,486)); P.add(aw,[seg(x+2+j*(w-4)/9,430,x-2+j*(w+4)/9,452) for j in range(1,9)]); [P.add(pl(A(x-2+(j+.5)*(w+4)/9,452,(w+4)/18,8,0,180)+" Z")) for j in range(9)]
    x+=w
P.add(box(10,520,790,590),scales(box(10,520,790,590),16)); 
for x in (136,392,652): P.add(box(x-3,410,x+3,560)); P.add([(x-14,380),(x+14,380),(x+9,412),(x-9,412)],seg(x,380,x,412)); P.add([(x-18,380),(x+18,380),(x,362)]); P.add([(x-12,560),(x+12,560),(x+6,545),(x-6,545)])
done("street","Street of Tall Houses",P)
# 21 harbour village on a hill
P=Page(); sky=box(10,10,790,420); P.add(sky,[seg(650,120,*pol(650,120,900,k*12)) for k in range(30)]); P.add(cir(650,120,58),conc(cir(650,120,58),12,3)); random.seed(12)
for x,y,r in [(130,70,30),(420,60,26)]: c_=unary_union([cir(x,y,r),cir(x+r,y-12,r),cir(x+2*r,y,r),cir(x+r,y+12,r)]); P.add(c_,conc(c_,8,2))
hill=pl(S([(0,330),(150,190),(330,140),(520,200),(680,300),(800,350)])+" L800 470 L0 470 Z"); P.add(hill,scales(hill,16))
hs=sorted([(x+random.uniform(-6,6),y) for y,xs in [(215,(230,300,370,440)),(265,(140,210,285,355,430,510)),(320,(60,130,200,275,350,425,500,580)),(380,(40,110,185,260,335,410,485,560,635,710))] for x in xs],key=lambda a:a[1])
for i,(x,y) in enumerate(hs):
    w,h=random.choice([(58,58),(62,66),(54,72)]); P.add(box(x,y,x+w,y+h),[tangle(box(x,y,x+w,y+h),[1,6,4][i%3])] if i%3==0 else []); 
    for wx in (x+9,x+w-23): P.add(box(wx,y+10,wx+14,y+28),seg(wx+7,y+10,wx+7,y+28),seg(wx,y+19,wx+14,y+19))
    P.add(box(x+w/2-7,y+h-24,x+w/2+7,y+h)); r_=pl([(x-6,y),(x+w+6,y),(x+w-8,y-24),(x+8,y-24)]) if i%2 else pl([(x-6,y),(x+w/2,y-32),(x+w+6,y)]); P.add(r_,scales(r_,8) if i%4<2 else hatch(r_,90,8))
P.add(box(10,440,790,462),[seg(k*26,440,k*26,462) for k in range(1,31)]); sea=box(10,462,790,590); P.add(sea,scales(sea,20,180,True))
for x,y,k in [(130,520,1),(390,545,1.15),(650,525,1)]:
    P.add([(x-70*k,y),(x+75*k,y-8*k),(x+50*k,y+34*k),(x-50*k,y+34*k)],seg(x-70*k,y+11*k,x+75*k,y+5*k),[cir(x+j*22*k,y+20*k,5*k) for j in (-1,0,1)]); P.add(box(x-3,y-100*k,x+3,y)); a=pl([(x+5,y-94*k),(x+5,y-12*k),(x+58*k,y-14*k)]); P.add(a,hatch(a,20,13)); a=pl([(x-5,y-86*k),(x-5,y-12*k),(x-48*k,y-12*k)]); P.add(a,spots(a,15,4)) 
done("harbour","Harbour Village",P)
# 22 mushrooms
P=Page(); back(P); moon=cir(400,120,86); P.add(FRAME,[cir(400,120,r) for r in range(116,600,34)]); P.add(moon,[cir(370,95,16),cir(425,140,22),cir(420,80,9),cir(360,150,9)])
for x,w,l in [(60,44,1),(180,32,0),(640,34,0),(745,46,1)]: q=pl([(x-w*.5,10),(x+w*.5,10),(x+w*.6,470),(x+w*1.1,560),(x-w*1.1,560),(x-w*.6,470)]); P.add(q,wavy(q,9 if w>40 else 8,3,120,90)); P.add(cir(x,220,w*.27,w*.4),cir(x,220,w*.15,w*.24))
def mush(x,y,r,h,k): 
    st=sm_([(x-r*.24,y-h*.95),(x+r*.24,y-h*.95),(x+r*.2,y-h*.4),(x+r*.34,y),(x-r*.34,y),(x-r*.2,y-h*.4)]); P.add(st,hatch(st,90,max(7,r*.1))); sk=cir(x,y-h*.72,r*.36,r*.12); P.add(sk,[seg(x+j*r*.08,y-h*.8,x+j*r*.09,y-h*.6) for j in range(-4,5)])
    g_=cir(x,y-h,r,r*.24); P.add(g_,[seg(x,y-h-r*.1,*pol(x,y-h-r*.1,r*1.3,j*11.25)) for j in range(0,17)]); cp=pl("M%s C%s %s %s C%s %s %s C%s %s %s Z"%(pt(x-r,y-h),pt(x-r*.95,y-h-r*.75),pt(x-r*.4,y-h-r*1.05),pt(x,y-h-r*1.05),pt(x+r*.4,y-h-r*1.05),pt(x+r*.95,y-h-r*.75),pt(x+r,y-h),pt(x+r*.5,y-h-r*.2),pt(x-r*.5,y-h-r*.2),pt(x-r,y-h)))
    P.add(cp,[ [cir(x+a*r,y-h-b*r,c*r) for a,b,c in [(0,.62,.19),(-.42,.5,.14),(.45,.48,.15),(-.68,.24,.1),(.72,.2,.09),(-.18,.3,.1),(.22,.28,.11),(-.2,.9,.07),(.26,.87,.08)]]+[cir(x+a*r,y-h-b*r,c*r) for a,b,c in [(0,.62,.1),(-.42,.5,.07),(.45,.48,.08)]], scales(cp,r*.17,180), hatch(cp,90,r*.13)+[cir(x,y-h-r*.1,r*f_) for f_ in (.35,.62)], blooms(cp,30,11)][k])
mush(560,470,70,170,1); mush(255,480,76,200,2); mush(400,520,128,210,0); mush(150,545,62,100,3); mush(650,545,74,110,0); mush(530,565,44,60,2); mush(280,570,48,64,1)
gr=pl(S([(0,560),(100,545),(250,560),(400,545),(560,562),(700,545),(800,558)])+" L800 600 L0 600 Z"); P.add(gr,scales(gr,9)); random.seed(2)
for i in range(22): x=20+i*36; [leaf(P,x,585,60+(i*7)%30,14,-90+q,3,1) for q in (-32,0,30)]
for x,y in [(275,60),(525,60),(120,330),(690,330)]: P.add(pl(star(x,y,17,8,.5)),cir(x,y,5))
done("mushrooms","Mushroom Wood",P)
# 23 mountains
P=Page(); sky=FRAME; swl=[swirl(x,y,r,2.6,a_,d_) for x,y,r,a_,d_ in [(130,110,80,0,1),(330,80,62,90,-1),(560,130,84,180,1)]]; P.add(sky,wavy(sky,18,9,190))
for x,y,r,a_,d_ in [(130,110,82,0,1),(330,80,64,90,-1),(540,130,86,180,1)]: q=cir(x,y,r); P.add(q,[cir(x,y,r*f_) for f_ in (.82,.64,.46,.28)],[seg(*pol(x,y,r*(.64 if j%2 else .28),j*20),*pol(x,y,r*(.82 if j%2 else .46),j*20)) for j in range(18)])
mandala(P,700,90,[('band',34,0),('ray',12,24),('spike',26,18)])
for pts,k in [([(0,340),(90,210),(180,290),(280,170),(390,300),(500,200),(610,310),(700,230),(800,330)],1),([(0,400),(120,300),(230,390),(350,280),(480,400),(620,310),(800,420)],2),([(0,470),(200,390),(400,460),(600,390),(800,470)],3)]:
    q=pl(L(*sum([list(a) for a in pts],[]))+" L800 600 L0 600 Z") if k<3 else pl(S(pts)+" L800 600 L0 600 Z"); P.add(q,[LineString([(x,y+j*(16 if k<3 else 15)+(4 if (n+j)%2 else 0)) for n,(x,y) in enumerate(pts)]) for j in range(1,9)] if k<3 else wavy(q,14,5,90,-6))
for x,y,h in [(60,520,150),(130,545,120),(700,530,170),(620,550,120),(755,560,130),(240,560,90),(540,565,84)]:
    P.add(box(x-5,y-10,x+5,y+20)); [P.add(pl([(x-h*(.2+.07*j),y-h*.2*(3-j)),(x+h*(.2+.07*j),y-h*.2*(3-j)),(x,y-h*.2*(3-j)-h*.42)]),hatch(box(x-h*.5,y-h*1.2,x+h*.5,y),90,h*.085)) for j in (3,2,1,0)]
lk=cir(395,560,130,34); P.add(lk,conc(lk,9,3)); done("mountains","Moonlit Mountains",P)
# 24 balloons
P=Page(); back(P); 
for x,y,r in [(90,480,44),(300,520,40),(560,500,46),(720,400,36),(330,60,30),(620,40,26)]: c_=unary_union([cir(x,y,r),cir(x+r,y-r*.4,r),cir(x+2*r,y,r),cir(x+r,y+r*.3,r)]); P.add(c_,conc(c_,9,2),[swirl(x+j*r,y,r*.6,1.6,0) for j in (0,2)])
P.add(pl(S([(0,560),(200,530),(400,565),(600,530),(800,560)])+" L800 600 L0 600 Z"),hatch(FRAME,70,16))
def ball(x,y,r,k):
    bl=pl("M%s C%s %s %s C%s %s %s Z"%(pt(x-r*.22,y+r*1.25),pt(x-r*1.5,y+r*.3),pt(x-r*1.05,y-r),pt(x,y-r),pt(x+r*1.05,y-r),pt(x+r*1.5,y+r*.3),pt(x+r*.22,y+r*1.25))); P.lines(seg(x-r*.2,y+r*1.25,x-r*.16,y+r*1.6),seg(x+r*.2,y+r*1.25,x+r*.16,y+r*1.6)); bs=box(x-r*.2,y+r*1.58,x+r*.2,y+r*1.88); P.add(bs,bricks(bs,r*.13,r*.1))
    g_=[cur((x,y-r),(x+j*r*.62,y-r*.1),(x+j*r*.13,y+r*1.25)) for j in (-1.1,-.4,.4,1.1)]; P.add(bl,g_); b1=bl.intersection(box(x-2*r,y-r*.35,x+2*r,y+r*.3)); P.add(b1,[seg(x-2*r,y-r*.22,x+2*r,y-r*.22),seg(x-2*r,y+r*.17,x+2*r,y+r*.17)])
    n=9; [P.add(z_,conc(z_,r*.035,1)) for z_ in [[lambda j=j:pl(heart(x+j*r*.42,y-r*.03,r*.13)),lambda j=j:pl(star(x+j*r*.42,y-r*.03,r*.17)),lambda j=j:cir(x+j*r*.42,y-r*.03,r*.14),lambda j=j:pl([(x+j*r*.42-r*.18,y-r*.03),(x+j*r*.42,y-r*.19),(x+j*r*.42+r*.18,y-r*.03),(x+j*r*.42,y+r*.13)])][k]() for j in (-2,-1,0,1,2)]]
    lo=bl.intersection(box(x-2*r,y+r*.45,x+2*r,y+r*.62)); P.add(lo,LineString([(x-r+j*r*.1,y+r*(.45 if j%2 else .62)) for j in range(21)]))
ball(640,190,92,3); ball(150,170,100,1); ball(395,230,150,0); ball(610,420,56,2) ; ball(210,430,52,3); ball(500,60,40,2) if 0 else None
for x,y in [(265,55),(545,40),(560,330),(725,330),(60,340)]: P.add(tp([(x-22,y-8),(x-10,y-14),(x,y),(x+10,y-14),(x+22,y-8)],[2,3,3,3,2]))
done("balloons","Balloon Festival",P)
# 25-29 geometric
P=Page(); s_=46
for j in range(-1,10):
    for i in range(-1,11):
        x=i*s_*1.732+(s_*.866 if j%2 else 0)+10; y=j*s_*1.5+20; v=[pol(x,y,s_,30+60*k) for k in range(6)]; c_=(x,y); k=(i*2+j)%4
        for m,(a,b_) in enumerate([(3,5),(5,1),(1,3)]): 
            q=pl([c_,v[a],v[(a+1)%6],v[b_]]); P.add(q,[conc(q,7,1) if k==0 else [seg(*[(c_[0]*(1-t_)+v[b_][0]*t_,c_[1]*(1-t_)+v[b_][1]*t_)][0],*[(v[a][0]*(1-t_)+v[(a+1)%6][0]*t_,v[a][1]*(1-t_)+v[(a+1)%6][1]*t_)][0]) for t_ in (.33,.66)] if k==1 else cir(q.centroid.x,q.centroid.y,11) if k==2 else [] ])
done("cubes","Stacked Cubes",P)
P=Page(); a_=130
for i in range(-1,7):
    for j in range(-1,6): 
        x,y=10+i*a_,40+j*a_; P.add(box(x,y,x+a_,y+a_))
for i in range(-1,8):
    for j in range(-1,6):
        x,y=10+i*a_,40+j*a_; s8=pl(star(x,y,a_*.5,8,.76,0)); P.add(s8,conc(s8,8,1)); s2=pl(star(x,y,a_*.33,8,.6,22.5)); P.add(s2); mandala(P,x,y,[('band',6,0),('petal',20,8)],0)
for i in range(-1,7):
    for j in range(-1,6):
        x,y=10+i*a_,40+j*a_; cx,cy=x+a_/2,y+a_/2; q=pl(star(cx,cy,a_*.36,4,.5,45)); P.add(q,conc(q,7,2)); 
done("tiles","Star Tiles",P)
P=Page(); w=44; n=0
for i in range(-9,18):
    x0=i*w*1.6; 
for ang in (0,): 
    st_=70; bw=23
    for i in range(0,13):
        for j in range(0,10): pass
    V=[10+st_*i+st_/2-5 for i in range(12)]; Hh=[10+st_*j+st_/2-7 for j in range(9)]
    for i in range(-1,12):
        for j in range(-1,9): 
            x,y=10+st_*i+st_-5,10+st_*j+st_-7; q=box(x-(st_-2*bw)/2-.1,y-(st_-2*bw)/2,x+(st_-2*bw)/2,y+(st_-2*bw)/2); P.add(q,cir(x,y,7))
    fill=lambda q,k,v:([seg(q.centroid.x-60*(1-v),q.centroid.y-60*v+0,q.centroid.x+60*(1-v),q.centroid.y+60*v)] if 0 else [])
    for i,x in enumerate(V): P.add(box(x-bw,0,x+bw,600),seg(x-bw+8,0,x-bw+8,600),seg(x+bw-8,0,x+bw-8,600),[[cir(x,y_,8) for y_ in range(0,620,35)],[LineString([(x+(13 if k%2 else -13),k*17.5) for k in range(36)])],[pl([(x-12,y_),(x,y_-16),(x+12,y_),(x,y_+16)]) for y_ in range(0,640,35)]][i%3])
    for j,y in enumerate(Hh):
        for i,x in enumerate(V):
            if (i+j)%2: q=box(x-st_*.5-12,y-bw,x+st_*.5+12,y+bw); P.add(q,seg(0,y-bw+8,800,y-bw+8),seg(0,y+bw-8,800,y+bw-8),[[cir(x+k*22,y,8) for k in (-1,0,1)],[LineString([(x+k*12,y+(13 if k%2 else -13)) for k in range(-4,5)])],[pl(heart(x+k*24,y,10)) for k in (-1,0,1)]][j%3],edge=False); P.lines(seg(x-st_*.5-12,y-bw,x+st_*.5+12,y-bw),seg(x-st_*.5-12,y+bw,x+st_*.5+12,y+bw))
done("woven","Woven Ribbons",P)
P=Page(); random.seed(21); R_=[]; back(P,hatch(FRAME,45,15)); t0=0
for r0 in (120,92,70,52,38,26,17,11):
    for _ in range(1500):
        x,y=random.uniform(20,780),random.uniform(20,580); r=r0*random.uniform(.85,1.05)
        if all(math.hypot(x-a,y-b_)>r+c_+4 for a,b_,c_ in R_) : R_.append((x,y,r))
for i,(x,y,r) in enumerate(R_):
    if r>60: mandala(P,x,y,[('band',r*.12,0),(('petal','spike','round')[i%3],r*.32,8+2*(i%3)),('band',r*.06,0),('bead',r*.14,20),(('spike','petal','heart')[i%3],r*.3,16),('band',r*.06,0)],i*17)
    elif r>32: k=i%4; q=cir(x,y,r); P.add(q,conc(q,r*.17,1)); q=q.buffer(-r*.17); (flower(P,x,y,r*.8,8,i*9,k%3,2) if k<2 else P.add(q,[[cir(x,y,r*f_) for f_ in (.65,.45,.25)],tangle(q,3)][k-2]))
    else: q=cir(x,y,r); P.add(q,conc(q,max(5,r*.35),2 if r>15 else 1))
done("circles","World of Circles",P)
P=Page(); r=74
for j in range(-1,18):
    for i in range(-1,8):
        x=10+i*r*1.5+(r*.75 if j%2 else 0); y=60+j*r*.5; q=pl(A(x,y,r*.75,r*.75,0,360)+" Z") ; k=(i+j*2)%3
        P.add(q,[cir(x,y,r*f_) for f_ in (.62,.5)],[[seg(*pol(x,y,r*.18,a_),*pol(x,y,r*.5,a_)) for a_ in range(180,361,20)],[petalp(x,y,r*.05,r*.48,r*.2,a_) for a_ in (200,235,270,305,340)],[cir(x,y,r*.36),cir(x,y,r*.22)]][k],[cir(*pol(x,y,r*.685,a_),2.6) for a_ in range(190,360,20)] if k==1 else [])
done("fans","Golden Fans",P)
# 30 patchwork
P=Page(); n=0
for j in range(4):
    for i in range(5):
        x,y=10+i*156,10+j*145; q=box(x,y,x+156,y+145); cx,cy=x+78,y+72.5; k=(i*3+j*5)%10; P.add(q); f_=q.buffer(-9,join_style=2); P.add(f_)
        if k==0: P.add(f_,tri(f_,34))
        elif k==1: P.add(f_,cross(f_,45,23)); hh=pl(heart(cx,cy,48)); P.add(hh,conc(hh,11,3))
        elif k==2: P.add(f_,hatch(f_,90,17)); flower(P,cx,cy,60,8,0,0,2)
        elif k==3: P.add(f_,scales(f_,17,0,True))
        elif k==4: P.add(f_,honey(f_,17),spots(f_,999))
        elif k==5: P.add(f_,[seg(cx,cy,*pol(cx,cy,140,a_)) for a_ in range(0,360,15)]); st_=pl(star(cx,cy,60,8,.55)); P.add(st_,conc(st_,10,2))
        elif k==6: P.add(f_,wavy(f_,15,6,46)); 
        elif k==7: P.add(f_,blooms(f_,33,13)); 
        elif k==8: [P.add(box(cx-(69-m*12),cy-(63.5-m*11),cx+(69-m*12),cy+(63.5-m*11)),seg(cx-(69-m*12),cy-(63.5-m*11),cx-(57-m*12),cy-(52.5-m*11)),seg(cx+(69-m*12),cy+(63.5-m*11),cx+(57-m*12),cy+(52.5-m*11)),seg(cx+(69-m*12),cy-(63.5-m*11),cx+(57-m*12),cy-(52.5-m*11)),seg(cx-(69-m*12),cy+(63.5-m*11),cx-(57-m*12),cy+(52.5-m*11))) for m in range(5)]
        else: P.add(f_,bricks(f_,27,14)); tt=cir(cx,cy,44); P.add(tt); mandala(P,cx,cy,[('band',10,0),('petal',26,8),('band',8,0)])
done("quilt","Patchwork Quilt",P)
# 31 heart
P=Page(); corners(P,2); hh=pl(heart(400,300,270)); hh=sc_(hh,1.12,1,origin=(400,300)); P.add(hh,conc(hh,14)); q=hh.buffer(-14); P.add(q); P.add(q.buffer(0),[cir(*[(b_.x,b_.y) for b_ in [q.buffer(-9).exterior.interpolate(k*22)]][0],6) for k in range(int(q.buffer(-9).exterior.length/22))]); q=q.buffer(-18); P.add(q)
cs=[seg(400,300,*pol(400,300,500,a_)) for a_ in range(12,372,30)]; from shapely.ops import split
ps_=[q]
for a_ in range(12,192,30): L_=seg(*pol(400,290,600,a_),*pol(400,290,600,a_+180)); ps_=sum([list(split(z_,L_).geoms) for z_ in ps_],[])
for i,z_ in enumerate(sorted(ps_,key=lambda z_:math.atan2(z_.centroid.y-290,z_.centroid.x-400))): 
    z_=z_.buffer(0); P.add(z_,conc(z_,6)); z_=z_.buffer(-6); P.add(z_,tangle(z_,[2,8,10,4,7,3,5,11,1,9,6,0][i%12]))
mandala(P,400,290,[('band',14,0),('petal',38,8),('band',7,0),('bead',15,24),('band',5,0)]); done("heart","Heart of Patterns",P)
# 32 feathers
P=Page(); back(P,spots(FRAME,40,5))
def feather(x,y,l,w,rot,k):
    T=lambda g_:translate(rotate(g_,rot,origin=(0,0)),x,y); q=pl(L(0,0)+" C%s %s %s C%s %s %s Z"%(pt(l*.15,-w*.7),pt(l*.75,-w*.75),pt(l,0),pt(l*.75,w*.75),pt(l*.15,w*.7),pt(0,0))); P.add(T(tp([(-l*.22,0),(l*.1,0)],[2.5,4]))); 
    P.add(T(q)); zs=[(0,.25),(.25,.42),(.42,.6),(.6,.78),(.78,1)]
    for j,(a,b_) in enumerate(zs):
        for s in (-1,1):
            z_=pl([(l*a,0),(l*b_,0),(l*b_+w*.4,s*w),(l*a+w*.4,s*w)]).intersection(q); 
            if z_.area>60: P.add(T(z_),[T(g_) for g_ in ([seg(l*a+m*9,0,l*a+m*9+w*.4,s*w) for m in range(1,14)] if (j+k)%3==0 else scales(z_,9,90) if (j+k)%3==1 else conc(z_,7,3))])
    P.add(T(tp([(0,0),(l*.93,0)],[4,2])))
    c_=cir(l*.8,0,w*.2); P.add(T(c_),T(cir(l*.8,0,w*.11)))
for a in [(120,560,520,120,-78,0),(250,570,430,100,-98,1),(400,575,560,130,-90,2),(540,570,440,104,-80,0),(690,560,520,120,-103,1)]: feather(*a)
done("feathers","Five Feathers",P)
# 33 bookshelf
P=Page(); random.seed(6); back(P)
for j in range(3):
    y0,y1=22+j*190,190+j*190; P.add(box(22,y0-4,778,y1),hatch(box(22,y0-4,778,y1),90,63)); x=26; i=0
    while x<748:
        g_=(j==0 and 330<x<430) or (j==1 and 560<x<660) or (j==2 and 150<x<250)
        if g_:
            w=130
            if j==0: q=sm_([(x+40,y1),(x+90,y1),(x+112,y1-45),(x+85,y1-80),(x+45,y1-80),(x+18,y1-45)]); [leaf(P,x+65,y1-75,72,24,-90+a_,0,3) for a_ in (-70,-35,0,35,70)]; P.add(q,scales(q,11))
            elif j==1: P.add(cir(x+65,y1-85,50),cir(x+65,y1-85,44),[seg(x+65,y1-85,*pol(x+65,y1-85,44,a_)) for a_ in (-60,-150)],[cir(*pol(x+65,y1-85,37,a_),3) for a_ in range(0,360,30)]); P.add([(x+30,y1),(x+100,y1),(x+85,y1-30),(x+45,y1-30)],seg(x+40,y1-15,x+90,y1-15)); [P.add(cir(x+65+s*36,y1-133,18),cir(x+65+s*36,y1-133,10)) for s in (-1,1)]
            else: P.add(box(x+12,y1-26,x+118,y1),seg(x+12,y1-13,x+118,y1-13)); P.add(box(x+22,y1-50,x+110,y1-26),hatch(box(x+22,y1-50,x+110,y1-26),0,6)); P.add(box(x+40,y1-104,x+88,y1-50),[seg(x+40,y1-92,x+88,y1-92),seg(x+40,y1-62,x+88,y1-62)],[pl(heart(x+64,y1-77,9))]); P.add(sm_([(x+64,y1-140),(x+74,y1-118),(x+64,y1-104),(x+54,y1-118)]))
            x+=w; continue
        w=random.choice([24,28,32,36,40]); w=min(w,774-x); h=random.uniform(110,160); q=box(x,y1-h,x+w,y1); k=random.randrange(7); m_=box(x,y1-h*.72,x+w,y1-h*.3); cx=x+w/2
        P.add(q,[seg(x,y1-h*f_,x+w,y1-h*f_) for f_ in (.1,.2,.8,.9)]); P.add(m_,[conc(m_,6,2),hatch(m_,45,10),[cir(cx,y1-h*f_,w*.24) for f_ in (.38,.51,.64)],[pl(heart(cx,y1-h*f_,w*.27)) for f_ in (.4,.62)],LineString([(x+(w if n%2 else 0),y1-h*.3-n*h*.06) for n in range(8)]),scales(m_,w/4),pl(star(cx,y1-h*.51,w*.42))][k]); x+=w; i+=1
    P.add(box(10,y1,790,y1+18),wavy(box(10,y1,790,y1+18),7,2,120)); 
P.add(box(10,10,24,590)); P.add(box(776,10,790,590)); done("books","Cosy Bookshelf",P)
# 34 reef
P=Page(); random.seed(3); back(P,wavy(FRAME,30,8,140))
P.add(pl(S([(0,520),(150,490),(330,525),(520,490),(680,520),(800,500)])+" L800 600 L0 600 Z"),spots(box(0,480,800,600),22,4))
def coral(x,y,l,a_,w,n):
    if n==0: return []
    e_=pol(x,y,l,a_); r_=[tp([(x,y),e_],[w,w*.8])]
    return r_+coral(*e_,l*.78,a_-28,w*.8,n-1)+coral(*e_,l*.78,a_+26,w*.8,n-1)
for x,y,l,w in [(110,530,92,17),(690,540,96,17)]: q=unary_union(coral(x,y,l,-90,w,4)); P.add(q,conc(q,5) if 0 else spots(q,14,2.8))
for x in (330,370,410): P.add(tp([(x,540),(x-22,440),(x+18,350),(x-10,270-abs(x-370))],[11,13,12,3]),cur((x,540),(x-22,440),(x+18,350),(x-10,280)))
q=cir(240,520,80,66); P.add(q,wavy(q,13,5,30)); q=cir(520,530,92,70); P.add(q,honey(q,15)); 
for i in range(9): q=box(430+i*13-6,430-(i*37)%60,430+i*13+6,520).buffer(3); P.add(q,cir(430+i*13,432-(i*37)%60,4))
def ff(x,y,k,s,p_):
    T=lambda g_:translate(sc_(g_,s*k,k,origin=(0,0)),x,y); t_=sm_([(45,0),(80,-32),(74,0),(80,32)]); P.add(T(t_),[T(seg(45,0,85,j*9)) for j in (-2,-1,0,1,2)]); P.add(T(sm_([(-20,-22),(0,-50),(35,-42),(28,-15)])),[T(seg(0,-10,j*13-14,-60)) for j in range(5)]); P.add(T(sm_([(-10,22),(5,44),(25,38),(22,14)])),[T(seg(0,10,j*10,55)) for j in range(4)])
    b_=sm_([(-60,0),(-35,-26),(5,-32),(50,0),(5,32),(-35,26)]); P.add(T(b_),[T(g_) for g_ in [scales(b_.intersection(box(-22,-40,60,40)),9,90),hatch(b_.intersection(box(-22,-40,60,40)),90,11),spots(b_.intersection(box(-22,-40,60,40)),15,4.5)][p_]],T(arc(-32,0,12,28,-80,80))); P.add(T(cir(-40,-6,7)),T(cir(-41,-6,3)))
ff(170,120,1.35,1,0); ff(430,90,1.0,-1,1); ff(600,205,1.35,1,2); ff(300,230,.9,-1,0); ff(520,300,.9,1,1); ff(90,280,.8,-1,2)
j=pl("M668 60 C668 10 778 10 778 60 C758 72 743 52 723 66 C708 52 688 74 668 60 Z"); P.add(j,conc(j,7,1),[cir(708,42,7),cir(738,42,7),cir(723,28,5)]); [P.add(tp([(x,62),(x-8,95),(x+8,125),(x-4,160)],[4,4,3,1.5])) for x in (694,712,732,754)]
sh=pl(star(330,565,34,5,.5)); P.add(sh.buffer(4),spots(sh,11,2.4)); 
for x,y,r in [(270,60,12),(290,35,8),(540,60,14),(560,100,8),(40,180,12),(60,150,7),(760,300,14),(740,330,8),(400,190,10)]: P.add(cir(x,y,r),arc(x,y,r*.55,r*.55,180,270))
done("reef","Coral Reef",P)
# 35 lion
P=Page(); corners(P,0)
for j,(r,n,w) in enumerate([(285,22,92),(238,20,80),(195,18,66)]):
    for i in range(n): q_=360*(i+(j%2)*.5)/n; q=petalp(400,300,60,r,w*1.15,q_,.6); P.add(q,[petalp(400,300,120,r-w*.18,w*.62,q_,.6)],[seg(*pol(400,300,150,q_),*pol(400,300,r-w*.35,q_))] if j!=1 else [cir(*pol(400,300,r-w*(.42+.24*m),q_),w*(.11-.02*m)) for m in range(3)])
for s in (-1,1): q=cir(400+s*105,185,40); P.add(q,conc(q,11,2))
f_=sm_([(400,150),(490,170),(530,270),(505,370),(450,440),(400,455),(350,440),(295,370),(270,270),(310,170)]); P.add(f_)
q=sm_([(400,150),(440,170),(425,250),(400,275),(375,250),(360,170)]); P.add(q,conc(q,9,3)); 
for s in (-1,1):
    x=400+s*62; b_=sm_([(400+s*30,215),(400+s*70,185),(400+s*115,215),(400+s*110,240),(400+s*70,212)]); P.add(b_,hatch(b_,90,11)); P.add(cir(x,260,33,24),cir(x,260,17),cir(x,260,8)); ck=cir(400+s*85,340,38,44); P.add(ck.intersection(f_.buffer(-6)),scales(ck,10)); P.add(cir(400+s*34,375,38,30),spots(cir(400+s*34,375,38,30),15,3.6)); P.lines(*[cur((400+s*55,372+k*9),(400+s*110,372+k*20),(400+s*165,362+k*32)) for k in (-1,0,1)])
P.add(sm_([(400,280),(385,290),(368,335),(400,362),(432,335),(415,290)]),arc(400,322,30,12,200,340)); q=cir(400,418,30,22); P.add(q,conc(q,7,1)); done("lion","Patterned Lion",P)
# 36 sugar-free: teapot and cups
P=Page(); back(P,cross(box(10,10,790,400),45,56)); 
cl=box(10,400,790,590); P.add(cl,hatch(cl,90,44),hatch(cl,0,44)); 
P.add(tp([(530,220),(640,200),(650,330),(540,350)],[17,17,17,17]),cur((530,220),(640,200),(650,330),(540,350))); P.add(tp([(270,330),(190,290),(160,200),(120,180)],[34,22,15,13]),wavy(box(100,150,300,380),12,3,40,50))
tb=sm_([(400,160),(500,185),(560,280),(530,390),(450,430),(350,430),(270,390),(240,280),(300,185)]); P.add(tb,seg(200,215,600,215),seg(200,232,600,232),[cir(260+k*17,223.5,5) for k in range(18)],seg(200,392,600,392),seg(200,408,600,408)); rose(P,400,312,58); [leaf(P,*pol(400,312,54,a_),66,28,a_,0,4) for a_ in (-20,20,160,200)]; flower(P,300,345,24,6,0,1,1); flower(P,500,345,24,6,0,1,1); flower(P,300,275,20,6,0,1,1); flower(P,500,275,20,6,0,1,1)
q=pl(A(400,176,78,44,180,360)+" Z"); P.add(q,scales(q,12)); P.add(cir(400,122,15),cir(400,122,8)); P.add(cir(400,436,70,12))
for x,s in [(150,-1),(650,1)]:
    y=440; P.add(cir(x,y+92,112,24),cir(x,y+92,92,17),[seg(x,y+92,*pol(x,y+92,130,a_)) for a_ in range(0,360,15)]); hd=cir(x+s*74,y+30,28,30).difference(cir(x+s*74,y+30,15,17)); P.add(hd); c_=pl("M%d %d C%d %d %d %d %d %d L%d %d C%d %d %d %d %d %d Z"%(x-75,y-14,x-72,y+50,x-45,y+88,x-30,y+92,x+30,y+92,x+45,y+88,x+72,y+50,x+75,y-14)); P.add(c_,seg(x-90,y+8,x+90,y+8),LineString([(x-80+k*10,y+(8 if k%2 else 22)) for k in range(17)]),seg(x-90,y+22,x+90,y+22)); flower(P,x,y+54,27,8,0,0,1); [flower(P,x+d_*46,y+42,14,6,0,3,1) for d_ in(-1,1)]; P.add(cir(x,y-14,75,16),cir(x,y-12,62,10))
P.add(cir(400,520,120,34),cir(400,520,100,26)); [P.add(cir(x,y,34,20),cir(x,y,20,11),[cir(x+a,y+b_,2.6) for a,b_ in [(-26,0),(26,0),(0,15),(0,-15)]]) for x,y in [(360,512),(440,512),(400,498)]]
done("tea","Afternoon Tea",P)
