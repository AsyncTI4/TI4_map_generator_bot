package ti4.image.playerarea;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.image.draw.ColorUtil;
import ti4.image.draw.FactionIcons;
import ti4.image.io.Fonts;
import ti4.image.io.ImageHelper;
import ti4.image.io.ImageResources;
import ti4.model.BreakthroughModel;
import ti4.model.ColorModel;
import ti4.model.LeaderModel;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.model.TechnologyModel;
import ti4.model.TechnologyModel.TechnologyType;
import ti4.model.UnitModel;
import ti4.service.playerarea.PlayerAreaFacts;
import ti4.service.playerarea.PlayerAreaFacts.Category;
import ti4.service.playerarea.PlayerAreaFacts.Header;
import ti4.service.playerarea.PlayerAreaFacts.Item;
import ti4.service.playerarea.PlayerAreaFacts.State;
import ti4.settings.users.PlayerAreaStyle;

final class Dossier {

    static final int MIN_WIDTH = 1400;
    private static final int PAD = 14;
    private static final int GAP = 16;
    private static final int ICON = 28;
    private static final int SMALL_ICON = 24;
    private static final int TEXT_SIZE = 19;
    private static final int HEADER_HEIGHT = 32;
    private static final int UNIT_ROW = 40;
    private static final int UNIT_CELL_MIN = 58;
    private static final int FOOTER_LINE = 28;
    private static final int TECH_SUB_COLUMN_MIN = 150;
    private static final int PLANET_SUB_COLUMN_MIN = 165;
    private static final int PLANET_THIRD_COLUMN_ROWS = 10;
    private static final double PLANET_WIDE_WEIGHT = 4.2;
    private static final int IDENTITY_WIDTH = 320;
    private static final List<Integer> GROUP_WIDTHS = List.of(180, 250, 240, 210, 140, 150, 110);
    private static final List<String> GROUP_CAPTIONS = List.of(
            "STRATEGY CARD",
            "COMMAND TOKENS T/F/S · SUPPLY",
            "SECRETS · ACTIONS · PROMISSORIES",
            "TRADE GOODS · COMMODITIES",
            "FRAGMENTS",
            "STATUS",
            "VICTORY POINTS");
    private static final String VOLTRON_ALIAS = "naaz_voltron";
    private static final String VOLTRON_DECAL = "Voltron.png";
    private static final int FLEET_TABLE_HEIGHT = 92;
    private static final int FLEET_ICON_COLUMN = 24;
    private static final int FLEET_EDGE = 8;
    private static final int FLEET_ROW = 24;
    private static final int FRAGMENT_STEP = 34;
    private static final Map<String, String> SKIP_ICONS = Map.of(
            "biotic", "BioticTech",
            "cybernetic", "CyberneticTech",
            "propulsion", "PropulsionTech",
            "warfare", "WarfareTech",
            "unitskip", "UnitTechSkip",
            "nonunitskip", "NonUnitTechSkip");
    private static final int FLEET_GAP = 14;
    private static final List<Double> WEIGHTS = List.of(3.0, 1.4, 2.6, 1.4, 1.4, 1.2);
    private static final int COLUMNS = WEIGHTS.size();

    private final Game game;
    private final Player player;
    private final PlayerAreaFacts facts;
    private final PlayerAreaStyle style;
    private final int width;
    private final int[] columnWidths = new int[COLUMNS];
    private final List<List<String>> abilityLines;
    private final int barHeight;
    private final int dividerGap;
    private final List<Slot> topSlots;
    private final int topHeight;
    private final int rowHeight;
    private final int planetColumns;
    private final int listHeight;
    private final DossierExtras extras;

    private record Slot(int group, int row, int left, int width) {}

    private Dossier(PlayerAreaContext ctx, Player player, PlayerAreaStyle style, int width) {
        this.game = ctx.game();
        this.player = player;
        this.facts = PlayerAreaFacts.of(game, player, owner -> ctx.hidesStatsInArea(player, owner));
        this.style = style;
        this.width = width;
        this.barHeight = style == PlayerAreaStyle.EMOJI ? 78 : 100;
        this.dividerGap = style == PlayerAreaStyle.EMOJI ? 10 : 22;
        this.topSlots = layoutTopBar();
        this.topHeight = (topSlots.getLast().row() + 1) * barHeight;
        this.rowHeight = style == PlayerAreaStyle.DRAWN ? 42 : 36;
        int inner = width - 2 * PAD - (COLUMNS - 1) * GAP;
        boolean widePlanets = needsThirdPlanetColumn() && fitsThirdPlanetColumn(inner);
        this.planetColumns = widePlanets ? 3 : 2;
        List<Double> weights = widePlanets ? withWidePlanets() : WEIGHTS;
        double total = weights.stream().mapToDouble(Double::doubleValue).sum();
        for (int column = 0; column < COLUMNS; column++) {
            columnWidths[column] = (int) (inner * weights.get(column) / total);
        }
        this.listHeight = listHeight();
        this.abilityLines = abilityLines(ctx.g2());
        this.extras = player.isEliminated()
                ? DossierExtras.of(ctx, player, style, 0)
                : DossierExtras.of(ctx, player, style, width - 2 * PAD);
    }

    static Dossier of(PlayerAreaContext ctx, Player player, PlayerAreaStyle style, int width) {
        return new Dossier(ctx, player, style, width);
    }

    int height() {
        if (player.isEliminated()) {
            return topHeight + 8;
        }
        return footerTop() + footerHeight() + PAD / 2;
    }

    private int extrasTop() {
        return topHeight + 12 + HEADER_HEIGHT + listHeight + 12;
    }

