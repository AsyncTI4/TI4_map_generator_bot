package ti4.image.playerarea;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.i18n.SupportedLanguage;
import ti4.image.draw.ColorUtil;
import ti4.image.draw.FactionIcons;
import ti4.image.draw.ImageLabels;
import ti4.image.draw.ImageText;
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
import ti4.service.playerarea.PlanetDetails;
import ti4.service.playerarea.PlanetDetails.Marker;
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
    private static final int MIN_TEXT_SIZE = 15;
    private static final int MIN_NAME_WIDTH = 96;
    private static final int BADGE_SIZE = 16;
    private static final int CHIP_WIDTH = ICON + 2 * SMALL_ICON + 12;
    private static final int CHIP_STEP = CHIP_WIDTH + 4;
    private static final int HEADER_HEIGHT = 32;
    private static final int UNIT_ROW = 40;
    private static final int UNIT_CELL_MIN = 58;
    private static final int FOOTER_LINE = 28;
    private static final int TECH_SUB_COLUMN_MIN = 230;
    private static final int PLANET_SUB_COLUMN_MIN = 165;
    private static final int PLANET_NAME_LANE_MIN = 210;
    private static final int CARDS_COLUMN = 3;
    private static final double CHIP_PLANET_WEIGHT = 2.4;
    private static final double CHIP_LEADER_WEIGHT = 2.0;
    private static final int NAME_SIZE = 26;
    private static final int MIN_NAME_SIZE = 18;
    private static final int MIN_PLANET_ROWS = 6;
    private static final double PLANET_WIDE_WEIGHT = 4.2;
    private static final int IDENTITY_WIDTH = 320;
    private static final List<Integer> GROUP_WIDTHS = List.of(180, 250, 240, 210, 140, 150, 110);
    private static final int COMPACT_IDENTITY_WIDTH = 240;
    private static final int IDENTITY_TEXT_INSET = 80;
    private static final int COMPACT_DIVIDER_GAP = 10;
    private static final List<Integer> COMPACT_GROUP_WIDTHS = List.of(130, 210, 190, 170, 110, 140, 90);
    private static final List<String> COMPACT_CAPTIONS = List.of(
            "STRATEGY",
            "TOKENS T/F/S · SUPPLY",
            "SECRETS · ACTIONS · PNS",
            "TG · COMMODITIES",
            "FRAGMENTS",
            "STATUS",
            "VP");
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
    private static final String TRIAD = "triad";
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
    private final SupportedLanguage language;
    private final Player player;
    private final PlayerAreaFacts facts;
    private final Predicate<Player> hiddenOwners;
    private final PlayerAreaStyle style;
    private final int width;
    private final int[] columnWidths = new int[COLUMNS];
    private final List<List<String>> abilityLines;
    private final int barHeight;
    private final int dividerGap;
    private final int identityWidth;
    private final List<Integer> groupWidths;
    private final List<String> groupCaptions;
    private final List<Slot> topSlots;
    private final int topHeight;
    private final int rowHeight;
    private final PlanetLayout planetLayout;
    private final boolean spentStrip;
    private final int listHeight;
    private final DossierExtras extras;

    private record Slot(int group, int row, int left, int width) {}

    private enum PlanetLayout {
        TWO_LANES,
        THREE_LANES,
        CHIPS_BESIDE,
        CHIPS_BELOW
    }

    private Dossier(PlayerAreaContext ctx, Player player, PlayerAreaStyle style, int width) {
        this.game = ctx.game();
        this.language = ctx.language();
        this.player = player;
        this.hiddenOwners = owner -> ctx.hidesStatsInArea(player, owner);
        this.facts = PlayerAreaFacts.of(game, player, hiddenOwners);
        this.style = style;
        this.width = width;
        this.barHeight = style == PlayerAreaStyle.EMOJI ? 78 : 100;
        int normalGap = style == PlayerAreaStyle.EMOJI ? 10 : 22;
        boolean compactBar = !fitsOneRow(IDENTITY_WIDTH, GROUP_WIDTHS, normalGap, width)
                && fitsOneRow(COMPACT_IDENTITY_WIDTH, COMPACT_GROUP_WIDTHS, COMPACT_DIVIDER_GAP, width);
        this.dividerGap = compactBar ? Math.min(normalGap, COMPACT_DIVIDER_GAP) : normalGap;
        this.identityWidth = compactBar ? COMPACT_IDENTITY_WIDTH : IDENTITY_WIDTH;
        this.groupWidths = compactBar ? COMPACT_GROUP_WIDTHS : GROUP_WIDTHS;
        this.groupCaptions = compactBar ? COMPACT_CAPTIONS : GROUP_CAPTIONS;
        this.topSlots = layoutTopBar();
        this.topHeight = (topSlots.getLast().row() + 1) * barHeight;
        this.rowHeight = style == PlayerAreaStyle.DRAWN ? 42 : 36;
        boolean cardsShown = !facts.in(Category.CARDS).isEmpty();
        int visibleColumns = cardsShown ? COLUMNS : COLUMNS - 1;
        int inner = width - 2 * PAD - (visibleColumns - 1) * GAP;
        setColumnWidths(inner, WEIGHTS, cardsShown);
        this.planetLayout = choosePlanetLayout(inner, cardsShown);
        switch (planetLayout) {
            case THREE_LANES -> setColumnWidths(inner, withWidePlanets(), cardsShown);
            case CHIPS_BELOW -> setColumnWidths(inner, chipWeights(), cardsShown);
            default -> setColumnWidths(inner, WEIGHTS, cardsShown);
        }
        this.spentStrip = planetLayout == PlanetLayout.CHIPS_BELOW && chipsBelowRows() > planetTarget();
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

    private int bodyBottom() {
        return topHeight + 12 + HEADER_HEIGHT + listHeight + 12;
    }

    private int extrasTop() {
        return bodyBottom() + spentStripHeight();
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

    private void setColumnWidths(int inner, List<Double> base, boolean cardsShown) {
        List<Double> weights = new ArrayList<>(base);
        if (!cardsShown) {
            weights.set(CARDS_COLUMN, 0.0);
        }
        double total = weights.stream().mapToDouble(Double::doubleValue).sum();
        for (int column = 0; column < COLUMNS; column++) {
            columnWidths[column] = (int) (inner * weights.get(column) / total);
        }
    }

    private static List<Double> chipWeights() {
        List<Double> weights = new ArrayList<>(WEIGHTS);
        weights.set(0, CHIP_PLANET_WEIGHT);
        weights.set(1, CHIP_LEADER_WEIGHT);
        return List.copyOf(weights);
    }

    private PlanetLayout choosePlanetLayout(int inner, boolean cardsShown) {
        int ready = ready(Category.PLANETS).size();
        int spent = spent(Category.PLANETS).size();
        int target = planetTarget();
        boolean namesFitTwoLanes = columnWidths[0] / 2 >= PLANET_NAME_LANE_MIN;
        if (namesFitTwoLanes && Math.max(ready, spent) <= target) {
            return PlanetLayout.TWO_LANES;
        }
        if (fitsThirdPlanetColumn(inner) && threeLaneRows(ready, spent) <= target) {
            return PlanetLayout.THREE_LANES;
        }
        if (namesFitTwoLanes) {
            int halfLane = columnWidths[0] / 2;
            return chipsBesideRows(ready, spent, halfLane) <= Math.max(ready, spent)
                    ? PlanetLayout.CHIPS_BESIDE
                    : PlanetLayout.TWO_LANES;
        }
        setColumnWidths(inner, chipWeights(), cardsShown);
        return PlanetLayout.CHIPS_BELOW;
    }

    private int planetTarget() {
        return Math.max(MIN_PLANET_ROWS, otherColumnRows());
    }

    private int chipsBelowRows() {
        int ready = ready(Category.PLANETS).size();
        int spent = spent(Category.PLANETS).size();
        return ready + (spent == 0 ? 0 : 1 + ceilDiv(spent, chipsPerRow(columnWidths[0])));
    }

    private int stripWidth() {
        return width - 2 * PAD;
    }

    private int spentStripHeight() {
        if (!spentStrip) {
            return 0;
        }
        int rows = ceilDiv(spent(Category.PLANETS).size(), chipsPerRow(stripWidth()));
        return 12 + HEADER_HEIGHT + rows * rowHeight + 4;
    }

    private int otherColumnRows() {
        int techRows = ceilDiv(facts.in(Category.TECH).size(), techColumns());
        int leaderRows = facts.in(Category.LEADERS).size();
        int cardRows = facts.in(Category.CARDS).size();
        int secretsRows = ceilDiv(secretsColumnHeight(), rowHeight);
        int unitRows = ceilDiv(unitGridHeight(), rowHeight);
        return Math.max(Math.max(techRows, leaderRows), Math.max(cardRows, Math.max(secretsRows, unitRows)));
    }

    private static int threeLaneRows(int ready, int spent) {
        return Math.max(ceilDiv(Math.max(ready, spent), 2), Math.min(ready, spent));
    }

    private int chipsBesideRows(int ready, int spent, int laneWidth) {
        return Math.max(ready, spent == 0 ? 0 : ceilDiv(spent, chipsPerRow(laneWidth)));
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
        return switch (planetLayout) {
            case TWO_LANES -> Math.max(ready, spent);
            case THREE_LANES -> threeLaneRows(ready, spent);
            case CHIPS_BESIDE -> chipsBesideRows(ready, spent, columnWidths[0] / 2);
            case CHIPS_BELOW -> spentStrip ? ready : chipsBelowRows();
        };
    }

    private static int chipsPerRow(int laneWidth) {
        return Math.max(1, (laneWidth + CHIP_STEP - CHIP_WIDTH) / CHIP_STEP);
    }

    private int techColumns() {
        return Math.clamp(columnWidths[2] / TECH_SUB_COLUMN_MIN, 1, 2);
    }

    private int unitColumns() {
        return Math.clamp(columnWidths[5] / UNIT_CELL_MIN, 2, 3);
    }

    private static boolean fitsOneRow(int identity, List<Integer> groups, int gap, int width) {
        int natural = identity
                + groups.size() * gap
                + groups.stream().mapToInt(Integer::intValue).sum();
        return natural <= width - 2 * PAD;
    }

    private List<Slot> layoutTopBar() {
        int available = width - 2 * PAD;
        List<Slot> slots = new ArrayList<>();
        List<Integer> rowGroups = new ArrayList<>();
        int row = 0;
        int start = identityWidth + dividerGap;
        int used = start;
        for (int group = 0; group < groupWidths.size(); group++) {
            int needed = (rowGroups.isEmpty() ? 0 : dividerGap) + groupWidths.get(group);
            if (!rowGroups.isEmpty() && used + needed > available) {
                placeRow(slots, row, start, rowGroups, available);
                row++;
                start = 0;
                used = 0;
                rowGroups = new ArrayList<>();
                needed = groupWidths.get(group);
            }
            rowGroups.add(group);
            used += needed;
        }
        placeRow(slots, row, start, rowGroups, available);
        return List.copyOf(slots);
    }

    private void placeRow(List<Slot> slots, int row, int start, List<Integer> groups, int available) {
        int natural = groups.stream().mapToInt(groupWidths::get).sum() + (groups.size() - 1) * dividerGap;
        int extra = row > 0 ? 0 : Math.max(0, (available - start - natural) / groups.size());
        int left = start;
        for (int group : groups) {
            int groupWidth = groupWidths.get(group) + extra;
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
        if (spentStrip) {
            int stripTop = y + bodyBottom();
            List<Item> spent = spent(Category.PLANETS);
            g2.setColor(DossierPaint.EDGE);
            g2.drawLine(x + PAD, stripTop, x + width - PAD, stripTop);
            heading(g2, "PLANETS SPENT", String.valueOf(spent.size()), x + PAD, stripTop + 8);
            drawSpentChips(g2, spent, x + PAD, stripTop + 8 + HEADER_HEIGHT, stripWidth());
        }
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
            DossierPaint.divider(g2, x + PAD + identityWidth, y + 14, y + barHeight - 14);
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
        drawCaption(g2, captions, groupCaptions.get(slot.group()), left, rowTop);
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
        g2.setColor(DossierPaint.TEXT);
        int textWidth = identityWidth - IDENTITY_TEXT_INSET;
        ImageText.drawString(
                g2, fitShrinking(g2, name.toUpperCase(Locale.ROOT), textWidth, NAME_SIZE, MIN_NAME_SIZE), x, baseline);
        String faction = player.getFactionModel() == null
                ? player.getFaction()
                : player.getFactionModel().getFactionName();
        g2.setFont(Fonts.ti(14));
        g2.setColor(DossierPaint.MUTED);
        ImageText.drawString(
                g2,
                DossierPaint.fit(g2.getFontMetrics(), faction.toUpperCase(Locale.ROOT), textWidth),
                x,
                baseline + 20);
        ColorModel colour = Mapper.getColor(player.getColor());
        g2.setColor(ColorUtil.getPlayerMainColor(player));
        g2.fillOval(x, baseline + 28, 12, 12);
        g2.setColor(DossierPaint.MUTED);
        String colourName = colour == null ? player.getColor() : colour.getDisplayName();
        ImageText.drawString(g2, colourName.toUpperCase(Locale.ROOT), x + 18, baseline + 39);
    }

    private void drawCaption(Graphics2D g2, boolean captions, String caption, int x, int y) {
        if (captions) {
            DossierPaint.caption(g2, caption, x, y + 28);
        }
    }

    private void drawStrategyCards(Graphics2D g2, Header header, int x, int baseline, int maxWidth) {
        List<Integer> shown = new ArrayList<>();
        if (player.hasTheZeroToken()) shown.add(0);
        if (player.hasAbility("patience")) shown.add(9);
        shown.addAll(header.strategyCards());
        if (shown.isEmpty()) {
            DossierPaint.text(g2, "-", 30, DossierPaint.DIM, x, baseline);
            return;
        }
        int kyroHeroCard = ButtonHelper.getKyroHeroSC(game);
        int cursor = x;
        for (int strategyCard : shown) {
            Color colour = ColorUtil.getSCColor(strategyCard, game);
            boolean played = Color.GRAY.equals(colour);
            String label = String.valueOf(strategyCard == kyroHeroCard ? 9 : strategyCard);
            int start = cursor;
            cursor = DossierPaint.text(g2, label, 36, played ? DossierPaint.MUTED : colour, cursor, baseline);
            if (played) {
                drawPlayedCross(g2, start, baseline, cursor - start);
            }
            cursor += 6;
            if (shown.size() == 1) {
                String name = game.getStrategyCardModelByInitiative(strategyCard)
                        .map(model -> model.getName().toUpperCase(Locale.ROOT))
                        .orElse("");
                g2.setFont(Fonts.ti(16));
                g2.setColor(played ? DossierPaint.DIM : DossierPaint.MUTED);
                ImageText.drawString(
                        g2, DossierPaint.fit(g2.getFontMetrics(), name, x + maxWidth - cursor), cursor, baseline - 4);
            }
            cursor += 10;
        }
    }

    private static void drawPlayedCross(Graphics2D g2, int x, int baseline, int width) {
        g2.setColor(DossierPaint.WARNING);
        g2.setStroke(new BasicStroke(3f));
        int top = baseline - 30;
        g2.drawLine(x - 2, top, x + width + 2, baseline + 2);
        g2.drawLine(x - 2, baseline + 2, x + width + 2, top);
    }

    @Nullable
    private String seatLabel() {
        if (player.isEliminated()) return ImageLabels.eliminated(language);
        if (player.isDummy()) return ImageLabels.dummy(language);
        if (player.isNpc()) return ImageLabels.npc(language);
        return null;
    }

    private void drawStatus(Graphics2D g2, Header header, int x, int baseline) {
        int cursor = x;
        String seatLabel = seatLabel();
        if (seatLabel != null) {
            cursor = pill(g2, seatLabel, DossierPaint.WARNING, cursor, baseline);
        }
        if (header.active()) {
            cursor = pill(g2, ImageLabels.active(language), DossierPaint.READY, cursor, baseline);
        }
        if (header.passed()) {
            cursor = pill(g2, ImageLabels.passed(language), DossierPaint.MUTED, cursor, baseline);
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
                .collect(Collectors.groupingBy(DossierPaint::fragmentIcon, TreeMap::new, Collectors.counting()));
        boolean grouped = fragments.size() * FRAGMENT_STEP > maxWidth;
        int icons = grouped ? counts.size() : fragments.size();
        int iconSize = Math.clamp(maxWidth / Math.max(1, icons) - 4, 18, 30);
        int cursor = x;
        for (Map.Entry<String, Long> type : counts.entrySet()) {
            long shown = grouped ? 1 : type.getValue();
            for (long copy = 0; copy < shown; copy++) {
                BufferedImage fragment = EmojiImages.get(type.getKey(), iconSize);
                cursor += EmojiImages.draw(g2, fragment, cursor, baseline - iconSize + 4, false) + 4;
            }
            if (grouped && type.getValue() > 1) {
                cursor = DossierPaint.text(g2, String.valueOf(type.getValue()), 20, DossierPaint.TEXT, cursor, baseline)
                        + 8;
            }
        }
    }

    private void drawBody(Graphics2D g2, int x, int top) {
        int[] lefts = new int[COLUMNS];
        int cursor = x;
        for (int column = 0; column < COLUMNS; column++) {
            lefts[column] = cursor;
            if (columnWidths[column] > 0) {
                cursor += columnWidths[column] + GAP;
            }
        }
        int bottom = top + HEADER_HEIGHT + listHeight;
        for (int column = 0; column < COLUMNS; column++) {
            if (columnWidths[column] == 0) {
                continue;
            }
            if (style == PlayerAreaStyle.DRAWN) {
                DossierPaint.panel(g2, lefts[column] - 6, top - 8, columnWidths[column] + 12, bottom - top + 14);
            } else if (column > 0) {
                DossierPaint.divider(g2, lefts[column] - GAP / 2, top - 4, bottom);
            }
        }
        drawPlanets(g2, lefts[0], top, columnWidths[0]);
        drawList(g2, facts.in(Category.LEADERS), "LEADERS", lefts[1], top, columnWidths[1]);
        drawTechnology(g2, lefts[2], top, columnWidths[2]);
        if (columnWidths[CARDS_COLUMN] > 0) {
            drawList(g2, facts.in(Category.CARDS), "RELICS & PNS", lefts[3], top, columnWidths[3]);
        }
        drawSecretsAndFleet(g2, lefts[4], top, columnWidths[4]);
        drawUnits(g2, lefts[5], top, columnWidths[5]);
    }

    private void drawSecretsAndFleet(Graphics2D g2, int x, int top, int columnWidth) {
        List<Item> secrets = facts.in(Category.SECRETS);
        long scored = secrets.stream().filter(secret -> !secret.isSpent()).count();
        long held = secrets.size() - scored;
        String count = secrets.isEmpty() ? "-" : scored + (held > 0 ? " · " + held + " held, Search Warrant" : "");
        heading(g2, "SCORED SECRETS", count, x, top);
        for (int index = 0; index < secrets.size(); index++) {
            drawRow(g2, secrets.get(index), x, top + HEADER_HEIGHT + index * rowHeight, columnWidth - 6);
        }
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
                .filter(item -> item.state() != State.PURGED)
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
        heading(g2, "PLANETS READY", String.valueOf(ready.size()), x, top);
        switch (planetLayout) {
            case CHIPS_BELOW -> {
                drawPlanetLane(g2, ready, x, top, columnWidth, 1);
                int chipsTop = top + HEADER_HEIGHT + ready.size() * rowHeight;
                if (!spent.isEmpty() && !spentStrip) {
                    heading(g2, "SPENT", String.valueOf(spent.size()), x, chipsTop - 4);
                    drawSpentChips(g2, spent, x, chipsTop + rowHeight, columnWidth);
                }
            }
            case CHIPS_BESIDE -> {
                int half = columnWidth / 2;
                drawPlanetLane(g2, ready, x, top, half, 1);
                heading(g2, "SPENT", String.valueOf(spent.size()), x + half, top);
                drawSpentChips(g2, spent, x + half, top + HEADER_HEIGHT, half);
            }
            default -> {
                int lanes = planetLayout == PlanetLayout.THREE_LANES ? 3 : 2;
                int subWidth = columnWidth / lanes;
                int readyColumns = lanes == 3 && ready.size() >= spent.size() ? 2 : 1;
                int spentX = x + readyColumns * subWidth;
                heading(g2, "SPENT", String.valueOf(spent.size()), spentX, top);
                drawPlanetLane(g2, ready, x, top, subWidth, readyColumns);
                drawPlanetLane(g2, spent, spentX, top, subWidth, lanes - readyColumns);
            }
        }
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
        String totalsLabel = "READY / TOTAL";
        if (cursor + 16 + DossierPaint.width(g2, totalsLabel, 14) <= x + columnWidth) {
            DossierPaint.text(g2, totalsLabel, 14, DossierPaint.DIM, cursor + 16, summaryY);
        }
    }

    private void drawSpentChips(Graphics2D g2, List<Item> spent, int x, int top, int laneWidth) {
        int perRow = chipsPerRow(laneWidth);
        for (int index = 0; index < spent.size(); index++) {
            int chipX = x + (index % perRow) * CHIP_STEP;
            int chipY = top + (index / perRow) * rowHeight;
            drawPlanetChip(g2, spent.get(index), chipX, chipY);
        }
    }

    private void drawPlanetChip(Graphics2D g2, Item planet, int x, int y) {
        RoundRectangle2D chip = DossierPaint.roundRect(x, y + 2, CHIP_WIDTH, rowHeight - 5, 10);
        g2.setColor(DossierPaint.CHIP_SPENT);
        g2.fill(chip);
        DossierPaint.hatch(g2, chip);
        int iconTop = y + (rowHeight - ICON) / 2;
        EmojiImages.draw(g2, icon(planet, ICON), x + 3, iconTop, true);
        drawMarkersOnIcon(g2, planet, 0, x + 3 + ICON - BADGE_SIZE + 4, iconTop);
        int numberTop = y + (rowHeight - SMALL_ICON) / 2;
        int influenceX = x + CHIP_WIDTH - SMALL_ICON - 3;
        int resourcesX = influenceX - SMALL_ICON;
        drawNumber(g2, "Resources_", planet.resources(), DossierPaint.RESOURCES, resourcesX, numberTop, true);
        drawNumber(g2, "Influence_", planet.influence(), DossierPaint.INFLUENCE, influenceX, numberTop, true);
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
        int iconX = textX;
        int iconWidth = EmojiImages.draw(g2, icon(item, ICON), textX, iconTop, spent);
        textX += iconWidth > 0 ? iconWidth + 6 : 0;
        int markersShown = markersThatFit(item, x + rowWidth - textX);
        drawMarkersOnIcon(g2, item, markersShown, iconX + ICON - BADGE_SIZE + 4, iconTop);
        int reserve = rightSideWidth(item, markersShown) + 6;
        g2.setColor(textColour(item));
        String name = item.kind() == PlayerAreaFacts.Kind.SECRET && item.amount() > 0
                ? "(" + item.amount() + ") " + item.name()
                : item.name();
        String label = shrinkToFit(g2, name.toUpperCase(Locale.ROOT), x + rowWidth - textX - reserve);
        int baseline = y + rowHeight / 2 + 7;
        ImageText.drawString(g2, label, textX, baseline);
        if (item.state() == State.PURGED) {
            int strikeY = baseline - g2.getFontMetrics().getAscent() / 3;
            g2.drawLine(textX, strikeY, textX + ImageText.stringWidth(g2, label), strikeY);
        }
        drawRightSide(g2, item, x + rowWidth - 4, y, markersShown);
    }

    private void drawMarkersOnIcon(Graphics2D g2, Item item, int markersShown, int x, int iconTop) {
        if (item.kind() != PlayerAreaFacts.Kind.PLANET) {
            return;
        }
        List<BufferedImage> rest = planetMarkers(item);
        rest = rest.subList(markersShown, rest.size());
        for (int index = 0; index < Math.min(rest.size(), 2); index++) {
            int badgeY = index == 0 ? iconTop - 3 : iconTop + ICON - BADGE_SIZE + 3;
            BufferedImage badge = ImageHelper.scale(rest.get(index), BADGE_SIZE, BADGE_SIZE);
            g2.drawImage(badge, x, badgeY, null);
        }
    }

    private int markersThatFit(Item item, int roomAfterIcon) {
        if (item.kind() != PlayerAreaFacts.Kind.PLANET) {
            return 0;
        }
        int free = roomAfterIcon - rightSideWidth(item, 0) - 6 - MIN_NAME_WIDTH;
        return Math.clamp(free / (SMALL_ICON + 2), 0, planetMarkers(item).size());
    }

    private static String shrinkToFit(Graphics2D g2, String text, int maxWidth) {
        return fitShrinking(g2, text, maxWidth, TEXT_SIZE, MIN_TEXT_SIZE);
    }

    private static String fitShrinking(Graphics2D g2, String text, int maxWidth, int largest, int smallest) {
        for (int size = largest; size >= smallest; size--) {
            g2.setFont(Fonts.ti(size));
            if (ImageText.stringWidth(g2, text) <= maxWidth) {
                return text;
            }
        }
        return DossierPaint.fit(g2.getFontMetrics(), text, maxWidth);
    }

    private Color textColour(Item item) {
        if (item.state() == State.PURGED) return DossierPaint.withAlpha(DossierPaint.WARNING, 170);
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
                yield model == null ? DossierPaint.MUTED : DossierPaint.techColour(DossierPaint.techType(game, model));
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

    private static boolean carriesTradeGoods(Item item) {
        return (item.kind() == PlayerAreaFacts.Kind.LEADER || item.kind() == PlayerAreaFacts.Kind.BREAKTHROUGH)
                && item.amount() > 0;
    }

    private int rightSideWidth(Item item, int markersShown) {
        if (carriesTradeGoods(item)) {
            return 2 * SMALL_ICON + 6;
        }
        if (item.kind() == PlayerAreaFacts.Kind.TECH && item.amount() > 0) {
            return SMALL_ICON + 4;
        }
        if (item.kind() != PlayerAreaFacts.Kind.PLANET) {
            return 0;
        }
        return (2 + techSkips(item).size() + markersShown) * (SMALL_ICON + 2);
    }

    private void drawRightSide(Graphics2D g2, Item item, int right, int y, int markersShown) {
        int top = y + (rowHeight - SMALL_ICON) / 2;
        if (carriesTradeGoods(item)) {
            String count = String.valueOf(item.amount());
            int countX = right - DossierPaint.width(g2, count, 18);
            EmojiImages.draw(g2, EmojiImages.get("tg", SMALL_ICON), countX - SMALL_ICON - 3, top, false);
            DossierPaint.text(g2, count, 18, DossierPaint.TRADE_GOODS, countX, top + 19);
            return;
        }
        if (item.kind() == PlayerAreaFacts.Kind.TECH && item.amount() > 0) {
            EmojiImages.draw(g2, countBadge(item.amount(), DossierPaint.MUTED), right - SMALL_ICON, top, false);
            return;
        }
        if (item.kind() != PlayerAreaFacts.Kind.PLANET) {
            return;
        }
        int influenceX = right - SMALL_ICON;
        int resourcesX = influenceX - SMALL_ICON - 2;
        drawNumber(g2, "Resources_", item.resources(), DossierPaint.RESOURCES, resourcesX, top, item.isSpent());
        drawNumber(g2, "Influence_", item.influence(), DossierPaint.INFLUENCE, influenceX, top, item.isSpent());
        int markerX = resourcesX - 4;
        for (String skip : techSkips(item)) {
            markerX -= SMALL_ICON + 2;
            EmojiImages.draw(g2, EmojiImages.get(skip, SMALL_ICON), markerX, top, item.isSpent());
        }
        for (BufferedImage marker : planetMarkers(item).subList(0, markersShown)) {
            markerX -= SMALL_ICON + 2;
            EmojiImages.draw(g2, marker, markerX, top, false);
        }
    }

    private List<BufferedImage> planetMarkers(Item item) {
        PlanetDetails details = facts.planet(item.id());
        List<BufferedImage> markers = new ArrayList<>();
        for (Marker marker : details.markers()) {
            BufferedImage image = markerImage(marker, details);
            if (image != null) {
                markers.add(image);
            }
        }
        if (details.commodities() > 0) {
            markers.add(countBadge(details.commodities(), DossierPaint.MUTED));
        }
        if (details.harvest() > 0) {
            markers.add(countBadge(details.harvest(), DossierPaint.TRADE_GOODS));
        }
        return markers;
    }

    @Nullable
    private static BufferedImage markerImage(Marker marker, PlanetDetails details) {
        return switch (marker) {
            case ATTACHMENT -> scaledResource(ImageResources.planetCard("pc_upgrade.png"));
            case TOMB -> scaledResource(ImageResources.planetCard("pc_upgrade_tomb.png"));
            case LEGENDARY_READY -> scaledResource(ImageResources.planetCard("pc_legendary_rdy.png"));
            case LEGENDARY_EXHAUSTED -> scaledResource(ImageResources.planetCard("pc_legendary_exh.png"));
            case ENCRYPTION_KEY -> scaledResource(ImageResources.planetCard("pc_tech_bentor_encryptionkey.png"));
            case GARDEN_WORLD -> scaledResource(ImageResources.tokenOrAttachment(Constants.GARDEN_WORLDS_PNG));
            case GLEDGE_CORE -> scaledResource(ImageResources.token(Constants.GLEDGE_CORE_PNG));
            case COEXIST ->
                FactionIcons.ofFaction(
                        details.coexistFaction() == null ? "coexist" : details.coexistFaction(),
                        SMALL_ICON,
                        SMALL_ICON);
        };
    }

    @Nullable
    private static BufferedImage scaledResource(@Nullable String path) {
        return path == null ? null : ImageHelper.readScaled(path, SMALL_ICON, SMALL_ICON);
    }

    private static BufferedImage countBadge(int count, Color colour) {
        BufferedImage badge = new BufferedImage(SMALL_ICON, SMALL_ICON, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = badge.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(DossierPaint.withAlpha(colour, 230));
            g2.fillRoundRect(0, 0, SMALL_ICON, SMALL_ICON, 8, 8);
            g2.setFont(Fonts.ti(count > 9 ? 12 : 15));
            g2.setColor(Color.BLACK);
            String text = String.valueOf(count);
            ImageText.drawString(g2, text, (SMALL_ICON - ImageText.stringWidth(g2, text)) / 2, 17);
        } finally {
            g2.dispose();
        }
        return badge;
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
        ImageText.drawString(g2, text, x + (SMALL_ICON - ImageText.stringWidth(g2, text)) / 2, y + 16);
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
            case PROMISSORY -> giverIcon(item, size);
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
    private BufferedImage giverIcon(Item item, int size) {
        Player giver = game.getPNOwner(item.id());
        if (giver == null || giver == player || hiddenOwners.test(giver)) {
            return EmojiImages.get("PN", size);
        }
        return FactionIcons.scaled(giver, size, size);
    }

    @Nullable
    private BufferedImage techIcon(Item item, int size) {
        TechnologyModel model = Mapper.getTech(item.id());
        if (model == null) return null;
        if (model.getFaction().isPresent()) {
            return FactionIcons.ofFaction(model.getFaction().get(), size, size);
        }
        TechnologyType type = DossierPaint.techType(game, model);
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
    private BufferedImage planetIcon(Item item, int size) {
        PlanetModel model = Mapper.getPlanet(item.id());
        if (model == null) return null;
        PlanetDetails details = facts.planet(item.id());
        if (details.homeFaction() != null) {
            return FactionIcons.ofFaction(details.homeFaction(), size, size);
        }
        if (TRIAD.equals(item.id())) return EmojiImages.get("RelicCard", size);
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
