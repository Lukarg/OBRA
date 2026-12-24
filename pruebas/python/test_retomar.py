"""Reproduce failed first-stage photo jobs offline. Never write to real drafts."""
from pathlib import Path
from tempfile import TemporaryDirectory
from unittest.mock import patch
import json
import etapas, pedir

def check_resume(site,job):
    slot=etapas.digest([site['world'],site['dim'],site['a']])
    with TemporaryDirectory() as tmp,patch.object(etapas,'JOBS',Path(tmp)):
        path=Path(tmp)/(slot+'.json')
        etapas.store(path,job)
        req=dict(site=site,resume=True,prompt='')
        try:etapas.run(req,None,None)
        except etapas.JobError as err:assert err.code==18,err.code
        else:raise AssertionError()
        assert json.loads(path.read_text())==job
        calls=[]
        def infer(s,prompt,model,photo,opt,stage,scene):
            assert prompt==job['prompt'] and photo=='mock'
            assert 'Y relativa 4' in scene['agua_en_A']
            calls.append(stage)
            if len(calls)==1:op='line muelle 0 1 0 0 1 0 5:0'
            else:
                assert '9:0' in stage['correccion'] and '(0, 1, 0)' in stage['correccion']
                op='line muelle 0 4 0 0 4 0 5:0'
            return dict(done=True,ops=[op],next='')
        req['photo']='mock'
        with patch.object(pedir,'generate',infer),patch('vistas.render',return_value=None):
            plan=etapas.run(req,pedir.cached_generator(),lambda:None)
        assert len(calls)==2 and plan['token']==site['token'] and len(plan['blocks'])==1
        print('PASS borrador sin etapas, pedido y foto, corrección de choque con agua y nuevo plano')
        site['token']='nuevo'
        site['scan']['0,0,0']='3:0'
        with patch('vistas.render',return_value=None):
            assert etapas.run(req,None,lambda:None)['token']=='nuevo'
        site['scan'][next(iter(plan['blocks']))]='54:0!'
        try:etapas.run(req,None,None)
        except etapas.JobError as err:assert err.code==17
        else:raise AssertionError()
        print('PASS actualización externa irrelevante permitida y cofre protegido')

if __name__=='__main__':
    site=dict(a=[0,0,0],world='test',dim=0,mode='todo',token='test',design={},
              scan={f'0,{y},0':'9:0' if y<4 else '0:0' for y in range(1,10)})
    check_resume(site,dict(signature='vieja',image=True,prompt='muelle',ops=[],model=None,
                           options={},done=False,step=0,next=''))
