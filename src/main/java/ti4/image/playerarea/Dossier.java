package ti4.image.playerarea;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.zephyrion.ZephyrionBountyHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.image.draw.BountyMarker;
import ti4.image.draw.ColorUtil;
import ti4.image.draw.FactionIcons;
import ti4.image.draw.ImageLabels;
import ti4.image.draw.ImageText;
import ti4.image.io.Fonts;
import ti4.image.io.ImageHelper;
import ti4.image.io.ImageResources;
import ti4.model.BreakthroughModel;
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
import ti4.service.playerarea.PlayerAreaText;
import ti4.settings.users.PlayerAreaStyle;

final class Dossier {

    static final int MIN_WIDTH = 1400;
    private static final int PAD = 14;
    private static final int GAP = 16;
    private static final int ICON = 30;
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
    private static final int UNIT_STATS_CELL = 140;
    private static final int UNIT_BADGE = 22;
    private static final int UNIT_BADGE_TEXT = 15;
    private static final int FACTION_UNIT_DOT = 10;
    private static final int UNIT_CORNER_BADGE = 16;
    private static final int UNIT_BADGE_BESIDE_CELL = 104;
    private static final int UNIT_ICON = 30;
    private static final int UNIT_BOUNTY_MARKER = 18;
    private static final Color UNIT_UPGRADED = new Color(0xe0b13c);
    private static final Color UPGRADED_FILL = new Color(0x70581e);
    private static final Color FACTION_UPGRADED_FILL = new Color(0x205f35);
    private static final Color FACTION_UNIT_MARKER = new Color(0x329955);
    private static final int TECH_SUB_COLUMN_MIN = 230;
    private static final int CROWDED_TECH = 12;
    private static final int CROWDED_TECH_LANE_MIN = 150;
    private static final int PLANET_SUB_COLUMN_MIN = 165;
    private static final int PLANET_NAME_LANE_MIN = 210;
    private static final int CARDS_COLUMN = 3;
    private static final double CHIP_PLANET_WEIGHT = 2.4;
    private static final double CHIP_LEADER_WEIGHT = 2.0;
    private static final int NAME_SIZE = 26;
    private static final int MIN_NAME_SIZE = 18;
    private static final int MIN_PLANET_ROWS = 3;
    private static final double PLANET_WIDE_WEIGHT = 4.2;
    private static final double MAX_GROWTH = 1.5;
    private static final double MAX_SHRINK = 0.6;
    private static final int ROW_SLACK = 16;
    private static final int IDENTITY_WIDTH = 320;
    private static final int COMPACT_IDENTITY_WIDTH = 240;
    private static final int IDENTITY_TEXT_INSET = 80;
    private static final int COMPACT_DIVIDER_GAP = 10;
    private static final int GROUP_PADDING = 16;
    private static final int STRATEGY_NAME_ROOM = 110;
    private static final int EMOJI_BAR_MIDDLE = 37;
    private static final int CAPTION_BAR_MIDDLE = 61;
    private static final int SUB_LINE = 31;
    private static final int IDENTITY_BLOCK_CENTRE = 10;
    private static final int RIBBON = 46;
    private static final int RIBBON_LABEL_SIZE = 26;
    private static final Color SPEAKER_RED = new Color(0xc8342f);
    private static final String VOLTRON_ALIAS = "naaz_voltron";
    private static final String VOLTRON_DECAL = "Voltron.png";
    private static final String TRIAD = "triad";
    private static final int FLEET_TABLE_HEIGHT = 92;
    private static final int FLEET_MIN_WIDTH = 200;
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
    private final int outerWidth;
    private final int ribbon;
    private final int width;
    private final int[] columnWidths = new int[COLUMNS];
    private final int[] naturalWidths;
    private final int techLaneWidth;
    private final int barHeight;
    private final int barIcon;
    private final int normalGap;
    private final List<Group> ownGroups;
    private final Map<Group, Integer> normalWidths;
    private final Map<Group, Integer> compactWidths;
    private int dividerGap;
    private int identityWidth;
    private boolean compactBar;
    private final boolean strategyNames;
    private List<Slot> topSlots;
    private int topHeight;
    private final int rowHeight;
    private final PlanetLayout planetLayout;
    private final boolean spentStrip;
    private final int listHeight;
    private final DossierExtras extras;
    private final DossierFooter footer;

    private record Slot(Group group, int row, int left, int width) {}

    private enum Group {
        STRATEGY(Msg.of("image.dossier.strategy"), Msg.of("image.dossier.strategyShort")),
        TOKENS(Msg.of("image.dossier.tokens"), Msg.of("image.dossier.tokensShort")),
        HAND(Msg.of("image.dossier.hand"), Msg.of("image.dossier.handShort")),
        TRADE(Msg.of("image.dossier.trade"), Msg.of("image.dossier.tradeShort")),
        READY(Msg.of("image.dossier.readyToSpend"), Msg.of("image.dossier.ready")),
        FRAGMENTS(Msg.of("image.dossier.fragments"), Msg.of("image.dossier.fragments")),
        STATUS(Msg.of("image.dossier.status"), Msg.of("image.dossier.status")),
        VICTORY_POINTS(Msg.of("image.dossier.victoryPoints"), Msg.of("image.stats.vp"));

        private final Msg caption;
        private final Msg compactCaption;

        Group(Msg caption, Msg compactCaption) {
            this.caption = caption;
            this.compactCaption = compactCaption;
        }

        private String label(boolean compact, SupportedLanguage language) {
            return (compact ? compactCaption : caption).build(language);
        }
    }

    private enum PlanetLayout {
        TWO_LANES,
        THREE_LANES,
        CHIPS_BESIDE,
        CHIPS_BELOW
    }

