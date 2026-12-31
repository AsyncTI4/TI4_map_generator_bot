package ti4.image.playerarea;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.image.draw.ColorUtil;
import ti4.image.draw.FactionIcons;
import ti4.image.draw.ImageLabels;
import ti4.image.draw.ImageLayout;
import ti4.image.draw.ImageText;
import ti4.image.io.Fonts;
import ti4.image.io.ImageHelper;
import ti4.image.io.ImageResources;
import ti4.model.LeaderModel;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;
import ti4.model.TechnologyModel.TechnologyType;
import ti4.service.playerarea.PlayerAreaFacts;
import ti4.service.playerarea.PlayerAreaFacts.Category;
import ti4.service.playerarea.PlayerAreaFacts.Header;
import ti4.service.playerarea.PlayerAreaFacts.Item;
import ti4.service.playerarea.PlayerAreaFacts.State;

public final class PlayerAreaGlance {

    static final int ROW_HEIGHT = 76;
    private static final int ROW_GAP = 8;
    private static final int MARGIN = 16;
    private static final int LEADER_STEP = 42;
    private static final int MIN_LEADER_SLOTS = 4;
    private static final int RELICS_WIDTH = 90;
    private static final int STRATEGY_COLUMN = 320;
    private static final int TOKENS_COLUMN = 440;
    private static final int SECRETS_COLUMN = 650;
    private static final int ACTIONS_COLUMN = 725;
    private static final int PROMISSORIES_COLUMN = 800;
    private static final int TRADE_GOODS_COLUMN = 885;
    private static final int COMMODITIES_COLUMN = 960;
    private static final int FRAGMENTS_COLUMN = 1085;
    private static final int FRAGMENT_STEP = 32;
    private static final int MAX_FRAGMENT_ICONS = 3;
    private static final int STATUS_COLUMN = 1215;
    private static final int SPEAKER_WIDTH = 42;
    private static final int CAPTION_BASELINE = 66;
    private static final int VP_COLUMN = 1370;
    private static final int PLANETS_COLUMN = 1480;
    private static final int TECH_COLUMN = 1735;
    private static final int TECH_SLOT = 82;
    private static final int LEADERS_COLUMN = 2075;
    static final int WIDTH = 2 * MARGIN + LEADERS_COLUMN + MIN_LEADER_SLOTS * LEADER_STEP + 12 + RELICS_WIDTH;
    private static final List<TechnologyType> TECH_COLOURS = List.of(
            TechnologyType.PROPULSION, TechnologyType.BIOTIC, TechnologyType.CYBERNETIC, TechnologyType.WARFARE);

    private PlayerAreaGlance() {}

    public static BufferedImage appendBelow(Game game, List<Player> seats, BufferedImage overview) {
        if (seats.isEmpty()) {
            return overview;
        }
        BufferedImage strip = strip(game, seats);
        int width = Math.max(overview.getWidth(), strip.getWidth());
        int type = overview.getColorModel().hasAlpha() ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB;
        BufferedImage combined = new BufferedImage(width, overview.getHeight() + strip.getHeight(), type);
        Graphics2D g2 = combined.createGraphics();
        try {
            g2.setColor(Color.BLACK);
            g2.fillRect(0, 0, width, overview.getHeight());
            g2.setColor(DossierPaint.BACKGROUND);
            g2.fillRect(0, overview.getHeight(), width, strip.getHeight());
            g2.drawImage(overview, (width - overview.getWidth()) / 2, 0, null);
            g2.drawImage(strip, 0, overview.getHeight(), null);
        } finally {
            g2.dispose();
        }
        return combined;
    }

