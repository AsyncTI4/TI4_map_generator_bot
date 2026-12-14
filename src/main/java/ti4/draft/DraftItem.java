package ti4.draft;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import lombok.Getter;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import ti4.discord.interactions.buttons.Buttons;
import ti4.draft.items.AbilityDraftItem;
import ti4.draft.items.AgentDraftItem;
import ti4.draft.items.BlueTileDraftItem;
import ti4.draft.items.BreakthroughDraftItem;
import ti4.draft.items.CommanderDraftItem;
import ti4.draft.items.CommoditiesDraftItem;
import ti4.draft.items.FactionDraftItem;
import ti4.draft.items.FlagshipDraftItem;
import ti4.draft.items.HeroDraftItem;
import ti4.draft.items.HomeSystemDraftItem;
import ti4.draft.items.MahactKingDraftItem;
import ti4.draft.items.MechDraftItem;
import ti4.draft.items.MonumentDraftItem;
import ti4.draft.items.PNDraftItem;
import ti4.draft.items.PlotDraftItem;
import ti4.draft.items.RedTileDraftItem;
import ti4.draft.items.SpeakerOrderDraftItem;
import ti4.draft.items.StartingFleetDraftItem;
import ti4.draft.items.StartingTechDraftItem;
import ti4.draft.items.TechDraftItem;
import ti4.draft.items.UnitDraftItem;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.model.DraftErrataModel;
import ti4.model.FactionModel;
import ti4.model.Mapper;
import ti4.service.emoji.TI4Emoji;

@Getter
public abstract class DraftItem {

    private final DraftCategory ItemCategory;
    private final String ItemId;
    private final DraftErrataModel Errata;

    @Override
    public boolean equals(Object other) {
        if (other instanceof DraftItem otherDraftItem)
            return otherDraftItem.getAlias().equals(getAlias());
        return false;
    }

    @Override
    public int hashCode() {
        return getAlias().hashCode();
    }

    protected DraftItem(DraftCategory category, String itemId) {
        ItemCategory = category;
        ItemId = itemId;
        Errata = Optional.ofNullable(Mapper.getFrankenErrata(getAlias())).orElse(DraftErrataModel.blank());
    }

    public String getAlias() {
        return ItemCategory.toString() + ":" + ItemId;
    }

    public abstract String getTitle(Game game);

    public abstract String getShortDescription();

    protected abstract String getLongDescriptionImpl();

    protected String errataTextOrNone() {
        String alternateText = Errata.getAlternateText();
        return alternateText.isBlank() ? "None." : alternateText;
    }

    protected abstract String getLongDescriptionImpl(Game game);

    public abstract TI4Emoji getItemEmoji();

    public boolean hasOptionalSwaps() {
        return Errata != null && !Errata.getOptionalSwaps().isEmpty();
    }

    public boolean hasAdditionalComponents() {
        return Errata != null && !Errata.getAdditionalComponents().isEmpty();
    }

    public static DraftItem generate(DraftCategory category, String itemId) {
        return switch (category) {
            case FACTION -> new FactionDraftItem(itemId);
            case ABILITY -> new AbilityDraftItem(itemId);
            case TECH -> new TechDraftItem(itemId);
            case AGENT -> new AgentDraftItem(itemId);
            case COMMANDER -> new CommanderDraftItem(itemId);
            case HERO -> new HeroDraftItem(itemId);
            case MECH -> new MechDraftItem(itemId);
            case FLAGSHIP -> new FlagshipDraftItem(itemId);
            case COMMODITIES -> new CommoditiesDraftItem(itemId);
            case PN -> new PNDraftItem(itemId);
            case HOMESYSTEM -> new HomeSystemDraftItem(itemId);
            case STARTINGTECH -> new StartingTechDraftItem(itemId);
            case STARTINGFLEET -> new StartingFleetDraftItem(itemId);
            case BLUETILE -> new BlueTileDraftItem(itemId);
            case REDTILE -> new RedTileDraftItem(itemId);
            case DRAFTORDER -> new SpeakerOrderDraftItem(itemId);
            case MAHACTKING -> new MahactKingDraftItem(itemId);
            case UNIT -> new UnitDraftItem(itemId);
            case MONUMENT -> new MonumentDraftItem(itemId);
            case BREAKTHROUGH -> new BreakthroughDraftItem(itemId);
            case PLOT -> new PlotDraftItem(itemId);
        };
    }

