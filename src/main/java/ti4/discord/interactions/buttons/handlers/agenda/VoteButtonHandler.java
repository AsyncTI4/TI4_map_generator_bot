package ti4.discord.interactions.buttons.handlers.agenda;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.AgendaHelper;
import ti4.helpers.AgendaRiderHelper;
import ti4.helpers.AgendaSummaryHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.emoji.PlanetEmojis;
import ti4.service.emoji.TI4Emoji;
import ti4.service.fow.PlanetTargetService;
import ti4.service.fow.PlanetTargetService.PlanetTargetSpec;

@UtilityClass
class VoteButtonHandler {

    private static final int PLANET_EXHAUST_MESSAGE_LOOKBACK = 20;

    @ButtonHandler("erasePreVote")
    static void erasePreVote(GenericInteractionCreateEvent event, Player player, Game game) {
        game.setStoredValue("preVoting" + player.getFaction(), "");
        player.resetSpentThings();
        if (event instanceof ButtonInteractionEvent bEvent) {
            bEvent.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        }
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.preVote(Lang.of(player)));
        buttons.add(Buttons.preAbstain(Lang.of(player)));
        buttons.add(Buttons.dontDoAnything(Lang.of(player)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(), Msg.of("agenda.vote.preVoteErased"), Lang.of(player), game, buttons);
    }

    @ButtonHandler("preVote")
    static void preVote(ButtonInteractionEvent event, Player player, Game game) {
        game.setStoredValue("preVoting" + player.getFaction(), "0");
        firstStepOfVoting(game, event, player);
    }

    @ButtonHandler("resetMyVote")
    static void resetMyVote(ButtonInteractionEvent event, Player player, Game game) {
        AgendaHelper.undoThingsSpentOnThisVote(game, player);
        deleteEarlierPlanetExhaustMessages(event, player);
        firstStepOfVoting(game, event, player);
    }

    private static void deleteEarlierPlanetExhaustMessages(ButtonInteractionEvent event, Player player) {
        event.getChannel()
                .getHistoryBefore(event.getMessage(), PLANET_EXHAUST_MESSAGE_LOOKBACK)
                .queue(
                        history -> history.getRetrievedHistory().stream()
                                .filter(message -> isPlanetExhaustMessageOf(message, player))
                                .forEach(message -> message.delete().queue(Consumers.nop(), BotLogger::catchRestError)),
                        BotLogger::catchRestError);
    }

    static boolean isPlanetExhaustMessageOf(Message message, Player player) {
        if (message.getAuthor().getIdLong() != message.getJDA().getSelfUser().getIdLong()) {
            return false;
        }
        List<String> buttonIds = message.getComponentTree().findAll(Button.class).stream()
                .map(Button::getCustomId)
                .filter(Objects::nonNull)
                .toList();
        boolean hasVoteButton = buttonIds.stream().anyMatch(id -> id.startsWith("exhaustForVotes_"));
        boolean onlyOwnPlanets = buttonIds.stream()
                .filter(id -> id.startsWith("exhaustForVotes_planet_"))
                .allMatch(id -> player.getPlanets().contains(id.substring("exhaustForVotes_planet_".length())));
        return hasVoteButton && onlyOwnPlanets;
    }

