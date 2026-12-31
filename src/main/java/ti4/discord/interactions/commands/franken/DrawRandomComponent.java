package ti4.discord.interactions.commands.franken;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.draft.DraftCategory;
import ti4.draft.DraftItem;
import ti4.draft.FrankenDraft;
import ti4.draft.items.*;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.FoWHelper;
import ti4.helpers.RandomHelper;
import ti4.message.MessageHelper;
import ti4.model.BreakthroughModel;
import ti4.model.FactionModel;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;
import ti4.service.franken.*;

public class DrawRandomComponent extends GameStateSubcommand {
    private static final List<DraftCategory> CATEGORIES = List.of(
            DraftCategory.FACTION,
            DraftCategory.ABILITY,
            DraftCategory.TECH,
            DraftCategory.BREAKTHROUGH,
            DraftCategory.AGENT,
            DraftCategory.COMMANDER,
            DraftCategory.HERO,
            DraftCategory.MECH,
            DraftCategory.FLAGSHIP,
            DraftCategory.PN,
            DraftCategory.MONUMENT,
            DraftCategory.COMMODITIES,
            DraftCategory.HOMESYSTEM,
            DraftCategory.STARTINGTECH,
            DraftCategory.STARTINGFLEET);

    public DrawRandomComponent() {
        super("draw_random_component", "Draw random faction components", true, true);
        OptionData category = new OptionData(OptionType.STRING, "category", "Component category", true);
        for (DraftCategory value : CATEGORIES) category.addChoice(value.name().toLowerCase(), value.name());
        addOptions(
                category,
                new OptionData(
                        OptionType.BOOLEAN,
                        "include_in_play",
                        "Include components already owned by players (default: false)"),
                new OptionData(OptionType.BOOLEAN, "draw_only", "Show the results without adding them (default: true)"),
                new OptionData(
                        OptionType.BOOLEAN,
                        "include_adds",
                        "Add additional components when applying results (default: false)"),
                new OptionData(OptionType.INTEGER, "count", "Number of components to draw (default: 1)")
                        .setRequiredRange(1, 25));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        Player player = getPlayer();
        DraftCategory category =
                DraftCategory.valueOf(event.getOption("category").getAsString());
        boolean includeInPlay = event.getOption("include_in_play", false, OptionMapping::getAsBoolean);
        boolean drawOnly = event.getOption("draw_only", true, OptionMapping::getAsBoolean);
        boolean includeAdds = event.getOption("include_adds", false, OptionMapping::getAsBoolean);
        int count = event.getOption("count", 1, OptionMapping::getAsInt);
        boolean setup = isSetup(category);
        if (game.isFowMode()
                && game.getRealPlayersExcludingThis(player).stream()
                        .anyMatch(other -> !FoWHelper.canSeeStatsOfPlayerInCurrentFog(game, other, player))
                && (!includeInPlay || (!drawOnly && !setup && (category == DraftCategory.PN || includeAdds)))) {
            MessageHelper.replyToMessage(
                    event,
                    "This combination is unavailable while other players' stats are hidden. Use `include_in_play: true` and draw only if needed.");
            return;
        }
        if (game.isFowMode()
                && !drawOnly
                && !setup
                && !event.getMessageChannel().equals(player.getCorrectChannel())
                && !event.getMessageChannel().equals(player.getCardsInfoThread())) {
            MessageHelper.replyToMessage(
                    event, "Please use this command in your private game channel or `#cards-info` thread.");
            return;
        }
        List<DraftItem> pool = new ArrayList<>(new LinkedHashSet<>(pool(game, category)));
        pool.removeIf(item -> Boolean.TRUE.equals(item.getErrata().getUndraftable())
                || (category == DraftCategory.BREAKTHROUGH && unavailableBreakthrough(game, item))
                || (!includeInPlay && inPlay(game, item))
                || (!drawOnly && !setup && owns(player, item))
                || (!drawOnly && !setup && category == DraftCategory.PN && game.getPNOwner(item.getItemId()) != null)
                || (!drawOnly && !setup && includeAdds && hasUnavailableAdds(game, item, includeInPlay)));
        Collections.shuffle(pool, RandomHelper.current());
        if (pool.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), "No eligible components are available in that category.");
            return;
        }
        StringBuilder result = new StringBuilder("## Random components\n");
        if (setup && !drawOnly) result.append("Factions and setup components are shown only and were not applied.\n");
        if (count > pool.size())
            result.append("Only ").append(pool.size()).append(" eligible components were available.\n");
        for (DraftItem item : pool.subList(0, Math.min(count, pool.size()))) {
            result.append("\n### ")
                    .append(item.getTitle(game))
                    .append("\n> ")
                    .append(item.getLongDescription(game))
                    .append('\n');
            if (!drawOnly && !setup) {
                apply(event, player, item);
                if (includeAdds) {
                    for (var add : item.getErrata().getAdditionalComponents()) {
                        DraftItem additional = DraftItem.generate(add.getItemCategory(), add.getItemId());
                        if (isSetup(additional.getItemCategory())) {
                            result.append("-# The additional setup component was shown but not applied.\n");
                            continue;
                        }
                        if (owns(player, additional)) continue;
                        if (additional.getItemCategory() == DraftCategory.PN
                                && game.getPNOwner(additional.getItemId()) != null) {
                            result.append(
                                    "-# An additional promissory note was already owned and could not be added.\n");
                            continue;
                        }
                        apply(event, player, additional);
                    }
                }
            }
        }
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), result.toString());
    }

    private static boolean isSetup(DraftCategory category) {
        return switch (category) {
            case FACTION, COMMODITIES, HOMESYSTEM, STARTINGTECH, STARTINGFLEET -> true;
            default -> false;
        };
    }

    private static List<DraftItem> pool(Game game, DraftCategory category) {
        List<FactionModel> factions = FrankenDraft.getAllFrankenLegalFactions(game);
        return switch (category) {
            case FACTION -> FactionDraftItem.buildAllItems(factions);
            case ABILITY -> AbilityDraftItem.buildAllItems(factions);
            case TECH -> TechDraftItem.buildAllItems(factions);
            case BREAKTHROUGH -> BreakthroughDraftItem.buildAllItems(factions);
            case AGENT -> AgentDraftItem.buildAllItems(factions);
            case COMMANDER -> CommanderDraftItem.buildAllItems(factions);
            case HERO -> HeroDraftItem.buildAllItems(factions);
            case MECH -> MechDraftItem.buildAllItems(factions);
            case FLAGSHIP -> FlagshipDraftItem.buildAllItems(factions);
            case PN -> PNDraftItem.buildAllItems(factions);
            case MONUMENT -> MonumentDraftItem.buildAllItems(game);
            case COMMODITIES -> CommoditiesDraftItem.buildAllItems(factions);
            case HOMESYSTEM -> HomeSystemDraftItem.buildAllItems(factions);
            case STARTINGTECH -> StartingTechDraftItem.buildAllItems(factions);
            case STARTINGFLEET -> StartingFleetDraftItem.buildAllItems(factions);
            default -> List.of();
        };
    }

    private static boolean inPlay(Game game, DraftItem item) {
        return game.getPlayers().values().stream().anyMatch(player -> owns(player, item));
    }

    private static boolean unavailableBreakthrough(Game game, DraftItem item) {
        BreakthroughModel model = Mapper.getBreakthrough(item.getItemId());
        if (model == null) return true;
        var source = model.getSource();
        return source == ComponentSource.thunders_edge
                && !game.isThundersEdge()
                && !FrankenDraft.getEnabledFactionSources(game).contains(source);
    }

    private static boolean hasUnavailableAdds(Game game, DraftItem item, boolean includeInPlay) {
        return item.getErrata().getAdditionalComponents().stream()
                .map(add -> DraftItem.generate(add.getItemCategory(), add.getItemId()))
                .filter(add -> !isSetup(add.getItemCategory()))
                .anyMatch(add -> (!includeInPlay && inPlay(game, add))
                        || (add.getItemCategory() == DraftCategory.PN && game.getPNOwner(add.getItemId()) != null));
    }

    private static boolean owns(Player player, DraftItem item) {
        String id = item.getItemId();
        return switch (item.getItemCategory()) {
            case ABILITY -> player.hasAbility(id);
            case TECH -> player.getFactionTechs().contains(id) || player.hasTech(id);
            case BREAKTHROUGH -> player.hasBreakthrough(id);
            case AGENT, COMMANDER, HERO -> player.hasLeader(id);
            case MECH, FLAGSHIP, MONUMENT, UNIT -> player.ownsUnit(id);
            case PN -> player.ownsPromissoryNote(id);
            case PLOT -> player.getPlotCardsRaw().containsKey(id);
            case FACTION, COMMODITIES, HOMESYSTEM, STARTINGTECH, STARTINGFLEET ->
                id.equalsIgnoreCase(player.getFaction())
                        || player.getDraftHand().containsAlias(item.getAlias());
            default -> false;
        };
    }

    private static void apply(SlashCommandInteractionEvent event, Player player, DraftItem item) {
        String id = item.getItemId();
        switch (item.getItemCategory()) {
            case ABILITY -> FrankenAbilityService.addAbilities(event, player, List.of(id));
            case TECH -> FrankenFactionTechService.addFactionTechs(event, player, List.of(id));
            case BREAKTHROUGH -> FrankenBreakthroughService.addBreakthrough(event, player, id);
            case AGENT, COMMANDER, HERO -> FrankenLeaderService.addLeaders(event, player, List.of(id));
            case MECH, FLAGSHIP, MONUMENT, UNIT -> FrankenUnitService.addUnits(event, player, List.of(id), true);
            case PN -> FrankenPromissoryService.addPromissoryNotes(event, player.getGame(), player, List.of(id));
            case PLOT -> FrankenPlotService.addPlot(event, player, id);
            default -> {}
        }
    }
}