    private Dossier(PlayerAreaContext ctx, Player player, PlayerAreaStyle style, int width, boolean besideOthers) {
        this.game = ctx.game();
        this.language = ctx.language();
        this.player = player;
        this.hiddenOwners = owner -> ctx.hidesStatsInArea(player, owner);
        this.facts = PlayerAreaFacts.of(game, player, hiddenOwners);
        this.style = style;
        this.outerWidth = width;
        this.ribbon = facts.header().speaker() && !player.isEliminated() ? RIBBON : 0;
        this.width = width - ribbon;
        this.strategyNames = !besideOthers;
        this.barHeight = style == PlayerAreaStyle.EMOJI ? 78 : 100;
        this.barIcon = style == PlayerAreaStyle.EMOJI ? 40 : 30;
        this.rowHeight = style == PlayerAreaStyle.DRAWN ? 42 : 34;
        this.normalGap = style == PlayerAreaStyle.EMOJI ? 10 : 22;
        this.ownGroups = shownGroups();
        this.normalWidths = groupWidths(ownGroups, false);
        this.compactWidths = groupWidths(ownGroups, true);
        alignTopBars(List.of(this));
        this.techLaneWidth = techLane(ctx.g2());
        this.naturalWidths = naturalColumnWidths(ctx.g2());
        boolean cardsShown = !facts.in(Category.CARDS).isEmpty();
        int visibleColumns = cardsShown ? COLUMNS : COLUMNS - 1;
        int inner = this.width - 2 * PAD - (visibleColumns - 1) * GAP;
        setColumnWidths(inner, WEIGHTS, cardsShown);
        this.planetLayout = choosePlanetLayout(inner, cardsShown);
        switch (planetLayout) {
            case THREE_LANES -> setColumnWidths(inner, withWidePlanets(), cardsShown);
            case CHIPS_BELOW -> setColumnWidths(inner, chipWeights(), cardsShown);
            default -> setColumnWidths(inner, WEIGHTS, cardsShown);
        }
        this.spentStrip = planetLayout == PlanetLayout.CHIPS_BELOW && chipsBelowRows() > planetTarget();
        this.listHeight = listHeight();
        this.extras = player.isEliminated()
                ? DossierExtras.of(ctx, player, style, 0)
                : DossierExtras.of(ctx, player, style, this.width - 2 * PAD);
        this.footer =
                DossierFooter.of(ctx.g2(), game, extras, facts.in(Category.ABILITIES), this.width - 2 * PAD, language);
    }

    static Dossier of(PlayerAreaContext ctx, Player player, PlayerAreaStyle style, int width, boolean besideOthers) {
        return new Dossier(ctx, player, style, width, besideOthers);
    }

    static void alignTopBars(List<Dossier> dossiers) {
        List<Dossier> oneRow = dossiers.stream()
                .filter(dossier -> planTopBar(List.of(dossier)).rows() == 1)
                .toList();
        TopBarPlan shared = oneRow.isEmpty() ? null : planTopBar(oneRow);
        for (Dossier dossier : dossiers) {
            dossier.applyTopBar(oneRow.contains(dossier) ? shared : planTopBar(List.of(dossier)));
        }
    }

    private record TopBarPlan(boolean compact, int gap, int identity, int reserved, List<Slot> slots) {
        int rows() {
            return slots.getLast().row() + 1;
        }
    }

    private static TopBarPlan planTopBar(List<Dossier> dossiers) {
        Dossier first = dossiers.getFirst();
        int reserved =
                dossiers.stream().mapToInt(dossier -> dossier.ribbon).max().orElse(0);
        List<Group> groups = Arrays.stream(Group.values())
                .filter(group -> dossiers.stream().anyMatch(dossier -> dossier.ownGroups.contains(group)))
                .toList();
        Map<Group, Integer> normal = widest(dossiers, false);
        Map<Group, Integer> compact = widest(dossiers, true);
        int barWidth = first.outerWidth - reserved;
        int padCut = 0;
        while (padCut < GROUP_PADDING
                && !fitsOneRow(COMPACT_IDENTITY_WIDTH, trimmed(compact, padCut), COMPACT_DIVIDER_GAP, barWidth)) {
            padCut += GROUP_PADDING / 4;
        }
        compact = trimmed(compact, padCut);
        boolean compactBar = !fitsOneRow(IDENTITY_WIDTH, normal, first.normalGap, barWidth)
                && fitsOneRow(COMPACT_IDENTITY_WIDTH, compact, COMPACT_DIVIDER_GAP, barWidth);
        int gap = compactBar ? Math.min(first.normalGap, COMPACT_DIVIDER_GAP) : first.normalGap;
        int identity = compactBar ? COMPACT_IDENTITY_WIDTH : IDENTITY_WIDTH;
        List<Slot> slots = layoutTopBar(groups, compactBar ? compact : normal, identity, gap, barWidth - 2 * PAD);
        return new TopBarPlan(compactBar, gap, identity, reserved, slots);
    }

    private void applyTopBar(TopBarPlan plan) {
        int shift = plan.reserved() - ribbon;
        compactBar = plan.compact();
        dividerGap = plan.gap();
        identityWidth = plan.identity() + shift;
        topSlots = plan.slots().stream()
                .map(slot -> new Slot(slot.group(), slot.row(), slot.left() + shift, slot.width()))
                .toList();
        topHeight = plan.rows() * barHeight;
    }

    private static Map<Group, Integer> trimmed(Map<Group, Integer> widths, int cut) {
        Map<Group, Integer> result = new EnumMap<>(Group.class);
        widths.forEach((group, width) -> result.put(group, width - cut));
        return result;
    }

    private static Map<Group, Integer> widest(List<Dossier> dossiers, boolean compact) {
        Map<Group, Integer> widths = new EnumMap<>(Group.class);
        for (Dossier dossier : dossiers) {
            (compact ? dossier.compactWidths : dossier.normalWidths)
                    .forEach((group, width) -> widths.merge(group, width, Math::max));
        }
        return widths;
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
        return footer.height();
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
        int[] shares = new int[COLUMNS];
        for (int column = 0; column < COLUMNS; column++) {
            shares[column] = (int) (inner * weights.get(column) / total);
        }
        fitToContent(shares, weights);
    }

    private void fitToContent(int[] shares, List<Double> weights) {
        int[] surplus = new int[COLUMNS];
        int[] deficit = new int[COLUMNS];
        int totalSurplus = 0;
        int totalDeficit = 0;
        for (int column = 0; column < COLUMNS; column++) {
            if (weights.get(column) == 0) {
                continue;
            }
            int floor = (int) (shares[column] * MAX_SHRINK);
            int cap = (int) (shares[column] * MAX_GROWTH);
            surplus[column] = Math.max(0, shares[column] - Math.max(floor, naturalWidths[column]));
            deficit[column] = Math.max(0, Math.min(naturalWidths[column], cap) - shares[column]);
            totalSurplus += surplus[column];
            totalDeficit += deficit[column];
        }
        int moved = Math.min(totalSurplus, totalDeficit);
        int used = 0;
        for (int column = 0; column < COLUMNS; column++) {
            int given = moved == 0 ? 0 : (int) ((long) surplus[column] * moved / totalSurplus);
            int taken = moved == 0 ? 0 : (int) ((long) deficit[column] * moved / totalDeficit);
            columnWidths[column] = shares[column] - given + taken;
            used += columnWidths[column];
        }
        columnWidths[0] += Arrays.stream(shares).sum() - used;
    }