    private int footerTop() {
        return extras.height() == 0 ? extrasTop() : extrasTop() + 12 + extras.height() + 12;
    }

    private int footerHeight() {
        return abilityLines.isEmpty() ? 0 : 16 + abilityLines.size() * FOOTER_LINE;
    }

    private int secretsColumnHeight() {
        return facts.in(Category.SECRETS).size() * rowHeight + FLEET_GAP + FLEET_TABLE_HEIGHT;
    }

    private boolean needsThirdPlanetColumn() {
        return Math.max(ready(Category.PLANETS).size(), spent(Category.PLANETS).size()) > PLANET_THIRD_COLUMN_ROWS;
    }

    private static boolean fitsThirdPlanetColumn(int inner) {
        double total =
                withWidePlanets().stream().mapToDouble(Double::doubleValue).sum();
        return inner * PLANET_WIDE_WEIGHT / total / 3 >= PLANET_SUB_COLUMN_MIN;
    }

    private static List<Double> withWidePlanets() {
        List<Double> weights = new ArrayList<>(WEIGHTS);
        weights.set(0, PLANET_WIDE_WEIGHT);
        return List.copyOf(weights);
    }

    private int planetRows() {
        int ready = ready(Category.PLANETS).size();
        int spent = spent(Category.PLANETS).size();
        if (planetColumns == 3) {
            return Math.max(ceilDiv(Math.max(ready, spent), 2), Math.min(ready, spent));
        }
        return Math.max(ready, spent);
    }

    private int techColumns() {
        return Math.clamp(columnWidths[2] / TECH_SUB_COLUMN_MIN, 1, 2);
    }

    private int unitColumns() {
        return Math.clamp(columnWidths[5] / UNIT_CELL_MIN, 2, 3);
    }

    private List<Slot> layoutTopBar() {
        int available = width - 2 * PAD;
        List<Slot> slots = new ArrayList<>();
        List<Integer> rowGroups = new ArrayList<>();
        int row = 0;
        int start = IDENTITY_WIDTH + dividerGap;
        int used = start;
        for (int group = 0; group < GROUP_WIDTHS.size(); group++) {
            int needed = (rowGroups.isEmpty() ? 0 : dividerGap) + GROUP_WIDTHS.get(group);
            if (!rowGroups.isEmpty() && used + needed > available) {
                placeRow(slots, row, start, rowGroups, available);
                row++;
                start = 0;
                used = 0;
                rowGroups = new ArrayList<>();
                needed = GROUP_WIDTHS.get(group);
            }
            rowGroups.add(group);
            used += needed;
        }
        placeRow(slots, row, start, rowGroups, available);
        return List.copyOf(slots);
    }

    private void placeRow(List<Slot> slots, int row, int start, List<Integer> groups, int available) {
        int natural = groups.stream().mapToInt(GROUP_WIDTHS::get).sum() + (groups.size() - 1) * dividerGap;
        int extra = row > 0 ? 0 : Math.max(0, (available - start - natural) / groups.size());
        int left = start;
        for (int group : groups) {
            int groupWidth = GROUP_WIDTHS.get(group) + extra;
            slots.add(new Slot(group, row, left, groupWidth));
            left += groupWidth + dividerGap;
        }
    }

    private int listHeight() {
        int techRows = ceilDiv(facts.in(Category.TECH).size(), techColumns());
        int planetRows = planetRows() + 1;
        int leaderRows = facts.in(Category.LEADERS).size();
        int cardRows = facts.in(Category.CARDS).size();
        int rows = Math.max(Math.max(techRows, planetRows), Math.max(leaderRows, cardRows));
        return Math.max(Math.max(Math.max(1, rows) * rowHeight, secretsColumnHeight()), unitGridHeight());
    }

    private static int ceilDiv(int value, int divisor) {
        return (value + divisor - 1) / divisor;
    }

    private List<Item> ready(Category category) {
        return facts.in(category).stream().filter(item -> !item.isSpent()).toList();
    }

    private List<Item> spent(Category category) {
        return facts.in(category).stream().filter(Item::isSpent).toList();
    }

    private List<List<String>> abilityLines(Graphics2D measuring) {
        List<Item> abilities = facts.in(Category.ABILITIES);
        List<List<String>> lines = new ArrayList<>();
        if (abilities.isEmpty()) {
            return lines;
        }
        measuring.setFont(Fonts.ti(17));
        FontMetrics metrics = measuring.getFontMetrics();
        int available = width - 2 * PAD - 130;
        List<String> line = new ArrayList<>();
        int used = 0;
        for (Item ability : abilities) {
            String token = ability.name().toUpperCase(Locale.ROOT);
            int tokenWidth = metrics.stringWidth(token) + metrics.stringWidth("  ·  ");
            if (!line.isEmpty() && used + tokenWidth > available) {
                lines.add(line);
                line = new ArrayList<>();
                used = 0;
            }
            line.add(ability.id());
            used += tokenWidth;
        }
        lines.add(line);
        return lines;
    }

    void draw(Graphics2D g2, int x, int y) {
        int height = height();
        drawFrame(g2, x, y, height);
        drawTopBar(g2, x, y);
        if (player.isEliminated()) {
            return;
        }
        int bodyTop = y + topHeight + 12;
        g2.setColor(DossierPaint.EDGE);
        g2.drawLine(x + PAD, y + topHeight, x + width - PAD, y + topHeight);
        drawBody(g2, x + PAD, bodyTop);
        if (extras.height() > 0) {
            g2.setColor(DossierPaint.EDGE);
            g2.drawLine(x + PAD, y + extrasTop(), x + width - PAD, y + extrasTop());
            extras.draw(g2, x + PAD, y + extrasTop() + 12);
        }
        drawFooter(g2, x, y + footerTop());
    }

