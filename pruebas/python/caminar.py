"""Walks like a player who never jumps: up half a block at a time, two blocks of head room, falls allowed."""
STAIRS={53,67,108,109,114,128,134,135,136,156,163,164,180,203}
TALL={85,113,139,188,189,190,191,192};OPEN={0,31,37,38,64,193,194,195,196,197}
def halves(blocks):
    """Solid half cells of {(x,y,z):'id:meta'}."""
    out=set()
    for (x,y,z),v in blocks.items():
        i,m=map(int,v.rstrip('!').split(':'))
        if i in OPEN:continue
        if i in STAIRS:
            f=m&3
            for a in (0,1):
                for c in (0,1):
                    high={0:a==1,1:a==0,2:c==1,3:c==0}[f]
                    for h in (0,1):
                        if h==(m>=4) or high:out.add((2*x+a,2*y+h,2*z+c))
            continue
        hs=((1,) if m>=8 else (0,)) if i in (44,126,182,205) else (0,1,2) if i in TALL else (0,1)
        out|={(2*x+a,2*y+h,2*z+c) for a in (0,1) for c in (0,1) for h in hs}
    return out
def reach(solid,starts,inside,natural=lambda u,h,w:False):
    """solid(u,h,w) on half cells. Returns the feet positions, also in half cells."""
    def stand(u,h,w):return inside(u,w) and solid(u,h-1,w) and not any(solid(u,h+t,w) for t in range(4))
    todo=[s for s in starts if stand(*s)];seen=set(todo)
    while todo:
        u,h,w=todo.pop()
        for i,k in ((1,0),(-1,0),(0,1),(0,-1)):
            for n in (h+2,h+1,h,h-1,h-2,h-3,h-4,h-5,h-6):
                q=(u+i,n,w+k)
                if n==h+2 and not natural(*q) or not stand(*q):continue
                if n>h and any(solid(u,t,w) for t in range(h+4,n+4)) or n<h and any(solid(u+i,t,w+k) for t in range(n,h+4)):continue
                if q not in seen:seen.add(q);todo.append(q)
                break
    return seen
