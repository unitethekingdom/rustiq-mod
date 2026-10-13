package local.rustcraft.server;
import java.util.*;
import local.rustcraft.*;
import local.rustcraft.team.*;
import local.rustcraft.raid.*;
import local.rustcraft.weapon.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;
public final class MultiplayerServerQA {
    private static int stage,age;private static RaidEntity box;private static final Set<UUID> acknowledgements=new HashSet<>();private static boolean slept;
    private static void check(boolean b,String why){if(!b)throw new IllegalStateException("Rustiq network QA: "+why);}
    private static ServerPlayerEntity player(MinecraftServer s,String role){return s.getPlayerManager().getPlayer("RustiqQA_"+role);}
    private static UUID id(String role){return UUID.nameUUIDFromBytes(("OfflinePlayer:RustiqQA_"+role).getBytes(java.nio.charset.StandardCharsets.UTF_8));}
    public static void register(){if(!Boolean.getBoolean("rustiq.multiplayerQA"))return;PayloadTypeRegistry.playS2C().register(MultiplayerStep.ID,MultiplayerStep.CODEC);PayloadTypeRegistry.playC2S().register(MultiplayerStep.ID,MultiplayerStep.CODEC);ServerPlayNetworking.registerGlobalReceiver(MultiplayerStep.ID,(a,c)->c.server().execute(()->{if(a.acknowledgement()&&a.stage()==stage&&c.player().getGameProfile().getName().matches("RustiqQA_[AB]"))acknowledgements.add(c.player().getUuid());}));
        ServerLifecycleEvents.SERVER_STARTED.register(s->{if(Boolean.getBoolean("rustiq.qaRestore")){var model=TeamState.get(s).model;check(model.same(id("A"),id("B")),"real saved team restored from disk");check(model.team(id("A")).leader.equals(id("A")),"restored leader");org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTIQ_TEAMS_0829_RESTART_QA_OK");s.stop(false);}});
        ServerPlayConnectionEvents.JOIN.register((h,sender,s)->{if(stage>0&&h.player.getGameProfile().getName().matches("RustiqQA_[AB]"))ServerPlayNetworking.send(h.player,new MultiplayerStep(stage,false));});
        ServerTickEvents.END_SERVER_TICK.register(s->{if(Boolean.getBoolean("rustiq.qaRestore"))return;try{tick(s);}catch(Throwable error){org.slf4j.LoggerFactory.getLogger("Rustcraft").error("Rustiq network QA: failure",error);s.stop(false);}});
    }
    private static void next(MinecraftServer s,int value){stage=value;age=0;acknowledgements.clear();for(var p:s.getPlayerManager().getPlayerList())if(p.getGameProfile().getName().matches("RustiqQA_[AB]"))ServerPlayNetworking.send(p,new MultiplayerStep(stage,false));org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTIQ_NETWORK_STAGE {}",stage);}
    private static void tick(MinecraftServer s){var a=player(s,"A");var b=player(s,"B");var model=TeamState.get(s).model;if(stage==0){if(a==null||b==null)return;var w=s.getOverworld();for(var at:BlockPos.iterate(new BlockPos(55,0,55),new BlockPos(75,0,75)))w.setBlockState(at,Blocks.STONE.getDefaultState());for(var at:BlockPos.iterate(new BlockPos(55,1,55),new BlockPos(75,6,75)))w.setBlockState(at,Blocks.AIR.getDefaultState());for(var p:List.of(a,b)){model.leave(p.getUuid());p.changeGameMode(GameMode.SURVIVAL);p.getInventory().clear();p.setHealth(20);}a.teleport(w,64,1,66,Set.of(),180,0);b.teleport(w,64,1,63,Set.of(),0,0);next(s,1);return;}if(++age>600)throw new IllegalStateException("stage timed out "+stage+" a="+(a!=null)+" b="+(b!=null));
        if(stage==1&&model.team(id("A"))!=null)next(s,2);
        else if(stage==2&&model.invites.containsKey(id("B")))next(s,3);
        else if(stage==3&&model.same(id("A"),id("B")))next(s,4);
        else if(stage==4&&acknowledgements.size()==2){check(a!=null&&b!=null,"separate clients remain connected");box=new RaidEntity(Raids.ENTITY,s.getOverworld());box.kind(RaidKind.BOX_SMALL);box.setPosition(64,1,64.5);box.health(150);box.setStack(0,new ItemStack(Rustcraft.WOOD,100));s.getOverworld().spawnEntity(box);for(var p:List.of(a,b))p.openHandledScreen(box);next(s,5);}
        else if(stage==5&&age>80){check(a!=null&&b!=null,"shared looting clients");int total=a.getInventory().count(Rustcraft.WOOD)+b.getInventory().count(Rustcraft.WOOD);check(total==100&&box.isEmpty(),"simultaneous RMB cannot duplicate a stack, got "+total);check(acknowledgements.size()==2,"both clients saw shared container update");a.closeHandledScreen();b.closeHandledScreen();a.teleport(s.getOverworld(),66,1,70,Set.of(),180,0);b.teleport(s.getOverworld(),66,1,66,Set.of(),0,0);var gun=new ItemStack(Weapons.AK);Weapons.rounds(gun,30);a.getInventory().setStack(0,gun);a.getInventory().selectedSlot=0;a.currentScreenHandler.sendContentUpdates();next(s,6);}
        else if(stage==6&&b!=null&&b.getHealth()<20){check(a!=null&&Weapons.rounds(a.getMainHandStack())==29,"one real network shot consumes one round");check(model.same(a.getUuid(),b.getUuid()),"friendly fire retains team");next(s,7);}
        else if(stage==7){if(b==null){var state=local.rustcraft.survival.SurvivalState.get(s);check(state.sleepers.containsKey(id("B")),"disconnected client becomes lootable sleeper");check(model.same(id("A"),id("B")),"disconnect keeps team");slept=true;}else if(slept){check(!local.rustcraft.survival.SurvivalState.get(s).sleepers.containsKey(id("B")),"reconnect wakes original sleeper once");next(s,8);}}
        else if(stage==8&&acknowledgements.size()==2){check(model.same(id("A"),id("B")),"client reconnect preserves team");TeamState.get(s).markDirty();org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTIQ_TEAMS_0829_MULTIPLAYER_QA_OK: two real clients, menu connect, team invitation/accept, HUD/map, concurrent loot, friendly shot and sleeper reconnect");next(s,9);}
        else if(stage==9&&age>40)s.stop(false);
    }
}