    private void drawFrame(Graphics2D g2, int x, int y, int height) {
        Color main = ColorUtil.getPlayerMainColor(player);
        g2.setColor(DossierPaint.BACKGROUND);
        g2.fillRect(x, y, width, height);
        if (style == PlayerAreaStyle.DRAWN) {
            g2.setColor(DossierPaint.withAlpha(main, 200));
            g2.setStroke(new BasicStroke(3f));
            g2.drawRoundRect(x + 2, y + 2, width - 4, height - 4, 22, 22);
        } else {
            g2.setColor(main);
            g2.setStroke(new BasicStroke(2f));
            g2.drawRect(x + 1, y + 1, width - 3, height - 3);
        }
    }

    private void drawTopBar(Graphics2D g2, int x, int y) {
        Header header = facts.header();
        boolean captions = style != PlayerAreaStyle.EMOJI;
        int base = y + (captions ? 72 : 52);
        int iconSize = captions ? 60 : 48;
        FactionIcons.draw(g2, player, x + PAD, y + (captions ? 18 : 14), iconSize, iconSize);
        int nameX = x + PAD + iconSize + 12;
        drawIdentity(g2, nameX, y + (captions ? 42 : 34));

        if (style != PlayerAreaStyle.EMOJI) {
            DossierPaint.divider(g2, x + PAD + IDENTITY_WIDTH, y + 14, y + barHeight - 14);
        }
        for (int index = 0; index < topSlots.size(); index++) {
            Slot slot = topSlots.get(index);
            int rowTop = y + slot.row() * barHeight;
            int left = x + PAD + slot.left();
            drawGroup(g2, header, slot, left, rowTop, captions);
            boolean lastInRow =
                    index == topSlots.size() - 1 || topSlots.get(index + 1).row() != slot.row();
            if (!lastInRow && style != PlayerAreaStyle.EMOJI) {
                DossierPaint.divider(g2, left + slot.width(), rowTop + 14, rowTop + barHeight - 14);
            }
        }
    }

    private void drawGroup(Graphics2D g2, Header header, Slot slot, int left, int rowTop, boolean captions) {
        if (style == PlayerAreaStyle.DRAWN) {
            g2.setColor(DossierPaint.CHIP);
            g2.fillRoundRect(left - 8, rowTop + 10, slot.width() - 6, barHeight - 20, 14, 14);
        }
        drawCaption(g2, captions, GROUP_CAPTIONS.get(slot.group()), left, rowTop);
        int base = rowTop + (captions ? 72 : 52);
        switch (slot.group()) {
            case 0 -> drawStrategyCards(g2, header, left, base, slot.width() - 10);
            case 1 -> drawCommandTokens(g2, header, left, base);
            case 2 -> drawHand(g2, header, left, base);
            case 3 -> {
                int next = iconValue(g2, left, base, "tg", header.tradeGoods(), "", DossierPaint.TRADE_GOODS);
                iconValue(
                        g2,
                        next + 18,
                        base,
                        "comm",
                        header.commodities(),
                        "/ " + header.commodityLimit(),
                        DossierPaint.TEXT);
            }
            case 4 -> drawFragments(g2, header.fragments(), left, base, slot.width() - 4);
            case 5 -> drawStatus(g2, header, left, base);
            default -> {
                int end = DossierPaint.text(
                        g2, String.valueOf(header.victoryPoints()), 40, DossierPaint.TEXT, left, base);
                DossierPaint.text(g2, "/" + header.victoryGoal(), 18, DossierPaint.MUTED, end + 4, base);
            }
        }
    }

    private void drawCommandTokens(Graphics2D g2, Header header, int left, int base) {
        String tokens = header.tactics() + " / " + header.fleet() + " / " + header.strategy();
        int end = DossierPaint.text(g2, tokens, 30, DossierPaint.TEXT, left, base);
        if (header.extraFleetSupply() > 0) {
            end = DossierPaint.text(g2, "+" + header.extraFleetSupply() + " FS", 14, DossierPaint.MUTED, end + 6, base);
        }
        drawReinforcementTokens(g2, end + 14, base);
    }

    private void drawHand(Graphics2D g2, Header header, int left, int base) {
        int next = iconValue(g2, left, base, "SecretObjective", header.secrets(), "", DossierPaint.TEXT);
        next = iconValue(g2, next + 18, base, "ActionCard", header.actionCards(), "", DossierPaint.TEXT);
        if (header.promissories() != Header.NOT_SHOWN) {
            next = iconValue(g2, next + 18, base, "PN", header.promissories(), "", DossierPaint.TEXT);
        }
        if (header.hydromorphicCards() != Header.NOT_SHOWN) {
            iconValue(g2, next + 18, base, "HydromorphicCard", header.hydromorphicCards(), "", DossierPaint.TEXT);
        }
    }

    private void drawIdentity(Graphics2D g2, int x, int baseline) {
        String name = game.hideUserNames()
                ? PlayerNames.factionDisplayName(player)
                : PlayerNames.discordName(game, player, player.getUserID());
        g2.setFont(Fonts.ti(26));
        g2.setColor(DossierPaint.TEXT);
        g2.drawString(DossierPaint.fit(g2.getFontMetrics(), name.toUpperCase(Locale.ROOT), 240), x, baseline);
        String faction = player.getFactionModel() == null
                ? player.getFaction()
                : player.getFactionModel().getFactionName();
        g2.setFont(Fonts.ti(14));
        g2.setColor(DossierPaint.MUTED);
        g2.drawString(DossierPaint.fit(g2.getFontMetrics(), faction.toUpperCase(Locale.ROOT), 240), x, baseline + 20);
        ColorModel colour = Mapper.getColor(player.getColor());
        g2.setColor(ColorUtil.getPlayerMainColor(player));
        g2.fillOval(x, baseline + 28, 12, 12);
        g2.setColor(DossierPaint.MUTED);
        String colourName = colour == null ? player.getColor() : colour.getDisplayName();
        g2.drawString(colourName.toUpperCase(Locale.ROOT), x + 18, baseline + 39);
    }

