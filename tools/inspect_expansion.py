"""Discover native rigs and clip names for the requested Rust expansion."""
import json
from pathlib import Path
exec(Path(__file__).with_name('export_addons.py').read_text().split('static={')[0])
terms=['/bow/','/bow_hunting/','hunting bow','/crossbow/','/revolver/','/thompson/','/nailgun/','/hatchet/','/stone hatchet/','/stone pickaxe/','/pickaxe/','/salvaged_icepick/','/salvaged_axe/','/rock/','/torch/','/nature/ores/']
report=[]
for path,o in env.container.items():
 if not path.endswith('.fbx') or not any(t in path for t in terms) or '/player/animations/' in path or '/skinviewer/' in path:continue
 if o.type.name=='AnimationClip':
  d=o.read_typetree(); report.append({'path':path,'id':o.path_id,'clip':d['m_Name'],'duration':d['m_MuscleClip']['m_StopTime']-d['m_MuscleClip']['m_StartTime'],'events':d.get('m_Events',[])})
 elif o.type.name=='GameObject' and ('/model/v_' in path or '/models/ore_node_stage_' in path) and not any(s in path for s in ['@','_col','_gibs','_anims','_noarms','_rig']):
  ns,rs,ids,ws=tree(path); report.append({'path':path,'nodes':len(ns),'renderers':[{'node':ns[i]['path'],'mesh':mp.read().m_Name,'skin':sk,'materials':[{'id':p.path_id,'name':p.read().m_Name} for p in r.m_Materials if p.path_id]} for i,r,mp,sk in rs]})
out=ROOT/'asset-import/expansion-native-discovery.json';out.write_text(json.dumps(report,indent=2))
for r in report:
 if 'clip' in r:print('CLIP',r['path'],r['clip'],round(r['duration'],3),'events',len(r['events']),flush=True)
 else:print('RIG',r['path'],r['nodes'],r['renderers'],flush=True)
print('EXPANSION_DISCOVERY_OK',len(report),flush=True)
