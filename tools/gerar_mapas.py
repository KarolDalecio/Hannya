from PIL import Image,ImageFont,ImageDraw
import numpy as np, cv2, gzip, struct
from pathlib import Path
SRC=Path(__file__).resolve().parent.parent / 'references' / 'hannya_concept.gif'
OUT=Path(__file__).resolve().parent.parent
GRID=128
img=Image.open(SRC)
for i in range(img.n_frames):
    img.seek(i)
    a=np.array(img.convert('RGB'),dtype=np.float32)
    # source GIF contains miniature characters. Blur to recover the original color and shape field.
    a=cv2.GaussianBlur(a,(0,0),1.35)
    small=cv2.resize(a,(GRID,GRID),interpolation=cv2.INTER_AREA)
    # Lift legitimate visible ink while keeping underlying paper black.
    brightness=small.max(axis=2)
    desired=255.0*np.power(np.clip((brightness-3.5)/148.0,0,1),0.67)
    ratio=np.where(brightness>3.5,desired/(brightness+1e-5),0)
    small=np.clip(small*ratio[:,:,None],0,255).astype(np.uint8)
    with gzip.open(OUT/'assets'/f'frame_{i:02d}.rgb.gz','wb',compresslevel=9) as f:
        f.write(small.tobytes(order='C'))
    if i in [0,4,7,9,11]:
        W=1024;dst=Image.new('RGB',(W,W),(5,4,8));d=ImageDraw.Draw(dst)
        font=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSansMono.ttf',10)
        ramp='  .,:;i1tfLCG08@'
        for y in range(GRID):
            for x in range(GRID):
                r,g,b=map(int,small[y,x]); v=max(r,g,b)
                if v<17:continue
                idx=min(len(ramp)-1,round((v/255)**0.72*(len(ramp)-1)))
                c=ramp[idx]
                if c==' ':continue
                d.text((x*8,y*8-1),c,fill=(r,g,b),font=font,stroke_width=0)
        dst.save(OUT/'previews'/f'prototype_frame_{i:02d}.png')
print('Maps generated',img.n_frames)