    private void drawCaption(Graphics2D g2, boolean captions, String caption, int x, int y) {
        if (captions) {
            DossierPaint.caption(g2, caption, x, y + 28);
        }
    }

    private void drawStrategyCards(Graphics2D g2, Header header, int x, int baseline, int maxWidth) {
        if (header.strategyCards().isEmpty()) {
            DossierPaint.text(g2, "-", 30, DossierPaint.DIM, x, baseline);
            return;
        }
        int cursor = x;
        for (int strategyCard : header.strategyCards()) {
            cursor = DossierPaint.text(g2, String.valueOf(strategyCard), 36, DossierPaint.TEXT, cursor, baseline) + 6;
            if (header.strategyCards().size() == 1) {
                String name = game.getStrategyCardModelByInitiative(strategyCard)
                        .map(model -> model.getName().toUpperCase(Locale.ROOT))
                        .orElse("");
                g2.setFont(Fonts.ti(16));
                g2.setColor(DossierPaint.MUTED);
                g2.drawString(DossierPaint.fit(g2.getFontMetrics(), name, x + maxWidth - cursor), cursor, baseline - 4);
            }
            cursor += 10;
        }
    }

    private void drawStatus(Graphics2D g2, Header header, int x, int baseline) {
        int cursor = x;
        if (header.active()) {
            cursor = pill(g2, "ACTIVE", DossierPaint.READY, cursor, baseline);
        }
        if (header.passed()) {
            cursor = pill(g2, "PASSED", DossierPaint.MUTED, cursor, baseline);
        }
        if (header.speaker()) {
            cursor += EmojiImages.draw(g2, EmojiImages.get("SpeakerToken", 54), cursor, baseline - 42, false) + 8;
        }
        if (!header.needsToFollow().isEmpty()) {
            String follow = "FOLLOW "
                    + String.join(
                            " ",
                            header.needsToFollow().stream().map(String::valueOf).toList());
            DossierPaint.text(g2, follow, 14, DossierPaint.WARNING, x, baseline + 18);
        }
        if (cursor == x) {
            DossierPaint.text(g2, "-", 30, DossierPaint.DIM, x, baseline);
        }
    }

    private static int pill(Graphics2D g2, String label, Color colour, int x, int baseline) {
        int labelWidth = DossierPaint.width(g2, label, 18);
        g2.setColor(DossierPaint.withAlpha(colour, 40));
        g2.fillRoundRect(x, baseline - 28, labelWidth + 28, 34, 17, 17);
        DossierPaint.text(g2, label, 18, colour, x + 14, baseline - 5);
        return x + labelWidth + 36;
    }

    private int iconValue(Graphics2D g2, int x, int baseline, String icon, int value, String suffix, Color colour) {
        int cursor = x + EmojiImages.draw(g2, EmojiImages.get(icon, 30), x, baseline - 26, false) + 5;
        cursor = DossierPaint.text(g2, String.valueOf(value), 28, colour, cursor, baseline);
        if (!suffix.isEmpty()) {
            cursor = DossierPaint.text(g2, suffix, 18, DossierPaint.MUTED, cursor + 4, baseline);
        }
        return cursor;
    }

    private void drawFragments(Graphics2D g2, List<String> fragments, int x, int baseline, int maxWidth) {
        if (fragments.isEmpty()) {
            DossierPaint.text(g2, "-", 30, DossierPaint.DIM, x, baseline);
            return;
        }
        Map<String, Long> counts = fragments.stream()
                .collect(Collectors.groupingBy(Dossier::fragmentIcon, TreeMap::new, Collectors.counting()));
        boolean grouped = fragments.size() * FRAGMENT_STEP > maxWidth;
        int cursor = x;
        for (Map.Entry<String, Long> type : counts.entrySet()) {
            long shown = grouped ? 1 : type.getValue();
            for (long copy = 0; copy < shown; copy++) {
                cursor += EmojiImages.draw(g2, EmojiImages.get(type.getKey(), 30), cursor, baseline - 26, false) + 4;
            }
            if (grouped && type.getValue() > 1) {
                cursor = DossierPaint.text(g2, String.valueOf(type.getValue()), 20, DossierPaint.TEXT, cursor, baseline)
                        + 8;
            }
        }
    }

    private static String fragmentIcon(String fragment) {
        String prefix = fragment.length() > 3 ? fragment.substring(0, 3) : fragment;
        return switch (prefix.toLowerCase(Locale.ROOT)) {
            case "crf" -> "CFrag";
            case "hrf" -> "HFrag";
            case "irf" -> "IFrag";
            default -> "UFrag";
        };
    }

