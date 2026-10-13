package local.rustcraft.team;
import java.util.*;
import local.rustcraft.combat.Combat;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.*;
import net.minecraft.world.RaycastContext;
import net.minecraft.util.hit.HitResult;
/** All membership/identity/visibility decisions are server owned; no shared lock authorization. */
public final class Teams {
    private static final Map<UUID,TeamStatus> sent=new HashMap<>();
    private static final Map<UUID,Long> actions=new HashMap<>();
    public static void register(){PayloadTypeRegistry.playC2S().register(TeamAction.ID,TeamAction.CODEC);PayloadTypeRegistry.playS2C().register(TeamStatus.ID,TeamStatus.CODEC);ServerPlayNetworking.registerGlobalReceiver(TeamAction.ID,(a,c)->c.server().execute(()->input(c.player(),a)));
        ServerPlayConnectionEvents.JOIN.register((h,sender,s)->{sent.remove(h.player.getUuid());update(h.player);sync(s);});
        ServerPlayConnectionEvents.DISCONNECT.register((h,s)->{update(h.player);sent.remove(h.player.getUuid());actions.remove(h.player.getUuid());s.execute(()->sync(s));});
        ServerTickEvents.END_SERVER_TICK.register(s->{if(s.getTicks()%10==0){for(var p:s.getPlayerManager().getPlayerList())update(p);sync(s);}});
        ServerLifecycleEvents.SERVER_STOPPED.register(s->{sent.clear();actions.clear();});
    }
    private static void update(ServerPlayerEntity p){var state=TeamState.get(p.getServer());var t=state.model.team(p.getUuid());if(t==null)return;var m=t.members.get(p.getUuid());String dimension=p.getWorld().getRegistryKey().getValue().toString();String name=p.getGameProfile().getName();if(!m.name.equals(name)||!m.dimension.equals(dimension)||m.x!=p.getX()||m.y!=p.getY()||m.z!=p.getZ()||m.alive!=p.isAlive()){m.name=name;m.dimension=dimension;m.x=p.getX();m.y=p.getY();m.z=p.getZ();m.alive=p.isAlive();state.markDirty();}}
    private static double quantize(double value){return Math.round(value*4)/4.0;}
    public static TeamStatus snapshot(MinecraftServer s,UUID player){var model=TeamState.get(s).model;var t=model.team(player);var members=new ArrayList<TeamStatus.Member>();if(t!=null)for(var m:t.members.values()){var live=s.getPlayerManager().getPlayer(m.id);var sleeping=local.rustcraft.survival.SurvivalState.get(s);var body=sleeping.entries.get(sleeping.sleepers.get(m.id));boolean alive=live!=null?live.isAlive():m.alive&&(body==null||!body.getBoolean("offlineKilled"));members.add(new TeamStatus.Member(m.id,m.name,live!=null,alive,live!=null&&Combat.down(live),m.dimension,quantize(m.x),quantize(m.y),quantize(m.z)));}var invite=model.teams.get(model.invites.get(player));return new TeamStatus(t==null?TeamModel.NONE:t.id,t==null?TeamModel.NONE:t.leader,List.copyOf(members),invite==null?TeamModel.NONE:invite.id,invite==null?"":invite.members.get(invite.leader).name);}
    public static void sync(MinecraftServer server){for(var p:server.getPlayerManager().getPlayerList()){var status=snapshot(server,p.getUuid());if(!status.equals(sent.get(p.getUuid()))&&ServerPlayNetworking.canSend(p,TeamStatus.ID)){ServerPlayNetworking.send(p,status);sent.put(p.getUuid(),status);}}}
    public static boolean canInvite(PlayerEntity p,PlayerEntity target){if(p==target||!p.isAlive()||p.isSpectator()||Combat.down(p)||!target.isAlive()||Combat.down(target)||target.isSpectator()||p.getWorld()!=target.getWorld()||p.squaredDistanceTo(target)>49)return false;
        var eye=p.getEyePos();var end=eye.add(p.getRotationVec(1).multiply(7));var ray=target.getBoundingBox().expand(.1).raycast(eye,end);if(ray.isEmpty())return false;var h=p.getWorld().raycast(new RaycastContext(eye,ray.get(),RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,p));if(h.getType()!=HitResult.Type.MISS&&eye.squaredDistanceTo(h.getPos())+.001<eye.squaredDistanceTo(ray.get()))return false;
        if(local.rustcraft.survival.Survival.occluded(p.getWorld(),eye,ray.get(),target))return false;
        // A nearer player is the intended target, rather than someone behind them.
        return p.getWorld().getOtherEntities(p,new Box(eye,end).expand(.2),e->e instanceof PlayerEntity&&e!=target&&!e.isSpectator()&&e.isAlive()).stream().noneMatch(e->e.getBoundingBox().raycast(eye,end).map(v->v.squaredDistanceTo(eye)<ray.get().squaredDistanceTo(eye)).orElse(false));
    }
    public static boolean input(ServerPlayerEntity p,TeamAction a){if(a.action()<0||a.action()>TeamAction.SYNC||p.isSpectator())return false;var s=p.getServer();long tick=s.getTicks();if(a.action()==TeamAction.SYNC){if(tick-actions.getOrDefault(p.getUuid(),-100L)<10)return false;actions.put(p.getUuid(),tick);sent.remove(p.getUuid());sync(s);return true;}if(tick-actions.getOrDefault(p.getUuid(),-100L)<2)return false;actions.put(p.getUuid(),tick);
        var state=TeamState.get(s);var model=state.model;boolean changed=false;
        switch(a.action()){
            case TeamAction.CREATE -> {if(p.isAlive()&&!Combat.down(p))changed=model.create(p.getUuid(),p.getGameProfile().getName())!=null;}
            case TeamAction.INVITE -> {var target=s.getPlayerManager().getPlayer(a.target());if(target!=null&&canInvite(p,target)){changed=model.invite(p.getUuid(),target.getUuid());if(changed)target.sendMessage(Text.literal(p.getGameProfile().getName()+" приглашает тебя в команду. Открой инвентарь."),true);}}
            case TeamAction.ACCEPT -> changed=model.accept(p.getUuid(),a.target(),p.getGameProfile().getName());
            case TeamAction.DECLINE -> changed=model.decline(p.getUuid(),a.target());
            case TeamAction.LEAVE -> changed=model.leave(p.getUuid());
            case TeamAction.KICK -> changed=model.kick(p.getUuid(),a.target());
            case TeamAction.PROMOTE -> changed=model.promote(p.getUuid(),a.target());
        }
        if(changed){state.markDirty();update(p);sync(s);}else p.sendMessage(Text.literal(a.action()==TeamAction.INVITE?"Нужно навести на игрока рядом. Приглашать может лидер; в команде максимум 8 игроков.":"Действие команды сейчас недоступно"),true);return changed;
    }
}
