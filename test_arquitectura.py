import arquitectura as ar
from itertools import product
import json,subprocess,sys,os
from pathlib import Path

s=dict(a=[0,0,0],mode='aire',token='s',design={},scan={f'{x},{y},{z}':('2:0' if y==0 else '0:0')
   for x,y,z in product(range(-16,17),range(33),range(-16,17))})
def validate_context(state):
    c=ar.context(state)
    def restore(boxes):
        return {ar.key(ar.add((i,j,k),state['a'])):v.split()[-1]
                for x,y,z,u,h,w,v in boxes for i,j,k in product(range(x,u+1),range(y,h+1),range(z,w+1))}
    assert restore(c['design'])==state['design']
    merged=restore(c['terrain'])
    merged.update({k:v for k,v in restore(c['design']).items() if state['scan'][k]==v})
    assert merged==state['scan']
    print('PASS compresión reversible',len(c['terrain']),len(c['design']))
def commit(s,plan):
    return dict(s,design=plan['blocks'],parts=plan['parts'],scan={**s['scan'],**plan['blocks']},
       base={k:s['scan'][k] for k in plan['blocks']})
validate_context(s)
if Path('obra-box/site.json').exists():validate_context(json.load(open('obra-box/site.json')))
house=['palette roca 98:0 98:0 98:2','box piso -4 1 -3 4 1 3 5:1','wall casa -4 2 -3 4 5 3 roca',
       'pillars vigas -4 2 -3 4 5 3 17:1','cut entrada 0 2 -3 0 4 -3 -',
       'window ventana -3 2 -3 -1 4 -3 102:0 5:5','mirror ventana x 0',
       'roof techo -5 6 -4 5 4 z 134 5:1','tower torre 7 1 1 3 10 4:0',
       'arch arco -3 6 -3 3 9 -3 98:0','line cornisa -4 5 -3 4 5 -3 126:9',
       'box farol 1 1 -6 1 1 -6 169:0','repeat farol 2 2 0 0']
out=ar.compile_plan(s,house,{})
assert '0,2,-3' not in out['blocks'] and out['blocks']['-5,6,0']=='134:0'
assert out['blocks']['5,6,0']=='134:1' and out['blocks']['5,5,0']=='134:4'
assert out['blocks']['2,3,-3']=='102:0'
c=commit(s,out)
validate_context(c)
up=ar.shortcut(c,'subí el techo dos bloques',{})
assert '-5,6,0' not in up['blocks'] and up['blocks']['-5,8,0']=='134:0'
assert all(up['blocks'][k]==v for k,v in c['design'].items() if c['parts'][k]!='techo')
rot=ar.shortcut(c,'giralo 90 grados',{})
assert rot['blocks']['0,6,-5']=='134:2'
assert ar.compile_plan(c,['rotate all 90']*4,{})==out
for commands in [['box mal 200 0 0 201 0 0 1:0'],['box mal 1 1 1 1 1 1 54:0'],['box mal 0 1 0 10 10 10 4:0']]:
    try:ar.compile_plan(s,commands,{'budget':512})
    except ValueError:continue
    raise AssertionError(commands)
print('PASS componentes, rotación, límites, ventanas y cubierta:',len(out['blocks']))
for n in [512,2048,8192,32768]:
    width=8 if n==512 else 16 if n in (2048,8192) else 32
    h=n//(width**2)
    result=ar.compile_plan(s,[f'box test -16 1 -16 {width-17} {h} {width-17} 1:0'],{'budget':n})
    assert len(result['blocks'])==n
print('PASS presupuestos 512/2048/8192/32768')
test=dict(s,scan=dict(s['scan']))
test['scan']['0,1,0']='3:0'
test['mode']='todo'
level=ar.compile_plan(test,['box piso -1 0 -1 1 0 1 4:0'],{'terrain':'nivelar'})
assert level['blocks']['0,1,0']=='0:0'
print('PASS nivelación local')
