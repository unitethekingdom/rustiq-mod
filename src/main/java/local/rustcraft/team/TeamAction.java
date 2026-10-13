package local.rustcraft.team;
import java.util.UUID;
import local.rustcraft.Rustcraft;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
public record TeamAction(int action,UUID target) implements CustomPayload {
    public static final int CREATE=0,INVITE=1,ACCEPT=2,DECLINE=3,LEAVE=4,KICK=5,PROMOTE=6,SYNC=7;
    public static final Id<TeamAction> ID=new Id<>(Rustcraft.id("team_action"));
    public static final PacketCodec<RegistryByteBuf,TeamAction> CODEC=PacketCodec.of((p,b)->{b.writeVarInt(p.action);b.writeUuid(p.target);},b->new TeamAction(b.readVarInt(),b.readUuid()));
    public Id<? extends CustomPayload> getId(){return ID;}
}
