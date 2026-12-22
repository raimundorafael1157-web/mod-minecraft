package br.modminecraft.client.screen.rpg;

import br.modminecraft.campaign.Campaign;
import br.modminecraft.campaign.Quest;
import br.modminecraft.campaign.QuestBook;
import br.modminecraft.campaign.QuestEvent;
import br.modminecraft.campaign.QuestLog;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/** Conversa com o anfitrião de um local, na parte de baixo da tela. */
final class DialogueScreen extends ScrollBase {
    private static final int OPEN_MS = 80;
    private static final int VISIBLE = 3;
    private static final int ROW_STEP = 22;
    private static final int LINE = 10;
    private static final int MAX_LINES = 3;

    /** @param quest missão da resposta, ou nulo em Sair */
    private record Answer(String icon, Component label, Quest quest, Runnable run) {}

    private final String place;
    private int focus;

    DialogueScreen(String place) {
        super(text("host." + place));
        this.place = place;
    }

    @Override
    protected void init() {
        super.init();
        top = height - designHeight();
    }

    private List<Answer> answers() {
        QuestLog log = ClientCampaign.log();
        List<Answer> open = new ArrayList<>();
        List<Answer> practice = new ArrayList<>();
        for (Quest quest : QuestBook.all()) {
            if (!quest.place().equals(place)) {
                continue;
            }
            Component name = ClientCampaign.text(quest, "title");
            boolean inspect = quest.event() == QuestEvent.INSPECT;
            switch (log.state(quest)) {
                case AVAILABLE -> open.add(new Answer("missao", text("quest.accept", name), quest,
                        () -> ClientCampaign.send(Campaign.Request.ACCEPT, quest.id())));
                case ACCEPTED -> open.add(inspect
                        ? new Answer("destino", text("quest.look", name), quest, this::onClose)
                        : new Answer("treino", text("quest.train", name), quest, () -> start(quest)));
                case DONE -> {
                    if (!inspect) {
                        practice.add(new Answer("aceito", text("quest.practice", name), quest, () -> start(quest)));
                    }
                }
                case LOCKED -> { }
            }
        }
        open.addAll(practice);
        open.add(new Answer("dialogo", text("leave"), null, this::onClose));
        return open;
    }

    private void start(Quest quest) {
        ClientCampaign.send(Campaign.Request.START, quest.id());
        onClose();
    }

    @Override
    protected void move(int dx, int dy) {
        focus = Mth.clamp(focus + dy, 0, answers().size() - 1);
    }

    @Override
    protected void switchGroup(int step) {}

    @Override
    protected boolean hasGroups() {
        return false;
    }

    @Override
    protected void confirm() {
        List<Answer> answers = answers();
        accept();
        answers.get(Math.min(focus, answers.size() - 1)).run().run();
    }

    @Override
    protected void back() {
        onClose();
    }

    private int first(int count) {
        return Mth.clamp(focus - VISIBLE + 1, 0, Math.max(0, count - VISIBLE));
    }

    private int rowY(int slot) {
        return top + pick(169, 139) + ROW_STEP * slot;
    }

    private int rowAt(double x, double y) {
        int count = answers().size();
        for (int slot = 0; slot < Math.min(VISIBLE, count); slot++) {
            if (inside(x, y, left + 18, rowY(slot), pick(444, 284), 20)) {
                return first(count) + slot;
            }
        }
        return -1;
    }

    @Override
    public void mouseMoved(double x, double y) {
        super.mouseMoved(x, y);
        int row = rowAt(x, y);
        if (row >= 0) {
            focus = row;
        }
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        int row = rowAt(x, y);
        if (button != 0 || row < 0) {
            return false;
        }
        focus = row;
        confirm();
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        move(0, delta > 0 ? -1 : 1);
        return true;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        beginFade(graphics, OPEN_MS, 20);
        List<Answer> answers = answers();
        focus = Math.min(focus, answers.size() - 1);
        int y = top + pick(103, 73);
        ScrollArt.frame(graphics, ScrollArt.Frame.PERGAMINHO, left + 5, y, pick(470, 310), 140);
        ScrollArt.icon(graphics, "mestre", left + 20, y + 12, ScrollArt.RED);
        ScrollArt.text(graphics, font, title, left + 42, y + 12, pick(200, 120), ScrollArt.RED);
        speech(graphics, answers.get(focus).quest(), y);
        int first = first(answers.size());
        for (int slot = 0; slot < Math.min(VISIBLE, answers.size()); slot++) {
            row(graphics, answers.get(first + slot), rowY(slot), first + slot == focus);
        }
        graphics.fill(left, top + pick(247, 217), left + designWidth(), top + designHeight(), 0xB0000000 | ScrollArt.DARK & 0xFFFFFF);
        hints(graphics, text("hint.choose"), answers.size() > VISIBLE ? Component.literal(focus + 1 + "/" + answers.size()) : null);
        endFade(graphics);
    }

    private void speech(GuiGraphics graphics, Quest quest, int y) {
        int width = pick(436, 278);
        if (quest == null) {
            ScrollArt.text(graphics, font, text("place." + place), left + 20, y + 31, width, ScrollArt.INK);
            return;
        }
        ScrollArt.right(graphics, font, text("quest.count", ClientCampaign.log().count(quest), quest.target()), left + pick(460, 300), y + 12, ScrollArt.TEAL);
        List<FormattedCharSequence> lines = new ArrayList<>(font.split(text("quest.quote", ClientCampaign.text(quest, "intro")), width));
        int spoken = Math.min(lines.size(), MAX_LINES - 1);
        for (int i = 0; i < spoken; i++) {
            graphics.drawString(font, lines.get(i), left + 20, y + 28 + i * LINE, ScrollArt.INK, false);
        }
        ScrollArt.text(graphics, font, ClientCampaign.text(quest, "goal"), left + 20, y + 30 + spoken * LINE, width, ScrollArt.BROWN);
    }

    private void row(GuiGraphics graphics, Answer answer, int y, boolean focused) {
        int width = pick(444, 284);
        ScrollArt.frame(graphics, focused ? isPressed() ? ScrollArt.Frame.BOTAO_PRESSIONADO : ScrollArt.Frame.BOTAO_FOCO
                : ScrollArt.Frame.LINHA, left + 18, y, width, 20);
        ScrollArt.icon(graphics, answer.icon(), left + 26, y + 2, focused ? ScrollArt.CREAM : ScrollArt.RED);
        ScrollArt.text(graphics, font, answer.label(), left + 45, y + 4, width - 50, focused ? ScrollArt.CREAM : ScrollArt.INK);
        if (focused) {
            ScrollArt.text(graphics, font, Component.literal(">"), left + 18 + width - 14, y + 4, 10, ScrollArt.CREAM);
        }
    }
}
