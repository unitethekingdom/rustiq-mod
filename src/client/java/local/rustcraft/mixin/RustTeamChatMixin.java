package local.rustcraft.mixin;
import local.rustcraft.client.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(ChatScreen.class)
public abstract class RustTeamChatMixin {
    @Shadow protected TextFieldWidget chatField;
    @Inject(method="keyPressed",at=@At("HEAD"),cancellable=true)
    private void channel(int key,int scan,int modifiers,CallbackInfoReturnable<Boolean> ci){if(key==org.lwjgl.glfw.GLFW.GLFW_KEY_TAB&&TeamClient.grouped()&&!chatField.getText().startsWith("/")){TeamClient.teamChat=!TeamClient.teamChat;ci.setReturnValue(true);}}
    @Inject(method="sendMessage",at=@At("HEAD"),cancellable=true)
    private void send(String text,boolean history,CallbackInfo ci){if(!TeamClient.teamChat||!TeamClient.grouped()||text.startsWith("/"))return;String message=text.strip();if(!message.isEmpty()){TeamClient.chat(message);if(history)MinecraftClient.getInstance().inGameHud.getChatHud().addToMessageHistory(message);}ci.cancel();}
    @Inject(method="render",at=@At("TAIL"))
    private void hint(DrawContext ctx,int mx,int my,float delta,CallbackInfo ci){if(!TeamClient.grouped())return;var c=MinecraftClient.getInstance();RustUi.labelFit(ctx,TeamClient.teamChat?"КОМАНДА · Tab: общий чат":"ОБЩИЙ ЧАТ · Tab: команда",6,c.getWindow().getScaledHeight()-28,c.getWindow().getScaledWidth()-12,TeamClient.teamChat?TeamClient.GREEN:RustUi.GRAY);}
}
