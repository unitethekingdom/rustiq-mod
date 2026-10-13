package local.rustcraft.mining;
import local.rustcraft.Rustcraft;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
public record GatherFeedback(int resource,int count,boolean bonus) implements CustomPayload {
    public static final Id<GatherFeedback> ID=new Id<>(Rustcraft.id("gather_feedback"));
    public static final PacketCodec<RegistryByteBuf,GatherFeedback> CODEC=PacketCodec.of((p,b)->{b.writeVarInt(p.resource);b.writeVarInt(p.count);b.writeBoolean(p.bonus);},b->new GatherFeedback(b.readVarInt(),b.readVarInt(),b.readBoolean()));
    public Id<? extends CustomPayload> getId(){return ID;}
    static void send(net.minecraft.server.network.ServerPlayerEntity p,int resource,int count,boolean bonus){if(net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(p,ID))net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p,new GatherFeedback(resource,count,bonus));}
}
