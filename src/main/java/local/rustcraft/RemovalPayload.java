package local.rustcraft;

import java.util.UUID;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.math.BlockPos;

/** An authoritative tombstone clears snapshots even when a render cell is stale. */
public record RemovalPayload(UUID piece,BlockPos center) implements CustomPayload {
    public static final Id<RemovalPayload> ID=new Id<>(Rustcraft.id("piece_removed"));
    public static final PacketCodec<RegistryByteBuf,RemovalPayload> CODEC=new PacketCodec<>() {
        public RemovalPayload decode(RegistryByteBuf b){return new RemovalPayload(b.readUuid(),b.readBlockPos());}
        public void encode(RegistryByteBuf b,RemovalPayload p){b.writeUuid(p.piece);b.writeBlockPos(p.center);}
    };
    public Id<? extends CustomPayload> getId(){return ID;}
}
