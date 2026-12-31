package ti4.service.tactical;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.actioncards.bluereverie.FrameShiftBrActionCardHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.bluereverie.PirateHordeBrActionCardHandler;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.nivyn.NivynPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.olradin.OlradinUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.bloom.BloomTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.crystellum.CrystellumTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.dream.DreamAbilitiesHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.dream.DreamFactionTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.iron.IronSalvageRelicHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.migo.MigoTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.natau.NatauAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.natau.NatauPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumPrimordialTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.morpha.HydromorphicCardHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thrones.ThronesLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.arvaxi.ArvaxiBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.planet.IxthLegendaryButtonHandler;
import ti4.discord.interactions.buttons.handlers.relics.bluereverie.BlueReverieArtifactRelicHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.BeansMonumentHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TheodisiMonumentsHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperTacticalAction;
import ti4.helpers.CheckDistanceHelper;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitState;
import ti4.helpers.Units.UnitType;
import ti4.helpers.bluereverie.BlueReverieTechHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.fow.FOWPlusService;
import ti4.service.fow.GMService;
import ti4.service.leader.agent.modules.homebrew.beans.DreamAgent;
import ti4.service.planet.AsgardLegendaryService;
import ti4.service.relic.AlluringThroneService;
import ti4.service.tactical.movement.RealityFieldImpactorService;

@UtilityClass
public class TacticalActionOutputService {

    public void refreshButtonsAndMessageForChoosingTile(ButtonInteractionEvent event, Game game, Player player) {
        refreshButtonsAndMessageForChoosingTile(event, game, player, 1);
    }

