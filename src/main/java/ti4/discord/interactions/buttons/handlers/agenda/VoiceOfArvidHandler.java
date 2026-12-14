package ti4.discord.interactions.buttons.handlers.agenda;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.AgendaHelper;
import ti4.helpers.AgendaRiderHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.FoWHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.AgendaModel;
import ti4.model.Mapper;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.fow.GMService;
import ti4.service.info.RelicInfoService;
import ti4.service.megagame.MegagameGmAccess;
import ti4.service.megagame.MegagameGroupService;

@UtilityClass
public class VoiceOfArvidHandler {

    public static final String RELIC_ID = "megagame_voiceofarvid";
    private static final String RELIC_NAME = "_The Voice of Arvid (megagame)_";
    private static final String STATE_KEY = "voiceOfArvid";
    private static final int AGENDAS_TO_LOOK_AT = 5;

    private static final String PREPARE = "voiceOfArvidPlay";
    private static final String CANCEL = "voiceOfArvidCancel";
    private static final String CHOOSE = "voiceOfArvidChoose_";
    private static final String PLANET_OWNER = "voiceOfArvidOwner_";
    private static final String OUTCOME = "voiceOfArvidOutcome";
    private static final String RESOLVE = "voiceOfArvidResolve_";

    private static final Set<String> MANUAL_AGENDA_IDS = Set.of("miscount", "absol_miscount");
    private static final Set<String> PREPARE_PHASES = Set.of("action", "statusScoring", "statusHomework");

    public static Button playButton(Game game) {
        return Buttons.green(PREPARE, Msg.of("agenda.arvid.prepare.button"), Lang.of(game), ExploreEmojis.Relic);
    }

