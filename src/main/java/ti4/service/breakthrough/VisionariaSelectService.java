package ti4.service.breakthrough;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.DoneButtonKind;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperCommanders;
import ti4.helpers.Helper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.GameMessageType;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;
import ti4.model.TechnologyModel.TechnologyType;
import ti4.model.metadata.AutoPingMetadataManager;
import ti4.service.button.ReactionService;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.tech.ListTechService;
import ti4.service.turn.EndTurnService;
import ti4.service.turn.StartTurnService;

@UtilityClass
public class VisionariaSelectService {

    public String visionariaRep(Game game) {
        return Mapper.getBreakthrough("deepwroughtbt").getNameRepresentation(Lang.of(game));
    }

    private String visionariaName(Game game) {
        return Mapper.getBreakthrough("deepwroughtbt").localizedName(Lang.of(game));
    }

    public void postInitialButtons(GenericInteractionCreateEvent event, Game game, Player player) {
        String message = Msg.of("faction.visionariaSelect.exhausted")
                .with("ping", game.getPing())
                .with("name", visionariaName(game))
                .with("fog", Arg.yesNo(game.isFowMode()))
                .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                .build(game);

        game.setStoredValue("VisionariaResponded", "|" + player.getFaction());

        String factionEmoji = game.isFowMode() ? null : player.getFactionEmoji();
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(
                "acquireATechWithDwsBt", Msg.of("faction.research3TradeGoods.button"), Lang.of(game), MiscEmojis.tg));
        buttons.add(Buttons.green(
                "giveVisionariaPN", Msg.of("faction.givePromissoryNote.button"), Lang.of(game), CardEmojis.PN));
        buttons.add(Buttons.red("declineVisionaria", Msg.of("common.decline.button"), Lang.of(game)));
        buttons.add(Buttons.gray(
                player.factionButtonChecker() + "fleetLogAfterVisionaria",
                Msg.of("faction.visionariaSelect.wait.button"),
                Lang.of(game),
                factionEmoji));
        buttons.add(Buttons.gray(
                player.factionButtonChecker() + "endTurnAfterVisionaria",
                Msg.of("faction.visionariaSelect.endTurn.button"),
                Lang.of(game),
                factionEmoji));
        MessageHelper.sendManagedMessageWithFactionReact(
                game.getMainGameChannel(), message, game, player, buttons, GameMessageType.VISIONARIA);
        for (Player player_ : game.getRealPlayers()) {
            if (!player_.equals(player)) {
                MessageHelper.sendMessageToChannel(
                        player_.getCardsInfoThread(),
                        Msg.of("faction.visionariaSelect.notice")
                                .withPlayer(player_, PlayerForm.UNFOGGED)
                                .with("name", visionariaName(game))
                                .build(player_));
            }
        }
    }

    @ButtonHandler("giveVisionariaPN")
    private void giveVisionariaPN(ButtonInteractionEvent event, Game game, Player player) {
        Player deepwrought = Helper.getPlayerFromUnlockedBreakthrough(game, "deepwroughtbt");
        String message = Msg.of("faction.visionariaSelect.choosePn")
                .withPlayer(player, PlayerForm.UNFOGGED)
                .with("name", visionariaName(game))
                .build(player);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(), message, ButtonHelper.getForcedPNSendButtons(game, deepwrought, player));
    }

    @ButtonHandler("fleetLogAfterVisionaria")
    @ButtonHandler("endTurnAfterVisionaria")
    public static void presetMoveAlongAfterVisionaria(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String msg = Msg.of("faction.visionariaSelect.moveAlong")
                .with("ping", game.getPing())
                .with("name", visionariaRep(game))
                .build(game);
        MessageHelper.sendMessageToChannel(game.getMainGameChannel(), msg);
        game.setTemporaryPingDisable(true);
        game.setStoredValue(buttonID, player.getFaction());
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event, "endTurnAfterVisionaria", true);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event, "fleetLogAfterVisionaria", true);
    }

    @ButtonHandler("declineVisionaria")
    private void declineVisionaria(ButtonInteractionEvent event, Game game, Player player) {
        String msg = Msg.of("faction.visionariaSelect.declined.reaction")
                .with("name", visionariaName(game))
                .build(game);
        respondToVisionaria(event, game, player);
        ReactionService.addReaction(event, player.getGame(), player, msg);
    }

    @ButtonHandler("acquireATechWithDwsBt")
    private void acquireATechWithDwsBt(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        boolean sc = false;
        boolean dws = true;
        boolean firstTime = !buttonID.endsWith("_second");
        game.setComponentAction(true);
        if (player.hasAbility("propagation")) {

            Button getTactic =
                    Buttons.green("increase_tactic_cc", Msg.of("common.gain1TacticToken.button"), Lang.of(game));
            Button getFleet =
                    Buttons.green("increase_fleet_cc", Msg.of("common.gain1FleetToken.button"), Lang.of(game));
            Button getStrat =
                    Buttons.green("increase_strategy_cc", Msg.of("common.gain1StrategyToken.button"), Lang.of(game));
            Button doneGainingCC = DoneButtonKind.GAINING_CC.red("spitItOut", Lang.of(game));
            game.setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation());
            String message = Msg.of("common.agenda.currentCommandTokensGainCommandTokens")
                    .withPlayer(player, PlayerForm.UNFOGGED)
                    .with("tokens", player.getCCRepresentation())
                    .build(player);
            Button resetCC = Buttons.gray(
                    player.factionButtonChecker() + "resetCCs",
                    Msg.of("common.resetCommandTokens.button"),
                    Lang.of(game));
            List<Button> buttons = Arrays.asList(getTactic, getFleet, getStrat, doneGainingCC, resetCC);
            MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), message, buttons);
            if (player.getTg() > 2) {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Msg.of("faction.visionariaSelect.spentGoods")
                                .withPlayer(player)
                                .build(game));
                player.setTg(player.getTg() - 3);
            }
            Player deepwrought = Helper.getPlayerFromUnlockedBreakthrough(game, "deepwroughtbt");
            if (deepwrought != null) {

                // Send PN to DWS
                List<Button> sendPNbuttons = ButtonHelper.getForcedPNSendButtons(game, deepwrought, player);
                String dwsPromMsg = Msg.of("faction.visionariaSelect.sendPn")
                        .withPlayer(player)
                        .with("target", Arg.player(deepwrought, PlayerForm.REPRESENTATION_NO_PING))
                        .with("name", visionariaName(game))
                        .build(player);
                MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), dwsPromMsg, sendPNbuttons);
            }
        } else {
            ListTechService.acquireATech(event, game, player, sc, dws, TechnologyType.mainFour, firstTime);
        }
        if (firstTime) {
            respondToVisionaria(event, game, player);
            String msg = Msg.of("faction.visionariaSelect.using.reaction")
                    .with("name", visionariaName(game))
                    .build(game);
            ReactionService.addReaction(event, player.getGame(), player, msg);
        }
    }

    private void respondToVisionaria(ButtonInteractionEvent event, Game game, Player player) {
        String value = game.getStoredValue("VisionariaResponded");
        game.setStoredValue("VisionariaResponded", value + "|" + player.getFaction());
        moveOnWhenDone(event, game);
    }

    private boolean readyToMoveOn(Game game) {
        return game.getRealPlayers().stream().allMatch(p -> hasRespondedToVisionaria(game, p));
    }

    public boolean hasRespondedToVisionaria(Game game, Player player) {
        String val = game.getStoredValue("VisionariaResponded");
        if (player.hasBreakthrough("deepwroughtbt")) return true;
        return val.isEmpty() || val.contains("|" + player.getFaction());
    }

    private void moveOnWhenDone(ButtonInteractionEvent event, Game game) {
        if (!readyToMoveOn(game)) return;

        Player activePlayer = game.getActivePlayer();
        if (activePlayer == null) {
            MessageHelper.sendMessageToChannel(
                    game.getActionsChannel(),
                    Msg.of("faction.visionariaSelect.couldNotFindActivePlayer").build(game));
            game.removeStoredValue("endTurnAfterVisionaria");
            game.removeStoredValue("fleetLogAfterVisionaria");
            game.removeStoredValue("VisionariaResponded");
            return;
        }
        if (game.getStoredValue("endTurnAfterVisionaria").equals(activePlayer.getFaction())) {
            EndTurnService.endTurnAndUpdateMap(null, game, activePlayer);

        } else if (game.getStoredValue("fleetLogAfterVisionaria").equals(activePlayer.getFaction())) {
            String message = Msg.of("faction.visionariaSelect.endOrAct")
                    .withPlayer(activePlayer)
                    .build(game);
            List<Button> systemButtons = StartTurnService.getStartOfTurnButtons(activePlayer, game, true, event);
            MessageHelper.sendMessageToChannelWithButtons(activePlayer.getCorrectChannel(), message, systemButtons);
            game.setTemporaryPingDisable(false);
            AutoPingMetadataManager.setupAutoPing(game.getName());
        }
        game.removeStoredValue("endTurnAfterVisionaria");
        game.removeStoredValue("fleetLogAfterVisionaria");
        game.removeStoredValue("VisionariaResponded");
        // ButtonHelper.deleteMessageDelay(event, 5);
    }

    public void resolveTechResearch(Game game, Player player, String techID) {
        TechnologyModel techM = Mapper.getTech(techID);
        Player deepwrought = Helper.getPlayerFromUnlockedBreakthrough(game, "deepwroughtbt");
        if (deepwrought != null) {
            // DWS Copy Tech
            if (!deepwrought.hasTech(techID)) {
                deepwrought.addTech(techID);
                ButtonHelperCommanders.resolveNekroCommanderCheck(deepwrought, techID, game);
                String dwsMsg = Msg.of("faction.visionariaSelect.copied")
                        .withPlayer(deepwrought, PlayerForm.UNFOGGED)
                        .with("tech", techM.getRepresentation(false, Lang.of(game)))
                        .with("name", visionariaName(game))
                        .build(deepwrought);
                MessageHelper.sendMessageToChannel(deepwrought.getCorrectChannel(), dwsMsg);
            }

            // Send PN to DWS
            List<Button> sendPNbuttons = ButtonHelper.getForcedPNSendButtons(game, deepwrought, player);
            String dwsPromMsg = Msg.of("faction.visionariaSelect.sendPn")
                    .withPlayer(player)
                    .with("target", deepwrought.getColorIfCanSeeStats(player))
                    .with("name", visionariaName(game))
                    .build(player);
            MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), dwsPromMsg, sendPNbuttons);
        }
    }
}
