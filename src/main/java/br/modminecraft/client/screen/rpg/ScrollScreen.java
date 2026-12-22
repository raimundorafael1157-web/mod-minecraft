package br.modminecraft.client.screen.rpg;

import br.modminecraft.campaign.Campaign;
import br.modminecraft.campaign.Places;
import br.modminecraft.campaign.Quest;
import br.modminecraft.campaign.QuestBook;
import br.modminecraft.campaign.QuestLog;
import br.modminecraft.client.KiHud;
import br.modminecraft.client.appearance.ClientAppearance;
import br.modminecraft.network.SheetPacket;
import br.modminecraft.rpg.Attribute;
import br.modminecraft.rpg.Sheet;
import br.modminecraft.rpg.SheetStore;
import br.modminecraft.transformation.FormStats;
import br.modminecraft.transformation.SaiyanForm;
import br.modminecraft.transformation.Transformation;
import br.modminecraft.world.ModDimensions;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Pergaminho dos Mestres: atributos, ficha, formas, técnicas, missões e mapa. As medidas vêm de docs/design/lote_08/tabelas.txt. */
public final class ScrollScreen extends ScrollBase {
    private static final int OPEN_MS = 120;
    private static final int TAB_MS = 90;
    private static final int FOCUS_MS = 70;
    private static final int BAR_MS = 160;
    private static final int LINE = 10;

    private enum Tab { ATTRIBUTES, FORMS, TECHNIQUES, MISSIONS, MAP }

    private enum View {
        ATTRIBUTES(Tab.ATTRIBUTES), SHEET(Tab.ATTRIBUTES), DIGITS(Tab.ATTRIBUTES), FORMS(Tab.FORMS), TECHNIQUES(Tab.TECHNIQUES),
        MISSIONS(Tab.MISSIONS), MASTERS(Tab.MISSIONS), MAP(Tab.MAP), WORLDS(Tab.MAP);

        private final Tab tab;

        View(Tab tab) {
            this.tab = tab;
        }

        private static View first(Tab tab) {
            for (View view : values()) {
                if (view.tab == tab) {
                    return view;
                }
            }
            throw new IllegalArgumentException(tab.name());
        }

        private String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * Linha de uma lista com o painel ao lado.
     *
     * @param action texto do botão do painel
     * @param refusal motivo de o botão estar desligado, ou nulo
     */
    private record Row(String icon, Component name, Component shortName, List<Component> details, Component action,
                       @Nullable Component refusal, boolean locked, @Nullable Quest quest, Runnable run) {
        private Row(String icon, Component name, Component shortName, List<Component> details, Component action,
                    @Nullable Component refusal, boolean locked, Runnable run) {
            this(icon, name, shortName, details, action, refusal, locked, null, run);
        }
    }

    /** Lembrados enquanto o jogo está aberto. */
    private static View view = View.ATTRIBUTES;
    private static final int[] FOCUS = new int[View.values().length];
    private static final int[] FIRST = new int[View.values().length];
    private static final int VISIBLE_ROWS = 5;
    private boolean onAction;
    private int scroll;
    private long viewSince;
    private long focusSince;
    private long sheetSince;
    /** Barras de antes da última resposta do servidor, para deslizar até as novas. */
    private float[] barsBefore = new float[Attribute.values().length];
    private float[] bars = new float[Attribute.values().length];
    @Nullable
    private SheetPacket shown;
    @Nullable
    private Component notice;

    public ScrollScreen() {
        super(text("title"));
    }

    static void onResult(SheetStore.Result result) {
        if (Minecraft.getInstance().screen instanceof ScrollScreen screen) {
            screen.notice = switch (result) {
                case NO_TP -> text("no_tp");
                case IN_DUEL -> text("in_duel");
                case NONE, BOUGHT -> null;
            };
            if (screen.notice != null) {
                screen.deny();
            }
        }
    }

    // Navegação

    private int focus() {
        return Math.min(FOCUS[view.ordinal()], count() - 1);
    }

    private int count() {
        return switch (view) {
            case ATTRIBUTES -> Attribute.values().length;
            case SHEET, DIGITS -> 1;
            default -> rows().size();
        };
    }

    private Attribute attribute() {
        return Attribute.values()[FOCUS[View.ATTRIBUTES.ordinal()]];
    }

    private void open(View next) {
        view = next;
        onAction = false;
        scroll = 0;
        notice = null;
        viewSince = Util.getMillis();
    }

