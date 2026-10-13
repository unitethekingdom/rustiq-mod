package local.rustcraft.mixin;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.component.ComponentChanges;
import net.minecraft.item.*;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.dynamic.Codecs;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** Rust stacks must round-trip through saves and validated click packets above the engine's 99 cap. */
@Mixin(ItemStack.class)
public abstract class RustStackCodecMixin {
    @Shadow @Final private static Codec<RegistryEntry<Item>> ITEM_CODEC;
    @Shadow @Final @Mutable public static Codec<ItemStack> CODEC;
    @Shadow @Final @Mutable public static Codec<ItemStack> VALIDATED_CODEC;
    @Shadow @Final @Mutable public static Codec<ItemStack> OPTIONAL_CODEC;
    @Shadow private static DataResult<ItemStack> validate(ItemStack stack){throw new AssertionError();}
    @Inject(method="<clinit>",at=@At("TAIL"))
    private static void rustcraft$stackCodec(CallbackInfo ci){
        CODEC=Codec.lazyInitialized(()->RecordCodecBuilder.<ItemStack>create(instance->instance.group(
            ITEM_CODEC.fieldOf("id").forGetter(ItemStack::getRegistryEntry),
            Codecs.rangedInt(1,10000).fieldOf("count").orElse(1).forGetter(ItemStack::getCount),
            ComponentChanges.CODEC.optionalFieldOf("components",ComponentChanges.EMPTY).forGetter(ItemStack::getComponentChanges)
        ).apply(instance,ItemStack::new)).validate(stack->stack.getCount()<=99||Registries.ITEM.getId(stack.getItem()).getNamespace().equals("rustcraft")?DataResult.success(stack):DataResult.error(()->"Non-Rust item count exceeds engine limit")));
        VALIDATED_CODEC=CODEC.validate(RustStackCodecMixin::validate);
        OPTIONAL_CODEC=Codecs.optional(CODEC).xmap(value->value.orElse(ItemStack.EMPTY),stack->stack.isEmpty()?java.util.Optional.empty():java.util.Optional.of(stack));
    }
}