    private int[] naturalColumnWidths(Graphics2D measuring) {
        int[] natural = new int[COLUMNS];
        natural[0] = 2 * (widestRow(measuring, facts.in(Category.PLANETS)) + 10);
        natural[1] = widestRow(measuring, facts.in(Category.LEADERS)) + 6;
        List<Item> techs = facts.in(Category.TECH);
        int techLanes = techs.size() > 6 ? 2 : 1;
        natural[2] = techLane(measuring) * techLanes;
        natural[CARDS_COLUMN] = widestRow(measuring, facts.in(Category.CARDS)) + 6;
        natural[4] = Math.max(FLEET_MIN_WIDTH, widestRow(measuring, facts.in(Category.SECRETS)) + 6);
        natural[5] = facts.in(Category.UNITS).size() > 2 ? 3 * UNIT_STATS_CELL : 2 * UNIT_CELL_MIN;
        return natural;
    }

    private int techLane(Graphics2D measuring) {
        return Math.max(TECH_SUB_COLUMN_MIN, widestRow(measuring, facts.in(Category.TECH)) + 10);
    }

    private int widestRow(Graphics2D measuring, List<Item> items) {
        int widest = 0;
        for (Item item : items) {
            widest = Math.max(widest, naturalRowWidth(measuring, item));
        }
        return widest;
    }

    private int naturalRowWidth(Graphics2D measuring, Item item) {
        int width = ICON + 6 + rightSideWidth(item, 0) + 6 + ROW_SLACK;
        if (item.state() == State.LOCKED) {
            width += 22;
        }
        if (style == PlayerAreaStyle.DRAWN) {
            width += 14;
        }
        return width + DossierPaint.width(measuring, rowName(item).toUpperCase(Locale.ROOT), TEXT_SIZE);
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
        int half = columnWidths[2] / 2;
        boolean roomy = half >= techLaneWidth;
        boolean crowded = facts.in(Category.TECH).size() > CROWDED_TECH && half >= CROWDED_TECH_LANE_MIN;
        return roomy || crowded ? 2 : 1;
    }

    private int unitColumns() {
        return Math.clamp(columnWidths[5] / UNIT_CELL_MIN, 2, 3);
    }

    private static boolean fitsOneRow(int identity, Map<Group, Integer> groups, int gap, int width) {
        int natural = identity
                + groups.size() * gap
                + groups.values().stream().mapToInt(Integer::intValue).sum();
        return natural <= width - 2 * PAD;
    }

    private List<Group> shownGroups() {
        Header header = facts.header();
        List<Group> groups = new ArrayList<>();
        for (Group group : Group.values()) {
            boolean empty = switch (group) {
                case FRAGMENTS -> header.fragments().isEmpty();
                case STATUS -> !hasStatus(header);
                default -> false;
            };
            if (!empty) {
                groups.add(group);
            }
        }
        return List.copyOf(groups);
    }

    private boolean hasStatus(Header header) {
        return seatLabel() != null
                || header.active()
                || header.passed()
                || !header.needsToFollow().isEmpty()
                || header.speaker() && ribbon == 0;
    }

    private Map<Group, Integer> groupWidths(List<Group> groups, boolean compact) {
        Map<Group, Integer> widths = new EnumMap<>(Group.class);
        BufferedImage scratch = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D measuring = scratch.createGraphics();
        try {
            for (Group group : groups) {
                int content = drawGroupContent(measuring, facts.header(), group, 0, barMiddle(0), 0);
                if (!compact
                        && strategyNames
                        && group == Group.STRATEGY
                        && strategyCardsShown().size() == 1) {
                    content += STRATEGY_NAME_ROOM;
                }
                if (style != PlayerAreaStyle.EMOJI) {
                    String caption = group.label(compact, language);
                    content = Math.max(content, DossierPaint.width(measuring, caption, 14));
                }
                widths.put(group, content + GROUP_PADDING);
            }
        } finally {
            measuring.dispose();
        }
        return widths;
    }

    private static List<Slot> layoutTopBar(
            List<Group> groups, Map<Group, Integer> groupWidths, int identity, int dividerGap, int available) {
        List<Slot> slots = new ArrayList<>();
        List<Group> rowGroups = new ArrayList<>();
        int row = 0;
        int start = identity + dividerGap;
        int used = start;
        for (Group group : groups) {
            int needed = (rowGroups.isEmpty() ? 0 : dividerGap) + groupWidths.get(group);
            if (!rowGroups.isEmpty() && used + needed > available) {
                placeRow(slots, row, start, rowGroups, groupWidths, dividerGap, available);
                row++;
                start = 0;
                used = 0;
                rowGroups = new ArrayList<>();
                needed = groupWidths.get(group);
            }
            rowGroups.add(group);
            used += needed;
        }
        placeRow(slots, row, start, rowGroups, groupWidths, dividerGap, available);
        return List.copyOf(slots);
    }

    private static void placeRow(
            List<Slot> slots,
            int row,
            int start,
            List<Group> groups,
            Map<Group, Integer> groupWidths,
            int dividerGap,
            int available) {
        int natural = groups.stream().mapToInt(groupWidths::get).sum() + (groups.size() - 1) * dividerGap;
        int extra = row > 0 ? 0 : Math.max(0, (available - start - natural) / groups.size());
        int left = start;
        for (Group group : groups) {
            int groupWidth = groupWidths.get(group) + extra;
            slots.add(new Slot(group, row, left, groupWidth));
            left += groupWidth + dividerGap;
        }
    }

