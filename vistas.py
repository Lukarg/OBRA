"""Three orthographic voxel views with flat shading. Optional Pillow."""
import base64,io
from arquitectura import AIR,parse
COLORS={9:0x288bdd,3:0x845637,18:0x418347,161:0x346c35,31:0x8baa46,37:0xffd83f,38:0xe06680,4:0x8c928d,5:0xc79a60,17:0x875639,20:0x93dbea,44:0xbdbfbc,45:0xb66145,
        53:0xad7947,85:0x976030,89:0xffcd72,95:0x6bc6cf,98:0x929ca5,102:0x9bcede,
        126:0xd3a571,134:0x795637,155:0xf0ece7,169:0xbef6eb}
DYES=[0xeeeeee,0xef7927,0xac40b7,0x6aace1,0xe4bd24,0x6baf28,0xe888a8,0x454748,
      0x999999,0x29797d,0x773ea8,0x354799,0x77472e,0x546229,0xac3431,0x252525]

COLORS.update({24:0xdecf98,179:0xba6422,182:0xbd6929,188:0x754c2c,191:0x4a311e,
               192:0xb76638,101:0x879294,112:0x4a202b,114:0x4a202b,164:0x533722,
               201:0xa87aa7,203:0xad83ad,205:0xc79bc4,215:0x631c17,216:0xe3d9bd,
               180:0xbf6723,156:0xe3e0da,109:0x8b8e90,162:0x534436})
def color_for(i,m):
    from texturas import colors,family
    rgb=colors().get(family(f'{i}:{m}'))
    if rgb:return int.from_bytes(bytes(rgb),'big')
    if i in (35,95,159,160,251):return DYES[m]
    if i in (5,126):return [0xbf995f,0x80603f,0xd6c688,0xac7653,0xb65d36,0x503522][m%8]
    if i==168:return [0x6ca69d,0x64b6a2,0x345853][m]
    if i==1 and m in (5,6):return 0x777b81
    if i==44:return [0xaaa9a8,0xdfd09b,0xa98a53,0x868686,0xb46450,0x929697,0x512636,0xe1ded9][m%8]
    return COLORS.get(i,0xb2b6ba)

def render(plan):
    try:from PIL import Image,ImageDraw
    except ImportError:return None
    pts={parse(k):tuple(map(int,v.split(':'))) for k,v in plan['blocks'].items() if v!=AIR}
    if not pts:return None
    im=Image.new('RGB',(1000,520),'#101820')
    draw=ImageDraw.Draw(im)
    def view(left,top,w,h,angle):
        def proj(x,y,z):
            if not angle:return x,z
            return (x-z)*angle,(x+z)*angle*.5-y
        coords=[proj(*p) for p in pts]
        u,v=zip(*coords)
        scale=min((w-18)/(max(u)-min(u)+2),(h-18)/(max(v)-min(v)+2))
        ox=left+w/2-(max(u)+min(u))*scale/2
        oy=top+h/2-(max(v)+min(v))*scale/2
        draw.rectangle((left,top,left+w-1,top+h-1),'#1b2936')
        def depth(p):return (p[0]+p[2])*angle+p[1]
        for x,y,z in sorted(pts,key=depth):
            i,m=pts[x,y,z]
            color=color_for(i,m)
            u,v=proj(x,y,z)
            a=ox+scale*u;b=oy+scale*v
            def face(vertices,shade):
                rgb=tuple(int(((color>>d)&255)*shade) for d in (16,8,0))
                draw.polygon([(round(a+dx*scale),round(b+dy*scale)) for dx,dy in vertices],rgb,
                             outline='#29313a' if scale>6 else None)
            if not angle:
                if (x,y+1,z) not in pts:face([(-.5,-.5),(.5,-.5),(.5,.5),(-.5,.5)],1)
                continue
            if (x,y,z+angle) not in pts:face([(-1,-.5),(0,0),(0,1),(-1,.5)],.82)
            if (x+angle,y,z) not in pts:face([(0,0),(1,-.5),(1,.5),(0,1)],.59)
            if (x,y+1,z) not in pts:face([(-1,-.5),(0,-1),(1,-.5),(0,0)],1)
    view(0,0,600,520,1);view(606,0,394,257,-1);view(606,263,394,257,0)
    out=io.BytesIO();im.save(out,'PNG')
    return base64.b64encode(out.getvalue()).decode()
