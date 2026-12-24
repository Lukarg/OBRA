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

def tree(b,x,y,z,h,kind):
    if not 4<=h<=18:raise ValueError()
    log,leaf={'pino':('17:1','18:5'),'roble':('17:0','18:4'),'abedul':('17:2','18:6'),
              'acacia':('162:0','161:4'),'oscuro':('162:1','161:5')}[kind]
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
        basin(b,{(x+i,y,z+j) for i in range(-r,r+1) for j in range(-s,s+1) if (i/r)**2+(j/s)**2<=1})
    else:
        x,y,z,h,width=map(number,a)
        if not(2<=h<=32 and 1<=width<=5):raise ValueError()
        basin(b,{(x+i,y-j,z) for i in range(width) for j in range(h)},'20:0','169:0')