    private int listHeight() {
        int techRows = ceilDiv(facts.in(Category.TECH).size(), techColumns());
        int planetRows = planetRows();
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

    void draw(Graphics2D g2, int frameX, int y) {
        int height = height();
        drawFrame(g2, frameX, y, height);
        if (ribbon > 0) {
            drawSpeakerRibbon(g2, frameX, y, height);
        }
        int x = frameX + ribbon;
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
            heading(
                    g2,
                    Msg.of("image.dossier.planetsSpent").build(language),
                    String.valueOf(spent.size()),
                    x + PAD,
                    stripTop + 8);
            drawSpentChips(g2, spent, x + PAD, stripTop + 8 + HEADER_HEIGHT, stripWidth());
        }
        if (extras.height() > 0) {
            g2.setColor(DossierPaint.EDGE);
            g2.drawLine(x + PAD, y + extrasTop(), x + width - PAD, y + extrasTop());
            extras.draw(g2, x + PAD, y + extrasTop() + 12);
        }
        if (footer.height() > 0) {
            g2.setColor(DossierPaint.EDGE);
            g2.drawLine(x + PAD, y + footerTop(), x + width - PAD, y + footerTop());
            footer.draw(g2, x + PAD, y + footerTop());
        }
    }

    private void drawFrame(Graphics2D g2, int x, int y, int height) {
        Color main = ColorUtil.getPlayerMainColor(player);
        g2.setColor(DossierPaint.BACKGROUND);
        g2.fillRect(x, y, outerWidth, height);
        if (style == PlayerAreaStyle.DRAWN) {
            g2.setColor(DossierPaint.withAlpha(main, 200));
            g2.setStroke(new BasicStroke(3f));
            g2.drawRoundRect(x + 2, y + 2, outerWidth - 4, height - 4, 22, 22);
        } else {
            g2.setColor(main);
            g2.setStroke(new BasicStroke(2f));
            g2.drawRect(x + 1, y + 1, outerWidth - 3, height - 3);
        }
    }

    private void drawSpeakerRibbon(Graphics2D g2, int x, int y, int height) {
        int inset = 3;
        Graphics2D strip = (Graphics2D) g2.create();
        try {
            if (style == PlayerAreaStyle.DRAWN) {
                strip.clip(DossierPaint.roundRect(x + 3, y + 3, outerWidth - 6, height - 6, 22));
            }
            strip.setColor(SPEAKER_RED);
            strip.fillRect(x + inset, y + inset, RIBBON - 4, height - 2 * inset);
        } finally {
            strip.dispose();
        }
        int stripWidth = RIBBON - 4;
        int tokenThickness = stripWidth - 8;
        BufferedImage token = EmojiImages.speakerTokenWithHeight(language, tokenThickness);
        int tokenLength = token == null ? 0 : token.getWidth();
        int tokenX = x + inset + (stripWidth - tokenThickness) / 2;
        String label = Msg.of("image.dossier.speaker").build(language);
        int labelLength = DossierPaint.width(g2, label, RIBBON_LABEL_SIZE);
        int top = y + 12;
        int bottom = y + height - 12;
        drawAlongRibbon(g2, token, tokenX, top);
        boolean roomForTwoTokens = bottom - top >= 2 * tokenLength + labelLength + 40;
        if (roomForTwoTokens) {
            drawAlongRibbon(g2, token, tokenX, bottom - tokenLength);
        }
        int labelTop = top + tokenLength;
        int labelBottom = roomForTwoTokens ? bottom - tokenLength : bottom;
        if (labelBottom - labelTop < labelLength + 12) {
            return;
        }
        Graphics2D rotated = (Graphics2D) g2.create();
        try {
            int capHeight = DossierPaint.centredBaseline(g2, RIBBON_LABEL_SIZE, 0) * 2;
            rotated.translate(x + inset + (stripWidth - capHeight) / 2, (labelTop + labelBottom - labelLength) / 2);
            rotated.rotate(Math.PI / 2);
            DossierPaint.text(rotated, label, RIBBON_LABEL_SIZE, Color.WHITE, 0, 0);
        } finally {
            rotated.dispose();
        }
    }

    private static void drawAlongRibbon(Graphics2D g2, @Nullable BufferedImage image, int x, int y) {
        if (image == null) return;
        Graphics2D rotated = (Graphics2D) g2.create();
        try {
            rotated.translate(x + image.getHeight(), y);
            rotated.rotate(Math.PI / 2);
            rotated.drawImage(image, 0, 0, null);
        } finally {
            rotated.dispose();
        }
    }

    private int barMiddle(int rowTop) {
        return rowTop + (style == PlayerAreaStyle.EMOJI ? EMOJI_BAR_MIDDLE : CAPTION_BAR_MIDDLE);
    }

