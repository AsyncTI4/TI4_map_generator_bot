package ti4.discord.interactions.commands;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.experimental.UtilityClass;
import ti4.discord.interactions.commands.admin.AdminCommand;
import ti4.discord.interactions.commands.agenda.AgendaCommand;
import ti4.discord.interactions.commands.async.AsyncCommand;
import ti4.discord.interactions.commands.bothelper.BothelperCommand;
import ti4.discord.interactions.commands.bothelper.BothelperCommand2;
import ti4.discord.interactions.commands.breakthrough.BreakthroughCommand;
import ti4.discord.interactions.commands.button.GenericButtonCommand;
import ti4.discord.interactions.commands.cardsac.ACCardsCommand;
import ti4.discord.interactions.commands.cardspn.PNCardsCommand;
import ti4.discord.interactions.commands.cardsso.SOCardsCommand;
import ti4.discord.interactions.commands.combat.CombatCommand;
import ti4.discord.interactions.commands.custom.CustomCommand;
import ti4.discord.interactions.commands.developer.DeveloperCommand;
import ti4.discord.interactions.commands.draft.DraftCommand;
import ti4.discord.interactions.commands.ds.DiscordantStarsCommand;
import ti4.discord.interactions.commands.event.EventCommand;
import ti4.discord.interactions.commands.explore.ExploreCommand;
import ti4.discord.interactions.commands.fow.FOWCommand;
import ti4.discord.interactions.commands.franken.FrankenCommand;
import ti4.discord.interactions.commands.frankendraz.FrankenDrazCommand;
import ti4.discord.interactions.commands.game.GameCommand;
import ti4.discord.interactions.commands.help.HelpCommand;
import ti4.discord.interactions.commands.homebrew.HomebrewCommand;
import ti4.discord.interactions.commands.lazax.LazaxCommand;
import ti4.discord.interactions.commands.leaders.LeaderCommand;
import ti4.discord.interactions.commands.map.MapCommand;
import ti4.discord.interactions.commands.megagame.MegagameCommand;
import ti4.discord.interactions.commands.milty.MiltyCommand;
import ti4.discord.interactions.commands.planet.PlanetCommand;
import ti4.discord.interactions.commands.player.PlayerCommand;
import ti4.discord.interactions.commands.player.PlayerCommand2;
import ti4.discord.interactions.commands.plot.FrankenCommand2;
import ti4.discord.interactions.commands.relic.RelicCommand;
import ti4.discord.interactions.commands.rules.RulesCommand;
import ti4.discord.interactions.commands.search.FindCommand;
import ti4.discord.interactions.commands.search.SearchCommand;
import ti4.discord.interactions.commands.search.SearchCommand2;
import ti4.discord.interactions.commands.special.Special2Command;
import ti4.discord.interactions.commands.special.SpecialCommand;
import ti4.discord.interactions.commands.spin.SpinCommand;
import ti4.discord.interactions.commands.statistics.StatisticsCommand;
import ti4.discord.interactions.commands.statistics.StatisticsCommand2;
import ti4.discord.interactions.commands.status.StatusCommand;
import ti4.discord.interactions.commands.tech.TechCommand;
import ti4.discord.interactions.commands.testbed.TestBedCommand;
import ti4.discord.interactions.commands.tf.TwilightFallCommand;
import ti4.discord.interactions.commands.tigl.TiglCommand;
import ti4.discord.interactions.commands.tokens.AddCCCommand;
import ti4.discord.interactions.commands.tokens.AddFrontierTokensCommand;
import ti4.discord.interactions.commands.tokens.AddTokenCommand;
import ti4.discord.interactions.commands.tokens.RemoveAllCC;
import ti4.discord.interactions.commands.tokens.RemoveCCCommand;
import ti4.discord.interactions.commands.tokens.RemoveTokenCommand;
import ti4.discord.interactions.commands.tournament.TournamentCommand;
import ti4.discord.interactions.commands.transaction.TransactionCommand;
import ti4.discord.interactions.commands.uncategorized.AllInfoCommand;
import ti4.discord.interactions.commands.uncategorized.CardsInfoCommand;
import ti4.discord.interactions.commands.uncategorized.RollForFaction;
import ti4.discord.interactions.commands.uncategorized.ShowDistancesCommand;
import ti4.discord.interactions.commands.uncategorized.ShowGameCommand;
import ti4.discord.interactions.commands.units.AddUnitDamage;
import ti4.discord.interactions.commands.units.AddUnits;
import ti4.discord.interactions.commands.units.CaptureCommand;
import ti4.discord.interactions.commands.units.LandUnits;
import ti4.discord.interactions.commands.units.ModifyUnitsButtons;
import ti4.discord.interactions.commands.units.MoveUnits;
import ti4.discord.interactions.commands.units.RemoveAllUnitDamage;
import ti4.discord.interactions.commands.units.RemoveAllUnits;
import ti4.discord.interactions.commands.units.RemoveUnitDamage;
import ti4.discord.interactions.commands.units.RemoveUnits;
import ti4.discord.interactions.commands.user.UserCommand;

