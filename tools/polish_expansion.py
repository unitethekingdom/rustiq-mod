from pathlib import Path
R=Path(__file__).resolve().parents[1]
p=R/'src/client/java/local/rustcraft/client/WeaponModels.java';s=p.read_text(encoding='utf-8')
s=s.replace('matrices.multiplyPositionMatrix(posed[bone]);matrices.scale(.65f,.65f,.65f);', 'var socket=posed[bone].getTranslation(new Vector3f());matrices.translate(socket.x,socket.y,socket.z+.2);matrices.scale(.65f,.65f,.65f);')
s=s.replace('local.rustcraft.mining.ToolType.SALVAGED_ICEPICK?-1.5:-.02,-.16', 'local.rustcraft.mining.ToolType.SALVAGED_ICEPICK?-1.5:local.rustcraft.mining.Mining.lit(stack)?-.22:-.02,-.16')
s=s.replace('matrices.translate(.25,Weapons.type(stack)==null&&!stack.isOf(local.rustcraft.raid.Raids.LAUNCHER)?.35:-.85,.2);', 'boolean high=stack.isOf(local.rustcraft.raid.Raids.LAUNCHER)||Weapons.type(stack)==WeaponType.AK||Weapons.type(stack)==WeaponType.SAR||Weapons.type(stack)==WeaponType.THOMPSON||Weapons.type(stack)==WeaponType.CROSSBOW||local.rustcraft.mining.Mining.type(stack)==local.rustcraft.mining.ToolType.SALVAGED_ICEPICK;matrices.translate(.25,high?-.85:.35,.2);')
p.write_text(s,encoding='utf-8')
p=R/'src/client/java/local/rustcraft/client/RustcraftClient.java';s=p.read_text(encoding='utf-8');s=s.replace('public static int rotation;', 'public static int rotation;private static boolean tutorialDisabled;');s=s.replace('if(client.player==null)return;\n            while(inspect', 'if(client.player==null)return;\n            if(!tutorialDisabled){client.getTutorialManager().setStep(net.minecraft.client.tutorial.TutorialStep.NONE);tutorialDisabled=true;}\n            while(inspect');p.write_text(s,encoding='utf-8')
p=R/'src/client/java/local/rustcraft/client/ExpansionClientQA.java';s=p.read_text(encoding='utf-8');s=s.replace('p.getInventory().markDirty();});c.options', 'p.getInventory().markDirty();p.currentScreenHandler.sendContentUpdates();});c.player.getInventory().clear();c.options');p.write_text(s,encoding='utf-8')
print('EXPANSION_POLISHED')