    private void drawTopBar(Graphics2D g2, int x, int y) {
        Header header = facts.header();
        boolean captions = style != PlayerAreaStyle.EMOJI;
        int iconSize = captions ? 60 : 48;
        int identityBaseline = barMiddle(y) - (captions ? 19 : 10);
        int identityMiddle = identityBaseline + IDENTITY_BLOCK_CENTRE;
        FactionIcons.draw(g2, player, x + PAD, identityMiddle - iconSize / 2, iconSize, iconSize);
        int nameX = x + PAD + iconSize + 12;
        drawIdentity(g2, nameX, identityBaseline);

        if (style != PlayerAreaStyle.EMOJI) {
            DossierPaint.divider(g2, x + PAD + identityWidth, y + 14, y + barHeight - 14);
        }
        for (int index = 0; index < topSlots.size(); index++) {
            Slot slot = topSlots.get(index);
            int rowTop = y + slot.row() * barHeight;
            int left = x + PAD + slot.left();
            if (ownGroups.contains(slot.group())) {
                drawGroup(g2, header, slot, left, rowTop, captions);
            }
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
        drawCaption(g2, captions, slot.group().label(compactBar, language), left, rowTop);
        drawGroupContent(g2, header, slot.group(), left, barMiddle(rowTop), slot.width() - 10);
    }

    private int drawGroupContent(Graphics2D g2, Header header, Group group, int left, int middle, int maxWidth) {
        return switch (group) {
            case STRATEGY -> drawStrategyCards(g2, left, middle, maxWidth);
            case TOKENS -> drawCommandTokens(g2, header, left, middle);
            case HAND -> drawHand(g2, header, left, middle);
            case TRADE -> {
                int next = iconValue(g2, left, middle, "tg", header.tradeGoods(), "", DossierPaint.TRADE_GOODS);
                yield iconValue(
                        g2,
                        next + 18,
                        middle,
                        "comm",
                        header.commodities(),
                        "/ " + header.commodityLimit(),
                        DossierPaint.TEXT);
            }
            case READY -> drawReady(g2, left, middle);
            case FRAGMENTS -> drawFragments(g2, header.fragments(), left, middle, Math.max(maxWidth, fragmentsWidth()));
            case STATUS -> drawStatus(g2, header, left, middle);
            case VICTORY_POINTS -> {
                int baseline = DossierPaint.centredBaseline(g2, 40, middle);
                int end = DossierPaint.text(
                        g2, String.valueOf(header.victoryPoints()), 40, DossierPaint.TEXT, left, baseline);
                yield DossierPaint.text(g2, "/" + header.victoryGoal(), 18, DossierPaint.MUTED, end + 4, baseline);
            }
        };
    }

    private int fragmentsWidth() {
        return Math.min(facts.header().fragments().size(), 4) * FRAGMENT_STEP;
    }

    private int drawReady(Graphics2D g2, int x, int middle) {
        List<Item> ready = ready(Category.PLANETS);
        int resources = ready.stream().mapToInt(Item::resources).sum();
        int influence = ready.stream().mapToInt(Item::influence).sum();
        int cursor = readyValue(g2, x, middle, "resources", resources);
        cursor = readyValue(g2, cursor + 14, middle, "influence", influence);
        String optimal = optimalSpend(ready, language);
        if (optimal.isEmpty()) {
            return cursor;
        }
        int optimalX = x + Math.max(0, (cursor - x - DossierPaint.width(g2, optimal, 13)) / 2);
        return Math.max(cursor, DossierPaint.text(g2, optimal, 13, DossierPaint.MUTED, optimalX, middle + SUB_LINE));
    }

    private int readyValue(Graphics2D g2, int x, int middle, String icon, int value) {
        int cursor = x + EmojiImages.draw(g2, EmojiImages.get(icon, barIcon), x, middle - barIcon / 2, value == 0) + 4;
        Color colour = value > 0 ? DossierPaint.READY : DossierPaint.DIM;
        return DossierPaint.centredText(g2, String.valueOf(value), 28, colour, cursor, middle);
    }

    static String optimalSpend(List<Item> readyPlanets, SupportedLanguage language) {
        int resources = 0;
        int influence = 0;
        int flexible = 0;
        for (Item planet : readyPlanets) {
            if (planet.resources() > planet.influence()) {
                resources += planet.resources();
            } else if (planet.influence() > planet.resources()) {
                influence += planet.influence();
            } else {
                flexible += planet.resources();
            }
        }
        if (resources + influence + flexible == 0) {
            return "";
        }
        String spend = resources + "/" + influence + (flexible > 0 ? " +" + flexible : "");
        return Msg.of("image.dossier.optimal").with("spend", spend).build(language);
    }

    private int drawCommandTokens(Graphics2D g2, Header header, int left, int middle) {
        String tokens = header.tactics() + " / " + header.fleet() + " / " + header.strategy();
        int baseline = DossierPaint.centredBaseline(g2, 30, middle);
        int end = DossierPaint.text(g2, tokens, 30, DossierPaint.TEXT, left, baseline);
        if (header.extraFleetSupply() > 0) {
            end = DossierPaint.text(
                    g2,
                    Msg.of("image.supply.extraFleet")
                            .with("count", String.valueOf(header.extraFleetSupply()))
                            .build(language),
                    14,
                    DossierPaint.MUTED,
                    end + 6,
                    baseline);
        }
        return drawReinforcementTokens(g2, end + 14, middle);
    }

    private int drawHand(Graphics2D g2, Header header, int left, int middle) {
        int next = iconValue(g2, left, middle, "SecretObjective", header.secrets(), "", DossierPaint.TEXT);
        next = iconValue(g2, next + 18, middle, "ActionCard", header.actionCards(), "", DossierPaint.TEXT);
        if (header.promissories() != Header.NOT_SHOWN) {
            next = iconValue(g2, next + 18, middle, "PN", header.promissories(), "", DossierPaint.TEXT);
        }
        if (header.hydromorphicCards() != Header.NOT_SHOWN) {
            next = iconValue(
                    g2, next + 18, middle, "HydromorphicCard", header.hydromorphicCards(), "", DossierPaint.TEXT);
        }
        return next;
    }

    private void drawIdentity(Graphics2D g2, int x, int baseline) {
        String name = game.hideUserNames()
                ? PlayerNames.factionDisplayName(player, language)
                : PlayerNames.discordName(game, player, player.getUserID());
        g2.setColor(DossierPaint.TEXT);
        int textWidth = identityWidth - IDENTITY_TEXT_INSET;
        ImageText.drawString(
                g2, fitShrinking(g2, name.toUpperCase(Locale.ROOT), textWidth, NAME_SIZE, MIN_NAME_SIZE), x, baseline);
        String faction = player.getFactionModel() == null
                ? player.getFaction()
                : ImageLabels.factionName(player, player.getFactionModel().getFactionName(), language);
        g2.setFont(Fonts.ti(14));
        g2.setColor(DossierPaint.MUTED);
        ImageText.drawString(
                g2,
                DossierPaint.fit(g2.getFontMetrics(), faction.toUpperCase(Locale.ROOT), textWidth),
                x,
                baseline + 20);
        g2.setColor(ColorUtil.getPlayerMainColor(player));
        g2.fillOval(x, baseline + 28, 12, 12);
        g2.setColor(DossierPaint.MUTED);
        ImageText.drawString(g2, player.getColorDisplayName().toUpperCase(Locale.ROOT), x + 18, baseline + 39);
    }

    private void drawCaption(Graphics2D g2, boolean captions, String caption, int x, int y) {
        if (captions) {
            DossierPaint.caption(g2, caption, x, y + 28);
        }
    }

    private List<Integer> strategyCardsShown() {
        List<Integer> shown = new ArrayList<>();
        if (player.hasTheZeroToken()) shown.add(0);
        if (player.hasAbility("patience")) shown.add(9);
        shown.addAll(facts.header().strategyCards());
        return shown;
    }

    private int drawStrategyCards(Graphics2D g2, int x, int middle, int maxWidth) {
        List<Integer> shown = strategyCardsShown();
        if (shown.isEmpty()) {
            return DossierPaint.centredText(g2, "-", 30, DossierPaint.DIM, x, middle);
        }
        int baseline = DossierPaint.centredBaseline(g2, 36, middle);
        int kyroHeroCard = ButtonHelper.getKyroHeroSC(game);
        int cursor = x;
        for (int strategyCard : shown) {
            Color colour = ColorUtil.getSCColor(strategyCard, game);
            boolean played = Color.GRAY.equals(colour);
            String label = String.valueOf(strategyCard == kyroHeroCard ? 9 : strategyCard);
            int start = cursor;
            cursor = DossierPaint.text(g2, label, 36, played ? DossierPaint.MUTED : colour, cursor, baseline);
            if (played) {
                drawPlayedCross(g2, start, middle, cursor - start);
            }
            cursor += 6;
            if (shown.size() == 1 && strategyNames && !compactBar) {
                String name = game.getStrategyCardModelByInitiative(strategyCard)
                        .map(model -> model.localizedName(language).toUpperCase(Locale.ROOT))
                        .orElse("");
                g2.setFont(Fonts.ti(16));
                String fitted = DossierPaint.fit(g2.getFontMetrics(), name, x + maxWidth - cursor);
                DossierPaint.centredText(
                        g2, fitted, 16, played ? DossierPaint.DIM : DossierPaint.MUTED, cursor, middle);
            }
            cursor += 10;
        }
        return cursor;
    }

    private static void drawPlayedCross(Graphics2D g2, int x, int middle, int width) {
        g2.setColor(DossierPaint.WARNING);
        g2.setStroke(new BasicStroke(3f));
        int top = middle - 16;
        int bottom = middle + 16;
        g2.drawLine(x - 2, top, x + width + 2, bottom);
        g2.drawLine(x - 2, bottom, x + width + 2, top);
    }

    @Nullable
    private String seatLabel() {
        if (player.isEliminated()) return ImageLabels.eliminated(language);
        if (player.isDummy()) return ImageLabels.dummy(language);
        if (player.isNpc()) return ImageLabels.npc(language);
        return null;
    }

    private int drawStatus(Graphics2D g2, Header header, int x, int middle) {
        int cursor = x;
        String seatLabel = seatLabel();
        if (seatLabel != null) {
            cursor = pill(g2, seatLabel, DossierPaint.WARNING, cursor, middle);
        }
        if (header.active()) {
            cursor = pill(g2, ImageLabels.active(language), DossierPaint.READY, cursor, middle);
        }
        if (header.passed()) {
            cursor = pill(g2, ImageLabels.passed(language), DossierPaint.MUTED, cursor, middle);
        }
        if (header.speaker() && ribbon == 0) {
            cursor += EmojiImages.draw(g2, EmojiImages.speakerToken(language, 54), cursor, middle - 27, false) + 8;
        }
        int end = cursor;
        if (!header.needsToFollow().isEmpty()) {
            String follow = Msg.of("image.dossier.follow")
                    .with(
                            "cards",
                            String.join(
                                    " ",
                                    header.needsToFollow().stream()
                                            .map(String::valueOf)
                                            .toList()))
                    .build(language);
            end = Math.max(end, DossierPaint.text(g2, follow, 14, DossierPaint.WARNING, x, middle + SUB_LINE));
        }
        if (end == x) {
            return DossierPaint.centredText(g2, "-", 30, DossierPaint.DIM, x, middle);
        }
        return end;
    }

    private static int pill(Graphics2D g2, String label, Color colour, int x, int middle) {
        int labelWidth = DossierPaint.width(g2, label, 18);
        g2.setColor(DossierPaint.withAlpha(colour, 40));
        g2.fillRoundRect(x, middle - 17, labelWidth + 28, 34, 17, 17);
        DossierPaint.centredText(g2, label, 18, colour, x + 14, middle);
        return x + labelWidth + 36;
    }

    private int iconValue(Graphics2D g2, int x, int middle, String icon, int value, String suffix, Color colour) {
        int cursor = x + EmojiImages.draw(g2, EmojiImages.get(icon, barIcon), x, middle - barIcon / 2, false) + 5;
        int baseline = DossierPaint.centredBaseline(g2, 28, middle);
        cursor = DossierPaint.text(g2, String.valueOf(value), 28, colour, cursor, baseline);
        if (!suffix.isEmpty()) {
            cursor = DossierPaint.text(g2, suffix, 18, DossierPaint.MUTED, cursor + 4, baseline);
        }
        return cursor;
    }

    private int drawFragments(Graphics2D g2, List<String> fragments, int x, int middle, int maxWidth) {
        if (fragments.isEmpty()) {
            return DossierPaint.centredText(g2, "-", 30, DossierPaint.DIM, x, middle);
        }
        Map<String, Long> counts = fragments.stream()
                .collect(Collectors.groupingBy(DossierPaint::fragmentIcon, TreeMap::new, Collectors.counting()));
        boolean grouped = fragments.size() * FRAGMENT_STEP > maxWidth;
        int icons = grouped ? counts.size() : fragments.size();
        int iconSize = Math.clamp(maxWidth / Math.max(1, icons) - 4, 18, barIcon);
        int cursor = x;
        for (Map.Entry<String, Long> type : counts.entrySet()) {
            long shown = grouped ? 1 : type.getValue();
            for (long copy = 0; copy < shown; copy++) {
                BufferedImage fragment = EmojiImages.get(type.getKey(), iconSize);
                cursor += EmojiImages.draw(g2, fragment, cursor, middle - iconSize / 2, false) + 4;
            }
            if (grouped && type.getValue() > 1) {
                cursor = DossierPaint.centredText(
                                g2, String.valueOf(type.getValue()), 20, DossierPaint.TEXT, cursor, middle)
                        + 8;
            }
        }
        return cursor;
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
        drawList(
                g2,
                facts.in(Category.LEADERS),
                Msg.of("image.dossier.leaders").build(language),
                lefts[1],
                top,
                columnWidths[1]);
        drawTechnology(g2, lefts[2], top, columnWidths[2]);
        if (columnWidths[CARDS_COLUMN] > 0) {
            drawList(
                    g2,
                    facts.in(Category.CARDS),
                    Msg.of("image.dossier.relicsAndPromissories").build(language),
                    lefts[3],
                    top,
                    columnWidths[3]);
        }
        drawSecretsAndFleet(g2, lefts[4], top, columnWidths[4]);
        drawUnits(g2, lefts[5], top, columnWidths[5]);
    }

    private void drawSecretsAndFleet(Graphics2D g2, int x, int top, int columnWidth) {
        List<Item> secrets = facts.in(Category.SECRETS);
        long scored = secrets.stream().filter(secret -> !secret.isSpent()).count();
        long held = secrets.size() - scored;
        String count = secrets.isEmpty()
                ? "-"
                : scored
                        + (held > 0
                                ? " · "
                                        + Msg.of("image.dossier.heldSecrets")
                                                .with("count", String.valueOf(held))
                                                .build(language)
                                : "");
        heading(g2, Msg.of("image.dossier.scoredSecrets").build(language), count, x, top);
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
        heading(
                g2,
                Msg.of("image.dossier.technology").build(language),
                owned.size()
                        + (exhausted > 0
                                ? " · "
                                        + Msg.of("image.dossier.exhausted")
                                                .with("count", String.valueOf(exhausted))
                                                .build(language)
                                : ""),
                x,
                top);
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
        drawReadyLane(g2, ready, x, top, readyLaneWidth(columnWidth), readyLaneRows(ready.size()));
        switch (planetLayout) {
            case CHIPS_BELOW -> {
                drawPlanetLane(g2, ready, x, top, columnWidth, 1);
                int chipsTop = top + HEADER_HEIGHT + ready.size() * rowHeight;
                if (!spent.isEmpty() && !spentStrip) {
                    heading(
                            g2,
                            Msg.of("image.dossier.spent").build(language),
                            String.valueOf(spent.size()),
                            x,
                            chipsTop - 4);
                    drawSpentChips(g2, spent, x, chipsTop + rowHeight, columnWidth);
                }
            }
            case CHIPS_BESIDE -> {
                int half = columnWidth / 2;
                drawPlanetLane(g2, ready, x, top, half, 1);
                heading(g2, Msg.of("image.dossier.spent").build(language), String.valueOf(spent.size()), x + half, top);
                drawSpentChips(g2, spent, x + half, top + HEADER_HEIGHT, half);
            }
            default -> {
                int lanes = planetLayout == PlanetLayout.THREE_LANES ? 3 : 2;
                int subWidth = columnWidth / lanes;
                int readyColumns = lanes == 3 && ready.size() >= spent.size() ? 2 : 1;
                int spentX = x + readyColumns * subWidth;
                heading(g2, Msg.of("image.dossier.spent").build(language), String.valueOf(spent.size()), spentX, top);
                drawPlanetLane(g2, ready, x, top, subWidth, readyColumns);
                drawPlanetLane(g2, spent, spentX, top, subWidth, lanes - readyColumns);
            }
        }
    }

    private int readyLaneWidth(int columnWidth) {
        return switch (planetLayout) {
            case CHIPS_BELOW -> columnWidth;
            case CHIPS_BESIDE -> columnWidth / 2;
            case TWO_LANES -> columnWidth / 2;
            case THREE_LANES -> {
                boolean twoReadyLanes = ready(Category.PLANETS).size()
                        >= spent(Category.PLANETS).size();
                yield columnWidth / 3 * (twoReadyLanes ? 2 : 1);
            }
        };
    }

    private int readyLaneRows(int readyCount) {
        boolean twoReadyLanes = planetLayout == PlanetLayout.THREE_LANES
                && readyCount >= spent(Category.PLANETS).size();
        return twoReadyLanes ? ceilDiv(readyCount, 2) : readyCount;
    }

    private void drawReadyLane(Graphics2D g2, List<Item> ready, int x, int top, int laneWidth, int rows) {
        g2.setColor(DossierPaint.withAlpha(DossierPaint.READY, 22));
        g2.fill(DossierPaint.roundRect(x - 6, top - 2, laneWidth - 4, HEADER_HEIGHT + rows * rowHeight + 6, 10));
        int readyResources = ready.stream().mapToInt(Item::resources).sum();
        int readyInfluence = ready.stream().mapToInt(Item::influence).sum();
        List<Item> all = facts.in(Category.PLANETS);
        String resources =
                readyResources + "/" + all.stream().mapToInt(Item::resources).sum();
        String influence =
                readyInfluence + "/" + all.stream().mapToInt(Item::influence).sum();
        int totalsWidth = 2 * (18 + 4) + DossierPaint.width(g2, resources + influence, 15) + 14;
        String count = String.valueOf(ready.size());
        String title = Msg.of("image.dossier.planetsReady").build(language);
        int titleWidth = DossierPaint.width(g2, title, 17) + 8 + DossierPaint.width(g2, count, 15) + 12;
        if (titleWidth + totalsWidth > laneWidth - 10) {
            title = Msg.of("image.dossier.ready").build(language);
            titleWidth = DossierPaint.width(g2, title, 17) + 8 + DossierPaint.width(g2, count, 15) + 12;
        }
        int end = DossierPaint.text(g2, title, 17, DossierPaint.READY, x, top + 20);
        end = DossierPaint.text(g2, count, 15, DossierPaint.DIM, end + 8, top + 20) + 12;
        if (titleWidth + totalsWidth > laneWidth - 10) {
            return;
        }
        end += EmojiImages.draw(g2, EmojiImages.get("resources", 18), end, top + 5, false) + 4;
        end = DossierPaint.text(g2, resources, 15, DossierPaint.RESOURCES, end, top + 20) + 14;
        end += EmojiImages.draw(g2, EmojiImages.get("influence", 18), end, top + 5, false) + 4;
        DossierPaint.text(g2, influence, 15, DossierPaint.INFLUENCE, end, top + 20);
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
        heading(g2, Msg.of("image.dossier.unitsLeft").build(language), null, x, top);
        List<Item> units = facts.in(Category.UNITS);
        int unitColumns = unitColumns();
        int cellWidth = columnWidth / unitColumns;
        boolean badgesBeside =
                cellWidth >= UNIT_BADGE_BESIDE_CELL && units.stream().anyMatch(Dossier::hasUnitBadge);
        int countOffset = UNIT_ICON + (badgesBeside ? UNIT_BADGE + 12 : 10);
        for (int index = 0; index < units.size(); index++) {
            Item unit = units.get(index);
            int cellX = x + (index % unitColumns) * cellWidth;
            int cellY = top + HEADER_HEIGHT + (index / unitColumns) * UNIT_ROW;
            if (style == PlayerAreaStyle.DRAWN) {
                g2.setColor(DossierPaint.CHIP);
                g2.fillRoundRect(cellX, cellY, cellWidth - 6, UNIT_ROW - 4, 10, 10);
            }
            int iconX = cellX + 4;
            EmojiImages.draw(g2, icon(unit, UNIT_ICON), iconX, cellY + 4, false);
            int textX = iconX + countOffset;
            UnitModel model = Mapper.getUnit(unit.id());
            if (model != null && badgesBeside) {
                drawUnitBadge(g2, model, iconX + UNIT_ICON + 4, cellY + 4 + (UNIT_ICON - UNIT_BADGE) / 2, UNIT_BADGE);
            } else if (model != null) {
                drawUnitBadge(g2, model, iconX + UNIT_ICON - UNIT_CORNER_BADGE + 6, cellY, UNIT_CORNER_BADGE);
            }
            if (model != null && ZephyrionBountyHandler.hasBounty(game, player, model.getUnitType())) {
                BountyMarker.draw(g2, iconX - 4, cellY, UNIT_BOUNTY_MARKER);
            }
            Color colour = unit.amount() <= 0 ? DossierPaint.WARNING : DossierPaint.TEXT;
            int end = DossierPaint.text(g2, String.valueOf(unit.amount()), 20, colour, textX, cellY + 27);
            if (model != null && cellWidth >= UNIT_STATS_CELL) {
                drawUnitStats(g2, model, end + 8, cellY + 26, cellX + cellWidth - 6);
            }
        }
    }

    private static boolean hasUnitBadge(Item unit) {
        UnitModel model = Mapper.getUnit(unit.id());
        return model != null
                && (model.getUpgradesFromUnitId().isPresent()
                        || model.getFaction().isPresent());
    }

    private static void drawUnitBadge(Graphics2D g2, UnitModel model, int x, int y, int size) {
        boolean upgraded = model.getUpgradesFromUnitId().isPresent();
        boolean faction = model.getFaction().isPresent();
        if (!upgraded && !faction) {
            return;
        }
        boolean onIcon = size < UNIT_BADGE;
        if (!upgraded) {
            int inset = (size - FACTION_UNIT_DOT) / 2;
            if (onIcon) {
                g2.setColor(DossierPaint.BACKGROUND);
                g2.fillOval(x + inset - 2, y + inset - 2, FACTION_UNIT_DOT + 4, FACTION_UNIT_DOT + 4);
            }
            g2.setColor(FACTION_UNIT_MARKER);
            g2.fillOval(x + inset, y + inset, FACTION_UNIT_DOT, FACTION_UNIT_DOT);
            return;
        }
        if (onIcon) {
            g2.setColor(DossierPaint.BACKGROUND);
            badgeShape(g2, faction, x - 2, y - 2, size + 4);
        }
        g2.setColor(faction ? FACTION_UPGRADED_FILL : UPGRADED_FILL);
        badgeShape(g2, faction, x, y, size);
        Color text = faction ? DossierPaint.READY : UNIT_UPGRADED;
        int textSize = size * UNIT_BADGE_TEXT / UNIT_BADGE;
        DossierPaint.textCentredOn(g2, "II", textSize, text, x + size / 2.0, y + size / 2.0);
    }

    private static void badgeShape(Graphics2D g2, boolean round, int x, int y, int size) {
        if (round) {
            g2.fillOval(x, y, size, size);
        } else {
            g2.fillRoundRect(x, y, size, size, 6, 6);
        }
    }

    private static void drawUnitStats(Graphics2D g2, UnitModel model, int x, int baseline, int right) {
        Map<String, Color> stats = new LinkedHashMap<>();
        if (model.getCombatHitsOn() > 0) {
            int dice = model.getCombatDieCount();
            stats.put(model.getCombatHitsOn() + (dice > 1 ? "x" + dice : ""), DossierPaint.MUTED);
        }
        if (model.getMoveValue() > 0) {
            stats.put("M" + model.getMoveValue(), DossierPaint.DIM);
        }
        if (model.getCapacityValue() > 0) {
            stats.put("C" + model.getCapacityValue(), DossierPaint.DIM);
        }
        int cursor = x;
        for (Map.Entry<String, Color> stat : stats.entrySet()) {
            if (cursor + DossierPaint.width(g2, stat.getKey(), 13) > right) {
                return;
            }
            cursor = DossierPaint.text(g2, stat.getKey(), 13, stat.getValue(), cursor, baseline) + 7;
        }
    }

    private int unitGridHeight() {
        return ceilDiv(facts.in(Category.UNITS).size(), unitColumns()) * UNIT_ROW;
    }

    private int drawReinforcementTokens(Graphics2D g2, int x, int middle) {
        int size = barIcon - 4;
        BufferedImage token =
                ImageHelper.readScaled(ImageResources.commandToken(Mapper.getCCID(player.getColor())), size, size);
        int cursor = x + EmojiImages.draw(g2, token, x, middle - size / 2, false) + 4;
        int tokens = facts.header().tokensInReinforcements();
        Color colour = tokens <= 0 ? DossierPaint.WARNING : DossierPaint.TEXT;
        return DossierPaint.text(
                g2, String.valueOf(tokens), 24, colour, cursor, DossierPaint.centredBaseline(g2, 30, middle));
    }

    private void drawFleetTable(Graphics2D g2, int x, int y, int columnWidth) {
        int valueWidth = (columnWidth - FLEET_EDGE - FLEET_ICON_COLUMN) / 2;
        int spaceRight = x + FLEET_ICON_COLUMN + valueWidth;
        int groundRight = spaceRight + valueWidth;
        rightAligned(g2, Msg.of("image.dossier.space").build(language), 12, DossierPaint.MUTED, spaceRight, y + 14);
        rightAligned(g2, Msg.of("image.dossier.ground").build(language), 12, DossierPaint.MUTED, groundRight, y + 14);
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
        String label = shrinkToFit(g2, rowName(item).toUpperCase(Locale.ROOT), x + rowWidth - textX - reserve);
        int baseline = y + rowHeight / 2 + 7;
        ImageText.drawString(g2, label, textX, baseline);
        if (item.state() == State.PURGED) {
            int strikeY = baseline - g2.getFontMetrics().getAscent() / 3;
            g2.drawLine(textX, strikeY, textX + ImageText.stringWidth(g2, label), strikeY);
        }
        drawRightSide(g2, item, x + rowWidth - 4, y, markersShown);
    }

    private String rowName(Item item) {
        return item.kind() == PlayerAreaFacts.Kind.SECRET && item.amount() > 0
                ? "(" + item.amount() + ") " + PlayerAreaText.itemName(game, item)
                : PlayerAreaText.itemName(game, item);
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
}
