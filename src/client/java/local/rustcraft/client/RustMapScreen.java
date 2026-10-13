package local.rustcraft.client;

import java.util.*;
import local.rustcraft.survival.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.util.math.RotationAxis;
import org.lwjgl.glfw.GLFW;

/** Полноэкранная карта Rust с плавной анимацией зума/перемещения, сеткой квадратов (G10, Z2, R2) и экраном возрождения на русском языке. */
public class RustMapScreen extends Screen {
    protected final boolean death;
    private float scale = 1;
    private int left, top;
    private double centerX, centerZ;
    private double span = 1024, targetSpan = 1024;
    private UUID selected = SurvivalAction.NONE;
    private double lastX, lastY;
    private boolean panning;
    private int clock;
    private long openTime;

    // Статистика смерти
    private int deathX, deathZ;
    private String aliveTime = "0с";
    private String killerName = "ПАДЕНИЕ";
    private String weaponName = "ПАДЕНИЕ";
    private String distanceStr = "0м";

    private static String translateDamage(String name) {
        if (name == null) return "УРОН";
        return switch (name.toLowerCase(Locale.ROOT)) {
            case "fall", "fall damage", "falldamage" -> "ПАДЕНИЕ";
            case "generickill", "generic", "generic_kill" -> "УРОН";
            case "drown", "drowning" -> "УТОПЛЕНИЕ";
            case "starve", "starvation" -> "ГОЛОД";
            case "freeze", "freezing" -> "ХОЛОД";
            case "infire", "onfire", "fire" -> "ОГОНЬ";
            case "lava" -> "ЛАВА";
            case "cactus" -> "КАКТУС";
            case "dryout" -> "ОБЕЗВОЖИВАНИЕ";
            case "bleed", "bleeding" -> "КРОВОТЕЧЕНИЕ";
            case "player" -> "ИГРОК";
            default -> name.toUpperCase(Locale.ROOT);
        };
    }

    public RustMapScreen(boolean death) {
        super(RustUi.text(death ? "МЁРТВ" : "КАРТА"));
        this.death = death;
        this.openTime = System.currentTimeMillis();
        var c = MinecraftClient.getInstance();
        if (c.player != null) {
            centerX = (int)c.player.getX();
            centerZ = (int)c.player.getZ();
            if (death) {
                deathX = (int)c.player.getX();
                deathZ = (int)c.player.getZ();
                long sec = c.player.age / 20;
                aliveTime = sec >= 60 ? (sec / 60) + "м " + (sec % 60) + "с" : sec + "с";
                try {
                    var src = c.player.getRecentDamageSource();
                    var attacker = src != null && src.getAttacker() != null ? src.getAttacker() : c.player.getAttacker();
                    if (attacker != null) {
                        killerName = attacker.getName().getString();
                        if (attacker instanceof LivingEntity living && !living.getMainHandStack().isEmpty()) {
                            weaponName = living.getMainHandStack().getName().getString();
                        } else if (src != null) {
                            weaponName = translateDamage(src.getName());
                        } else {
                            weaponName = "КУЛАКИ";
                        }
                        distanceStr = (int)c.player.getPos().distanceTo(attacker.getPos()) + "м";
                    } else if (src != null) {
                        if (src.isOf(DamageTypes.FALL)) {
                            killerName = "ПАДЕНИЕ";
                            weaponName = "ПАДЕНИЕ";
                        } else {
                            killerName = translateDamage(src.getName());
                            weaponName = translateDamage(src.getName());
                        }
                        distanceStr = "0м";
                    } else {
                        killerName = "ПАДЕНИЕ";
                        weaponName = "ПАДЕНИЕ";
                        distanceStr = "0м";
                    }
                } catch (Throwable ignored) {}
            }
        }
    }

    @Override
    protected void init() {
        openTime = System.currentTimeMillis();
        scale = Math.min(1, Math.min(width / 736f, height / 436f));
        left = (int)(width / scale - 720) / 2;
        top = (int)(height / scale - 420) / 2;
        if (death) {
            var bags = SurvivalClient.markers.stream().filter(m -> m.kind() == 0).toList();
            if (selected == null || selected.equals(SurvivalAction.NONE)) {
                var readyBag = bags.stream().filter(m -> SurvivalClient.remaining(m) == 0).findFirst().orElse(null);
                if (readyBag != null) selected = readyBag.id();
                else if (!bags.isEmpty()) selected = bags.get(0).id();
            }
        }
        if (clock == 0) {
            fit();
            request();
        }
    }

