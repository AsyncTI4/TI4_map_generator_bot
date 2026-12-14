package ti4.discord.interactions.buttons.handlers.combat;

import static org.apache.commons.lang3.StringUtils.capitalize;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import org.apache.commons.lang3.tuple.Pair;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.BombardmentAssignment;
import ti4.helpers.BombardmentAssignmentType;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ExploreHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.json.JsonMapperManager;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.combat.BombardmentService;
import ti4.service.combat.CombatRollService;
import ti4.service.combat.CombatRollType;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.TechEmojis;
import ti4.service.emoji.UnitEmojis;
import ti4.service.tactical.TacticalMessages;
import tools.jackson.core.type.TypeReference;

@UtilityClass
class BombardmentButtonHandler {

    @ButtonHandler("unassignBombardUnit_")
    public static void unassignBombardUnit(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        BombardmentAssignment buttonAssignment =
                BombardmentAssignment.decode(buttonID.replace("unassignBombardUnit_", ""));

        List<BombardmentAssignment> assignments = getAssignments(player, game);
        assignments.stream().filter(buttonAssignment::equals).findFirst().ifPresent(assignments::remove);
        saveAssignments(player, game, assignments);

        List<Button> buttons = getBombardmentAssignmentButtons(player, game);
        event.getMessage()
                .editMessage(getBombardmentSummary(player, game))
                .setComponents(ButtonHelper.turnButtonListIntoActionRowList(buttons))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("assignBombardUnit_")
    public static void assignBombardUnit(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        BombardmentAssignment buttonAssignment =
                BombardmentAssignment.decode(buttonID.replace("assignBombardUnit_", ""));
        List<BombardmentAssignment> assignments = getAssignments(player, game);
        assignments.add(buttonAssignment);
        saveAssignments(player, game, assignments);

        List<Button> buttons = getBombardmentAssignmentButtons(player, game);
        event.getMessage()
                .editMessage(getBombardmentSummary(player, game))
                .setComponents(ButtonHelper.turnButtonListIntoActionRowList(buttons))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("bombardConfirm_")
    public static void bombardConfirm(ButtonInteractionEvent event, Player player, Game game, String buttonID) {
        String pos = buttonID.split("_")[2];
        Tile tile = game.getTileByPosition(pos);
        if (tile.isScar(game)
                && !player.hasUnlockedBreakthrough("nivynbt")
                && !player.hasTech("tf-singularitypoint")
                && !player.hasTech("dsxinystar")) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    text(withPlayer(Msg.of("combat.bombard.inEntropicScar"), player), player, game));
            return;
        }
        if (BombardmentService.getBombardablePlanets(player, game, tile).isEmpty()) {
            Msg key = ButtonHelper.isLawInPlay(game, "conventions")
                    ? Msg.of("combat.bombard.noPlanetsConventions")
                    : Msg.of("combat.bombard.noPlanets");
            MessageHelper.sendMessageToChannel(event.getChannel(), text(withPlayer(key, player), player, game));
            return;
        }

        BombardmentService.autoAssignAllBombardmentToAPlanet(player, game, tile);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getChannel(),
                text(
                        withPlayer(Msg.of("combat.bombard.assigning"), player)
                                .with("summary", Arg.raw(getBombardmentSummary(player, game))),
                        player,
                        game),
                getBombardmentAssignmentButtons(player, game));
    }

    private static List<Button> getBombardmentAssignmentButtons(Player player, Game game) {
        List<Button> buttons = new ArrayList<>();
        Tile tile = game.getTileByPosition(game.getActiveSystem());
        if (tile == null) {
            return buttons;
        }
        SupportedLanguage lang = TacticalMessages.lang(player);
        Map<Pair<UnitModel, UnitHolder>, Integer> bombardUnits =
                CombatRollService.getUnitsInBombardment(tile, player, null);

        List<BombardmentAssignment> assignedUnits = JsonMapperManager.basic()
                .readValue(game.getStoredValue("assignedBombardment" + player.getFaction()), new TypeReference<>() {});
        Set<String> offered = new HashSet<>();
        for (Map.Entry<Pair<UnitModel, UnitHolder>, Integer> entry : bombardUnits.entrySet()) {

            UnitModel mod = entry.getKey().getKey();
            String sourceId = mod.getAsyncId();
            String unit = capitalize(mod.getBaseType());
            int totalUnits = entry.getValue();
            int totalGalvanized =
                    entry.getKey().getValue().getGalvanizedUnitCount(mod.getUnitType(), player.getColorID());
            int totalNormal = totalUnits - totalGalvanized;

            List<BombardmentAssignment> assignments = assignedUnits.stream()
                    .filter(a -> a.sourceId().contains(sourceId))
                    .toList();
            int assignedNormal = 0;
            int assignedGalvanized = 0;

            for (BombardmentAssignment assignment : assignments) {

                if (assignment.galvanized()) {
                    assignedGalvanized++;
                } else {
                    assignedNormal++;
                }

                if (offered.add(offerKey("unassign", assignment.galvanized(), unit, assignment.planet()))) {
                    Msg key = assignment.galvanized()
                            ? Msg.of("combat.bombard.unassignGalvanized.button")
                            : Msg.of("combat.bombard.unassign.button");
                    buttons.add(Buttons.red(
                            "unassignBombardUnit_" + assignment.encode(),
                            unitLabel(key, unit, assignment.planet(), game),
                            lang,
                            mod.getUnitEmoji()));
                }
            }

            int remainingNormal = totalNormal - assignedNormal;
            int remainingGalvanized = totalGalvanized - assignedGalvanized;

            if (remainingNormal > 0) {
                for (String planet : BombardmentService.getBombardablePlanets(player, game, tile)) {
                    BombardmentAssignment assignment =
                            new BombardmentAssignment(sourceId, planet, false, BombardmentAssignmentType.UNIT);

                    if (offered.add(offerKey("assign", false, unit, planet))) {
                        buttons.add(Buttons.green(
                                "assignBombardUnit_" + assignment.encode(),
                                unitLabel(Msg.of("combat.bombard.assign.button"), unit, planet, game),
                                lang,
                                mod.getUnitEmoji()));
                    }
                }
            }

            if (remainingGalvanized > 0) {
                for (String planet : BombardmentService.getBombardablePlanets(player, game, tile)) {
                    BombardmentAssignment assignment =
                            new BombardmentAssignment(sourceId, planet, true, BombardmentAssignmentType.UNIT);

                    if (offered.add(offerKey("assign", true, unit, planet))) {
                        buttons.add(Buttons.green(
                                "assignBombardUnit_" + assignment.encode(),
                                unitLabel(Msg.of("combat.bombard.assignGalvanized.button"), unit, planet, game),
                                lang,
                                mod.getUnitEmoji()));
                    }
                }
            }
        }
        if (player.hasTech("ps") || player.hasTech("absol_ps")) {
            if (assignedUnits.stream().anyMatch(u -> u.sourceId().contains("plasmascoring"))) {
                for (BombardmentAssignment assignedUnit : assignedUnits) {
                    if (assignedUnit.sourceId().contains("plasmascoring")) {
                        buttons.add(Buttons.red(
                                "unassignBombardUnit_" + assignedUnit.encode(),
                                planetLabel(
                                        Msg.of("combat.bombard.unassignPlasmaScoring.button"),
                                        assignedUnit.planet(),
                                        game),
                                lang,
                                TechEmojis.WarfareTech));
                    }
                }
            } else {
                for (String planet : BombardmentService.getBombardablePlanets(player, game, tile)) {
                    BombardmentAssignment assignedUnit =
                            new BombardmentAssignment("plasmascoring", planet, false, BombardmentAssignmentType.TECH);
                    buttons.add(Buttons.green(
                            "assignBombardUnit_" + assignedUnit.encode(),
                            planetLabel(Msg.of("combat.bombard.assignPlasmaScoring.button"), planet, game),
                            lang,
                            TechEmojis.WarfareTech));
                }
            }
        }
        if (game.playerHasLeaderUnlockedOrAlliance(player, "argentcommander") || player.hasTech("tf-zealous")) {
            if (assignedUnits.stream().anyMatch(u -> u.sourceId().contains("argentcommander"))) {
                for (BombardmentAssignment assignedUnit : assignedUnits) {
                    if (assignedUnit.sourceId().contains("argentcommander")) {
                        buttons.add(Buttons.red(
                                "unassignBombardUnit_" + assignedUnit.encode(),
                                planetLabel(
                                        Msg.of("combat.bombard.unassignArgentCommander.button"),
                                        assignedUnit.planet(),
                                        game),
                                lang,
                                FactionEmojis.Argent));
                    }
                }
            } else {
                for (String planet : BombardmentService.getBombardablePlanets(player, game, tile)) {
                    buttons.add(Buttons.green(
                            "assignBombardUnit_"
                                    + new BombardmentAssignment(
                                                    "argentcommander", planet, false, BombardmentAssignmentType.LEADER)
                                            .encode(),
                            planetLabel(Msg.of("combat.bombard.assignArgentCommander.button"), planet, game),
                            lang,
                            FactionEmojis.Argent));
                }
            }
        }
        buttons.add(Buttons.blue(
                "combatRoll_" + tile.getPosition() + "_space_" + CombatRollType.bombardment + "_deleteTheseButtons",
                Msg.of("combat.bombard.doneAssigning.button"),
                lang));
        return buttons;
    }

    private static String offerKey(String action, boolean galvanized, String unit, String planet) {
        return action + "|" + galvanized + "|" + unit + "|" + planet;
    }

    private static Msg unitLabel(Msg key, String unit, String planet, Game game) {
        return planetLabel(key, planet, game).with("unit", Arg.raw(unit));
    }

    private static Msg planetLabel(Msg key, String planet, Game game) {
        return key.with("planet", Arg.raw(Helper.getPlanetRepresentationNoResInf(planet, game)));
    }

    private static String getBombardmentSummary(Player player, Game game) {
        StringBuilder summary = new StringBuilder();
        List<BombardmentAssignment> assignedUnits = getAssignments(player, game);
        Tile tile = game.getTileByPosition(game.getActiveSystem());
        if (tile == null) {
            return summary.toString();
        }
        for (String planet : BombardmentService.getBombardablePlanets(player, game, tile)) {
            summary.append(text(
                            Msg.of("combat.bombard.summaryPlanet")
                                    .with("player", Arg.raw(player.fogSafeEmoji()))
                                    .with("planet", Arg.raw(Helper.getPlanetRepresentationNoResInf(planet, game))),
                            player,
                            game))
                    .append('\n');
            for (Player p2 : game.getRealAndEliminatedPlayers()) {
                if (p2 == player) {
                    continue;
                }
                if (FoWHelper.playerHasUnitsOnPlanet(p2, game.getUnitHolderFromPlanet(planet))) {
                    summary.append(text(
                                    Msg.of("combat.bombard.summaryDefender")
                                            .with("owner", Arg.raw(p2.fogSafeEmoji()))
                                            .with(
                                                    "units",
                                                    Arg.raw(
                                                            ExploreHelper
                                                                    .getUnitListEmojisOnPlanetForHazardousExplorePurposes(
                                                                            game,
                                                                            p2,
                                                                            planet,
                                                                            TacticalMessages.lang(player)))),
                                    player,
                                    game))
                            .append('\n');
                    break;
                }
            }

            for (BombardmentAssignment assignedUnit : assignedUnits) {
                if (assignedUnit.planet().equals(planet)) {
                    switch (assignedUnit.type()) {
                        case UNIT -> {
                            String asyncID = assignedUnit.sourceId();
                            UnitModel mod = player.getUnitFromAsyncID(asyncID);
                            summary.append("- ").append(mod.getUnitEmoji());
                            if (assignedUnit.galvanized()) {
                                summary.append(" " + UnitEmojis.Galvanized);
                            }
                            summary.append('\n');
                        }
                        case TECH -> {
                            if (assignedUnit.sourceId().contains("plasmascoring")) {
                                summary.append(text(Msg.of("combat.bombard.summaryPlasmaScoring"), player, game))
                                        .append('\n');
                            }
                        }
                        case LEADER -> {
                            if (assignedUnit.sourceId().contains("argentcommander")) {
                                summary.append(text(Msg.of("combat.bombard.summaryArgentCommander"), player, game))
                                        .append('\n');
                            }
                        }
                    }
                }
            }
        }
        return summary.toString();
    }

    private static Msg withPlayer(Msg key, Player player) {
        return key.with("player", Arg.player(player, PlayerForm.REPRESENTATION));
    }

    private static String text(Msg msg, Player player, Game game) {
        return TacticalMessages.render(msg, player, game);
    }

    private static List<BombardmentAssignment> getAssignments(Player player, Game game) {
        String json = game.getStoredValue("assignedBombardment" + player.getFaction());
        if (json == null || json.isBlank()) {
            return new ArrayList<>();
        }
        return JsonMapperManager.basic().readValue(json, new TypeReference<>() {});
    }

    private static void saveAssignments(Player player, Game game, List<BombardmentAssignment> assignments) {
        game.setStoredValue(
                "assignedBombardment" + player.getFaction(),
                JsonMapperManager.basic().writeValueAsString(assignments));
    }
}
