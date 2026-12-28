package ti4.helpers;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsPoKButtonHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.emoji.UnitEmojis;
import ti4.service.leader.CommanderUnlockCheckService;

@UtilityClass
public class ButtonHelperRelics {

    @ButtonHandler("jrResolution_")
    public static void jrResolution(String buttonID, Game game, ButtonInteractionEvent event) {
        String faction2 = buttonID.split("_")[1];
        Player p2 = game.getPlayerFromColorOrFaction(faction2);
        if (p2 != null) {
            SupportedLanguage lang = Lang.of(p2);
            Button sdButton = Buttons.green(
                    "jrStructure_sd", Msg.of("common.place1SpaceDock.button"), lang, UnitEmojis.spacedock);
            Button pdsButton =
                    Buttons.green("jrStructure_pds", Msg.of("common.place1Pds.button"), lang, UnitEmojis.pds);
            Button tgButton = Buttons.green("jrStructure_tg", Msg.of("common.gain1TradeGood.button"), lang);
            List<Button> buttons = new ArrayList<>();
            buttons.add(sdButton);
            buttons.add(pdsButton);
            if (game.isMonumentsMode()
                    && p2.getUnitByBaseType("monument") != null
                    && (!Helper.getPlanetPlaceUnitButtons(p2, game, "monument", "placeOneNDone_dontskip")
                                    .isEmpty()
                            || !MonumentsPoKButtonHandler.getPanopticonPlacementButtons(game, p2)
                                    .isEmpty())) {
                buttons.add(Buttons.green(
                        "jrStructure_monument",
                        Msg.of("common.place1Monument.button"),
                        Lang.of(game),
                        UnitEmojis.Monument));
            }
            buttons.add(tgButton);
            MessageHelper.sendMessageToCorrectChannelWithButtons(
                    p2, Msg.of("explore.relic.jr.chooseStructure").withPlayer(p2, PlayerForm.UNFOGGED), buttons);
            ButtonHelper.deleteMessage(event);
        }
    }

    @ButtonHandler("prophetsTears_")
    public static void prophetsTears(Player player, String buttonID, ButtonInteractionEvent event) {
        player.addExhaustedRelic("prophetstears");
        MessageHelper.sendMessageToCorrectChannel(
                player, Msg.of("explore.relic.prophetsTears.exhausting").withPlayer(player, PlayerForm.FACTION_EMOJI));
        if (buttonID.contains("AC")) {
            ActionCardHelper.drawActionCards(player, 1);
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        } else {
            String exhaustedMessage =
                    withProphetsTearsExhausted(event.getMessage().getContentRaw(), Lang.of(player));
            event.getMessage().editMessage(exhaustedMessage).queue(Consumers.nop(), BotLogger::catchRestError);
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        }
    }

    static String withProphetsTearsExhausted(String currentContent, SupportedLanguage lang) {
        return Msg.of("explore.relic.prophetsTears.exhausted")
                .with("prompt", currentContent)
                .build(lang);
    }

    public static void offerNanoforgeButtons(Player player, Game game, GenericInteractionCreateEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (String planetName : player.getPlanetsAllianceMode()) {
            Planet planet = game.getPlanetsInfo().get(planetName);
            if (planet == null || planet.isFake() || planet.isSpaceStation(game)) {
                continue;
            }
            if (ButtonHelper.isPlanetLegendaryOrHome(planetName, game, false, null)) {
                continue;
            }
            String buttonID = "nanoforgePlanet_" + planetName;
            String buttonLabel = Helper.getPlanetRepresentation(planetName, game);
            buttons.add(Buttons.green(buttonID, buttonLabel));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), Msg.of("explore.relic.nanoForge.choosePlanet"), Lang.of(player), buttons);
    }

    public static void offerTitansHeroButtons(Player player, Game game, GenericInteractionCreateEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (String planetName : player.getPlanetsAllianceMode()) {
            Planet planet = game.getPlanetsInfo().get(planetName);
            if (planet == null || planet.isFake()) continue;

            String buttonID = "titansHeroPlanet_" + planetName;
            String buttonLabel = Helper.getPlanetRepresentation(planetName, game);
            buttons.add(Buttons.green(buttonID, buttonLabel));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), Msg.of("explore.relic.geoform.choosePlanet"), Lang.of(player), buttons);
    }

    @ButtonHandler("nanoforgePlanet_")
    public static void nanoforgePlanet(ButtonInteractionEvent event, String buttonID, Game game, Player player) {
        String planet = buttonID.replace("nanoforgePlanet_", "");
        Planet planetReal = game.getPlanetsInfo().get(planet);
        planetReal.addToken("attachment_nanoforge.png");
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                Msg.of("explore.relic.nanoForge.attached").with("planet", Helper.getPlanetRepresentation(planet, game)),
                Lang.of(player));
        ButtonHelper.deleteMessage(event);
        CommanderUnlockCheckService.checkPlayer(player, "sol", "xxcha");
    }

    @ButtonHandler("titansHeroPlanet_")
    public static void titansHeroPlanet(ButtonInteractionEvent event, String buttonID, Game game, Player player) {
        String planet = buttonID.replace("titansHeroPlanet_", "");
        Planet planetReal = game.getPlanetsInfo().get(planet);
        planetReal.addToken("attachment_titanshero.png");
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                Msg.of("explore.relic.geoform.attached").with("planet", Helper.getPlanetRepresentation(planet, game)),
                Lang.of(player));
        ButtonHelper.deleteMessage(event);
        player.refreshPlanet(planet);
        CommanderUnlockCheckService.checkPlayer(player, "sol", "xxcha");
    }
}
