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
import javax.annotation.Nullable;
import ti4.game.Game;
import ti4.game.Player;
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

    static final int MIN_WIDTH = 1800;
    private static final int PAD = 14;
    private static final int GAP = 16;
    private static final int ICON = 26;
    private static final int SMALL_ICON = 22;
    private static final int TEXT_SIZE = 17;
    private static final int HEADER_HEIGHT = 30;
    private static final int UNIT_ROW = 40;
    private static final int UNIT_COLUMNS = 3;
    private static final int FOOTER_LINE = 26;
    private static final int TECH_COLUMNS = 3;
    private static final int FLEET_TABLE_HEIGHT = 80;
    private static final int FLEET_LABEL_WIDTH = 64;
    private static final List<Double> WEIGHTS = List.of(3.6, 2.4, 1.4, 1.4, 1.2);
    private static final int COLUMNS = WEIGHTS.size();

    private final Game game;
    private final Player player;
    private final PlayerAreaFacts facts;
    private final PlayerAreaStyle style;
    private final int width;
    private final int[] columnWidths = new int[COLUMNS];
    private final List<List<String>> abilityLines;
    private final int topHeight;
    private final int rowHeight;
    private final int listHeight;
    private final DossierExtras extras;

    private Dossier(PlayerAreaContext ctx, Player player, PlayerAreaStyle style, int width) {
        this.game = ctx.game();
        this.player = player;
        this.facts = PlayerAreaFacts.of(game, player);
        this.style = style;
        this.width = width;
        this.topHeight = style == PlayerAreaStyle.EMOJI ? 78 : 100;
        this.rowHeight = style == PlayerAreaStyle.DRAWN ? 38 : 32;
        int inner = width - 2 * PAD - (COLUMNS - 1) * GAP;
        double total = WEIGHTS.stream().mapToDouble(Double::doubleValue).sum();
        for (int column = 0; column < COLUMNS; column++) {
            columnWidths[column] = (int) (inner * WEIGHTS.get(column) / total);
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

    private List<Item> cardColumn() {
        List<Item> items = new ArrayList<>(facts.in(Category.SECRETS));
        items.addAll(facts.in(Category.CARDS));
        return items;
    }

    private int listHeight() {
        int techRows = ceilDiv(facts.in(Category.TECH).size(), TECH_COLUMNS);
        int planetRows =
                Math.max(ready(Category.PLANETS).size(), spent(Category.PLANETS).size()) + 1;
        int leaderRows = facts.in(Category.LEADERS).size();
        int cardRows = cardColumn().size();
        int unitHeight = unitGridHeight() + FLEET_TABLE_HEIGHT;
        int rows = Math.max(Math.max(techRows, planetRows), Math.max(leaderRows, cardRows));
        return Math.max(Math.max(1, rows) * rowHeight, unitHeight);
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
        measuring.setFont(Fonts.ti(15));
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

        int extra = Math.max(0, (width - 1840) / 7);
        int cursor = x + Math.max(330, nameX - x + 250);
        cursor = groupDivider(g2, cursor, y);

        cursor = group(g2, cursor, y, "VICTORY POINTS", 120 + extra, captions, left -> {
            int end = DossierPaint.text(g2, String.valueOf(header.victoryPoints()), 40, DossierPaint.TEXT, left, base);
            DossierPaint.text(g2, "/" + header.victoryGoal(), 18, DossierPaint.MUTED, end + 4, base);
        });
        cursor = group(
                g2,
                cursor,
                y,
                "STRATEGY CARD",
                230 + extra,
                captions,
                left -> drawStrategyCards(g2, header, left, base, 220 + extra));
        cursor = group(g2, cursor, y, "STATUS", 200 + extra, captions, left -> drawStatus(g2, header, left, base));
        cursor = group(g2, cursor, y, "COMMAND TOKENS T/F/S", 190 + extra, captions, left -> {
            String tokens = header.tactics() + " / " + header.fleet() + " / " + header.strategy();
            int end = DossierPaint.text(g2, tokens, 30, DossierPaint.TEXT, left, base);
            if (header.extraFleetSupply() > 0) {
                DossierPaint.text(g2, "+" + header.extraFleetSupply() + " FS", 14, DossierPaint.MUTED, end + 6, base);
            }
        });
        cursor = group(g2, cursor, y, "SECRETS · ACTIONS · PROMISSORIES", 270 + extra, captions, left -> {
            int next = iconValue(g2, left, base, "SecretObjective", header.secrets(), "", DossierPaint.TEXT);
            next = iconValue(g2, next + 18, base, "ActionCard", header.actionCards(), "", DossierPaint.TEXT);
            if (header.promissories() != Header.NOT_SHOWN) {
                next = iconValue(g2, next + 18, base, "PN", header.promissories(), "", DossierPaint.TEXT);
            }
            if (header.hydromorphicCards() != Header.NOT_SHOWN) {
                iconValue(g2, next + 18, base, "HydromorphicCard", header.hydromorphicCards(), "", DossierPaint.TEXT);
            }
        });
        cursor = group(g2, cursor, y, "TRADE GOODS · COMMODITIES", 240 + extra, captions, left -> {
            int next = iconValue(g2, left, base, "tg", header.tradeGoods(), "", DossierPaint.TRADE_GOODS);
            iconValue(
                    g2,
                    next + 18,
                    base,
                    "comm",
                    header.commodities(),
                    "/ " + header.commodityLimit(),
                    DossierPaint.TEXT);
        });
        drawCaption(g2, captions, "FRAGMENTS", cursor, y);
        drawFragments(g2, header.fragments(), cursor, base);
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

    private interface GroupBody {
        void draw(int left);
    }

    private int group(Graphics2D g2, int x, int y, String caption, int groupWidth, boolean captions, GroupBody body) {
        if (style == PlayerAreaStyle.DRAWN) {
            g2.setColor(DossierPaint.CHIP);
            g2.fillRoundRect(x - 8, y + 10, groupWidth - 6, topHeight - 20, 14, 14);
        }
        drawCaption(g2, captions, caption, x, y);
        body.draw(x);
        return groupDivider(g2, x + groupWidth, y);
    }

    private void drawCaption(Graphics2D g2, boolean captions, String caption, int x, int y) {
        if (captions) {
            DossierPaint.caption(g2, caption, x, y + 28);
        }
    }

    private int groupDivider(Graphics2D g2, int x, int y) {
        if (style == PlayerAreaStyle.EMOJI) {
            return x + 10;
        }
        DossierPaint.divider(g2, x, y + 14, y + topHeight - 14);
        return x + 22;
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
            cursor += EmojiImages.draw(g2, EmojiImages.get("SpeakerToken", 28), cursor, baseline - 28, false) + 6;
            cursor = DossierPaint.text(g2, "SPEAKER", 12, DossierPaint.MUTED, cursor, baseline - 8) + 8;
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

    private void drawFragments(Graphics2D g2, List<String> fragments, int x, int baseline) {
        if (fragments.isEmpty()) {
            DossierPaint.text(g2, "-", 30, DossierPaint.DIM, x, baseline);
            return;
        }
        int cursor = x;
        for (String fragment : fragments) {
            String prefix = fragment.length() > 3 ? fragment.substring(0, 3) : fragment;
            String icon = switch (prefix.toLowerCase(Locale.ROOT)) {
                case "crf" -> "CFrag";
                case "hrf" -> "HFrag";
                case "irf" -> "IFrag";
                default -> "UFrag";
            };
            cursor += EmojiImages.draw(g2, EmojiImages.get(icon, 30), cursor, baseline - 26, false) + 4;
            if (cursor > x + 220) {
                break;
            }
        }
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
        drawTechnology(g2, lefts[0], top, columnWidths[0]);
        drawPlanets(g2, lefts[1], top, columnWidths[1]);
        drawList(g2, facts.in(Category.LEADERS), "LEADERS", lefts[2], top, columnWidths[2]);
        drawList(g2, cardColumn(), "SECRETS, RELICS & PNS", lefts[3], top, columnWidths[3]);
        drawUnits(g2, lefts[4], top, columnWidths[4]);
    }

    private void heading(Graphics2D g2, String title, @Nullable String count, int x, int y) {
        int end = DossierPaint.text(g2, title, 15, DossierPaint.MUTED, x, y + 18);
        if (count != null && !count.isEmpty()) {
            DossierPaint.text(g2, count, 14, DossierPaint.DIM, end + 8, y + 18);
        }
    }

    private void drawTechnology(Graphics2D g2, int x, int top, int columnWidth) {
        List<Item> techs = facts.in(Category.TECH);
        long exhausted = techs.stream().filter(Item::isSpent).count();
        heading(g2, "TECHNOLOGY", techs.size() + (exhausted > 0 ? " · " + exhausted + " exhausted" : ""), x, top);
        int perColumn = Math.max(1, ceilDiv(techs.size(), TECH_COLUMNS));
        int subWidth = columnWidth / TECH_COLUMNS;
        for (int index = 0; index < techs.size(); index++) {
            int rowX = x + (index / perColumn) * subWidth;
            int rowY = top + HEADER_HEIGHT + (index % perColumn) * rowHeight;
            drawRow(g2, techs.get(index), rowX, rowY, subWidth - 10);
        }
    }

    private void drawPlanets(Graphics2D g2, int x, int top, int columnWidth) {
        List<Item> ready = ready(Category.PLANETS);
        List<Item> spent = spent(Category.PLANETS);
        int half = columnWidth / 2;
        heading(g2, "PLANETS READY", String.valueOf(ready.size()), x, top);
        heading(g2, "SPENT", String.valueOf(spent.size()), x + half, top);
        for (int index = 0; index < ready.size(); index++) {
            drawRow(g2, ready.get(index), x, top + HEADER_HEIGHT + index * rowHeight, half - 10);
        }
        for (int index = 0; index < spent.size(); index++) {
            drawRow(g2, spent.get(index), x + half, top + HEADER_HEIGHT + index * rowHeight, half - 10);
        }
        int summaryY = top + HEADER_HEIGHT + Math.max(ready.size(), spent.size()) * rowHeight + 22;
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
        DossierPaint.text(g2, "READY / TOTAL", 13, DossierPaint.DIM, cursor + 16, summaryY);
    }

    private void drawList(Graphics2D g2, List<Item> items, String title, int x, int top, int columnWidth) {
        heading(g2, title, items.isEmpty() ? "-" : String.valueOf(items.size()), x, top);
        for (int index = 0; index < items.size(); index++) {
            drawRow(g2, items.get(index), x, top + HEADER_HEIGHT + index * rowHeight, columnWidth - 6);
        }
    }

    private void drawUnits(Graphics2D g2, int x, int top, int columnWidth) {
        heading(g2, "UNITS LEFT IN SUPPLY", null, x, top);
        List<Item> units = facts.in(Category.UNITS);
        int cellWidth = columnWidth / UNIT_COLUMNS;
        for (int index = 0; index < units.size(); index++) {
            Item unit = units.get(index);
            int cellX = x + (index % UNIT_COLUMNS) * cellWidth;
            int cellY = top + HEADER_HEIGHT + (index / UNIT_COLUMNS) * UNIT_ROW;
            if (style == PlayerAreaStyle.DRAWN) {
                g2.setColor(DossierPaint.CHIP);
                g2.fillRoundRect(cellX, cellY, cellWidth - 6, UNIT_ROW - 4, 10, 10);
            }
            int textX = cellX + 4 + EmojiImages.draw(g2, icon(unit, 30), cellX + 4, cellY + 3, false) + 4;
            Color colour = unit.amount() <= 0 ? DossierPaint.WARNING : DossierPaint.TEXT;
            DossierPaint.text(g2, String.valueOf(unit.amount()), 20, colour, textX, cellY + 27);
        }
        int tokenIndex = units.size();
        int cellX = x + (tokenIndex % UNIT_COLUMNS) * cellWidth;
        int cellY = top + HEADER_HEIGHT + (tokenIndex / UNIT_COLUMNS) * UNIT_ROW;
        if (style == PlayerAreaStyle.DRAWN) {
            g2.setColor(DossierPaint.CHIP);
            g2.fillRoundRect(cellX, cellY, cellWidth - 6, UNIT_ROW - 4, 10, 10);
        }
        BufferedImage token =
                ImageHelper.readScaled(ImageResources.commandToken(Mapper.getCCID(player.getColor())), 30, 30);
        int textX = cellX + 4 + EmojiImages.draw(g2, token, cellX + 4, cellY + 3, false) + 4;
        int tokens = facts.header().tokensInReinforcements();
        Color colour = tokens <= 0 ? DossierPaint.WARNING : DossierPaint.TEXT;
        DossierPaint.text(g2, String.valueOf(tokens), 20, colour, textX, cellY + 27);
        drawFleetTable(g2, x, top + HEADER_HEIGHT + unitGridHeight() + 10, columnWidth);
    }

    private int unitGridHeight() {
        return ceilDiv(facts.in(Category.UNITS).size() + 1, UNIT_COLUMNS) * UNIT_ROW;
    }

    private void drawFleetTable(Graphics2D g2, int x, int y, int columnWidth) {
        int valueWidth = (columnWidth - FLEET_LABEL_WIDTH) / 3;
        int valuesX = x + FLEET_LABEL_WIDTH;
        EmojiImages.draw(g2, EmojiImages.get("resources", 18), valuesX, y, false);
        g2.drawImage(
                ImageHelper.readScaled(ImageResources.playerArea("pa_health.png"), 18, 18),
                valuesX + valueWidth,
                y,
                null);
        g2.drawImage(
                ImageHelper.readScaled(ImageResources.playerArea("pa_hit.png"), 18, 18),
                valuesX + 2 * valueWidth,
                y,
                null);
        fleetRow(g2, "SPACE", facts.header().space(), x, y + 40, valueWidth);
        fleetRow(g2, "GROUND", facts.header().ground(), x, y + 62, valueWidth);
    }

    private static void fleetRow(
            Graphics2D g2, String label, PlayerAreaFacts.FleetStats stats, int x, int baseline, int valueWidth) {
        DossierPaint.text(g2, label, 13, DossierPaint.MUTED, x, baseline);
        int valuesX = x + FLEET_LABEL_WIDTH;
        DossierPaint.text(g2, decimal(stats.resources()), 16, DossierPaint.TEXT, valuesX, baseline);
        DossierPaint.text(g2, String.valueOf(stats.hitPoints()), 16, DossierPaint.TEXT, valuesX + valueWidth, baseline);
        DossierPaint.text(g2, decimal(stats.expectedHits()), 16, DossierPaint.TEXT, valuesX + 2 * valueWidth, baseline);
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
            case TECH -> {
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
        return item.kind() == PlayerAreaFacts.Kind.PLANET ? 2 * (SMALL_ICON + 2) : 0;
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
    private BufferedImage icon(Item item, int size) {
        return switch (item.kind()) {
            case TECH -> techIcon(item, size);
            case PLANET -> planetIcon(item, size);
            case LEADER -> leaderIcon(item, size);
            case RELIC -> EmojiImages.get("RelicCard", size);
            case PROMISSORY -> EmojiImages.get("PN", size);
            case OWN_PROMISSORY -> FactionIcons.scaled(player, size, size);
            case UNIT -> {
                UnitModel model = Mapper.getUnit(item.id());
                yield model == null || model.getUnitType() == null
                        ? null
                        : EmojiImages.get(model.getUnitType().getUnitTypeEmoji().name(), size);
            }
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
        DossierPaint.text(g2, "ABILITIES", 15, DossierPaint.MUTED, x + PAD, baseline);
        for (List<String> line : abilityLines) {
            int cursor = x + PAD + 130;
            for (int index = 0; index < line.size(); index++) {
                Item ability = abilityById(line.get(index));
                if (ability == null) continue;
                if (index > 0) {
                    cursor = DossierPaint.text(g2, "  ·  ", 15, DossierPaint.DIM, cursor, baseline);
                }
                Color colour = ability.isSpent() ? DossierPaint.DIM : DossierPaint.TEXT;
                cursor = DossierPaint.text(g2, ability.name().toUpperCase(Locale.ROOT), 15, colour, cursor, baseline);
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
