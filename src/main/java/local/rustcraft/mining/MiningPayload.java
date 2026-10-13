package local.rustcraft.mining;
import local.rustcraft.Rustcraft;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
public record MiningPayload(int action) implements CustomPayload {
    public static final int ATTACK=0,TOGGLE_TORCH=1,EQUIP=2;
    public static final Id<MiningPayload> ID=new Id<>(Rustcraft.id("mining"));
    public static final PacketCodec<RegistryByteBuf,MiningPayload> CODEC=PacketCodec.of((p,b)->b.writeVarInt(p.action),b->new MiningPayload(b.readVarInt()));
    public Id<? extends CustomPayload> getId(){return ID;}
}
