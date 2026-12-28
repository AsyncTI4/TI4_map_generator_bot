package ti4.discord.interactions.buttons.handlers.map;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.utils.FileUpload;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.DisplayType;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.image.tile.SystemContextImage;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.MessageHelper;
import ti4.service.combat.StartCombatService;

@UtilityClass
class MapViewButtonHandler {

    @ButtonHandler(value = "chooseMapView", save = false)
    public static void chooseMapView(ButtonInteractionEvent event, Game game) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.blue("checkWHView", Msg.of("cardsinfo.map.wormholes.button"), Lang.of(game)));
        buttons.add(Buttons.red("checkAnomView", Msg.of("cardsinfo.map.anomalies.button"), Lang.of(game)));
        buttons.add(Buttons.green("checkLegendView", Msg.of("cardsinfo.map.legendary.button"), Lang.of(game)));
        buttons.add(Buttons.gray("checkEmptyView", Msg.of("cardsinfo.map.empty.button"), Lang.of(game)));
        buttons.add(Buttons.red("checkExileView", Msg.of("cardsinfo.map.exile.button"), Lang.of(game)));
        buttons.add(Buttons.blue("checkAetherView", Msg.of("cardsinfo.map.aether.button"), Lang.of(game)));
        buttons.add(Buttons.red("checkCannonView", Msg.of("cardsinfo.map.cannon.button"), Lang.of(game)));
        buttons.add(Buttons.green("checkTraitView", Msg.of("cardsinfo.map.traits.button"), Lang.of(game)));
        buttons.add(Buttons.green("checkTechSkipView", Msg.of("cardsinfo.map.tech.button"), Lang.of(game)));
        buttons.add(Buttons.blue("checkAttachmView", Msg.of("cardsinfo.map.attachments.button"), Lang.of(game)));
        buttons.add(Buttons.green("checkFaunusView", Msg.of("cardsinfo.map.faunus.button"), Lang.of(game)));
        buttons.add(Buttons.gray("checkShiplessView", Msg.of("cardsinfo.map.shipless.button"), Lang.of(game)));
        buttons.add(Buttons.gray("checkUnlocked", Msg.of("cardsinfo.map.unlocked.button"), Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), "", buttons);
    }

    @ButtonHandler(value = "checkWHView", save = false)
    public static void showWormholes(ButtonInteractionEvent event, Game game) {
        ButtonHelper.showFeatureType(event, game, DisplayType.wormholes);
    }

    @ButtonHandler(value = "checkAnomView", save = false)
    public static void showAnomalies(ButtonInteractionEvent event, Game game) {
        ButtonHelper.showFeatureType(event, game, DisplayType.anomalies);
    }

    @ButtonHandler(value = "checkLegendView", save = false)
    public static void showLegendaries(ButtonInteractionEvent event, Game game) {
        ButtonHelper.showFeatureType(event, game, DisplayType.legendaries);
    }

    @ButtonHandler(value = "checkEmptyView", save = false)
    public static void showEmpties(ButtonInteractionEvent event, Game game) {
        ButtonHelper.showFeatureType(event, game, DisplayType.empties);
    }

    @ButtonHandler(value = "checkExileView", save = false)
    public static void calculateExileView(ButtonInteractionEvent event, Game game) {
        ButtonHelper.showFeatureType(event, game, DisplayType.exile);
    }

    @ButtonHandler(value = "checkAetherView", save = false)
    public static void showAetherstreamable(ButtonInteractionEvent event, Game game) {
        ButtonHelper.showFeatureType(event, game, DisplayType.aetherstream);
    }

    @ButtonHandler(value = "checkCannonView", save = false)
    public static void showSpaceCannon(ButtonInteractionEvent event, Game game) {
        ButtonHelper.showFeatureType(event, game, DisplayType.spacecannon);
    }

    @ButtonHandler(value = "checkTraitView", save = false)
    public static void showTraits(ButtonInteractionEvent event, Game game) {
        ButtonHelper.showFeatureType(event, game, DisplayType.traits);
    }

    @ButtonHandler(value = "checkTechSkipView", save = false)
    public static void showTechSkips(ButtonInteractionEvent event, Game game) {
        ButtonHelper.showFeatureType(event, game, DisplayType.techskips);
    }

    @ButtonHandler(value = "checkAttachmView", save = false)
    public static void showAttachments(ButtonInteractionEvent event, Game game) {
        ButtonHelper.showFeatureType(event, game, DisplayType.attachments);
    }

    @ButtonHandler(value = "checkFaunusView", save = false)
    public static void showFaunusTargets(ButtonInteractionEvent event, Game game) {
        ButtonHelper.showFeatureType(event, game, DisplayType.faunus);
    }

    @ButtonHandler(value = "checkShiplessView", save = false)
    public static void showShipless(ButtonInteractionEvent event, Game game) {
        ButtonHelper.showFeatureType(event, game, DisplayType.shipless);
    }

    @ButtonHandler(value = "checkUnlocked", save = false)
    public static void showUnlocked(ButtonInteractionEvent event, Game game) {
        ButtonHelper.showFeatureType(event, game, DisplayType.unlocked);
    }

    @ButtonHandler(value = "refreshViewOfSystem_", save = false)
    public static void refreshViewOfSystem(ButtonInteractionEvent event, String buttonID, Game game) {
        String rest = buttonID.replace("refreshViewOfSystem_", "");
        String pos = rest.split("_")[0];
        Player p1 = game.getPlayerFromColorOrFaction(rest.split("_")[1]);
        Player p2 = game.getPlayerFromColorOrFaction(rest.split("_")[2]);
        String groundOrSpace = rest.split("_")[3];
        try (FileUpload systemWithContext = SystemContextImage.upload(game, event, 0, pos)) {
            MessageHelper.sendMessageWithFile(
                    event.getMessageChannel(),
                    systemWithContext,
                    Msg.of("combat.assign.pictureOfSystem").build(game),
                    false);
            List<Button> buttons = StartCombatService.getGeneralCombatButtons(game, pos, p1, p2, groundOrSpace);
            MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), "", buttons);
        } catch (IOException e) {
            BotLogger.error(new LogOrigin(event), "Failed to close FileUpload", e);
        }
    }
}