    static BufferedImage strip(Game game, List<Player> seats) {
        int height = 2 * MARGIN + seats.size() * ROW_HEIGHT + (seats.size() - 1) * ROW_GAP;
        int leaderSlots = Math.max(
                MIN_LEADER_SLOTS,
                seats.stream().mapToInt(seat -> seat.getLeaders().size()).max().orElse(0));
        int rowWidth = relicsColumn(leaderSlots) + RELICS_WIDTH;
        int width = rowWidth + 2 * MARGIN;
        BufferedImage strip = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = strip.createGraphics();
        try {
            DossierPaint.smooth(g2);
            g2.setColor(DossierPaint.BACKGROUND);
            g2.fillRect(0, 0, width, height);
            int y = MARGIN;
            for (Player seat : seats) {
                drawRow(g2, game, seat, MARGIN, y, rowWidth, leaderSlots);
                y += ROW_HEIGHT + ROW_GAP;
            }
        } finally {
            g2.dispose();
        }
        return strip;
    }

    private static int relicsColumn(int leaderSlots) {
        return LEADERS_COLUMN + leaderSlots * LEADER_STEP + 12;
    }

    private static void drawRow(Graphics2D g2, Game game, Player seat, int x, int y, int width, int leaderSlots) {
        PlayerAreaFacts facts = PlayerAreaFacts.of(game, seat, PlayerAreaFacts.NOTHING_HIDDEN);
        Header header = facts.header();
        Color main = ColorUtil.getPlayerMainColor(seat);
        g2.setColor(DossierPaint.PANEL);
        g2.fillRoundRect(x, y, width, ROW_HEIGHT, 14, 14);
        g2.setColor(DossierPaint.withAlpha(main, 200));
        g2.setStroke(new BasicStroke(2f));
        g2.drawRoundRect(x, y, width, ROW_HEIGHT, 14, 14);
        g2.fillRoundRect(x, y, 8, ROW_HEIGHT, 8, 8);
        FactionIcons.draw(g2, seat, x + 18, y + 8, 60, 60);
        SupportedLanguage language = Lang.of(game);
        drawName(g2, game, seat, language, x + 90, y);

        stat(
                g2,
                x + STRATEGY_COLUMN,
                y,
                strategyCards(seat, header),
                "",
                Msg.of("image.dossier.strategyShort").build(language));
        int tokensEnd = stat(
                g2,
                x + TOKENS_COLUMN,
                y,
                header.tactics() + "/" + header.fleet() + "/" + header.strategy(),
                "",
                Msg.of("image.supply.tokenPools").build(language));
        reinforcements(g2, seat, header, tokensEnd + 12, y);
        iconCount(g2, x + SECRETS_COLUMN, y, "SecretObjective", String.valueOf(header.secrets()));
        iconCount(g2, x + ACTIONS_COLUMN, y, "ActionCard", String.valueOf(header.actionCards()));
        boolean promissoriesShown = header.promissories() != Header.NOT_SHOWN;
        if (promissoriesShown) {
            iconCount(g2, x + PROMISSORIES_COLUMN, y, "PN", String.valueOf(header.promissories()));
        }
        DossierPaint.caption(
                g2,
                (promissoriesShown ? Msg.of("image.dossier.handShort") : Msg.of("image.glance.hand")).build(language),
                x + SECRETS_COLUMN,
                y + CAPTION_BASELINE);
        iconCount(g2, x + TRADE_GOODS_COLUMN, y, "tg", String.valueOf(header.tradeGoods()));
        iconCount(g2, x + COMMODITIES_COLUMN, y, "comm", header.commodities() + "/" + header.commodityLimit());
        DossierPaint.caption(
                g2, Msg.of("image.glance.trade").build(language), x + TRADE_GOODS_COLUMN, y + CAPTION_BASELINE);
        fragments(g2, header.fragments(), x + FRAGMENTS_COLUMN, y);
        DossierPaint.caption(
                g2, Msg.of("image.dossier.fragments").build(language), x + FRAGMENTS_COLUMN, y + CAPTION_BASELINE);
        status(g2, language, x + STATUS_COLUMN, y, seat, header);
        stat(
                g2,
                x + VP_COLUMN,
                y,
                String.valueOf(header.victoryPoints()),
                "/" + header.victoryGoal(),
                ImageLabels.victoryPoints(language));
        planetBars(g2, language, facts, x + PLANETS_COLUMN, y);
        techCounts(g2, game, facts, x + TECH_COLUMN, y);
        DossierPaint.caption(g2, Msg.of("image.glance.tech").build(language), x + TECH_COLUMN, y + CAPTION_BASELINE);
        leaders(
                g2,
                facts.in(Category.LEADERS).stream()
                        .filter(item -> item.kind() == PlayerAreaFacts.Kind.LEADER)
                        .toList(),
                x + LEADERS_COLUMN,
                y);
        DossierPaint.caption(
                g2, Msg.of("image.dossier.leaders").build(language), x + LEADERS_COLUMN, y + CAPTION_BASELINE);
        long relics = facts.in(Category.CARDS).stream()
                .filter(item -> item.kind() == PlayerAreaFacts.Kind.RELIC)
                .count();
        iconCount(g2, x + relicsColumn(leaderSlots), y, "RelicCard", String.valueOf(relics));
        DossierPaint.caption(
                g2, Msg.of("image.glance.relics").build(language), x + relicsColumn(leaderSlots), y + CAPTION_BASELINE);
    }

