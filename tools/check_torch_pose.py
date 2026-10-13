from pathlib import Path
code=Path(__file__).with_name('expansion_pose_bounds.py').read_text()
code=code.replace("['bow','crossbow','revolver','thompson','nailgun','stone_hatchet','stone_pickaxe','metal_hatchet','metal_pickaxe','salvaged_icepick','salvaged_axe','rock','rust_torch']", "['rust_torch']")
code=code.replace("['idle','ads']", "['idle','lit_idle','lit_fire','ignite','lit_deploy']")
code=code.replace("print(key,bounds['idle'][:2])", "print(key,bounds)")
code=code.replace("(R/'asset-import/expansion-pose-bounds.json').write_text(json.dumps(results,indent=2))", "")
exec(compile(code,__file__,'exec'))
