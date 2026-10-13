package local.rustcraft.team;
import java.util.*;
import local.rustcraft.Rustcraft;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
public record TeamStatus(UUID team,UUID leader,List<Member> members,UUID invitation,String inviter) implements CustomPayload {
    public record Member(UUID id,String name,boolean online,boolean alive,boolean wounded,String dimension,double x,double y,double z){}
    public static final TeamStatus EMPTY=new TeamStatus(TeamModel.NONE,TeamModel.NONE,List.of(),TeamModel.NONE,"");
    public static final Id<TeamStatus> ID=new Id<>(Rustcraft.id("team_status"));
    public static final PacketCodec<RegistryByteBuf,TeamStatus> CODEC=PacketCodec.of((p,b)->{b.writeUuid(p.team);b.writeUuid(p.leader);b.writeVarInt(p.members.size());for(var m:p.members){b.writeUuid(m.id);b.writeString(m.name,64);b.writeBoolean(m.online);b.writeBoolean(m.alive);b.writeBoolean(m.wounded);b.writeString(m.dimension,128);b.writeDouble(m.x);b.writeDouble(m.y);b.writeDouble(m.z);}b.writeUuid(p.invitation);b.writeString(p.inviter,64);},b->{var team=b.readUuid();var leader=b.readUuid();int count=b.readVarInt();if(count<0||count>TeamModel.MAX_MEMBERS)throw new IllegalArgumentException("Team member limit");var members=new ArrayList<Member>(count);for(int i=0;i<count;i++)members.add(new Member(b.readUuid(),b.readString(64),b.readBoolean(),b.readBoolean(),b.readBoolean(),b.readString(128),b.readDouble(),b.readDouble(),b.readDouble()));return new TeamStatus(team,leader,List.copyOf(members),b.readUuid(),b.readString(64));});
    public Id<? extends CustomPayload> getId(){return ID;}
}
