"""1.12.2 plants and water features. Coordinates relative to the selection anchor."""
import math
WATER='9:0'
PLANTS={'31:1','31:2','37:0'}|{f'38:{n}' for n in range(9)}
LEAVES={'18:4','18:5','18:6','18:7','161:4','161:5'}
NATURE=PLANTS|LEAVES|{WATER,'3:1'}
SOLID={1,3,4,5,17,20,24,45,48,49,89,95,98,112,155,159,162,168,169,172,179,201,206,215,251}
def check(data):
    count=0
    for (x,y,z),(v,_) in data.items():
        if v in PLANTS and data.get((x,y-1,z),(None,))[0]!='3:1':
            raise ValueError('Planta sin tierra estéril propia')
        if v!=WATER:continue
        count+=1
        if count>256:raise ValueError('Máximo 256 fuentes por plano')
        for p in [(x,y-1,z),(x+1,y,z),(x-1,y,z),(x,y,z-1),(x,y,z+1)]:
            wall=data.get(p,('0:0',))[0]
            if wall!=WATER and int(wall.split(':')[0]) not in SOLID:raise ValueError('Agua sin contención')
def basin(b,cells,side='168:1',floor='168:2'):
    for x,y,z in sorted(cells):
        for i,j,k in ((0,-1,0),(1,0,0),(-1,0,0),(0,0,1),(0,0,-1)):
            p=x+i,y+j,z+k
            if p not in cells:b.put(p,floor if j else side)
    for p in sorted(cells):b.put(p,WATER)

def giant(b,x,y,z,h,log,leaf,kind):
    """Old tree: tapered leaning trunk, spreading roots, branches at the golden angle and one leaf cloud per tip.
    Anything that would leave the capture or touch another block is skipped, so it fits between buildings."""
    from texturas import cell
    seed=lambda n,k=0:cell(x+n*7,h+k*13,z-n*5)
    across={0:log,1:f'{log.split(":")[0]}:{int(log.split(":")[1])+4}',2:f'{log.split(":")[0]}:{int(log.split(":")[1])+8}'}
    def free(p):return p not in b.data and b.old(p)=='0:0'
    base=max(1.2,h/15);lean=(seed(1)-.5)*h*.16,(seed(2)-.5)*h*.16
    def center(t):return x+lean[0]*t*t,z+lean[1]*t*t
    def limb(a,c,thick):
        n=max(1,round(max(abs(v-u) for u,v in zip(a,c))*1.5));run=abs(c[0]-a[0]),abs(c[1]-a[1]),abs(c[2]-a[2])
        mat=across[0 if run[1]>=max(run[0],run[2]) else 1 if run[0]>=run[2] else 2]
        for i in range(n+1):
            t=i/n;q=[u+(v-u)*t for u,v in zip(a,c)];q[1]-=math.sin(t*math.pi)*n*.05
            r=thick*(1-.7*t);R=math.ceil(r)
            for u in range(-R,R+1):
                for v in range(-R,R+1):
                    for w in range(-R,R+1):
                        p=(round(q[0]+u),round(q[1]+v),round(q[2]+w))
                        if (u*u+v*v+w*w<=r*r+.1) and p[1]>=y and free(p):b.put(p,mat)
    top=round(h*(.97 if kind=='pino' else .82))
    for j in range(top+1):
        t=j/h;cx,cz=center(t);r=max(.6,base*(1-.75*t)+base*.7*math.exp(-j/max(1,h*.06)))
        R=math.ceil(r)+1
        for u in range(-R,R+1):
            for w in range(-R,R+1):
                p=(round(cx)+u,y+j,round(cz)+w)
                if math.hypot(u,w)<=r+(seed(u+9,w+9)-.5)*.5 and (u==w==0 and p not in b.data or free(p)):b.put(p,log)
    roots=5+round(seed(3)*2)
    for i in range(roots):
        a=2*math.pi*(i+seed(i,3)*.5)/roots;reach=base*2+h*.1*(.7+seed(i,4)*.6)
        limb((x+math.cos(a)*base,y+h*.07,z+math.sin(a)*base),(x+math.cos(a)*reach,y,z+math.sin(a)*reach),max(.7,base*.45))
    def cloud(c,rx,ry):
        # Hollow, so a crown costs a third of the blocks. Lower half flatter, edge broken by noise.
        for u in range(-math.ceil(rx),math.ceil(rx)+1):
            for v in range(-math.ceil(ry),math.ceil(ry)+1):
                for w in range(-math.ceil(rx),math.ceil(rx)+1):
                    d=math.sqrt((u/rx)**2+(w/rx)**2+(v/(ry if v>0 else ry*.6))**2)
                    p=(round(c[0])+u,round(c[1])+v,round(c[2])+w)
                    if .62<d<=1+(cell(p[0]*3,p[1]*3,p[2]*3)-.65)*.45 and free(p):b.put(p,leaf)
    tips=[]
    count=round(h*(.75 if kind=='pino' else .38))
    for i in range(count):
        t=(.25+.7*i/count) if kind=='pino' else (.42+.4*i/count)
        a=i*2.39996+seed(5)*6.28;cx,cz=center(t);j=y+h*t
        reach=h*(.3*(1-t)+.03) if kind=='pino' else h*(.34-.2*abs(t-.52))*(.8+seed(i,6)*.4)
        rise=-reach*.12 if kind=='pino' else reach*(.35+seed(i,7)*.3)
        tip=(cx+math.cos(a)*reach,min(y+h-2,j+rise),cz+math.sin(a)*reach)
        limb((cx,j,cz),tip,max(.55,base*.42*(1-t*.6)));tips.append((tip,reach))
    cx,cz=center(1)
    if kind=='pino':
        for tip,reach in tips:cloud(tip,max(1.6,reach*.42),1.5);cloud(((tip[0]+cx)/2,tip[1]+.6,(tip[2]+cz)/2),max(1.4,reach*.4),1.4)
        cloud((cx,y+h-1,cz),1.5,2.6)
    else:
        for i,(tip,reach) in enumerate(tips):r=h*(.1+seed(i,8)*.05)+1;cloud(tip,r,r*.62)
        cloud((cx,y+h*.86,cz),h*.16+1,h*.12+1)