    private static void drawName(Graphics2D g2, Game game, Player seat, SupportedLanguage language, int x, int y) {
        String faction = seat.getFactionModel() == null
                ? seat.getFaction()
                : ImageLabels.factionShortName(seat, seat.getFactionModel().getShortName(), language);
        String name = game.hideUserNames() ? faction : PlayerNames.discordName(game, seat, seat.getUserID());
        g2.setFont(Fonts.ti(22));
        g2.setColor(DossierPaint.TEXT);
        ImageText.drawString(g2, DossierPaint.fit(g2.getFontMetrics(), name.toUpperCase(Locale.ROOT), 215), x, y + 34);
        String colourName = seat.getColorDisplayName();
        String details = game.hideUserNames() ? colourName : faction + " · " + colourName;
        g2.setFont(Fonts.ti(13));
        g2.setColor(DossierPaint.MUTED);
        ImageText.drawString(
                g2, DossierPaint.fit(g2.getFontMetrics(), details.toUpperCase(Locale.ROOT), 215), x, y + 56);
    }

    private static String strategyCards(Player seat, Header header) {
        List<String> shown = new ArrayList<>();
        if (seat.hasTheZeroToken()) shown.add("0");
        if (seat.hasAbility("patience")) shown.add("9");
        header.strategyCards().forEach(card -> shown.add(String.valueOf(card)));
        return shown.isEmpty() ? "-" : String.join(" ", shown);
    }

    private static int stat(Graphics2D g2, int x, int y, String value, String suffix, String caption) {
        int end = DossierPaint.text(g2, value, 30, DossierPaint.TEXT, x, y + 44);
        if (!suffix.isEmpty()) {
            end = DossierPaint.text(g2, suffix, 16, DossierPaint.MUTED, end + 2, y + 44);
        }
        DossierPaint.caption(g2, caption, x, y + CAPTION_BASELINE);
        return end;
    }

    private static void reinforcements(Graphics2D g2, Player seat, Header header, int x, int y) {
        BufferedImage token =
                ImageHelper.readScaled(ImageResources.commandToken(Mapper.getCCID(seat.getColor())), 26, 26);
        int cursor = x + EmojiImages.draw(g2, token, x, y + 22, false) + 4;
        int tokens = header.tokensInReinforcements();
        Color colour = tokens <= 0 ? DossierPaint.WARNING : DossierPaint.TEXT;
        DossierPaint.text(g2, String.valueOf(tokens), 22, colour, cursor, y + 44);
    }

