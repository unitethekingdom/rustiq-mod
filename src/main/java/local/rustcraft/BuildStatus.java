package local.rustcraft;
import java.util.UUID;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.math.BlockPos;
/** Health/grade updates do not resend collision geometry in every occupied block. */
public record BuildStatus(UUID id,BlockPos root,int grade,int health,float stability) implements CustomPayload {
    public static final Id<BuildStatus> ID=new Id<>(Rustcraft.id("build_status"));
    public static final PacketCodec<RegistryByteBuf,BuildStatus> CODEC=PacketCodec.of((p,b)->{b.writeUuid(p.id);b.writeBlockPos(p.root);b.writeVarInt(p.grade);b.writeVarInt(p.health);b.writeFloat(p.stability);},b->new BuildStatus(b.readUuid(),b.readBlockPos(),b.readVarInt(),b.readVarInt(),b.readFloat()));
    public BuildStatus(UUID id,BlockPos root,int grade,int health){this(id,root,grade,health,0);}
    public Id<? extends CustomPayload> getId(){return ID;}
}
