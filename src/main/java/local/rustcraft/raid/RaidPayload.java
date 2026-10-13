package local.rustcraft.raid;
import local.rustcraft.Rustcraft;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
public record RaidPayload(int action,int target,boolean aimed) implements CustomPayload {
    public RaidPayload(int action,int target){this(action,target,false);}
    public static final int FIRE=0,RELOAD=1,AUTHORIZE=2,DEAUTHORIZE=3,CLEAR_AUTH=4,CRAFT=5,CANCEL_CRAFT=6,PLACE_CUPBOARD=7,OPEN_CUPBOARD=8,RELIGHT=9,ATTACH=10,PLACE_STORAGE=11,OPEN_STORAGE=12;
    public static final Id<RaidPayload> ID=new Id<>(Rustcraft.id("raid_action"));
    public static final PacketCodec<RegistryByteBuf,RaidPayload> CODEC=new PacketCodec<>(){
        public RaidPayload decode(RegistryByteBuf b){return new RaidPayload(b.readVarInt(),b.readVarInt(),b.readBoolean());}
        public void encode(RegistryByteBuf b,RaidPayload p){b.writeVarInt(p.action);b.writeVarInt(p.target);b.writeBoolean(p.aimed);}
    };
    public Id<? extends CustomPayload> getId(){return ID;}
}