    private static void fragments(Graphics2D g2, List<String> fragments, int x, int y) {
        if (fragments.isEmpty()) {
            DossierPaint.text(g2, "-", 24, DossierPaint.DIM, x, y + 44);
            return;
        }
        int cursor = x;
        for (String fragment : fragments.stream().limit(MAX_FRAGMENT_ICONS).toList()) {
            EmojiImages.draw(g2, EmojiImages.get(DossierPaint.fragmentIcon(fragment), 28), cursor, y + 22, false);
            cursor += FRAGMENT_STEP;
        }
        if (fragments.size() > MAX_FRAGMENT_ICONS) {
            DossierPaint.text(
                    g2, "+" + (fragments.size() - MAX_FRAGMENT_ICONS), 16, DossierPaint.MUTED, cursor, y + 44);
        }
    }

    private static void status(Graphics2D g2, SupportedLanguage language, int x, int y, Player seat, Header header) {
        int cursor = x;
        if (header.speaker()) {
            EmojiImages.draw(g2, EmojiImages.speakerToken(language, 34), cursor, y + 16, false);
            cursor += SPEAKER_WIDTH;
        }
        if (seat.isEliminated() || seat.isDummy() || seat.isNpc()) {
            pill(g2, language, seatLabel(language, seat), DossierPaint.WARNING, cursor, y);
        } else if (header.active()) {
            pill(g2, language, ImageLabels.active(language), DossierPaint.READY, cursor, y);
        } else if (header.passed()) {
            pill(g2, language, ImageLabels.passed(language), DossierPaint.MUTED, cursor, y);
        } else if (cursor == x) {
            DossierPaint.text(g2, "-", 24, DossierPaint.DIM, x, y + 44);
        }
        if (header.needsToFollow().isEmpty()) {
            DossierPaint.caption(g2, Msg.of("image.dossier.status").build(language), x, y + CAPTION_BASELINE);
            return;
        }
        String follow = Msg.of("image.dossier.follow")
                .with(
                        "cards",
                        String.join(
                                " ",
                                header.needsToFollow().stream()
                                        .map(String::valueOf)
                                        .toList()))
                .build(language);
        int maxWidth = VP_COLUMN - STATUS_COLUMN - 12;
        int size = DossierPaint.width(g2, follow, 14) <= maxWidth ? 14 : 11;
        g2.setFont(Fonts.ti(size));
        String fitted = DossierPaint.fit(g2.getFontMetrics(), follow, maxWidth);
        DossierPaint.text(g2, fitted, size, DossierPaint.WARNING, x, y + CAPTION_BASELINE);
    }

    private static String seatLabel(SupportedLanguage language, Player seat) {
        if (seat.isEliminated()) return ImageLabels.out(language);
        return seat.isDummy() ? ImageLabels.dummy(language) : ImageLabels.npc(language);
    }

    private static void pill(Graphics2D g2, SupportedLanguage language, String label, Color colour, int x, int y) {
        g2.setColor(DossierPaint.withAlpha(colour, 40));
        int width = ImageLayout.atLeast(language, 84, g2, Fonts.ti(16), label, 24);
        g2.fillRoundRect(x, y + 22, width, 30, 15, 15);
        DossierPaint.text(g2, label, 16, colour, x + 12, y + 43);
    }

    private static void iconCount(Graphics2D g2, int x, int y, String icon, String value) {
        EmojiImages.draw(g2, EmojiImages.get(icon, 30), x, y + 20, false);
        DossierPaint.text(g2, value, 24, DossierPaint.TEXT, x + 35, y + 44);
    }

    private static void planetBars(Graphics2D g2, SupportedLanguage language, PlayerAreaFacts facts, int x, int y) {
        List<Item> planets = facts.in(Category.PLANETS);
        int readyResources = planets.stream()
                .filter(p -> !p.isSpent())
                .mapToInt(Item::resources)
                .sum();
        int readyInfluence = planets.stream()
                .filter(p -> !p.isSpent())
                .mapToInt(Item::influence)
                .sum();
        int resources = planets.stream().mapToInt(Item::resources).sum();
        int influence = planets.stream().mapToInt(Item::influence).sum();
        bar(
                g2,
                x,
                y + 18,
                Msg.of("image.glance.resources").build(language),
                readyResources,
                resources,
                DossierPaint.RESOURCES);
        bar(
                g2,
                x,
                y + 44,
                Msg.of("image.glance.influence").build(language),
                readyInfluence,
                influence,
                DossierPaint.INFLUENCE);
    }

