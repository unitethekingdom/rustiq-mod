from pathlib import Path
import json
r=Path('src')
def e(f,a,b):
 p=r/f;s=p.read_text(encoding='utf8');assert a in s,(f,a[:40]);p.write_text(s.replace(a,b),encoding='utf8')
def m(f):return Path('main/java/local/rustcraft')/f
def c(f):return Path('client/java/local/rustcraft/client')/f
e(m('raid/RaidKind.java'),'new double[]{115,19.5,11,9,9});','new double[]{115,19.5,11,9,9}),FURNACE("furnace",0,0,new double[5]),FURNACE_LARGE("furnace_large",0,0,new double[5]),LADDER("wood_ladder",0,0,new double[5]);')
e(m('raid/RaidKind.java'),'return worldLoot()&&!barrel()||','return Furnaces.oven(this)||worldLoot()&&!barrel()||')
e(m('raid/RaidKind.java'),'return this==CUPBOARD?24:','return this==FURNACE?6:this==FURNACE_LARGE?17:this==LADDER?0:this==CUPBOARD?24:')
e(m('raid/RaidKind.java'),'return barrel()?50:','return this==FURNACE?500:this==FURNACE_LARGE?1500:barrel()?50:')
e(m('raid/RaidEntity.java'),'public boolean opened()','private static final TrackedData<Boolean> LIT=DataTracker.registerData(RaidEntity.class,TrackedDataHandlerRegistry.BOOLEAN);\n    public boolean lit(){return dataTracker.get(LIT);}public void lit(boolean v){dataTracker.set(LIT,v);}\n    public boolean opened()')
e(m('raid/RaidEntity.java'),'builder.add(BUILDING','builder.add(LIT,false);builder.add(BUILDING')
e(m('raid/RaidEntity.java'),'case CUPBOARD->EntityDimensions','case FURNACE->EntityDimensions.fixed(1.04f,1.6f);case FURNACE_LARGE->EntityDimensions.fixed(4.33f,5.6f);case LADDER->EntityDimensions.fixed(.58f,3.213f);case CUPBOARD->EntityDimensions')
e(m('raid/RaidEntity.java'),'kind()!=RaidKind.BARRICADE;','kind()!=RaidKind.BARRICADE&&!Furnaces.oven(kind())&&kind()!=RaidKind.LADDER;')
e(m('raid/RaidEntity.java'),'super.tick();if(kind().worldLoot())','super.tick();if(Furnaces.oven(kind())){if(!getWorld().isClient)dataTracker.set(OWNER,Optional.ofNullable(owner));Furnaces.tick(this);return;}if(kind()==RaidKind.LADDER){if(!getWorld().isClient)dataTracker.set(OWNER,Optional.ofNullable(owner));RustDeployables.tickLadder(this);return;}if(kind().worldLoot())')
e(m('raid/RaidEntity.java'),'n.putLong("readyAt",readyAt);','n.putBoolean("lit",lit());n.putLong("readyAt",readyAt);')
e(m('raid/RaidEntity.java'),'readyAt=n.getLong("readyAt");','lit(n.getBoolean("lit"));readyAt=n.getLong("readyAt");')
e(m('raid/RaidEntity.java'),'case BOX_SMALL->"МАЛЕНЬКИЙ','case FURNACE->"ПЕЧЬ";case FURNACE_LARGE->"БОЛЬШАЯ ПЕЧЬ";case LADDER->"ДЕРЕВЯННАЯ ЛЕСТНИЦА";case BOX_SMALL->"МАЛЕНЬКИЙ')
e(m('raid/RaidEntity.java'),'return kind()==RaidKind.CUPBOARD?new Cupboard','return Furnaces.oven(kind())?new FurnaceScreenHandler(syncId,player,this,kind()==RaidKind.FURNACE_LARGE):kind()==RaidKind.CUPBOARD?new Cupboard')
e(m('raid/DeployablePlacement.java'),'case CUPBOARD->new Size','case FURNACE->new Size(.996,1.036,1.601);\n        case FURNACE_LARGE->new Size(4.322,4.326,5.6);\n        case LADDER->new Size(.575,.124,3.213);\n        case CUPBOARD->new Size')
e(m('raid/DeployablePlacement.java'),'var s=size(kind);var pose=','if(Furnaces.oven(kind))return NativeDeployableCollision.boxes(kind,at,yaw);var s=size(kind);var pose=')
e(m('raid/DeployablePlacement.java'),'return k==RaidKind.BOX_SMALL','return Furnaces.oven(k)||k==RaidKind.LADDER||k==RaidKind.BOX_SMALL')
e(m('raid/DeployablePlacement.java'),'if(kind==RaidKind.BARRICADE&&','if((kind==RaidKind.BARRICADE||kind==RaidKind.FURNACE_LARGE)&&')
e(m('raid/DeployablePickup.java'),'return k==RaidKind.BOX_SMALL','return Furnaces.oven(k)||k==RaidKind.LADDER||k==RaidKind.BOX_SMALL')
e(m('raid/DeployablePickup.java'),'!e.isEmpty()||e.opened()','!e.isEmpty()||e.opened()||e.lit()')
e(m('raid/DeployablePickup.java'),'case BOX_SMALL->Storage.SMALL;','case FURNACE,FURNACE_LARGE,LADDER->Furnaces.item(e.kind());case BOX_SMALL->Storage.SMALL;')
e(m('raid/DeployableSupport.java'),'return kind==RaidKind.SLEEPING_BAG','return Furnaces.oven(kind)||kind==RaidKind.SLEEPING_BAG')
e(m('raid/DeployableSupport.java'),'if(floor.kind.isWall())return;','''if(floor.kind.isWall()){
            for(var entity:world.getOtherEntities(null,new Box(floor.pose.x()-4,floor.pose.y()-1,floor.pose.z()-4,floor.pose.x()+4,floor.pose.y()+7,floor.pose.z()+4),e->e instanceof RaidEntity r&&r.kind()==RaidKind.LADDER&&floor.id.equals(r.building)))destroy((RaidEntity)entity);return;
        }''')
