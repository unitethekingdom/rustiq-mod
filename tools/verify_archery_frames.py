"""Measure the visible shaft in real QA frames, independently of pose code."""
from pathlib import Path
import json
import numpy as np
from PIL import Image
ROOT=Path(__file__).resolve().parents[1]
shots=ROOT/'run-qa/screenshots'
results=[]
for key in ['bow','crossbow']:
 names=[f'view-{key}-aim.png']+[f'view-{key}-wide-{ammo}.png' for ammo in ['wooden_arrow','bone_arrow','fire_arrow','hv_arrow']]
 for name in names:
  a=np.array(Image.open(shots/name).convert('RGB')).astype(float);h,w=a.shape[:2];x=w//2;y=h//2
  # At the aim point the arrow must be visible against the clear QA sky.
  head=a[y-2:y+8,x-2:x+3];head_visible=float((head.mean(axis=2)<140).mean())
  assert head_visible>.25,(name,'no visible arrow at screen centre',head_visible)
  result={'frame':name,'arrowVisibleAtCentre':head_visible}
  if key=='bow':
   # A continuous wood shaft must occupy the centre below the tip. Skin, sky
   # and the bow's off-centre limb cannot satisfy this material/position check.
   column=a[y+14:h-105,x-2:x+3]
   wood=(column[:,:,0]>column[:,:,1]*1.15)&(column[:,:,1]>column[:,:,2]*1.1)&(column.mean(axis=2)<140)
   visible=float(wood.mean());assert visible>.85,(name,'shaft obscured or off centre',visible)
   result['visibleShaftFraction']=visible
  results.append(result)
(ROOT/'asset-import/archery-frame-checks.json').write_text(json.dumps({'version':'0.8.4','frames':results},indent=2),encoding='utf-8')
print('ARCHERY_FRAMES_OK',len(results),'real game frames; bow shaft is unobstructed and each loaded tip is at the aim point')
