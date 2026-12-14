package ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.veylor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.AgendaHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.NewStuffHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.AgendaModel;
import ti4.model.Mapper;
import ti4.service.emoji.FactionEmojis;
import ti4.service.leader.UnlockLeaderService;

@UtilityClass
public class VeylorLeadersHandler {
    private static final String UNLOCK = "unlockVeylorCommander";
    private static final String EXHAUST_PLANET = "exhaustVeylorPlanet_";
    private static final String DONE = "doneVeylorCommander";
    private static final String GAIN_HERO_CC = "gainVeylorHeroCC_";
    private static final String CHOOSE_COMMANDER_SYSTEM = "veylorCommanderSelectSystem_";
    private static final String SELECT_HERO_AGENDA = "selectVeylorHeroAgenda_";
    private static final String HERO_NAME = "Speaker Gilbrand, the Veylor hero";

    // Commander
    public static Button offerVeylorCommanderUnlock(Player player) {
        if (player == null || !player.hasLeader("veylorcommander") || player.hasLeaderUnlocked("veylorcommander")) {
            return null;
        }

        return Buttons.green(player.factionButtonChecker() + UNLOCK, "Unlock Commander", FactionEmojis.veylor);
    }

    @ButtonHandler(UNLOCK)
    public static void startVeylorCommanderUnlock(ButtonInteractionEvent event, Player player, Game game) {
        if (event == null
                || player == null
                || game == null
                || !player.hasLeader("veylorcommander")
                || player.hasLeaderUnlocked("veylorcommander")) {
            return;
        }

        List<Button> buttons = getExhaustPlanetButtons(player, game);
        buttons.add(Buttons.red(player.factionButtonChecker() + DONE, "Done Exhausting Planets"));
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentationUnfogged()
                        + ", please exhaust any planets you choose, then select Done Exhausting Planets.\n-# You must exhaust all but 3 planets to unlock Cyrala Vey, the Veylor commander.",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(EXHAUST_PLANET)
    public static void exhaustPlanet(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (event == null || game == null || player == null || !player.hasLeader("veylorcommander")) {
            return;
        }

        String planet = buttonID.substring(EXHAUST_PLANET.length());
        if (!player.getReadiedPlanets().contains(planet)) {
            ButtonHelper.deleteTheOneButton(event);
            return;
        }

        player.exhaustPlanet(planet);
        ButtonHelper.deleteTheOneButton(event);
    }

    @ButtonHandler(DONE)
    public static void finishVeylorCommanderUnlock(ButtonInteractionEvent event, Game game, Player player) {
        if (event == null
                || game == null
                || player == null
                || !player.hasLeader("veylorcommander")
                || player.hasLeaderUnlocked("veylorcommander")) {
            return;
        }

        if (player.getReadiedPlanets().size() > 3) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentationUnfogged()
                            + " must exhaust all but 3 controlled planets to unlock Cyrala Vey.");
            return;
        }

