"""Boxes the player leaves in the world become buildings, one per group, without asking a model."""
import sys;from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[2]/'puente'))
import cajas
from materiales import options
def world(boxes,mode='todo',b=(40,64,40)):
    cols={}
    for x in range(-8,49):
        for z in range(-8,49):
            stack={y:v for (i,j,k,I,J,K,v) in boxes if i<=x<=I and k<=z<=K for y in range(j,J+1)};raw='63=2:0;'
            for y in range(64,121):raw+=f'{y}={stack.get(y,"0:0")};'
            cols[f'{x},{z}']=raw
    return dict(world='w',dim=0,mode=mode,a=[0,63,0],b=list(b),scan={},design={},token='t',low=60,yaw=0,columns=cols)
def opts(style='auto',**k):return options(dict(dict(budget=65536,style=style,detail='detallado',revision='completa',variant=0,scale=1),**k),'casas')
def ids(plan):return {v.split(':')[0] for v in plan['blocks'].values()}
three=[(2,64,3,12,69,10,'35:0'),(13,64,4,18,67,9,'35:0'),(24,64,24,32,75,32,'35:14'),(2,64,26,8,82,32,'35:4')]
plan,n=cajas.build(world(three),opts())
assert n==3,n
assert '35' not in ids(plan) or plan['blocks'].get('2,64,3')!='35:0','quedó la caja'
for x,y,z,X,Y,Z,_ in three:
    for p in ((x,y,z),(X,Y,Z),((x+X)//2,(y+Y)//2,(z+Z)//2)):assert ','.join(map(str,p)) in plan['blocks'],p
assert sum(v.split(':')[0] in ('64','193','194','195','196','197') for v in plan['blocks'].values())>=6,'cada edificio lleva puerta'
walls=[plan['blocks'][k] for k in ('2,66,5','24,66,26','2,66,28')];print('muros',walls)
# Marks on the boxes, not around them.
assert cajas.build(world(three,b=(25,70,27)),opts())[1]==3
assert cajas.build(world(three,b=(12,70,10)),opts())[1]==1
cajas.build(world(three),opts(budget=2048))
# Hollow, without a lid, and round.
hollow=[(2,64,3,14,69,3,'5:0'),(2,64,11,14,69,11,'5:0'),(2,64,3,2,69,11,'5:0'),(14,64,3,14,69,11,'5:0')]
assert len(cajas.masses(cajas.solid(world(hollow))))==1
disc=[(20+i,64,20+k,20+i,80,20+k,'35:3') for i in range(-4,5) for k in range(-4,5) if i*i+k*k<=18]
found=cajas.masses(cajas.solid(world(disc)));assert len(found)==1 and found[0]['round'],found
cajas.build(world(disc),opts('gotico'))
# An L of one material is two bodies, a stacked box is another floor.
ell=cajas.masses(cajas.solid(world([(2,64,2,16,69,8,'35:0'),(2,64,9,8,69,18,'35:0')])));assert len(ell)==2,ell
cajas.build(world([(2,64,2,16,69,14,'35:0'),(5,70,5,12,75,11,'35:1')]),opts('oriental'))
for style in ('bosque','gotico','infernal','moderno','desierto','marino','oriental','industrial'):cajas.build(world(three),opts(style))
# Grass, trees and hills are not boxes. A box in air mode asks for permission.
try:cajas.build(world([(3,64,3,9,70,9,'1:0'),(20,64,20,20,70,20,'17:0')]),opts());raise AssertionError('piedra natural')
except cajas.NoBoxes:pass
try:cajas.build(world(three,mode='aire'),opts());raise AssertionError('modo aire')
except cajas.Fixed:pass
s=world(three);assert cajas.matches(s,'convertí las cajas en casas') and not cajas.matches(s,'una casa') and not cajas.matches(dict(s,b=None),'convertí las cajas')
print('PASS cajas ·',len(plan['blocks']),'bloques en',n,'edificios')
