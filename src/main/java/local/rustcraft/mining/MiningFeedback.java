package local.rustcraft.mining;
import local.rustcraft.Rustcraft;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
public record MiningFeedback(int tool,int variant,boolean hit,boolean bonus) implements CustomPayload {
    public static final Id<MiningFeedback> ID=new Id<>(Rustcraft.id("mining_feedback"));
    public static final PacketCodec<RegistryByteBuf,MiningFeedback> CODEC=PacketCodec.of((p,b)->{b.writeVarInt(p.tool);b.writeVarInt(p.variant);b.writeBoolean(p.hit);b.writeBoolean(p.bonus);},b->new MiningFeedback(b.readVarInt(),b.readVarInt(),b.readBoolean(),b.readBoolean()));
    public Id<? extends CustomPayload> getId(){return ID;}
}