    private void focusRow(int row) {
        if (row != focus() || onAction) {
            FOCUS[view.ordinal()] = row;
            onAction = false;
            notice = null;
            focusSince = Util.getMillis();
        }
    }

    @Override
    protected void switchGroup(int step) {
        Tab[] tabs = Tab.values();
        open(View.first(tabs[Math.floorMod(view.tab.ordinal() + step, tabs.length)]));
    }

    @Override
    protected void move(int dx, int dy) {
        if (view == View.DIGITS) {
            scroll = Mth.clamp(scroll + dy, 0, Math.max(0, digitLines().size() - visibleDigits()));
        } else if (view != View.SHEET) {
            if (dx != 0) {
                onAction = dx > 0;
            } else {
                focusRow(Mth.clamp(focus() + dy, 0, count() - 1));
            }
        }
    }

    @Override
    protected void back() {
        switch (view) {
            case SHEET, DIGITS -> open(View.ATTRIBUTES);
            case MASTERS -> open(View.MISSIONS);
            case WORLDS -> open(View.MAP);
            default -> onClose();
        }
    }

    @Override
    protected void details() {
        if (view == View.ATTRIBUTES) {
            open(View.SHEET);
        }
    }

    @Override
    protected void confirm() {
        SheetPacket packet = ClientSheet.get();
        switch (view) {
            case SHEET, DIGITS -> {
                accept();
                open(View.ATTRIBUTES);
            }
            case ATTRIBUTES -> {
                if (packet == null) {
                    deny();
                } else if (packet.sheet().canBuy(attribute())) {
                    accept();
                    ClientSheet.buy(attribute());
                } else if (onAction) {
                    deny();
                } else {
                    accept();
                    open(View.DIGITS);
                }
            }
            default -> {
                Row row = rows().get(focus());
                if (row.refusal() != null) {
                    notice = row.refusal();
                    deny();
                } else {
                    accept();
                    row.run().run();
                }
            }
        }
    }

    // Mouse

    private int rowY(int row) {
        return view == View.ATTRIBUTES ? top + 58 + pick(22, 19) * row : top + 78 + pick(30, 25) * (row - firstRow());
    }

    private int rowWidth() {
        return view == View.ATTRIBUTES ? pick(241, 166) : pick(203, 140);
    }

    private int rowHeight() {
        return view == View.ATTRIBUTES ? pick(21, 18) : pick(28, 23);
    }

    /** Área do botão do lado direito: x, y, largura e altura. */
    private int[] actionBox() {
        return switch (view) {
            case ATTRIBUTES -> new int[] {left + pick(263, 188), top + pick(211, 181), pick(201, 116), 22};
            case SHEET, DIGITS -> new int[] {left + 19, top + pick(206, 176), pick(207, 127), 22};
            default -> new int[] {left + pick(232, 169), top + pick(204, 174), pick(225, 128), 22};
        };
    }

    /** Primeira linha visível de uma lista; o foco nunca sai da janela. */
    private int firstRow() {
        int first = FIRST[view.ordinal()];
        first = Mth.clamp(first, Math.max(0, focus() - VISIBLE_ROWS + 1), focus());
        first = Math.min(first, Math.max(0, count() - VISIBLE_ROWS));
        FIRST[view.ordinal()] = first;
        return first;
    }

    private int lastRow() {
        return view == View.ATTRIBUTES ? count() : Math.min(count(), firstRow() + VISIBLE_ROWS);
    }

    private int rowAt(double x, double y) {
        if (view != View.SHEET && view != View.DIGITS) {
            for (int i = view == View.ATTRIBUTES ? 0 : firstRow(); i < lastRow(); i++) {
                if (inside(x, y, left + 16, rowY(i), rowWidth(), rowHeight())) {
                    return i;
                }
            }
        }
        return -1;
    }

    private boolean atAction(double x, double y) {
        int[] box = actionBox();
        return inside(x, y, box[0], box[1], box[2], box[3]);
    }

    /** O mouse só foca; quem gasta é o clique. */
    @Override
    public void mouseMoved(double x, double y) {
        super.mouseMoved(x, y);
        int row = rowAt(x, y);
        if (row >= 0) {
            focusRow(row);
        } else if (atAction(x, y) && view != View.SHEET && view != View.DIGITS) {
            onAction = true;
        }
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button != 0) {
            return false;
        }
        for (Tab tab : Tab.values()) {
            if (inside(x, y, tabX(tab), top + 33, pick(89, 57), 18)) {
                open(View.first(tab));
                return true;
            }
        }
        if (inside(x, y, left + pick(247, 92), top + 8, pick(50, 40), 19)) {
            open(View.SHEET);
            return true;
        }
        int row = rowAt(x, y);
        if (row >= 0) {
            focusRow(row);
            confirm();
        } else if (atAction(x, y)) {
            onAction = view != View.SHEET && view != View.DIGITS;
            confirm();
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        move(0, delta > 0 ? -1 : 1);
        return true;
    }

