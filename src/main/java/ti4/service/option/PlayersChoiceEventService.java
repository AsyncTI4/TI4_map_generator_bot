package ti4.service.option;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.commands.special.SetupNeutralPlayer;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.RandomHelper;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.GalacticEventModel;
import ti4.model.Mapper;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.tournament.TournamentSetupAccess;

@UtilityClass
public class PlayersChoiceEventService {

    public static final String PICK_SELECT = "playersChoicePick";
    public static final String PICK_RANDOM = "playersChoiceRandom";
    static final String PICKS_KEY = "playersChoicePicks";
    static final String DRAWN_KEY = "playersChoiceDrawn";
    static final int EVENTS_DRAWN = 2;

    public record PoolEvent(String id, String name, Consumer<Game> enable) {

        String displayName(SupportedLanguage language) {
            return Mapper.getLocalizedText().field(ModelType.GALACTIC_EVENT, id, "name", name, language);
        }
    }

    static final List<PoolEvent> POOL = List.of(
            new PoolEvent("hidden_agenda", "Hidden Agenda", game -> game.setHiddenAgendaMode(true)),
            new PoolEvent("age_exploration", "Age of Exploration", game -> game.setAgeOfExplorationMode(true)),
            new PoolEvent("total_war", "Total War", game -> game.setTotalWarMode(true)),
            new PoolEvent("dangerous_wilds", "Dangerous Wilds", game -> game.setDangerousWildsMode(true)),
            new PoolEvent("age_fighters", "Age of Fighters", game -> game.setAgeOfFightersMode(true)),
            new PoolEvent("mercenaries", "Mercenaries for Hire", game -> game.setMercenariesForHireMode(true)),
            new PoolEvent("zealous_orthodoxy", "Zealous Orthodoxy", game -> game.setZealousOrthodoxyMode(true)),
            new PoolEvent(
                    "cultural_exchange",
                    "Cultural Exchange Program",
                    game -> game.setCulturalExchangeProgramMode(true)),
            new PoolEvent("cosmic_phenomenae", "Cosmic Phenomenae", game -> game.setCosmicPhenomenaeMode(true)),
            new PoolEvent(
                    "monuments_ages", "Monuments to the Ages", PlayersChoiceEventService::enableMonumentsToTheAges),
            new PoolEvent("weird_wormholes", "Weird Wormholes", game -> game.setWeirdWormholesMode(true)),
            new PoolEvent("cosmic_convergence", "Cosmic Convergence", game -> game.setCosmicConvergenceMode(true)),
            new PoolEvent("wild_wild_galaxy", "Wild, Wild Galaxy", game -> game.setWildWildGalaxyMode(true)),
            new PoolEvent("call_of_the_void", "Call of the Void", game -> game.setCallOfTheVoidMode(true)),
            new PoolEvent(
                    "cowabunga", "Conventions of War Abandoned", game -> game.setConventionsOfWarAbandonedMode(true)),
            new PoolEvent("advent_war_sun", "Advent of the War Sun", game -> game.setAdventOfTheWarsunMode(true)),
            new PoolEvent("stellar_atomics", "Stellar Atomics", game -> game.setStellarAtomicsMode(true)));

    private static void enableMonumentsToTheAges(Game game) {
        game.setMonumentToTheAgesMode(true);
        if (game.getPlayerFromColorOrFaction("neutral") == null) {
            game.setupNeutralPlayer(SetupNeutralPlayer.pickNeutralColor(game));
        }
    }

    public static Optional<PoolEvent> findEvent(String id) {
        return POOL.stream().filter(event -> event.id().equals(id)).findFirst();
    }

    public static boolean isDrawn(Game game) {
        return StringUtils.isNotBlank(game.getStoredValue(DRAWN_KEY));
    }

    public static void reapplyDrawn(Game game) {
        for (String id : game.getStoredValue(DRAWN_KEY).split(",")) {
            findEvent(id).ifPresent(event -> event.enable().accept(game));
        }
    }

    public static void disable(Game game) {
        game.setPlayersChoiceMode(false);
        game.removeStoredValue(PICKS_KEY);
    }

