"""Rebuild the numeric catalogue from the local vanilla jar. No textures are distributed."""
import colorsys,sys,zipfile,io
from pathlib import Path
PUENTE=Path(__file__).resolve().parents[1]/'puente'
sys.path.insert(0,str(PUENTE))
from PIL import Image,ImageStat
from texturas import family
from arquitectura import allowed
dyes='white orange magenta light_blue yellow lime pink gray silver cyan purple blue brown green red black'.split()
woods='oak spruce birch jungle acacia big_oak'.split()
def tex(i,m):
    if 235<=i<=250:return 'glazed_terracotta_'+dyes[i-235]
    if i in (99,100):return 'mushroom_block_'+('inside' if m==0 else 'skin_stem' if m in (10,15) else 'skin_red' if i==100 else 'skin_brown')
    if i in (107,183,184,185,186,187):return 'planks_'+woods[[107,183,184,185,187,186].index(i)]
    if i==3:return ['dirt','coarse_dirt','dirt_podzol_top'][m]
    extra={2:'grass_side',14:'gold_ore',15:'iron_ore',16:'coal_ore',19:'sponge_wet',21:'lapis_ore',56:'diamond_ore',73:'redstone_ore',82:'clay',87:'netherrack',88:'soul_sand',91:'pumpkin_face_on',103:'melon_side',110:'mycelium_top',123:'redstone_lamp_off',129:'emerald_ore',152:'redstone_block',153:'quartz_ore',165:'slime',167:'iron_trapdoor',170:'hay_block_side',174:'ice_packed',198:'end_rod'}
    if i in extra:return extra[i]
    if i in (35,95,159,160,251):
        return {35:'wool_colored_',95:'glass_',160:'glass_',159:'hardened_clay_stained_',251:'concrete_'}[i]+dyes[m]
    if i in (5,126):return 'planks_'+woods[m]
    if i in (17,162):return 'log_'+woods[m+(4 if i==162 else 0)]
    if i in (24,179):return ('red_' if i==179 else '')+'sandstone_'+['normal','carved','smooth'][m]
    if i in (18,161,31,37,38,9):return None
    if i in (85,188,189,190,191,192,53,134,135,136,163,164):
        return 'planks_'+woods[[85,188,189,190,192,191,53,134,135,136,163,164].index(i)%6]
    if i in (1,44,98,139,155,168):
        return {1:'stone stone_granite stone_granite_smooth stone_diorite stone_diorite_smooth stone_andesite stone_andesite_smooth',44:'stone_slab_top sandstone_normal planks_oak cobblestone brick stonebrick nether_brick quartz_block_side',98:'stonebrick stonebrick_mossy stonebrick_cracked stonebrick_carved',139:'cobblestone cobblestone_mossy',155:'quartz_block_side quartz_block_chiseled quartz_block_lines',168:'prismarine_rough prismarine_bricks prismarine_dark'}[i].split()[m]
    return {3:'coarse_dirt',4:'cobblestone',20:'glass',22:'lapis_block',41:'gold_block',42:'iron_block',45:'brick',47:'bookshelf',48:'cobblestone_mossy',49:'obsidian',57:'diamond_block',67:'cobblestone',80:'snow',89:'glowstone',96:'trapdoor',101:'iron_bars',102:'glass',108:'brick',109:'stonebrick',112:'nether_brick',113:'nether_brick',114:'nether_brick',121:'end_stone',128:'sandstone_normal',133:'emerald_block',156:'quartz_block_side',169:'sea_lantern',172:'hardened_clay',173:'coal_block',180:'red_sandstone_normal',182:'red_sandstone_normal',201:'purpur_block',202:'purpur_pillar',203:'purpur_block',205:'purpur_block',206:'end_bricks',213:'magma',214:'nether_wart_block',215:'red_nether_brick',216:'bone_block_side'}[i]
def color(i,m,z):
    name=tex(i,m)
    if not name:
        if i==38:return [0xd33927,0x55c4df,0xbc75e6,0xeeeedd,0xff4831,0xff9c30,0xfffcf4,0xff9cb2,0xfffaaa][m]
        return {9:0x2768d0,18:0x528236,161:0x457631,31:0x76ab42,37:0xffde28}[i]
    im=Image.open(io.BytesIO(z.read('assets/minecraft/textures/blocks/'+name+'.png'))).convert('RGBA')
    rgb=[int(v) for v in ImageStat.Stat(im.convert('RGB'),im.getchannel('A')).mean]
    return int.from_bytes(bytes(rgb),'big')
def group(rgb):
    h,s,v=colorsys.rgb_to_hsv(*rgb.to_bytes(3,'big'))
    if s<.145 or v<43:return 0
    return next(j for j,x in enumerate([0,17,46,73,163,202,253,328,361]) if h*360<x)%8 or 1
def generate(z):
    rows=[]
    for i in range(256):
        for m in range(16):
            v=f'{i}:{m}'
            if allowed(v) and family(v)==v:
                rgb=color(i,m,z)
                rows.append((group(rgb),sum(c*k for c,k in zip(rgb.to_bytes(3,'big'),[3,6,1])),v,rgb))
    with open(PUENTE/'colores.tsv','w') as f:
        for g,_,v,rgb in sorted(rows):print(v,format(rgb,'06x'),g,sep='\t',file=f)
if __name__=='__main__':generate(zipfile.ZipFile(sys.argv[1]))
