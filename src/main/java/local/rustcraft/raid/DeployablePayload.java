package local.rustcraft.raid;
import local.rustcraft.Rustcraft;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
public record DeployablePayload(boolean snap) implements CustomPayload {
    public static final Id<DeployablePayload> ID=new Id<>(Rustcraft.id("place_deployable"));
    public static final PacketCodec<RegistryByteBuf,DeployablePayload> CODEC=PacketCodec.of((p,b)->b.writeBoolean(p.snap),b->new DeployablePayload(b.readBoolean()));
    public Id<? extends CustomPayload> getId(){return ID;}
}
