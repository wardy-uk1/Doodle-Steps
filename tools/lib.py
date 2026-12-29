import math
def f(v): 
    s="%.1f"%v; return s[:-2] if s.endswith(".0") else s
def pt(x,y): return f(x)+" "+f(y)
def L(*a):
    p=list(zip(a[::2],a[1::2])); return "M"+pt(*p[0])+"".join(" L"+pt(*q) for q in p[1:])
def Z(*a): return L(*a)+" Z"
def S(p,closed=False,t=1.0):
    n=len(p); o="M"+pt(*p[0])
    for i in range(n if closed else n-1):
        g=lambda k: p[k%n] if closed else p[max(0,min(n-1,k))]
        a,b,c,d=g(i-1),g(i),g(i+1),g(i+2)
        o+=" C"+pt(b[0]+(c[0]-a[0])/6*t,b[1]+(c[1]-a[1])/6*t)+" "+pt(c[0]-(d[0]-b[0])/6*t,c[1]-(d[1]-b[1])/6*t)+" "+pt(*c)
    return o+(" Z" if closed else "")
def SC(p): return S(p,True)
def A(cx,cy,rx,ry,a0,a1,rot=0):
    n=max(1,math.ceil(abs(a1-a0)/60)); d=math.radians((a1-a0)/n); k=4/3*math.tan(d/4); r=math.radians(rot)
    def m(x,y): x*=rx;y*=ry; return (cx+x*math.cos(r)-y*math.sin(r),cy+x*math.sin(r)+y*math.cos(r))
    a=math.radians(a0); o="M"+pt(*m(math.cos(a),math.sin(a)))
    for i in range(n):
        b=a+d
        o+=" C"+pt(*m(math.cos(a)-k*math.sin(a),math.sin(a)+k*math.cos(a)))+" "+pt(*m(math.cos(b)+k*math.sin(b),math.sin(b)-k*math.cos(b)))+" "+pt(*m(math.cos(b),math.sin(b))); a=b
    return o
def O(cx,cy,rx,ry=None,rot=0): return A(cx,cy,rx,ry or rx,-90,270,rot)+" Z"
def R(x,y,w,h): return Z(x,y,x+w,y,x+w,y+h,x,y+h)
def join(a,b):  # continue path a with b (drop b's M)
    i=min([k for k in (b.find(" L"),b.find(" C")) if k>0]); return a+b[i:]
def mir(p,cx=400):  # mirror a point list
    return [(2*cx-x,y) for x,y in p]
def SM(p,cx=400): return [S(p),S(mir(p,cx))]
def LM(*a,cx=400):
    b=[2*cx-v if i%2==0 else v for i,v in enumerate(a)]; return [L(*a),L(*b)]
def OM(x,y,rx,ry=None,rot=0,cx=400): return [O(x,y,rx,ry,rot),O(2*cx-x,y,rx,ry,-rot)]
def scal(cx,cy,r,n,b,ry=None,off=0):
    ry=ry or r; o=None
    P=[(cx+r*math.cos(math.radians(off+360*i/n)),cy+ry*math.sin(math.radians(off+360*i/n))) for i in range(n+1)]
    o="M"+pt(*P[0])
    for i in range(n):
        m=math.radians(off+360*(i+.5)/n); h=math.radians(360/n)*.28
        q=lambda a:(cx+(r+b)*math.cos(a),cy+(ry+b)*math.sin(a))
        o+=" C"+pt(*q(m-h))+" "+pt(*q(m+h))+" "+pt(*P[i+1])
    return o+" Z"
def star(cx,cy,r,n=5,k=.42,rot=-90):
    a=[]
    for i in range(2*n):
        q=math.radians(rot+180*i/n); s=r if i%2==0 else r*k; a+=[cx+s*math.cos(q),cy+s*math.sin(q)]
    return Z(*a)
def heart(cx,cy,s): return "M%s C%s %s %s C%s %s %s C%s %s %s C%s %s %s Z"%tuple(pt(cx+x*s,cy+y*s) for x,y in [(0,-.45),(-.25,-1),(-1,-.95),(-1,-.3),(-1,.2),(-.4,.55),(0,.95),(.4,.55),(1,.2),(1,-.3),(1,-.95),(.25,-1),(0,-.45)])
