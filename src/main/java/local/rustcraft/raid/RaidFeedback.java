package local.rustcraft.raid;
import local.rustcraft.Rustcraft;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
public record RaidFeedback(int event,int ticks,int rounds,float yaw,float pitch) implements CustomPayload {
    public static final int SHOT=0,RELOAD=1,LOADED=2,CANCEL=3,EMPTY=4,ATTACHED=5;
    public static final Id<RaidFeedback> ID=new Id<>(Rustcraft.id("raid_feedback"));
    public static final PacketCodec<RegistryByteBuf,RaidFeedback> CODEC=new PacketCodec<>(){
        public RaidFeedback decode(RegistryByteBuf b){return new RaidFeedback(b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readFloat(),b.readFloat());}
        public void encode(RegistryByteBuf b,RaidFeedback p){b.writeVarInt(p.event);b.writeVarInt(p.ticks);b.writeVarInt(p.rounds);b.writeFloat(p.yaw);b.writeFloat(p.pitch);}
    };
    public Id<? extends CustomPayload> getId(){return ID;}
}
