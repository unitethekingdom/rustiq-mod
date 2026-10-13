package local.rustcraft.weapon;
import local.rustcraft.Rustcraft;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
public record GunPayload(int action,boolean aimed,int ammo) implements CustomPayload {
    public static final int FIRE=0,RELOAD=1,EQUIP=2,DRAW=3,CANCEL_DRAW=4,CYCLE_AMMO=5,SELECT_AMMO=6;
    public static final Id<GunPayload> ID=new Id<>(Rustcraft.id("gun_input"));
    public static final PacketCodec<RegistryByteBuf,GunPayload> CODEC=PacketCodec.of((p,b)->{b.writeVarInt(p.action);b.writeBoolean(p.aimed);b.writeVarInt(p.ammo);},b->new GunPayload(b.readVarInt(),b.readBoolean(),b.readVarInt()));
    public GunPayload(int action,boolean aimed){this(action,aimed,-1);}
    @Override public Id<? extends CustomPayload> getId(){return ID;}
}
