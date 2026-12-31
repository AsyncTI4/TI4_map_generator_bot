package ti4.discord.interactions.listeners;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.channel.concrete.Category;
import net.dv8tion.jda.api.events.interaction.command.CommandAutoCompleteInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.Command;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import org.jetbrains.annotations.NotNull;
import ti4.cron.CronManager;
import ti4.discord.JdaService;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.discord.interactions.commands.search.FindService;
import ti4.discord.interactions.commands.statistics.GameStatisticsFilterer;
import ti4.discord.interactions.commands.uncategorized.ServerPromoteCommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.ManagedGame;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.RandomHelper;
import ti4.helpers.omega_phase.PriorityTrackHelper.PriorityTrackMode;
import ti4.i18n.FracturePositions;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.model.AbilityModel;
import ti4.model.BreakthroughModel;
import ti4.model.ColorModel;
import ti4.model.ColorableModelInterface;
import ti4.model.DeckModel;
import ti4.model.EmbeddableModel;
import ti4.model.ExploreModel;
import ti4.model.FactionModel;
import ti4.model.LeaderModel;
import ti4.model.MapTemplateModel;
import ti4.model.Mapper;
import ti4.model.ModelInterface;
import ti4.model.PlanetTypeModel;
import ti4.model.PromissoryNoteModel;
import ti4.model.PublicObjectiveModel;
import ti4.model.RelicModel;
import ti4.model.SecretObjectiveModel;
import ti4.model.ShipPositionModel;
import ti4.model.Source.ComponentSource;
import ti4.model.StrategyCardSetModel;
import ti4.model.TechSpecialtyModel;
import ti4.model.TechnologyModel;
import ti4.model.TileHelper;
import ti4.model.UnitModel;
import ti4.model.WormholeModel;
import ti4.service.UnitDecalService;
import ti4.service.draft.DraftChoice;
import ti4.service.draft.DraftComponentFactory;
import ti4.service.draft.DraftManager;
import ti4.service.draft.DraftOrchestrator;
import ti4.service.draft.DraftTileManager;
import ti4.service.draft.Draftable;
import ti4.service.draft.DraftableType;
import ti4.service.draft.draftables.AndcatReferenceCardsDraftable;
import ti4.service.draft.draftables.FactionDraftable;
import ti4.service.draft.draftables.SeatDraftable;
import ti4.service.draft.draftables.SliceDraftable;
import ti4.service.draft.draftables.SpeakerOrderDraftable;
import ti4.service.fow.FogViewService;
import ti4.service.fow.MapSegmentService;
import ti4.service.franken.FrankenDraftMode;
import ti4.service.game.GameNameService;
import ti4.service.game.GameUndoNameService;
import ti4.service.map.AddTileService.RandomOption;
import ti4.service.map.MapPresetService;
import ti4.service.milty.MiltyDraftTile;
import ti4.service.objectives.CustomObjective;
import ti4.service.statistics.PlayerStatTypes;
import ti4.service.statistics.game.GameStatTypes;
import ti4.service.testbed.TestBedAutoComplete;
import ti4.service.testbed.TestBedService;
import ti4.service.tournament.TournamentAccess;
import ti4.settings.GlobalSettings;
import ti4.spring.service.tournament.TournamentService;

@UtilityClass
class AutoCompleteProvider {

    static void handleAutoCompleteEvent(CommandAutoCompleteInteractionEvent event) {
        try {
            resolveAutoCompleteEvent(event);
        } catch (IllegalArgumentException ignored) {
            // We don't care about these.
        } catch (Exception e) {
            BotLogger.error(new LogOrigin(event), "Error in handleAutoCompleteEvent", e);
        }
    }

