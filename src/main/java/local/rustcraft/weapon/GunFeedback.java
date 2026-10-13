package local.rustcraft.weapon;
import local.rustcraft.Rustcraft;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
public record GunFeedback(int event,int weapon,int rounds,int ticks,float yaw,float pitch) implements CustomPayload {
    public static final int SHOT=0,RELOAD=1,EMPTY=2,LOADED=3,HIT=4,CANCEL=5,EQUIP=6;
    public static final Id<GunFeedback> ID=new Id<>(Rustcraft.id("gun_feedback"));
    public static final PacketCodec<RegistryByteBuf,GunFeedback> CODEC=PacketCodec.of((p,b)->{b.writeVarInt(p.event);b.writeVarInt(p.weapon);b.writeVarInt(p.rounds);b.writeVarInt(p.ticks);b.writeFloat(p.yaw);b.writeFloat(p.pitch);},b->new GunFeedback(b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readFloat(),b.readFloat()));
    @Override public Id<? extends CustomPayload> getId(){return ID;}
}