    public void refreshButtonsAndMessageForChoosingTile(
            ButtonInteractionEvent event, Game game, Player player, int page) {
        String message = buildMessageForTacticalAction(game, player);
        List<Button> systemButtons = TacticalActionService.getTilesToMoveFrom(player, game, event);
        if (event == null) {
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, systemButtons);
        } else if (systemButtons.size() <= 25) {
            MessageHelper.editMessageWithButtons(event, message, systemButtons);
        } else {
            MessageHelper.editMessageWithActionRowsAndFiles(
                    event,
                    message,
                    Buttons.paginateButtons(
                            getTileButtons(systemButtons),
                            getControlButtons(systemButtons),
                            page,
                            player.factionButtonChecker() + "moveFromTilePage",
                            Lang.of(game)),
                    List.of());
        }
    }

    private List<Button> getTileButtons(List<Button> buttons) {
        return buttons.stream()
                .filter(TacticalActionOutputService::isTileButton)
                .toList();
    }

    private List<Button> getControlButtons(List<Button> buttons) {
        return buttons.stream().filter(button -> !isTileButton(button)).toList();
    }

    private boolean isTileButton(Button button) {
        return button.getCustomId() != null && button.getCustomId().contains("tacticalMoveFrom_");
    }

    public void refreshButtonsAndMessageForTile(
            ButtonInteractionEvent event, Game game, Player player, Tile tile, String moveOrRemove) {
        String message = buildMessageForSingleSystem(game, player, tile);
        List<Button> systemButtons =
                ButtonHelperTacticalAction.getButtonsForAllUnitsInSystem(player, game, tile, moveOrRemove);
        if (event == null) {
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, systemButtons);
        } else {
            MessageHelper.editMessageWithButtons(event, message, systemButtons);
        }
    }

    private Set<String> positionsMovedFrom(Game game) {
        return game.getTacticalActionDisplacement().keySet().stream()
                .map(uhKey -> uhKey.split("-")[0])
                .filter(pos -> game.getTileByPosition(pos) != null)
                .collect(Collectors.toSet());
    }

    private List<String> summariesPerSystem(Game game, Player player, Set<String> positions, boolean condensed) {
        List<String> summaries = new ArrayList<>(positions.stream()
                .map(game::getTileByPosition)
                .map(tile -> buildMessageForSingleSystem(game, player, tile, condensed, false))
                .toList());
        String remainder = buildShortSummary(game, player, positions);
        if (remainder != null) summaries.add(remainder);
        return summaries;
    }

    private String buildMessageForTacticalAction(Game game, Player player) {
        Tile activeSystem = getActiveSystem(game);
        StringBuilder sb =
                new StringBuilder(TacticalMessages.summaryHeader(activeSystem.getRepresentationForButtons(game, player))
                        .build(player));
        appendAtharalCrusadesReminder(sb, player);
        sb.append("\n\n");

        Set<String> positions = positionsMovedFrom(game);
        List<String> summaries = summariesPerSystem(game, player, positions, false);
        sb.append(String.join("\n\n", summaries));
        if (sb.length() > 1950) return buildCondensedMessageForTacticalAction(game, player);
        return sb.toString();
    }

    private String buildCondensedMessageForTacticalAction(Game game, Player player) {
        Tile activeSystem = getActiveSystem(game);
        StringBuilder sb =
                new StringBuilder(TacticalMessages.summaryHeader(activeSystem.getRepresentationForButtons(game, player))
                        .build(player));
        appendAtharalCrusadesReminder(sb, player);
        sb.append("\n\n");

        Set<String> positions = positionsMovedFrom(game);
        List<String> summaries = summariesPerSystem(game, player, positions, true);
        sb.append(String.join("\n\n", summaries));
        return sb.toString();
    }

    public String buildMessageForSingleSystem(Game game, Player player, Tile tile) {
        return buildMessageForSingleSystem(game, player, tile, false, true);
    }

    private String buildMessageForSingleSystem(
            Game game, Player player, Tile tile, boolean condensed, boolean inclSummary) {
        int distance = CheckDistanceHelper.getDistanceBetweenTwoTiles(
                game, player, tile.getPosition(), game.getActiveSystem(), true);
        int riftDistance = CheckDistanceHelper.getDistanceBetweenTwoTiles(
                game, player, tile.getPosition(), game.getActiveSystem(), false);

        Tile activeTile = game.getTileByPosition(game.getActiveSystem());
        if (player.hasTech("scc") && tile.containsPlayersUnits(player) && activeTile.containsPlayersUnits(player)) {
            distance = riftDistance = 1;
        }
        if (player.hasTech("scc_br")
                && tile.containsPlayersUnits(player)
                && activeTile.containsPlayersUnits(player)
                && !FoWHelper.otherPlayersHaveUnitsInSystem(player, tile, game)
                && !FoWHelper.otherPlayersHaveUnitsInSystem(player, activeTile, game)) {
            distance = riftDistance = 1;
        }

        var displaced = game.getTacticalActionDisplacement();
        Set<UnitKey> movingUnitsFromTile = displaced.entrySet().stream()
                .filter(entry -> entry.getKey().startsWith(tile.getPosition() + "-"))
                .map(Entry::getValue)
                .filter(Objects::nonNull)
                .flatMap(f -> f.entrySet().stream())
                .filter(e -> e.getValue() != null && !e.getValue().isEmpty())
                .map(Entry::getKey)
                .collect(Collectors.toSet());

        SupportedLanguage lang = Lang.of(player);
        StringBuilder summary =
                new StringBuilder(TacticalMessages.fromSystem(tile.getRepresentationForButtons(game, player), condensed)
                        .build(lang));
        if (distance < 95) {
            summary.append(TacticalMessages.distance(distance, condensed).build(lang))
                    .append('\n');
        } else {
            summary.append(Msg.of("tactical.summary.noLegalPath").build(lang)).append('\n');
        }
        if (inclSummary && player.hasTech("resargb")) {
            summary.append(Msg.of("tactical.summary.atharalCrusades").build(lang))
                    .append('\n');
        }
        if (movingUnitsFromTile.isEmpty()) {
            if (condensed) return null;
            return summary + Msg.of("tactical.summary.nothing").build(lang);
        }

        List<String> lines = new ArrayList<>();
        for (UnitHolder uh : tile.getUnitHolders().values()) {
            String uhKey = tile.getPosition() + "-" + uh.getName();
            if (!displaced.containsKey(uhKey)) continue;

            Map<UnitKey, List<Integer>> unitMap = displaced.get(uhKey);
            if (unitMap == null) {
                displaced.remove(uhKey);
                continue;
            }

            for (UnitKey key : new HashSet<>(unitMap.keySet())) {
                if (unitMap.get(key) == null) {
                    unitMap.remove(key);
                    continue;
                }

                List<Integer> states = unitMap.get(key);
                if (condensed) {
                    int amt = states.stream().mapToInt(Integer::intValue).sum();
                    String unitStr = key.unitEmoji().emojiString().repeat(amt);
                    if (amt > 2) unitStr = amt + "x " + key.unitEmoji();
                    lines.add(unitStr);
                    continue;
                }
                String allyColor = key.getColor().equalsIgnoreCase(player.getColor()) ? null : key.getColor();
                for (UnitState state : UnitState.values()) {
                    int amt = UnitHolder.getUnitStateCount(states, state);
                    if (amt == 0) continue;

                    String stateStr = (state == UnitState.none) ? "" : " " + state.stateEmoji();
                    String planet = uh instanceof Planet p ? p.getRepresentation(game) : null;
                    String unitMoveStr = TacticalMessages.moved(
                                    amt, allyColor, stateStr, String.valueOf(key.unitEmoji()), planet)
                            .build(lang);

                    String distanceStr =
                            validateMoveValue(game, player, tile, key, movingUnitsFromTile, distance, riftDistance);
                    unitMoveStr += distanceStr;
                    lines.add(unitMoveStr);
                }
            }
        }
        if (condensed) {
            summary.append(String.join(", ", lines));
            return summary.toString();
        }
        summary.append(String.join("\n", lines));
        String powerWordWishMoveNote = ArcanumBreakthroughHandler.getPowerWordWishMoveNote(game, player, tile);
        if (!powerWordWishMoveNote.isEmpty()) summary.append('\n').append(powerWordWishMoveNote);
        String resonanceDriveMoveNote = CrystellumTechHandler.getResonanceDriveMoveNote(game, player);
        if (!resonanceDriveMoveNote.isEmpty()) summary.append('\n').append(resonanceDriveMoveNote);
        String extraSummary = buildShortSummary(game, player, Set.of(tile.getPosition()));
        if (extraSummary != null && inclSummary) summary.append('\n').append(extraSummary);
        return summary.toString();
    }

    private void appendAtharalCrusadesReminder(StringBuilder message, Player player) {
        if (player.hasTech("resargb")) {
            message.append('\n')
                    .append(Msg.of("tactical.summary.atharalCrusades").build(player));
        }
    }

    private String buildShortSummary(Game game, Player player, Set<String> excludeTiles) {
        Map<UnitKey, Integer> quantities = new HashMap<>();
        for (var entry : game.getTacticalActionDisplacement().entrySet()) {
            String pos = entry.getKey().split("-")[0];
            if (excludeTiles.contains(pos)) continue;
            for (var unitEntry : entry.getValue().entrySet()) {
                int amt = unitEntry.getValue().stream().mapToInt(a -> a).sum();
                UnitKey key = unitEntry.getKey();
                quantities.put(key, quantities.getOrDefault(key, 0) + amt);
            }
        }
        List<String> units = new ArrayList<>();
        for (Entry<UnitKey, Integer> entry : quantities.entrySet()) {
            UnitKey key = entry.getKey();
            int amt = entry.getValue();
            String unitStr = key.unitEmoji().emojiString().repeat(amt);
            if (amt > 2) unitStr = amt + "x " + key.unitEmoji();
            units.add(unitStr);
        }
        if (units.isEmpty()) return null;
        return TacticalMessages.fromElsewhere(String.join(", ", units)).build(player);
    }

    private String validateMoveValue(
            Game game,
            Player player,
            Tile tile,
            UnitKey unit,
            Set<UnitKey> allMovingUnits,
            int distance,
            int riftDistance) {
        int moveValue = getUnitMoveValue(game, player, tile, unit, allMovingUnits);
        if (moveValue == 0) return "";

        StringBuilder output = new StringBuilder();
        int maxBonus = 0;
        boolean planeShiftIgnoresAnomalies = ArcanumPrimordialTechHandler.planeShiftIgnoresAnomalies(game, player);
        boolean bifrostBridgeIgnoresAnomalies = AsgardLegendaryService.isBifrostBridgeActive(game, player);
        boolean carrierIgnoresAnomalies =
                IronSalvageRelicHandler.carrierIgnoresAnomalies(game, player, unit.unitType());
        boolean chainedIgnoresAnomalies = NatauAbilityHandler.chainedIgnoresAnomalies(player, unit);
        boolean ruptureIgnoresAnomalies = NatauPromissoryHandler.ignoresAnomalies(player);
        boolean nivynGuidanceIgnoresAnomalies = NivynPromissoryHandler.ignoresAnomalies(player);
        boolean alluringThroneIgnoresAnomalies = unit.unitType() == UnitType.Flagship
                && AlluringThroneService.illustrionFlagshipIgnoresAnomalies(game, player, tile);
        boolean ignoresAnomalies = planeShiftIgnoresAnomalies
                || bifrostBridgeIgnoresAnomalies
                || carrierIgnoresAnomalies
                || chainedIgnoresAnomalies
                || ruptureIgnoresAnomalies
                || nivynGuidanceIgnoresAnomalies
                || alluringThroneIgnoresAnomalies;
        if (distance > moveValue && distance < 90 && !game.isL1Hero()) {
            String bonus = "none";
            boolean tempestaAvailable = canApplyTempestaMoveBonus(game, player);
            if (tempestaAvailable) {
                maxBonus++;
            }
            if (player.hasTech("gd")) {
                maxBonus++;
                bonus = tempestaAvailable ? "possibleGravityDriveOrTempesta" : "possibleGravityDrive";
            } else if (BlueReverieTechHelper.consumeGravityDriveBonus(game, player)) {
                maxBonus++;
                bonus = "usedGravityDrive";
            } else if (tempestaAvailable) {
                bonus = "possibleTempesta";
            } else if (!player.hasTech("gd_br") && !game.isTwilightsFallMode()) {
                bonus = "missingGravityDrive";
            }
            output.append(
                    TacticalMessages.exceedsMove(distance, moveValue, bonus).build(player));
            String cyclotronTilePosition = game.getStoredValue("dihmohnCyclotron_" + player.getFaction());
            if (!cyclotronTilePosition.isEmpty()) {
                Tile cyclotronTile = game.getTileByPosition(cyclotronTilePosition);
                if (cyclotronTile != null) {
                    output.append(" "
                            + Msg.of("tactical.modifier.cyclotron")
                                    .with("system", cyclotronTile.getRepresentation(Lang.of(game)))
                                    .build(game));
                }
            }
            if (player.hasUnit("tk-voidcarver")) {
                maxBonus++;
                output.append(" " + Msg.of("tactical.modifier.void").build(game));
            }
            if (player.hasUnit("tk-dissident") && unit.unitType() == UnitType.Dreadnought) {
                for (Player p2 : game.getRealPlayers()) {
                    if (!tile.containsPlayersUnits(p2)) continue;
                    if (player.getTotalVictoryPoints() < p2.getTotalVictoryPoints()) {
                        maxBonus++;
                        output.append(
                                " " + Msg.of("tactical.modifier.dissident").build(game));
                    }
                }
            }
            if (player.hasUnlockedBreakthrough("winnubt")
                    && game.getTileByPosition(game.getActiveSystem()).hasLegendary()) {
                maxBonus++;
                output.append(Msg.of("tactical.summary.imperator").build(player));
            }
            if (player.getTechs().contains("dsgledb")) {
                maxBonus++;
                output.append(" " + Msg.of("tactical.modifier.lightning").build(game));
            }
            if (riftDistance < distance) {
                if (ignoresAnomalies) {
                    output.append(
                            nivynGuidanceIgnoresAnomalies
                                    ? " _Nivyn Guidance_ ignores the gravity rift."
                                    : planeShiftIgnoresAnomalies
                                            ? " "
                                                    + Msg.of("tactical.modifier.plane")
                                                            .build(game)
                                            : bifrostBridgeIgnoresAnomalies
                                                    ? " "
                                                            + Msg.of("tactical.modifier.bridge")
                                                                    .build(game)
                                                    : carrierIgnoresAnomalies
                                                            ? " "
                                                                    + Msg.of("tactical.modifier.salvage")
                                                                            .build(game)
                                                            : chainedIgnoresAnomalies
                                                                    ? " "
                                                                            + Msg.of("tactical.modifier.chained")
                                                                                    .build(game)
                                                                    : " "
                                                                            + Msg.of("tactical.modifier.throne")
                                                                                    .build(game));
                } else {
                    // Don't automatically count rifts, allowing the player to verify the chosen path.
                    output.append(TacticalMessages.gravityRifts(distance - riftDistance)
                            .build(player));
                    if (player.hasRelic("circletofthevoid")) {
                        output.append(" " + Msg.of("tactical.modifier.circlet").build(game));
                    }
                    if (game.playerHasLeaderUnlockedOrAlliance(player, "thronescommander")) {
                        output.append(" " + Msg.of("tactical.modifier.veythros").build(game));
                    }
                    game.setStoredValue("possiblyUsedRift", "yes");
                }
            }
            output.append(IxthLegendaryButtonHandler.getOrbitalSlingshotReminder(player, tile));
            if (player.hasTech("bedreamneg") && DreamFactionTechHandler.getsNonEuclideanMoveBonus(game, player, tile)) {
                output.append(" " + Msg.of("tactical.modifier.nexus").build(game));
            }
            if (player.hasPlanet("gyraxis")
                    && player.getExhaustedPlanetsAbilities().contains("gyraxis")
                    && "yes".contains(game.getStoredValue("gyraxisActive"))) {
                output.append(Msg.of("tactical.modifier.gyraxis").build(game));
            }
        }
        if (player.hasUnit("scrapyard_flagship")
                && ButtonHelper.doesPlayerHaveFSHere("scrapyard_flagship", player, tile)) {
            output.append(" " + Msg.of("tactical.modifier.jump").build(game));
        }
        UnitModel unitModel = player.getUnitFromUnitKey(unit);
        if (unitModel != null
                && unitModel.getIsShip()
                && unit.unitType() != UnitType.Flagship
                && player.unitBelongsToPlayer(unit)
                && OlradinUnitHandler.rallypointIsMoving(game, player)) {
            output.append(" (+1 move from _Rallypoint_.)");
        }
        if (unitModel != null
                && unitModel.getIsShip()
                && MigoTechHandler.hasLaghMetalAttractorsMovementBonus(game, player)) {
            output.append(" " + Msg.of("tactical.modifier.metal").build(game));
        }
        if (unitModel != null
                && unitModel.getIsShip()
                && player.hasAbility("sacred_passage")
                && isSacredPassageOrigin(game, player, tile)) {
            output.append(" " + Msg.of("tactical.modifier.passage").build(game));
        }
        if (unitModel != null
                && "bloom_cruiser2".equals(unitModel.getId())
                && BloomTechHandler.canZygomyceteIIMoveThroughShips(game, player)) {
            distance = CheckDistanceHelper.getDistanceIgnoringOtherShips(
                    game, player, tile.getPosition(), game.getActiveSystem(), true);
            riftDistance = CheckDistanceHelper.getDistanceIgnoringOtherShips(
                    game, player, tile.getPosition(), game.getActiveSystem(), false);
            output.append(" " + Msg.of("tactical.modifier.zygo").build(game));
        }
        if (unitModel != null && "qhet_cruiser2".equals(unitModel.getId())) {
            int battlecruiserDistance = CheckDistanceHelper.getDistanceIgnoringOtherShips(
                    game, player, tile.getPosition(), game.getActiveSystem(), true);
            output.append(" "
                    + Msg.of("tactical.modifier.distance")
                            .with("distance", battlecruiserDistance)
                            .build(game));
        }
        if (player.getFaction().equals(game.getStoredValue("hearthcallMoveBonus"))) {
            output.append(" " + Msg.of("tactical.modifier.beacon").build(game));
        }
        if ((distance > (moveValue + maxBonus)) && game.isFowMode()) {
            GMService.logPlayerActivity(game, player, output.toString());
        }
        if (distance > 90 && player.hasAbility("sundered")) {
            output.append(" " + Msg.of("tactical.modifier.sundered").build(game));
        }
        if (riftDistance < distance && !ignoresAnomalies) {
            game.setStoredValue("possiblyUsedRift", "yes");
        }
        if (player.hasAbility("celestial_guides")) {
            game.setStoredValue("possiblyUsedRift", "");
        }
        return output.toString();
    }

    private boolean canApplyTempestaMoveBonus(Game game, Player player) {
        if (!player.hasPlanet("tempesta")) return false;
        return !player.getExhaustedPlanetsAbilities().contains("tempesta")
                || player.getFaction().equals(game.getStoredValue("tempestaUsed"));
    }

    int getUnitMoveValue(Game game, Player player, Tile tile, UnitKey unit, Set<UnitKey> allMovingUnits) {
        int ownMoveValue = getUnitMoveValueBeforeGravleash(game, player, tile, unit, allMovingUnits);
        if (ownMoveValue == 0 || !isRaisedByGravleash(player, unit)) return ownMoveValue;
        return Math.max(ownMoveValue, gravleashPace(game, player, tile, allMovingUnits));
    }

    private boolean isRaisedByGravleash(Player player, UnitKey unit) {
        return player.hasUnlockedBreakthrough("letnevbt")
                && unit.unitType() != UnitType.Fighter
                && isOwnShip(player, unit);
    }

    private int gravleashPace(Game game, Player player, Tile tile, Set<UnitKey> allMovingUnits) {
        if (allMovingUnits == null) return 0;
        return allMovingUnits.stream()
                .filter(key -> isOwnShip(player, key))
                .mapToInt(key -> getUnitMoveValueBeforeGravleash(game, player, tile, key, allMovingUnits))
                .max()
                .orElse(0);
    }

    private boolean isOwnShip(Player player, UnitKey unit) {
        UnitModel model = player.getPriorityUnitByAsyncID(unit.asyncID(), null);
        return model != null && model.getIsShip() && player.unitBelongsToPlayer(unit);
    }

    private int getUnitMoveValueBeforeGravleash(
            Game game, Player player, Tile tile, UnitKey unit, Set<UnitKey> allMovingUnits) {

        UnitModel model = player.getPriorityUnitByAsyncID(unit.asyncID(), null);
        // player.getUnitFromUnitKey(unit);
        if (model == null) {
            return 0;
        }

        boolean movingFromHome = tile == player.getHomeSystemTile();
        boolean tileHasWormhole = FoWHelper.doesTileHaveAlphaOrBeta(game, tile.getPosition());
        if (game.isTwilightsFallMode()) {
            tileHasWormhole = FoWHelper.doesTileHaveWHs(game, tile.getPosition());
        }
        Tile activeSystem = getActiveSystem(game);
        // Calculate base move value (pretty easy)
        int baseMoveValue = model.getMoveValue();
        if (baseMoveValue == 0) return 0;
        if (model.getIsShip() && BlueReverieArtifactRelicHandler.hasUnknownArtifactMoveRestriction(game, player)) {
            baseMoveValue = 1;
        }
        if (tile.isNebula(game)
                && !RealityFieldImpactorService.nullifies(game, tile)
                && !DreamAbilitiesHandler.ignoresNebula(player, game, tile)
                && !DreamAgent.playerIgnoresAnomaly(game, player, tile)
                && !NatauAbilityHandler.commanderIgnoresAnomaly(game, player, tile, "nebula")
                && !NatauPromissoryHandler.ignoresAnomalies(player)
                && !NivynPromissoryHandler.ignoresAnomalies(player)
                && !BeansMonumentHandler.playerIgnoresNatauMonumentAnomaly(game, player, tile)
                && !TheodisiMonumentsHandler.ignoresThroneAnomalies(game, player, tile)
                && !player.hasAbility("voidborn")
                && !player.hasTech("absol_amd")
                && !player.getRelics().contains("circletofthevoid")
                && !ThronesLeadersHandler.veythrosIgnoresAnomalies(game, player)
                && !NatauAbilityHandler.chainedIgnoresAnomalies(player, unit)
                && !(unit.unitType() == UnitType.Flagship
                        && AlluringThroneService.illustrionFlagshipIgnoresAnomalies(game, player, tile))
                && !IronSalvageRelicHandler.carrierIgnoresAnomalies(game, player, unit.unitType())
                && !ArcanumPrimordialTechHandler.planeShiftIgnoresAnomalies(game, player)
                && !IxthLegendaryButtonHandler.ignoresHoraceAnomaly(game, player, tile)) {
            baseMoveValue = 1;
        }
        if (model.getIsShip() && PirateHordeBrActionCardHandler.isActive(game, player)) {
            baseMoveValue *= 2;
        }
        if (model.getIsShip() && HydromorphicCardHandler.hasRiptideRush(game, player)) {
            baseMoveValue++;
        }
        // Calculate bonus move value
        int bonusMoveValue = 0;
        if (model.getIsShip()
                && unit.unitType() != UnitType.Flagship
                && player.unitBelongsToPlayer(unit)
                && OlradinUnitHandler.rallypointIsMoving(game, player)) {
            bonusMoveValue++;
        }
        if (model.getIsShip() && MigoTechHandler.hasLaghMetalAttractorsMovementBonus(game, player)) {
            bonusMoveValue++;
        }

        boolean tileHasBreach = tile.getSpaceUnitHolder().getTokenList().contains(Constants.TOKEN_BREACH_ACTIVE);

        if (player.hasTech("as") && FoWHelper.isTileAdjacentToAnAnomaly(game, game.getActiveSystem(), player)) {
            bonusMoveValue++;
        }
        if (player.hasUnit("tf-echoofascension") && model.getUnitType() == UnitType.Flagship) {
            bonusMoveValue++;
        }
        if (ArvaxiBreakthroughHandler.hasEngineAttached(game)) {
            bonusMoveValue += ArvaxiBreakthroughHandler.getMoveMod(game, player, model);
        }
        if (player.hasAbility("slipstream") && (tileHasWormhole || (movingFromHome && !game.isTwilightsFallMode()))) {
            bonusMoveValue++;
        }
        if (player.hasTech("bedreamneg") && DreamFactionTechHandler.getsNonEuclideanMoveBonus(game, player, tile)) {
            bonusMoveValue++;
        }
        if (game.isCallOfTheVoidMode() && activeSystem.isFracture()) {
            bonusMoveValue++;
        }

        if (player.hasUnlockedBreakthrough("cabalbt") && tile.isFracture()) {
            bonusMoveValue++;
        }

        if (player.hasTech("tf-planesplitter") && tile.isFracture()) {
            bonusMoveValue++;
        }

        if (model.getIsShip() && FrameShiftBrActionCardHandler.isActive(game, player) && tile.isFracture()) {
            bonusMoveValue++;
        }

        if (player.hasUnlockedBreakthrough("crimsonbt") && (tileHasBreach || movingFromHome)) {
            bonusMoveValue++;
        }

        if ((player.hasAbility("song_of_something")
                        || player.hasAbility("echo_of_divergence")
                        || player.hasAbility("echo_of_sacrifice"))
                && movingFromHome) {
            bonusMoveValue++;
        }
        if (!game.getStoredValue("crucibleBoost").isEmpty()) {
            bonusMoveValue += 1;
        }
        if (!game.getStoredValue("flankspeedBoost").isEmpty()) {
            bonusMoveValue += 1;
            if (game.isWildWildGalaxyMode()) {
                bonusMoveValue += 1;
            }
        }
        if (!game.getStoredValue("baldrickGDboost").isEmpty()) {
            bonusMoveValue += 1;
        }
        for (UnitHolder uhPlanet : activeSystem.getPlanetUnitHolders()) {
            if (player.getPlanets().contains(uhPlanet.getName())) {
                continue;
            }
            for (String attachment : uhPlanet.getTokenList()) {
                if (attachment.contains("sigma_weirdway")) {
                    bonusMoveValue -= 1;
                    break;
                }
            }
        }
        if (player.hasUnit("scrapyard_flagship")
                && ButtonHelper.doesPlayerHaveFSHere("scrapyard_flagship", player, tile)) {
            bonusMoveValue += 1;
        }
        Player nokarPlayer = Helper.getPlayerFromAbility(game, "desperados_br");
        if (nokarPlayer != null
                && nokarPlayer.hasAbility("desperados_br")
                && nokarPlayer != player
                && model.getUnitType() == UnitType.Destroyer) {
            baseMoveValue++;
        }
        if (player.hasAbility("desperados")
                && game.getActivePlayer() != player
                && model.getUnitType() == UnitType.Destroyer) {
            baseMoveValue++;
        }
        if (model.getIsShip() && player.hasAbility("sacred_passage") && isSacredPassageOrigin(game, player, tile)) {
            bonusMoveValue++;
        }
        if (player.getFaction().equals(game.getStoredValue("hearthcallMoveBonus"))) {
            bonusMoveValue++;
        }

        return baseMoveValue + bonusMoveValue;
    }

    private boolean isSacredPassageOrigin(Game game, Player player, Tile tile) {
        return tile.isAnomaly(game, player);
    }

    private Tile getActiveSystem(Game game) {
        return FOWPlusService.isVoid(game, game.getActiveSystem())
                ? FOWPlusService.voidTile(game.getActiveSystem())
                : game.getTileByPosition(game.getActiveSystem());
    }
}
