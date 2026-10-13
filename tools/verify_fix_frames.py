"""Independent pixel checks on the real game frames from the reported scenarios."""
import json
from pathlib import Path
import numpy as np
from PIL import Image
ROOT=Path(__file__).resolve().parents[1];S=ROOT/'run-qa/screenshots';results=[]
for name in ['crossbow-ads','crossbow-loaded','crossbow-passive-ads']:
 a=np.asarray(Image.open(S/f'fix084-{name}.png').convert('RGB'));h,w=a.shape[:2];x=w//2;y=h//2
 visible=float((a[y-2:y+8,x-2:x+3].mean(2)<140).mean());assert visible>.25,(name,visible)
 results.append({'frame':name,'loadedTipAtCentre':visible})
for n in range(6):
 name=f'crossbow-fire-{n}';a=np.asarray(Image.open(S/f'fix084-{name}.png').convert('RGB'));h,w=a.shape[:2];x=w//2;y=h//2
 body=int((a[y+70:h-105,x-60:x+60].mean(2)<85).sum());assert body>2000,(name,'viewmodel disappeared',body)
 results.append({'frame':name,'visibleReceiverPixels':body})
for name in ['c4-green-preview','satchel-green-preview','cupboard-snapped-preview']:
 a=np.asarray(Image.open(S/f'fix084-{name}.png').convert('RGB')).astype(float);h,w=a.shape[:2];centre=a[h//2-120:h//2+100,w//2-180:w//2+180];green=(centre[:,:,1]>centre[:,:,0]*1.4)&(centre[:,:,1]>centre[:,:,2]*1.2)&(centre[:,:,1]>50);count=int(green.sum());assert count>100,(name,count)
 results.append({'frame':name,'greenPreviewPixels':count})
(ROOT/'asset-import/fixes-frame-checks-084.json').write_text(json.dumps(results,indent=2))
print('REPORTED_FIX_FRAMES_OK',len(results),'real game frames: centred loaded tips, continuous receiver visibility throughout firing, green placement outlines')