    // Listas

    private List<Row> rows() {
        return switch (view) {
            case FORMS -> forms();
            case TECHNIQUES -> locked("technique", "pulso", "arco", "onda", "lanca");
            case MISSIONS -> missions();
            case MASTERS -> masters();
            case MAP -> places();
            case WORLDS -> worlds();
            case ATTRIBUTES, SHEET, DIGITS -> List.of();
        };
    }

    private Row link(String icon, String name, String about, View target) {
        return new Row(icon, text(name), text(name), List.of(text(about)), text("open"), null, false, () -> open(target));
    }

    /** O que ainda não existe no servidor aparece com cadeado e o motivo. */
    private List<Row> locked(String group, String... ids) {
        List<Row> rows = new ArrayList<>();
        for (String id : ids) {
            Component name = text(group + "." + id);
            rows.add(new Row(group.equals("technique") ? id : "mestre", name, name, List.of(text(group + ".pending")),
                    text(group + ".action"), text(group + ".pending"), true, () -> { }));
        }
        return rows;
    }

    /** A história inteira, os treinos e opcionais já liberados e, no fim, os mestres. */
    private List<Row> missions() {
        QuestLog log = ClientCampaign.log();
        List<Row> rows = new ArrayList<>();
        for (Quest quest : QuestBook.all()) {
            if (quest.category() == Quest.Category.STORY || log.state(quest) != QuestLog.State.LOCKED) {
                rows.add(questRow(quest, ClientCampaign.text(quest, "title")));
            }
        }
        rows.add(link("mestre", "masters", "masters.about", View.MASTERS));
        return rows;
    }

    private Row questRow(Quest quest, Component name) {
        QuestLog log = ClientCampaign.log();
        QuestLog.State state = log.state(quest);
        boolean tracked = log.tracked().equals(quest.id());
        Component refusal = state == QuestLog.State.LOCKED ? text("locked") : state == QuestLog.State.DONE ? text("finish") : null;
        return new Row(state == QuestLog.State.DONE ? "aceito" : tracked ? "destino" : "missao", name, name, List.of(),
                refusal != null ? refusal : text(tracked ? "route" : "track"), refusal, state == QuestLog.State.LOCKED, quest,
                () -> {
                    if (tracked) {
                        showOnMap(Places.routeTo(quest.place()));
                    } else {
                        ClientCampaign.send(Campaign.Request.TRACK, quest.id());
                    }
                });
    }

    private void showOnMap(String place) {
        open(View.MAP);
        FOCUS[View.MAP.ordinal()] = Math.max(0, revealed().indexOf(place));
    }

    /** Um por local que dá treino; marcar acompanha o treino dele. */
    private List<Row> masters() {
        return QuestBook.all().stream().filter(quest -> quest.category() == Quest.Category.TRAINING)
                .map(quest -> questRow(quest, text("host." + quest.place()))).toList();
    }

    private static List<String> revealed() {
        return Places.ids().stream().filter(ClientCampaign.log()::isRevealed).sorted(Comparator.comparingInt(ScrollScreen::order)).toList();
    }

    /** Ordem em que a história passa pelos locais. */
    private static int order(String place) {
        List<Quest> quests = QuestBook.all();
        for (int i = 0; i < quests.size(); i++) {
            if (Places.routeTo(quests.get(i).place()).equals(place)) {
                return i;
            }
        }
        return quests.size();
    }

    private List<Row> places() {
        List<Row> rows = new ArrayList<>();
        for (String place : revealed()) {
            BlockPos pos = ClientCampaign.places().get(place);
            Component name = text("place." + place);
            rows.add(new Row("destino", name, name, pos == null ? List.of(text("place.missing"))
                    : List.of(text("place.coordinates", pos.getX(), pos.getZ()), text("place.about")),
                    text("travel"), pos == null ? text("place.missing") : null, pos == null, () -> {
                        ClientCampaign.send(Campaign.Request.TRAVEL, place);
                        onClose();
                    }));
        }
        if (ClientCampaign.canReturn()) {
            rows.add(new Row("foco", text("return"), text("return"), List.of(text("return.about")), text("travel"), null, false, () -> {
                ClientCampaign.send(Campaign.Request.RETURN, "");
                onClose();
            }));
        }
        rows.add(link("mundo", "worlds", "worlds.about", View.WORLDS));
        return rows;
    }

