#!/usr/bin/env python3
"""Intercambio sin red. OBRA_BOX apunta a la carpeta compartida."""
import os, json, sys, tempfile, collections
from pathlib import Path
box=Path(os.environ.get('OBRA_BOX','obra-box'))
s=json.loads((box/'site.json').read_text())
import columnas
class Scan(dict):
    def get(self,k,default=None):return columnas.read(s,k,default)
    def __getitem__(self,k):
        result=self.get(k)
        if result is None:raise KeyError(k)
        return result
    def __contains__(self,k):return self.get(k) is not None
scan=Scan(s['scan'])
def key(x,y,z): return f'{x},{y},{z}'
def bridge(rise):
    x,y,z=s['a']
    u,v,w=s['b']
    length=max(abs(x-u),abs(z-w))
    if (u!=x and w!=z) or length<5 or not 0<=rise<=5:
        sys.exit('Demo requiere eje X o Z, distancia >=5 y arco 0..5')
    dx,dz=(u-x)//length,(w-z)//length
    if not any(scan.get(key(x+i*dx,h,z+i*dz)) in ('8:0','9:0')
               for h in range(min(y,v)-6,max(y,v)+1) for i in range(1,length)):
        sys.exit('Demo de río requiere agua fuente entre las marcas')
    out={}
    for i in range(length+1):
        a,b=x+i*dx,z+i*dz
        level=1+round(y+(v-y)*i/length)
        arch=round(4*rise*i*(length-i)/length**2)
        for j in (-1,0,1):
            X,Z=a+j*dz,b-j*dx
            out[key(X,level,Z)]='5:1'
            if j:
                out[key(X,level+1+arch,Z)]='98:0'
                if i%3==0:
                    for h in range(arch):out[key(X,level+1+h,Z)]='17:0'
                if i in (0,length):
                    h=level-1
                    while scan.get(key(X,h,Z))=='0:0':
                        out[key(X,h,Z)]='4:0'
                        h-=1
                    if scan.get(key(X,h,Z)) not in ('1:0','2:0','3:0','4:0'):
                        sys.exit('Apoyo sin suelo seguro')
        if i in (0,length):
            out[key(a,level,b)]='17:0'
    return out
op=sys.argv[1]
if op=='estado':
    print({k:v for k,v in s.items() if k not in ('scan','design','base','columns')},len(s.get('columns',{})),'columnas',len(s['design']),collections.Counter(scan.values()))
elif op=='leer': print(json.dumps(s))
elif op=='perfil':
    x,y,z=s['a'];u,v,w=s['b'];n=max(abs(x-u),abs(w-z),1)
    for i in range(n+1):
        X,Z=x+round(i*(u-x)/n),z+round(i*(w-z)/n)
        print(X,Z,[(h,scan[key(X,h,Z)]) for h in range(256) if scan.get(key(X,h,Z)) not in (None,'0:0')])
else:
    if op=='puente': blocks=bridge(int(sys.argv[2]))
    elif op=='proponer':
        proposal=json.load(open(sys.argv[2]))
        if proposal['token']!=s['token']:sys.exit('Captura vencida')
        blocks=proposal['blocks']
    elif op=='deshacer':blocks={}
    elif op=='girar':
        x,y,z=s['a'];blocks={}
        for k,m in s['design'].items():
            a,b,c=map(int,k.split(','))
            if m.startswith('17:') and int(m[3:])>=4:m='17:'+str(int(m[3:])^12)
            blocks[key(x+z-c,b,z+a-x)]=m
    else:sys.exit('estado leer perfil puente N proponer archivo girar')
    for k in blocks:
        if k not in scan or scan[k] in ('?','error') or scan[k].endswith('!'):sys.exit('Fuera o protegido '+k)
        if s['mode']=='aire' and scan[k]!='0:0' and k not in s['design']:sys.exit('Ocupado '+k)
    with tempfile.NamedTemporaryFile('w',dir=box,delete=False) as f:
        json.dump(dict(token=s['token'],blocks=blocks,undo=op=='deshacer'),f)
    os.replace(f.name,box/'plan.json')
    print(len(blocks),'bloques. /obra ver y /obra confirmar')
