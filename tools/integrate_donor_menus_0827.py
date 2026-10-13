from pathlib import Path
R=Path(__file__).resolve().parents[1]
p=R/'src/client/java/local/rustcraft/client/RadialMenu.java';s=p.read_text(encoding='utf8');s=s.replace('private boolean committed;','private boolean committed;private final DonorWheel wheel=new DonorWheel();')
s=s.replace('radius=Math.min(105,height/2f-35);','radius=DonorWheel.radius(height);')
s=s.replace('if(piece==null)for(var kind:PieceKind.values())','if(piece==null)for(var kind:new PieceKind[]{PieceKind.FOUNDATION,PieceKind.TRIANGLE_FOUNDATION,PieceKind.FOUNDATION_STEPS,PieceKind.STAIRS_L,PieceKind.STAIRS_U,PieceKind.FLOOR,PieceKind.TRIANGLE_FLOOR,PieceKind.WALL,PieceKind.DOORWAY,PieceKind.WINDOW,PieceKind.WALL_FRAME,PieceKind.HALF_WALL,PieceKind.LOW_WALL,PieceKind.FLOOR_FRAME,PieceKind.TRIANGLE_FLOOR_FRAME,PieceKind.ROOF,PieceKind.TRIANGLE_ROOF})')
s=s.replace('radius*.48','radius*.1');start=s.index('    @Override public void render(');end=s.index('    static void arc(',start)
s=s[:start]+'''    @Override public void render(DrawContext ctx,int mouseX,int mouseY,float delta){
        hover(mouseX,mouseY);if(selected!=sounded){sounded=selected;if(selected>=0)RustUiAudio.play("hover");}
        wheel.render(ctx,width,height,mouseX,mouseY,entries.stream().map(e->new DonorWheel.Option(e.title,e.icon,e.detail,e.enabled)).toList(),selected,"ВЫБЕРИ ДЕТАЛЬ");
    }
'''+s[end:]
s=s.replace('commit(client.mouse.getX()/scale,client.mouse.getY()/scale);','close();').replace('commit(x,y);return true; }return super.mouseReleased','close();return true; }return super.mouseReleased').replace('if(!held&&button==0)','if(button==0)')
p.write_text(s,encoding='utf8')
# Context menus retain their server-owned action lists; only the shared native wheel and input semantics change.
for name in ['DoorMenu','AmmoMenu','CupboardMenu','SurvivalMenu','PickupMenu']:
 p=R/'src/client/java/local/rustcraft/client'/f'{name}.java'
 if not p.exists():continue
 s=p.read_text(encoding='utf8');s=s.replace('private boolean committed;','private boolean committed;private final DonorWheel wheel=new DonorWheel();')
 if 'DonorWheel wheel' not in s:
  pos=s.index('    @Override protected void init()');s=s[:pos]+'    private final DonorWheel wheel=new DonorWheel();\n'+s[pos:]
 import re
 s=re.sub(r'radius=Math.min\([^;]+;', 'radius=DonorWheel.radius(height);',s)
 s=s.replace('radius*.48','radius*.1').replace('radius*.44','radius*.1')
 start=s.index('    @Override public void render(');end=s.find('\n    private ',start)
 if end<0:continue
 old=s[start:end]
 detail='e.detail' if 'String detail' in s else '""'
 title='e.title' if 'String title' in s else 'e.name'
 source='entries' if 'entries=' in s or 'entries =' in s else 'options'
 if source!='entries':continue
 s=s[:start]+f'''    @Override public void render(DrawContext ctx,int mouseX,int mouseY,float delta){{
        hover(mouseX,mouseY);wheel.render(ctx,width,height,mouseX,mouseY,entries.stream().map(e->new DonorWheel.Option({title},e.icon,{detail},e.enabled)).toList(),selected,"ВЫБЕРИ ДЕЙСТВИЕ");
    }}
'''+s[end:]
 # Release cancels; LMB selects, as in the imported menu.
 s=re.sub(r'commit\(client.mouse.getX\(\)/[a-z]+,client.mouse.getY\(\)/[a-z]+\);','close();',s)
 s=s.replace('commit(x,y);return true;}return super.mouseReleased','close();return true;}return super.mouseReleased')
 p.write_text(s,encoding='utf8')
print('DONOR_RADIAL_MENUS_INTEGRATED')