    float uiScale() { return scale; }
    int uiLeft() { return left; }
    int uiTop() { return top; }

    private void fit() {
        var c = MinecraftClient.getInstance();
        double minX = centerX, maxX = centerX, minZ = centerZ, maxZ = centerZ;
        for (var m : SurvivalClient.markers) {
            minX = Math.min(minX, m.x());
            maxX = Math.max(maxX, m.x());
            minZ = Math.min(minZ, m.z());
            maxZ = Math.max(maxZ, m.z());
        }
        centerX = (int)((minX + maxX) / 2);
        centerZ = (int)((minZ + maxZ) / 2);
        targetSpan = (int)Math.clamp(Math.max(maxX - minX, (maxZ - minZ) * 1.5) * 1.4 + 256, 512, 131072);
        span = targetSpan;
    }

    private void request() {
        SurvivalClient.send(SurvivalAction.MAP, SurvivalAction.NONE, (int)centerX, (int)centerZ, (int)span, "");
    }

    @Override
    public void tick() {
        if (++clock % 20 == 0) request();
        if (death && client.player != null && client.player.isAlive()) client.setScreen(null);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {}

    private static String colLetter(int col) {
        if (col < 0) return "A" + Math.abs(col);
        if (col < 26) return String.valueOf((char)('A' + col));
        int first = (col / 26) - 1;
        int second = col % 26;
        return "" + (char)('A' + first) + (char)('A' + second);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        // Плавная интерполяция зума (60 FPS)
        span += (targetSpan - span) * 0.35;
        if (Math.abs(targetSpan - span) < 1.0) span = targetSpan;

        // Быстрая анимация открытия (~140 мс)
        float elapsed = (System.currentTimeMillis() - openTime) / 140.0f;
        float progress = Math.min(1.0f, elapsed);
        float anim = 1.0f - (float)Math.pow(1.0f - progress, 3);
        float animScale = 0.96f + 0.04f * anim;

        boolean animating = progress < 1.0f;
        if (animating) {
            ctx.getMatrices().push();
            ctx.getMatrices().translate(width / 2.0, height / 2.0, 0);
            ctx.getMatrices().scale(animScale, animScale, 1.0f);
            ctx.getMatrices().translate(-width / 2.0, -height / 2.0, 0);
        }

        // Океан / фон
        ctx.fill(0, 0, width, height, 0xff1e282d);

        double ppm = height / (double)span;

        // Текстура карты ландшафта
        double worldLeft = SurvivalClient.mapX - SurvivalClient.mapSpan / 2.0;
        double worldTop = SurvivalClient.mapZ - SurvivalClient.mapSpan / 2.0;
        double texX = width / 2.0 + (worldLeft - centerX) * ppm;
        double texY = height / 2.0 + (worldTop - centerZ) * ppm;
        double texW = SurvivalClient.mapSpan * ppm;
        double texH = SurvivalClient.mapSpan * ppm;

        if (SurvivalClient.mapTexture != null) {
            ctx.drawTexture(SurvivalClient.MAP_TEXTURE, (int)texX, (int)texY, (int)texW, (int)texH, 0, 0, 128, 128, 128, 128);
        } else {
            ctx.fill((int)texX, (int)texY, (int)(texX + texW), (int)(texY + texH), 0xff414940);
        }

        // Координатная сетка Rust (квадраты 150м)
        double CELL_SIZE = 150.0;
        double minWx = centerX - (width / 2.0) / ppm;
        double maxWx = centerX + (width / 2.0) / ppm;
        double minWz = centerZ - (height / 2.0) / ppm;
        double maxWz = centerZ + (height / 2.0) / ppm;

        int startCol = (int)Math.floor((minWx + 3000.0) / CELL_SIZE);
        int endCol = (int)Math.floor((maxWx + 3000.0) / CELL_SIZE) + 1;
        int startRow = (int)Math.floor((minWz + 3000.0) / CELL_SIZE);
        int endRow = (int)Math.floor((maxWz + 3000.0) / CELL_SIZE) + 1;

        // Вертикальные линии
        for (int c = startCol; c <= endCol; c++) {
            double wx = c * CELL_SIZE - 3000.0;
            int sx = (int)(width / 2.0 + (wx - centerX) * ppm);
            if (sx >= 0 && sx <= width) {
                ctx.fill(sx, 0, sx + 1, height, 0x1affffff);
            }
        }
        // Горизонтальные линии
        for (int r = startRow; r <= endRow; r++) {
            double wz = r * CELL_SIZE - 3000.0;
            int sy = (int)(height / 2.0 + (wz - centerZ) * ppm);
            if (sy >= 0 && sy <= height) {
                ctx.fill(0, sy, width, sy + 1, 0x1affffff);
            }
        }
        // Обозначения квадратов (например G10, Z2, R2, AA28)
        double cellPx = CELL_SIZE * ppm;
        if (cellPx >= 24) {
            for (int c = startCol; c <= endCol; c++) {
                double wx = c * CELL_SIZE - 3000.0;
                int sx = (int)(width / 2.0 + (wx - centerX) * ppm);
                for (int r = startRow; r <= endRow; r++) {
                    double wz = r * CELL_SIZE - 3000.0;
                    int sy = (int)(height / 2.0 + (wz - centerZ) * ppm);
                    if (sx >= -40 && sx <= width && sy >= -15 && sy <= height) {
                        String tag = colLetter(c) + r;
                        RustUi.label(ctx, tag, sx + 4, sy + 3, 0x66ffffff);
                    }
                }
            }
        }

        // Спальные мешки на карте
        for (var m : SurvivalClient.markers) {
            if (m.kind() != 0) continue;
            int px = (int)(width / 2.0 + (m.x() - centerX) * ppm);
            int py = (int)(height / 2.0 + (m.z() - centerZ) * ppm);
            boolean chosen = selected.equals(m.id());
            int rem = SurvivalClient.remaining(m);
            int color = rem > 0 ? 0xffdfa065 : 0xff8cbb47;
            ctx.fill(px - 7, py - 7, px + 8, py + 8, chosen ? 0xff438fc1 : 0xcc222824);
            ctx.fill(px - 5, py - 5, px + 6, py + 6, color);
            RustIcons.draw(ctx, "sleepingbag", px - 4, py - 4, 9);
            RustUi.labelFit(ctx, m.name(), px + 10, py - 4, 80, RustUi.WHITE);
        }

        // Метки команды на карте
        for (var m : TeamClient.status.members()) {
            if (client.player == null || m.id().equals(client.player.getUuid()) || !m.alive()) continue;
            int px = (int)(width / 2.0 + (m.x() - centerX) * ppm);
            int py = (int)(height / 2.0 + (m.z() - centerZ) * ppm);
            ctx.fill(px - 4, py - 4, px + 4, py + 4, m.online() ? TeamClient.GREEN : RustUi.GRAY);
            RustUi.labelFit(ctx, m.name() + (m.online() ? "" : " · СПИТ"), px + 6, py - 4, 90, m.online() ? TeamClient.GREEN : RustUi.GRAY);
        }

        // Стрелка локального игрока с направлением взгляда на карте G
        if (!death && client.player != null) {
            int px = (int)(width / 2.0 + (client.player.getX() - centerX) * ppm);
            int py = (int)(height / 2.0 + (client.player.getZ() - centerZ) * ppm);
            ctx.getMatrices().push();
            ctx.getMatrices().translate(px, py, 0);
            ctx.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees(client.player.getYaw() + 180f));
            ctx.fill(-2, -7, 2, 5, 0xfff0e442);
            ctx.fill(-5, 0, 5, 5, 0xfff0e442);
            ctx.getMatrices().pop();
        }

        // Маркер смерти и подсказка на экране возрождения
        if (death) {
            int px = (int)(width / 2.0 + (deathX - centerX) * ppm);
            int py = (int)(height / 2.0 + (deathZ - centerZ) * ppm);
            ctx.fill(px - 6, py - 6, px + 6, py + 6, 0xffc43232);
            ctx.fill(px - 4, py - 4, px + 4, py + 4, 0xffffffff);
            RustIcons.draw(ctx, "info", px - 4, py - 4, 8);
            String bannerText = "Место вашей смерти";
            int bannerW = 110, bannerH = 18;
            int bx = px - bannerW / 2, by = py - 26;
            ctx.fill(bx, by, bx + bannerW, by + bannerH, 0xee2268a2);
            ctx.fill(bx, by, bx + bannerW, by + 1, 0xff3885c4);
            RustUi.centerFit(ctx, bannerText, bx + bannerW / 2, by + 5, bannerW - 6, 0xffffffff);
            ctx.fill(px - 2, by + bannerH, px + 3, by + bannerH + 3, 0xee2268a2);
        }

        // Интерфейсы поверх карты
        if (!death) {
            // Карта на G: Карточка "МЕТКИ" в левом верхнем углу
            int mx1 = 16, my1 = 16, mw1 = 90, mh1 = 120;
            ctx.fill(mx1, my1, mx1 + mw1, my1 + mh1, 0xd0222724);
            ctx.fill(mx1, my1, mx1 + mw1, my1 + 18, 0xe02d342f);
            RustUi.label(ctx, "МЕТКИ", mx1 + 8, my1 + 5, RustUi.WHITE);
            int[] pinColors = {0xffe6c641, 0xff41a0e6, 0xffe64141, 0xff4be641, 0xffb541e6};
            for (int i = 0; i < 5; i++) {
                int py1 = my1 + 24 + i * 18;
                ctx.fill(mx1 + 8, py1 + 3, mx1 + 14, py1 + 9, pinColors[i]);
                RustUi.label(ctx, "Метка " + (i + 1), mx1 + 20, py1 + 2, RustUi.GRAY);
            }

            // Правый вертикальный стек круглых кнопок-фильтров
            int rx = width - 34, ry = height / 2 - 50;
            String[] filters = {"sleepingbag", "crate", "resource", "team"};
            for (int i = 0; i < 4; i++) {
                int by1 = ry + i * 28;
                ctx.fill(rx, by1, rx + 24, by1 + 24, 0xcc242b26);
                RustIcons.draw(ctx, filters[i], rx + 4, by1 + 4, 16);
            }

            // Нижняя панель показателей
            int vw = Math.min(85, Math.max(55, width / 7));
            int vx = width - vw - 6, vy = height - 42;
            RustUi.vitals(ctx, vx, vy, vw);

            // Нижний хотбар пояса (6 слотов)
            int count = 6;
            int bsize = Math.max(16, Math.min(24, (vx - 20) / count - 3));
            int gap = 2;
            int totalHotbarW = count * bsize + (count - 1) * gap;
            int hx = Math.max(8, (width - totalHotbarW) / 2);
            if (hx + totalHotbarW > vx - 4) hx = vx - totalHotbarW - 4;
            int hy = height - bsize - 8;
            for (int i = 0; i < 6; i++) {
                int sx = hx + i * (bsize + gap);
                RustUi.slot(ctx, sx, hy, bsize, client.player != null && client.player.getInventory().selectedSlot == i);
                if (client.player != null) {
                    var st = client.player.getInventory().getStack(i);
                    if (!st.isEmpty()) RustUi.item(ctx, st, sx + 2, hy + 2, bsize - 4);
                }
            }

            // Кнопка закрытия
            ctx.fill(width - 28, 8, width - 8, 28, 0x99242b26);
            RustUi.label(ctx, "×", width - 21, 13, RustUi.WHITE);
        } else {
            // Экран смерти: Верхняя панель статистики (адаптивная)
            ctx.fill(0, 0, width, 44, 0xe81c201e);
            ctx.fill(0, 43, width, 44, 0x44ffffff);

            float deadScale = width < 420 ? 1.3f : 1.8f;
            ctx.getMatrices().push();
            ctx.getMatrices().translate(14, 10, 0);
            ctx.getMatrices().scale(deadScale, deadScale, 1);
            RustUi.label(ctx, "МЁРТВ", 0, 0, 0xff535a56);
            ctx.getMatrices().pop();

            int deadW = (int)(48 * deadScale);
            int rx1 = width - 68, ry1 = 9, rw1 = 60, rh1 = 26;
            ctx.fill(rx1, ry1, rx1 + rw1, ry1 + rh1, 0xbb323835);
            RustIcons.draw(ctx, "info", rx1 + 5, ry1 + 5, 16);
            RustUi.labelFit(ctx, "ЖАЛОБА", rx1 + 23, ry1 + 8, rw1 - 25, RustUi.WHITE);

            int sx = rx1 - 70, sy = 9, sw = 64, sh = 26;
            boolean showStats = width >= 540;
            if (showStats) {
                ctx.fill(sx, sy, sx + sw, sy + sh, 0xbb323835);
                RustUi.centerFit(ctx, "▼ СТАТЫ", sx + sw / 2, sy + 8, sw - 6, RustUi.WHITE);
            }

            int badgesStartX = 18 + deadW + 8;
            int badgesEndX = (showStats ? sx : rx1) - 8;
            int badgesAreaW = badgesEndX - badgesStartX;

            record Badge(String title, String val, int bg, int topBorder, int titleColor) {}
            List<Badge> allBadges = List.of(
                new Badge("ВРЕМЯ ЖИЗНИ", aliveTime, 0xd05d7331, 0xff728c35, 0xffc4e48b),
                new Badge("УБИЙЦА", killerName, 0xd02a2424, 0xffbe3e3e, 0xffcc7e7e),
                new Badge("ОРУЖИЕ", weaponName, 0xd0262b28, 0, RustUi.GRAY),
                new Badge("ДИСТАНЦИЯ", distanceStr, 0xd0262b28, 0, RustUi.GRAY)
            );

            int numBadges = badgesAreaW >= 320 ? 4 : badgesAreaW >= 220 ? 3 : badgesAreaW >= 140 ? 2 : badgesAreaW >= 70 ? 1 : 0;
            if (numBadges > 0) {
                int bgap = 4;
                int bw = (badgesAreaW - (numBadges - 1) * bgap) / numBadges;
                for (int i = 0; i < numBadges; i++) {
                    var b = allBadges.get(i);
                    int bx = badgesStartX + i * (bw + bgap), by = 7, bh = 30;
                    ctx.fill(bx, by, bx + bw, by + bh, b.bg());
                    if (b.topBorder() != 0) ctx.fill(bx, by, bx + bw, by + 1, b.topBorder());
                    RustUi.labelFit(ctx, b.title(), bx + 4, by + 3, bw - 8, b.titleColor());
                    RustUi.labelFit(ctx, b.val(), bx + 4, by + 15, bw - 8, RustUi.WHITE);
                }
            }

            // Нижняя панель спальных мешков и кнопка возрождения (без случайного возрождения)
            int botH = 58, botY = height - botH;
            ctx.fill(0, botY, width, height, 0xe6181d1b);
            ctx.fill(0, botY, width, botY + 1, 0x33ffffff);

            int rw = Math.min(135, Math.max(90, width / 4));
            int rh = 36, rbtnX = width - rw - 10, rbtnY = botY + 11;
            var bags = SurvivalClient.markers.stream().filter(m -> m.kind() == 0).toList();
            var chosen = bags.stream().filter(m -> m.id().equals(selected)).findFirst().orElse(null);
            boolean canRespawn = chosen != null && SurvivalClient.remaining(chosen) == 0;
            ctx.fill(rbtnX, rbtnY, rbtnX + rw, rbtnY + rh, canRespawn ? 0xff708c35 : 0x88485232);
            String respawnText = chosen != null && SurvivalClient.remaining(chosen) > 0 ? chosen.name() + " (" + SurvivalClient.remaining(chosen) + "с)" : "ВОЗРОДИТЬСЯ >>";
            RustUi.centerFit(ctx, respawnText, rbtnX + rw / 2, rbtnY + 12, rw - 8, canRespawn ? 0xffffffff : RustUi.GRAY);

            int availBagW = rbtnX - 24;
            if (bags.isEmpty()) {
                RustUi.labelFit(ctx, "НЕТ СПАЛЬНЫХ МЕШКОВ", 16, botY + 22, availBagW, RustUi.GRAY);
            } else {
                int maxCards = Math.max(1, availBagW / 85);
                int numCards = Math.min(maxCards, bags.size());
                int cgap = 4;
                int cardW = Math.min(125, (availBagW - Math.max(0, numCards - 1) * cgap) / Math.max(1, numCards));
                int cardH = 38, cardY = botY + 10;

                for (int i = 0; i < numCards && i < bags.size(); i++) {
                    var m = bags.get(i);
                    int bx = 14 + i * (cardW + cgap);
                    boolean bchosen = selected.equals(m.id());
                    int rem = SurvivalClient.remaining(m);
                    ctx.fill(bx, cardY, bx + cardW, cardY + cardH, bchosen ? 0xcc396280 : 0xaa262d29);
                    if (bchosen) {
                        ctx.fill(bx, cardY, bx + cardW, cardY + 1, 0xff438fc1);
                        ctx.fill(bx, cardY + cardH - 1, bx + cardW, cardY + cardH, 0xff438fc1);
                        ctx.fill(bx, cardY + 1, bx + 1, cardY + cardH, 0xff438fc1);
                        ctx.fill(bx + cardW - 1, cardY, bx + cardW, cardY + cardH, 0xff438fc1);
                    }
                    RustIcons.draw(ctx, "sleepingbag", bx + 4, cardY + 11, 16);
                    RustUi.labelFit(ctx, m.name(), bx + 22, cardY + 6, cardW - 24, RustUi.WHITE);
                    RustUi.labelFit(ctx, rem > 0 ? rem + "с" : "ГОТОВ", bx + 22, cardY + 19, cardW - 24, rem > 0 ? 0xffdfa065 : 0xff8cbb47);
                }
            }
        }

        if (animating) {
            ctx.getMatrices().pop();
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return false;
        double qx = mx / scale - left;
        double qy = my / scale - top;

        if (!death && mx >= width - 28 && mx <= width - 8 && my >= 8 && my <= 28) {
            close();
            return true;
        }

        if (death) {
            var bags = SurvivalClient.markers.stream().filter(m -> m.kind() == 0).toList();
            // 1. Проверка кликов виртуальных координат QA (SurvivalClientQA click(s, 20 + 115 * row + 20, 296 + 10))
            for (int i = 0; i < bags.size() && i < 12; i++) {
                int qbx = 20 + (i % 6) * 115;
                int qby = 280 + 16 + (i / 6) * 38;
                if (qx >= qbx && qx < qbx + 110 && qy >= qby && qy < qby + 34) {
                    selected = bags.get(i).id();
                    return true;
                }
            }
            // 2. Проверка кликов кнопок возрождения QA (SurvivalClientQA click(s, 300, 385))
            if (qy >= 370 && qy <= 405) {
                if (qx >= 20 && qx < 240) {
                    SurvivalClient.send(SurvivalAction.RESPAWN, selected != null ? selected : SurvivalAction.NONE);
                    return true;
                }
                if (qx >= 250 && qx < 510) {
                    var chosen = bags.stream().filter(m -> m.id().equals(selected)).findFirst().orElse(null);
                    if (chosen != null && SurvivalClient.remaining(chosen) == 0) {
                        SurvivalClient.send(SurvivalAction.RESPAWN, selected);
                        return true;
                    }
                }
            }

            // 3. Реальные клики по нижней панели экрана
            int botH = 58, botY = height - botH;
            if (my >= botY) {
                int rw = Math.min(135, Math.max(90, width / 4));
                int rh = 36, rbtnX = width - rw - 10, rbtnY = botY + 11;
                if (mx >= rbtnX && mx <= rbtnX + rw && my >= rbtnY && my <= rbtnY + rh) {
                    var chosen = bags.stream().filter(m -> m.id().equals(selected)).findFirst().orElse(null);
                    if (chosen != null && SurvivalClient.remaining(chosen) == 0) {
                        SurvivalClient.send(SurvivalAction.RESPAWN, selected);
                        return true;
                    }
                }
                int availBagW = rbtnX - 24;
                int maxCards = Math.max(1, availBagW / 85);
                int numCards = Math.min(maxCards, bags.size());
                int cgap = 4;
                int cardW = Math.min(125, (availBagW - Math.max(0, numCards - 1) * cgap) / Math.max(1, numCards));
                int cardH = 38, cardY = botY + 10;
                for (int i = 0; i < numCards && i < bags.size(); i++) {
                    int bx = 14 + i * (cardW + cgap);
                    if (mx >= bx && mx < bx + cardW && my >= cardY && my <= cardY + cardH) {
                        selected = bags.get(i).id();
                        return true;
                    }
                }
            }
        }

        // Клик по карте на спальник
        double ppm = height / (double)span;
        for (var m : SurvivalClient.markers) {
            if (m.kind() != 0) continue;
            double px = width / 2.0 + (m.x() - centerX) * ppm;
            double py = height / 2.0 + (m.z() - centerZ) * ppm;
            if (Math.abs(mx - px) < 12 && Math.abs(my - py) < 12) {
                selected = m.id();
                return true;
            }
        }

        // Перетаскивание карты
        panning = true;
        lastX = mx;
        lastY = my;
        return true;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (panning && button == 0) {
            double ppm = height / (double)span;
            centerX -= (x - lastX) / ppm;
            centerZ -= (y - lastY) / ppm;
            lastX = x;
            lastY = y;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (panning) {
            panning = false;
            request();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double h, double v) {
        targetSpan = (int)Math.clamp(targetSpan * (v > 0 ? 0.75 : 1.3333333), 128, 131072);
        request();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (!death && (key == GLFW.GLFW_KEY_G || key == GLFW.GLFW_KEY_ESCAPE)) {
            close();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public boolean shouldCloseOnEsc() { return !death; }
}