    private List<Row> worlds() {
        List<Row> rows = new ArrayList<>();
        ResourceKey<Level> here = minecraft.level.dimension();
        for (String id : new String[] {"terra", "namekusei", "kaio", "outro_mundo"}) {
            boolean current = id.equals("terra") && here == ModDimensions.TERRA;
            Component name = text("world." + id);
            Component status = text(current ? "world.here" : "world.pending");
            rows.add(new Row("mundo", name, name, List.of(status), text("world.action"), status, !current, () -> { }));
        }
        return rows;
    }

    private List<Row> forms() {
        List<Row> rows = new ArrayList<>();
        SheetPacket packet = ClientSheet.get();
        for (SaiyanForm form : SaiyanForm.values()) {
            Component refusal = FormChoice.refusal(minecraft.player, form);
            boolean current = form == ClientAppearance.formOf(minecraft.player);
            List<Component> details = new ArrayList<>();
            if (packet != null) {
                FormStats stats = packet.forms().get(form);
                details.add(text("form.attack", percent(stats.damage())));
                details.add(text("form.defense", percent(stats.defense())));
                details.add(text("form.speed", percent(stats.speed())));
                details.add(text("form.drain", String.valueOf(stats.kiPerSecond())));
            }
            if (refusal != null) {
                details.add(refusal);
            }
            rows.add(new Row(FormChoice.icon(form), FormChoice.name(form), FormChoice.shortName(form), details,
                    text(form == SaiyanForm.BASE ? "form.undo" : "form.use"), refusal, refusal != null && !current, () -> FormChoice.send(form)));
        }
        return rows;
    }

    private static String percent(double multiplier) {
        return Math.round(multiplier * 100) + "%";
    }

    // Desenho

    private char decimal() {
        return symbols().getDecimalSeparator();
    }

    private DecimalFormatSymbols symbols() {
        return DecimalFormatSymbols.getInstance(Locale.forLanguageTag(minecraft.getLanguageManager().getSelected().replace('_', '-')));
    }

    private String shorten(BigInteger value) {
        return NumberText.shorten(value, decimal());
    }

    private int tabX(Tab tab) {
        return left + 15 + pick(90, 58) * tab.ordinal();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        beginFade(graphics, OPEN_MS, 4);
        graphics.fill(left, top, left + designWidth(), top + designHeight(), ScrollArt.DARK);
        ScrollArt.frame(graphics, ScrollArt.Frame.PERGAMINHO, left + 4, top + 3, designWidth() - 8, designHeight() - 30);
        SheetPacket packet = ClientSheet.get();
        if (packet != shown) {
            onNewSheet(packet);
        }
        header(graphics, packet);
        graphics.pose().pushPose();
        graphics.pose().translate(4 * (1 - progress(viewSince, TAB_MS)), 0, 0);
        switch (view) {
            case ATTRIBUTES -> attributes(graphics, packet);
            case SHEET -> sheet(graphics, packet);
            case DIGITS -> digits(graphics);
            default -> list(graphics);
        }
        graphics.pose().popPose();
        hints(graphics, text(switch (view) {
            case ATTRIBUTES -> packet != null && packet.sheet().canBuy(attribute()) ? "hint.point" : "hint.details";
            case SHEET, DIGITS -> "hint.open";
            default -> "hint.select";
        }), text("hint.tabs"));
        endFade(graphics);
    }

    private void onNewSheet(@Nullable SheetPacket packet) {
        boolean first = shown == null;
        shown = packet;
        barsBefore = bars;
        bars = new float[bars.length];
        if (packet != null) {
            for (Attribute attribute : Attribute.values()) {
                bars[attribute.ordinal()] = ratio(packet.sheet().total(attribute), packet.sheet().highest());
            }
        }
        if (first) {
            barsBefore = bars;
        }
        sheetSince = Util.getMillis();
    }

    /** A divisão é feita antes de virar float: os números podem não caber nele. */
    private static float ratio(BigInteger value, BigInteger highest) {
        return highest.signum() == 0 ? 0 : new BigDecimal(value).divide(new BigDecimal(highest), MathContext.DECIMAL32).floatValue();
    }