    private static void bar(Graphics2D g2, int x, int y, String label, int ready, int total, Color colour) {
        DossierPaint.text(g2, label, 12, colour, x, y + 12);
        int barX = x + 36;
        int barWidth = 140;
        g2.setColor(DossierPaint.CHIP);
        g2.fillRoundRect(barX, y, barWidth, 14, 7, 7);
        if (total > 0) {
            g2.setColor(colour);
            g2.fillRoundRect(barX, y, barWidth * Math.min(ready, total) / total, 14, 7, 7);
        }
        DossierPaint.text(g2, ready + "/" + total, 14, DossierPaint.TEXT, barX + barWidth + 8, y + 13);
    }

    private static void techCounts(Graphics2D g2, Game game, PlayerAreaFacts facts, int x, int y) {
        for (int slot = 0; slot < TECH_COLOURS.size(); slot++) {
            TechnologyType type = TECH_COLOURS.get(slot);
            int left = x + slot * TECH_SLOT;
            List<Item> ofType = facts.in(Category.TECH).stream()
                    .filter(item -> item.kind() == PlayerAreaFacts.Kind.TECH && item.state() != State.PURGED)
                    .filter(item -> {
                        TechnologyModel model = Mapper.getTech(item.id());
                        return model != null && DossierPaint.techType(game, model) == type;
                    })
                    .toList();
            long ready = ofType.stream().filter(item -> !item.isSpent()).count();
            String icon = switch (type) {
                case PROPULSION -> "PropulsionTech";
                case BIOTIC -> "BioticTech";
                case CYBERNETIC -> "CyberneticTech";
                default -> "WarfareTech";
            };
            EmojiImages.draw(g2, EmojiImages.get(icon, 26), left, y + 24, ofType.isEmpty());
            Color colour = ofType.isEmpty() ? DossierPaint.DIM : DossierPaint.TEXT;
            DossierPaint.text(g2, ready + "/" + ofType.size(), 18, colour, left + 30, y + 44);
        }
    }

    private static void leaders(Graphics2D g2, List<Item> leaders, int x, int y) {
        int cursor = x;
        for (Item leader : leaders) {
            RoundRectangle2D box = DossierPaint.roundRect(cursor, y + 14, 36, 38, 8);
            g2.setColor(leader.isSpent() ? DossierPaint.CHIP_SPENT : DossierPaint.CHIP);
            g2.fill(box);
            switch (leader.state()) {
                case EXHAUSTED -> DossierPaint.hatch(g2, box);
                case LOCKED -> DossierPaint.lockedOutline(g2, box);
                case ACTIVE -> DossierPaint.glow(g2, box);
                default -> {
                    g2.setStroke(new BasicStroke(1.5f));
                    g2.setColor(DossierPaint.EDGE);
                    g2.draw(box);
                }
            }
            Color colour = leader.state() == State.ACTIVE
                    ? DossierPaint.ACTIVE
                    : leader.isSpent() ? DossierPaint.DIM : DossierPaint.TEXT;
            String letter = leaderLetter(leader);
            g2.setFont(Fonts.ti(20));
            g2.setColor(colour);
            ImageText.drawString(g2, letter, cursor + (36 - ImageText.stringWidth(g2, letter)) / 2, y + 41);
            cursor += LEADER_STEP;
        }
    }

    private static String leaderLetter(Item leader) {
        LeaderModel model = Mapper.getLeader(leader.id());
        String type = model == null || model.getType() == null ? "?" : model.getType();
        return type.isEmpty() ? "?" : type.substring(0, 1).toUpperCase(Locale.ROOT);
    }
}