    private void drawBody(Graphics2D g2, int x, int top) {
        int[] lefts = new int[COLUMNS];
        int cursor = x;
        for (int column = 0; column < COLUMNS; column++) {
            lefts[column] = cursor;
            cursor += columnWidths[column] + GAP;
        }
        int bottom = top + HEADER_HEIGHT + listHeight;
        if (style == PlayerAreaStyle.DRAWN) {
            for (int column = 0; column < COLUMNS; column++) {
                DossierPaint.panel(g2, lefts[column] - 6, top - 8, columnWidths[column] + 12, bottom - top + 14);
            }
        } else {
            for (int column = 1; column < COLUMNS; column++) {
                DossierPaint.divider(g2, lefts[column] - GAP / 2, top - 4, bottom);
            }
        }
        drawPlanets(g2, lefts[0], top, columnWidths[0]);
        drawList(g2, facts.in(Category.LEADERS), "LEADERS", lefts[1], top, columnWidths[1]);
        drawTechnology(g2, lefts[2], top, columnWidths[2]);
        drawList(g2, facts.in(Category.CARDS), "RELICS & PNS", lefts[3], top, columnWidths[3]);
        drawSecretsAndFleet(g2, lefts[4], top, columnWidths[4]);
        drawUnits(g2, lefts[5], top, columnWidths[5]);
    }

    private void drawSecretsAndFleet(Graphics2D g2, int x, int top, int columnWidth) {
        List<Item> secrets = facts.in(Category.SECRETS);
        drawList(g2, secrets, "SCORED SECRETS", x, top, columnWidth);
        int fleetTop = top + HEADER_HEIGHT + secrets.size() * rowHeight + FLEET_GAP;
        g2.setColor(DossierPaint.EDGE);
        g2.setStroke(new BasicStroke(1f));
        g2.drawLine(x, fleetTop - FLEET_GAP / 2, x + columnWidth - 6, fleetTop - FLEET_GAP / 2);
        drawFleetTable(g2, x, fleetTop, columnWidth);
    }

    private void heading(Graphics2D g2, String title, @Nullable String count, int x, int y) {
        int end = DossierPaint.text(g2, title, 17, DossierPaint.MUTED, x, y + 20);
        if (count != null && !count.isEmpty()) {
            DossierPaint.text(g2, count, 15, DossierPaint.DIM, end + 8, y + 20);
        }
    }

    private void drawTechnology(Graphics2D g2, int x, int top, int columnWidth) {
        List<Item> techs = facts.in(Category.TECH);
        List<Item> owned = techs.stream()
                .filter(item -> item.kind() != PlayerAreaFacts.Kind.FACTION_TECH_NOT_RESEARCHED)
                .toList();
        long exhausted = owned.stream().filter(Item::isSpent).count();
        heading(g2, "TECHNOLOGY", owned.size() + (exhausted > 0 ? " · " + exhausted + " exhausted" : ""), x, top);
        int perColumn = Math.max(1, ceilDiv(techs.size(), techColumns()));
        int subWidth = columnWidth / techColumns();
        for (int index = 0; index < techs.size(); index++) {
            int rowX = x + (index / perColumn) * subWidth;
            int rowY = top + HEADER_HEIGHT + (index % perColumn) * rowHeight;
            drawRow(g2, techs.get(index), rowX, rowY, subWidth - 10);
        }
    }

    private void drawPlanets(Graphics2D g2, int x, int top, int columnWidth) {
        List<Item> ready = ready(Category.PLANETS);
        List<Item> spent = spent(Category.PLANETS);
        int subWidth = columnWidth / planetColumns;
        boolean readyWide = planetColumns == 3 && ready.size() >= spent.size();
        int readyColumns = planetColumns == 3 && readyWide ? 2 : 1;
        int spentColumns = planetColumns - readyColumns;
        int spentX = x + readyColumns * subWidth;
        heading(g2, "PLANETS READY", String.valueOf(ready.size()), x, top);
        heading(g2, "SPENT", String.valueOf(spent.size()), spentX, top);
        drawPlanetLane(g2, ready, x, top, subWidth, readyColumns);
        drawPlanetLane(g2, spent, spentX, top, subWidth, spentColumns);
        int summaryY = top + HEADER_HEIGHT + planetRows() * rowHeight + 22;
        int readyResources = ready.stream().mapToInt(Item::resources).sum();
        int readyInfluence = ready.stream().mapToInt(Item::influence).sum();
        int resources =
                facts.in(Category.PLANETS).stream().mapToInt(Item::resources).sum();
        int influence =
                facts.in(Category.PLANETS).stream().mapToInt(Item::influence).sum();
        int cursor = x + EmojiImages.draw(g2, EmojiImages.get("resources", 20), x, summaryY - 16, false) + 6;
        cursor = DossierPaint.text(g2, readyResources + " / " + resources, 16, DossierPaint.TEXT, cursor, summaryY);
        cursor += 20;
        cursor += EmojiImages.draw(g2, EmojiImages.get("influence", 20), cursor, summaryY - 16, false) + 6;
        cursor = DossierPaint.text(g2, readyInfluence + " / " + influence, 16, DossierPaint.TEXT, cursor, summaryY);
        DossierPaint.text(g2, "READY / TOTAL", 14, DossierPaint.DIM, cursor + 16, summaryY);
    }

    private void drawPlanetLane(Graphics2D g2, List<Item> planets, int x, int top, int subWidth, int columns) {
        int perColumn = Math.max(1, ceilDiv(planets.size(), columns));
        for (int index = 0; index < planets.size(); index++) {
            int rowX = x + (index / perColumn) * subWidth;
            int rowY = top + HEADER_HEIGHT + (index % perColumn) * rowHeight;
            drawRow(g2, planets.get(index), rowX, rowY, subWidth - 10);
        }
    }

    private void drawList(Graphics2D g2, List<Item> items, String title, int x, int top, int columnWidth) {
        heading(g2, title, items.isEmpty() ? "-" : String.valueOf(items.size()), x, top);
        for (int index = 0; index < items.size(); index++) {
            drawRow(g2, items.get(index), x, top + HEADER_HEIGHT + index * rowHeight, columnWidth - 6);
        }
    }

