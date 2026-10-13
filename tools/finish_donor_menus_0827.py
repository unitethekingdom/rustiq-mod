from pathlib import Path
import re
R=Path(__file__).resolve().parents[1]/'src/client/java/local/rustcraft/client'
def replace_render(s,body,end):
 start=s.index('    @Override public void render(');stop=s.index(end,start);return s[:start]+body+s[stop:]
p=R/'AmmoMenu.java';s=p.read_text(encoding='utf8');s=s.replace('private int selected=-1;','private int selected=-1;private final DonorWheel wheel=new DonorWheel();')
s=replace_render(s,'''    @Override public void render(DrawContext ctx,int mx,int my,float delta){
        double dx=mx-width/2d,dy=my-(height/2d-5);float r=DonorWheel.radius(height);selected=Math.hypot(dx,dy)>r*.1?Math.floorMod((int)Math.floor((Math.atan2(dy,dx)+Math.PI/2+Math.PI/choices.size())/(Math.PI*2)*choices.size()),choices.size()):-1;
        wheel.render(ctx,width,height,mx,my,choices.stream().map(a->new DonorWheel.Option(a.label,"item:"+a.id,"Выбрать боеприпас",true)).toList(),selected,"БОЕПРИПАСЫ");
    }
    @Override public boolean mouseClicked(double x,double y,int button){if(button==0){choose(selected);return true;}return super.mouseClicked(x,y,button);}
''','    public void choose(')
s=s.replace('if(!held.getAsBoolean())choose(selected);','if(!held.getAsBoolean())close();');p.write_text(s,encoding='utf8')
p=R/'CupboardMenu.java';s=p.read_text(encoding='utf8').replace('private boolean committed;','private boolean committed;private final DonorWheel wheel=new DonorWheel();').replace('radius=Math.min(105,height/2f-35);','radius=DonorWheel.radius(height);').replace('radius*.48','radius*.1')
s=replace_render(s,'''    @Override public void render(DrawContext ctx,int x,int y,float delta){
        hover(x,y);var opts=new java.util.ArrayList<DonorWheel.Option>();for(int i=0;i<3;i++)opts.add(new DonorWheel.Option(titles[i],icons[i],"",i!=2||cupboard.authorized.contains(client.player.getUuid())));wheel.render(ctx,width,height,x,y,opts,selected,"ВЫБЕРИ ДЕЙСТВИЕ");
    }
''','    private static void icon(')
s=re.sub(r'commit\(client.mouse.getX\(\)/s,client.mouse.getY\(\)/s\);','close();',s);p.write_text(s,encoding='utf8')
p=R/'PickupMenu.java';s=p.read_text(encoding='utf8').replace('private boolean committed;','private boolean committed;private final DonorWheel wheel=new DonorWheel();');s=re.sub(r'radius=Math.min\([^;]+;', 'radius=DonorWheel.radius(height);',s).replace('radius*.48','radius*.1')
s=replace_render(s,'''    @Override public void render(DrawContext ctx,int x,int y,float delta){
        hover(x,y);var options=new java.util.ArrayList<DonorWheel.Option>();options.add(new DonorWheel.Option(entity.kind()==RaidKind.SLEEPING_BAG?"Переименовать":"Открыть","crate","",true));if(secondary)options.add(new DonorWheel.Option("Отказаться от мешка","close","",true));wheel.render(ctx,width,height,x,y,options,selected,"ВЫБЕРИ ДЕЙСТВИЕ");
    }
''','    private static void icon(')
s=re.sub(r'commit\(client.mouse.getX\(\)/s,client.mouse.getY\(\)/s\);','close();',s);p.write_text(s,encoding='utf8')
print('DONOR_CONTEXT_MENUS_FINISHED')
