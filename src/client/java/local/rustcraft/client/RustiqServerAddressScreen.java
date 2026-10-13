package local.rustcraft.client;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.network.ServerInfo;

public final class RustiqServerAddressScreen extends RustiqScreen {
    private final RustiqServersScreen parent;private final ServerInfo old;private final boolean direct;
    private TextFieldWidget name,address;private RustButton accept;
    public RustiqServerAddressScreen(RustiqServersScreen parent,ServerInfo old,boolean direct){super(direct?"Подключение":old==null?"Добавить сервер":"Изменить сервер");this.parent=parent;this.old=old;this.direct=direct;}
    @Override protected void init(){super.init();int x=width/2-180,y=height/2-58;
        String previousName=name==null?(old==null?"Rustiq":old.name):name.getText(),previousAddress=address==null?(old==null?"":old.address):address.getText();
        name=addDrawableChild(new TextFieldWidget(textRenderer,x+16,y+34,328,26,RustUi.text("Название")));name.setMaxLength(128);name.setText(previousName);name.visible=!direct;
        address=addDrawableChild(new TextFieldWidget(textRenderer,x+16,y+89,328,26,RustUi.text("Адрес сервера")));address.setMaxLength(255);address.setText(previousAddress);
        accept=addDrawableChild(new RustButton(x+184,y+135,160,28,direct?"ПОДКЛЮЧИТЬСЯ":"СОХРАНИТЬ",true,b->{String a=address.getText().trim();if(direct)parent.connect(new ServerInfo("Rustiq",a,ServerInfo.ServerType.OTHER));else {parent.save(old,name.getText().trim(),a);client.setScreen(parent);}}));
        addDrawableChild(new RustButton(x+16,y+135,160,28,"ОТМЕНА",true,b->close()));address.setChangedListener(s->validate());name.setChangedListener(s->validate());validate();setInitialFocus(direct?address:name);
    }
    private void validate(){accept.active=net.minecraft.client.network.ServerAddress.isValid(address.getText().trim())&&(direct||!name.getText().isBlank());}
    @Override protected void renderContent(DrawContext ctx,int mx,int my,float delta){RustiqTheme.background(ctx,width,height);RustiqTheme.brand(ctx,28,25,2.5f);int x=width/2-180,y=height/2-58;ctx.fill(x,y-28,x+360,y+178,0xda343c33);RustUi.label(ctx,title.getString().toUpperCase(java.util.Locale.ROOT),x+16,y-11,RustUi.WHITE);if(!direct)RustUi.label(ctx,"НАЗВАНИЕ",x+16,y+17,RustUi.GRAY);else RustUi.label(ctx,"Подключение к серверу по IP или домену.",x+16,y+34,RustUi.GRAY);RustUi.label(ctx,"АДРЕС СЕРВЕРА",x+16,y+72,RustUi.GRAY);widgets(ctx,mx,my,delta);}
    @Override public boolean keyPressed(int key,int scan,int mods){if(key==org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER&&accept.active){accept.onPress();return true;}return super.keyPressed(key,scan,mods);}
    @Override public void close(){client.setScreen(parent);}
}
