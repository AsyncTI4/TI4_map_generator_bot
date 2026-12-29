package ti4.discord.interactions.buttons.handlers.explore.beans;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.ButtonHelperAgents;
import ti4.helpers.ButtonHelperStats;
import ti4.helpers.DiceHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitState;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;
import ti4.model.UnitModel;
import ti4.service.breakthrough.KolleccBreakthroughService;
import ti4.service.combat.CombatRollType;
import ti4.service.explore.ExploreService;
import ti4.service.game.MonumentsService;
import ti4.service.leader.RefreshLeaderService;
import ti4.service.turn.StartTurnService;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.RemoveUnitService;

@UtilityClass
public class BeansExploreHandler {
    public static Button temporalDistortionButton(Player player) {
        return Buttons.green(player.factionButtonChecker() + "beansTemporalDistortion", "Use Temporal Distortion");
    }

    public static void claimPlayAreaCard(Game game, Player player, String card, String originalCard) {
        boolean grant = "researchgrant".equals(card);
        player.addRelic(grant ? "beans_research_grant" : "beans_temporal_distortion");
        game.purgeExplore(originalCard);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation() + " placed _" + (grant ? "Research Grant" : "Temporal Distortion")
                        + "_ in their play area.");
    }

    public static void resolveSeismicActivity(
            GenericInteractionCreateEvent event, Game game, Player player, Tile tile, String planetID) {
        if (tile == null || planetID == null) return;
        DiceHelper.Die die = new DiceHelper.Die(4);
        int roll = die.getResult();
        String result = player.getRepresentation() + " rolled " + die.getGreenDieIfSuccessOrRedDieIfFailure()
                + " for _Seismic Activity_.";
        if (roll <= 4) {
            Planet planet = game.getUnitHolderFromPlanet(planetID);
            if (planet != null && planet.getUnitCount(UnitType.Infantry, player) > 0) {
                RemoveUnitService.removeUnits(event, tile, game, player.getColor(), "1 inf " + planetID);
                ButtonHelper.resolveInfantryDestroy(player, 1, tile);
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Msg.of("explore.beansExplore.destroyed1InfantryOn")
                                .with("result", result)
                                .with("planet", Helper.getPlanetRepresentation(planetID, game))
                                .build(game));
            } else {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(), result + " There is no infantry to destroy.");
            }
        } else if (roll <= 8) {
            player.setTg(player.getTg() + 2);
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), result + " Gained 2 trade goods.");
            ButtonHelperAbilities.pillageCheck(player, game);
            ButtonHelperAgents.resolveArtunoCheck(player, 2);
        } else {
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    result + " Please gain 1 command token.",
                    ButtonHelper.getGainCCButtons(player));
        }
    }

    public static void resolveCensus(GenericInteractionCreateEvent event, Game game, Player player, String planetID) {
        Planet planet = game.getUnitHolderFromPlanet(planetID);
        if (planet == null) return;
        int before = player.getCommodities();
        ButtonHelperStats.gainComms(event, game, player, planet.getInfluence(), false, true);
        int gained = player.getCommodities() - before;
        int convertible = Math.min(gained, planet.getUnitCount(UnitType.Infantry, player));
        String censusMessage = Msg.of("explore.census.gained")
                .withPlayer(player, PlayerForm.REPRESENTATION)
                .with("count", gained)
                .with("canConvert", Arg.yesNo(convertible > 0))
                .with("limit", convertible)
                .build(game);
        if (convertible > 0) {
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    censusMessage,
                    List.of(
                            Buttons.green(
                                    player.factionButtonChecker() + "convert_1_comms",
                                    Msg.of("common.convert1CommodityTradeGood.button")
                                            .build(game)),
                            Buttons.declineDeleteButtons(Lang.of(game))));
        } else {
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), censusMessage);
        }
    }

    public static int fortificationsUnitAbilityBonus(
            Game game, Player player, UnitModel unit, UnitHolder holder, CombatRollType rollType) {
        if ((rollType != CombatRollType.SpaceCannonOffence && rollType != CombatRollType.AFB)
                || holder == null
                || unit == null
                || holder.getUnitsByStateForPlayer(player).keySet().stream()
                        .noneMatch(key -> key.asyncID().equals(unit.getAsyncId()))) return 0;
        for (Tile tile : game.getTileMap().values()) {
            if (tile.getUnitHolders().values().stream().noneMatch(unitHolder -> unitHolder == holder)) continue;
            List<Planet> planets = tile.getPlanetUnitHolders();
            boolean hasFortifications = planets.stream()
                    .anyMatch(planet -> player.getPlanets().contains(planet.getName())
                            && planet.getTokenList().contains("attachment_beansfortifications.png"));
            return hasFortifications ? planets.size() : 0;
        }
        return 0;
    }

    private static final List<String> ENIGMA_TYPES = List.of("asteroids", "supernova", "nebula", "gravityrift", "scar");

    public static void offerEnigmaAtTurnStart(Game game, Player player) {
        if (!player.hasRelic("beans_anomalous_energy")) return;
        game.getTileMap().values().stream()
                .filter(tile -> enigmaToken(tile) != null)
                .findFirst()
                .ifPresent(tile -> offerEnigmaType(game, player, tile));
    }

    private static String enigmaToken(Tile tile) {
        return tile.getSpaceUnitHolder().getTokenList().stream()
                .filter(token -> "token_beans_enigma.png".equals(token)
                        || ENIGMA_TYPES.stream().anyMatch(type -> token.equals("token_beans_enigma_" + type + ".png")))
                .findFirst()
                .orElse(null);
    }

    public static void offerEnigmaType(Game game, Player player, Tile tile) {
        String current = enigmaToken(tile);
        if (current == null || !player.hasRelic("beans_anomalous_energy")) return;
        List<Button> buttons = new ArrayList<>();
        for (String type : ENIGMA_TYPES) {
            if (!current.equals("token_beans_enigma_" + type + ".png")) {
                String label = switch (type) {
                    case "asteroids" -> "Asteroid Field";
                    case "gravityrift" -> "Gravity Rift";
                    case "scar" -> "Entropic Scar";
                    case "supernova" -> "Supernova";
                    default -> "Nebula";
                };
                buttons.add(Buttons.green(player.factionButtonChecker() + "beansEnigma_" + type, label));
            }
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("explore.beansExplore.chooseTheAnomalyTypeForAnomalous")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .with("system", tile.getRepresentationForButtons(game, player))
                        .build(game),
                buttons);
    }

    @ButtonHandler("beansEnigma_")
    public static void chooseEnigmaType(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String type = buttonID.substring("beansEnigma_".length());
        if (!player.hasRelic("beans_anomalous_energy") || !ENIGMA_TYPES.contains(type)) return;
        Tile tile = game.getTileMap().values().stream()
                .filter(t -> enigmaToken(t) != null)
                .findFirst()
                .orElse(null);
        if (tile == null) return;
        String previous = enigmaToken(tile);
        String next = "token_beans_enigma_" + type + ".png";
        if (previous.equals(next)) return;
        tile.removeToken(previous, "space");
        tile.addToken(next, "space");
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("explore.beansExplore.choseForAnomalousEnergyIn")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .with("type", type)
                        .with("system", tile.getRepresentationForButtons(game, player))
                        .build(game));
        ButtonHelper.deleteMessage(event);
    }

    public static void resolveWanderingScholars(Player player) {
        ActionCardHelper.drawActionCards(player, 2);
        ActionCardHelper.sendACDiscardButtons(player);
    }

    public static void offerFieldUpgrade(Game game, Player player, Tile tile) {
        if (tile == null) return;
        List<Button> buttons = new ArrayList<>();
        UnitHolder space = tile.getSpaceUnitHolder();
        for (UnitKey key : space.getUnitsByStateForPlayer(player).keySet()) {
            UnitModel unit = player.getUnitFromUnitKey(key);
            if (unit == null || !unit.getIsShip() || key.unitType() == UnitType.Fighter) continue;
            for (UnitState state : space.getNonZeroUnitStates(key)) {
                buttons.add(Buttons.red(
                        player.factionButtonChecker() + "beansUpgradeSelect_" + tile.getPosition() + "|" + key.asyncID()
                                + "|" + state,
                        "Replace 1 " + (state == UnitState.none ? "" : state.humanDescr() + " ") + unit.getName(),
                        key.unitEmoji()));
            }
        }
        buttons.add(Buttons.green(player.factionButtonChecker() + "beansUpgradeTg", "Gain 2 Trade Goods"));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + ", choose a non-fighter ship in this system to replace with _Field Upgrade_, or gain 2 trade goods.",
                buttons);
    }

    @ButtonHandler("beansUpgradeTg")
    public static void fieldUpgradeTg(ButtonInteractionEvent event, Game game, Player player) {
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation() + " gained 2 trade goods from _Field Upgrade_ " + player.gainTG(2) + ".");
        ButtonHelperAbilities.pillageCheck(player, game);
        ButtonHelperAgents.resolveArtunoCheck(player, 2);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("beansUpgradeSelect_")
    public static void selectFieldUpgrade(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("beansUpgradeSelect_".length()).split("\\|", 3);
        if (parts.length != 3) return;
        Tile tile = game.getTileByPosition(parts[0]);
        UnitKey key = Mapper.getUnitKey(parts[1], player.getColor());
        UnitState state = Units.findUnitState(parts[2]);
        UnitModel unit = key == null ? null : player.getUnitFromUnitKey(key);
        if (tile == null
                || key == null
                || state == null
                || unit == null
                || !unit.getIsShip()
                || key.unitType() == UnitType.Fighter
                || tile.getSpaceUnitHolder().getUnitCountForState(key, state) < 1) return;
        List<Button> buttons = player.getUnitModels().stream()
                .map(UnitModel::getAsyncId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .map(player::getUnitFromAsyncID)
                .filter(java.util.Objects::nonNull)
                .filter(UnitModel::getIsShip)
                .filter(replacement ->
                        replacement.getCost() > unit.getCost() && replacement.getCost() <= unit.getCost() + 2)
                .map(replacement -> Buttons.green(
                        player.factionButtonChecker() + "beansUpgradePlace_" + parts[0] + "|" + parts[1] + "|"
                                + parts[2] + "|" + replacement.getAsyncId(),
                        "Replace with " + replacement.getName(),
                        replacement.getUnitEmoji()))
                .toList();
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannelWithButton(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + ", no more expensive eligible ships are available for _Field Upgrade_.",
                    Buttons.green(player.factionButtonChecker() + "beansUpgradeTg", "Gain 2 Trade Goods"));
            ButtonHelper.deleteMessage(event);
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", choose a ship costing up to 2 more than " + unit.getName() + ".",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("beansUpgradePlace_")
    public static void placeFieldUpgrade(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("beansUpgradePlace_".length()).split("\\|", 4);
        if (parts.length != 4) return;
        Tile tile = game.getTileByPosition(parts[0]);
        UnitKey key = Mapper.getUnitKey(parts[1], player.getColor());
        UnitState state = Units.findUnitState(parts[2]);
        UnitModel original = key == null ? null : player.getUnitFromUnitKey(key);
        UnitModel replacement = player.getUnitFromAsyncID(parts[3]);
        if (tile == null
                || key == null
                || state == null
                || original == null
                || replacement == null
                || !original.getIsShip()
                || key.unitType() == UnitType.Fighter
                || !replacement.getIsShip()
                || replacement.getCost() <= original.getCost()
                || replacement.getCost() > original.getCost() + 2
                || tile.getSpaceUnitHolder().getUnitCountForState(key, state) < 1) return;
        RemoveUnitService.removeUnit(event, tile, game, player, tile.getSpaceUnitHolder(), key.unitType(), 1, state);
        AddUnitService.addUnits(event, tile, game, player.getColor(), "1 " + replacement.getAsyncId());
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation() + " replaced 1 " + original.getName() + " with 1 " + replacement.getName()
                        + " using _Field Upgrade_.");
        ButtonHelper.deleteMessage(event);
    }

    public static void offerLostExpedition(
            Game game, Player player, Tile origin, int remaining, String previousPlanet) {
        if (origin == null || remaining < 1) return;
        List<Button> buttons = new ArrayList<>();
        var adjacent = Adjacency.of(game, player).forEffects().from(origin.getPosition());
        for (String planet : player.getPlanets()) {
            Tile tile = game.getTileFromPlanet(planet);
            if (tile != null && adjacent.contains(tile.getPosition()) && !planet.equals(previousPlanet)) {
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "beansExpeditionPlanet_" + origin.getPosition() + "|"
                                + remaining + "|" + planet,
                        Msg.of("ac.archaeologistCoopLL.explore.button")
                                .with("planet", Helper.getPlanetRepresentation(planet, game))
                                .build(game)));
            }
        }
        buttons.add(Buttons.doneRedDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", choose up to " + remaining
                        + " adjacent planets you control to explore with _Lost Expedition_.",
                buttons);
    }

    @ButtonHandler("beansExpeditionPlanet_")
    public static void chooseExpeditionTrait(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String data = buttonID.substring("beansExpeditionPlanet_".length());
        List<Button> buttons = new ArrayList<>();
        for (String trait : List.of("cultural", "industrial", "hazardous")) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "beansExpeditionTrait_" + data + "|" + trait,
                    "Explore as " + trait));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", choose the trait to explore with _Lost Expedition_.",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("beansExpeditionTrait_")
    public static void exploreExpeditionPlanet(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("beansExpeditionTrait_".length()).split("\\|", 4);
        if (parts.length != 4) return;
        Tile origin = game.getTileByPosition(parts[0]);
        Tile destination = game.getTileFromPlanet(parts[2]);
        if (origin == null
                || destination == null
                || !player.getPlanets().contains(parts[2])
                || !Adjacency.of(game, player)
                        .forEffects()
                        .from(origin.getPosition())
                        .contains(destination.getPosition())
                || !List.of("cultural", "industrial", "hazardous").contains(parts[3])) return;
        int remaining;
        try {
            remaining = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            return;
        }
        ButtonHelper.deleteMessage(event);
        ExploreService.explorePlanet(event, destination, parts[2], parts[3], player, false, game, 1, false);
        if (remaining > 1) offerLostExpedition(game, player, origin, remaining - 1, parts[2]);
    }

    public static void offerDecommissionedShipyard(Game game, Player player, Tile tile) {
        if (tile == null) return;
        List<Button> buttons = new ArrayList<>();
        boolean otherShips = game.getRealPlayersNDummies().stream()
                .anyMatch(other -> other != player && FoWHelper.playerHasActualShipsInSystem(other, tile));
        if (!otherShips && player.getTg() >= 2) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "beansShipyardCarrier_" + tile.getPosition(),
                    "Spend 2 Trade Goods for 1 Carrier"));
        }
        buttons.add(Buttons.blue(player.factionButtonChecker() + "beansShipyardInfantry", "Place 2 Infantry"));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", choose how to resolve _Decommissioned Shipyard_.",
                buttons);
    }

    @ButtonHandler("beansShipyardCarrier_")
    public static void shipyardCarrier(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Tile tile = game.getTileByPosition(buttonID.substring("beansShipyardCarrier_".length()));
        if (tile == null
                || player.getTg() < 2
                || game.getRealPlayersNDummies().stream()
                        .anyMatch(other -> other != player && FoWHelper.playerHasActualShipsInSystem(other, tile)))
            return;
        player.setTg(player.getTg() - 2);
        AddUnitService.addUnits(event, tile, game, player.getColor(), "1 cv");
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("explore.beansExplore.spent2TradeGoodsToPlace")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .with("system", tile.getRepresentationForButtons(game, player))
                        .build(game));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("beansShipyardInfantry")
    public static void shipyardInfantry(ButtonInteractionEvent event, Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (String planet : player.getPlanets()) {
            if (game.getTileFromPlanet(planet) != null)
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "beansShipyardPlace_" + planet,
                        Msg.of("common.yin.infantry.button")
                                .with("planet", Helper.getPlanetRepresentation(planet, game))
                                .build(game)));
        }
        buttons.add(Buttons.doneRedDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", choose a planet you control for _Decommissioned Shipyard_.",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("beansShipyardPlace_")
    public static void shipyardPlace(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String planet = buttonID.substring("beansShipyardPlace_".length());
        Tile tile = game.getTileFromPlanet(planet);
        if (tile == null || !player.getPlanets().contains(planet)) return;
        AddUnitService.addUnits(event, tile, game, player.getColor(), "2 inf " + planet);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("explore.beansExplore.placed2InfantryOnUsingDecommissioned")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .with("planet", Helper.getPlanetRepresentation(planet, game))
                        .build(game));
        ButtonHelper.deleteMessage(event);
    }

    public static void offerQuantumObservatory(Game game, Player player) {
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + ", choose whether to ready a non-strategy card component or gain 2 command tokens with _Quantum Observatory_.",
                List.of(
                        Buttons.green(player.factionButtonChecker() + "beansQuantumReady", "Ready a Component"),
                        Buttons.blue(player.factionButtonChecker() + "beansQuantumTokens", "Gain 2 Command Tokens")));
    }

    @ButtonHandler("beansQuantumTokens")
    public static void quantumTokens(ButtonInteractionEvent event, Game game, Player player) {
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", gain 2 command tokens from _Quantum Observatory_.",
                ButtonHelper.getGainCCButtons(player));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("beansQuantumReady")
    public static void quantumReady(ButtonInteractionEvent event, Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (String planet : player.getExhaustedPlanets())
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "beansQuantumPick_planet|" + planet,
                    Msg.of("common.ready.button")
                            .with("planet", Helper.getPlanetRepresentation(planet, game))
                            .build(game)));
        for (String tech : player.getExhaustedTechs())
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "beansQuantumPick_tech|" + tech,
                    "Ready " + Mapper.getTech(tech).getName()));
        for (String relic : player.getExhaustedRelics())
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "beansQuantumPick_relic|" + relic,
                    "Ready " + Mapper.getRelic(relic).getName()));
        for (Leader leader : player.getLeaders())
            if (leader.isExhausted())
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "beansQuantumPick_leader|" + leader.getId(),
                        "Ready " + leader.getName()));
        for (String ability : player.getExhaustedPlanetsAbilities())
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "beansQuantumPick_ability|" + ability,
                    "Ready " + ability + " Ability"));
        for (String bt : player.getBreakthroughIDs())
            if (player.isBreakthroughUnlocked(bt) && player.isBreakthroughExhausted(bt))
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "beansQuantumPick_breakthrough|" + bt,
                        "Ready " + Mapper.getBreakthrough(bt).getName()));
        for (var monument : MonumentsService.getExhaustedMonuments(game, player))
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "beansQuantumPick_monument|" + monument.getId(),
                    "Ready " + monument.getName()));
        buttons.add(Buttons.doneRedDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", choose a component to ready with _Quantum Observatory_.",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("beansQuantumPick_")
    public static void quantumPick(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("beansQuantumPick_".length()).split("\\|", 2);
        if (parts.length != 2) return;
        if ("planet".equals(parts[0])) {
            player.refreshPlanet(parts[1]);
        } else if ("tech".equals(parts[0])) {
            player.refreshTech(parts[1]);
        } else if ("relic".equals(parts[0])) {
            player.removeExhaustedRelic(parts[1]);
        } else if ("ability".equals(parts[0])) {
            player.removeExhaustedAbility(parts[1]);
        } else if ("breakthrough".equals(parts[0])) {
            player.setBreakthroughExhausted(parts[1], false);
        } else if ("monument".equals(parts[0])) {
            if (!MonumentsService.readyMonument(game, player, parts[1])) return;
        } else if ("leader".equals(parts[0])) {
            Leader leader = player.getLeader(parts[1]).orElse(null);
            if (leader == null) return;
            RefreshLeaderService.refreshLeader(player, leader, game);
        } else {
            return;
        }
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation() + " readied " + parts[1] + " using _Quantum Observatory_.");
        ButtonHelper.deleteMessage(event);
    }

    public static void offerPoliticalAsylum(Game game, Player player, Tile tile) {
        if (tile == null) return;
        List<Button> buttons = new ArrayList<>();
        for (Leader leader : player.getLeaders()) {
            if ("agent".equals(leader.getType()) && leader.isExhausted()) {
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "beansAsylumAgent_" + leader.getId(),
                        "Ready " + leader.getName()));
            }
        }
        if (tile.getPlanetUnitHolders().stream()
                .anyMatch(planet -> player.getPlanets().contains(planet.getName()))) {
            buttons.add(Buttons.blue(
                    player.factionButtonChecker() + "beansAsylumInf_" + tile.getPosition() + "|2", "Place Infantry"));
        }
        buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + ", spend 2 influence to ready an agent, or place up to 2 infantry on planets you control in this system.",
                buttons);
    }

    @ButtonHandler("beansAsylumAgent_")
    public static void readyAsylumAgent(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Leader leader = player.getLeader(buttonID.substring("beansAsylumAgent_".length()))
                .orElse(null);
        if (leader == null || !"agent".equals(leader.getType()) || !leader.isExhausted()) return;
        RefreshLeaderService.refreshLeader(player, leader, game);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation() + " readied " + leader.getName() + " using _Political Asylum_.");
        List<Button> payment = new ArrayList<>(ButtonHelper.getExhaustButtonsWithTG(game, player, "inf"));
        payment.add(Buttons.doneExhaustingPlanets(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", please spend 2 influence for _Political Asylum_.",
                payment);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("beansAsylumInf_")
    public static void asylumInfantryMenu(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("beansAsylumInf_".length()).split("\\|", 2);
        if (parts.length != 2) return;
        Tile tile = game.getTileByPosition(parts[0]);
        if (tile == null) return;
        List<Button> buttons = new ArrayList<>();
        for (Planet planet : tile.getPlanetUnitHolders()) {
            if (player.getPlanets().contains(planet.getName())) {
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "beansAsylumPlace_" + tile.getPosition() + "|" + parts[1] + "|"
                                + planet.getName(),
                        Msg.of("explore.beansExplore.place1InfantryOn.button")
                                .with("planet", Helper.getPlanetRepresentation(planet.getName(), game))
                                .build(game)));
            }
        }
        buttons.add(Buttons.doneRedDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", choose where to place infantry with _Political Asylum_ (" + parts[1]
                        + " remaining).",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("beansAsylumPlace_")
    public static void placeAsylumInfantry(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("beansAsylumPlace_".length()).split("\\|", 3);
        if (parts.length != 3) return;
        Tile tile = game.getTileByPosition(parts[0]);
        if (tile == null || !player.getPlanets().contains(parts[2]) || game.getTileFromPlanet(parts[2]) != tile) return;
        int remaining;
        try {
            remaining = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            return;
        }
        if (remaining < 1) return;
        AddUnitService.addUnits(event, tile, game, player.getColor(), "1 inf " + parts[2]);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("explore.beansExplore.placed1InfantryOnUsingPolitical")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .with("planet", Helper.getPlanetRepresentation(parts[2], game))
                        .build(game));
        if (remaining > 1)
            asylumInfantryMenu(event, game, player, "beansAsylumInf_" + parts[0] + "|" + (remaining - 1));
        else ButtonHelper.deleteMessage(event);
    }

    public static void offerHazardousExplore(
            Game game, Player player, String card, String originalCard, String planetName) {
        Planet planet = game.getUnitHolderFromPlanet(planetName);
        if (planet == null) {
            if ("buriedsupercomputer".equals(card)) KolleccBreakthroughService.discardDeferred(game, originalCard);
            return;
        }
        List<Button> buttons = new ArrayList<>();
        String prefix =
                player.factionButtonChecker() + "beansHazardous_" + card + "|" + originalCard + "|" + planetName + "|";
        if (planet.getUnitCount(UnitType.Mech, player) > 0) buttons.add(Buttons.green(prefix + "mech", "Use Mech"));
        if (planet.getUnitCount(UnitType.Infantry, player) > 0)
            buttons.add(Buttons.red(prefix + "infantry", "Remove 1 Infantry"));
        if (buttons.isEmpty()) {
            if ("buriedsupercomputer".equals(card)) KolleccBreakthroughService.discardDeferred(game, originalCard);
            return;
        }
        buttons.add(
                "buriedsupercomputer".equals(card)
                        ? Buttons.red(
                                player.factionButtonChecker() + "beansDeclineSupercomputer_" + originalCard, "Decline")
                        : Buttons.declineDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", choose how to resolve the exploration card.",
                buttons);
    }

    @ButtonHandler("beansDeclineSupercomputer_")
    public static void declineSupercomputer(ButtonInteractionEvent event, Game game, String buttonID) {
        KolleccBreakthroughService.discardDeferred(game, buttonID.substring("beansDeclineSupercomputer_".length()));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("beansHazardous_")
    public static void resolveHazardousExplore(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("beansHazardous_".length()).split("\\|", 4);
        if (parts.length != 4) return;
        Planet planet = game.getUnitHolderFromPlanet(parts[2]);
        Tile tile = game.getTileFromPlanet(parts[2]);
        if (planet == null || tile == null) return;
        if ("infantry".equals(parts[3])) {
            if (planet.getUnitCount(UnitType.Infantry, player) < 1) return;
            RemoveUnitService.removeUnits(event, tile, game, player.getColor(), "1 inf " + parts[2]);
        } else if (!"mech".equals(parts[3]) || planet.getUnitCount(UnitType.Mech, player) < 1) {
            return;
        }
        ButtonHelper.deleteMessage(event);
        if ("buriedsupercomputer".equals(parts[0])) {
            KolleccBreakthroughService.clearDeferred(game, parts[1]);
            game.purgeExplore(parts[1]);
            player.addRelic("beans_buried_supercomputer");
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation() + " placed _Buried Supercomputer_ in their play area.");
        } else if ("hostileraiders".equals(parts[0])) {
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentation() + ", choose your reward from _Hostile Raiders_.",
                    List.of(
                            Buttons.green(player.factionButtonChecker() + "beansRaiderReward_tg", "Gain 2 Trade Goods"),
                            Buttons.blue(
                                    player.factionButtonChecker() + "beansRaiderReward_ac", "Draw 1 Action Card")));
        }
    }

    @ButtonHandler("beansRaiderReward_")
    public static void resolveRaiderReward(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (buttonID.endsWith("_ac")) {
            ActionCardHelper.drawActionCards(player, 1);
        } else if (buttonID.endsWith("_tg")) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation() + " gained 2 trade goods from _Hostile Raiders_ " + player.gainTG(2)
                            + ".");
            ButtonHelperAbilities.pillageCheck(player, game);
            ButtonHelperAgents.resolveArtunoCheck(player, 2);
        } else return;
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("beansUseSupercomputer")
    public static void useSupercomputer(ButtonInteractionEvent event, Player player) {
        if (!player.hasRelic("beans_buried_supercomputer")) return;
        player.removeRelic("beans_buried_supercomputer");
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + " purged _Buried Supercomputer_ to ignore 1 prerequisite of a unit upgrade technology.");
        ButtonHelper.deleteTheOneButton(event);
    }

    @ButtonHandler("beansTemporalDistortion")
    public static void useTemporalDistortion(ButtonInteractionEvent event, Game game, Player player) {
        if (!player.hasRelic("beans_temporal_distortion")) return;
        player.removeRelic("beans_temporal_distortion");
        game.discardExplore("temporaldistortion");
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + " discarded _Temporal Distortion_ to perform an additional action after a component action.",
                StartTurnService.getStartOfTurnButtons(player, game, true, event, true));
    }

    @ButtonHandler("beansResearchGrant_")
    public static void useResearchGrant(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        TechnologyModel tech = Mapper.getTech(buttonID.substring("beansResearchGrant_".length()));
        if (!player.hasRelic("beans_research_grant") || tech == null || tech.isUnitUpgrade()) return;
        int discount = tech.getRequirements().orElse("").length();
        player.removeRelic("beans_research_grant");
        player.addSpentThing("beansResearchGrant_" + discount);
        MessageHelper.sendSpendSummaryToChannel(
                player.getCorrectChannel(), Helper.buildSpentThingsMessage(player, game, "res"));
        ButtonHelper.deleteTheOneButton(event);
    }

    private static String preserveExplorationKey(Player player, String planetName) {
        return "beansPreserveExploration_" + player.getFaction() + "_" + planetName;
    }

    public static void clearPreserveExploration(Game game, Player player, String planetName) {
        game.removeStoredValue(preserveExplorationKey(player, planetName));
    }

    public static boolean consumePreserveExploration(Game game, Player player, String planetName) {
        String key = preserveExplorationKey(player, planetName);
        boolean preserveExploration = !game.getStoredValue(key).isEmpty();
        game.removeStoredValue(key);
        return preserveExploration;
    }

    public static void offerArcheologicalPreserve(Game game, Player player, String planetName, String trait) {
        Planet planet = game.getUnitHolderFromPlanet(planetName);
        if (planet == null
                || !player.getPlanets().contains(planetName)
                || !planet.getTokenList().contains("attachment_beanspreserve.png")) return;
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("explore.preserve.again")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .with("planet", Helper.getPlanetRepresentation(planetName, game))
                        .build(game),
                List.of(
                        Buttons.green(
                                player.factionButtonChecker() + "beansPreserve_" + planetName + "|" + trait,
                                Msg.of("common.actionMenu.use.button")
                                        .with("name", "Archeological Preserve")
                                        .build(game)),
                        Buttons.declineDeleteButtons(Lang.of(game))));
    }

    @ButtonHandler("beansPreserve_")
    public static void useArcheologicalPreserve(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring("beansPreserve_".length()).split("\\|", 2);
        if (parts.length != 2) return;
        Tile tile = game.getTileFromPlanet(parts[0]);
        Planet planet = game.getUnitHolderFromPlanet(parts[0]);
        if (tile == null
                || planet == null
                || !player.getPlanets().contains(parts[0])
                || !planet.getTokenList().contains("attachment_beanspreserve.png")) return;
        List<Button> payment = new ArrayList<>(ButtonHelper.getExhaustButtonsWithTG(game, player, "inf"));
        payment.add(Buttons.doneExhaustingPlanets(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", please spend 2 influence for _Archeological Preserve_.",
                payment);
        ButtonHelper.deleteMessage(event);
        game.setStoredValue(preserveExplorationKey(player, parts[0]), "true");
        String card = game.drawExplore(parts[1]);
        if (card == null) {
            clearPreserveExploration(game, player, parts[0]);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + ", there are no exploration cards available for _Archeological Preserve_.");
            return;
        }
        try {
            ExploreService.resolveExplore(
                    event,
                    card,
                    tile,
                    parts[0],
                    player.getRepresentation() + " drew an additional exploration card using _Archeological Preserve_.",
                    player,
                    game);
        } finally {
            clearPreserveExploration(game, player, parts[0]);
        }
    }
}
