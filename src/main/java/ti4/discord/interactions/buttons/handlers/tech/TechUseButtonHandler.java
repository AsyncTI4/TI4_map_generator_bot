package ti4.discord.interactions.buttons.handlers.tech;

import static org.apache.commons.lang3.StringUtils.*;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.RandomHelper;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.FactionModel;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.TechEmojis;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.RemoveUnitService;
import ti4.settings.users.UserSettingsManager;

@UtilityClass
class TechUseButtonHandler {

    @ButtonHandler("useTech_")
    public static void useTech(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String tech = buttonID.replace("useTech_", "");
        TechnologyModel techModel = Mapper.getTech(tech);
        if (!"st".equalsIgnoreCase(tech)) {
            String useMessage = Msg.of("tech.techUse.used")
                    .withPlayer(player, PlayerForm.REPRESENTATION)
                    .with("tech", techModel.getRepresentation(false, Lang.of(game)))
                    .build(game);
            if (game.isShowFullComponentTextEmbeds()) {
                MessageHelper.sendMessageToChannelWithEmbed(
                        event.getMessageChannel(),
                        useMessage,
                        techModel.getRepresentationEmbed(false, false, Lang.of(game)));
            } else {
                MessageHelper.sendMessageToChannel(event.getMessageChannel(), useMessage);
            }
        }
        switch (tech) {
            case "st" -> { // Sarween Tools
                player.addSpentThing("sarween");
                String exhaustedMessage = Helper.buildSpentThingsMessage(player, game, "res");
                ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event, false);
                player.setSarweenCounter(player.getSarweenCounter() + 1);
                int result = RandomHelper.current().nextInt(0, 5);
                var userSettings = UserSettingsManager.get(player.getUserID());
                boolean startsWithSarween = false;
                FactionModel fmod = Mapper.getFaction(player.getFaction());
                if (fmod != null
                        && fmod.getStartingTech() != null
                        && fmod.getStartingTech().contains("st")) {
                    startsWithSarween = true;
                }
                Msg quip = userSettings.isPrefersSarweenMsg() && !startsWithSarween
                        ? sarweenQuip(player.getSarweenCounter(), result)
                        : Msg.EMPTY;
                String msg = Msg.of("tech.techUse.sarween.saved")
                        .with("faction", player.getFactionEmoji())
                        .with("count", player.getSarweenCounter())
                        .with("quip", quip)
                        .build(game);
                MessageHelper.sendMessageToChannel(event.getChannel(), msg);
                event.getMessage().editMessage(exhaustedMessage).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case "tf-sledfactories" -> { // Sarween Tools
                player.addSpentThing("sledfactories");
                String exhaustedMessage = Helper.buildSpentThingsMessage(player, game, "res");
                ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event, false);

                event.getMessage().editMessage(exhaustedMessage).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case "tf-industrialjuggernaut" -> {
                List<Button> buttons = new ArrayList<>();
                for (Tile tile : ButtonHelper.getTilesOfPlayersSpecificUnits(game, player, UnitType.Spacedock)) {
                    if (FoWHelper.otherPlayersHaveShipsInSystem(player, tile, game)) {
                        continue;
                    }
                    for (UnitHolder uH : tile.getUnitHolders().values()) {
                        if (uH.getUnitCount(UnitType.Spacedock, player) > 0) {
                            boolean inSpace = "space".equalsIgnoreCase(uH.getName());
                            buttons.add(Buttons.green(
                                    "industrialJugReplace_" + tile.getPosition() + "_" + uH.getName(),
                                    Msg.of("tech.techUse.juggernaut.dock.button")
                                            .with("tile", tile.getRepresentationForButtons(Lang.of(game)))
                                            .with("where", Arg.spaceOrPlanet(inSpace))
                                            .with(
                                                    "planet",
                                                    inSpace ? "" : Helper.getPlanetRepresentation(uH.getName(), game)),
                                    Lang.of(game)));
                        }
                    }
                }

                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Msg.of("tech.techUse.juggernaut.choose")
                                .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                                .build(game),
                        buttons);
                ButtonHelper.deleteTheOneButton(event);
            }
            case "absol_st" -> { // Absol's Sarween Tools
                player.addSpentThing("absol_sarween");
                String exhaustedMessage = Helper.buildSpentThingsMessage(player, game, "res");
                ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event, false);
                event.getMessage().editMessage(exhaustedMessage).queue(Consumers.nop(), BotLogger::catchRestError);
            }
            case "absol_pa" -> { // Absol's Psychoarcheology
                List<Button> absolPAButtons = new ArrayList<>();
                absolPAButtons.add(Buttons.blue("getDiscardButtonsACs", "Discard", CardEmojis.getACEmoji(game)));
                for (String planetID : player.getReadiedPlanets()) {
                    Planet planet = ButtonHelper.getUnitHolderFromPlanetName(planetID, game);
                    if (planet != null && isNotBlank(planet.getOriginalPlanetType())) {
                        List<Button> planetButtons = ButtonHelper.getPlanetExplorationButtons(game, planet, player);
                        absolPAButtons.addAll(planetButtons);
                    }
                }
                ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        player.getRepresentationUnfogged()
                                + ", use buttons to discard 2 action cards to explore a readied planet.",
                        absolPAButtons);
            }
        }
    }

    @ButtonHandler("industrialJugReplace")
    public static void industrialJugReplace(ButtonInteractionEvent event, Player player, Game game, String buttonID) {
        String pos = buttonID.split("_")[1];
        String uHName = buttonID.split("_")[2];
        Tile tile = game.getTileByPosition(pos);
        UnitHolder uH = tile.getUnitHolders().get(uHName);
        AddUnitService.addUnits(event, tile, game, player.getColor(), "ws");
        ButtonHelper.deleteMessage(event);
        RemoveUnitService.removeUnit(event, tile, game, player, uH, UnitType.Spacedock, 1);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("tech.techUse.juggernaut.replaced")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("tile", tile.getRepresentationForButtons(Lang.of(game)))
                        .build(game));
        List<Button> buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, "res");
        buttons.add(Buttons.doneExhaustingPlanetsSpitItOut(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("tech.techUse.juggernaut.pay")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                buttons);
    }

    @ButtonHandler("acquireAFreeTech") // Buttons.getAFreeTech(Lang.of(game))
    public static void acquireAFreeTech(ButtonInteractionEvent event, Player player, Game game) {
        List<Button> buttons = new ArrayList<>();
        String finsFactionCheckerPrefix = player.factionButtonChecker();
        game.setComponentAction(true);
        buttons.add(Buttons.blue(
                finsFactionCheckerPrefix + "getAllTechOfType_propulsion_noPay",
                freeTechLabel("propulsion"),
                Lang.of(game),
                TechEmojis.PropulsionTech));
        buttons.add(Buttons.green(
                finsFactionCheckerPrefix + "getAllTechOfType_biotic_noPay",
                freeTechLabel("biotic"),
                Lang.of(game),
                TechEmojis.BioticTech));
        buttons.add(Buttons.gray(
                finsFactionCheckerPrefix + "getAllTechOfType_cybernetic_noPay",
                freeTechLabel("cybernetic"),
                Lang.of(game),
                TechEmojis.CyberneticTech));
        buttons.add(Buttons.red(
                finsFactionCheckerPrefix + "getAllTechOfType_warfare_noPay",
                freeTechLabel("warfare"),
                Lang.of(game),
                TechEmojis.WarfareTech));
        buttons.add(Buttons.gray(
                finsFactionCheckerPrefix + "getAllTechOfType_unitupgrade_noPay",
                Msg.of("common.getUnitUpgradeTechnology.button"),
                Lang.of(game),
                TechEmojis.UnitUpgradeTech));
        String message = Msg.of("tech.techUse.freeTech.choose")
                .withPlayer(player, PlayerForm.REPRESENTATION)
                .build(game);
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
        ButtonHelper.deleteMessage(event);
    }

    static Msg freeTechLabel(String type) {
        return Msg.of("tech.techUse.freeTech.button").with("type", Arg.choice(type));
    }

    static Msg sarweenQuip(int savedCount, int pick) {
        String choice = String.valueOf(pick);
        if (savedCount < 6) return Msg.of("tech.techUse.sarween.quip.low").with("pick", Arg.choice(choice));
        if (savedCount < 11) return Msg.of("tech.techUse.sarween.quip.medium").with("pick", Arg.choice(choice));
        if (savedCount < 16) return Msg.of("tech.techUse.sarween.quip.high").with("pick", Arg.choice(choice));
        return Msg.of("tech.techUse.sarween.quip.legendary").with("pick", Arg.choice(choice));
    }
}
