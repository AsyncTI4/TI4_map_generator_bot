package ti4.service.tech;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.ids.AutoAssignGroundHitsButtonIds;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.CombatMessageHelper;
import ti4.helpers.CombatModHelper;
import ti4.helpers.CombatTempModHelper;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.RegexHelper;
import ti4.helpers.StringHelper;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.NamedCombatModifierModel;
import ti4.model.PlanetTypeModel.PlanetType;
import ti4.model.UnitModel;
import ti4.model.enums.CombatMod.CombatModType;
import ti4.service.combat.CombatRollService;
import ti4.service.combat.CombatRollType;
import ti4.service.emoji.FactionEmojis;
import ti4.service.regex.RegexService;

@UtilityClass
public class BastionTechService {

    public String proxima() {
        return Mapper.getTech("proxima").getNameRepresentation();
    }

    public String helios() {
        return Mapper.getTech("helios2").getNameRepresentation();
    }

    public static void checkHeliosAttachment(Game game) {
        for (Tile tile : game.getTileMap().values()) {
            for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
                if (unitHolder instanceof Planet planet) {
                    if (planet.getTokenList().contains(Constants.HELIOS_ATTACHMENT_1))
                        planet.removeToken(Constants.HELIOS_ATTACHMENT_1);
                    if (planet.getTokenList().contains(Constants.HELIOS_ATTACHMENT_2))
                        planet.removeToken(Constants.HELIOS_ATTACHMENT_2);
                    for (Player player : game.getRealPlayers()) {

                        boolean hasSD = planet.getUnitCount(UnitType.Spacedock, player.getColorID()) > 0;
                        boolean hasHelios = player.hasUnit("bastion_spacedock");
                        boolean hasHeliosUpgrade =
                                player.hasUnit("bastion_spacedock2") || player.hasUnit("tf-heliosentity");

                        if (hasSD && hasHelios && !planet.getTokenList().contains(Constants.HELIOS_ATTACHMENT_1)) {
                            planet.addToken(Constants.HELIOS_ATTACHMENT_1);
                        } else if (hasSD
                                && hasHeliosUpgrade
                                && !planet.getTokenList().contains(Constants.HELIOS_ATTACHMENT_2)) {
                            planet.addToken(Constants.HELIOS_ATTACHMENT_2);
                        }
                    }
                }
            }
        }
    }

    public static void addProximaCombatButton(
            Game game, Player p1, Player p2, Tile tile, UnitHolder holder, List<Button> combatButtons) {
        if ((p1.hasTech("proxima") || (p2.hasTech("proxima")) && !game.isFowMode())) {
            String id = "resolveProxima_" + tile.getPosition() + "_" + holder.getName();
            String label = "Use Proxima Targeting VI On " + holder.getRepresentation(game);
            combatButtons.add(Buttons.red(id, label, FactionEmojis.Bastion));
        }
    }

    @ButtonHandler("resolveProxima_")
    public static void rollProxima(ButtonInteractionEvent event, Game game, Player p1, String buttonID) {
        String rx = "resolveProxima_" + RegexHelper.posRegex(game) + "_" + RegexHelper.unitHolderRegex(game, "planet");
        RegexService.runMatcher(rx, buttonID, matcher -> {
            Tile tile = game.getTileByPosition(matcher.group("pos"));
            if (tile == null) {
                RegexService.throwFailure("Tile at position `" + matcher.group("pos") + "` cannot be resolved");
                return;
            }

            Planet planet = tile.getUnitHolderFromPlanet(matcher.group("planet"));
            if (planet == null) {
                RegexService.throwFailure("Planet `" + matcher.group("planet")
                        + "` cannot be resolved for tile at position `" + matcher.group("pos") + "`");
                return;
            }
            if (planet.getPlanetTypes().contains(PlanetType.CULTURAL.toString())
                    && ButtonHelper.anyLawInPlay(game, "conventions", "absol_conventionswar")) {
                MessageHelper.sendMessageToEventChannel(
                        event,
                        Texts.getBean()
                                .render(
                                        Msg.of("tactical.bastionTech.cannotUseBombardmentAgainstBecause")
                                                .with("planet", String.valueOf(planet.getRepresentation(game))),
                                        Lang.of(game),
                                        game));
                return;
            }

            Player p2 = null;
            for (Player p : game.getRealPlayersNNeutral()) {
                if (p1.isPlayerMemberOfAlliance(p) || p1 == p) continue;
                if (FoWHelper.playerHasUnitsOnPlanet(p, planet)) {
                    p2 = p;
                    break;
                }
            }
            if (p2 == null) {
                MessageHelper.sendMessageToEventChannel(
                        event,
                        Texts.getBean()
                                .render(
                                        Msg.of("common.bastionTech.cannotUseBecauseThereNo")
                                                .with("proxima", String.valueOf(proxima()))
                                                .with("planet", String.valueOf(planet.getRepresentation(game))),
                                        Lang.of(game),
                                        game));
                return;
            }

            var units = CombatRollService.getProximaBombardUnit(p1);
            String planetN = planet.getName();
            game.setStoredValue("bombardmentTarget" + p1.getFaction(), planetN);
            for (Map.Entry<UnitModel, Integer> entry : units.entrySet()) {
                for (int x = 0; x < entry.getValue(); x++) {
                    String name = entry.getKey().getAsyncId() + "_" + x;

                    String assignedUnit = name + "_" + planetN;
                    game.setStoredValue(
                            "assignedBombardment" + p1.getFaction(),
                            game.getStoredValue("assignedBombardment" + p1.getFaction()) + assignedUnit + ";");
                }
            }
            if (p1.hasTech("ps") || p1.hasTech("absol_ps")) {
                game.setStoredValue(
                        "assignedBombardment" + p1.getFaction(),
                        game.getStoredValue("assignedBombardment" + p1.getFaction()) + "plasma_99_" + planetN + ";");
            }
            if (game.playerHasLeaderUnlockedOrAlliance(p1, "argentcommander")) {
                game.setStoredValue(
                        "assignedBombardment" + p1.getFaction(),
                        game.getStoredValue("assignedBombardment" + p1.getFaction()) + "argentcommander_99_" + planetN
                                + ";");
            }

            var rollMods = CombatModHelper.getModifiers(
                    p1,
                    p2,
                    units,
                    units,
                    tile.getTileModel(),
                    game,
                    CombatRollType.bombardment,
                    CombatModType.extra_rolls.toString());
            var flatMods = CombatModHelper.getModifiers(
                    p1,
                    p2,
                    units,
                    units,
                    tile.getTileModel(),
                    game,
                    CombatRollType.bombardment,
                    planet,
                    CombatModType.result_modifier.toString());

            // Temp modifiers (bunker)

            CombatTempModHelper.ensureValidTempMods(p1, tile.getTileModel(), planet);
            CombatTempModHelper.initializeNewTempMods(p1, tile.getTileModel(), planet);
            List<NamedCombatModifierModel> tempMods = new ArrayList<>();
            tempMods.addAll(CombatTempModHelper.buildCurrentRoundTempNamedModifiers(
                    p1, tile.getTileModel(), planet, false, CombatRollType.bombardment));
            tempMods.addAll(CombatTempModHelper.buildCurrentRoundTempNamedModifiers(
                    p2, tile.getTileModel(), planet, true, CombatRollType.bombardment));

            String message = CombatMessageHelper.displayCombatSummary(p1, tile, planet, CombatRollType.bombardment);
            CombatRollService.CombatRollResult roll = CombatRollService.rollForUnitsResult(
                    units, rollMods, flatMods, tempMods, p1, p2, game, CombatRollType.bombardment, event, tile, planet);
            message += roll.message();
            int h = roll.totalHits();
            if (message.endsWith(";\n")) {
                message = message.substring(0, message.length() - 2);
            }
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    message + "\nThe above result was rolled against " + p2.getRepresentationNoPing() + ".\n\n");
            if (h > 0) {
                String msg = p2.getRepresentationUnfogged() + ", you may auto-assign "
                        + StringHelper.pluralize(h, "hit") + ".";
                List<Button> buttons = new ArrayList<>();
                String factionChecker = "FFCC_" + p2.getFaction() + "_";
                buttons.add(Buttons.green(
                        factionChecker + AutoAssignGroundHitsButtonIds.format(planetN, h),
                        "Auto-Assign Hit" + (h == 1 ? "" : "s")));
                buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), msg, buttons);
            }
            message = CombatMessageHelper.displayCombatSummary(p1, tile, planet, CombatRollType.bombardment);
            roll = CombatRollService.rollForUnitsResult(
                    units, rollMods, flatMods, tempMods, p1, p1, game, CombatRollType.bombardment, event, tile, planet);
            message += roll.message();
            h = roll.totalHits();
            if (message.endsWith(";\n")) {
                message = message.substring(0, message.length() - 2);
            }
            if (p1.hasTech("tf-proxima") && h > 0) {
                message += "\n_Proxima Targeting VI_ canceled 1 hit automatically.";
                h--;
            } else {
                if (planet.getGalvanizedUnitCount(p1.getColorID()) > 0 && h > 0) {
                    int oldH = h;
                    h = Math.max(0, h - planet.getGalvanizedUnitCount(p1.getColorID()));
                    message += "\n_Proxima Targeting VI_ canceled " + StringHelper.pluralize(oldH - h, "hit")
                            + " automatically.";
                }
            }
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    message + "\nThe above result was rolled against " + p1.getRepresentationNoPing() + ".\n\n");
            if (h > 0) {
                String msg = p1.getRepresentationUnfogged() + ", you may autoassign " + StringHelper.pluralize(h, "hit")
                        + ".";
                List<Button> buttons = new ArrayList<>();
                String factionChecker = "FFCC_" + p1.getFaction() + "_";
                buttons.add(Buttons.green(
                        factionChecker + AutoAssignGroundHitsButtonIds.format(planetN, h),
                        "Auto-Assign Hit" + (h == 1 ? "" : "s")));
                buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), msg, buttons);
            }
        });
    }
}
