package ti4.service.leader.agent.modules.homebrew.beans;

import java.util.List;
import java.util.Optional;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.bloom.BloomAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thurviali.ThurvialiAbilityHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.leader.agent.AgentOutcome;
import ti4.service.leader.agent.AgentOutcome.Message;
import ti4.service.leader.agent.AgentUse;
import ti4.service.leader.agent.TargetedAgent;
import ti4.service.unit.AddUnitService;

public final class BloomAgent extends TargetedAgent {

    static final String ID = "bloomagent";
    private static final String READY_PLANET = "bloomAgentReadyPlanet_";
    private static final String PLACE_INFANTRY = "bloomAgentPlaceInfantry_";

    public BloomAgent() {
        super(ID, "Oo'ka, the Bloom");
    }

    @Override
    public Optional<String> unusableReason(Game game, Player user, Player target) {
        if (readyPlanetButtons(game, user, target).isEmpty()) {
            return Optional.of(target.getFactionEmojiOrColor()
                    + " has no exhausted planets containing their ground forces to ready");
        }
        return Optional.empty();
    }

    @Override
    public AgentOutcome resolve(AgentUse<Player> use) {
        Player target = use.payload();
        return AgentOutcome.of(Message.plain(
                        target,
                        target.getRepresentationUnfogged() + ", choose 1 exhausted planet to ready with "
                                + use.agentNameFor(target) + ".",
                        readyPlanetButtons(use.game(), use.user(), target))
                .inCorrectChannel()
                .withPagedButtons());
    }

    @ButtonHandler(READY_PLANET)
    static void readyPlanet(ButtonInteractionEvent event, Game game, Player target, String buttonID) {
        String[] payload = buttonID.substring(READY_PLANET.length()).split("\\|", 2);
        Player owner = payload.length == 2 ? game.getPlayerFromColorOrFaction(payload[0]) : null;
        String planetName = payload.length == 2 ? payload[1] : null;
        if (owner == null || !isReadyablePlanet(game, target, planetName)) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        target.refreshPlanet(planetName);
        MessageHelper.sendMessageToChannel(
                target.getCorrectChannel(),
                Msg.of("homebrew.bloomAgent.readiedWith")
                        .withPlayer(target, PlayerForm.UNFOGGED)
                        .with("planet", Helper.getPlanetRepresentation(planetName, game))
                        .with("agentNameShownTo", agentNameShownTo(game, target))
                        .build(game));
        if (owner != target) {
            offerCoexistencePlacement(game, owner, target, planetName);
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(PLACE_INFANTRY)
    static void placeInfantry(ButtonInteractionEvent event, Game game, Player owner, String buttonID) {
        String[] payload = buttonID.substring(PLACE_INFANTRY.length()).split("\\|", 2);
        Player target = payload.length == 2 ? game.getPlayerFromColorOrFaction(payload[0]) : null;
        String planetName = payload.length == 2 ? payload[1] : null;
        if (!isPlacementPlanet(game, target, planetName)
                || !BloomAbilityHandler.hasOtherPlayersUnits(game, owner, planetName)
                || !hasInfantryReinforcement(game, owner)) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        Tile tile = game.getTileFromPlanet(planetName);
        String coexistenceFlag = game.getStoredValue("coexistFlag");
        game.setStoredValue("coexistFlag", "yes");
        try {
            AddUnitService.addUnits(event, tile, game, owner.getColor(), "1 infantry " + planetName);
        } finally {
            if (coexistenceFlag.isEmpty()) {
                game.removeStoredValue("coexistFlag");
            } else {
                game.setStoredValue("coexistFlag", coexistenceFlag);
            }
        }

        ButtonHelperAbilities.oceanBoundCheck(game);
        ThurvialiAbilityHandler.checkRadiantGrafting(game);
        BloomAbilityHandler.syncCoexistingAbilities(game, owner);
        MessageHelper.sendMessageToChannel(
                owner.getCorrectChannel(),
                Msg.of("homebrew.bloomAgent.placed1InfantryIntoCoexistenceOn")
                        .withPlayer(owner, PlayerForm.UNFOGGED)
                        .with("planet", Helper.getPlanetRepresentation(planetName, game))
                        .build(game));
        ButtonHelper.deleteMessage(event);
    }

    private static String agentNameShownTo(Game game, Player reader) {
        return game.isFowMode() && !reader.hasLeader(ID) ? "an agent" : "Oo'ka, the Bloom Agent";
    }

    private static void offerCoexistencePlacement(Game game, Player owner, Player target, String planetName) {
        List<Button> buttons = placementButtons(game, owner, target, planetName);
        if (buttons.isEmpty()) {
            return;
        }
        String targetName = game.isFowMode() ? "another player" : target.getRepresentationNoPing();
        MessageHelper.sendMessageToChannelWithButtons(
                owner.getCorrectChannel(),
                owner.getRepresentationUnfogged() + ", " + targetName
                        + " readied a planet with Oo'ka, the Bloom Agent. You may place 1 infantry into coexistence on that planet.",
                buttons);
    }

    private static List<Button> readyPlanetButtons(Game game, Player owner, Player target) {
        return target.getExhaustedPlanets().stream()
                .filter(planetName -> target.getPlanets().contains(planetName))
                .filter(planetName -> {
                    var planet = game.getUnitHolderFromPlanet(planetName);
                    return planet != null && planet.hasGroundForces(target);
                })
                .filter(planetName -> game.getUnitHolderFromPlanet(planetName) != null)
                .sorted()
                .map(planetName -> Buttons.green(
                        target.factionButtonChecker() + READY_PLANET + FoWHelper.factionOrColorForButtonId(owner) + "|"
                                + planetName,
                        Helper.getPlanetRepresentation(planetName, game)))
                .toList();
    }

    private static List<Button> placementButtons(Game game, Player owner, Player target, String planetName) {
        if (!hasInfantryReinforcement(game, owner)
                || !isPlacementPlanet(game, target, planetName)
                || !BloomAbilityHandler.hasOtherPlayersUnits(game, owner, planetName)) {
            return List.of();
        }
        return List.of(Buttons.green(
                owner.factionButtonChecker() + PLACE_INFANTRY + FoWHelper.factionOrColorForButtonId(target) + "|"
                        + planetName,
                Helper.getPlanetRepresentation(planetName, game)));
    }

    private static boolean isReadyablePlanet(Game game, Player player, String planetName) {
        var planet = planetName == null ? null : game.getUnitHolderFromPlanet(planetName);
        return planetName != null
                && player.getPlanets().contains(planetName)
                && player.getExhaustedPlanets().contains(planetName)
                && planet != null
                && planet.hasGroundForces(player);
    }

    private static boolean isPlacementPlanet(Game game, Player target, String planetName) {
        Tile tile = planetName == null ? null : game.getTileFromPlanet(planetName);
        return target != null
                && planetName != null
                && tile != null
                && target.getPlanets().contains(planetName)
                && game.getUnitHolderFromPlanet(planetName) != null;
    }

    private static boolean hasInfantryReinforcement(Game game, Player player) {
        int coexistingInfantry = game.getPlanetsPlayerIsCoexistingOn(player).stream()
                .map(game::getUnitHolderFromPlanet)
                .filter(planet -> planet != null)
                .mapToInt(planet -> planet.getUnitCount(UnitType.Infantry, player))
                .sum();
        return ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, UnitType.Infantry.value, true) - coexistingInfantry
                < player.getUnitCap(UnitType.Infantry.value);
    }
}