    private float bar(Attribute attribute) {
        return Mth.lerp(progress(sheetSince, BAR_MS), barsBefore[attribute.ordinal()], bars[attribute.ordinal()]);
    }

    private void bigName(GuiGraphics graphics, int x, int y, int max) {
        Component name = minecraft.player.getName();
        if (font.width(name) * 2 > max) {
            ScrollArt.text(graphics, font, name, x, y + 4, max, ScrollArt.INK);
            return;
        }
        graphics.pose().pushPose();
        graphics.pose().translate(x, y + 2, 0);
        graphics.pose().scale(2, 2, 1);
        graphics.drawString(font, name, 0, 0, ScrollArt.INK, false);
        graphics.pose().popPose();
    }

    private Component race() {
        return text("race."
                + ClientAppearance.of(minecraft.player).race().name().toLowerCase(Locale.ROOT));
    }

    private Component form() {
        return FormChoice.name(ClientAppearance.formOf(minecraft.player));
    }

    private static String ki() {
        return KiHud.ki() + "/" + Transformation.MAX_KI;
    }

    private void header(GuiGraphics graphics, @Nullable SheetPacket packet) {
        int nameMax = pick(100, 74);
        bigName(graphics, left + 18, top + 8, nameMax);
        if (!compact) {
            int width = font.width(minecraft.player.getName());
            int x = left + 18 + Math.min(nameMax, width * 2 > nameMax ? width : width * 2) + 10;
            ScrollArt.text(graphics, font, text("race_form", race(), FormChoice.shortName(ClientAppearance.formOf(minecraft.player))),
                    x, top + 13, left + 245 - x, ScrollArt.BROWN);
        }
        ScrollArt.text(graphics, font, text("sheet").append(compact ? "" : " >"), left + pick(251, 96), top + 12, pick(50, 40), ScrollArt.RED);
        ScrollArt.text(graphics, font, text("ki_value", ki()), left + pick(316, 156), top + 12, 70, ScrollArt.TEAL);
        ScrollArt.right(graphics, font, text("tp", packet == null ? "-" : shorten(packet.sheet().tp())),
                left + pick(458, 298), top + 12, ScrollArt.RED);
        for (Tab tab : Tab.values()) {
            boolean active = tab == view.tab;
            int width = pick(89, 57);
            graphics.fill(tabX(tab), top + 33, tabX(tab) + width, top + 51, active ? ScrollArt.RED : ScrollArt.TAB);
            if (active) {
                graphics.fill(tabX(tab) + 6, top + 50, tabX(tab) + width - 6, top + 52, ScrollArt.GOLD);
            }
            ScrollArt.centered(graphics, font, text("tab." + tab.name().toLowerCase(Locale.ROOT)), tabX(tab) + width / 2, top + 36,
                    width - 2, active ? ScrollArt.CREAM : ScrollArt.BROWN);
        }
    }

    /** Fundo, ícone e seta de uma linha. @return a cor do texto */
    private int rowFrame(GuiGraphics graphics, int row, String icon, boolean locked) {
        boolean focused = !onAction && row == focus();
        int x = left + 16 + (focused ? denyShift() : 0);
        int y = rowY(row);
        int height = rowHeight();
        ScrollArt.frame(graphics, focused ? isPressed() ? ScrollArt.Frame.BOTAO_PRESSIONADO : ScrollArt.Frame.BOTAO_FOCO
                : locked ? ScrollArt.Frame.BOTAO_BLOQUEADO : ScrollArt.Frame.LINHA, x, y, rowWidth(), height);
        int middle = y + height / 2 + (focused && isPressed() ? 1 : 0);
        int slide = focused ? Math.round(2 * (progress(focusSince, FOCUS_MS) - 1)) : 0;
        ScrollArt.icon(graphics, icon, x + 8 + slide, middle - 8, focused ? ScrollArt.CREAM : locked ? ScrollArt.BROWN : ScrollArt.RED);
        int color = focused ? ScrollArt.CREAM : locked ? ScrollArt.BROWN : ScrollArt.INK;
        if (locked) {
            ScrollArt.icon(graphics, "cadeado", x + rowWidth() - 22, middle - 8, color);
        } else if (focused) {
            ScrollArt.text(graphics, font, Component.literal(">"), x + rowWidth() - 14, middle - 6, 10, color);
        }
        return color;
    }