        UnlockLeaderService.unlockLeader("veylorcommander", game, player);
        ButtonHelper.deleteMessage(event);
    }

    private static List<Button> getExhaustPlanetButtons(Player player, Game game) {
        List<String> planets = new ArrayList<>(player.getReadiedPlanets());
        planets.sort(String::compareTo);

        List<Button> buttons = new ArrayList<>();
        for (String planet : planets) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + EXHAUST_PLANET + planet,
                    Helper.getPlanetRepresentation(planet, game)));
        }
        return buttons;
    }

    // Hero
    public static boolean isVeylorAgendaPhase(Game game) {
        return game != null
                && game.getStoredValue("executiveOrder").isEmpty()
                && !"action".equals(game.getPhaseOfGame());
    }

    public static boolean hasHeroAdditionalAgenda(Game game, int aCount) {
        return isVeylorAgendaPhase(game)
                && aCount == 3
                && game.getRealPlayers().stream().anyMatch(player -> player.hasLeaderUnlocked("veylorhero"));
    }

    public static void startVeylorHero(Game game, Player player) {
        List<Button> buttons = getHeroAgendaButtons(game, player);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing() + " has no discarded agendas to select for " + HERO_NAME + ".");
            return;
        }

        String prefix = player.factionButtonChecker() + SELECT_HERO_AGENDA;
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + ", please choose a discarded agenda to vote on with " + HERO_NAME
                        + ".",
                NewStuffHelper.buttonPagination(buttons, prefix, 0));
    }

    @ButtonHandler(SELECT_HERO_AGENDA)
    public static void selectVeylorHeroAgenda(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (!"action".equalsIgnoreCase(game.getPhaseOfGame())
                || !game.getStoredValue("executiveOrder").isEmpty()) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        String prefix = player.factionButtonChecker() + SELECT_HERO_AGENDA;
        List<Button> buttons = getHeroAgendaButtons(game, player);
        if (NewStuffHelper.checkAndHandlePaginationChange(
                event,
                event.getMessageChannel(),
                buttons,
                player.getRepresentationNoPing() + ", please choose a discarded agenda to vote on with " + HERO_NAME
                        + ".",
                prefix,
                buttonID)) {
            return;
        }

        Integer uniqueId;
        try {
            uniqueId = Integer.valueOf(buttonID.substring(SELECT_HERO_AGENDA.length()));
        } catch (NumberFormatException exception) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        String agendaId = game.getDiscardAgendas().entrySet().stream()
                .filter(entry -> uniqueId.equals(entry.getValue()))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(null);
        if (agendaId == null || !game.putAgendaBackIntoDeckOnTop(uniqueId)) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        game.setStoredValue("executiveOrder", player.getFaction());
        game.setStoredValue("oldSpeakerExecutiveOrder", game.getSpeakerUserID());
        game.setPhaseOfGame("agenda");
        game.setSpeaker(player);

        AgendaModel agenda = Mapper.getAgenda(agendaId);
        String selectedAgenda = "_" + (agenda == null ? agendaId : agenda.getName()) + "_";
        String message = game.isFowMode()
                ? game.getPing() + " " + selectedAgenda + " was selected with " + HERO_NAME + " for an immediate vote."
                : game.getPing() + " " + player.getRepresentationNoPing() + " selected " + selectedAgenda + " with "
                        + HERO_NAME + " and is temporarily the speaker for this vote.";
        MessageHelper.sendMessageToChannel(game.getMainGameChannel(), message);
        AgendaHelper.revealAgenda(event, false, game, game.getMainGameChannel());
        ButtonHelper.deleteMessage(event);
    }

    private static List<Button> getHeroAgendaButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : game.getDiscardAgendas().entrySet()) {
            AgendaModel agenda = Mapper.getAgenda(entry.getKey());
            if (agenda != null) {
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + SELECT_HERO_AGENDA + entry.getValue(), agenda.getName()));
            }
        }
        return buttons;
    }

    public static void resolveVeylorHeroLosingVote(Game game, String winner) {
        for (Player player : AgendaHelper.getLosingVoters(winner, game)) {
            if (!player.hasLeaderUnlocked("veylorhero")) {
                continue;
            }

            List<Button> buttons = List.of(
                    Buttons.green(player.factionButtonChecker() + GAIN_HERO_CC + "tactic", "Gain 1 Tactic Token"),
                    Buttons.green(player.factionButtonChecker() + GAIN_HERO_CC + "fleet", "Gain 1 Fleet Token"),
                    Buttons.green(player.factionButtonChecker() + GAIN_HERO_CC + "strategy", "Gain 1 Strategy Token"));

            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentationUnfogged()
                            + ", an agenda outcome you voted for was not resolved. Please choose where to gain 1 command token from Adoration of the Masses, the Veylor hero.",
                    buttons);
        }
    }

    @ButtonHandler(GAIN_HERO_CC)
    public static void gainVeylorHeroCommandToken(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (!player.hasLeaderUnlocked("veylorhero")) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        String pool = switch (buttonID.substring(GAIN_HERO_CC.length())) {
            case "tactic" -> {
                player.setTacticalCC(player.getTacticalCC() + 1);
                yield "tactic";
            }
            case "fleet" -> {
                player.setFleetCC(player.getFleetCC() + 1);
                yield "fleet";
            }
            case "strategy" -> {
                player.setStrategicCC(player.getStrategicCC() + 1);
                yield "strategy";
            }
            default -> {
                ButtonHelper.deleteMessage(event);
                yield null;
            }
        };

        if (pool == null) {
            return;
        }

        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentationUnfogged() + " gained 1 " + pool
                        + " token from Adoration of the Masses, the Veylor hero.");

        ButtonHelper.deleteMessage(event);
    }

    // Commander
    public static void resolveVeylorCommanderLosingVote(GenericInteractionCreateEvent event, Game game, String winner) {
        if (event == null || game == null) {
            return;
        }

        for (Player player : AgendaHelper.getLosingVoters(winner, game)) {
            if (!game.playerHasLeaderUnlockedOrAlliance(player, "veylorcommander")) {
                continue;
            }

            int votesCast = getVotesCast(player, game);
            if (votesCast < 1) {
                continue;
            }
            if (player.getUnitModels().stream().noneMatch(unit -> unit.getCost() <= votesCast)) {
                continue;
            }

            List<Button> systemsWithShips = getVeylorCommanderSystemButtons(player, game, votesCast);

            if (systemsWithShips.isEmpty()) {
                continue;
            }

            List<Button> displayedButtons = systemsWithShips.size() <= 25
                    ? systemsWithShips
                    : NewStuffHelper.buttonPagination(
                            systemsWithShips,
                            player.factionButtonChecker() + CHOOSE_COMMANDER_SYSTEM + "page_" + votesCast + "_",
                            0);

            MessageHelper.sendMessageToChannelWithButtons(
                    game.isFowMode() ? player.getCorrectChannel() : event.getMessageChannel(),
                    player.getRepresentation()
                            + ", since an outcome you voted for was not resolved, you may produce 1 unit in a system that contains your ships with cost up to the number of votes you cast due to Cyrala Vey, the Veylor commander.",
                    displayedButtons);
        }
    }

    @ButtonHandler(CHOOSE_COMMANDER_SYSTEM)
    public static void produceVeylorCommanderShip(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (game == null || player == null || !game.playerHasLeaderUnlockedOrAlliance(player, "veylorcommander")) {
            return;
        }

        String payload = buttonID.substring(CHOOSE_COMMANDER_SYSTEM.length());
        if (payload.startsWith("page_")) {
            String[] pageParts = payload.split("_", 4);
            if (pageParts.length < 3) {
                ButtonHelper.deleteMessage(event);
                return;
            }
            try {
                int votesCast = Integer.parseInt(pageParts[1]);
                List<Button> systemsWithShips = getVeylorCommanderSystemButtons(player, game, votesCast);
                String message = player.getRepresentation()
                        + ", since an outcome you voted for was not resolved, you may produce 1 unit in a system that contains your ships with cost up to the number of votes you cast due to Cyrala Vey, the Veylor commander.";
                if (NewStuffHelper.checkAndHandlePaginationChange(
                        event,
                        event.getMessageChannel(),
                        systemsWithShips,
                        message,
                        player.factionButtonChecker() + CHOOSE_COMMANDER_SYSTEM + "page_" + votesCast + "_",
                        buttonID)) {
                    return;
                }
            } catch (NumberFormatException e) {
                ButtonHelper.deleteMessage(event);
                return;
            }
            ButtonHelper.deleteMessage(event);
            return;
        }

        String[] parts = payload.split("\\|", 2);
        if (parts.length != 2) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        String tilePos = parts[0];
        int votesCast;
        try {
            votesCast = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        Tile tile = game.getTileByPosition(tilePos);
        if (tile == null || !FoWHelper.playerHasShipsInSystem(player, tile)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("common.game.tileMissing"), Lang.of(game), game));
            ButtonHelper.deleteMessage(event);
            return;
        }

        List<Button> buttons = Helper.getPlaceUnitButtons(event, player, game, tile, "veylorCommander", "place");
        String message = player.getRepresentation()
                + ", produce 1 unit in " + tile.getRepresentation()
                + " with cost up to your " + votesCast + " votes cast due to Cyrala Vey, the Veylor commander.";
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);

        ButtonHelper.deleteMessage(event);
    }

    private static int getVotesCast(Player player, Game game) {
        int votesCast = 0;
        for (var outcome : game.getCurrentAgendaVotes().entrySet()) {
            for (String vote : outcome.getValue().split(";")) {
                String[] parts = vote.split("_", 2);
                if (parts.length == 2 && parts[0].equalsIgnoreCase(player.getFaction())) {
                    try {
                        votesCast += Integer.parseInt(parts[1]);
                    } catch (NumberFormatException ignored) {
                        // Riders and other non-vote entries do not count as cast votes.
                    }
                }
            }
        }
        return votesCast;
    }

    private static List<Button> getVeylorCommanderSystemButtons(Player player, Game game, int votesCast) {
        List<Button> systemsWithShips = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            if (FoWHelper.playerHasShipsInSystem(player, tile)) {
                systemsWithShips.add(Buttons.green(
                        player.factionButtonChecker() + CHOOSE_COMMANDER_SYSTEM + tile.getPosition() + "|" + votesCast,
                        tile.getRepresentationForButtons(game, player)));
            }
        }
        return systemsWithShips;
    }
}
