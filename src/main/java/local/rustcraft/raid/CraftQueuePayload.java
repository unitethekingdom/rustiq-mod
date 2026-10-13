package local.rustcraft.raid;
import java.util.UUID;
import local.rustcraft.Rustcraft;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
/** Stable job IDs avoid cancelling another recipe when the first job completes in transit. */
public record CraftQueuePayload(UUID job,boolean cancel) implements CustomPayload {
    public static final Id<CraftQueuePayload> ID=new Id<>(Rustcraft.id("craft_queue_action"));
    public static final PacketCodec<RegistryByteBuf,CraftQueuePayload> CODEC=new PacketCodec<>(){
        public CraftQueuePayload decode(RegistryByteBuf b){return new CraftQueuePayload(b.readUuid(),b.readBoolean());}
        public void encode(RegistryByteBuf b,CraftQueuePayload p){b.writeUuid(p.job);b.writeBoolean(p.cancel);}
    };
    public Id<? extends CustomPayload> getId(){return ID;}
}
