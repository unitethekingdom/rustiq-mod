package local.rustcraft.team;
import net.minecraft.nbt.*;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;
public final class TeamState extends PersistentState {
    public final TeamModel model=new TeamModel();
    public static final Type<TeamState> TYPE=new Type<>(TeamState::new,TeamState::read,null);
    public static TeamState get(MinecraftServer server){return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE,"rustiq_teams");}
    public static TeamState read(NbtCompound n,RegistryWrapper.WrapperLookup lookup){var s=new TeamState();for(var v:n.getList("teams",10)){var t=(NbtCompound)v;if(!t.containsUuid("id")||!t.containsUuid("leader")||s.model.teams.containsKey(t.getUuid("id")))continue;var team=new TeamModel.Team(t.getUuid("id"),t.getUuid("leader"));for(var item:t.getList("members",10)){var m=(NbtCompound)item;if(!m.containsUuid("id")||s.model.membership.containsKey(m.getUuid("id"))||team.members.size()>=TeamModel.MAX_MEMBERS)continue;var member=new TeamModel.Member(m.getUuid("id"),m.getString("name"));member.dimension=m.getString("dimension");member.x=m.getDouble("x");member.y=m.getDouble("y");member.z=m.getDouble("z");member.alive=m.getBoolean("alive");team.members.put(member.id,member);s.model.membership.put(member.id,team.id);}if(!team.members.isEmpty()){if(!team.members.containsKey(team.leader))team.leader=team.members.keySet().iterator().next();s.model.teams.put(team.id,team);}}
        for(var v:n.getList("invites",10)){var i=(NbtCompound)v;if(i.containsUuid("player")&&i.containsUuid("team")&&s.model.teams.containsKey(i.getUuid("team"))&&!s.model.membership.containsKey(i.getUuid("player")))s.model.invites.put(i.getUuid("player"),i.getUuid("team"));}return s;}
    @Override public NbtCompound writeNbt(NbtCompound n,RegistryWrapper.WrapperLookup lookup){var teams=new NbtList();for(var t:model.teams.values()){var v=new NbtCompound();v.putUuid("id",t.id);v.putUuid("leader",t.leader);var members=new NbtList();for(var m:t.members.values()){var a=new NbtCompound();a.putUuid("id",m.id);a.putString("name",m.name);a.putString("dimension",m.dimension);a.putDouble("x",m.x);a.putDouble("y",m.y);a.putDouble("z",m.z);a.putBoolean("alive",m.alive);members.add(a);}v.put("members",members);teams.add(v);}n.put("teams",teams);var invites=new NbtList();model.invites.forEach((player,team)->{var v=new NbtCompound();v.putUuid("player",player);v.putUuid("team",team);invites.add(v);});n.put("invites",invites);return n;}
}
