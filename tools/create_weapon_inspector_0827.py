from pathlib import Path
p=Path(__file__).with_name('inspect_donor_prefabs_0827.py');s=p.read_text(encoding='utf8')
s=s.replace("go.m_Name not in names and not any(k in go.m_Name.lower() for k in ['/building core/','rocketlauncher.viewmodel','building_planner.viewmodel'])","not any(k in go.m_Name.lower() for k in ['/weapons/rocketlauncher/','/tools/planner/','/ammo/rocket/'])")
s=s.replace('donor-prefabs-0827.json','donor-weapon-prefabs-0827.json');p.with_name('inspect_donor_weapon_prefabs_0827.py').write_text(s,encoding='utf8')
