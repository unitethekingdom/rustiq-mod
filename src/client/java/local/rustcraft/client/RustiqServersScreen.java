package local.rustcraft.client;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.network.*;
import net.minecraft.client.option.ServerList;
import net.minecraft.util.Util;

/** Curated test entry connects to a real, shared dedicated server. */
public final class RustiqServersScreen extends RustiqScreen {
    public static final String LOCAL_ADDRESS=System.getProperty("rustiq.serverAddress","127.0.0.1:25565");
    private final Screen parent;
    private MultiplayerServerListPinger pinger=new MultiplayerServerListPinger();
    private ServerInfo local;private volatile int refreshId;private long started;
    public RustiqServersScreen(Screen parent){super("Играть");this.parent=parent;}
    @Override protected void init(){super.init();refresh();addDrawableChild(new RustButton(28,70,112,28,"ОБНОВИТЬ",true,b->refresh()));addDrawableChild(new RustButton(166,height-54,Math.min(240,width-194),28,"ПОДКЛЮЧИТЬСЯ",true,b->connect(local)));}
    private void refresh(){pinger.cancel();var current=new MultiplayerServerListPinger();pinger=current;int request=++refreshId;local=new ServerInfo("Rustiq · Локальный тест",LOCAL_ADDRESS,ServerInfo.ServerType.OTHER);local.setStatus(ServerInfo.Status.PINGING);started=Util.getMeasuringTimeMs();var entry=local;Util.getIoWorkerExecutor().execute(()->{try{if(request==refreshId)current.add(entry,()->{},()->entry.setStatus(entry.protocolVersion==net.minecraft.SharedConstants.getGameVersion().getProtocolVersion()?ServerInfo.Status.SUCCESSFUL:ServerInfo.Status.INCOMPATIBLE));}catch(Exception e){entry.setStatus(ServerInfo.Status.UNREACHABLE);}finally{if(request!=refreshId)current.cancel();}});}
    @Override public void tick(){pinger.tick();if(local.getStatus()==ServerInfo.Status.PINGING&&Util.getMeasuringTimeMs()-started>6000){pinger.cancel();local.setStatus(ServerInfo.Status.UNREACHABLE);}}
    @Override public void removed(){refreshId++;pinger.cancel();}
    @Override public void close(){client.setScreen(parent);}
    @Override protected void renderContent(DrawContext ctx,int mx,int my,float delta){RustiqTheme.background(ctx,width,height);RustiqTheme.brand(ctx,28,25,2.5f);RustIcons.label(ctx,"ИГРАТЬ",166,36,180,RustUi.WHITE);int x=166,right=width-28;ctx.fill(x,70,right,height-70,0xcc343c33);RustIcons.label(ctx,"СЕРВЕР",x+12,82,180,RustUi.GRAY);ctx.fill(x+4,104,right-4,178,0xbb52683f);boolean up=local.getStatus()==ServerInfo.Status.SUCCESSFUL;RustUi.labelFit(ctx,"Rustiq · Локальный тест",x+12,116,right-x-24,RustUi.WHITE);RustUi.labelFit(ctx,"Плоский мир · x1 · "+LOCAL_ADDRESS,x+12,136,right-x-24,RustUi.GRAY);String state=up?"В СЕТИ · "+(local.players==null?"":local.players.online()+" / "+local.players.max()+" игроков · ")+Math.max(0,local.ping)+" мс":local.getStatus()==ServerInfo.Status.PINGING?"Проверка сервера…":"СЕРВЕР ОФЛАЙН · Запусти Start-Rustiq-Server.cmd";RustUi.labelFit(ctx,state,x+12,157,right-x-24,up?TeamClient.GREEN:RustUi.GRAY);widgets(ctx,mx,my,delta);}
    public void save(ServerInfo old,String name,String address){var list=new ServerList(client);list.loadFile();if(old==null)list.add(new ServerInfo(name,address,ServerInfo.ServerType.OTHER),false);else{old.name=name;old.address=address;}list.saveFile();}
    public void connect(ServerInfo s){if(s!=null)ConnectScreen.connect(this,client,ServerAddress.parse(s.address),s,false,null);}
    public boolean localOnline(){return local!=null&&local.getStatus()==ServerInfo.Status.SUCCESSFUL;}
}