    private void drawUnits(Graphics2D g2, int x, int top, int columnWidth) {
        heading(g2, "UNITS LEFT", null, x, top);
        List<Item> units = facts.in(Category.UNITS);
        int unitColumns = unitColumns();
        int cellWidth = columnWidth / unitColumns;
        for (int index = 0; index < units.size(); index++) {
            Item unit = units.get(index);
            int cellX = x + (index % unitColumns) * cellWidth;
            int cellY = top + HEADER_HEIGHT + (index / unitColumns) * UNIT_ROW;
            if (style == PlayerAreaStyle.DRAWN) {
                g2.setColor(DossierPaint.CHIP);
                g2.fillRoundRect(cellX, cellY, cellWidth - 6, UNIT_ROW - 4, 10, 10);
            }
            int textX = cellX + 4 + EmojiImages.draw(g2, icon(unit, 30), cellX + 4, cellY + 3, false) + 4;
            Color colour = unit.amount() <= 0 ? DossierPaint.WARNING : DossierPaint.TEXT;
            DossierPaint.text(g2, String.valueOf(unit.amount()), 20, colour, textX, cellY + 27);
        }
    }

    private int unitGridHeight() {
        return ceilDiv(facts.in(Category.UNITS).size(), unitColumns()) * UNIT_ROW;
    }

    private int drawReinforcementTokens(Graphics2D g2, int x, int baseline) {
        BufferedImage token =
                ImageHelper.readScaled(ImageResources.commandToken(Mapper.getCCID(player.getColor())), 28, 28);
        int cursor = x + EmojiImages.draw(g2, token, x, baseline - 25, false) + 4;
        int tokens = facts.header().tokensInReinforcements();
        Color colour = tokens <= 0 ? DossierPaint.WARNING : DossierPaint.TEXT;
        return DossierPaint.text(g2, String.valueOf(tokens), 24, colour, cursor, baseline);
    }

    private void drawFleetTable(Graphics2D g2, int x, int y, int columnWidth) {
        int valueWidth = (columnWidth - FLEET_EDGE - FLEET_ICON_COLUMN) / 2;
        int spaceRight = x + FLEET_ICON_COLUMN + valueWidth;
        int groundRight = spaceRight + valueWidth;
        rightAligned(g2, "SPACE", 12, DossierPaint.MUTED, spaceRight, y + 14);
        rightAligned(g2, "GROUND", 12, DossierPaint.MUTED, groundRight, y + 14);
        PlayerAreaFacts.FleetStats space = facts.header().space();
        PlayerAreaFacts.FleetStats ground = facts.header().ground();
        int baseline = y + 14 + FLEET_ROW;
        EmojiImages.draw(g2, EmojiImages.get("resources", 18), x, baseline - 16, false);
        fleetValues(g2, decimal(space.resources()), decimal(ground.resources()), spaceRight, groundRight, baseline);
        baseline += FLEET_ROW;
        drawFleetIcon(g2, "pa_health.png", x, baseline);
        fleetValues(
                g2,
                String.valueOf(space.hitPoints()),
                String.valueOf(ground.hitPoints()),
                spaceRight,
                groundRight,
                baseline);
        baseline += FLEET_ROW;
        drawFleetIcon(g2, "pa_hit.png", x, baseline);
        fleetValues(
                g2, decimal(space.expectedHits()), decimal(ground.expectedHits()), spaceRight, groundRight, baseline);
    }

    private static void drawFleetIcon(Graphics2D g2, String file, int x, int baseline) {
        g2.drawImage(ImageHelper.readScaled(ImageResources.playerArea(file), 18, 18), x, baseline - 16, null);
    }

    private static void fleetValues(
            Graphics2D g2, String space, String ground, int spaceRight, int groundRight, int baseline) {
        rightAligned(g2, space, 18, DossierPaint.TEXT, spaceRight, baseline);
        rightAligned(g2, ground, 18, DossierPaint.TEXT, groundRight, baseline);
    }

    private static void rightAligned(Graphics2D g2, String text, int size, Color color, int right, int baseline) {
        DossierPaint.text(g2, text, size, color, right - DossierPaint.width(g2, text, size), baseline);
    }

    private static String decimal(float value) {
        return value == Math.floor(value) ? String.valueOf((int) value) : String.format(Locale.ROOT, "%.1f", value);
    }

    private void drawRow(Graphics2D g2, Item item, int x, int y, int rowWidth) {
        boolean spent = item.isSpent();
        int textX = x;
        int inset = 0;
        if (style == PlayerAreaStyle.DRAWN) {
            inset = drawChip(g2, item, x, y, rowWidth);
        } else if (style == PlayerAreaStyle.EMOJI_LABELLED) {
            drawRowBackground(g2, item, x, y, rowWidth);
        }
        textX += inset;
        int iconTop = y + (rowHeight - ICON) / 2;
        if (item.state() == State.LOCKED) {
            DossierPaint.padlock(g2, textX, iconTop + 6, DossierPaint.DIM);
            textX += 22;
        }
        int iconWidth = EmojiImages.draw(g2, icon(item, ICON), textX, iconTop, spent);
        textX += iconWidth > 0 ? iconWidth + 6 : 0;
        int reserve = rightSideWidth(item) + 6;
        g2.setFont(Fonts.ti(TEXT_SIZE));
        g2.setColor(textColour(item));
        String label = DossierPaint.fit(
                g2.getFontMetrics(), item.name().toUpperCase(Locale.ROOT), x + rowWidth - textX - reserve);
        int baseline = y + rowHeight / 2 + 7;
        g2.drawString(label, textX, baseline);
        drawRightSide(g2, item, x + rowWidth - 4, y);
    }

