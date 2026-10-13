package local.rustcraft.mixin;
import net.minecraft.server.network.ServerPlayNetworkHandler;import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;import org.spongepowered.asm.mixin.Mixin;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ServerPlayNetworkHandler.class)public abstract class RustOffhandPacketMixin {@Inject(method="onPlayerAction",at=@At("HEAD"),cancellable=true)private void swap(PlayerActionC2SPacket p,CallbackInfo ci){if(p.getAction()==PlayerActionC2SPacket.Action.SWAP_ITEM_WITH_OFFHAND)ci.cancel();}
 @Inject(method="onClickSlot",at=@At("HEAD"),cancellable=true)private void slot(net.minecraft.network.packet.c2s.play.ClickSlotC2SPacket p,CallbackInfo ci){if(!((ServerPlayNetworkHandler)(Object)this).player.isAlive()||local.rustcraft.combat.Combat.down(((ServerPlayNetworkHandler)(Object)this).player)){ci.cancel();return;}if(p.getActionType()==net.minecraft.screen.slot.SlotActionType.SWAP&&p.getButton()==40)ci.cancel();}
 @Inject(method="onClickSlot",at=@At("HEAD"),cancellable=true)private void rustClicks(net.minecraft.network.packet.c2s.play.ClickSlotC2SPacket packet,CallbackInfo ci){
  var p=((ServerPlayNetworkHandler)(Object)this).player;if(p.isCreative())return;
  var type=packet.getActionType();
  if(type==net.minecraft.screen.slot.SlotActionType.QUICK_MOVE||type==net.minecraft.screen.slot.SlotActionType.PICKUP&&packet.getButton()==1||type==net.minecraft.screen.slot.SlotActionType.QUICK_CRAFT&&net.minecraft.screen.ScreenHandler.unpackQuickCraftButton(packet.getButton())==1){ci.cancel();p.getServer().execute(()->p.currentScreenHandler.syncState());}
 }
 @Inject(method="onCreativeInventoryAction",at=@At("HEAD"),cancellable=true)private void creative(net.minecraft.network.packet.c2s.play.CreativeInventoryActionC2SPacket p,CallbackInfo ci){if(p.slot()==45)ci.cancel();}
}