e(m('mixin/SurvivalCollisionMixin.java'),'r.kind()==RaidKind.BARRICADE','(r.kind()==RaidKind.BARRICADE||Furnaces.oven(r.kind())||r.kind()==RaidKind.LADDER)')
e(m('mixin/SurvivalCollisionMixin.java'),'Survival.collision((RaidEntity)e)','((RaidEntity)e).kind()==RaidKind.BARRICADE?Survival.collision((RaidEntity)e):DeployablePlacement.collision(((RaidEntity)e).kind(),e.getPos(),e.getYaw())')
e(m('Rustcraft.java'),'entries.add(PLAN);','for(var item:new Item[]{local.rustcraft.raid.Furnaces.SMALL,local.rustcraft.raid.Furnaces.LARGE,local.rustcraft.raid.Furnaces.LADDER})entries.add(item);entries.add(PLAN);')
e(m('raid/Raids.java'),'return stack.isOf(LAUNCHER)?','return Furnaces.kind(stack)!=null?Furnaces.kind(stack).id:stack.isOf(LAUNCHER)?')
e(c('DeploymentClient.java'),'Storage.item(c.player.getMainHandStack())||','Storage.item(c.player.getMainHandStack())||Furnaces.kind(c.player.getMainHandStack())!=null||')
e(c('DeploymentClient.java'),'if(c.player.getMainHandStack().isOf(Raids.CUPBOARD))RaidClient','if(Furnaces.kind(c.player.getMainHandStack())!=null){if(ClientPlayNetworking.canSend(DeployablePayload.ID))ClientPlayNetworking.send(new DeployablePayload(snapping(c)));}\n        else if(c.player.getMainHandStack().isOf(Raids.CUPBOARD))RaidClient')
e(c('AddonModels.java'),'private static JsonObject materials;','private static JsonObject materials,deployableMaterials;')
e(c('AddonModels.java'),'mounts.clear();materials=null;','mounts.clear();materials=null;deployableMaterials=null;')
e(c('AddonModels.java'),'mats=materials;','mats=materials;\n        if(k.equals("furnace")||k.equals("furnace_large")||k.equals("wood_ladder")){if(deployableMaterials==null)try(var r=rm.getResource(Rustcraft.id("rust/deployable-materials.json")).orElseThrow().getReader()){deployableMaterials=JsonParser.parseReader(r).getAsJsonObject();}mats=deployableMaterials;}')
e(c('RaidClient.java'),'Storage.SMALL,Storage.LARGE}','Storage.SMALL,Storage.LARGE,Furnaces.SMALL,Furnaces.LARGE,Furnaces.LADDER}')
e(c('RaidClient.java'),'if(stack.isOf(Raids.CUPBOARD)||Storage.item(stack))','if(stack.isOf(Raids.CUPBOARD)||Storage.item(stack)||Furnaces.kind(stack)!=null)')
e(c('RustUi.java'),'HandledScreens.register(Raids.CUPBOARD_SCREEN','HandledScreens.register(Furnaces.SMALL_SCREEN,RustFurnaceScreen::new);HandledScreens.register(Furnaces.LARGE_SCREEN,RustFurnaceScreen::new);HandledScreens.register(Raids.CUPBOARD_SCREEN')
e(c('RustUi.java'),'entity.kind()!=RaidKind.SLEEPING_BAG)actionHint','entity.kind()!=RaidKind.SLEEPING_BAG&&entity.kind()!=RaidKind.LADDER)actionHint')
e(m('raid/RustCrafting.java'),'need(RustResources.FUEL,10))\n    );','''need(RustResources.FUEL,10)),
        recipe("Печь","Конструкции",Furnaces.SMALL,1,need(Rustcraft.STONES,200),need(Rustcraft.WOOD,100),need(RustResources.FUEL,50)),
        recipe("Большая печь","Конструкции",Furnaces.LARGE,1,need(Rustcraft.STONES,500),need(Rustcraft.WOOD,600),need(RustResources.FUEL,75)),
        recipe("Деревянная лестница","Конструкции",Furnaces.LADDER,1,need(Rustcraft.WOOD,300),need(RustResources.ROPE,3))
    );''')
e(m('raid/RustCrafting.java'),'return switch(index){case 49','return switch(index){case 51,53->30;case 52->40;case 49')
# Native large furnace's buried foundation extends two metres beneath the placement plane.
p=r/'main/resources/assets/rustcraft/rust/addons/furnace_large.json';d=json.loads(p.read_text());
for part in d['parts']:
 for v in part['vertices']:v[1]-=1.99
p.write_text(json.dumps(d,separators=(',',':')),encoding='utf8')