    private Color textColour(Item item) {
        if (item.isSpent()) return DossierPaint.DIM;
        if (item.state() == State.ACTIVE) return DossierPaint.ACTIVE;
        return DossierPaint.TEXT;
    }

    private void drawRowBackground(Graphics2D g2, Item item, int x, int y, int rowWidth) {
        RoundRectangle2D row = DossierPaint.roundRect(x - 4, y + 2, rowWidth + 6, rowHeight - 4, 8);
        if (item.state() == State.EXHAUSTED) {
            g2.setColor(new Color(0x161a22));
            g2.fill(row);
            DossierPaint.hatch(g2, row);
        } else if (item.state() == State.ACTIVE) {
            g2.setColor(DossierPaint.withAlpha(DossierPaint.ACTIVE, 30));
            g2.fill(row);
        }
    }

    private int drawChip(Graphics2D g2, Item item, int x, int y, int rowWidth) {
        RoundRectangle2D chip = DossierPaint.roundRect(x, y + 2, rowWidth, rowHeight - 5, 10);
        boolean spent = item.isSpent();
        g2.setColor(spent ? DossierPaint.CHIP_SPENT : DossierPaint.CHIP);
        g2.fill(chip);
        if (item.state() == State.EXHAUSTED) {
            DossierPaint.hatch(g2, chip);
        }
        Color accent = accent(item);
        g2.setColor(DossierPaint.withAlpha(accent, spent ? 90 : 255));
        g2.fill(DossierPaint.roundRect(x, y + 2, 6, rowHeight - 5, 6));
        if (item.state() == State.LOCKED) {
            DossierPaint.lockedOutline(g2, chip);
        } else if (item.state() == State.ACTIVE) {
            DossierPaint.glow(g2, chip);
        } else {
            g2.setStroke(new BasicStroke(1.5f));
            g2.setColor(spent ? new Color(0x2a303c) : DossierPaint.withAlpha(accent, 150));
            g2.draw(chip);
        }
        return 14;
    }

    private Color accent(Item item) {
        return switch (item.kind()) {
            case TECH, FACTION_TECH_NOT_RESEARCHED -> {
                TechnologyModel model = Mapper.getTech(item.id());
                yield model == null ? DossierPaint.MUTED : DossierPaint.techColour(model.getFirstType());
            }
            case PLANET -> DossierPaint.RESOURCES;
            case LEADER -> ColorUtil.getPlayerMainColor(player);
            case RELIC -> DossierPaint.TRADE_GOODS;
            case BREAKTHROUGH -> DossierPaint.BREAKTHROUGH;
            case OWN_PROMISSORY -> ColorUtil.getPlayerMainColor(player);
            case SECRET -> DossierPaint.WARNING;
            default -> DossierPaint.MUTED;
        };
    }

    private int rightSideWidth(Item item) {
        if (item.kind() != PlayerAreaFacts.Kind.PLANET) {
            return 0;
        }
        return (2 + techSkips(item).size()) * (SMALL_ICON + 2);
    }

    private void drawRightSide(Graphics2D g2, Item item, int right, int y) {
        if (item.kind() != PlayerAreaFacts.Kind.PLANET) {
            return;
        }
        int top = y + (rowHeight - SMALL_ICON) / 2;
        int influenceX = right - SMALL_ICON;
        int resourcesX = influenceX - SMALL_ICON - 2;
        drawNumber(g2, "Resources_", item.resources(), DossierPaint.RESOURCES, resourcesX, top, item.isSpent());
        drawNumber(g2, "Influence_", item.influence(), DossierPaint.INFLUENCE, influenceX, top, item.isSpent());
        int skipX = resourcesX - 4;
        for (String skip : techSkips(item)) {
            skipX -= SMALL_ICON + 2;
            EmojiImages.draw(g2, EmojiImages.get(skip, SMALL_ICON), skipX, top, item.isSpent());
        }
    }

