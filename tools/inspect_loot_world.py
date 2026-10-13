from pathlib import Path
exec(Path(__file__).with_name("export_addons.py").read_text().split("static={")[0])
for key in sorted(roots):
 if any(w in key for w in ["loot barrel", "loot crate", "wooden loot", "icepick", "pickaxe salvaged"]):print("ROOT",key,flush=True)
for o in env.objects:
 if o.type.name=="Material":
  m=o.read()
  if any(t in m.m_Name.lower() for t in ["loot", "barrel", "crate"]):print("MATERIAL",o.path_id,m.m_Name,flush=True)
for path in ["assets/prefabs/deployable/loot barrels/models/lootbarrel.fbx","assets/prefabs/deployable/loot crate a/w_loot_crate_a.fbx","assets/prefabs/deployable/loot crate b/w_loot crate b.fbx","assets/prefabs/deployable/loot crate b/elitecrate.fbx","assets/prefabs/deployable/wooden loot crates/wooden_crate_1.fbx"]:
 nodes,renderers,ids,world=tree(path)
 for n,r,mp,sk in renderers:print("PART",path,mp.read().m_Name,[(p.path_id,p.read().m_Name if p.path_id else None) for p in r.m_Materials],flush=True)
