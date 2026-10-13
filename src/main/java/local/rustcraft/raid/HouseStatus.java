package local.rustcraft.raid;
import local.rustcraft.Rustcraft;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
public record HouseStatus(int cupboard,boolean authorized,long seconds,int wood,int stone,int metal,int hqm) implements CustomPayload {
    public static final Id<HouseStatus> ID=new Id<>(Rustcraft.id("house_status"));
    public static final PacketCodec<RegistryByteBuf,HouseStatus> CODEC=new PacketCodec<>(){
        public HouseStatus decode(RegistryByteBuf b){return new HouseStatus(b.readVarInt(),b.readBoolean(),b.readVarLong(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt());}
        public void encode(RegistryByteBuf b,HouseStatus s){b.writeVarInt(s.cupboard);b.writeBoolean(s.authorized);b.writeVarLong(s.seconds);b.writeVarInt(s.wood);b.writeVarInt(s.stone);b.writeVarInt(s.metal);b.writeVarInt(s.hqm);}
    };
    public Id<? extends CustomPayload> getId(){return ID;}
}