    @ButtonHandler("vote")
    private static void firstStepOfVoting(Game game, ButtonInteractionEvent event, Player player) {
        String pfaction2 = null;
        if (player != null) {
            pfaction2 = player.getFaction();
        }
        if (pfaction2 != null) {
            // A stale Vote button - pressed after the agenda window closed, e.g. from an old message - has no
            // agenda info to read. Same guard AgendaHelper.autoResolve uses for the same reason.
            if (game.getCurrentAgendaInfo().split("_").length < 2) {
                MessageHelper.sendMessageToChannel(
                        event.getChannel(), Msg.of("agenda.vote.windowClosed"), AgendaTexts.lang(player), game);
                ButtonHelper.deleteMessage(event);
                return;
            }
            Msg voteMessage =
                    AgendaTexts.withPlayer(Msg.of("agenda.vote.upToVote.prompt"), player, PlayerForm.REPRESENTATION);
            String agendaDetails = game.getCurrentAgendaInfo().split("_")[1];
            List<Button> outcomeActionRow;
            if (agendaDetails.contains("For") || agendaDetails.contains("for")) {
                outcomeActionRow = AgendaRiderHelper.getForAgainstOutcomeButtons(
                        game, null, "outcome", game.getCurrentAgendaInfo().split("_")[2], player);
            } else if (agendaDetails.contains("Player") || agendaDetails.contains("player")) {
                outcomeActionRow = AgendaRiderHelper.getPlayerOutcomeButtons(game, null, "outcome", null);
            } else if (agendaDetails.contains("Planet") || agendaDetails.contains("planet")) {
                if (game.isFowMode()) {
                    // Picking a player and then being shown their entire planet list is the leak. Offer the
                    // planets this voter already knows about, plus anything already voted for (those are
                    // public in the vote summary and must stay selectable), plus Blind Target.
                    voteMessage = AgendaTexts.withPlayer(
                            Msg.of("agenda.vote.upToVote.fogPlanet"), player, PlayerForm.REPRESENTATION);
                    outcomeActionRow = fogPlanetOutcomeButtons(game, player, "outcome");
                } else {
                    voteMessage = AgendaTexts.withPlayer(
                            Msg.of("agenda.vote.upToVote.planetOwner"), player, PlayerForm.REPRESENTATION);
                    outcomeActionRow = AgendaRiderHelper.getPlayerOutcomeButtons(game, null, "planetOutcomes", null);
                }
            } else if (agendaDetails.contains("System") || agendaDetails.contains("system")) {
                outcomeActionRow = AgendaRiderHelper.getSystemOutcomeButtons(
                        game, null, "outcome", agendaDetails.toLowerCase().contains("fracture"));
            } else if (agendaDetails.contains("Relic") || agendaDetails.contains("relic")) {
                outcomeActionRow = AgendaRiderHelper.getRelicOutcomeButtons(game, null, "outcome", player);
                if (outcomeActionRow.isEmpty() && game.isFowMode()) {
                    outcomeActionRow.add(Buttons.red(
                            player.factionButtonChecker() + "resolveAgendaVote_0",
                            AgendaHelper.chooseToAbstainButton(player.getFlexibleDisplayName(), false, true),
                            Lang.of(player)));
                }
            } else if (agendaDetails.contains("Leader Type") || agendaDetails.contains("leader type")) {
                outcomeActionRow = AgendaRiderHelper.getLeaderTypeOutcomeButtons(null, "outcome");
            } else if (agendaDetails.contains("Secret") || agendaDetails.contains("secret")) {
                outcomeActionRow = AgendaRiderHelper.getSecretOutcomeButtons(game, null, "outcome");
            } else if (agendaDetails.contains("Strategy") || agendaDetails.contains("strategy")) {
                outcomeActionRow = AgendaRiderHelper.getStrategyOutcomeButtons(game, null, "outcome");
            } else if (agendaDetails.contains("unit upgrade")) {
                outcomeActionRow = AgendaRiderHelper.getUnitUpgradeOutcomeButtons(game, null, "outcome");
            } else if (agendaDetails.contains("Unit Type") || agendaDetails.contains("unit type")) {
                outcomeActionRow = AgendaRiderHelper.getUnitTypeOutcomeButtons(null, "outcome");
            } else if (agendaDetails.contains("Unit") || agendaDetails.contains("unit")) {
                outcomeActionRow = AgendaRiderHelper.getUnitOutcomeButtons(game, null, "outcome");
            } else {
                outcomeActionRow = AgendaRiderHelper.getLawOutcomeButtons(game, null, "outcome");
            }
            if (!game.getStoredValue("agendaChecksNBalancesAgainst").isEmpty()) {
                MessageHelper.sendEphemeralMessageToEventChannel(
                        event, Msg.of("agenda.vote.checksAndBalancesReminder"), game);
            }
            ButtonHelper.deleteMessage(event);
            String votePrompt =
                    AgendaSummaryHelper.getSummaryOfVotes(game, true) + "\n\n" + AgendaTexts.text(voteMessage, player);
            MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), votePrompt, outcomeActionRow);
        }
    }

    // Non-fog only. firstStepOfVoting is this button's one and only generator, and it only builds a
    // planetOutcomes_ button from its non-fog branch - in fog it calls fogPlanetOutcomeButtons directly and
    // skips this step entirely. Unlike tiedPlanets_ below, nothing else in the codebase builds this id, and
    // fog mode is fixed at game creation (no live toggle exists), so there is no real path that reaches this
    // method with fog on.
    @ButtonHandler("planetOutcomes_")
    static void planetOutcomes(ButtonInteractionEvent event, String buttonID, Game game) {
        String factionOrColor = buttonID.substring(buttonID.indexOf('_') + 1);
        Player planetOwner = game.getPlayerFromColorOrFaction(factionOrColor);
        if (planetOwner == null) {
            AgendaTexts.toChannel(event.getMessageChannel(), game, Msg.of("agenda.vote.playerNotFound"));
            return;
        }
        Msg voteMessage = AgendaTexts.withRaw(Msg.of("agenda.vote.planetOwnerChosen"), "owner", factionOrColor);
        List<Button> outcomeActionRow = getPlanetOutcomeButtons(planetOwner, game, "outcome", null);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getChannel(), voteMessage, Lang.of(game), game, outcomeActionRow);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("tiedPlanets_")
    static void tiedPlanets(ButtonInteractionEvent event, String buttonID, Game game, Player player) {
        buttonID = buttonID.replace("tiedPlanets_", "");
        buttonID = buttonID.replace("resolveAgendaVote_outcomeTie*_", "");
        buttonID = buttonID.replace("agendaResolution_", "");
        String factionOrColor = buttonID;
        Player planetOwner = game.getPlayerFromColorOrFaction(factionOrColor);
        Msg voteMessage = AgendaTexts.withRaw(Msg.of("agenda.vote.tiedPlanetOwnerChosen"), "owner", factionOrColor);

        List<Button> outcomeActionRow;
        if (game.isFowMode()) {
            // Reached when nobody voted, and from manual resolution. "Any planet" is rules-correct here, but
            // it must still be any planet the chooser could know about rather than everyone's holdings.
            // This id carries no FFCC_ gate, so anyone can press it - including someone who is not a seated
            // player, whose fog knowledge does not exist.
            if (player == null) {
                AgendaTexts.toChannel(event.getMessageChannel(), game, Msg.of("agenda.vote.playerNotFound"));
                return;
            }
            voteMessage = Msg.of("agenda.vote.speakerDecides");
            outcomeActionRow = fogPlanetOutcomeButtons(game, player, "resolveAgendaVote_outcomeTie*");
        } else if (planetOwner == null) {
            AgendaTexts.toChannel(event.getMessageChannel(), game, Msg.of("agenda.vote.playerNotFound"));
            return;
        } else {
            outcomeActionRow = getPlanetOutcomeButtons(planetOwner, game, "resolveAgendaVote_outcomeTie*", null);
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getChannel(), voteMessage, AgendaTexts.lang(game, player), game, outcomeActionRow);
        ButtonHelper.deleteMessage(event);
    }

    /** Static portion of the page-nav prefix; the real outcome prefix is appended per spec. */
    private static final String VOTE_PLANET_PAGE_PREFIX = "votePlanetPage_";

    /**
     * The fog-safe candidate list for an Elect Planet outcome.
     *
     * <p>Two sources: planets the voter could know exist, and planets already named in this agenda's votes.
     * The second set matters for correctness rather than secrecy - the vote summary shows later voters which
     * outcomes have been picked, so those must remain selectable even if the voter has never seen the planet.
     *
     * <p>Safe to relabel: an outcome is keyed by the raw planet id, and the summary renders it through
     * {@code getAgendaOutcomeName}, so nothing downstream depends on this button's text.
     *
     * <p>{@code prefix} ("outcome", "resolveAgendaVote_outcomeTie*") is also matched by
     * {@code AgendaHelper.outcome}, a generic vote-casting handler with no idea what a
     * {@code PlanetTargetSpec} is - so unlike every other card, this spec needs its own dedicated
     * {@code pageNavPrefix} to keep {@link PlanetTargetService#targetButtons}'s pagination from routing a nav
     * press there instead of to {@link #votePlanetPage} below. Known planets are not naturally bounded -
     * stat-visibility alone can add a whole ally's holdings on top of everything scouted - so a big pod with a
     * couple of alliances routinely exceeds Discord's 25-buttons-per-message cap.
     */
    static List<Button> fogPlanetOutcomeButtons(Game game, Player player, String prefix) {
        PlanetTargetSpec spec = electPlanetSpec(game, prefix);
        if (spec == null) return List.of();
        return PlanetTargetService.targetButtons(game, player, spec, new ArrayList<>());
    }

    /** The spec {@link #fogPlanetOutcomeButtons} and {@link #votePlanetPage} both build from, or null if the
     * agenda window has closed. */
    static PlanetTargetSpec electPlanetSpec(Game game, String prefix) {
        // A button pressed after the agenda window closed has no agenda info to read. AgendaHelper.autoResolve
        // guards the same expression the same way. Null is an unambiguous signal to the callers below,
        // because a live fog list always carries at least the Blind Target button.
        String[] agendaInfo = game.getCurrentAgendaInfo() == null
                ? new String[0]
                : game.getCurrentAgendaInfo().split("_");
        if (agendaInfo.length < 2) return null;
        String agendaDetails = agendaInfo[1].toLowerCase();
        boolean nonHome = agendaDetails.contains("non-home");
        boolean nonLegendary = agendaDetails.contains("non-legendary");
        return PlanetTargetSpec.of(prefix)
                .where(planet -> {
                    if (planet.isSpaceStation(game)) return false;
                    if (nonLegendary && planet.isLegendary()) return false;
                    if (!nonHome) return true;
                    Tile tile = game.getTileFromPlanet(planet.getName());
                    if (tile != null && tile.isHomeSystem(game)) return false;
                    return !"mrte".equalsIgnoreCase(planet.getName()) && !"mr".equalsIgnoreCase(planet.getName());
                })
                .withAlwaysInclude(new HashSet<>(game.getCurrentAgendaVotes().keySet()))
                .withPageNavPrefix(VOTE_PLANET_PAGE_PREFIX + prefix + "|");
    }

    /** Page 2 and beyond of {@link #fogPlanetOutcomeButtons}. Read-only: paging casts no vote. */
    @ButtonHandler(value = VOTE_PLANET_PAGE_PREFIX, save = false)
    static void votePlanetPage(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (player == null) {
            AgendaTexts.toChannel(event.getMessageChannel(), game, Msg.of("agenda.vote.playerNotFound"));
            return;
        }
        String remainder = buttonID.substring(VOTE_PLANET_PAGE_PREFIX.length());
        if (!remainder.contains("|page")) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        String realPrefix = StringUtils.substringBeforeLast(remainder, "|page");
        PlanetTargetSpec spec = electPlanetSpec(game, realPrefix);
        if (spec == null || !PlanetTargetService.handlePlanetPage(event, game, player, buttonID, spec)) {
            ButtonHelper.deleteMessage(event);
        }
    }

    static List<Button> getPlanetOutcomeButtons(Player planetOwner, Game game, String prefix, String rider) {
        List<Button> planetOutcomeButtons = new ArrayList<>();
        List<String> planets = new ArrayList<>(planetOwner.getPlanets());
        for (String planet : planets) {
            Planet p = ButtonHelper.getUnitHolderFromPlanetName(planet, game);
            if (p != null && p.isSpaceStation(game)) continue;
            String agendaDetails = game.getCurrentAgendaInfo().split("_")[1].toLowerCase();
            if (agendaDetails.contains("non-home")) {
                if (game.getTileFromPlanet(planet) != null
                        && game.getTileFromPlanet(planet).isHomeSystem(game)) {
                    continue;
                }
                if ("mrte".equalsIgnoreCase(planet) || "mr".equalsIgnoreCase(planet)) {
                    continue;
                }
            }
            if (agendaDetails.contains("non-legendary") && p != null && p.isLegendary()) continue;
            Button button;
            TI4Emoji planetEmoji = PlanetEmojis.getPlanetEmoji(planet);
            if (rider == null) {
                button = Buttons.blue(prefix + "_" + planet, Helper.getPlanetRepresentation(planet, game), planetEmoji);
            } else {
                button = Buttons.blue(
                        prefix + "rider_planet;" + planet + "_" + rider,
                        Helper.getPlanetRepresentation(planet, game),
                        planetEmoji);
            }
            planetOutcomeButtons.add(button);
        }
        return planetOutcomeButtons;
    }
}