    private void action(GuiGraphics graphics, Component label, boolean focused, boolean locked) {
        int[] box = actionBox();
        int x = box[0] + (focused ? denyShift() : 0);
        ScrollArt.frame(graphics, focused ? isPressed() ? ScrollArt.Frame.BOTAO_PRESSIONADO : ScrollArt.Frame.BOTAO_FOCO
                : locked ? ScrollArt.Frame.BOTAO_BLOQUEADO : ScrollArt.Frame.BOTAO_NORMAL, x, box[1], box[2], box[3]);
        int color = focused ? ScrollArt.CREAM : locked ? ScrollArt.BROWN : ScrollArt.INK;
        if (locked) {
            ScrollArt.icon(graphics, "cadeado", x + 5, box[1] + 3, color);
        }
        ScrollArt.centered(graphics, font, label, x + box[2] / 2 + (locked ? 8 : 0), box[1] + 5 + (focused && isPressed() ? 1 : 0),
                box[2] - (locked ? 30 : 16), color);
    }

    private void attributes(GuiGraphics graphics, @Nullable SheetPacket packet) {
        Sheet sheet = packet == null ? new Sheet() : packet.sheet();
        for (Attribute attribute : Attribute.values()) {
            int row = attribute.ordinal();
            int color = rowFrame(graphics, row, attribute.id(), false);
            int y = rowY(row) + pick(4, 3);
            String value = packet == null ? "-" : shorten(sheet.total(attribute));
            int right = left + pick(238, 163);
            boolean longValue = compact && value.length() > 3;
            ScrollArt.text(graphics, font, name(attribute, longValue), left + 43, y, pick(92, 114 - font.width(value)), color);
            ScrollArt.right(graphics, font, Component.literal(value), right, y, color);
            if (!compact) {
                ScrollArt.bar(graphics, left + 139, y + 5, 54, bar(attribute));
            }
        }
        radar(graphics, sheet.highest().signum() > 0);
        Attribute chosen = attribute();
        int middle = left + pick(363, 246);
        int width = pick(196, 112);
        int y = top + pick(161, 131);
        int step = 16;
        if (packet == null) {
            ScrollArt.centered(graphics, font, text("waiting"), middle, y, width, ScrollArt.RED);
            action(graphics, text("waiting"), onAction, true);
            return;
        }
        boolean affordable = sheet.canBuy(chosen);
        BigInteger total = sheet.total(chosen);
        Component change = affordable && total.toString().length() <= 6
                ? text("change", name(chosen, true), shorten(total), shorten(total.add(BigInteger.ONE)))
                : text("value", name(chosen, true), NumberText.full(total, symbols().getGroupingSeparator()));
        ScrollArt.centered(graphics, font, change, middle, y, width, ScrollArt.RED);
        ScrollArt.centered(graphics, font, notice != null ? notice : text("no_effect"), middle, y + step, width, ScrollArt.BROWN);
        BigInteger left = sheet.tp().subtract(sheet.cost(chosen));
        ScrollArt.centered(graphics, font, text(affordable ? "balance_after" : "missing", shorten(left.abs())),
                middle, y + 2 * step, width, ScrollArt.BROWN);
        action(graphics, text(affordable ? "buy" : "cost", shorten(sheet.cost(chosen))), onAction, !affordable);
    }

    private static Component name(Attribute attribute, boolean abbreviated) {
        return text((abbreviated ? "attribute_short." : "attribute.") + attribute.id());
    }

    /** Octógono com o primeiro atributo no topo, em sentido horário. A maior pontuação toca a borda. */
    private void radar(GuiGraphics graphics, boolean filled) {
        float x = left + pick(363, 246);
        float y = top + pick(101, 92);
        float radius = pick(38, 30);
        int count = Attribute.values().length;
        for (int i = 0; i < count; i++) {
            float[] from = corner(i, count);
            float[] to = corner(i + 1, count);
            ScrollArt.line(graphics, x, y, x + from[0] * radius, y + from[1] * radius, ScrollArt.TRACK);
            for (float ring : new float[] {radius, radius / 2}) {
                ScrollArt.line(graphics, x + from[0] * ring, y + from[1] * ring, x + to[0] * ring, y + to[1] * ring, ScrollArt.RULE);
            }
        }
        if (!filled) {
            return;
        }
        for (int i = 0; i < count; i++) {
            float[] from = corner(i, count);
            float[] to = corner(i + 1, count);
            float a = radius * bar(Attribute.values()[i]);
            float b = radius * bar(Attribute.values()[(i + 1) % count]);
            ScrollArt.line(graphics, x + from[0] * a, y + from[1] * a, x + to[0] * b, y + to[1] * b, ScrollArt.TEAL);
        }
        for (Attribute attribute : Attribute.values()) {
            float[] at = corner(attribute.ordinal(), count);
            float length = radius * bar(attribute);
            boolean chosen = attribute == attribute();
            ScrollArt.dot(graphics, x + at[0] * length, y + at[1] * length, chosen ? 2 : 1, chosen ? ScrollArt.RED : ScrollArt.TEAL);
        }
    }

