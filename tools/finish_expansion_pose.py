from pathlib import Path
R=Path(__file__).resolve().parents[1]
p=R/'src/client/java/local/rustcraft/client/WeaponModels.java';s=p.read_text(encoding='utf-8')
s=s.replace('else if(type==WeaponType.BOW)matrices.translate(.05,-.08,-.08);','else if(type==WeaponType.BOW)matrices.translate(.02,.06,-.34);else if(type==WeaponType.CROSSBOW)matrices.translate(.08*(1-aim)-sightX*aim,-1.49*(1-aim)-sightY*aim,-.24+.09*aim);')
s=s.replace('draw(m,pose(m,true,aim),matrices,consumers,light,OverlayTexture.DEFAULT_UV,true);matrices.pop();','''var posed=pose(m,true,aim);draw(m,posed,matrices,consumers,light,OverlayTexture.DEFAULT_UV,true);
        if(type==WeaponType.BOW&&WeaponClient.drawing){int bone=-1;for(int i=0;i<m.nodes.size();i++)if(m.nodes.get(i).name.equals("bow_arrow"))bone=i;if(bone>=0){matrices.push();matrices.multiplyPositionMatrix(posed[bone]);matrices.scale(.65f,.65f,.65f);AddonModels.draw("projectile_"+AmmoType.selected(stack).id,matrices,consumers,light,OverlayTexture.DEFAULT_UV);matrices.pop();}}
        matrices.pop();''')
s=s.replace('        for(var part:m.parts){if(!arms', '''        Vector3f flame=null;boolean torch=arms&&m.nodes.getFirst().name.equals("v_torch")&&MinecraftClient.getInstance().player!=null&&local.rustcraft.mining.Mining.lit(MinecraftClient.getInstance().player.getMainHandStack());
        for(var part:m.parts){if(!arms''')
s=s.replace('                normal.normalize();posed[v*6]', '                if(torch&&!part.name.startsWith("rust_arms")&&(flame==null||sum.y>flame.y))flame=new Vector3f(sum);normal.normalize();posed[v*6]')
needle='''        }
    }
    public static void item'''
assert needle in s
s=s.replace(needle,'''        }
        if(flame!=null){int frame=(int)(WeaponClient.now()*24)%72;float u=(frame%12)/12f,v=(frame/12)/6f;float w=.10f,h=.38f;var consumer=consumers.getBuffer(RenderLayer.getEyes(Rustcraft.id("textures/fx/flame_torch.png")));for(float[] c:new float[][]{{-w,0,u,v+1f/6},{w,0,u+1f/12,v+1f/6},{w,h,u+1f/12,v},{-w,h,u,v}})consumer.vertex(entry,flame.x+c[0],flame.y+c[1]-.025f,flame.z-.02f).color(1f,1f,1f,1f).texture(c[2],c[3]).overlay(overlay).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry,0,0,-1);}
    }
    public static void item''')
p.write_text(s,encoding='utf-8')
p=R/'tools/export_expansion_audio.py';s=p.read_text();s=s.replace("tex.image.convert('RGBA').save(p);print('TORCH_TEXTURE'", "img=tex.image.convert('RGBA');img.putalpha(255);img.save(p);print('TORCH_TEXTURE'");p.write_text(s)
p=R/'src/client/java/local/rustcraft/client/ExpansionRenderers.java';s=p.read_text().replace('float pulse=.21f+', 'float pulse=.7f+');p.write_text(s,encoding='utf-8')
p=R/'src/main/java/local/rustcraft/weapon/Weapons.java';s=p.read_text();s=s.replace('new String[]{"fire","reload","deploy","draw","dry","cancel"}', 't==WeaponType.BOW?new String[]{"fire","reload","deploy","draw","dry","cancel"}:new String[]{"fire","reload","deploy","dry"}');p.write_text(s,encoding='utf-8')
p=R/'src/main/java/local/rustcraft/mining/Mining.java';s=p.read_text();s=s.replace('new String[]{"attack","hit","deploy","ignite","extinguish","lit_attack","burn"}', 't==ToolType.TORCH?new String[]{"attack","hit","deploy","ignite","extinguish","lit_attack","burn"}:new String[]{"attack","hit","deploy"}');p.write_text(s,encoding='utf-8')
print('EXPANSION_POSE_FINISHED')
