"""WorldServer stress test, no GUI, network or online credentials."""
import json,subprocess,time
from pathlib import Path
from arquitectura import compile_plan
box=Path('build/obra-box')
p=subprocess.Popen(['bash','pruebas/lab.sh','large'],stdin=subprocess.PIPE,stdout=subprocess.PIPE,text=True)
def wait(needle,cmd=None):
    if cmd:
        p.stdin.write(cmd+'\n');p.stdin.flush()
    for line in p.stdout:
        if needle in line:return
        if 'Exception' in line or 'Error:' in line:raise AssertionError(line)
    raise AssertionError(needle)
def site():return json.loads((box/'site.json').read_text())
def apply(plan):
    (box/'plan.json').write_text(json.dumps(plan))
    wait('Agregar','ver')
    wait('bloques ','confirmar')
    t=site()
    assert t['design']==plan['blocks'] and all(t['scan'][k]==v for k,v in t['design'].items())
    return t
try:
    wait('READY large 1.12.2')
    initial=site()
    nature=['estanque poza 9 2 10 4 3','cascada fuente 22 13 10 12 3','arbol roble 35 1 9 9 roble','jardin flores 37 1 14 50 19','vivienda casa 51 1 7 molino 0']
    green=apply(compile_plan(initial,nature,dict(budget=8192,terrain='ignorar')))
    assert {'9:0','18:4','31:2','38:0'}<=set(green['design'].values())
    wait('bloques 0','deshacer');assert site()['scan']==initial['scan']
    print('PASS WorldServer · agua, árbol, flores, molino y restauración',len(green['design']))
    initial=site()
    from materiales import STYLES,options as theme_options
    builds=[]
    for index,style in enumerate(STYLES):
        x=8+16*(index%4);z=6+16*(index//4)
        builds.extend([f'style {style}',f'fachada sala{index} {x-6} 1 {z-4} {x+6} 6 {z+4}',
            f'portico portal{index} {x} 1 {z+4} s 7 3 5',
            f'roof techo{index} {x-7} 8 {z-5} {x+7} {z+5} x escalera losa'])
    village=apply(compile_plan(initial,builds,theme_options(dict(budget=8192),'casas')))
    assert len(set(village['design'].values()))>35
    wait('bloques 0','deshacer');assert site()['scan']==initial['scan']
    print('PASS WorldServer 1.12.2 · siete casas,',len(village['design']),'bloques,',len(set(village['design'].values())),'variantes, terreno recuperado')
    initial=site()
    ops=['template ala','box masa 0 1 0 15 32 31 98:0','end']
    for i in range(4):
        ops+= [f'place ala{i} ala {16*i} 0 0 0',f'freeze lado{i} {16*i} 1 0 {16*i+15} 32 31']
    options=dict(budget=65536,terrain='ignorar')
    first=apply(compile_plan(initial,ops,options))
    assert len(first['design'])==65536
    print('PASS WorldServer 1.12.2 · 4 sectores y 65536 bloques reales')
    second=apply(compile_plan(first,['cut ala2 32 1 0 47 8 31 -'],dict(options,focus='ala2')))
    assert len(second['design'])==61440
    assert all(second['scan'][f'{x},65,{z}']=='0:0' for x in range(32,48) for z in range(32))
    wait('bloques 65536','deshacer');assert site()['scan']==first['scan']
    wait('bloques 0','deshacer');assert site()['scan']==initial['scan']
    print('PASS WorldServer · retirar 4096, deshacer sector y restaurar mundo')
finally:
    p.stdin.close();p.wait(timeout=10)
