package local.rustcraft;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import java.util.UUID;

public record ActionPayload(int action,int grade,UUID target) implements CustomPayload {
    public static final int BUILD=0,UPGRADE=1,REPAIR=2,ROTATE=3,DEMOLISH=4;
    public static final Id<ActionPayload> ID=new Id<>(Rustcraft.id("building_action"));
    public static final PacketCodec<RegistryByteBuf,ActionPayload> CODEC=new PacketCodec<>() {
        public ActionPayload decode(RegistryByteBuf b) { return new ActionPayload(b.readVarInt(),b.readVarInt(),b.readUuid()); }
        public void encode(RegistryByteBuf b,ActionPayload p) { b.writeVarInt(p.action);b.writeVarInt(p.grade);b.writeUuid(p.target); }
    };
    @Override public Id<? extends CustomPayload> getId() { return ID; }
}
