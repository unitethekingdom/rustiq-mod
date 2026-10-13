package local.rustcraft.raid;
import java.util.*;
import local.rustcraft.Rustcraft;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
public record CraftStatus(List<Entry> jobs) implements CustomPayload {
    public record Entry(int recipe,int ticks,UUID id){public Entry(int recipe,int ticks){this(recipe,ticks,UUID.randomUUID());}}
    public static final Id<CraftStatus> ID=new Id<>(Rustcraft.id("craft_status"));
    public static final PacketCodec<RegistryByteBuf,CraftStatus> CODEC=new PacketCodec<>(){
        public CraftStatus decode(RegistryByteBuf b){int n=b.readVarInt();if(n<0||n>32)throw new IllegalArgumentException("Craft queue length");var jobs=new ArrayList<Entry>();for(int i=0;i<n;i++)jobs.add(new Entry(b.readVarInt(),b.readVarInt(),b.readUuid()));return new CraftStatus(List.copyOf(jobs));}
        public void encode(RegistryByteBuf b,CraftStatus s){b.writeVarInt(s.jobs.size());for(var job:s.jobs){b.writeVarInt(job.recipe);b.writeVarInt(job.ticks);b.writeUuid(job.id);}}
    };
    public Id<? extends CustomPayload> getId(){return ID;}
}
