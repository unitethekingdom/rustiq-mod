package local.rustcraft.raid;
import local.rustcraft.Rustcraft;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
public record BlastVisual(int kind,double x,double y,double z,double nx,double ny,double nz) implements CustomPayload {
    public BlastVisual(int kind,double x,double y,double z){this(kind,x,y,z,0,1,0);}
    public static final Id<BlastVisual> ID=new Id<>(Rustcraft.id("blast_visual"));
    public static final PacketCodec<RegistryByteBuf,BlastVisual> CODEC=new PacketCodec<>(){
        public BlastVisual decode(RegistryByteBuf b){return new BlastVisual(b.readVarInt(),b.readDouble(),b.readDouble(),b.readDouble(),b.readDouble(),b.readDouble(),b.readDouble());}
        public void encode(RegistryByteBuf b,BlastVisual p){b.writeVarInt(p.kind);b.writeDouble(p.x);b.writeDouble(p.y);b.writeDouble(p.z);b.writeDouble(p.nx);b.writeDouble(p.ny);b.writeDouble(p.nz);}
    };
    public Id<? extends CustomPayload> getId(){return ID;}
}