    public static DraftItem generateFromAlias(String alias) {
        String[] split = alias.split(":");
        return generate(DraftCategory.valueOf(split[0]), split[1]);
    }

    public static List<DraftItem> generateAllDraftableCards() {
        List<FactionModel> factions = FrankenDraft.getAllFrankenLegalFactions(null);
        List<DraftItem> items = new ArrayList<>();
        items.addAll(AbilityDraftItem.buildAllDraftableItems(factions));
        items.addAll(TechDraftItem.buildAllDraftableItems(factions));
        items.addAll(AgentDraftItem.buildAllDraftableItems(factions));
        items.addAll(CommanderDraftItem.buildAllDraftableItems(factions));
        items.addAll(HeroDraftItem.buildAllDraftableItems(factions));
        items.addAll(HomeSystemDraftItem.buildAllDraftableItems(factions));
        items.addAll(PNDraftItem.buildAllDraftableItems(factions));
        items.addAll(CommoditiesDraftItem.buildAllDraftableItems(factions));
        items.addAll(StartingTechDraftItem.buildAllDraftableItems(factions));
        items.addAll(StartingFleetDraftItem.buildAllDraftableItems(factions));
        items.addAll(FlagshipDraftItem.buildAllDraftableItems(factions));
        items.addAll(MechDraftItem.buildAllDraftableItems(factions));
        items.addAll(UnitDraftItem.buildAllDraftableItems());
        items.addAll(MonumentDraftItem.buildAllDraftableItems());
        items.addAll(MahactKingDraftItem.buildAllDraftableItems());
        items.addAll(BreakthroughDraftItem.buildAllDraftableItems(factions));
        return items;
    }

    public static List<DraftItem> generateAllCards() {
        List<FactionModel> factions = Mapper.getFactionsValues();
        List<DraftItem> items = new ArrayList<>();
        items.addAll(AbilityDraftItem.buildAllItems(factions));
        items.addAll(TechDraftItem.buildAllItems(factions));
        items.addAll(AgentDraftItem.buildAllItems(factions));
        items.addAll(CommanderDraftItem.buildAllItems(factions));
        items.addAll(HeroDraftItem.buildAllItems(factions));
        items.addAll(HomeSystemDraftItem.buildAllItems(factions));
        items.addAll(PNDraftItem.buildAllItems(factions));
        items.addAll(CommoditiesDraftItem.buildAllItems(factions));
        items.addAll(StartingTechDraftItem.buildAllItems(factions));
        items.addAll(StartingFleetDraftItem.buildAllItems(factions));
        items.addAll(FlagshipDraftItem.buildAllItems(factions));
        items.addAll(MechDraftItem.buildAllItems(factions));
        items.addAll(UnitDraftItem.buildAllItems());
        items.addAll(MonumentDraftItem.buildAllItems());
        items.addAll(MahactKingDraftItem.buildAllItems());
        items.addAll(BreakthroughDraftItem.buildAllItems(factions));
        items.addAll(PlotDraftItem.buildAllItems());
        Mapper.getFrankenErrata().keySet().stream()
                .map(DraftItem::generateFromAlias)
                .forEach(items::add);
        items = new ArrayList<>(new LinkedHashSet<>(items));
        return items;
    }

    public static List<DraftItem> getAlwaysIncludeItems(DraftCategory type) {
        List<DraftItem> alwaysInclude = new ArrayList<>();
        var frankenErrata = Mapper.getFrankenErrata().values();
        for (DraftErrataModel errataItem : frankenErrata) {
            if (errataItem.getItemCategory() == type && errataItem.isAlwaysAddToPool()) {
                alwaysInclude.add(generateFromAlias(errataItem.getAlias()));
            }
        }

        return alwaysInclude;
    }

    /**
     * &ltemojis&gt Item Name &ltemojis&gt
     * <br>&gt description
     * <br>&gt description
     * <br>&gt - ➕ Added Components
     * <br>&gt - ♻️ Optional Swap
     */
    @JsonIgnore
    public List<TextDisplay> getTextDisplays(Game game, Player player, boolean showDescr) {
        return getTextDisplays(game, player, showDescr, false);
    }