    public static boolean holdsFirstFlip(Game game, ButtonInteractionEvent event) {
        ArvidPlay play = ArvidPlay.current(game);
        String phase = StringUtils.defaultString(game.getPhaseOfGame());
        boolean agendaPhaseFlip = "statusHomework".equalsIgnoreCase(phase) || phase.startsWith("agenda");
        if (play == null
                || !agendaPhaseFlip
                || !game.getStoredValue("executiveOrder").isEmpty()) {
            return false;
        }
        if (!isAgendaStart(game)) {
            game.removeStoredValue(STATE_KEY);
            return false;
        }
        if (play.isRevealed()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("agenda.arvid.wait").with("relic", RELIC_NAME), Lang.of(game), game));
            return true;
        }
        return reveal(game, play);
    }

    @ButtonHandler(PREPARE)
    public static void prepare(ButtonInteractionEvent event, Game game, Player player) {
        String refusal = prepareRefusal(game, player);
        if (refusal != null) {
            MessageHelper.sendMessageToEventChannel(event, refusal);
            return;
        }
        new ArvidPlay(game.getRound(), player.getFaction(), List.of(), "").write(game);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                Texts.getBean()
                        .render(
                                Msg.of("agenda.arvid.prepared")
                                        .with("player", player.getRepresentationUnfogged())
                                        .with("relic", RELIC_NAME),
                                Lang.of(game),
                                game),
                List.of(Buttons.red(CANCEL, Msg.of("agenda.arvid.cancel.button"), Lang.of(game))));
        ButtonHelper.deleteTheOneButton(event);
    }

    @ButtonHandler(CANCEL)
    public static void cancel(ButtonInteractionEvent event, Game game, Player player) {
        ArvidPlay play = ArvidPlay.current(game);
        if (play == null || !play.isOwnedBy(player) || play.isRevealed()) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(Msg.of("agenda.arvid.locked").with("relic", RELIC_NAME), Lang.of(game), game));
            ButtonHelper.deleteMessage(event);
            return;
        }
        game.removeStoredValue(STATE_KEY);
        MessageHelper.sendMessageToEventChannel(
                event,
                Texts.getBean()
                        .render(Msg.of("agenda.arvid.cancelled").with("relic", RELIC_NAME), Lang.of(game), game));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(CHOOSE)
    public static void choose(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (refuseOutsideAgendaStart(event, game)) return;
        ArvidPlay play = ArvidPlay.current(game);
        String chosen = buttonID.substring(CHOOSE.length());
        if (play == null || !play.isRevealed() || play.hasChosen()) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(Msg.of("agenda.arvid.changed").with("relic", RELIC_NAME), Lang.of(game), game));
            ButtonHelper.deleteMessage(event);
            return;
        }
        if (!play.isOwnedBy(player)) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(Msg.of("agenda.arvid.owner").with("relic", RELIC_NAME), Lang.of(game), game));
            return;
        }
        if (!play.agendaIds().contains(chosen) || !hasValidTarget(game, chosen)) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(Msg.of("agenda.arvid.invalid").with("relic", RELIC_NAME), Lang.of(game), game));
            return;
        }
        play.agendaIds().forEach(game::discardSpecificAgenda);
        announceDiscards(game, player, play.agendaIds(), chosen);
        ButtonHelper.deleteMessage(event);

        game.setCurrentAgendaInfo(AgendaHelper.agendaInfoFor(game, chosen));
        game.resetCurrentAgendaVotes();
        List<Button> outcomeButtons = outcomeButtons(game, player);
        if (needsManualResolution(chosen) || outcomeButtons.isEmpty()) {
            handOverToGm(game, player, chosen);
            return;
        }
        play.withChosen(chosen).write(game);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                Texts.getBean()
                        .render(
                                Msg.of("agenda.arvid.vote")
                                        .with("player", player.getRepresentationUnfogged())
                                        .with("agenda", agendaName(chosen)),
                                Lang.of(game),
                                game),
                outcomeButtons);
    }

    @ButtonHandler(PLANET_OWNER)
    public static void choosePlanetOwner(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (refuseOutsideAgendaStart(event, game)) return;
        Player owner = game.getPlayerFromColorOrFaction(buttonID.substring(PLANET_OWNER.length()));
        if (!isOpenFor(game, player) || owner == null) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(Msg.of("agenda.arvid.expired").with("relic", RELIC_NAME), Lang.of(game), game));
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("agenda.arvid.planet").with("owner", owner.getFactionEmojiOrColor()),
                                Lang.of(game),
                                game),
                VoteButtonHandler.getPlanetOutcomeButtons(owner, game, OUTCOME, null));
    }

    @ButtonHandler(OUTCOME + "_")
    public static void chooseOutcome(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (refuseOutsideAgendaStart(event, game)) return;
        ArvidPlay play = ArvidPlay.current(game);
        if (play == null || !play.isOwnedBy(player) || !play.hasChosen()) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(Msg.of("agenda.arvid.expired").with("relic", RELIC_NAME), Lang.of(game), game));
            return;
        }
        String winner = buttonID.substring(OUTCOME.length() + 1);
        String outcomeName = AgendaHelper.getAgendaOutcomeName(game, winner, true);
        AgendaModel agenda = Mapper.getAgenda(play.chosen());
        MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                game.getMainGameChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("agenda.arvid.result")
                                        .with("player", actor(game, player))
                                        .with("agenda", agenda.getName())
                                        .with("relic", RELIC_NAME)
                                        .with("outcome", outcomeName),
                                Lang.of(game),
                                game),
                List.of(agenda.getRepresentationEmbed(Lang.of(game))),
                List.of(Buttons.green(
                        player.factionButtonChecker() + RESOLVE + winner,
                        Msg.of("agenda.arvid.resolve.button").with("outcome", outcomeName),
                        Lang.of(game))));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(RESOLVE)
    public static void resolve(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (refuseOutsideAgendaStart(event, game)) return;
        ArvidPlay play = ArvidPlay.current(game);
        if (play == null || !play.isOwnedBy(player) || !play.hasChosen()) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean().render(Msg.of("agenda.arvid.used").with("relic", RELIC_NAME), Lang.of(game), game));
            ButtonHelper.deleteMessage(event);
            return;
        }
        String winner = buttonID.substring(RESOLVE.length());
        game.setCurrentAgendaInfo(AgendaHelper.agendaInfoFor(game, play.chosen()));
        game.resetCurrentAgendaVotes();
        game.setCurrentAgendaVote(winner, (game.isFowMode() ? player.getColor() : player.getFaction()) + "_1");
        game.removeStoredValue(STATE_KEY);
        purge(player);
        AgendaResolveButtonHandler.resolveAgenda(game, "agendaResolution_" + winner, event);
        game.resetCurrentAgendaVotes();
    }

    private static boolean reveal(Game game, ArvidPlay play) {
        Player player = game.getPlayerFromColorOrFaction(play.faction());
        boolean anyValid = game.getAgendas().stream().anyMatch(id -> hasValidTarget(game, id));
        if (player == null || !player.hasRelic(RELIC_ID) || !anyValid) {
            game.removeStoredValue(STATE_KEY);
            return false;
        }
        List<String> agendaIds = agendasToLookAt(game);
        new ArvidPlay(play.round(), play.faction(), agendaIds, "").write(game);
        MessageHelper.sendMessageToChannel(
                game.getMainGameChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("agenda.arvid.private")
                                        .with("player", actor(game, player))
                                        .with("relic", RELIC_NAME)
                                        .with("count", agendaIds.size()),
                                Lang.of(game),
                                game));
        String extraDrawn = agendaIds.size() > AGENDAS_TO_LOOK_AT
                ? " "
                        + Texts.getBean()
                                .render(
                                        Msg.of("agenda.arvid.more").with("count", AGENDAS_TO_LOOK_AT),
                                        Lang.of(game),
                                        game)
                : "";
        MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                player.getCardsInfoThread(),
                Texts.getBean()
                        .render(
                                Msg.of("agenda.arvid.top")
                                        .with("player", player.getRepresentationUnfogged())
                                        .with("count", agendaIds.size())
                                        .with("extra", extraDrawn),
                                Lang.of(game),
                                game),
                agendaIds.stream()
                        .map(id -> Mapper.getAgenda(id).getRepresentationEmbed(Lang.of(game)))
                        .toList(),
                agendaIds.stream().map(id -> chooseButton(game, id)).toList());
        return true;
    }

    private static String prepareRefusal(Game game, Player player) {
        if (!player.hasRelic(RELIC_ID))
            return Texts.getBean()
                    .render(Msg.of("agenda.arvid.missing").with("relic", RELIC_NAME), Lang.of(game), game);
        if (!PREPARE_PHASES.contains(StringUtils.defaultString(game.getPhaseOfGame()))
                || !game.getStoredValue("executiveOrder").isEmpty()) {
            return Texts.getBean().render(Msg.of("agenda.arvid.phase").with("relic", RELIC_NAME), Lang.of(game), game);
        }
        if (ArvidPlay.current(game) != null)
            return Texts.getBean()
                    .render(Msg.of("agenda.arvid.already").with("relic", RELIC_NAME), Lang.of(game), game);
        return null;
    }

    private static boolean isAgendaStart(Game game) {
        String agendaCount = game.getStoredValue("agendaCount");
        return !"action".equalsIgnoreCase(game.getPhaseOfGame())
                && game.getStoredValue("executiveOrder").isEmpty()
                && (agendaCount.isEmpty() || "0".equals(agendaCount));
    }

    private static boolean refuseOutsideAgendaStart(ButtonInteractionEvent event, Game game) {
        if (isAgendaStart(game)) return false;
        MessageHelper.sendMessageToEventChannel(
                event,
                Texts.getBean().render(Msg.of("agenda.arvid.timing").with("relic", RELIC_NAME), Lang.of(game), game));
        return true;
    }

    private static boolean isOpenFor(Game game, Player player) {
        ArvidPlay play = ArvidPlay.current(game);
        return play != null && play.isOwnedBy(player) && play.hasChosen();
    }

    static List<String> agendasToLookAt(Game game) {
        List<String> deck = game.getAgendas();
        int count = Math.min(AGENDAS_TO_LOOK_AT, deck.size());
        while (count < deck.size() && deck.subList(0, count).stream().noneMatch(id -> hasValidTarget(game, id))) {
            count++;
        }
        return new ArrayList<>(deck.subList(0, count));
    }

    private static Button chooseButton(Game game, String agendaId) {
        if (hasValidTarget(game, agendaId)) {
            return Buttons.green(
                    CHOOSE + agendaId,
                    Msg.of("agenda.arvid.choose.button").with("agenda", agendaName(agendaId)),
                    Lang.of(game));
        }
        return Buttons.gray(
                        CHOOSE + agendaId,
                        Msg.of("agenda.arvid.invalid.button").with("agenda", agendaName(agendaId)),
                        Lang.of(game))
                .asDisabled();
    }

    private static List<Button> outcomeButtons(Game game, Player player) {
        String target = game.getCurrentAgendaInfo().split("_")[1];
        String lower = target.toLowerCase();
        if (target.contains("For") || lower.contains("player") || !lower.contains("planet")) {
            return AgendaRiderHelper.getAgendaButtons(null, game, OUTCOME);
        }
        if (game.isFowMode()) {
            return VoteButtonHandler.fogPlanetOutcomeButtons(game, player, OUTCOME);
        }
        return AgendaRiderHelper.getPlayerOutcomeButtons(game, null, StringUtils.removeEnd(PLANET_OWNER, "_"), null);
    }

    static boolean hasValidTarget(Game game, String agendaId) {
        AgendaModel agenda = Mapper.getAgenda(agendaId);
        if (agenda == null) return false;
        String target = StringUtils.defaultString(agenda.getTarget());
        return !AgendaHelper.isElectLawWithoutLaws(game, agendaId, target)
                && !AgendaHelper.isElectSecretWithoutScoredSecrets(game, target)
                && !"emergency session".equalsIgnoreCase(agenda.getName());
    }

    static boolean needsManualResolution(String agendaId) {
        return MANUAL_AGENDA_IDS.contains(agendaId.toLowerCase())
                || "covert legislation"
                        .equalsIgnoreCase(Mapper.getAgenda(agendaId).getName());
    }

    private static String actor(Game game, Player player) {
        return FoWHelper.actorOrAnon(
                game, player, Texts.getBean().render(Msg.of("agenda.arvid.anonymous"), Lang.of(game), game));
    }

    private static void announceDiscards(Game game, Player player, List<String> agendaIds, String chosen) {
        List<String> discarded = agendaIds.stream()
                .filter(id -> !id.equals(chosen))
                .map(id -> "_" + agendaName(id) + "_")
                .toList();
        String names = discarded.isEmpty()
                ? Texts.getBean().render(Msg.of("agenda.arvid.nothing"), Lang.of(game), game)
                : String.join(", ", discarded);
        MessageHelper.sendMessageToChannel(
                game.getMainGameChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("agenda.arvid.discard")
                                        .with("player", actor(game, player))
                                        .with("relic", RELIC_NAME)
                                        .with("names", names),
                                Lang.of(game),
                                game));
    }

    private static void handOverToGm(Game game, Player player, String agendaId) {
        game.removeStoredValue(STATE_KEY);
        purge(player);
        AgendaModel agenda = Mapper.getAgenda(agendaId);
        MessageHelper.sendMessageToChannelWithEmbed(
                game.getMainGameChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("agenda.arvid.manual")
                                        .with("gm", gmPing(game))
                                        .with("player", actor(game, player))
                                        .with("agenda", agenda.getName())
                                        .with("relic", RELIC_NAME),
                                Lang.of(game),
                                game),
                agenda.getRepresentationEmbed(Lang.of(game)));
    }

    private static String gmPing(Game game) {
        if (game.isFowMode()) return GMService.gmPing(game);
        if (MegagameGroupService.hasTag(game)) return MegagameGmAccess.gmMention(game.getGuild());
        return game.getPing();
    }

    private static void purge(Player player) {
        player.removeRelic(RELIC_ID);
        player.removeExhaustedRelic(RELIC_ID);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("agenda.arvid.purge")
                                        .with("player", player.getRepresentation())
                                        .with("relic", RELIC_NAME),
                                Lang.of(player.getGame()),
                                player.getGame()));
        RelicInfoService.sendRelicInfo(player);
    }

    private static String agendaName(String agendaId) {
        AgendaModel agenda = Mapper.getAgenda(agendaId);
        return agenda == null ? agendaId : agenda.getName();
    }

    private record ArvidPlay(int round, String faction, List<String> agendaIds, String chosen) {

        static ArvidPlay current(Game game) {
            ArvidPlay play = read(game);
            if (play == null) return null;
            boolean deckChanged =
                    play.isRevealed() && !play.hasChosen() && !game.getAgendas().containsAll(play.agendaIds());
            if (play.round() == game.getRound() && !deckChanged) return play;
            game.removeStoredValue(STATE_KEY);
            return null;
        }

        private static ArvidPlay read(Game game) {
            String[] parts = game.getStoredValue(STATE_KEY).split("\\|", -1);
            if (parts.length != 4 || !StringUtils.isNumeric(parts[0])) return null;
            List<String> ids = parts[2].isEmpty() ? List.of() : Arrays.asList(parts[2].split(";"));
            return new ArvidPlay(Integer.parseInt(parts[0]), parts[1], ids, parts[3]);
        }

        void write(Game game) {
            game.setStoredValue(STATE_KEY, round + "|" + faction + "|" + String.join(";", agendaIds) + "|" + chosen);
        }

        ArvidPlay withChosen(String agendaId) {
            return new ArvidPlay(round, faction, agendaIds, agendaId);
        }

        boolean isOwnedBy(Player player) {
            return player != null && faction.equals(player.getFaction());
        }

        boolean isRevealed() {
            return !agendaIds.isEmpty();
        }

        boolean hasChosen() {
            return !chosen.isEmpty();
        }
    }
}
