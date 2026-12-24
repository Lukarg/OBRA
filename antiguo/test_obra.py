import subprocess as sp,os
os.environ['OBRA_BOX']='build/obra-box'
proc=sp.Popen(['bash','lab.sh'],stdin=sp.PIPE,stdout=sp.PIPE,text=True)
def expect(text):
    for line in proc.stdout:
        print(line.strip())
        if text in line:return
    raise AssertionError(text)
def cmd(c,msg):
    print('/obra',c)
    proc.stdin.write(c+'\n');proc.stdin.flush()
    expect(msg)
def tool(*args):sp.run(['python','obra.py',*args],check=True)
try:
    expect('B [15, 6, 8]')
    tool('perfil')
    tool('puente','1')
    cmd('ver','Agregar')
    cmd('confirmar','9 98:0')
    cmd('ver','No hay propuesta para esta captura')
    tool('puente','3')
    cmd('ver','Agregar')
    cmd('confirmar','11 98:0')
    tool('deshacer')
    cmd('ver','Agregar')
    cmd('confirmar','9 98:0')
    cmd('check1','PASS revision 1')
    cmd('deshacer','bloques 0')
    cmd('check0','PASS terrain')
finally:
    proc.stdin.close()
    proc.wait(timeout=10)
