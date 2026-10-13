package local.rustcraft.team;

import java.util.*;

/** Ordered Rust PlayerTeam membership; a disconnected/dead player keeps their place. */
public final class TeamModel {
    public static final int MAX_MEMBERS=8;
    public static final UUID NONE=new UUID(0,0);
    public static final class Member {
        public final UUID id;public String name;public String dimension="minecraft:overworld";
        public double x,y,z;public boolean alive=true;
        public Member(UUID id,String name){this.id=id;this.name=name;}
    }
    public static final class Team {
        public final UUID id;public UUID leader;public final LinkedHashMap<UUID,Member> members=new LinkedHashMap<>();
        public Team(UUID id,UUID leader){this.id=id;this.leader=leader;}
    }
    public final Map<UUID,Team> teams=new LinkedHashMap<>();
    public final Map<UUID,UUID> membership=new HashMap<>(),invites=new LinkedHashMap<>();
    public Team team(UUID player){return teams.get(membership.get(player));}
    public Team create(UUID player,String name){if(team(player)!=null)return null;var t=new Team(UUID.randomUUID(),player);teams.put(t.id,t);add(t,player,name);return t;}
    private void add(Team t,UUID player,String name){t.members.put(player,new Member(player,name));membership.put(player,t.id);invites.remove(player);}
    public boolean invite(UUID leader,UUID player){var t=team(leader);if(t==null||!t.leader.equals(leader)||t.members.size()>=MAX_MEMBERS||leader.equals(player)||team(player)!=null)return false;if(t.id.equals(invites.get(player)))return false;var pending=invites.entrySet().stream().filter(e->e.getValue().equals(t.id)).map(Map.Entry::getKey).toList();if(pending.size()>=9)invites.remove(pending.getFirst());invites.put(player,t.id);return true;}
    public boolean accept(UUID player,UUID team,String name){var t=teams.get(team);if(t==null||!team.equals(invites.get(player))||team(player)!=null||t.members.size()>=MAX_MEMBERS)return false;add(t,player,name);return true;}
    public boolean decline(UUID player,UUID team){return invites.remove(player,team);}
    public boolean leave(UUID player){var t=team(player);if(t==null)return false;t.members.remove(player);membership.remove(player);if(t.members.isEmpty()){teams.remove(t.id);invites.values().removeIf(t.id::equals);}else if(t.leader.equals(player))t.leader=t.members.keySet().iterator().next();return true;}
    public boolean kick(UUID leader,UUID player){var t=team(leader);return t!=null&&t.leader.equals(leader)&&!leader.equals(player)&&t.members.containsKey(player)&&leave(player);}
    public boolean promote(UUID leader,UUID player){var t=team(leader);if(t==null||!t.leader.equals(leader)||!t.members.containsKey(player)||player.equals(leader))return false;t.leader=player;return true;}
    public boolean same(UUID a,UUID b){var t=membership.get(a);return t!=null&&t.equals(membership.get(b));}
}
