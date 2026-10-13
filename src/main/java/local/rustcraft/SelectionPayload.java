package local.rustcraft;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record SelectionPayload(int kind, int rotation, int grade) implements CustomPayload {
    public static final Id<SelectionPayload> ID = new Id<>(Identifier.of("rustcraft", "selection"));
    public static final PacketCodec<RegistryByteBuf, SelectionPayload> CODEC = new PacketCodec<>() {
        public SelectionPayload decode(RegistryByteBuf buf) { return new SelectionPayload(buf.readVarInt(), buf.readVarInt(), buf.readVarInt()); }
        public void encode(RegistryByteBuf buf, SelectionPayload value) { buf.writeVarInt(value.kind); buf.writeVarInt(value.rotation); buf.writeVarInt(value.grade); }
    };
    @Override public Id<? extends CustomPayload> getId() { return ID; }
}