    private static float[] corner(int index, int count) {
        float angle = Mth.TWO_PI * index / count;
        return new float[] {Mth.sin(angle), -Mth.cos(angle)};
    }

    private void sheet(GuiGraphics graphics, @Nullable SheetPacket packet) {
        int x = left + 28;
        int width = pick(190, 110);
        ScrollArt.frame(graphics, ScrollArt.Frame.PAINEL, left + 16, top + 59, pick(213, 133), pick(174, 144));
        bigName(graphics, x, top + 70, width);
        ScrollArt.text(graphics, font, race(), x, top + 96, width, ScrollArt.BROWN);
        ScrollArt.text(graphics, font, form(), x, top + 113, width, ScrollArt.TEAL);
        ScrollArt.text(graphics, font, text("level", packet == null ? "-" : shorten(packet.sheet().level())), x, top + 131, width, ScrollArt.INK);
        ScrollArt.text(graphics, font, text("bp", "-"), x, top + 149, width, ScrollArt.INK);
        action(graphics, text("tab.attributes"), true, false);
        // Vida, estamina, postura e liberação de RPG ainda não existem no servidor: traço, e não um valor inventado.
        resource(graphics, 0, "health", "-", 0);
        resource(graphics, 1, "ki", ki(), KiHud.ki() / (float) Transformation.MAX_KI);
        resource(graphics, 2, "stamina", "-", 0);
        resource(graphics, 3, "posture", "-", 0);
        ScrollArt.centered(graphics, font, text("release", "-"), left + pick(349, 229), top + pick(213, 183), pick(221, 141), ScrollArt.RED);
    }

    private void resource(GuiGraphics graphics, int row, String key, String value, float ratio) {
        int x = left + pick(238, 158);
        int width = pick(221, 141);
        int y = top + 62 + pick(34, 28) * row;
        ScrollArt.text(graphics, font, text(key), x, y, width - 50, ScrollArt.INK);
        ScrollArt.right(graphics, font, Component.literal(value), x + width, y, ScrollArt.TEAL);
        ScrollArt.bar(graphics, x, y + 16, width, ratio);
    }

    private List<FormattedCharSequence> digitLines() {
        SheetPacket packet = ClientSheet.get();
        List<FormattedCharSequence> lines = new ArrayList<>();
        if (packet == null) {
            return lines;
        }
        char separator = symbols().getGroupingSeparator();
        Sheet sheet = packet.sheet();
        Attribute chosen = attribute();
        for (Component entry : List.of(
                text("digits.total", NumberText.full(sheet.total(chosen), separator)),
                text("digits.bought", NumberText.full(sheet.bought(chosen), separator)),
                text("digits.practiced", NumberText.full(sheet.practiced(chosen), separator)),
                text("digits.cost", NumberText.full(sheet.cost(chosen), separator)),
                text("digits.tp", NumberText.full(sheet.tp(), separator)))) {
            lines.addAll(font.split(entry, designWidth() - 60));
        }
        return lines;
    }

    private int visibleDigits() {
        return pick(9, 6);
    }

    private void digits(GuiGraphics graphics) {
        ScrollArt.frame(graphics, ScrollArt.Frame.PAINEL, left + 16, top + 59, designWidth() - 32, pick(174, 144));
        ScrollArt.icon(graphics, attribute().id(), left + 24, top + 66, ScrollArt.RED);
        ScrollArt.text(graphics, font, name(attribute(), false), left + 45, top + 68, designWidth() - 90, ScrollArt.INK);
        graphics.fill(left + 24, top + 87, left + designWidth() - 24, top + 88, ScrollArt.RULE);
        List<FormattedCharSequence> lines = digitLines();
        scroll = Mth.clamp(scroll, 0, Math.max(0, lines.size() - visibleDigits()));
        for (int i = 0; i < visibleDigits() && scroll + i < lines.size(); i++) {
            graphics.drawString(font, lines.get(scroll + i), left + 28, top + 94 + i * (LINE + 2), ScrollArt.BROWN, false);
        }
        action(graphics, text("tab.attributes"), true, false);
        if (lines.size() > visibleDigits()) {
            Component page = Component.literal(scroll + visibleDigits() + "/" + lines.size());
            ScrollArt.right(graphics, font, page, left + designWidth() - 28, top + pick(211, 181), ScrollArt.RED);
        }
    }

