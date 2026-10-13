from pathlib import Path
R=Path(__file__).resolve().parents[1]
p=R/'src/main/java/local/rustcraft/mining/Mining.java';s=p.read_text(encoding='utf-8');s=s.replace('        ExpansionQA.register();', '        ServerLifecycleEvents.SERVER_STARTED.register(server->{for(var w:server.getWorlds())TorchLights.get(w).cleanup(w);});\n        ExpansionQA.register();')
s=s.replace('if(pos!=null&&w.getBlockState(pos).isOf(Blocks.LIGHT)&&!map.containsValue(pos))w.setBlockState(pos,Blocks.AIR.getDefaultState(),Block.NOTIFY_ALL);', 'if(pos!=null&&!map.containsValue(pos)){if(w.getBlockState(pos).isOf(Blocks.LIGHT)&&w.getBlockState(pos).get(LightBlock.LEVEL_15)==14)w.setBlockState(pos,Blocks.AIR.getDefaultState(),Block.NOTIFY_ALL);TorchLights.get(w).remove(pos);}')
s=s.replace('private static void updateTorch(', 'static void updateTorch(')
s=s.replace('map.put(p.getUuid(),pos);w.setBlockState', 'map.put(p.getUuid(),pos);TorchLights.get(w).add(pos);w.setBlockState')
p.write_text(s,encoding='utf-8')
p=R/'src/main/java/local/rustcraft/mining/ExpansionQA.java';s=p.read_text(encoding='utf-8')
s=s.replace('private static boolean started;', 'private static boolean started;private static boolean post;private static int postTick;')
s=s.replace('private static void step(){var w=player.getServerWorld();var t=TYPES[weaponIndex];', 'private static void step(){if(post){post();return;}var w=player.getServerWorld();var t=TYPES[weaponIndex];')
s=s.replace('miningTests();cow.discard();player.changeGameMode(GameMode.CREATIVE);', 'miningTests();beginPost();return;} }\n    }\n    private static void finish(){var w=player.getServerWorld();cow.discard();player.changeGameMode(GameMode.CREATIVE);')
s=s.replace('LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_EXPANSION_SERVER_QA_OK");}}', 'LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_EXPANSION_SERVER_QA_OK");')
needle='    private static void miningTests()'
post='''    private static void beginPost(){
        var w=player.getServerWorld();player.getInventory().clear();player.teleport(w,200.5,0,200.5,Set.of(),0,0);
        var arrows=w.getOtherEntities(null,new Box(199,0,198,203,4,205),e->e instanceof RustProjectileEntity p&&p.stuck()&&p.ammo()==AmmoType.WOODEN_ARROW);
        check(!arrows.isEmpty(),"stuck arrow recovery target");var arrow=(RustProjectileEntity)arrows.getFirst();arrow.interact(player,net.minecraft.util.Hand.MAIN_HAND);int count=player.getInventory().count(AmmoType.WOODEN_ARROW.item());check(count==1,"arrow recovered once");arrow.interact(player,net.minecraft.util.Hand.MAIN_HAND);check(player.getInventory().count(AmmoType.WOODEN_ARROW.item())==count,"removed arrow cannot duplicate ammo");
        player.getInventory().clear();player.teleport(w,200.5,0,201.4,Set.of(),180,7);cow.setPosition(200.5,0,200);cow.setVelocity(Vec3d.ZERO);cow.setHealth(500);
        for(var tool:ToolType.values()){var stack=new ItemStack(Mining.tool(tool));player.getInventory().setStack(0,stack);float old=cow.getHealth();Mining.strike(player,tool,0);check(cow.getHealth()<old&&stack.getDamage()>0,"melee and condition "+tool);}
        var torch=new ItemStack(Mining.tool(ToolType.TORCH));player.getInventory().setStack(0,torch);Mining.input(player,MiningPayload.TOGGLE_TORCH);Mining.updateTorch(player);var light=BlockPos.ofFloored(player.getEyePos());check(Mining.lit(torch)&&w.getBlockState(light).isOf(Blocks.LIGHT),"torch native item creates light");
        player.getInventory().setStack(0,ItemStack.EMPTY);Mining.updateTorch(player);check(w.getBlockState(light).isAir(),"unequip clears torch light");
        w.setBlockState(light,Blocks.LIGHT.getDefaultState().with(net.minecraft.block.LightBlock.LEVEL_15,14));TorchLights.get(w).add(light);TorchLights.get(w).cleanup(w);check(w.getBlockState(light).isAir(),"interrupted-session torch cleanup");
        player.getInventory().clear();player.teleport(w,200.5,0,208,Set.of(),180,7);var gun=new ItemStack(Weapons.REVOLVER);player.getInventory().setStack(0,gun);player.getInventory().setStack(1,new ItemStack(AmmoType.PISTOL.item(),2));player.getInventory().setStack(2,new ItemStack(AmmoType.PISTOL_HV.item(),4));Weapons.rounds(gun,3);Weapons.cycleAmmo(player);check(Weapons.rounds(gun)==0&&AmmoType.selected(gun)==AmmoType.PISTOL_HV&&AmmoType.PISTOL.count(player)==5,"ammo change unloads and refunds exact old type");Weapons.reload(player);post=true;postTick=0;
    }
    private static void post(){postTick++;if(postTick==81){check(Weapons.rounds(player.getMainHandStack())==4&&AmmoType.PISTOL_HV.count(player)==0,"HV reload consumes only HV rounds");player.getInventory().setStack(3,new ItemStack(AmmoType.PISTOL_FIRE.item(),2));Weapons.cycleAmmo(player);check(AmmoType.selected(player.getMainHandStack())==AmmoType.PISTOL_FIRE&&AmmoType.PISTOL_HV.count(player)==4,"HV to incendiary refunds magazine");Weapons.reload(player);}
        if(postTick==162){player.teleport(player.getServerWorld(),200.5,0,208,Set.of(),180,7);cow.setPosition(200.5,0,200);cow.setVelocity(Vec3d.ZERO);Weapons.fire(player,true);}
        if(postTick==167){check(cow.isOnFire(),"incendiary bullet ignites mob");LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_EXPANSION_EXTRA_QA_OK: all tool melee/condition, unique arrow recovery, exact ammo conversion/reloads, incendiary mob hit, torch light cleanup");finish();}
    }
'''
assert needle in s;s=s.replace(needle,post+needle);p.write_text(s,encoding='utf-8')
print('EXPANSION_EXTRA_CHECKS_READY')
