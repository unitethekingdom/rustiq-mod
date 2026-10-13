from pathlib import Path
import json
R=Path(__file__).resolve().parents[1]
def edit(path,old,new):
 p=R/path;s=p.read_text(encoding='utf-8');
 if old not in s:
  assert new in s,(path,old[:80]);return
 p.write_text(s.replace(old,new),encoding='utf-8')
edit('src/main/java/local/rustcraft/raid/RaidKind.java','SLEEPER("sleeper",0,0,new double[5]);','SLEEPER("sleeper",0,0,new double[5]),\n    BARREL_FUEL("loot_barrel_fuel",0,0,new double[5]),BARREL_BLUE("loot_barrel_blue",0,0,new double[5]),BARREL_YELLOW("loot_barrel_yellow",0,0,new double[5]),CRATE_TOOLS("loot_tools",0,0,new double[5]),CRATE_WOOD("loot_wood",0,0,new double[5]),CRATE_MILITARY("loot_military",0,0,new double[5]),CRATE_ELITE("loot_elite",0,0,new double[5]);')
edit('src/main/java/local/rustcraft/raid/RaidKind.java','public boolean storage(){return','public boolean storage(){return worldLoot()&&!barrel()||')
edit('src/main/java/local/rustcraft/raid/RaidKind.java','return this==CUPBOARD?24:this==BOX_SMALL?18:48;','return this==CUPBOARD?24:this==BOX_SMALL||worldLoot()?18:48;')
edit('src/main/java/local/rustcraft/raid/RaidKind.java','return this==BOX_LARGE?300:','return barrel()?50:this==BOX_LARGE?300:')
edit('src/main/java/local/rustcraft/Rustcraft.java','local.rustcraft.survival.Survival.register();','local.rustcraft.survival.Survival.register();local.rustcraft.raid.LootWorld.register();')
edit('src/main/java/local/rustcraft/Rustcraft.java','return ctx.getPlayer() == null ? ActionResult.PASS : Construction.place(ctx.getWorld(),ctx.getPlayer(),new net.minecraft.util.hit.BlockHitResult(ctx.getHitPos(),ctx.getSide(),ctx.getBlockPos(),false));','return ActionResult.PASS;')
edit('src/main/java/local/rustcraft/Rustcraft.java','return ctx.getPlayer() == null ? ActionResult.PASS : Construction.hammer(ctx.getWorld(),ctx.getPlayer(),ctx.getBlockPos(),ctx.getHitPos());','return ActionResult.PASS;')
edit('src/main/java/local/rustcraft/Rustcraft.java','R: зарядить · Shift+R: боеприпас','R: зарядить · удерживай R: выбор боеприпаса')
edit('src/main/java/local/rustcraft/raid/RustResources.java','CHARCOAL=item("charcoal");','CHARCOAL=item("charcoal"),CRUDE_OIL=item("crude_oil");')
edit('src/main/java/local/rustcraft/raid/RustResources.java','FUEL,SULFUR,CHARCOAL);','FUEL,SULFUR,CHARCOAL,CRUDE_OIL);')
edit('src/main/java/local/rustcraft/raid/RaidEntity.java','return switch(kind()){','if(kind().worldLoot()){var b=LootWorld.bounds(kind(),Vec3d.ZERO,0);return EntityDimensions.fixed((float)Math.max(b.getLengthX(),b.getLengthZ()),(float)b.getLengthY());}return switch(kind()){')
edit('src/main/java/local/rustcraft/raid/RaidEntity.java','super.tick();if(!getWorld().isClient)','super.tick();if(kind().worldLoot()){LootWorld.tick(this);return;}if(!getWorld().isClient)')
edit('src/main/java/local/rustcraft/raid/RaidEntity.java','if(kind()==RaidKind.CUPBOARD)Cupboards.destroy(this);else Storage.dropBag(this);','if(kind().worldLoot())LootWorld.destroy(this);else if(kind()==RaidKind.CUPBOARD)Cupboards.destroy(this);else Storage.dropBag(this);')
edit('src/main/java/local/rustcraft/raid/RaidEntity.java','case CORPSE->"ТРУП";','case CORPSE->"ТРУП";case BARREL_FUEL->"ТОПЛИВНАЯ БОЧКА";case BARREL_BLUE,BARREL_YELLOW->"БОЧКА С КОМПОНЕНТАМИ";case CRATE_TOOLS->"ЯЩИК С ИНСТРУМЕНТАМИ";case CRATE_WOOD->"ДЕРЕВЯННЫЙ ЯЩИК";case CRATE_MILITARY->"МИЛИТАРИ ЯЩИК";case CRATE_ELITE->"ЭЛИТНЫЙ ВОЕННЫЙ ЯЩИК";')
edit('src/main/java/local/rustcraft/raid/StorageScreenHandler.java','e.kind()==RaidKind.SLEEPER','e.kind()==RaidKind.SLEEPER||e.kind().worldLoot()')
edit('src/main/java/local/rustcraft/mining/Mining.java','container.kind()==local.rustcraft.raid.RaidKind.SLEEPER?t.damage','container.kind()==local.rustcraft.raid.RaidKind.SLEEPER||container.kind().worldLoot()?t.damage')
edit('src/main/java/local/rustcraft/weapon/BulletEntity.java','type.damage*ammo.damage*5*.1','type.damage*ammo.damage*5*(container.kind().worldLoot()?1:.1)')
edit('src/main/java/local/rustcraft/weapon/BulletEntity.java','if(!(player instanceof ServerPlayerEntity p)||!p.isAlive()||age>80)return false;','if(age>80)return false;ServerPlayerEntity p=player instanceof ServerPlayerEntity sp?sp:null;')
edit('src/main/java/local/rustcraft/weapon/BulletEntity.java','RaycastContext.FluidHandling.NONE,p)','RaycastContext.FluidHandling.NONE,this)')
edit('src/main/java/local/rustcraft/weapon/BulletEntity.java','Weapons.hitFeedback(p,type,head);','if(p!=null)Weapons.hitFeedback(p,type,head);')
edit('src/main/java/local/rustcraft/Construction.java','if(player.getMainHandStack().isOf(Rustcraft.PLAN))place(world,player,hit);','if(player.getMainHandStack().isOf(Rustcraft.PLAN)&&local.rustcraft.weapon.HeldActionGate.ready(player))place(world,player,hit);')
edit('src/main/java/local/rustcraft/survival/Survival.java','p.getMainHandStack().isOf(Rustcraft.HAMMER)&&e.health()<100','p.getMainHandStack().isOf(Rustcraft.HAMMER)&&local.rustcraft.weapon.HeldActionGate.ready(p)&&e.health()<100')
edit('src/main/java/local/rustcraft/mining/Mining.java','if(now<s.next)return;s.next=now+8;','if(!local.rustcraft.weapon.HeldActionGate.ready(p)||now<s.next)return;s.next=now+8;')
edit('src/main/java/local/rustcraft/raid/Raids.java','List.of("survival.bag.deploy"','List.of("raid.deploy","loot.barrel.break","survival.bag.deploy"')
edit('src/client/java/local/rustcraft/mixin/RustWoundedPlayerLabelMixin.java','if(Combat.down(p)||','if(p.getPose()==net.minecraft.entity.EntityPose.SLEEPING||Combat.down(p)||')
edit('src/client/java/local/rustcraft/mixin/MinecraftInputMixin.java','var c=(MinecraftClient)(Object)this;\n        if(SurvivalClient.holding(c))','var c=(MinecraftClient)(Object)this;\n        if(RustInputGuard.blocked()){cir.setReturnValue(false);return;}\n        if(SurvivalClient.holding(c))')
edit('src/client/java/local/rustcraft/mixin/MinecraftInputMixin.java','var c=(MinecraftClient)(Object)this;\n        if(SurvivalClient.holding(c)){ci.cancel();}','var c=(MinecraftClient)(Object)this;\n        if(RustInputGuard.blocked()){ci.cancel();return;}\n        if(SurvivalClient.holding(c)){ci.cancel();}')
edit('src/client/java/local/rustcraft/mixin/RustScreenMixin.java','var c=(MinecraftClient)(Object)this;','var c=(MinecraftClient)(Object)this;\n        if(c.currentScreen!=null&&screen!=c.currentScreen)RustInputGuard.screenChanged();')
edit('src/client/java/local/rustcraft/client/WeaponClient.java','if(c.world==null||c.currentScreen!=null||','if(c.world==null||RustInputGuard.blocked()||')
edit('src/client/java/local/rustcraft/client/WeaponClient.java','boolean attack=t!=null&&c.currentScreen==null&&','boolean attack=t!=null&&!RustInputGuard.blocked()&&')
edit('src/client/java/local/rustcraft/client/WeaponClient.java','boolean use=c.currentScreen==null&&','boolean use=!RustInputGuard.blocked()&&')
edit('src/client/java/local/rustcraft/client/WeaponModels.java','}else{matrices.push();boolean high=', '}else if(mode==ModelTransformationMode.THIRD_PERSON_RIGHT_HAND||mode==ModelTransformationMode.THIRD_PERSON_LEFT_HAND){\n            if(stack.isOf(Rustcraft.PLAN)){matrices.push();matrices.translate(.5,.5,.5);matrices.scale(.4f,.4f,.4f);var m=model(type);draw(m,pose(m,stack,false,0),matrices,consumers,light,overlay,false);matrices.pop();return;}\n            matrices.push();matrices.translate(.5,.5,.5);matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_X.rotationDegrees(90));\n            if(type.equals("sar"))matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Y.rotationDegrees(-90));\n            if(type.equals("thompson")){matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Y.rotationDegrees(-90));matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Z.rotationDegrees(90));}\n            if(type.equals("crossbow")){matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Y.rotationDegrees(90));matrices.scale(.55f,.55f,.55f);}\n            if(type.equals("salvaged_axe")||type.equals("salvaged_icepick")||type.equals("rust_torch"))matrices.translate(0,-.14,0);\n            AddonModels.draw("held_"+type,matrices,consumers,light,overlay);matrices.pop();\n        }else{matrices.push();boolean high=')
p=R/'src/main/resources/rustcraft.mixins.json';d=json.loads(p.read_text());d['client'].append('RustThirdPersonPoseMixin');p.write_text(json.dumps(d,indent=2))
# Delete identical overlapping HIGH meshes from imported world models: LOD0 is the intended world asset.
p=R/'asset-import/loot-world-provenance.json';records=json.loads(p.read_text());import hashlib
for record in records:
 out=R/record['output']
 if out.suffix!='.json' or not out.stem.startswith('held_'):continue
 data=json.loads(out.read_text());parts=data['parts'];data['parts']=[part for part in parts if 'HIGH' not in part['name'] or not any('LOD0' in other['name'] for other in parts)]
 out.write_text(json.dumps(data,separators=(',',':')));record['sha256']=hashlib.sha256(out.read_bytes()).hexdigest()
p.write_text(json.dumps(records,indent=2))
print('PATCH_089_OK')