    private void list(GuiGraphics graphics) {
        List<Row> rows = rows();
        Quest focused = rows.get(focus()).quest();
        ScrollArt.text(graphics, font, view == View.MISSIONS && focused != null ? group(focused) : text(view.id()),
                left + 19, top + 60, pick(170, 110), ScrollArt.RED);
        // Nas missões, a última linha é um atalho e não entra na conta.
        long total = view == View.MISSIONS ? rows.stream().filter(row -> row.quest() != null).count() : rows.size();
        if (rows.size() > VISIBLE_ROWS && focus() < total) {
            ScrollArt.right(graphics, font, Component.literal(focus() + 1 + "/" + total), left + pick(219, 156), top + 60, ScrollArt.BROWN);
        }
        for (int i = firstRow(); i < lastRow(); i++) {
            Row row = rows.get(i);
            int color = rowFrame(graphics, i, row.icon(), row.locked());
            Component label = compact && font.width(row.name()) > 88 ? row.shortName() : row.name();
            ScrollArt.text(graphics, font, label, left + 43, rowY(i) + rowHeight() / 2 - 6, pick(150, row.locked() ? 90 : 98), color);
        }
        Row row = rows.get(focus());
        int x = left + pick(225, 162);
        ScrollArt.frame(graphics, ScrollArt.Frame.PAINEL, x, top + 58, pick(239, 142), pick(176, 146));
        if (row.quest() != null) {
            quest(graphics, row.quest(), x + 12);
            action(graphics, row.action(), onAction, row.refusal() != null);
            return;
        }
        ScrollArt.icon(graphics, row.icon(), x + 6, top + 66, ScrollArt.RED);
        ScrollArt.text(graphics, font, row.shortName(), x + 27, top + 68, pick(200, 107), ScrollArt.INK);
        graphics.fill(x + 8, top + 87, x + pick(231, 134), top + 88, ScrollArt.RULE);
        int y = top + 97;
        for (int i = 0; i < row.details().size(); i++) {
            Component detail = row.details().get(i);
            boolean reason = detail == row.refusal();
            y += wrapped(graphics, detail, x + 10, y, pick(219, 122), reason ? ScrollArt.RED : i == 0 ? ScrollArt.TEAL : ScrollArt.BROWN) + pick(8, 3);
        }
        action(graphics, row.action(), onAction, row.refusal() != null);
    }

    private static Component group(Quest quest) {
        return switch (quest.category()) {
            case STORY -> text("saga." + quest.saga());
            case TRAINING -> text("category.training");
            case OPTIONAL -> text("category.optional");
        };
    }

    private void quest(GuiGraphics graphics, Quest quest, int x) {
        int width = pick(215, 118);
        int count = ClientCampaign.log().count(quest);
        ScrollArt.text(graphics, font, ClientCampaign.text(quest, "title"), x, top + 69, width, ScrollArt.RED);
        Component place = text("place." + quest.place());
        ScrollArt.text(graphics, font, quest.saiyan() ? text("quest.place_form", place) : place, x, top + 85, width, ScrollArt.TEAL);
        wrapped(graphics, ClientCampaign.text(quest, "goal"), x, top + 102, width, ScrollArt.INK);
        ScrollArt.bar(graphics, x, top + 142, width, count / (float) quest.target());
        ScrollArt.text(graphics, font, text("quest.count", count, quest.target()), x, top + 149, 60, ScrollArt.INK);
        ScrollArt.right(graphics, font, text("quest.reward", quest.tp()), x + width, top + 149, ScrollArt.RED);
    }

    /** @return a altura ocupada */
    private int wrapped(GuiGraphics graphics, Component text, int x, int y, int width, int color) {
        List<FormattedCharSequence> lines = font.split(text, width);
        for (int i = 0; i < lines.size(); i++) {
            graphics.drawString(font, lines.get(i), x, y + i * LINE, color, false);
        }
        return lines.size() * LINE;
    }
}
