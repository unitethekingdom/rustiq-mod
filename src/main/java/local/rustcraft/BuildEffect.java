package local.rustcraft;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
/** Upgrade event, never inferred from a health update or chunk snapshot. */
public record BuildEffect(int kind,double x,double y,double z,float yaw) implements CustomPayload {
    public static final Id<BuildEffect> ID=new Id<>(Rustcraft.id("build_effect"));
    public static final PacketCodec<RegistryByteBuf,BuildEffect> CODEC=new PacketCodec<>(){
        public BuildEffect decode(RegistryByteBuf b){return new BuildEffect(b.readVarInt(),b.readDouble(),b.readDouble(),b.readDouble(),b.readFloat());}
        public void encode(RegistryByteBuf b,BuildEffect p){b.writeVarInt(p.kind);b.writeDouble(p.x);b.writeDouble(p.y);b.writeDouble(p.z);b.writeFloat(p.yaw);}
    };
    public Id<? extends CustomPayload> getId(){return ID;}
}