    private List<String> techSkips(Item item) {
        Planet planet = game.getPlanetsInfo().get(item.id());
        List<String> specialties;
        if (planet != null) {
            specialties = planet.getTechSpeciality();
        } else {
            PlanetModel model = Mapper.getPlanet(item.id());
            specialties = model == null || model.getTechSpecialties() == null
                    ? List.of()
                    : model.getTechSpecialties().stream().map(Object::toString).toList();
        }
        return specialties.stream()
                .map(specialty -> SKIP_ICONS.get(specialty.toLowerCase(Locale.ROOT)))
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    private void drawNumber(Graphics2D g2, String prefix, int value, Color colour, int x, int y, boolean dim) {
        if (value >= 0 && value <= 9 && EmojiImages.exists(prefix + value)) {
            EmojiImages.draw(g2, EmojiImages.get(prefix + value, SMALL_ICON), x, y, dim);
            return;
        }
        g2.setColor(DossierPaint.withAlpha(colour, dim ? 60 : 230));
        g2.fillOval(x, y, SMALL_ICON, SMALL_ICON);
        g2.setFont(Fonts.ti(14));
        g2.setColor(Color.BLACK);
        String text = String.valueOf(value);
        g2.drawString(text, x + (SMALL_ICON - g2.getFontMetrics().stringWidth(text)) / 2, y + 16);
    }

    @Nullable
    private BufferedImage unitIcon(Item item, int size) {
        UnitModel model = Mapper.getUnit(item.id());
        if (model == null || model.getUnitType() == null) {
            return null;
        }
        UnitKey key = Units.getUnitKey(model.getUnitType(), player.getColor());
        String path = key == null ? null : ImageResources.unit(key, false);
        if (path == null) {
            return EmojiImages.get(model.getUnitType().getUnitTypeEmoji().name(), size);
        }
        String decal = player.getDecalFile(model.getAsyncId());
        BufferedImage unit = ImageHelper.read(path);
        if (unit == null) {
            return null;
        }
        BufferedImage decalImage = decal == null ? null : ImageHelper.read(ImageResources.decal(decal));
        boolean voltron = VOLTRON_ALIAS.equals(model.getAlias());
        BufferedImage voltronImage = voltron ? ImageHelper.read(ImageResources.decal(VOLTRON_DECAL)) : null;
        return ImageHelper.cached(
                "dossierUnit:" + path + ":" + decal + ":" + voltron + ":" + size,
                () -> colouredUnit(unit, decalImage, voltronImage, size));
    }

    private static BufferedImage colouredUnit(
            BufferedImage unit, @Nullable BufferedImage decalImage, @Nullable BufferedImage voltronImage, int size) {
        BufferedImage layered = new BufferedImage(unit.getWidth(), unit.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = layered.createGraphics();
        try {
            g2.drawImage(unit, 0, 0, null);
            if (decalImage != null) {
                g2.drawImage(decalImage, 0, 0, null);
            }
            if (voltronImage != null) {
                g2.drawImage(voltronImage, 0, 0, null);
            }
        } finally {
            g2.dispose();
        }
        return ImageHelper.scale(ImageHelper.square(layered), size, size);
    }

    @Nullable
    private BufferedImage icon(Item item, int size) {
        return switch (item.kind()) {
            case TECH, FACTION_TECH_NOT_RESEARCHED -> techIcon(item, size);
            case PLANET -> planetIcon(item, size);
            case LEADER -> leaderIcon(item, size);
            case BORROWED_COMMANDER ->
                EmojiImages.exists(item.id())
                        ? EmojiImages.get(item.id(), size)
                        : EmojiImages.get(Constants.COMMANDER, size);
            case RELIC -> EmojiImages.get("RelicCard", size);
            case PROMISSORY -> EmojiImages.get("PN", size);
            case OWN_PROMISSORY -> FactionIcons.scaled(player, size, size);
            case UNIT -> unitIcon(item, size);
            case ABILITY -> null;
            case SECRET -> EmojiImages.get("SecretObjective", size);
            case BREAKTHROUGH -> {
                BreakthroughModel model = player.getBreakthroughModel(item.id());
                yield model == null || model.getFaction().isEmpty()
                        ? EmojiImages.get("SynergyAll", size)
                        : FactionIcons.ofFaction(model.getFaction().get(), size, size);
            }
        };
    }

    @Nullable
    private static BufferedImage techIcon(Item item, int size) {
        TechnologyModel model = Mapper.getTech(item.id());
        if (model == null) return null;
        if (model.getFaction().isPresent()) {
            return FactionIcons.ofFaction(model.getFaction().get(), size, size);
        }
        TechnologyType type = model.getFirstType();
        String name = switch (type) {
            case PROPULSION -> item.isSpent() ? "PropulsionDisabled" : "PropulsionTech";
            case BIOTIC -> item.isSpent() ? "BioticDisabled" : "BioticTech";
            case CYBERNETIC -> item.isSpent() ? "CyberneticDisabled" : "CyberneticTech";
            case WARFARE -> item.isSpent() ? "WarfareDisabled" : "WarfareTech";
            case UNITUPGRADE -> "UnitUpgradeTech";
            default -> "NonUnitTechSkip";
        };
        return EmojiImages.get(name, size);
    }

    @Nullable
    private static BufferedImage planetIcon(Item item, int size) {
        PlanetModel model = Mapper.getPlanet(item.id());
        if (model == null) return null;
        if (model.isLegendary()) return EmojiImages.get("LegendaryPlanet", size);
        if (model.getPlanetTypes() == null || model.getPlanetTypes().isEmpty()) return null;
        String trait = model.getPlanetTypes().getFirst().name().toLowerCase(Locale.ROOT);
        return EmojiImages.get(trait, size);
    }

    @Nullable
    private static BufferedImage leaderIcon(Item item, int size) {
        if (EmojiImages.exists(item.id())) {
            return EmojiImages.get(item.id(), size);
        }
        LeaderModel model = Mapper.getLeader(item.id());
        return model == null ? null : EmojiImages.get(model.getType(), size);
    }

    private void drawFooter(Graphics2D g2, int x, int y) {
        if (abilityLines.isEmpty()) {
            return;
        }
        g2.setColor(DossierPaint.EDGE);
        g2.drawLine(x + PAD, y, x + width - PAD, y);
        int baseline = y + FOOTER_LINE;
        DossierPaint.text(g2, "ABILITIES", 17, DossierPaint.MUTED, x + PAD, baseline);
        for (List<String> line : abilityLines) {
            int cursor = x + PAD + 130;
            for (int index = 0; index < line.size(); index++) {
                Item ability = abilityById(line.get(index));
                if (ability == null) continue;
                if (index > 0) {
                    cursor = DossierPaint.text(g2, "  ·  ", 17, DossierPaint.DIM, cursor, baseline);
                }
                Color colour = ability.isSpent() ? DossierPaint.DIM : DossierPaint.TEXT;
                cursor = DossierPaint.text(g2, ability.name().toUpperCase(Locale.ROOT), 17, colour, cursor, baseline);
            }
            baseline += FOOTER_LINE;
        }
    }

    @Nullable
    private Item abilityById(String id) {
        return facts.in(Category.ABILITIES).stream()
                .filter(ability -> ability.id().equals(id))
                .findFirst()
                .orElse(null);
    }
}
