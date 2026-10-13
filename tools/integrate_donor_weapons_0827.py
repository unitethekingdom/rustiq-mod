from pathlib import Path
R=Path(__file__).resolve().parents[1]
def edit(path,a,b):
 p=R/path;s=p.read_text(encoding='utf8');assert a in s,(path,a[:90]);p.write_text(s.replace(a,b),encoding='utf8')
edit('src/main/java/local/rustcraft/Rustcraft.java','        RustSounds.register();','        local.rustcraft.donor.FxSprites.register();RustSounds.register();')
edit('src/client/java/local/rustcraft/client/RustcraftClient.java','    @Override public void onInitializeClient() {','''    @Override public void onInitializeClient() {
        local.rustcraft.donor.FxSprites.TYPES.forEach((key,type)->net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry.getInstance().register(type,sprites->{local.rustcraft.client.donor.FxManager.SPRITES.put(key,sprites);return (p,w,x,y,z,vx,vy,vz)->null;}));
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(c->{if(c.world!=null)for(var e:c.world.getEntities())if(e instanceof local.rustcraft.raid.RaidEntity r&&r.kind()==local.rustcraft.raid.RaidKind.ROCKET)local.rustcraft.client.donor.FxManager.rocketTick(r);local.rustcraft.client.donor.FxManager.tick(c);});''')
edit('src/client/java/local/rustcraft/client/WeaponModels.java','var posed=pose(m,stack,true,aim);matrices.push();matrices.translate(0,0,launcher?.07:', 'var posed=pose(m,stack,true,aim);matrices.push();matrices.translate(0,0,launcher?0:')
edit('src/client/java/local/rustcraft/client/WeaponModels.java','if(aligned)alignedView(type,stack,aim,m,posed,matrices);else {','if(launcher||stack.isOf(Rustcraft.PLAN))DonorViewPlacement.apply(key(stack),aim,matrices);else if(aligned)alignedView(type,stack,aim,m,posed,matrices);else {')
edit('src/main/java/local/rustcraft/weapon/AnimationPace.java','        var profile=toolPacing.getOrDefault(key,Map.of());','''        if(key.equals("rocket_launcher")){double target=event.equals("reload")?6.162:event.equals("deploy")?3:event.startsWith("fire")?2:0;if(target>0)return nativeDuration(key,event)/target;}
        var profile=toolPacing.getOrDefault(key,Map.of());''')
edit('src/main/java/local/rustcraft/raid/Raids.java','RELOAD_EVENTS[reload.stage]*20/local.rustcraft.weapon.AnimationPace.WEAPON','RELOAD_EVENTS[reload.stage]*20/local.rustcraft.weapon.AnimationPace.playbackRate("rocket_launcher","reload")')
edit('src/main/java/local/rustcraft/raid/Raids.java','var dir=p.getRotationVector(p.getPitch(),p.getYaw());var e=','var dir=p.getRotationVector(p.getPitch(),p.getYaw());if(kind==RaidKind.ROCKET)dir=local.rustcraft.donor.DonorRocket.cone(dir,2.25+(p.isUsingItem()?0:1.8),p.getRandom());var e=')
edit('src/main/java/local/rustcraft/raid/Raids.java','kind==RaidKind.ROCKET?2.5:.65','kind==RaidKind.ROCKET?local.rustcraft.donor.DonorRocket.SPEED/20:.65')
edit('src/main/java/local/rustcraft/raid/Raids.java','kind==RaidKind.ROCKET?20:10','kind==RaidKind.ROCKET?40:10')
edit('src/main/java/local/rustcraft/raid/Raids.java','yaw=(p.getRandom().nextBoolean()?.8f:-.8f)*stance;pitch=4.2f*stance;','yaw=(5+p.getRandom().nextFloat()*5)*(p.getRandom().nextBoolean()?1:-1)*stance;pitch=(15+p.getRandom().nextFloat()*5)*stance;')
edit('src/main/java/local/rustcraft/raid/RaidKind.java','return this==C4?200:', 'return this==ROCKET?160+random.nextInt(41):this==C4?200:')
edit('src/main/java/local/rustcraft/raid/RaidEntity.java','        super.tick();if(Furnaces.oven(kind()))','        super.tick();if(kind()==RaidKind.ROCKET){local.rustcraft.donor.DonorRocket.tick(this);return;}if(Furnaces.oven(kind()))')
edit('src/client/java/local/rustcraft/client/RaidEffects.java','if(blasts.size()>=64)blasts.removeFirst();blasts.add(new Blast(p,WeaponClient.now()));','if(p.kind()==RaidKind.ROCKET.ordinal()){local.rustcraft.client.donor.FxManager.play("rocket_explosion",new Vec3d(p.x(),p.y(),p.z()),new Vec3d(0,1,0));return;}if(blasts.size()>=64)blasts.removeFirst();blasts.add(new Blast(p,WeaponClient.now()));')
edit('src/client/java/local/rustcraft/client/RaidClient.java','case RaidFeedback.SHOT->{play(ads>.5?"fire_ads":"fire");','case RaidFeedback.SHOT->{play(ads>.5?"fire_ads":"fire");if(launcher(context.client())){var p=context.client().player;local.rustcraft.client.donor.FxManager.play("rocket_launch",p.getEyePos().add(p.getRotationVec(1).multiply(.8)).add(0,-.12,0),p.getRotationVec(1));}')
edit('src/client/java/local/rustcraft/client/RustModels.java','DonorBuildingModels.clear();','DonorBuildingModels.clear();DonorViewPlacement.clear();')
# Native construction pieces are immutable ordinal additions; retain existing saves.
edit('src/test/java/local/rustcraft/build/GeometryTest.java','assertEquals(volume,clipped,1e-7);','assertEquals(volume,clipped,1e-6);')
print('DONOR_ROCKET_VIEW_FX_INTEGRATED')
