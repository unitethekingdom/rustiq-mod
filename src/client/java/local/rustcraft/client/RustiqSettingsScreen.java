package local.rustcraft.client;

import java.util.*;
import java.util.function.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.*;
import net.minecraft.client.util.InputUtil;
import net.minecraft.sound.SoundCategory;
import org.lwjgl.glfw.GLFW;

/** Only settings with an actual use in the Rustiq game mode are exposed. */
public final class RustiqSettingsScreen extends RustiqScreen {
    private static final String[] TABS={"УПРАВЛЕНИЕ","МЫШЬ","ЗВУК","ГРАФИКА","ЭКРАН","ЧАТ"};
    private static final LinkedHashMap<String,String> BINDS=new LinkedHashMap<>();
    static {
        String[][] keys={{"key.forward","Вперёд"},{"key.back","Назад"},{"key.left","Влево"},{"key.right","Вправо"},{"key.jump","Прыжок"},{"key.sneak","Присесть"},{"key.sprint","Бег"},{"key.attack","Атака / установить"},{"key.use","Прицел / круговое меню"},{"key.rustcraft.door","Действие"},{"key.inventory","Инвентарь"},{"key.rustcraft.craft","Крафт"},{"key.rustcraft.rotate","Перезарядка / поворот"},{"key.rustcraft.freelook","Свободный осмотр"},{"key.rustcraft.inspect","Осмотр предмета"},{"key.rustcraft.map","Карта"},{"key.rustcraft.light","Фонарик"},{"key.chat","Чат"},{"key.command","Команда"}};
        for(var k:keys)BINDS.put(k[0],k[1]);for(int i=1;i<=6;i++)BINDS.put("key.hotbar."+i,"Пояс: слот "+i);
    }
    private final Screen parent;
    private int tab,offset,capacity;private final List<Row> rows=new ArrayList<>();private KeyBinding capture;
    private record Row(String label,Control control){}
    @FunctionalInterface private interface Control {void add(int x,int y,int w);}
    public RustiqSettingsScreen(Screen parent){super("Настройки");this.parent=parent;}
    public int tab(){return tab;}
    public List<String> bindingKeys(){return Arrays.stream(client.options.allKeys).map(KeyBinding::getTranslationKey).filter(BINDS::containsKey).toList();}
    public void selectTab(int index){tab=index;offset=0;capture=null;rebuild();}
    private void rebuild(){clearChildren();rows.clear();buildRows();capacity=Math.max(1,(height-130)/32);offset=Math.clamp(offset,0,Math.max(0,rows.size()-capacity));
        for(int i=0;i<TABS.length;i++){final int t=i;var b=addDrawableChild(new RustButton(28,85+i*31,112,26,TABS[i],true,e->selectTab(t)));b.selected(i==tab);}
        for(int i=offset;i<Math.min(rows.size(),offset+capacity);i++){var r=rows.get(i);r.control.add(width/2+30,88+(i-offset)*32,width/2-60);}
        addDrawableChild(new RustButton(width-138,height-40,110,26,"НАЗАД",true,b->close()));
        if(tab==0)addDrawableChild(new RustButton(166,height-40,180,26,"СБРОСИТЬ УПРАВЛЕНИЕ",true,b->{for(var k:client.options.allKeys)if(BINDS.containsKey(k.getTranslationKey()))k.setBoundKey(k.getDefaultKey());KeyBinding.updateKeysByCode();client.options.write();rebuild();}));
    }
    @Override protected void init(){super.init();rebuild();}
    private void row(String label,Control c){rows.add(new Row(label,c));}
    private void toggle(String label,SimpleOption<Boolean> option){row(label,(x,y,w)->addDrawableChild(new RustButton(x,y,w,22,option.getValue()?"ВКЛ":"ВЫКЛ",true,b->{option.setValue(!option.getValue());b.setMessage(RustUi.text(option.getValue()?"ВКЛ":"ВЫКЛ"));})));}
    private void slider(String label,SimpleOption<Double> option){row(label,(x,y,w)->addDrawableChild(new RustiqSlider(x,y,w,option.getValue(),option::setValue,v->Math.round(v*100)+"%")));}
    private void integer(String label,SimpleOption<Integer> option,int min,int max,IntFunction<String> format){row(label,(x,y,w)->addDrawableChild(new RustiqSlider(x,y,w,(option.getValue()-min)/(double)(max-min),v->option.setValue(min+(int)Math.round(v*(max-min))),v->format.apply(min+(int)Math.round(v*(max-min))))));}
    private <E extends Enum<E>> void cycle(String label,SimpleOption<E> option,E[] values,Function<E,String> format){row(label,(x,y,w)->addDrawableChild(new RustButton(x,y,w,22,format.apply(option.getValue()),true,b->{option.setValue(values[(option.getValue().ordinal()+1)%values.length]);b.setMessage(RustUi.text(format.apply(option.getValue())));})));}
    private void buildRows(){var o=client.options;
        switch(tab){
            case 0 -> {for(var entry:BINDS.entrySet()){var key=Arrays.stream(o.allKeys).filter(k->k.getTranslationKey().equals(entry.getKey())).findFirst().orElse(null);if(key==null)continue;var label=entry.getValue();row(label,(x,y,w)->{
                var b=addDrawableChild(new RustButton(x,y,w-28,22,capture==key?"НАЖМИТЕ КЛАВИШУ":bindingName(key),true,e->{capture=key;rebuild();}));
                if(key!=capture&&Arrays.stream(o.allKeys).anyMatch(other->other!=key&&BINDS.containsKey(other.getTranslationKey())&&other.equals(key)&&!key.isUnbound()))b.setMessage(RustUi.text("! "+b.getMessage().getString()));
                addDrawableChild(new RustButton(x+w-24,y,24,22,"R",true,e->{key.setBoundKey(key.getDefaultKey());KeyBinding.updateKeysByCode();o.write();rebuild();}).iconOnly("refresh"));
            });}toggle("Приседание: переключатель",o.getSneakToggled());toggle("Бег: переключатель",o.getSprintToggled());}
            case 1 -> {slider("Чувствительность",o.getMouseSensitivity());toggle("Инверсия по вертикали",o.getInvertYMouse());toggle("Прямой ввод мыши",o.getRawMouseInput());}
            case 2 -> {for(var category:new SoundCategory[]{SoundCategory.MASTER,SoundCategory.MUSIC,SoundCategory.BLOCKS,SoundCategory.PLAYERS,SoundCategory.HOSTILE,SoundCategory.NEUTRAL,SoundCategory.AMBIENT,SoundCategory.VOICE}){
                String name=switch(category){case MASTER->"Общая громкость";case MUSIC->"Музыка";case BLOCKS->"Постройки и окружение";case PLAYERS->"Игроки и оружие";case HOSTILE->"Опасности";case NEUTRAL->"Животные";case AMBIENT->"Фоновые звуки";default->"Голос";};slider(name,o.getSoundVolumeOption(category));}}
            case 3 -> {
                integer("Дальность прорисовки",o.getViewDistance(),2,32,v->v*16+" м");
                cycle("Качество графики",o.getGraphicsMode(),GraphicsMode.values(),v->switch(v){case FAST->"НИЗКОЕ";case FANCY->"ВЫСОКОЕ";case FABULOUS->"МАКСИМАЛЬНОЕ";});
                toggle("Мягкое освещение",o.getAo());cycle("Облака",o.getCloudRenderMode(),CloudRenderMode.values(),v->switch(v){case OFF->"ВЫКЛ";case FAST->"НИЗКИЕ";case FANCY->"ДЕТАЛЬНЫЕ";});
                cycle("Эффекты",o.getParticles(),ParticlesMode.values(),v->switch(v){case ALL->"ВСЕ";case DECREASED->"УМЕНЬШЕНЫ";case MINIMAL->"МИНИМАЛЬНЫЕ";});
                integer("Фильтрация текстур",o.getMipmapLevels(),0,4,v->""+v);slider("Яркость",o.getGamma());
            }
            case 4 -> {toggle("Полный экран",o.getFullscreen());toggle("Вертикальная синхронизация",o.getEnableVsync());integer("Ограничение FPS",o.getMaxFps(),10,260,v->v==260?"БЕЗ ЛИМИТА":""+v);integer("Поле зрения",o.getFov(),30,110,v->v+"°");
                row("Масштаб интерфейса",(x,y,w)->addDrawableChild(new RustButton(x,y,w,22,o.getGuiScale().getValue()==0?"АВТО":""+o.getGuiScale().getValue(),true,b->{int max=client.getWindow().calculateScaleFactor(0,o.getForceUnicodeFont().getValue());o.getGuiScale().setValue((o.getGuiScale().getValue()+1)%(max+1));client.onResolutionChanged();})));}
            case 5 -> {slider("Прозрачность чата",o.getChatOpacity());slider("Масштаб чата",o.getChatScale());slider("Ширина чата",o.getChatWidth());slider("Высота чата",o.getChatHeightFocused());}
        }
    }
    private static String bindingName(KeyBinding key){return switch(key.getBoundKeyTranslationKey()){
        case "key.mouse.left"->"ЛКМ";case "key.mouse.right"->"ПКМ";case "key.mouse.middle"->"КОЛЕСО";case "key.keyboard.space"->"ПРОБЕЛ";case "key.keyboard.left.control"->"CTRL";case "key.keyboard.left.shift"->"SHIFT";case "key.keyboard.left.alt"->"ALT";case "key.keyboard.tab"->"TAB";case "key.keyboard.unknown"->"НЕ НАЗНАЧЕНО";default->{String name=key.getBoundKeyTranslationKey();yield name.startsWith("key.keyboard.")&&name.length()==14?name.substring(13).toUpperCase(Locale.ROOT):key.getBoundKeyLocalizedText().getString();}};}
    @Override protected void renderContent(DrawContext ctx,int mx,int my,float delta){
        RustiqTheme.background(ctx,width,height);RustiqTheme.brand(ctx,28,25,2.5f);RustIcons.label(ctx,"НАСТРОЙКИ",166,36,180,RustUi.WHITE);
        ctx.fill(156,72,width-28,height-52,0xbc383f37);RustIcons.label(ctx,TABS[tab],166,74,200,RustUi.GRAY);
        for(int i=offset;i<Math.min(rows.size(),offset+capacity);i++){int y=88+(i-offset)*32;ctx.fill(166,y-1,width-38,y+24,0x304f564a);RustUi.labelFit(ctx,rows.get(i).label,174,y+7,width/2-156,RustUi.WHITE);}
        widgets(ctx,mx,my,delta);
        if(rows.size()>capacity){int x=width-32,y=88,track=capacity*32-10;ctx.fill(x,y,x+2,y+track,0x805e6559);int size=Math.max(12,track*capacity/rows.size());int pos=(track-size)*offset/Math.max(1,rows.size()-capacity);ctx.fill(x,y+pos,x+2,y+pos+size,RustUi.WHITE);}
        if(capture!=null)RustUi.labelFit(ctx,"Нажмите клавишу или кнопку мыши. Esc — отмена.",166,height-55,width-204,RustUi.WHITE);
    }
    @Override protected boolean scroll(double x,double y,double h,double v){if(x>=156&&y>=72&&y<height-52&&capture==null){offset=Math.clamp(offset-(int)Math.signum(v)*3,0,Math.max(0,rows.size()-capacity));rebuild();return true;}return false;}
    private void bind(InputUtil.Key key){capture.setBoundKey(key);capture=null;KeyBinding.updateKeysByCode();client.options.write();rebuild();}
    @Override public boolean keyPressed(int key,int scan,int modifiers){if(capture!=null){if(key==GLFW.GLFW_KEY_ESCAPE){capture=null;rebuild();}else bind(InputUtil.fromKeyCode(key,scan));return true;}return super.keyPressed(key,scan,modifiers);}
    @Override protected boolean click(double x,double y,int b){if(capture!=null){bind(InputUtil.Type.MOUSE.createFromCode(b));return true;}return super.click(x,y,b);}
    @Override public void removed(){client.options.write();}
    @Override public void close(){client.setScreen(parent);}
}