    @JsonIgnore
    public List<TextDisplay> getTextDisplays(Game game, Player player, boolean showDescr, boolean useAlternateText) {
        List<TextDisplay> textFields =
                new ArrayList<>(getTextDisplaysWithoutLinkedComponents(game, player, showDescr, useAlternateText));

        if (hasAdditionalComponents() && (game == null || !game.isTwilightsFallMode())) {
            textFields.addAll(getLinkedComponentTextDisplays(
                    Errata.getAdditionalComponents(),
                    "Additional Added Components",
                    "+",
                    game,
                    player,
                    useAlternateText));
        }

        List<DraftErrataModel> optionalSwaps = getAvailableOptionalSwaps(game);
        if (!optionalSwaps.isEmpty() && (game == null || !game.isTwilightsFallMode())) {
            textFields.addAll(getLinkedComponentTextDisplays(
                    optionalSwaps, "Optional Component Swaps", "♻️", game, player, useAlternateText));
        }
        return textFields;
    }

    private List<TextDisplay> getLinkedComponentTextDisplays(
            List<DraftErrataModel> linkedComponents,
            String title,
            String marker,
            Game game,
            Player player,
            boolean useAlternateText) {
        List<TextDisplay> textDisplays = new ArrayList<>(List.of(TextDisplay.of("**__" + title + ":__**")));
        for (DraftErrataModel linkedComponent : linkedComponents) {
            DraftItem item = generate(linkedComponent.getItemCategory(), linkedComponent.getItemId());
            String description = item.getDisplayDescription(game, item.getLongDescriptionImpl(game), useAlternateText)
                    .trim()
                    .replace("\n> ", "\n")
                    .replace("\n", "\n> ");
            textDisplays.add(TextDisplay.of(
                    "> " + marker + " " + item.getTitle(game) + System.lineSeparator() + "> " + description));
        }
        return textDisplays;
    }

    @JsonIgnore
    public List<TextDisplay> getTextDisplaysWithoutLinkedComponents(
            Game game, Player player, boolean showDescr, boolean useAlternateText) {
        String details = getTitle(game);
        if (showDescr || DraftCategory.showDescrByDefault()) {
            String descr = getDisplayDescription(game, getLongDescriptionImpl(game), useAlternateText);
            descr = descr.trim().replace("\n> ", "\n").replace("\n", "\n> ");
            details += System.lineSeparator() + "> " + descr;
        }
        return List.of(TextDisplay.of(details));
    }

    @JsonIgnore
    public List<TextDisplay> getPlainTextDisplays(Game game) {
        String descr = getPlainDescription(game).trim().replace("\n> ", "\n").replace("\n", "\n> ");
        String details = getTitle(game) + System.lineSeparator() + "> " + descr;
        List<TextDisplay> displays = new ArrayList<>(List.of(TextDisplay.of(details)));
        String notes = getNotes();
        if (notes != null && !notes.isBlank()) {
            displays.add(TextDisplay.of("-# [" + notes.trim().replace("\n", "\n-# ") + "]"));
        }
        return displays;
    }

    @JsonIgnore
    public String getNotes() {
        return null;
    }

    protected String getPlainDescription(Game game) {
        return getLongDescriptionImpl(game);
    }

    @JsonIgnore
    public String getLongDescription() {
        StringBuilder sb = new StringBuilder(getLongDescriptionImpl());
        if (hasAdditionalComponents()) {
            sb.append("\n>  - *Also adds: ");
            for (DraftErrataModel i : Errata.getAdditionalComponents()) {
                DraftItem item = generate(i.getItemCategory(), i.getItemId());
                sb.append(item.getItemEmoji()).append(' ').append(item.getShortDescription());
                sb.append(", ");
            }
            sb.append("*");
        }
        List<DraftErrataModel> optionalSwaps = getAvailableOptionalSwaps(null);
        if (!optionalSwaps.isEmpty()) {
            sb.append("\n>  - *Includes optional swaps: ");
            for (DraftErrataModel i : optionalSwaps) {
                DraftItem item = generate(i.getItemCategory(), i.getItemId());
                sb.append(item.getItemEmoji()).append(' ').append(item.getShortDescription());
                sb.append(", ");
            }
            sb.append("*");
        }
        return sb.toString();
    }