@UtilityClass
public class SlashCommandManager {

    private static final Map<String, ParentCommand> commands = Stream.of(
                    new AddUnits(),
                    new LandUnits(),
                    new RemoveUnits(),
                    new RemoveAllUnits(),
                    new AllInfoCommand(),
                    new CardsInfoCommand(),
                    new RollForFaction(),
                    new ShowGameCommand(),
                    new ShowDistancesCommand(),
                    new AddCCCommand(),
                    new RemoveCCCommand(),
                    new RemoveAllCC(),
                    new SearchCommand2(),
                    new FindCommand(),
                    new AddFrontierTokensCommand(),
                    new MoveUnits(),
                    new ModifyUnitsButtons(),
                    new RemoveTokenCommand(),
                    new AddTokenCommand(),
                    new AddUnitDamage(),
                    new RemoveUnitDamage(),
                    new RemoveAllUnitDamage(),
                    new TransactionCommand(),
                    new MapCommand(),
                    new HelpCommand(),
                    new SearchCommand(),
                    new ExploreCommand(),
                    new RelicCommand(),
                    new RulesCommand(),
                    new AdminCommand(),
                    new DeveloperCommand(),
                    new TestBedCommand(),
                    new BothelperCommand(),
                    new BothelperCommand2(),
                    new PlayerCommand(),
                    new PlayerCommand2(),
                    new GameCommand(),
                    new ACCardsCommand(),
                    new PNCardsCommand(),
                    new SOCardsCommand(),
                    new StatusCommand(),
                    new AgendaCommand(),
                    new EventCommand(),
                    new SpecialCommand(),
                    new Special2Command(),
                    new LeaderCommand(),
                    new HomebrewCommand(),
                    new MegagameCommand(),
                    new TournamentCommand(),
                    new CombatCommand(),
                    new CustomCommand(),
                    new FOWCommand(),
                    new MiltyCommand(),
                    new FrankenCommand(),
                    new FrankenDrazCommand(),
                    new CaptureCommand(),
                    new GenericButtonCommand(),
                    new DiscordantStarsCommand(),
                    new TwilightFallCommand(),
                    new StatisticsCommand(),
                    new StatisticsCommand2(),
                    new TechCommand(),
                    new BreakthroughCommand(),
                    new FrankenCommand2(),
                    new PlanetCommand(),
                    new UserCommand(),
                    new LazaxCommand(),
                    new TiglCommand(),
                    new AsyncCommand(),
                    new DraftCommand(),
                    new SpinCommand())
            .collect(Collectors.toMap(ParentCommand::getName, command -> command));

    private static final Set<String> namesOfCommandsWithoutGame = commands.values().stream()
            .flatMap(SlashCommandManager::commandsWithoutGame)
            .collect(Collectors.toSet());

    private static Stream<String> commandsWithoutGame(ParentCommand parent) {
        if (parent.getSubcommands().isEmpty() && parent.getSubcommandGroups().isEmpty()) {
            return parent instanceof GameStateContainer ? Stream.empty() : Stream.of(parent.getName());
        }
        Stream<String> grouped = parent.getSubcommandGroups().values().stream()
                .flatMap(group ->
                        commandsWithoutGame(parent.getName() + " " + group.getName(), group.getGroupSubcommands()));
        return Stream.concat(commandsWithoutGame(parent.getName(), parent.getSubcommands()), grouped);
    }

    private static Stream<String> commandsWithoutGame(String prefix, Map<String, Subcommand> subcommands) {
        return subcommands.entrySet().stream()
                .filter(subcommand -> !(subcommand.getValue() instanceof GameStateContainer))
                .map(subcommand -> prefix + " " + subcommand.getKey());
    }

    public static boolean isWithoutGame(String fullCommandName) {
        return namesOfCommandsWithoutGame.contains(fullCommandName);
    }

    public static ParentCommand getCommand(String name) {
        return commands.get(name);
    }

    public static Collection<ParentCommand> getCommands() {
        return List.copyOf(commands.values());
    }
}
