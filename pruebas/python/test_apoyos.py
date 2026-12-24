"""Only buildings get a stone footing. Trees, planes and statues never do."""
import sys;from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[2]/'puente'))
from arquitectura import compile_plan
from materiales import options
# Ground drops three blocks to the east.
site=dict(world='w',dim=0,mode='aire',a=[0,63,0],scan={},design={},token='t',low=30,
          columns={f'{x},{z}':('63=1:0;150=0:0;' if x<4 else '60=1:0;150=0:0;') for x in range(-30,31) for z in range(-30,31)})
def plan(*ops):return compile_plan(site,list(ops),options(dict(budget=65536,style='gotico',detail='detallado',revision='completa',variant=1,scale=1),'x'))['blocks']
def low(blocks):return {k:v for k,v in blocks.items() if int(k.split(',')[1])<64 and v!='0:0'}
for ops in (['box fuselaje -3 1 -12 3 1 12 251:0','box fuselaje -4 2 -12 4 5 12 251:0','box ala -14 2 -2 14 2 2 251:8'],
            ['box estatua 5 1 -2 9 9 2 155:0']):
    assert not low(plan(*ops)),(ops,list(low(plan(*ops)).items())[:4])
tree=plan('arbol gigante 2 1 0 30 roble')
assert '4:0' not in tree.values() and '98:0' not in tree.values(),'árbol con piedra'
house=low(plan('volumen casa 0 1 -5 12 6 2 dosaguasx','entrada puerta casa s'))
assert house and all(int(k.split(',')[0])>=4 for k in house),'la casa en pendiente perdió el cimiento'
assert low(plan('wall casa 0 1 -5 12 6 5 45:0')),'las paredes en pendiente perdieron el cimiento'
print('PASS apoyos · sólo los edificios llevan cimiento')