def tree(b,x,y,z,h,kind):
    if not 4<=h<=60:raise ValueError('altura de árbol 4..60')
    log,leaf={'pino':('17:1','18:5'),'roble':('17:0','18:4'),'abedul':('17:2','18:6'),
              'acacia':('162:0','161:4'),'oscuro':('162:1','161:5')}[kind]
    if h>18:giant(b,x,y,z,h,log,leaf,kind);return
    for j in range(h):b.put((x,y+j,z),log)
    if kind=='pino':
        for j in range(2,h+1):
            radius=min(4,math.ceil((h-j)/3)+(j%2 if j<h-1 else 0))
            for i in range(-radius,radius+1):
                for k in range(-radius,radius+1):
                    if abs(i)+abs(k)<=radius+1 and (i or k or j==h):b.put((x+i,y+j,z+k),leaf)
        return
    for i,k,dy in [(2,0,-1),(-2,1,-2),(0,-2,-1),(0,0,1)]:
        for j in (1,2):
            b.put((x+round(i*j/2),y+h+dy-2+j,z+round(k*j/2)),log)
        for u in range(-2,3):
            for w in range(-2,3):
                for v in range(-1,2):
                    p=(x+i+u,y+h+dy+v,z+k+w)
                    if u*u+w*w+v*v*3<=6 and p not in b.data:b.put(p,leaf)
def command(b,op,a,number):
    if op=='arbol':
        x,y,z,h=map(number,a[:-1]);tree(b,x,y,z,h,a[-1]);return
    if op=='jardin':
        x,y,z,u,w=map(number,a)
        if abs(x-u)>32 or abs(w-z)>32:raise ValueError()
        for i in range(min(x,u),max(x,u)+1):
            for k in range(min(w,z),max(w,z)+1):
                v=(i*73^k*41)%13
                b.put((i,y,k),'3:1')
                if v<10:b.put((i,y+1,k),('31:1','31:2','31:1','37:0','38:0','38:3','38:8','31:1','38:6','31:2')[v])
        return
    if op=='estanque':
        x,y,z,r,s=map(number,a)
        if not (1<=r<=8 and 1<=s<=8):raise ValueError()
        cells={(x+i,y,z+j) for i in range(-r,r+1) for j in range(-s,s+1) if (i/r)**2+(j/s)**2<=1}
        # The rim is the stone of the house, and closes its corners.
        own=b.styled and b.style!='marino' and all(int(v.split(':')[0]) in SOLID for v in b.pal.get('cimiento',['0:0']))
        if own:
            for i,_,k in cells:
                for u in (-1,1):
                    for w in (-1,1):
                        if (i+u,y,k+w) not in cells:b.put((i+u,y,k+w),'cimiento')
        basin(b,cells,*(('cimiento','cimiento') if own else ()))
    else:
        x,y,z,h,width=map(number,a)
        if not(2<=h<=32 and 1<=width<=5):raise ValueError()
        basin(b,{(x+i,y-j,z) for i in range(width) for j in range(h)},'20:0','169:0')