    private static void resolveAutoCompleteEvent(CommandAutoCompleteInteractionEvent event) {
        String commandName = event.getName();
        String subCommandName = event.getSubcommandName();
        String optionName = event.getFocusedOption().getName();

        if (Constants.FIND.equals(commandName)) {
            resolveFindAutoComplete(event, optionName);
            if (event.isAcknowledged()) return;
        }

        if (subCommandName != null) {
            switch (commandName) {
                case Constants.DEVELOPER -> resolveDeveloperCommandAutoComplete(event, subCommandName, optionName);
                case Constants.SEARCH, "search2" -> resolveSearchCommandAutoComplete(event, subCommandName, optionName);
                case Constants.FRANKEN -> resolveFrankenAutoComplete(event, subCommandName, optionName);
                case Constants.FRANKEN2 -> resolvePlotAutoComplete(event, optionName);
                case "testbed" -> resolveTestBedAutoComplete(event, optionName);
                case "tournament" -> resolveTournamentAutoComplete(event);
            }
            if (event.isAcknowledged()) return;
        }

        String gameName = GameNameService.getGameNameFromChannel(event);
        if (GameManager.isValid(gameName) && subCommandName != null) {
            switch (commandName) {
                case Constants.MAP -> resolveMapAutoComplete(event, subCommandName, optionName, gameName);
                case Constants.CARDS_AC ->
                    resolveActionCardDiscardAutoComplete(event, subCommandName, optionName, gameName);
                case Constants.EXPLORE -> resolveExploreAutoComplete(event, subCommandName, optionName, gameName);
                case Constants.STATUS -> resolveStatusAutoComplete(event, subCommandName, optionName, gameName);
                case Constants.AGENDA -> resolveAgendaAutoComplete(event, subCommandName, optionName, gameName);
                case Constants.EVENT -> resolveEventAutoComplete(event, subCommandName, optionName, gameName);
                case Constants.CARDS_SO ->
                    resolveSecretObjectiveAutoComplete(event, subCommandName, optionName, gameName);
            }
            if (event.isAcknowledged()) return;
        }

        // GENERIC HANDLING OF OPTIONS
        handleOptions(event, optionName, subCommandName, gameName);
        if (!event.isAcknowledged()) {
            event.replyChoices(Collections.emptyList()).queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    private static void handleOptions(
            @NotNull CommandAutoCompleteInteractionEvent event,
            @NotNull String optionName,
            String subcommandName,
            String gameName) {
        switch (optionName) {
            case Constants.COLOR -> {
                String enteredValue = event.getFocusedOption().getValue();
                SupportedLanguage language = Lang.of(event, null);
                List<Command.Choice> options = Mapper.getColors().stream()
                        .filter(color -> color.getName().startsWith(enteredValue)
                                || color.getAliases().contains(enteredValue)
                                || Mapper.getLocalizedText().matchesRussianName(color, enteredValue))
                        .limit(25)
                        .map(color -> new Command.Choice(color.localizedName(language), color.getName()))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.FACTION,
                    Constants.FACTION2,
                    Constants.FACTION3,
                    Constants.FACTION4,
                    Constants.FACTION5,
                    Constants.FACTION6,
                    Constants.BAN_FLEET,
                    Constants.BAN_HS,
                    Constants.BAN_STARTING_TECH,
                    Constants.BAN_COMMODITIES,
                    GameStatisticsFilterer.WINNING_FACTION_FILTER,
                    Constants.HOMESYSTEM_FACTION_OPTION,
                    Constants.STARTING_FLEET_FACTION_OPTION,
                    Constants.PRIORITY_NUMBER_FACTION_OPTION -> {
                var options = searchModels(event, Mapper.getFactionsValues(), null);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.HUE -> {
                String enteredValue = Objects.toString(event.getFocusedOption().getValue(), "")
                        .toLowerCase();
                Map<String, String> values = new HashMap<>() {
                    {
                        put("RED", "Reds");
                        put("ORANGE", "Oranges");
                        put("BROWN", "Browns");
                        put("YELLOW", "Yellows");
                        put("GREEN", "Greens");
                        put("BLUE", "Blues");
                        put("PURPLE", "Purples");
                        put("PINK", "Pinks");
                        put("WHITE", "Whites");
                        put("BLACK", "Blacks");
                        put("MULTI", "Multi-Colours");
                        put(Constants.ALL, "ALL COLOURS");
                    }
                };
                List<Command.Choice> options = values.entrySet().stream()
                        .filter(entry -> entry.getValue().toLowerCase().contains(enteredValue))
                        .limit(25)
                        .map(entry -> new Command.Choice(entry.getValue(), entry.getKey()))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.DECAL_HUE -> {
                String enteredValue = Objects.toString(event.getFocusedOption().getValue(), "")
                        .toLowerCase();
                Map<String, String> values = new HashMap<>() {
                    {
                        put("Pattern", "Pattern");
                        put("Icon", "Icon");
                        put("Symbol", "Symbol");
                        put("Texture", "Texture");
                        put("Line", "Line");
                        put("Other", "Other");
                        put(Constants.ALL, "ALL DECALS");
                    }
                };
                List<Command.Choice> options = values.entrySet().stream()
                        .filter(entry -> entry.getValue().toLowerCase().contains(enteredValue))
                        .limit(25)
                        .map(entry -> new Command.Choice(entry.getValue(), entry.getKey()))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.VOLTRON_STYLE -> {
                String enteredValue = event.getFocusedOption().getValue();
                List<String> values = List.of(
                        "eyes",
                        "arms",
                        "link",
                        "saiyan",
                        "at_field",
                        "nyan",
                        "fancy",
                        "royal",
                        "baba",
                        "minis",
                        "lightning",
                        "panther");
                List<Command.Choice> options = mapTo25ChoicesThatContain(values, enteredValue);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.CC_USE -> {
                String enteredValue = event.getFocusedOption().getValue();
                List<String> values = Arrays.asList("t/tactic", "r/retreat/reinforcements", "no");
                List<Command.Choice> options = mapTo25ChoicesThatContain(values, enteredValue);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.TOKEN -> {
                List<String> tokenNames = Mapper.getTokensFromProperties().stream()
                        .map(str -> {
                            if (Mapper.getAttachmentInfo(str) != null) {
                                return Mapper.getAttachmentInfo(str).getAutoCompleteName();
                            }
                            return str;
                        })
                        .toList();
                String enteredValue = event.getFocusedOption().getValue();
                List<Command.Choice> options = mapTo25ChoicesThatContain(tokenNames, enteredValue);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.MAP_SEGMENT -> {
                String enteredValue = event.getFocusedOption().getValue();
                List<String> names = List.of();
                if (GameManager.isValid(gameName)) {
                    Game game = GameManager.getManagedGame(gameName).getGame();
                    boolean foggedView = MapSegmentService.isFoggedView(game, event.getChannel());
                    names = MapSegmentService.viewableNames(
                            game, event.getUser().getId(), foggedView);
                }
                List<Command.Choice> options = mapTo25ChoicesThatContain(names, enteredValue);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.DISPLAY_TYPE -> {
                String enteredValue = event.getFocusedOption().getValue();
                var values = List.of(
                        "all",
                        "map",
                        "stats",
                        "split",
                        "landscape",
                        "wormholes",
                        "anomalies",
                        "legendaries",
                        "empties",
                        "aetherstream",
                        "space_cannon_offense",
                        "traits",
                        "technology_specialties",
                        "attachments",
                        "faunus",
                        "unlocked_units",
                        "shipless",
                        "googly",
                        "none");
                List<Command.Choice> options = mapTo25ChoicesThatContain(values, enteredValue);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.RELIC_ALL -> {
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                Map<String, RelicModel> relics = Mapper.getRelics();
                List<Command.Choice> options = relics.entrySet().stream()
                        .filter(value ->
                                value.getValue().getName().toLowerCase().contains(enteredValue))
                        .limit(25)
                        .map(value -> new Command.Choice(value.getValue().getName(), value.getKey()))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.PO_ID -> {
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                Map<String, PublicObjectiveModel> publicObjectives = Mapper.getPublicObjectives();
                List<Command.Choice> options = publicObjectives.entrySet().stream()
                        .filter(value ->
                                value.getValue().getName().toLowerCase().contains(enteredValue))
                        .limit(25)
                        .map(value -> new Command.Choice(value.getValue().getName(), value.getKey()))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.SO_ID -> {
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                Map<String, String> actionCards = Mapper.getSecretObjectivesJustNamesAndSource();
                List<Command.Choice> options = actionCards.entrySet().stream()
                        .filter(value -> value.getValue().toLowerCase().contains(enteredValue))
                        .limit(25)
                        .map(value -> new Command.Choice(value.getValue(), value.getKey()))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.AC_ID -> {
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                Map<String, String> actionCards = Mapper.getACJustNames();
                List<Command.Choice> options = actionCards.entrySet().stream()
                        .filter(value -> value.getValue().toLowerCase().contains(enteredValue))
                        .limit(25)
                        .map(value -> new Command.Choice(value.getValue(), value.getKey()))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.PROMISSORY_NOTE_ID -> {
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                Map<String, PromissoryNoteModel> PNs = Mapper.getPromissoryNotes();
                List<Command.Choice> options = PNs.values().stream()
                        .filter(pn -> (pn.getAlias() + " " + pn.getName() + " " + pn.getOwner())
                                .toLowerCase()
                                .contains(enteredValue))
                        .limit(25)
                        .map(pn -> new Command.Choice(
                                pn.getAlias() + " " + pn.getName() + " " + pn.getOwner(), pn.getAlias()))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.UNIT_ID,
                    Constants.UNIT_ID_1,
                    Constants.UNIT_ID_2,
                    Constants.UNIT_ID_3,
                    Constants.UNIT_ID_4,
                    Constants.UNIT_ID_5 -> {
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                Map<String, UnitModel> units = Mapper.getUnits();
                List<Command.Choice> options = units.values().stream()
                        .filter(unit -> (unit.getId() + " " + unit.getName())
                                .toLowerCase()
                                .contains(enteredValue))
                        .filter(model -> !model.getSource().isHiddenFromSearch())
                        .limit(25)
                        .map(unit -> new Command.Choice(unit.getId() + " (" + unit.getName() + ")", unit.getId()))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.TRAIT -> {
                String enteredValue = event.getFocusedOption().getValue();
                var values = List.of(Constants.CULTURAL, Constants.INDUSTRIAL, Constants.HAZARDOUS, Constants.FRONTIER);
                List<Command.Choice> options = mapTo25ChoicesThatContain(values, enteredValue);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.DECAL_SET -> {
                String enteredValue = event.getFocusedOption().getValue();
                List<Command.Choice> options = Mapper.getDecals().stream()
                        .filter(value -> value.contains(enteredValue)
                                || Mapper.getDecalName(value).toLowerCase().contains(enteredValue))
                        .filter(decalID ->
                                UnitDecalService.userMayUseDecal(event.getUser().getId(), decalID))
                        .limit(25)
                        .map(value -> new Command.Choice(Mapper.getDecalName(value), value))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.FOG_FILTER -> {
                String enteredValue = event.getFocusedOption().getValue();
                List<Command.Choice> options = mapTo25ChoicesThatContain(FogViewService.filterLabels(), enteredValue);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.PRIMARY_TILE_DIRECTION -> {
                String enteredValue = event.getFocusedOption().getValue();
                var values = List.of("north", "northeast", "southeast", "south", "southwest", "northwest");
                List<Command.Choice> options = mapTo25ChoicesThatContain(values, enteredValue);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.CATEGORY -> {
                String enteredValue = event.getFocusedOption().getValue();
                List<Category> categories = new ArrayList<>();
                for (Guild guild : JdaService.guilds) {
                    categories.addAll(guild.getCategories());
                }
                List<Command.Choice> options = categories.stream()
                        .filter(c -> c.getName().toLowerCase().contains(enteredValue))
                        .limit(25)
                        .map(c -> new Command.Choice(c.getGuild().getName() + ": #" + c.getName(), c.getName()))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.ANON -> {
                String enteredValue = event.getFocusedOption().getValue();
                List<Command.Choice> options = mapTo25ChoicesThatContain(List.of("y", "n"), enteredValue);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.TEXT_SIZE -> {
                String enteredValue = event.getFocusedOption().getValue();
                var values = List.of("tiny", "small", "medium", "large");
                List<Command.Choice> options = mapTo25ChoicesThatContain(values, enteredValue);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.SPLICE_TYPE -> {
                String enteredValue = event.getFocusedOption().getValue();
                var values = List.of("ability", "units", "genome");
                List<Command.Choice> options = mapTo25ChoicesThatContain(values, enteredValue);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.EXPEDITION -> {
                String enteredValue = event.getFocusedOption().getValue();
                var values = List.of("secret", "actionCards", "fiveInf", "fiveRes", "tradeGoods", "techSkip");
                List<Command.Choice> options = mapTo25ChoicesThatContain(values, enteredValue);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.TECH_TYPE -> {
                String enteredValue = event.getFocusedOption().getValue();
                var values = List.of("cybernetic", "biotic", "warfare", "propulsion");
                List<Command.Choice> options = mapTo25ChoicesThatContain(values, enteredValue);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.SPECIFIC_PHASE -> {
                String enteredValue = event.getFocusedOption().getValue();
                var phases = List.of(
                        "strategy",
                        "voting",
                        "statusScoring",
                        "statusHomework",
                        "action",
                        "agendaResolve",
                        "playerSetup",
                        "setupHomebrew",
                        "ixthian",
                        "agenda");
                List<Command.Choice> options = mapTo25ChoicesThatContain(phases, enteredValue);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.CREUSS_TOKEN_NAME -> {
                String enteredValue = event.getFocusedOption().getValue();
                var tokens = List.of("alpha", "beta", "gamma");
                List<Command.Choice> options = mapTo25ChoicesThatContain(tokens, enteredValue);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.SCENARIO -> {
                String enteredValue = event.getFocusedOption().getValue();
                var tokens = List.of(
                        "ordinian (codex 1)",
                        "liberation (codex 4)",
                        "erwan's gambit (homebrew)",
                        "muaat mania (homebrew)");
                List<Command.Choice> options = mapTo25ChoicesThatContain(tokens, enteredValue);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case GameStatisticsFilterer.GAME_TYPES_FILTER, GameStatisticsFilterer.EXCLUDED_GAME_TYPES_FILTER -> {
                String enteredValue = event.getFocusedOption().getValue();
                var tokens = List.of(
                        "base",
                        "pok",
                        "absol",
                        "ds",
                        "tigl",
                        "action_deck_2",
                        "franken",
                        "milty_mod",
                        "red_tape",
                        "age_of_exploration",
                        "minor_factions",
                        "alliance",
                        "age_of_commerce",
                        "facilities",
                        "total_war",
                        "liberation",
                        "ordinian",
                        "te",
                        "tf",
                        "twilightds",
                        "tedemo",
                        "noswap",
                        Constants.TWILIGHT_KART,
                        Constants.TK_DESTROYER_CUP,
                        Constants.TK_NOVA_CUP);
                List<Command.Choice> options = mapTo25ChoicesThatContain(tokens, enteredValue);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.DECK_NAME -> {
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                Map<String, DeckModel> decks = Mapper.getDecks();
                List<Command.Choice> options = decks.values().stream()
                        .filter(value -> value.getAlias().contains(enteredValue))
                        .map((deck) -> new Command.Choice(deck.getName(), deck.getAlias()))
                        .limit(25)
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.AC_DECK -> {
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                Map<String, DeckModel> decks = Mapper.getDecks();
                List<Command.Choice> options = decks.values().stream()
                        .filter(deckModel -> deckModel.getType() == DeckModel.DeckType.ACTION_CARD)
                        .filter(value -> value.getAlias().contains(enteredValue))
                        .map((deck) -> new Command.Choice(deck.getName(), deck.getAlias()))
                        .limit(25)
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.SO_DECK -> {
                List<DeckModel> secretDecks = Mapper.getDecks().values().stream()
                        .filter(deckModel -> deckModel.getType() == DeckModel.DeckType.SECRET_OBJECTIVE)
                        .toList();
                List<Command.Choice> options = searchModels(event, secretDecks, null);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.STAGE_1_PUBLIC_DECK -> {
                List<DeckModel> public1Decks = Mapper.getDecks().values().stream()
                        .filter(deckModel -> deckModel.getType() == DeckModel.DeckType.PUBLIC_STAGE_1_OBJECTIVE)
                        .toList();
                List<Command.Choice> options = searchModels(event, public1Decks, null);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.STAGE_2_PUBLIC_DECK -> {
                List<DeckModel> public2Decks = Mapper.getDecks().values().stream()
                        .filter(deckModel -> deckModel.getType() == DeckModel.DeckType.PUBLIC_STAGE_2_OBJECTIVE)
                        .toList();
                List<Command.Choice> options = searchModels(event, public2Decks, null);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.RELIC_DECK -> {
                List<DeckModel> relicDecks = Mapper.getDecks().values().stream()
                        .filter(deckModel -> deckModel.getType() == DeckModel.DeckType.RELIC)
                        .toList();
                List<Command.Choice> options = searchModels(event, relicDecks, null);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.AGENDA_DECK -> {
                List<DeckModel> agendaDecks = Mapper.getDecks().values().stream()
                        .filter(deckModel -> deckModel.getType() == DeckModel.DeckType.AGENDA)
                        .toList();
                List<Command.Choice> options = searchModels(event, agendaDecks, null);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.EVENT_DECK -> {
                List<DeckModel> eventDecks = Mapper.getDecks().values().stream()
                        .filter(deckModel -> deckModel.getType() == DeckModel.DeckType.EVENT)
                        .toList();
                List<Command.Choice> options = searchModels(event, eventDecks, null);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.EXPLORATION_DECKS -> {
                List<DeckModel> exploreDecks = Mapper.getDecks().values().stream()
                        .filter(deckModel -> deckModel.getType() == DeckModel.DeckType.EXPLORE)
                        .toList();
                List<Command.Choice> options = searchModels(event, exploreDecks, null);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.TECHNOLOGY_DECK -> {
                List<DeckModel> techDecks = Mapper.getDecks().values().stream()
                        .filter(deckModel -> deckModel.getType() == DeckModel.DeckType.TECHNOLOGY)
                        .toList();
                List<Command.Choice> options = searchModels(event, techDecks, null);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.STRATEGY_CARD_SET -> {
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                Map<String, StrategyCardSetModel> decks = Mapper.getStrategyCardSets();
                List<Command.Choice> options = decks.values().stream()
                        .filter(scSet -> !"template".equals(scSet.getAlias()))
                        .filter(value -> value.getAlias().contains(enteredValue))
                        .map((scSet) -> new Command.Choice(scSet.getName(), scSet.getAlias()))
                        .limit(25)
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.BORDER_TYPE -> {
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                List<Command.Choice> options = Mapper.getBorderAnomalies().stream()
                        .filter(anomaly -> anomaly.getName().toLowerCase().contains(enteredValue))
                        .map(anomaly -> new Command.Choice(anomaly.getAutoCompleteName(), anomaly.getId()))
                        .limit(25)
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.AUTO_ARCHIVE_DURATION ->
                event.replyChoiceStrings("1_HOUR", "24_HOURS", "3_DAYS", "1_WEEK")
                        .queue(Consumers.nop(), BotLogger::catchRestError);
            case Constants.PLANET_TYPE -> {
                List<String> allPlanetTypes = Arrays.stream(PlanetTypeModel.PlanetType.values())
                        .map(PlanetTypeModel.PlanetType::toString)
                        .toList();
                event.replyChoiceStrings(allPlanetTypes).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.PLANET_TECH_SKIPS -> {
                List<String> allTechSkips = Arrays.stream(TechSpecialtyModel.TechSpecialty.values())
                        .map(TechSpecialtyModel.TechSpecialty::toString)
                        .toList();
                event.replyChoiceStrings(allTechSkips).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.TILE_TYPE -> {
                List<String> allTileTypes = Arrays.stream(ShipPositionModel.ShipPosition.values())
                        .map(ShipPositionModel.ShipPosition::getTypeString)
                        .toList();
                event.replyChoiceStrings(allTileTypes).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.TILE_WORMHOLES -> {
                List<String> allWormholeTypes = Arrays.stream(WormholeModel.Wormhole.values())
                        .limit(25)
                        .map(WormholeModel.Wormhole::toString)
                        .toList();
                event.replyChoiceStrings(allWormholeTypes).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.ADD_REMOVE -> {
                String enteredValue = event.getFocusedOption().getValue();
                List<String> values = List.of("add", "remove");
                List<Command.Choice> options = mapTo25ChoicesThatContain(values, enteredValue);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.UNIT_SOURCE -> {
                String enteredValue = event.getFocusedOption().getValue();
                List<Command.Choice> options = Mapper.getUnitSourcesDistinct().stream()
                        .filter(token -> token.contains(enteredValue))
                        .limit(25)
                        .map(token -> new Command.Choice(token, token))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.SOURCE -> {
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                List<Command.Choice> options = Stream.of(ComponentSource.values())
                        .filter(token -> token.toString().contains(enteredValue)
                                || token.prettyName().toLowerCase().contains(enteredValue))
                        .limit(25)
                        .map(token -> new Command.Choice(token.prettyName(), token.toString()))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.GAME_NAME -> {
                String enteredValue = event.getFocusedOption().getValue();
                List<Command.Choice> options = mapTo25ChoicesThatContain(GameManager.getGameNames(), enteredValue);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.GAME_STATISTIC -> {
                String enteredValue = event.getFocusedOption().getValue();
                List<GameStatTypes> stats = Arrays.asList(GameStatTypes.values());
                List<Command.Choice> options = stats.stream()
                        .filter(stat -> stat.search(enteredValue))
                        .limit(25)
                        .sorted(Comparator.comparing(GameStatTypes::getAutoCompleteName))
                        .map(stat -> new Command.Choice(stat.getAutoCompleteName(), stat.toString()))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.PLAYER_STATISTIC -> {
                String enteredValue = event.getFocusedOption().getValue();
                List<PlayerStatTypes> stats = Arrays.asList(PlayerStatTypes.values());
                List<Command.Choice> options = stats.stream()
                        .filter(stat -> stat.search(enteredValue))
                        .limit(25)
                        .sorted(Comparator.comparing(PlayerStatTypes::getAutoCompleteName))
                        .map(stat -> new Command.Choice(stat.getAutoCompleteName(), stat.toString()))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.USE_MAP_TEMPLATE, Constants.MAP_TEMPLATE -> {
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                List<MapTemplateModel> templates = Mapper.getMapTemplates();
                List<Command.Choice> options = templates.stream()
                        .filter(tmp -> tmp.autoCompleteString().toLowerCase().contains(enteredValue))
                        .limit(25)
                        .map(tmp -> new Command.Choice(tmp.autoCompleteString(), tmp.getAlias()))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.DRAFT_MODE -> {
                String enteredValue = event.getFocusedOption().getValue();
                List<FrankenDraftMode> modes = new ArrayList<>(Arrays.asList(FrankenDraftMode.values()));
                List<Command.Choice> options = modes.stream()
                        .filter(mode -> mode != FrankenDraftMode.AUCTION)
                        .filter(mode -> mode.search(enteredValue))
                        .limit(25)
                        .sorted(Comparator.comparing(FrankenDraftMode::getAutoCompleteName))
                        .map(mode -> new Command.Choice(mode.getAutoCompleteName(), mode.toString()))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.PROMOTE_TARGET -> {
                String enteredValue = event.getFocusedOption().getValue();
                List<Command.Choice> options = ServerPromoteCommand.servers.keySet().stream()
                        .filter(key -> ServerPromoteCommand.servers
                                .get(key)
                                .toLowerCase()
                                .contains(enteredValue))
                        .limit(25)
                        .map(key -> new Command.Choice(key, ServerPromoteCommand.servers.get(key)))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.PROMOTE_RANK -> {
                String enteredValue = event.getFocusedOption().getValue();
                List<Command.Choice> options = ServerPromoteCommand.servers.keySet().stream()
                        .filter(key -> ServerPromoteCommand.ranks
                                .get(key)
                                .toLowerCase()
                                .contains(enteredValue))
                        .limit(25)
                        .map(key -> new Command.Choice(key, ServerPromoteCommand.ranks.get(key)))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case "draft_pick" -> {
                if (!GameManager.isValid(gameName)) return;
                Game game = GameManager.getManagedGame(gameName).getGame();
                String enteredValue = event.getFocusedOption().getValue();
                List<String> availablePicks = game.getMiltyDraftManager().allRemainingOptionsForActive();
                List<Command.Choice> options = mapTo25ChoicesThatContain(availablePicks, enteredValue);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.RELIC -> {
                if (!GameManager.isValid(gameName)) return;
                Game game = GameManager.getManagedGame(gameName).getGame();
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();

                List<String> relicDeck =
                        Mapper.getDecks().get(game.getRelicDeckID()).getNewShuffledDeck();
                List<String> tableRelics = new ArrayList<>(relicDeck);
                boolean fogRestricted = game.isFowMode()
                        && !FoWHelper.isGameMaster(event.getUser().getId(), game);
                if (!fogRestricted) {
                    for (Player player : game.getRealPlayers()) {
                        for (String relic : player.getRelics()) {
                            if (Mapper.getRelic(relic) != null
                                    && Mapper.getRelic(relic).isFakeRelic()
                                    && !tableRelics.contains(relic)) {
                                tableRelics.add(relic);
                            }
                        }
                    }
                }
                Collections.shuffle(tableRelics, RandomHelper.current());

                List<Command.Choice> options = mapTo25ChoicesThatContain(tableRelics, enteredValue);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.LATEST_COMMAND -> {
                if (!GameManager.isValid(gameName)) return;
                Game game = GameManager.getManagedGame(gameName).getGame();
                String latestCommand;
                if (game.isFowMode() && !FoWHelper.isGameMaster(event.getUser().getId(), game)) {
                    latestCommand = "Game is Fog of War mode - last command is hidden.";
                } else {
                    latestCommand = StringUtils.left(game.getLatestCommand(), 100);
                }
                event.replyChoice(latestCommand, Constants.LATEST_COMMAND)
                        .queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.UNDO_OPTION -> {
                if (!GameManager.isValid(gameName)) return;
                Game game = GameManager.getManagedGame(gameName).getGame();
                if (game.isFowMode() && !FoWHelper.isGameMaster(event.getUser().getId(), game)) {
                    event.replyChoiceStrings("Game is Fog of War mode - you can't see what you are undoing.")
                            .queue(Consumers.nop(), BotLogger::catchRestError);
                    return;
                }

                List<Command.Choice> options =
                        GameUndoNameService.getUndoNamesToCommandText(game, 25).entrySet().stream()
                                .sorted(Map.Entry.comparingByKey(
                                        Comparator.comparing(GameUndoNameService::getUndoNumberFromFileName)
                                                .reversed()))
                                .limit(25)
                                .map(entry ->
                                        new Command.Choice(StringUtils.left(entry.getValue(), 100), entry.getKey()))
                                .toList();
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.TILE_NAME, Constants.TILE_NAME_FROM, Constants.TILE_NAME_TO, Constants.HS_TILE_POSITION -> {
                if (!GameManager.isValid(gameName)) return;
                Game game = GameManager.getManagedGame(gameName).getGame();
                String enteredValue = FracturePositions.canonical(
                        event.getFocusedOption().getValue().toLowerCase());
                if (Constants.ADD_FOG_TILE.equals(subcommandName) && Constants.TILE_NAME.equals(optionName)) {
                    var options = searchModels(event, TileHelper.getAllTileModels(), null);
                    event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
                } else if (Constants.MOVE_ALL_UNITS.equals(subcommandName) && Constants.TILE_NAME.equals(optionName)) {
                    List<Command.Choice> options = new ArrayList<>();
                    options.add(new Command.Choice(Constants.ALL, Constants.ALL));
                    options.addAll(mapTo25ChoicesThatContain(game.getTileMap().keySet(), enteredValue).stream()
                            .limit(24)
                            .toList());
                    event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
                } else if (game.isFowMode()) {
                    var options = mapTo25ChoicesThatContain(game.getTileMap().keySet(), enteredValue);
                    event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
                } else {
                    SupportedLanguage tileLanguage = Lang.of(game);
                    List<Command.Choice> options = game.getTileNameAutocompleteOptionsCache().stream()
                            .filter(value -> value.getKey().toLowerCase().contains(enteredValue)
                                    || FracturePositions.localized(value.getKey(), tileLanguage)
                                            .toLowerCase()
                                            .contains(enteredValue))
                            .limit(25)
                            .map(value -> new Command.Choice(
                                    FracturePositions.localized(value.getKey(), tileLanguage), value.getValue()))
                            .collect(Collectors.toList());
                    event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
                }
            }
            case Constants.PLANET,
                    Constants.PLANET2,
                    Constants.PLANET3,
                    Constants.PLANET4,
                    Constants.PLANET5,
                    Constants.PLANET6 -> {
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                Map<String, String> planets = Mapper.getPlanetRepresentations();
                ManagedGame managedGame = GameManager.getManagedGame(gameName);
                if (managedGame != null && !managedGame.isFowMode()) {
                    Game game = managedGame.getGame();
                    Set<String> planetIDs = game.getPlanets();
                    List<Command.Choice> options = planets.entrySet().stream()
                            .filter(value -> value.getValue().toLowerCase().contains(enteredValue))
                            .filter(value -> planetIDs.isEmpty() || planetIDs.contains(value.getKey()))
                            .limit(25)
                            .map(value -> new Command.Choice(
                                    value.getValue() + " (" + Helper.getPlanetResources(value.getKey(), game) + "/"
                                            + Helper.getPlanetInfluence(value.getKey(), game) + ")",
                                    value.getKey()))
                            .collect(Collectors.toList());
                    event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
                } else {
                    List<Command.Choice> options = planets.entrySet().stream()
                            .filter(value -> value.getValue().toLowerCase().contains(enteredValue))
                            .limit(25)
                            .map(value -> new Command.Choice(value.getValue(), value.getKey()))
                            .collect(Collectors.toList());
                    event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
                }
            }
            case Constants.LEADER, Constants.LEADER_1, Constants.LEADER_2, Constants.LEADER_3, Constants.LEADER_4 -> {
                if (!GameManager.isValid(gameName)) return;
                Game game = GameManager.getManagedGame(gameName).getGame();
                List<String> leaderIDs = new ArrayList<>();
                if (game.isFowMode() || Constants.LEADER_ADD.equals(event.getSubcommandName())) {
                    leaderIDs.addAll(Mapper.getLeaders().keySet());
                } else {
                    leaderIDs.addAll(List.of("agent", "commander", "hero"));
                    for (Player player_ : game.getPlayers().values()) {
                        leaderIDs.addAll(player_.getLeaderIDs());
                    }
                }

                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                List<Command.Choice> options = mapTo25ChoicesThatContain(leaderIDs, enteredValue);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.TF_PARADIGM -> {
                String deckID = "tf_paradigm";
                if (GameManager.isValid(gameName)) {
                    Game game = GameManager.getManagedGame(gameName).getGame();
                    deckID = game.getParadigmSpliceDeckID();
                }
                List<String> paradigms = Mapper.getDeck(deckID).getNewDeck();
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                List<Command.Choice> options = mapTo25ChoicesThatContain(paradigms, enteredValue);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.TECH, Constants.TECH2, Constants.TECH3, Constants.TECH4 -> {
                if (!GameManager.isValid(gameName)) return;
                Game game = GameManager.getManagedGame(gameName).getGame();
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                boolean fogRestricted = game != null
                        && game.isFowMode()
                        && !FoWHelper.isGameMaster(event.getUser().getId(), game);
                Map<String, TechnologyModel> techs = fogRestricted
                        ? Mapper.getTechs()
                        : Mapper.getTechs().entrySet().stream()
                                .filter(entry ->
                                        game != null && game.getTechnologyDeck().contains(entry.getKey()))
                                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

                List<Command.Choice> options = techChoicesMatchingName(techs, enteredValue);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.BREAKTHROUGH -> {
                if (!GameManager.isValid(gameName)) return;

                Game game = GameManager.getManagedGame(gameName).getGame();
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();

                boolean fogRestricted = game.isFowMode()
                        && !FoWHelper.isGameMaster(event.getUser().getId(), game);
                Set<BreakthroughModel> btSet;
                boolean addAllOpt;
                if (Constants.FRANKEN.equals(event.getName()) || fogRestricted) {
                    btSet = new HashSet<>(Mapper.getBreakthroughs().values());
                    addAllOpt = false;
                } else {
                    btSet = game.getPlayers().values().stream()
                            .flatMap(p -> p.getBreakthroughIDs().stream())
                            .map(Mapper::getBreakthrough)
                            .filter(Objects::nonNull)
                            .collect(Collectors.toSet());

                    addAllOpt = false;
                    for (Player p : game.getPlayers().values()) {
                        if (p.getBreakthroughIDs().size() > 1) {
                            addAllOpt = true;
                            break;
                        }
                    }
                }
                if (Constants.BREAKTHROUGH_SET_TG.equalsIgnoreCase(subcommandName)) {
                    addAllOpt = false;
                }

                List<Command.Choice> options = btSet.stream()
                        .filter(bt -> bt.getAutoCompleteName(game).toLowerCase().contains(enteredValue))
                        .limit(addAllOpt ? 24 : 25)
                        .map(bt -> new Command.Choice(bt.getAutoCompleteName(game), bt.getAlias()))
                        .collect(Collectors.toList());
                if (addAllOpt) {
                    options.addFirst(new Command.Choice("all", "all"));
                }
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.PLAYER_FACTION -> {
                if (!GameManager.isValid(gameName)) return;
                Game game = GameManager.getManagedGame(gameName).getGame();
                String enteredValue =
                        event.getFocusedOption().getValue().toLowerCase().trim();

                Function<Player, String> getDisp =
                        p -> game.isFowMode() ? p.getUserName() : p.getAutoCompleteRepresentation();
                List<Command.Choice> options = game.getPlayers().values().stream()
                        .filter(p -> getDisp.apply(p).toLowerCase().contains(enteredValue))
                        .limit(25)
                        .map(p -> new Command.Choice(getDisp.apply(p), p.getUserID()))
                        .toList();
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.FACTION_COLOR, Constants.TARGET_FACTION_OR_COLOR, Constants.SHOW_AS -> {
                if (!GameManager.isValid(gameName)) return;
                Game game = GameManager.getManagedGame(gameName).getGame();
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                if (game.isFowMode()) {
                    List<String> factionColors = new ArrayList<>(Mapper.getFactionIDs());
                    factionColors.addAll(Mapper.getColorNames());

                    List<String> factionColorsRetain = new ArrayList<>();
                    boolean privateGame = FoWHelper.isPrivateGame(game, null, event.getChannel());
                    for (Player player_ : game.getPlayers().values()) {
                        if (!privateGame) {
                            factionColorsRetain.add(player_.getFaction());
                        }
                        factionColorsRetain.add(player_.getColor());
                    }
                    factionColors.retainAll(factionColorsRetain);
                    SupportedLanguage language = Lang.of(game);
                    List<Command.Choice> options = factionColors.stream()
                            .filter(name -> name.toLowerCase().contains(enteredValue)
                                    || matchesRussianColor(name, enteredValue))
                            .sorted()
                            .limit(25)
                            .map(name -> new Command.Choice(factionOrColorLabel(name, language), name))
                            .toList();
                    event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
                } else {
                    List<Command.Choice> options = game.getPlayers().values().stream()
                            .filter(p -> p.getAutoCompleteRepresentation()
                                    .toLowerCase()
                                    .contains(enteredValue))
                            .limit(25)
                            .map(p -> new Command.Choice(p.getAutoCompleteRepresentation(), p.getColor()))
                            .toList();
                    event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
                }
            }
            case Constants.ABILITY,
                    Constants.ABILITY_1,
                    Constants.ABILITY_2,
                    Constants.ABILITY_3,
                    Constants.ABILITY_4,
                    Constants.ABILITY_5 -> {
                if (!GameManager.isValid(gameName)) return;
                Game game = GameManager.getManagedGame(gameName).getGame();
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                Map<String, AbilityModel> abilities = new HashMap<>();
                try {
                    Player player = CommandHelper.getPlayerFromGame(
                            game, event.getMember(), event.getUser().getId());
                    if (player != null
                            && (Constants.ABILITY_REMOVE.equals(subcommandName)
                                    || Constants.ABILITY_READY.equals(subcommandName)
                                    || Constants.ABILITY_EXHAUST.equals(subcommandName))) {
                        for (String abilityID : player.getAbilities()) {
                            abilities.put(abilityID, Mapper.getAbilities().get(abilityID));
                        }
                    } else if (player != null && Constants.ABILITY_ADD.equals(subcommandName)) {
                        abilities = Mapper.getAbilities();
                        for (String abilityID : player.getAbilities()) {
                            abilities.remove(abilityID);
                        }
                    } else {
                        abilities = Mapper.getAbilities();
                    }
                } catch (Exception e) {
                    BotLogger.error(new LogOrigin(event), "Ability Autocomplete Setup Error", e);
                    abilities = Mapper.getAbilities();
                }

                List<Command.Choice> options = abilities.entrySet().stream()
                        .filter(value -> value.getValue().search(enteredValue))
                        .limit(25)
                        .map(value -> new Command.Choice(value.getValue().getAutoCompleteName(), value.getKey()))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.RANDOM_TYPE -> {
                String enteredValue = event.getFocusedOption().getValue();
                List<Command.Choice> options = Arrays.stream(RandomOption.values())
                        .filter(value -> value.search(enteredValue))
                        .limit(25)
                        .map(value -> new Command.Choice(value.getAutoCompleteName(), value.toString()))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.PRIORITY_TRACK -> {
                String enteredValue = event.getFocusedOption().getValue();
                List<Command.Choice> options = Arrays.stream(PriorityTrackMode.values())
                        .filter(value -> value.search(enteredValue))
                        .limit(25)
                        .map(value -> new Command.Choice(value.getAutoCompleteName(), value.toString()))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.ADD_DRAFTABLE_OPTION -> {
                if (!GameManager.isValid(gameName)) return;
                Game game = GameManager.getManagedGame(gameName).getGame();
                if (!DraftManager.hasDraftManager(game)) return;

                DraftManager draftManager = game.getDraftManager();
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                List<String> draftableOptions = DraftComponentFactory.getKnownDraftableClasses();
                List<Draftable> alreadyInDraft = draftManager.getDraftables();

                List<Command.Choice> options = draftableOptions.stream()
                        .filter(option -> option.toLowerCase().contains(enteredValue))
                        .filter(option -> alreadyInDraft.stream()
                                .noneMatch(draftable -> draftable.getType().equals(DraftableType.of(option))))
                        .limit(25)
                        .map(option -> new Command.Choice(option, option))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.SET_ORCHESTRATOR_OPTION -> {
                if (!GameManager.isValid(gameName)) return;
                Game game = GameManager.getManagedGame(gameName).getGame();
                if (!DraftManager.hasDraftManager(game)) return;

                DraftManager draftManager = game.getDraftManager();
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                List<String> draftableOptions = DraftComponentFactory.getKnownOrchestratorClasses();
                DraftOrchestrator alreadyInDraft = draftManager.getOrchestrator();

                if (alreadyInDraft != null) {
                    draftableOptions.remove(alreadyInDraft.getClass().getSimpleName());
                }

                List<Command.Choice> options = draftableOptions.stream()
                        .filter(option -> option.toLowerCase().contains(enteredValue))
                        .limit(25)
                        .map(option -> new Command.Choice(option, option))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.UNKNOWN_DRAFT_USER_ID_OPTION -> {
                if (!GameManager.isValid(gameName)) return;
                Game game = GameManager.getManagedGame(gameName).getGame();
                if (!DraftManager.hasDraftManager(game)) return;

                DraftManager draftManager = game.getDraftManager();
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                Predicate<String> isUnknownUserId =
                        id -> game.getPlayer(id) == null || event.getGuild().getMemberById(id) == null;
                List<String> userIDs = draftManager.getPlayerUserIds().stream()
                        .filter(isUnknownUserId)
                        .toList();

                List<Command.Choice> options = userIDs.stream()
                        .filter(option -> option.toLowerCase().contains(enteredValue))
                        .limit(25)
                        .map(option -> new Command.Choice(option, option))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.DRAFTABLE_TYPE_OPTION -> {
                if (!GameManager.isValid(gameName)) return;
                Game game = GameManager.getManagedGame(gameName).getGame();
                if (!DraftManager.hasDraftManager(game)) return;

                DraftManager draftManager = game.getDraftManager();
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();

                List<Command.Choice> options = draftManager.getDraftables().stream()
                        .map(Draftable::getType)
                        .map(DraftableType::toString)
                        .distinct()
                        .filter(option -> option.toLowerCase().contains(enteredValue))
                        .limit(25)
                        .map(option -> new Command.Choice(option, option))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.DRAFTABLE_CHOICE_KEY_OPTION -> {
                if (!GameManager.isValid(gameName)) return;
                Game game = GameManager.getManagedGame(gameName).getGame();
                if (!DraftManager.hasDraftManager(game)) return;

                DraftManager draftManager = game.getDraftManager();
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                String draftableTypeStr =
                        event.getOption(Constants.DRAFTABLE_TYPE_OPTION, null, OptionMapping::getAsString);
                if (draftableTypeStr == null) return;

                DraftableType draftableType = DraftableType.of(draftableTypeStr);
                Draftable draftable = draftManager.getDraftable(draftableType);
                if (draftable == null) return;

                List<DraftChoice> choices = draftable.getAllDraftChoices();
                List<DraftChoice> alreadyPicked = draftManager.getAllPicksOfType(draftableType);
                Predicate<DraftChoice> notPicked = choice -> alreadyPicked.stream()
                        .noneMatch(picked -> picked.choiceKey().equals(choice.choiceKey()));
                Predicate<DraftChoice> matchesEnteredText =
                        choice -> choice.choiceKey().toLowerCase().contains(enteredValue)
                                || choice.unformattedName().toLowerCase().contains(enteredValue);

                List<Command.Choice> options = choices.stream()
                        .filter(notPicked)
                        .filter(matchesEnteredText)
                        .limit(25)
                        .map(option -> new Command.Choice(option.unformattedName(), option.choiceKey()))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.DRAFT_FACTION_OPTION -> {
                if (!GameManager.isValid(gameName)) return;
                Game game = GameManager.getManagedGame(gameName).getGame();
                if (!DraftManager.hasDraftManager(game)) return;

                DraftManager draftManager = game.getDraftManager();
                FactionDraftable draftable = (FactionDraftable) draftManager.getDraftable(FactionDraftable.TYPE);
                if (draftable == null) return;

                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                List<DraftChoice> choices = draftable.getAllDraftChoices();
                List<FactionModel> availableFactions = choices.stream()
                        .map(choice -> Mapper.getFactions().get(choice.choiceKey()))
                        .filter(Objects::nonNull)
                        .toList();
                List<Command.Choice> options = availableFactions.stream()
                        .filter(faction ->
                                faction.getAutoCompleteName().toLowerCase().contains(enteredValue))
                        .limit(25)
                        .map(faction -> new Command.Choice(faction.getFactionName(), faction.getAlias()))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.KELERES_FLAVOR_OPTION -> {
                if (!GameManager.isValid(gameName)) return;
                Game game = GameManager.getManagedGame(gameName).getGame();
                if (!DraftManager.hasDraftManager(game)) return;

                DraftManager draftManager = game.getDraftManager();
                FactionDraftable draftable = (FactionDraftable) draftManager.getDraftable(FactionDraftable.TYPE);
                if (draftable == null) return;

                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                List<DraftChoice> choices = draftable.getAllDraftChoices();
                List<DraftChoice> pickedFactions = draftManager.getAllPicksOfType(FactionDraftable.TYPE);

                List<String> keleresFlavors = FactionDraftable.getKeleresFlavors();
                List<String> alreadyPickedFlavors = keleresFlavors.stream()
                        .filter(faction -> pickedFactions.stream()
                                .anyMatch(picked -> picked.choiceKey().equals(faction)))
                        .toList();
                List<String> possiblyPickedFlavors = keleresFlavors.stream()
                        .filter(faction -> alreadyPickedFlavors.stream().noneMatch(picked -> picked.equals(faction)))
                        .filter(faction -> choices.stream()
                                .anyMatch(choice -> choice.choiceKey().equals(faction)))
                        .toList();
                List<String> safeFlavors = keleresFlavors.stream()
                        .filter(faction -> possiblyPickedFlavors.stream().noneMatch(picked -> picked.equals(faction)))
                        .toList();
                List<Command.Choice> options = new ArrayList<>();
                options.addAll(safeFlavors.stream()
                        .filter(faction -> faction.toLowerCase().contains(enteredValue))
                        .limit(25)
                        .map(faction -> new Command.Choice(
                                Mapper.getFactions().get(faction).getFactionName(), faction))
                        .toList());
                options.addAll(possiblyPickedFlavors.stream()
                        .filter(faction -> faction.toLowerCase().contains(enteredValue))
                        .limit(25 - options.size())
                        .map(faction -> new Command.Choice(
                                Mapper.getFactions().get(faction).getFactionName() + " (may be taken!!)", faction))
                        .toList());
                if (options.isEmpty()) {
                    options.addAll(keleresFlavors.stream()
                            .filter(faction -> faction.toLowerCase().contains(enteredValue))
                            .limit(25)
                            .map(faction -> new Command.Choice(
                                    Mapper.getFactions().get(faction).getFactionName() + " (all playable)", faction))
                            .toList());
                }
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.DEBT_POOL -> {
                if (!GameManager.isValid(gameName)) return;
                Game game = GameManager.getManagedGame(gameName).getGame();
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                Set<String> pools = new HashSet<>(game.getAllDebtPoolIcons().keySet());
                pools.add(Constants.DEBT_DEFAULT_POOL.toLowerCase());
                List<Command.Choice> options = mapTo25ChoicesThatContain(pools, enteredValue);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.SEAT_COUNT_OPTION -> {
                String enteredValue = event.getFocusedOption().getValue();
                if (!enteredValue.isBlank()) return;

                if (!GameManager.isValid(gameName)) return;
                Game game = GameManager.getManagedGame(gameName).getGame();
                if (!DraftManager.hasDraftManager(game)) return;

                DraftManager draftManager = game.getDraftManager();
                SeatDraftable draftable = (SeatDraftable) draftManager.getDraftable(SeatDraftable.TYPE);
                if (draftable == null) return;
                String mapTemplateId = game.getMapTemplateID();
                if (mapTemplateId == null) return;
                MapTemplateModel mapTemplate = Mapper.getMapTemplate(mapTemplateId);
                if (mapTemplate == null) return;
                int maxSeats = mapTemplate.getPlayerCount();
                event.replyChoice(maxSeats + " seats", maxSeats).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.DRAFT_SLICE_OPTION -> {
                if (!GameManager.isValid(gameName)) return;
                Game game = GameManager.getManagedGame(gameName).getGame();
                if (!DraftManager.hasDraftManager(game)) return;

                DraftManager draftManager = game.getDraftManager();
                SliceDraftable draftable = (SliceDraftable) draftManager.getDraftable(SliceDraftable.TYPE);
                if (draftable == null) return;
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();

                event.replyChoices(draftable.getDraftSlices().stream()
                                .filter(slice -> slice.getName().toLowerCase().contains(enteredValue))
                                .map(slice -> new Command.Choice(slice.getName(), slice.getName()))
                                .limit(25)
                                .toList())
                        .queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.DRAFT_TILE_1_OPTION,
                    Constants.DRAFT_TILE_2_OPTION,
                    Constants.DRAFT_TILE_3_OPTION,
                    Constants.DRAFT_TILE_4_OPTION,
                    Constants.DRAFT_TILE_5_OPTION,
                    Constants.DRAFT_TILE_6_OPTION,
                    Constants.DRAFT_TILE_7_OPTION,
                    Constants.DRAFT_TILE_8_OPTION,
                    Constants.DRAFT_TILE_9_OPTION -> {
                if (!GameManager.isValid(gameName)) return;
                Game game = GameManager.getManagedGame(gameName).getGame();
                DraftTileManager draftTileManager = game.getDraftTileManager();
                if (draftTileManager.getAll().isEmpty()) {
                    DraftTileManager.resetForGame(game);
                }
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                Predicate<MiltyDraftTile> matchesEnteredText = tile -> {
                    String representation =
                            Mapper.getTileRepresentation(tile.getTile().getTileID());
                    return representation != null
                            && representation.toLowerCase().contains(enteredValue);
                };

                List<MiltyDraftTile> tiles = draftTileManager.getAll().stream()
                        .filter(matchesEnteredText)
                        .limit(25)
                        .toList();
                event.replyChoices(tiles.stream()
                                .map(t -> new Command.Choice(
                                        Mapper.getTileRepresentation(t.getTile().getTileID()) + " ("
                                                + t.getTile().getTileID() + ")",
                                        t.getTile().getTileID()))
                                .toList())
                        .queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.PICK_COUNT_OPTION -> {
                String enteredValue = event.getFocusedOption().getValue();
                if (!enteredValue.isBlank()) return;

                if (!GameManager.isValid(gameName)) return;
                Game game = GameManager.getManagedGame(gameName).getGame();
                if (!DraftManager.hasDraftManager(game)) return;

                DraftManager draftManager = game.getDraftManager();
                SpeakerOrderDraftable draftable =
                        (SpeakerOrderDraftable) draftManager.getDraftable(SpeakerOrderDraftable.TYPE);
                if (draftable == null) return;

                int playerCount = draftManager.getPlayerStates().size();
                int maxSeats = Math.min(playerCount, 8);
                event.replyChoice(maxSeats + " speaker order positions", maxSeats)
                        .queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.PLAYER_PICKS_OPTION -> {
                if (!GameManager.isValid(gameName)) return;
                Game game = GameManager.getManagedGame(gameName).getGame();
                if (!DraftManager.hasDraftManager(game)) return;
                DraftManager draftManager = game.getDraftManager();

                String draftableTypeStr =
                        event.getOption(Constants.DRAFTABLE_TYPE_OPTION, null, OptionMapping::getAsString);
                if (draftableTypeStr == null) return;

                DraftableType draftableType = DraftableType.of(draftableTypeStr);
                // Verify type is in draft
                Draftable draftable = draftManager.getDraftable(draftableType);
                if (draftable == null) return;

                String enteredValue = event.getFocusedOption().getValue().toLowerCase();

                List<DraftChoice> allPicks = draftManager.getAllPicksOfType(draftableType);
                event.replyChoices(allPicks.stream()
                                .filter(option ->
                                        option.unformattedName().toLowerCase().contains(enteredValue))
                                .limit(25)
                                .map(option -> new Command.Choice(option.unformattedName(), option.choiceKey()))
                                .collect(Collectors.toList()))
                        .queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.PACKAGE_KEY_OPTION -> {
                if (!GameManager.isValid(gameName)) return;
                Game game = GameManager.getManagedGame(gameName).getGame();
                if (!DraftManager.hasDraftManager(game)) return;
                DraftManager draftManager = game.getDraftManager();
                AndcatReferenceCardsDraftable draftable =
                        (AndcatReferenceCardsDraftable) draftManager.getDraftable(AndcatReferenceCardsDraftable.TYPE);
                if (draftable == null) return;
                event.replyChoices(draftable.getReferenceCardPackages().keySet().stream()
                                .map(key -> new Command.Choice(key.toString(), key))
                                .collect(Collectors.toList()))
                        .queue(Consumers.nop(), BotLogger::catchRestError);
            }
        }
    }

    private static void resolveActionCardDiscardAutoComplete(
            @NotNull CommandAutoCompleteInteractionEvent event,
            @NotNull String subCommandName,
            @NotNull String optionName,
            @NotNull String gameName) {
        if (!Constants.ACTION_CARD_ID.equals(optionName)) return;
        switch (subCommandName) {
            case Constants.PICK_AC_FROM_DISCARD, Constants.SHUFFLE_AC_BACK_INTO_DECK -> {
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                Game game = GameManager.getManagedGame(gameName).getGame();
                Player viewer = TestBedService.resolveActingPlayer(
                        game, event, game.getPlayer(event.getUser().getId()));
                boolean hideUnplayed = ActionCardHelper.hidesUnplayedDiscards(game, viewer);
                Map<String, Integer> discardActionCardIDs = game.getDiscardActionCards();
                List<Command.Choice> options = discardActionCardIDs.entrySet().stream()
                        .filter(entry -> ActionCardHelper.isDiscardVisible(game, hideUnplayed, entry.getKey()))
                        .map(entry -> Map.entry(Mapper.getActionCard(entry.getKey()), entry.getValue()))
                        .filter(entry -> entry.getKey().getName().toLowerCase().contains(enteredValue))
                        .limit(25)
                        .map(entry -> new Command.Choice(
                                entry.getKey().getName() + " (" + entry.getValue() + ")", entry.getValue()))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
        }
    }

    private static void resolveDeveloperCommandAutoComplete(
            @NotNull CommandAutoCompleteInteractionEvent event,
            @NotNull String subCommandName,
            @NotNull String optionName) {
        switch (subCommandName) {
            case Constants.SET_SETTING -> {
                switch (optionName) {
                    case Constants.SETTING_TYPE ->
                        event.replyChoiceStrings("string", "number", "bool")
                                .queue(Consumers.nop(), BotLogger::catchRestError);
                    case Constants.SETTING_NAME -> {
                        var settings = Arrays.stream(GlobalSettings.ImplementedSettings.values())
                                .map(GlobalSettings.ImplementedSettings::toString)
                                .toList();
                        replyWith25ChoicesThatContainValue(event, settings);
                    }
                }
            }
            case Constants.RUN_CRON -> {
                if (!Constants.CRON_NAME.equals(optionName)) return;
                replyWith25ChoicesThatContainValue(event, CronManager.getCronNames());
            }
            default -> {}
        }
    }

    private static void resolveSearchCommandAutoComplete(
            @NotNull CommandAutoCompleteInteractionEvent event,
            @NotNull String subCommandName,
            @NotNull String optionName) {
        if (!Constants.SEARCH.equals(optionName)) return;
        ComponentSource source =
                ComponentSource.fromString(event.getOption(Constants.SOURCE, null, OptionMapping::getAsString));
        List<Command.Choice> options = null;
        switch (subCommandName) {

            /* From \data\ */
            case Constants.SEARCH_ABILITIES ->
                options = searchModels(event, Mapper.getAbilities().values(), source, true);
            case Constants.SEARCH_ACTION_CARDS ->
                options = searchModels(event, Mapper.getActionCards().values(), source, true);
            case Constants.SEARCH_AGENDAS ->
                options = searchModels(event, Mapper.getAgendas().values(), source, true);
            case Constants.SEARCH_GALACTIC_EVENTS ->
                options = searchModels(event, Mapper.getGalacticEvents().values(), source, true);
            case Constants.SEARCH_RULES ->
                options = searchModels(event, Mapper.getRules().values(), source);
            case Constants.SEARCH_BREAKTHROUGHS ->
                options = searchModels(event, Mapper.getBreakthroughs().values(), source, true);
            case Constants.SEARCH_ATTACHMENTS ->
                options = searchModels(event, Mapper.getAttachments().values(), source);
            // no /search colors yet, but there is /help sample_colors
            // no /search combat_modifiers yet
            case Constants.SEARCH_DECKS ->
                options = searchModels(event, Mapper.getDecks().values(), source);
            case Constants.SEARCH_EVENTS ->
                options = searchModels(event, Mapper.getEvents().values(), source);
            case Constants.SEARCH_EXPLORES ->
                options = searchModels(event, Mapper.getExplores().values(), source, true);
            case Constants.SEARCH_FACTIONS ->
                options = searchModels(event, Mapper.getFactions().values(), source);
            // no /search franken_errata yet
            // no /search generic_cards yet
            case Constants.SEARCH_LEADERS, Constants.SEARCH_GENOMES, Constants.SEARCH_PARADIGMS ->
                options = searchModels(event, Mapper.getLeaders().values(), source, true);
            // no /search map_templates yet
            case Constants.SEARCH_PROMISSORY_NOTES ->
                options = searchModels(event, Mapper.getPromissoryNotes().values(), source, true);
            case Constants.SEARCH_PUBLIC_OBJECTIVES ->
                options = searchModels(event, Mapper.getPublicObjectives().values(), source, true);
            case Constants.SEARCH_RELICS ->
                options = searchModels(event, Mapper.getRelics().values(), source, true);
            case Constants.SEARCH_SECRET_OBJECTIVES ->
                options = searchModels(event, Mapper.getSecretObjectives().values(), source, true);
            // /search sources options are not populated from here
            // no /search strategy_card_sets yet
            case Constants.SEARCH_STRATEGY_CARDS ->
                options = searchModels(event, Mapper.getStrategyCards().values(), source, true);
            case Constants.SEARCH_TECHS ->
                options = searchModels(event, Mapper.getTechs().values(), source, true);
            case Constants.SEARCH_TOKENS ->
                options = searchModels(event, Mapper.getTokens().values(), source);
            case Constants.SEARCH_UNITS ->
                options = searchModels(event, Mapper.getUnits().values(), source, true);

            /* From \resources\ */
            // /search emojis options are not populated from here
            case Constants.SEARCH_TILES -> options = searchModels(event, TileHelper.getAllTileModels(), source);
            case Constants.SEARCH_PLANETS -> options = searchModels(event, TileHelper.getAllPlanetModels(), source);

            /* From others */
            // none of them are populated from here
        }
        event.replyChoices(Objects.requireNonNullElse(options, Collections.emptyList()))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static void resolveFindAutoComplete(
            @NotNull CommandAutoCompleteInteractionEvent event, @NotNull String optionName) {
        List<Command.Choice> options = switch (optionName) {
            case Constants.SEARCH_TYPE -> FindService.autoCompleteType(event);
            case Constants.SEARCH -> FindService.autoCompleteQuery(event);
            case Constants.SOURCE -> FindService.autoCompleteSource(event);
            default -> Collections.emptyList();
        };
        event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static void resolveTournamentAutoComplete(@NotNull CommandAutoCompleteInteractionEvent event) {
        if (TournamentService.isUnavailable() || !TournamentAccess.isTournamentAdmin(event.getMember())) {
            event.replyChoices(List.of()).queue(Consumers.nop(), BotLogger::catchRestError);
            return;
        }
        String typed = event.getFocusedOption().getValue().toLowerCase();
        List<Command.Choice> choices = TournamentService.getBean().listActive().stream()
                .map(tournament -> new Command.Choice(
                        StringUtils.left(
                                "#" + tournament.getId() + " · " + tournament.displayName() + " ("
                                        + tournament.getStatus().name().toLowerCase() + ")",
                                100),
                        String.valueOf(tournament.getId())))
                .filter(choice -> choice.getName().toLowerCase().contains(typed))
                .limit(25)
                .toList();
        event.replyChoices(choices).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static void resolveTestBedAutoComplete(
            @NotNull CommandAutoCompleteInteractionEvent event, @NotNull String optionName) {
        if (!TestBedService.isEnabled() || !TestBedService.isDeveloper(event.getMember())) {
            event.replyChoices(List.of()).queue(Consumers.nop(), BotLogger::catchRestError);
            return;
        }
        String gameName = GameNameService.getGameNameFromChannel(event);
        Game game = GameManager.isValid(gameName)
                ? GameManager.getManagedGame(gameName).getGame()
                : null;
        List<Command.Choice> choices = TestBedAutoComplete.choices(
                optionName, game, event.getFocusedOption().getValue());
        if (choices == null) return;
        event.replyChoices(choices).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static void resolveFrankenAutoComplete(
            @NotNull CommandAutoCompleteInteractionEvent event,
            @NotNull String subCommandName,
            @NotNull String optionName) {
        switch (subCommandName) {
            case Constants.FACTION_TECH_ADD, Constants.FACTION_TECH_REMOVE -> {
                switch (optionName) {
                    case Constants.TECH, Constants.TECH2, Constants.TECH3, Constants.TECH4 -> {
                        String enteredValue =
                                event.getFocusedOption().getValue().toLowerCase();
                        List<Command.Choice> options = Mapper.getTechs().values().stream()
                                .filter(entry -> entry.getFaction().isPresent())
                                .filter(entry -> entry.search(enteredValue))
                                .filter(model -> !model.getSource().isHiddenFromSearch())
                                .limit(25)
                                .map(entry -> new Command.Choice(entry.getAutoCompleteName(), entry.getAlias()))
                                .collect(Collectors.toList());
                        event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
                    }
                }
            }
            case Constants.LEADER_ADD, Constants.LEADER_REMOVE -> {
                switch (optionName) {
                    case Constants.LEADER,
                            Constants.LEADER_1,
                            Constants.LEADER_2,
                            Constants.LEADER_3,
                            Constants.LEADER_4 -> {
                        List<Command.Choice> options =
                                searchModels(event, Mapper.getLeaders().values(), null);
                        event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
                    }
                }
            }
            case Constants.BAN -> {
                switch (optionName) {
                    case Constants.LEADER,
                            Constants.LEADER_1,
                            Constants.LEADER_2,
                            Constants.LEADER_3,
                            Constants.LEADER_4 -> {
                        List<Command.Choice> options =
                                searchModels(event, Mapper.getLeaders().values(), null);
                        event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
                    }
                    case Constants.TECH, Constants.TECH2, Constants.TECH3, Constants.TECH4 -> {
                        String enteredValue =
                                event.getFocusedOption().getValue().toLowerCase();
                        List<Command.Choice> options = Mapper.getTechs().values().stream()
                                .filter(entry -> entry.getFaction().isPresent())
                                .filter(entry -> entry.search(enteredValue))
                                .limit(25)
                                .map(entry -> new Command.Choice(entry.getAutoCompleteName(), entry.getAlias()))
                                .collect(Collectors.toList());
                        event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
                    }
                    case Constants.TILE_NAME -> {
                        var options = searchModels(event, TileHelper.getAllTileModels(), null);
                        event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
                    }
                }
            }
        }
    }

    private static void resolvePlotAutoComplete(
            @NotNull CommandAutoCompleteInteractionEvent event, @NotNull String optionName) {
        if (!Constants.PLOT_CARDS.equals(optionName)) return;

        String enteredValue = event.getFocusedOption().getValue().toLowerCase();
        List<Command.Choice> options = Mapper.getPlots().values().stream()
                .filter(plot -> plot.search(enteredValue, null))
                .limit(25)
                .map(plot -> new Command.Choice(plot.getAutoCompleteName(), plot.getAlias()))
                .collect(Collectors.toList());
        event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static void resolveMapAutoComplete(
            @NotNull CommandAutoCompleteInteractionEvent event,
            @NotNull String subCommandName,
            @NotNull String optionName,
            @NotNull String gameName) {
        switch (subCommandName) {
            case Constants.ADD_TILE -> {
                if (!Constants.TILE_NAME.equals(optionName)) return;
                var options = searchModels(event, TileHelper.getAllTileModels(), null);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.REMOVE_TILE -> {
                if (!Constants.POSITION.equals(optionName)) return;
                Game game = GameManager.getManagedGame(gameName).getGame();
                String enteredValue = FracturePositions.canonical(
                        event.getFocusedOption().getValue().toLowerCase());
                List<Command.Choice> options = game.getTileMap().entrySet().stream()
                        .filter(entry -> entry.getValue().search(enteredValue))
                        .limit(25)
                        .map(entry -> new Command.Choice(entry.getValue().getAutoCompleteName(), entry.getKey()))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.PRESET -> {
                if (!Constants.MAP_TEMPLATE.equals(optionName)) return;
                String enteredValue = event.getFocusedOption().getValue();
                List<Command.Choice> options = mapTo25ChoicesThatContain(MapPresetService.templates, enteredValue);
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
        }
    }

    private static void resolveEventAutoComplete(
            CommandAutoCompleteInteractionEvent event, String subCommandName, String optionName, String gameName) {
        if (!Constants.EVENT_PLAY.equals(subCommandName)) return;
        if (!Constants.EVENT_ID.equals(optionName)) return;
        Game game = GameManager.getManagedGame(gameName).getGame();
        Player player = CommandHelper.getPlayerFromGame(
                game, event.getMember(), event.getUser().getId());
        String enteredValue = event.getFocusedOption().getValue().toLowerCase();
        Map<String, Integer> events = new HashMap<>(player.getEvents());
        List<Command.Choice> options = events.entrySet().stream()
                .filter(entry -> entry.getKey().contains(enteredValue))
                .limit(25)
                .map(entry -> new Command.Choice(entry.getValue() + " " + entry.getKey(), entry.getValue()))
                .collect(Collectors.toList());
        event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static void resolveExploreAutoComplete(
            @NotNull CommandAutoCompleteInteractionEvent event,
            @NotNull String subCommandName,
            @NotNull String optionName,
            @NotNull String gameName) {
        if (!Constants.USE.equals(subCommandName)) return;
        if (!Constants.EXPLORE_CARD_ID.equals(optionName)) return;
        ManagedGame managedGame = GameManager.getManagedGame(gameName);
        if (managedGame.isFowMode()) {
            event.replyChoice("You cannot see the autocomplete in Fog of War", "[error]")
                    .queue(Consumers.nop(), BotLogger::catchRestError);
            return;
        }

        Game game = managedGame.getGame();
        String enteredValue = event.getFocusedOption().getValue().toLowerCase();
        List<String> explores = game.getAllExplores();
        List<Command.Choice> options = explores.stream()
                .map(Mapper::getExplore)
                .filter(Objects::nonNull)
                .filter(e -> e.search(enteredValue))
                .limit(25)
                .sorted(Comparator.comparing(ExploreModel::getAutoCompleteName))
                .map(e -> new Command.Choice(e.getAutoCompleteName(), e.getId()))
                .collect(Collectors.toList());
        event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static void resolveStatusAutoComplete(
            @NotNull CommandAutoCompleteInteractionEvent event,
            @NotNull String subCommandName,
            @NotNull String optionName,
            @NotNull String gameName) {
        if (!Constants.SHUFFLE_OBJECTIVE_BACK.equals(subCommandName)
                && !Constants.SCORE_OBJECTIVE.equals(subCommandName)
                && !Constants.UNSCORE_OBJECTIVE.equals(subCommandName)) {
            return;
        }
        if (!Constants.PO_ID.equals(optionName)) {
            return;
        }
        String enteredValue = event.getFocusedOption().getValue().toLowerCase();
        Game game = GameManager.getManagedGame(gameName).getGame();
        List<Command.Choice> options = game.getRevealedPublicObjectives().entrySet().stream()
                .filter(entry -> (entry.getValue() + CustomObjective.englishName(entry.getKey()))
                        .toLowerCase()
                        .contains(enteredValue))
                .sorted(Map.Entry.comparingByValue())
                .limit(25)
                .map(e -> new Command.Choice(
                        e.getValue() + " - " + CustomObjective.englishName(e.getKey()), e.getValue()))
                .collect(Collectors.toList());
        event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static void resolveAgendaAutoComplete(
            @NotNull CommandAutoCompleteInteractionEvent event,
            @NotNull String subCommandName,
            @NotNull String optionName,
            @NotNull String gameName) {
        if (!Constants.AGENDA_ID.equals(optionName)) {
            return;
        }
        switch (subCommandName) {
            case Constants.ADD_LAW, Constants.PUT_DISCARD_BACK_INTO_DECK -> { // Agendas in Discard
                Game game = GameManager.getManagedGame(gameName).getGame();
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                List<Command.Choice> options = game.getDiscardAgendas().entrySet().stream()
                        .filter(entry -> (entry.getValue() + entry.getKey())
                                .toLowerCase()
                                .contains(enteredValue))
                        .sorted(Map.Entry.comparingByKey())
                        .limit(25)
                        .map(e -> new Command.Choice(
                                e.getValue() + " - "
                                        + Mapper.getAgenda(e.getKey()).getAutoCompleteName(),
                                e.getValue()))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.REVISE_LAW, Constants.ADD_CONTROL_TOKEN, Constants.REMOVE_LAW -> { // Agendas In Play
                Game game = GameManager.getManagedGame(gameName).getGame();
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                List<Command.Choice> options = game.getLaws().entrySet().stream()
                        .filter(entry -> (entry.getValue() + entry.getKey())
                                .toLowerCase()
                                .contains(enteredValue))
                        .sorted(Map.Entry.comparingByKey())
                        .limit(25)
                        .map(e -> new Command.Choice(
                                e.getValue() + " - "
                                        + Mapper.getAgenda(e.getKey()).getAutoCompleteName(),
                                e.getValue()))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
        }
    }

    private static void resolveSecretObjectiveAutoComplete(
            @NotNull CommandAutoCompleteInteractionEvent event,
            @NotNull String subCommandName,
            @NotNull String optionName,
            @NotNull String gameName) {
        if (!Constants.SECRET_OBJECTIVE_ID.equals(optionName) && !Constants.SO_ID.equals(optionName)) return;
        Game game = GameManager.getManagedGame(gameName).getGame();
        Player player = CommandHelper.getPlayerFromGame(
                game, event.getMember(), event.getUser().getId());
        if (player == null) return;
        switch (subCommandName) {
            case Constants.UNSCORE_SO -> { // Scored, safe to show Name/ID
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                List<Command.Choice> options = player.getSecretsScored().entrySet().stream()
                        .filter(entry -> (entry.getValue() + entry.getKey())
                                .toLowerCase()
                                .contains(enteredValue))
                        .sorted(Map.Entry.comparingByKey())
                        .limit(25)
                        .map(e -> new Command.Choice(
                                e.getValue() + " - "
                                        + Mapper.getSecretObjective(e.getKey()).getAutoCompleteName(),
                                e.getValue()))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.SCORE_SO,
                    Constants.DISCARD_SO,
                    Constants.SHOW_SO,
                    Constants.SHOW_TO_ALL -> { // In hand, not safe to show Name/ID
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                List<Command.Choice> options = player.getSecretsUnscored().entrySet().stream()
                        .filter(entry -> (entry.getValue() + entry.getKey())
                                .toLowerCase()
                                .contains(enteredValue))
                        .sorted(Map.Entry.comparingByValue())
                        .limit(25)
                        .map(e -> new Command.Choice(e.getValue() + "", e.getValue()))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case Constants.DRAW_SPECIFIC_SO -> {
                String enteredValue = event.getFocusedOption().getValue().toLowerCase();
                DeckModel soDeck = Mapper.getDeck(player.getGame().getSoDeckID());
                List<SecretObjectiveModel> possibleSecretObjectives = soDeck.getNewDeck().stream()
                        .map(Mapper::getSecretObjective)
                        .toList();
                List<Command.Choice> options = possibleSecretObjectives.stream()
                        .filter(soModel -> soModel.search(enteredValue))
                        .sorted(Comparator.comparing(SecretObjectiveModel::getName))
                        .limit(25)
                        .map(soModel -> new Command.Choice(soModel.getAutoCompleteName(), soModel.getAlias()))
                        .collect(Collectors.toList());
                event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
            }
        }
    }

    static List<Command.Choice> techChoicesMatchingName(Map<String, TechnologyModel> techs, String enteredValue) {
        return techs.entrySet().stream()
                .filter(entry -> entry.getValue().getName().toLowerCase().contains(enteredValue)
                        || Mapper.getLocalizedText().matchesRussianName(entry.getValue(), enteredValue))
                .limit(25)
                .map(entry -> new Command.Choice(
                        entry.getValue().getName() + " (" + entry.getValue().getSource() + ")", entry.getKey()))
                .toList();
    }

    private static <T extends ModelInterface & EmbeddableModel> List<Command.Choice> searchModels(
            CommandAutoCompleteInteractionEvent event, Collection<T> models, ComponentSource source) {
        return searchModels(event, models, source, false);
    }

    private static <T extends ModelInterface & EmbeddableModel> List<Command.Choice> searchModels(
            CommandAutoCompleteInteractionEvent event,
            Collection<T> models,
            ComponentSource source,
            boolean includeSelectedSource) {
        String query = event.getFocusedOption().getValue();
        String command = event.getName();
        boolean componentSearch = Constants.SEARCH.equals(command) || "search2".equals(command);
        SupportedLanguage language = componentSearch ? Lang.of(event, null) : SupportedLanguage.EN;
        String subcommand = event.getSubcommandName();
        boolean twilightsFall =
                Constants.SEARCH_GENOMES.equals(subcommand) || Constants.SEARCH_PARADIGMS.equals(subcommand);
        return models.stream()
                .filter(model -> model.getSource() != null)
                .filter(model -> model.search(query, source))
                .filter(model -> includeSelectedSource
                        ? !model.getSource().isHiddenFromSearch(source)
                        : !model.getSource().isHiddenFromSearch())
                .filter(model -> !(model instanceof ColorableModelInterface cm) || !cm.isDupe())
                .filter(model -> StringUtils.isNotBlank(model.getAlias())
                        && model.getAlias().length() <= 100)
                .limit(25)
                .map(model -> {
                    String translated = language.isEnglish()
                            ? null
                            : Mapper.getLocalizedText().translatedName(model, language, twilightsFall);
                    if (translated == null && twilightsFall && model instanceof LeaderModel leader) {
                        translated = leader.getTFNameIfAble();
                    }
                    String name = translated == null
                            ? model.getAutoCompleteName()
                            : translated + " [" + model.getSource() + "]";
                    return new Command.Choice(
                            StringUtils.abbreviate(StringUtils.defaultIfBlank(name, model.getAlias()), 100),
                            model.getAlias());
                })
                .toList();
    }

    private static void replyWith25ChoicesThatContainValue(
            CommandAutoCompleteInteractionEvent event, Collection<String> toFilter) {
        String enteredValue = event.getFocusedOption().getValue();
        var options = mapTo25ChoicesThatContain(toFilter, enteredValue);
        event.replyChoices(options).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static boolean matchesRussianColor(String factionOrColor, String enteredValue) {
        ColorModel color = Mapper.getColor(factionOrColor);
        return color != null && Mapper.getLocalizedText().matchesRussianName(color, enteredValue);
    }

    private static String factionOrColorLabel(String factionOrColor, SupportedLanguage language) {
        ColorModel color = Mapper.getColor(factionOrColor);
        return color == null ? factionOrColor : color.localizedName(language);
    }

    private static List<Command.Choice> mapTo25ChoicesThatContain(Collection<String> toFilter, String toContain) {
        return toFilter.stream()
                .filter(string -> string.toLowerCase().contains(toContain.toLowerCase()))
                .sorted()
                .limit(25)
                .map(string -> new Command.Choice(string, string))
                .toList();
    }
}
