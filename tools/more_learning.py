from shapes import *
def sh(i,n,lv,*st): scene(i,n,"Shapes",lv,*st)
def reg(n,r=220,off=-90,cx=400,cy=300): return Z(*sum([[cx+r*math.cos(math.radians(off+360*k/n)),cy+r*math.sin(math.radians(off+360*k/n))] for k in range(n)],[]))
sh("s_oval","Oval",1,("A stretched circle",[e(400,300,260,170)]))
sh("s_pentagon","Pentagon",1,("Five straight sides",[reg(5,230)]))
sh("s_hexagon","Hexagon",1,("Six straight sides",[reg(6,225,0)]))
sh("s_octagon","Octagon",2,("Eight straight sides",[reg(8,225,22.5)]))
sh("s_diamond","Diamond",1,("Four slanted sides",[Z(400,70,580,300,400,530,220,300)]))
sh("s_semi","Semicircle",1,("The curved top",[A(400,400,240,240,180,360)]),("The flat bottom",[L(160,400,640,400)]))
sh("s_crescent","Crescent",2,("The outside curve",[S([(470,80),(300,130),(230,300),(300,470),(470,520)])]),("The inside curve",[S([(470,80),(390,180),(365,300),(390,420),(470,520)])]))
sh("s_cross","Cross",2,("Twelve sides, all the way round",[Z(330,90,470,90,470,230,610,230,610,370,470,370,470,510,330,510,330,370,190,370,190,230,330,230)]))
sh("s_arrow","Arrow",1,("The long part",[L(420,240,130,240,130,360,420,360)]),("The pointy part",[L(420,240,420,130,670,300,420,470,420,360)]))
sh("s_teardrop","Teardrop",1,("Pointy at the top, round at the bottom",["M400 80 C430 200 560 270 560 390 C560 480 490 540 400 540 C310 540 240 480 240 390 C240 270 370 200 400 80 Z"]))
sh("s_trapezium","Trapezium",1,("Short top, long bottom",[Z(290,170,510,170,640,430,160,430)]))
sh("s_parallelogram","Parallelogram",2,("A rectangle leaning over",[Z(270,180,680,180,530,420,120,420)]))
sh("s_kite","Kite",1,("Four sides",[Z(400,60,540,210,400,480,260,210)]),("The cross in the middle",[L(400,60,400,480),L(260,210,540,210)]),("A curly tail",[S([(400,480),(440,510),(410,540),(450,565),(430,590)])]))
sh("s_ring","Ring",2,("The outside circle",[e(400,300,220)]),("The inside circle",[e(400,300,130)]))
sh("s_spiral","Spiral",2,("Start in the middle and go round",[S([(400+(12+k*7.6)*math.cos(k*.5),300+(12+k*7.6)*math.sin(k*.5)) for k in range(28)])]))
sh("s_zigzag","Zigzag",1,("Up and down, up and down",[L(90,400,190,200,290,400,390,200,490,400,590,200,690,400)]),("A smaller one",[L(90,520,140,450,190,520,240,450,290,520,340,450,390,520,440,450,490,520,540,450,590,520,640,450,690,520)]))
sh("s_wave","Wavy Line",1,("Like the sea",[S([(80,250),(160,160),(240,250),(320,340),(400,250),(480,160),(560,250),(640,340),(720,250)])]),("Smaller waves",[S([(80+k*40,460+(-28 if k%4==1 else 28 if k%4==3 else 0)) for k in range(17)])]))
sh("s_cube","Cube",2,("The front square",[R(200,220,270,270)]),("Three slanted lines",[L(200,220,320,110),L(470,220,590,110),L(470,490,590,380)]),("The back edges",[L(320,110,590,110,590,380)]))
sh("s_cylinder","Cylinder",2,("The round top",[e(400,140,170,55)]),("Two straight sides",[L(230,140,230,450),L(570,140,570,450)]),("The curved bottom",[A(400,450,170,55,180,0)]))
sh("s_cone","Cone",2,("Two slanted sides",[L(400,70,220,450),L(400,70,580,450)]),("The round bottom",[e(400,450,180,58)]))
# ---- words to write
adv=dict(m=250,w=240,i=60,j=80,l=60,t=130,f=130,r=125)
def word(w,lv):
    ws=[adv.get(ch,190) for ch in w]; tot=sum(ws); sc=min(1.0,700/tot); x=400-tot*sc/2; st=[]
    for ch,a_ in zip(w,ws):
        cx=x+a_*sc/2; 
        st.append(("Write "+ch,[q(p,cx+(-15*sc if ch in "" else 0),0,sc) for p in SMALL[ch]])); x+=a_*sc
    pic("w_"+w,w,"Words",lv,*st)
for w in "cat dog sun hat bus pig hen fox bed cup mum dad".split(): word(w,1)
for w in "fish frog star moon tree book ball bird jump love".split(): word(w,2)
for w in "horse happy".split(): word(w,3)
# ---- numbers 11 to 30
from pics import D
DG=dict(D)
for n in range(11,31):
    x,y=str(n); pic("n_%d"%n,str(n),"Numbers",1 if n<=20 else 2,("First the "+x,[q(p,250,0,1.15) for p in DG[x]]),("Then the "+y,[q(p,545,0,1.15) for p in DG[y]]))
