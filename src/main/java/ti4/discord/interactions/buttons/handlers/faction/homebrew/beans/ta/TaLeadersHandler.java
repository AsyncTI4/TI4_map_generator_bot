package ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ta;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.NewStuffHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.ExploreModel;
import ti4.model.Mapper;
import ti4.service.emoji.MiscEmojis;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.leader.agent.AgentLifecycle;
import ti4.service.planet.PlanetService;

@UtilityClass
public class TaLeadersHandler {
    private static final String COMMANDER_CONVERT_PREFIX = "taCommanderConvert_";
    private static final String HERO_ATTACH_PREFIX = "taHeroAttachGrand_";
    private static final String AGENT_USE_AFTER_EXPLORE_PREFIX = "taAgentUseAfterExplore_";
    private static final String AGENT_CHOOSE_TRAIT_PREFIX = "taAgentChooseTrait_";
    private static final String AGENT_RESOLVE_TRAIT_PREFIX = "taAgentResolveTrait_";
    private static final String AGENT_ATTACH_PREFIX = "taAgentAttach_";

    public static List<Button> agentPlanetButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (String planetName : player.getPlanets()) {
            Tile tile = game.getTileFromPlanet(planetName);
            Planet planet = tile == null ? null : tile.getUnitHolderFromPlanet(planetName);
            if (planet != null && !planet.getPlanetTypes().isEmpty()) {
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + AGENT_CHOOSE_TRAIT_PREFIX + planetName,
                        Helper.getPlanetRepresentation(planetName, game)));
            }
        }
        if (buttons.isEmpty()) {
            return buttons;
        }
        return NewStuffHelper.buttonPagination(buttons, player.factionButtonChecker() + AGENT_CHOOSE_TRAIT_PREFIX, 0);
    }

    @ButtonHandler(AGENT_CHOOSE_TRAIT_PREFIX)
    public static void chooseTaAgentTrait(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        if (game == null || player == null) {
            return;
        }
        List<Button> planetButtons = new ArrayList<>();
        for (String controlledPlanet : player.getPlanets()) {
            Tile controlledTile = game.getTileFromPlanet(controlledPlanet);
            Planet controlledPlanetHolder =
                    controlledTile == null ? null : controlledTile.getUnitHolderFromPlanet(controlledPlanet);
            if (controlledPlanetHolder != null
                    && !controlledPlanetHolder.getPlanetTypes().isEmpty()) {
                planetButtons.add(Buttons.green(
                        player.factionButtonChecker() + AGENT_CHOOSE_TRAIT_PREFIX + controlledPlanet,
                        Helper.getPlanetRepresentation(controlledPlanet, game)));
            }
        }
        String message =
                player.getRepresentationUnfogged() + ", choose a planet for " + agentNameShownTo(game, player) + ".";
        if (NewStuffHelper.checkAndHandlePaginationChange(
                event,
                player.getCorrectChannel(),
                planetButtons,
                message,
                player.factionButtonChecker() + AGENT_CHOOSE_TRAIT_PREFIX,
                buttonID)) {
            return;
        }
        String planetName = buttonID.substring(AGENT_CHOOSE_TRAIT_PREFIX.length());
        Tile tile = game.getTileFromPlanet(planetName);
        Planet planet = tile == null ? null : tile.getUnitHolderFromPlanet(planetName);
        if (planet == null || !player.getPlanets().contains(planetName)) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        var planetTypes = planet.getPlanetTypes();
        if (planetTypes.size() == 1) {
            revealTaAgentExplores(
                    event, game, player, planetName, planetTypes.iterator().next());
            ButtonHelper.deleteMessage(event);
            return;
        }

        List<Button> buttons = new ArrayList<>();
        for (String trait : planetTypes) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + AGENT_RESOLVE_TRAIT_PREFIX + planetName + "|" + trait,
                    StringUtils.capitalize(trait)));
        }
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged() + ", choose the matching exploration deck for "
                        + agentNameShownTo(game, player) + ".",
                buttons);
    }

    @ButtonHandler(AGENT_RESOLVE_TRAIT_PREFIX)
    public static void resolveTaAgent(Game game, Player target, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring(AGENT_RESOLVE_TRAIT_PREFIX.length()).split("\\|", 2);
        if (game == null || target == null || parts.length != 2) {
            return;
        }
        Tile tile = game.getTileFromPlanet(parts[0]);
        Planet planet = tile == null ? null : tile.getUnitHolderFromPlanet(parts[0]);
        if (planet == null
                || !target.getPlanets().contains(parts[0])
                || !planet.getPlanetTypes().contains(parts[1])) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        revealTaAgentExplores(event, game, target, parts[0], parts[1]);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(AGENT_ATTACH_PREFIX)
    public static void attachTaAgentExplore(ButtonInteractionEvent event, Game game, Player target, String buttonID) {
        String[] parts = buttonID.substring(AGENT_ATTACH_PREFIX.length()).split("\\|", -1);
        if (game == null || target == null || parts.length != 3) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        Tile tile = game.getTileFromPlanet(parts[0]);
        ExploreModel explore = Mapper.getExplore(parts[1]);
        String attachment = explore == null ? null : explore.getAttachmentId().orElse(null);
        String attachmentPath = attachment == null ? null : Mapper.getAttachmentImagePath(attachment);
        if (tile == null
                || !target.getPlanets().contains(parts[0])
                || attachmentPath == null
                || Mapper.getAttachmentInfo(attachment) == null) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        tile.addToken(attachmentPath, parts[0]);
        game.purgeExplore(parts[1]);
        for (String discardedCard : parts[2].split(",")) {
            if (!discardedCard.isBlank()
                    && !game.getAllExploreDiscard().contains(discardedCard)
                    && game.getAllExplores().contains(discardedCard)) {
                game.discardExplore(discardedCard);
            }
        }
        TaUnitHandler.offerTaMechDeploy(event, target, game, tile, parts[0]);
        CommanderUnlockCheckService.checkPlayer(target, "ta");
        MessageHelper.sendMessageToChannel(
                target.getCorrectChannel(),
                Msg.of("homebrew.taLeaders.attachedToWith")
                        .with("player", target.getRepresentationUnfogged())
                        .with("name", Mapper.getAttachmentInfo(attachment).localizedName(Lang.of(game)))
                        .with("planet", Helper.getPlanetRepresentation(parts[0], game))
                        .with("agentNameShownTo", agentNameShownTo(game, target))
                        .build(game));
        ButtonHelper.deleteMessage(event);
    }

    public static void offerTaAgentAfterExplore(
            GenericInteractionCreateEvent event, Game game, Player exploredBy, String planetName) {
        if (event == null || game == null || exploredBy == null || planetName == null) {
            return;
        }
        Tile exploredTile = game.getTileFromPlanet(planetName);
        for (Player agentOwner : game.getRealPlayers()) {
            if (!agentOwner.hasUnexhaustedLeader("taagent")) {
                continue;
            }
            if (game.isFowMode()
                    && agentOwner != exploredBy
                    && (exploredTile == null
                            || !FoWHelper.getTilePositionsToShow(game, agentOwner)
                                    .contains(exploredTile.getPosition()))) {
                continue;
            }
            String exploredPlayer = game.isFowMode() ? "a player" : exploredBy.getRepresentationNoPing();
            MessageHelper.sendMessageToChannelWithButtons(
                    agentOwner.getCardsInfoThread(),
                    agentOwner.getRepresentationUnfogged() + ", " + exploredPlayer
                            + " just explored a planet. You may use Len, the Ta agent.",
                    List.of(
                            Buttons.green(
                                    agentOwner.factionButtonChecker()
                                            + AGENT_USE_AFTER_EXPLORE_PREFIX
                                            + FoWHelper.factionOrColorForButtonId(exploredBy),
                                    "Use Len, the Ta Agent"),
                            Buttons.DECLINE_DELETE_BUTTONS));
        }
    }

    @ButtonHandler(AGENT_USE_AFTER_EXPLORE_PREFIX)
    public static void useTaAgentAfterExplore(
            ButtonInteractionEvent event, Game game, Player agentOwner, String buttonID) {
        String targetFaction = buttonID.substring(AGENT_USE_AFTER_EXPLORE_PREFIX.length());
        Player target = game == null ? null : game.getPlayerFromColorOrFaction(targetFaction);
        if (target == null) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        if (AgentLifecycle.use(game, agentOwner, "taagent", target.getFaction(), event)) {
            ButtonHelper.deleteMessage(event);
        }
    }

    private static void revealTaAgentExplores(
            ButtonInteractionEvent event, Game game, Player target, String planetName, String trait) {
        List<String> drawnCards = new ArrayList<>();
        for (int index = 0; index < 2; index++) {
            String card = game.drawExplore(trait);
            if (drawnCards.contains(card)) {
                card = game.drawExplore(trait);
            }
            if (card != null && !drawnCards.contains(card)) {
                drawnCards.add(card);
            }
        }
        List<ExploreModel> explores = drawnCards.stream()
                .map(Mapper::getExplore)
                .filter(model -> model != null)
                .toList();
        List<String> attachments = drawnCards.stream()
                .filter(card -> isAttachableTaAgentExplore(card))
                .toList();
        if (attachments.isEmpty()) {
            for (String card : drawnCards) {
                if (!game.getAllExploreDiscard().contains(card)
                        && game.getAllExplores().contains(card)) {
                    game.discardExplore(card);
                }
            }
            MessageHelper.sendMessageToChannelWithEmbeds(
                    target.getCorrectChannel(),
                    target.getRepresentationUnfogged()
                            + " revealed " + drawnCards.size() + " exploration card"
                            + (drawnCards.size() == 1 ? "" : "s") + " with " + agentNameShownTo(game, target)
                            + ". No attachments were found.",
                    explores.stream().map(ExploreModel::getRepresentationEmbed).toList());
            return;
        }
        List<Button> buttons = attachments.stream()
                .map(card -> Buttons.green(
                        target.factionButtonChecker() + AGENT_ATTACH_PREFIX + planetName + "|" + card + "|"
                                + drawnCards.stream()
                                        .filter(other -> !other.equals(card))
                                        .collect(java.util.stream.Collectors.joining(",")),
                        "Attach " + Mapper.getExplore(card).getName()))
                .toList();
        MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                target.getCorrectChannel(),
                Msg.of("homebrew.taLeaders.chooseAnAttachmentToAddTo")
                        .with("player", target.getRepresentationUnfogged())
                        .with("planet", Helper.getPlanetRepresentation(planetName, game))
                        .with("agentNameShownTo", agentNameShownTo(game, target))
                        .build(game),
                explores.stream().map(ExploreModel::getRepresentationEmbed).toList(),
                buttons);
    }

    private static boolean isAttachableTaAgentExplore(String card) {
        ExploreModel explore = Mapper.getExplore(card);
        return explore != null
                && explore.getAttachmentId().isPresent()
                && Mapper.getAttachmentImagePath(explore.getAttachmentId().get()) != null;
    }

    public static void resolveTaCommander(Player player, Tile tile, Game game, String planetName) {
        if (tile == null || player == null || game == null) {
            return;
        }

        Planet planet = tile.getUnitHolderFromPlanet(planetName);
        if (planet == null) {
            return;
        }
        int commoditiesBefore = player.getCommodities();
        player.gainCommodities(1);
        int commoditiesGained = player.getCommodities() - commoditiesBefore;
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("homebrew.taLeaders.gainedFromExploringDueToZul")
                        .with("player", player.getRepresentationUnfogged())
                        .with("commoditiesGained", commoditiesGained)
                        .with("emoji", MiscEmojis.comm)
                        .with("planet", Helper.getPlanetRepresentationPlusEmoji(planetName))
                        .build(game));
        if (TaAbilityHandler.planetHasNonWorldshaperAttachment(tile, planetName) && commoditiesGained > 0) {
            List<Button> buttons = new ArrayList<>(List.of(Buttons.green(
                    player.factionButtonChecker() + COMMANDER_CONVERT_PREFIX + tile.getPosition() + "|" + planetName,
                    "Convert Commodity to Trade Good",
                    MiscEmojis.comm)));
            buttons.add(Buttons.DECLINE_DELETE_BUTTONS);

            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    Msg.of("homebrew.taLeaders.becauseHasAnAttachmentYouMay")
                            .with("player", player.getRepresentationUnfogged())
                            .with("planet", Helper.getPlanetRepresentation(planetName, game))
                            .build(game),
                    buttons);
        }
    }

    @ButtonHandler(COMMANDER_CONVERT_PREFIX)
    public static void resolveTaCommanderConvert(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (event == null || game == null || player == null || !buttonID.startsWith(COMMANDER_CONVERT_PREFIX)) {
            return;
        }

        String payload = buttonID.substring(COMMANDER_CONVERT_PREFIX.length());
        String[] parts = payload.split("\\|", 2);
        if (parts.length != 2) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        String tilePosition = parts[0];
        String planetName = parts[1];
        Tile tile = game.getTileByPosition(tilePosition);
        Planet planet = tile == null ? null : tile.getUnitHolderFromPlanet(planetName);

        if (tile == null
                || planet == null
                || player.getCommodities() < 1
                || !game.playerHasLeaderUnlockedOrAlliance(player, "tacommander")
                || !TaAbilityHandler.planetHasNonWorldshaperAttachment(tile, planetName)) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        player.setCommodities(player.getCommodities() - 1);
        player.gainTG(1);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + " converted 1 "
                        + MiscEmojis.comm
                        + " to 1 "
                        + MiscEmojis.tg
                        + " due to Zul, the Ta commander.");
        ButtonHelper.deleteMessage(event);
    }

    public static void postHeroButtons(Game game, Player player, GenericInteractionCreateEvent event) {
        if (game == null || player == null || event == null) {
            return;
        }

        Tile hs = player.getHomeSystemTile();
        if (hs == null) {
            return;
        }

        List<Button> buttons = new ArrayList<>();
        for (Planet planet : hs.getPlanetUnitHolders()) {
            String planetName = planet.getName();
            if (!player.getPlanets().contains(planetName)) {
                continue;
            }
            if (TaAbilityHandler.planetHasGrandDesignAttached(hs, planetName)) {
                continue;
            }

            buttons.add(Buttons.green(
                    player.factionButtonChecker() + HERO_ATTACH_PREFIX + hs.getPosition() + "|" + planetName,
                    Msg.of("homebrew.taLeaders.attachGrandDesignPinnacleTo.button")
                            .with("planet", Helper.getPlanetRepresentation(planetName, game))
                            .build(game)));
        }

        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentationUnfogged() + ", there are no eligible home planets for Zat, the Ta hero.");
            return;
        }

        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentationUnfogged()
                        + ", choose a planet in your home system to attach _Grand Design (Pinnacle)_ to.",
                buttons);
    }

    @ButtonHandler(HERO_ATTACH_PREFIX)
    public static void resolveTaHeroAttach(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (event == null || game == null || player == null || !buttonID.startsWith(HERO_ATTACH_PREFIX)) {
            return;
        }

        String payload = buttonID.substring(HERO_ATTACH_PREFIX.length());
        String[] parts = payload.split("\\|", 2);
        if (parts.length != 2) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        String tilePosition = parts[0];
        String planetName = parts[1];

        Tile tile = game.getTileByPosition(tilePosition);
        if (tile == null) {
            return;
        }

        Planet planet = tile.getUnitHolderFromPlanet(planetName);
        if (planet == null) {
            return;
        }

        if (!player.getPlanets().contains(planetName)
                || player.getHomeSystemTile() == null
                || TaAbilityHandler.planetHasGrandDesignAttached(tile, planetName)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentation() + ", that planet is no longer eligible for Zat, the Ta hero.");
            ButtonHelper.deleteMessage(event);
            return;
        }

        String tokenPath = Mapper.getAttachmentImagePath("designgrand");
        if (tokenPath == null) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("homebrew.taLeaders.couldNotFindGrandDesign").build(game));
            ButtonHelper.deleteMessage(event);
            return;
        }
        tile.addToken(tokenPath, planetName);
        TaUnitHandler.offerTaMechDeploy(event, player, game, tile, planetName);
        CommanderUnlockCheckService.checkPlayer(player, "ta");
        PlanetService.refreshPlanet(player, planetName);

        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentation()
                        + " used Zat, the Ta hero to attach _Grand Design (Pinnacle)_ to "
                        + planet.getRepresentation(game) + " and ready it.");
        List<Button> exploreButtons = ButtonHelper.getPlanetExplorationButtons(game, planet, player);
        if (exploreButtons != null && !exploreButtons.isEmpty()) {
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getMessageChannel(),
                    player.getRepresentationUnfogged() + ", explore " + planet.getRepresentation(game)
                            + " due to Zat, the Ta hero.",
                    exploreButtons);
        }
        ButtonHelper.deleteMessage(event);
    }

    private static String agentNameShownTo(Game game, Player reader) {
        return game.isFowMode() && !reader.hasLeader("taagent") ? "an agent" : "Len, the Ta agent";
    }
}