    @JsonIgnore
    public String getLongDescription(Game game) {
        StringBuilder sb = new StringBuilder(getDisplayDescription(game, getLongDescriptionImpl(game), false));
        if (hasAdditionalComponents()) {
            sb.append("\n>  - *Also adds: ");
            for (DraftErrataModel i : Errata.getAdditionalComponents()) {
                DraftItem item = generate(i.getItemCategory(), i.getItemId());
                sb.append(item.getItemEmoji()).append(' ').append(item.getShortDescription());
                sb.append(", ");
            }
            sb.append("*");
        }
        List<DraftErrataModel> optionalSwaps = getAvailableOptionalSwaps(game);
        if (!optionalSwaps.isEmpty()) {
            sb.append("\n>  - *Includes optional swaps: ");
            for (DraftErrataModel i : optionalSwaps) {
                DraftItem item = generate(i.getItemCategory(), i.getItemId());
                sb.append(item.getItemEmoji()).append(' ').append(item.getShortDescription());
                sb.append(", ");
            }
            sb.append("*");
        }
        return sb.toString();
    }

    public List<DraftErrataModel> getAvailableOptionalSwaps(Game game) {
        return Errata.getOptionalSwaps().stream()
                .filter(item -> item.getItemCategory() != DraftCategory.MONUMENT
                        || game == null
                        || MonumentDraftItem.isAvailable(game, item.getItemId()))
                .toList();
    }

    private String getDisplayDescription(Game game, String defaultDescription, boolean useAlternateText) {
        if (!useAlternateText && (game == null || !game.isFrankenGame())) {
            return defaultDescription;
        }
        String alternateText = Errata.getAlternateText();
        return alternateText.isBlank() ? defaultDescription : alternateText;
    }

    public boolean isDraftable(Player player) {
        if (player.getDraftHand().Contents.contains(this) && ItemCategory != DraftCategory.COMMODITIES) {
            return false;
        }
        return isDraftable(player, ItemCategory);
    }

    public static boolean isDraftable(Player player, DraftCategory category) {
        if (isFinishedWithBag(player)) {
            return false;
        }
        if (isAtHandLimit(player, category)) {
            return false;
        }
        if (alreadyDraftedThisCategory(player, category)) {
            return !otherCategoriesAvailable(player, category);
        }
        return true;
    }

    public static String undraftableReason(Player player, DraftCategory category) {
        if (isDraftable(player, category)) return null;
        if (isFinishedWithBag(player))
            return Texts.getBean().render(Msg.of("setup.bag.full"), Lang.of(player.getGame()), player.getGame());
        if (isAtHandLimit(player, category))
            return Texts.getBean().render(Msg.of("setup.bag.limit"), Lang.of(player.getGame()), player.getGame());
        if (alreadyDraftedThisCategory(player, category))
            return Texts.getBean().render(Msg.of("setup.bag.duplicate"), Lang.of(player.getGame()), player.getGame());
        return null;
    }

    private static boolean isFinishedWithBag(Player player) {
        return player.getGame().getActiveBagDraft().playerQueueIsFull(player);
    }

    private static boolean isAtHandLimit(Player player, DraftCategory cat) {
        BagDraft draftRules = player.getGame().getActiveBagDraft();
        DraftBag draftHand = player.getDraftHand();
        boolean isAtHandLimit =
                draftHand.getCategoryCount(cat) + player.getDraftQueue().getCategoryCount(cat)
                        >= draftRules.getItemLimitForCategory(cat);
        if (draftRules instanceof FrankenDraft) {
            isAtHandLimit =
                    draftHand.getCategoryCount(cat) + player.getDraftQueue().getCategoryCount(cat)
                            >= FrankenDraft.getItemLimitForCategory(cat, player.getGame());
        }
        return isAtHandLimit;
    }

    private static boolean alreadyDraftedThisCategory(Player player, DraftCategory category) {
        return player.getDraftQueue().getCategoryCount(category) > 0;
    }

    private static boolean otherCategoriesAvailable(Player player, DraftCategory category) {
        BagDraft draftRules = player.getGame().getActiveBagDraft();
        DraftBag draftHand = player.getDraftHand();

        for (DraftCategory cat : DraftCategory.values()) {
            if (category == cat) continue;
            int catLimit = draftRules.getItemLimitForCategory(cat);

            if (draftRules instanceof FrankenDraft) {
                catLimit = FrankenDraft.getItemLimitForCategory(cat, player.getGame());
            }
            if (draftHand.getCategoryCount(cat) >= catLimit) {
                return true;
            }
        }
        return false;
    }

    @JsonIgnore
    public Button getAddButton() {
        return Buttons.green("frankenItemAdd" + getAlias(), "Add " + getShortDescription(), getItemEmoji());
    }

    @JsonIgnore
    public Button getRemoveButton() {
        return Buttons.red("frankenItemRemove" + getAlias(), "Remove " + getShortDescription(), getItemEmoji());
    }
}