    public static void offerPicks(Game game) {
        MessageChannel channel = game.getActionsChannel();
        if (channel == null || isDrawn(game)) return;
        if (TournamentSetupAccess.isSetupGame(game)) {
            MessageHelper.sendMessageToChannel(
                    channel, Texts.getBean().render(Msg.of("setup.choice.tournament"), Lang.of(game), game));
            return;
        }
        if (pickers(game).isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    channel, Texts.getBean().render(Msg.of("setup.choice.empty"), Lang.of(game), game));
            return;
        }
        MessageHelper.sendMessageToChannel(
                channel,
                Texts.getBean()
                        .render(
                                Msg.of("setup.choice.public")
                                        .with("ping", game.getPing())
                                        .with("count", EVENTS_DRAWN),
                                Lang.of(game),
                                game));
        Map<String, String> picks = picks(game);
        pickers(game).stream()
                .filter(player -> !picks.containsKey(player.getUserID()))
                .forEach(PlayersChoiceEventService::sendPickMenu);
    }

    private static void sendPickMenu(Player player) {
        MessageChannel thread = player.getCardsInfoThread();
        if (thread == null) return;
        List<String> blocks = new ArrayList<>();
        blocks.add(Texts.getBean()
                .render(
                        Msg.of("setup.choice.private")
                                .with("player", player.getRepresentation())
                                .with("count", EVENTS_DRAWN),
                        Lang.of(player.getGame()),
                        player.getGame()));
        SupportedLanguage language = Lang.of(player);
        POOL.forEach(event ->
                blocks.add(cardText(event, "### " + CardEmojis.Event + " " + event.displayName(language)) + "\n"));
        List<String> messages = MessageHelper.packBlocksIntoMessages(blocks, Message.MAX_CONTENT_LENGTH);
        sendInOrder(thread, messages, 0, language);
    }

    private static String cardText(PoolEvent event, String title) {
        String header = title + "\n";
        GalacticEventModel model = Mapper.getGalacticEvent(event.id());
        if (model == null) return header;
        return header + model.getText().replace("For:", "**For:**") + "\n";
    }

    private static void sendInOrder(
            MessageChannel thread, List<String> messages, int index, SupportedLanguage language) {
        if (index >= messages.size()) {
            sendRandomOption(thread, language);
            return;
        }
        MessageCreateAction send = thread.sendMessage(messages.get(index));
        if (index == messages.size() - 1) send = send.addComponents(ActionRow.of(pickMenu(language)));
        send.queue(sent -> sendInOrder(thread, messages, index + 1, language), BotLogger::catchRestError);
    }

    private static void sendRandomOption(MessageChannel thread, SupportedLanguage language) {
        thread.sendMessage(Texts.getBean().render(Msg.of("setup.choice.random"), language, null))
                .addComponents(ActionRow.of(
                        Buttons.gray(PICK_RANDOM, Msg.of("setup.choice.random.button"), language, MiscEmojis.RollDice)))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static StringSelectMenu pickMenu(SupportedLanguage language) {
        List<SelectOption> options = POOL.stream()
                .map(event -> SelectOption.of(
                        StringUtils.abbreviate(event.displayName(language), SelectOption.LABEL_MAX_LENGTH), event.id()))
                .toList();
        return StringSelectMenu.create(PICK_SELECT)
                .setPlaceholder(Texts.getBean().render(Msg.of("setup.choice.placeholder"), language, null))
                .addOptions(options)
                .setRequiredRange(1, 1)
                .build();
    }

    public static List<Player> pickers(Game game) {
        return game.getPlayers().values().stream()
                .filter(player -> !player.isDummy() && !player.isNeutral())
                .toList();
    }

    public static Map<String, String> picks(Game game) {
        Map<String, String> picks = new LinkedHashMap<>();
        for (String entry : game.getStoredValue(PICKS_KEY).split(";")) {
            String[] parts = entry.split(":", 2);
            if (parts.length == 2 && findEvent(parts[1]).isPresent()) picks.put(parts[0], parts[1]);
        }
        return picks;
    }

    private static void savePicks(Game game, Map<String, String> picks) {
        game.setStoredValue(
                PICKS_KEY,
                picks.entrySet().stream()
                        .map(entry -> entry.getKey() + ":" + entry.getValue())
                        .collect(Collectors.joining(";")));
    }

    public static String recordRandomPick(Game game, Player player) {
        return recordPick(game, player, RandomHelper.pickRandomFromList(POOL).id());
    }

    public static String recordPick(Game game, Player player, String eventId) {
        if (!game.isPlayersChoiceMode()) return Texts.getBean().render(Msg.of("setup.choice.off"), Lang.of(game), game);
        if (isDrawn(game)) return Texts.getBean().render(Msg.of("setup.choice.drawn"), Lang.of(game), game);
        if (TournamentSetupAccess.isSetupGame(game))
            return Texts.getBean().render(Msg.of("setup.choice.lobby"), Lang.of(game), game);
        if (player == null || !pickers(game).contains(player))
            return Texts.getBean().render(Msg.of("setup.choice.player"), Lang.of(game), game);
        Optional<PoolEvent> event = findEvent(eventId);
        if (event.isEmpty()) return Texts.getBean().render(Msg.of("setup.choice.invalid"), Lang.of(game), game);
        Map<String, String> picks = picks(game);
        boolean changed = picks.containsKey(player.getUserID());
        picks.put(player.getUserID(), eventId);
        savePicks(game, picks);
        if (!changed) announcePick(game, player, picks);
        if (everyonePicked(game, picks)) draw(game, picks);
        return Texts.getBean()
                .render(
                        Msg.of("setup.choice.picked").with("name", event.get().displayName(Lang.of(player))),
                        Lang.of(player),
                        game);
    }

    private static boolean everyonePicked(Game game, Map<String, String> picks) {
        return pickers(game).stream().allMatch(player -> picks.containsKey(player.getUserID()));
    }

    private static void announcePick(Game game, Player player, Map<String, String> picks) {
        long waiting = pickers(game).stream()
                .filter(picker -> !picks.containsKey(picker.getUserID()))
                .count();
        if (waiting == 0) return;
        String who = game.isFowMode()
                ? Texts.getBean().render(Msg.of("setup.choice.anonymous"), Lang.of(game), game)
                : player.getRepresentationNoPing();
        MessageHelper.sendMessageToChannel(
                game.getActionsChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("setup.choice.wait").with("player", who).with("count", waiting),
                                Lang.of(game),
                                game));
    }

    static List<String> drawEvents(List<String> tickets) {
        List<String> remaining = new ArrayList<>(tickets);
        Collections.shuffle(remaining, RandomHelper.current());
        List<String> drawn = new ArrayList<>();
        while (drawn.size() < EVENTS_DRAWN && !remaining.isEmpty()) {
            String event = remaining.getFirst();
            drawn.add(event);
            remaining.removeIf(event::equals);
        }
        return drawn;
    }

    private static void draw(Game game, Map<String, String> picks) {
        List<String> drawn = drawEvents(new ArrayList<>(picks.values()));
        drawn.forEach(id -> findEvent(id).ifPresent(event -> event.enable().accept(game)));
        game.setStoredValue(DRAWN_KEY, String.join(",", drawn));
        MessageHelper.sendMessageToChannel(game.getActionsChannel(), revealMessage(game, drawn));
    }

    private static String revealMessage(Game game, List<String> drawn) {
        StringBuilder message =
                new StringBuilder(Texts.getBean().render(Msg.of("setup.choice.reveal"), Lang.of(game), game));
        SupportedLanguage language = Lang.of(game);
        drawn.forEach(id -> findEvent(id)
                .ifPresent(event -> message.append(
                                cardText(event, CardEmojis.Event + "**__" + event.displayName(language) + "__**"))
                        .append("\n")));
        if (pickers(game).stream().anyMatch(PlayersChoiceEventService::hasFaction)) {
            message.append(Texts.getBean().render(Msg.of("setup.choice.manual"), Lang.of(game), game));
        }
        return message.toString();
    }

    static boolean hasFaction(Player player) {
        String faction = player.getFaction();
        return StringUtils.isNotBlank(faction) && !"null".equals(faction);
    }
}
