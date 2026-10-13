package local.rustcraft.client;

import java.util.Locale;
import net.minecraft.client.gui.DrawContext;

/** Native Rust glyphs shared by menus, inventory and container panels. */
public final class RustIcons {
    public static String forLabel(String label){return switch(label.toUpperCase(Locale.ROOT)){
        case "ИГРАТЬ" -> "open_door";
        case "ПРОДОЛЖИТЬ","ПОДКЛЮЧИТЬСЯ" -> "enter";
        case "ВЫЙТИ","ВЫЙТИ В ГЛАВНОЕ МЕНЮ" -> "exit";
        case "НАСТРОЙКИ" -> "gear";
        case "ОБНОВИТЬ","СБРОСИТЬ УПРАВЛЕНИЕ" -> "refresh";
        case "НАЗАД","ОТМЕНА","‹" -> "dir_left";
        case "›" -> "dir_right";
        case "×" -> "close";
        case "ВЫБРОСИТЬ" -> "exit";
        case "ВЫГРУЗИТЬ" -> "ammunition";
        case "СЛУЧАЙНОЕ ВОЗРОЖДЕНИЕ" -> "home";
        case "ОТКАЗАТЬСЯ ОТ МЕШКА" -> "close";
        case "ИНВЕНТАРЬ","ВАНИЛЬНЫЙ ИНВЕНТАРЬ","ШКАФ","ОБЩЕЕ" -> "crate";
        case "ЭКИПИРОВКА" -> "inventory";
        case "КРАФТ","СОЗДАТЬ","БЫСТРЫЙ КРАФТ" -> "blueprint";
        case "ОЧЕРЕДЬ" -> "stopwatch";
        case "КОНСТРУКЦИИ","СОДЕРЖАНИЕ ПОСТРОЙКИ" -> "construction";
        case "РЕСУРСЫ" -> "resource";
        case "ИНСТРУМЕНТЫ" -> "tools";
        case "ОРУЖИЕ" -> "weapon";
        case "БОЕПРИПАСЫ" -> "ammunition";
        case "ВЗРЫВЧАТКА" -> "explosion";
        case "МЕДИЦИНА" -> "medical";
        case "УПРАВЛЕНИЕ" -> "joystick";
        case "МЫШЬ" -> "mouse";
        case "ЗВУК","ЧАТ" -> "voice";
        case "ГРАФИКА" -> "palette";
        case "ЭКРАН" -> "picture";
        case "КАРТА","ПОКАЗАТЬ ВСЕ МЕШКИ" -> "icon-map";
        case "ТОЧКИ ВОЗРОЖДЕНИЯ","ТВОИ СПАЛЬНЫЕ МЕШКИ","ВОЗРОДИТЬСЯ НА МЕШКЕ","ВЫБЕРИ СПАЛЬНЫЙ МЕШОК" -> "sleepingbag";
        case "МЁРТВ","СОЕДИНЕНИЕ ПРЕРВАНО","ОТПРАВИТЬ ОТЧЁТ","ОТКРЫТЬ ОТЧЁТ" -> "info";
        case "ПОДТВЕРДИТЬ" -> "check";
        case "СЕРВЕР" -> "community_servers";
        case "КОМАНДА","СОЗДАТЬ КОМАНДУ","ЛИДЕР","ПРИГЛАШЕНИЕ В КОМАНДУ" -> "team";
        case "ПРИНЯТЬ" -> "check";
        case "ОТКЛОНИТЬ","ИСКЛЮЧИТЬ" -> "close";
        case "ВЫЙТИ ИЗ КОМАНДЫ" -> "exit";
        default -> null;
    };}
    public static void draw(DrawContext ctx,String icon,int x,int y,int size){RustUi.icon(ctx,"nav_"+icon,x,y,size);}
    public static void label(DrawContext ctx,String text,int x,int y,int width,int color){String icon=forLabel(text);if(icon==null){RustUi.labelFit(ctx,text,x,y,width,color);return;}draw(ctx,icon,x,y-2,12);RustUi.labelFit(ctx,text,x+17,y,width-17,color);}
    public static void button(DrawContext ctx,String text,int x,int y,int w,int h,int color){String icon=forLabel(text);boolean glyphOnly=text.equals("×")||text.equals("‹")||text.equals("›");
        if(icon!=null){int size=Math.min(16,h-8);if(glyphOnly){draw(ctx,icon,x+(w-size)/2,y+(h-size)/2,size);return;}draw(ctx,icon,x+7,y+(h-size)/2,size);RustUi.labelFit(ctx,text,x+size+12,y+(h-8)/2,w-size-19,color);}
        else RustUi.labelFit(ctx,text,x+7,y+(h-8)/2,w-14,color);
    }
    private RustIcons(){}
}
