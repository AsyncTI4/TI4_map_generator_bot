package ti4.discord.interactions.buttons.handlers.commandcounter;

import java.util.Arrays;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.DoneButtonKind;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.lunarium.LunariumAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.thundersedge.firmament.ObsidianPromissoryHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.AliasHandler;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperCommanders;
import ti4.helpers.ButtonHelperSCs;
import ti4.helpers.CommandCounterHelper;
import ti4.helpers.Helper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.button.ReactionService;

@UtilityClass
public class CommandCounterButtonHandler {
    @ButtonHandler("decrease_fleet_cc")
    public static void decreaseFleetCC(ButtonInteractionEvent event, Player player, Game game) {
        player.setFleetCC(player.getFleetCC() - 1);
        String originalCCs = game.getStoredValue("originalCCsFor" + player.getFaction());
        int netGain = ButtonHelper.checkNetGain(player, originalCCs);
        String editedMessage = CommandTokenChangeMessage.render(game, player, originalCCs, netGain);
        CommandTokenChangeMessage.remember(game, player, event.getMessageId(), originalCCs);
        event.getMessage().editMessage(editedMessage).queue(Consumers.nop(), BotLogger::catchRestError);
        ButtonHelper.checkFleetInEveryTile(player, game);
    }

    @ButtonHandler("decrease_tactic_cc")
    public static void decreaseTacticCC(ButtonInteractionEvent event, Player player, Game game) {
        player.setTacticalCC(player.getTacticalCC() - 1);
        String originalCCs = game.getStoredValue("originalCCsFor" + player.getFaction());
        int netGain = ButtonHelper.checkNetGain(player, originalCCs);
        String editedMessage = CommandTokenChangeMessage.render(game, player, originalCCs, netGain);
        CommandTokenChangeMessage.remember(game, player, event.getMessageId(), originalCCs);
        event.getMessage().editMessage(editedMessage).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("decrease_strategy_cc")
    public static void decreaseStrategyCC(ButtonInteractionEvent event, Player player, Game game) {
        player.setStrategicCC(player.getStrategicCC() - 1);
        String originalCCs = game.getStoredValue("originalCCsFor" + player.getFaction());
        int netGain = ButtonHelper.checkNetGain(player, originalCCs);
        String editedMessage = CommandTokenChangeMessage.render(game, player, originalCCs, netGain);
        CommandTokenChangeMessage.remember(game, player, event.getMessageId(), originalCCs);
        event.getMessage().editMessage(editedMessage).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("increase_fleet_cc")
    public static void increaseFleetCC(ButtonInteractionEvent event, Player player, Game game) {
        player.setFleetCC(player.getFleetCC() + 1);
        String originalCCs = game.getStoredValue("originalCCsFor" + player.getFaction());
        int netGain = ButtonHelper.checkNetGain(player, originalCCs);
        String editedMessage = CommandTokenChangeMessage.render(game, player, originalCCs, netGain);
        CommandTokenChangeMessage.remember(game, player, event.getMessageId(), originalCCs);
        event.getMessage().editMessage(editedMessage).queue(Consumers.nop(), BotLogger::catchRestError);
        if (ButtonHelper.isLawInPlay(game, "regulations") && player.getEffectiveFleetCC() > 4) {
            String msg = Texts.getBean()
                    .render(
                            Msg.of("common.tokens.regulations").with("player", player.getRepresentation()),
                            Lang.of(game),
                            game);
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg);
        }
    }

    @ButtonHandler("increase_strategy_cc")
    public static void increaseStrategyCC(ButtonInteractionEvent event, Player player, Game game) {
        player.setStrategicCC(player.getStrategicCC() + 1);
        String originalCCs = game.getStoredValue("originalCCsFor" + player.getFaction());
        int netGain = ButtonHelper.checkNetGain(player, originalCCs);
        String editedMessage = CommandTokenChangeMessage.render(game, player, originalCCs, netGain);
        CommandTokenChangeMessage.remember(game, player, event.getMessageId(), originalCCs);
        event.getMessage().editMessage(editedMessage).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("increase_tactic_cc")
    public static void increaseTacticCC(ButtonInteractionEvent event, Player player, Game game) {
        player.setTacticalCC(player.getTacticalCC() + 1);
        String originalCCs = game.getStoredValue("originalCCsFor" + player.getFaction());
        int netGain = ButtonHelper.checkNetGain(player, originalCCs);
        String editedMessage = CommandTokenChangeMessage.render(game, player, originalCCs, netGain);
        CommandTokenChangeMessage.remember(game, player, event.getMessageId(), originalCCs);
        event.getMessage().editMessage(editedMessage).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("resetCCs")
    public static void resetCCs(ButtonInteractionEvent event, Player player, Game game) {
        String originalCCs = game.getStoredValue("originalCCsFor" + player.getFaction());
        ButtonHelper.resetCCs(player, originalCCs);
        String editedMessage = CommandTokenChangeMessage.render(game, player, originalCCs, 0);
        CommandTokenChangeMessage.remember(game, player, event.getMessageId(), originalCCs);
        event.getMessage().editMessage(editedMessage).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("lose1CC")
    public static void lose1CC(ButtonInteractionEvent event, Player player, Game game) {
        String message = Texts.getBean()
                .render(
                        Msg.of("common.tokens.current")
                                .with("player", player.getRepresentationUnfogged())
                                .with("tokens", player.getCCRepresentation()),
                        Lang.of(game),
                        game);
        game.setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation());

        List<Button> buttons = ButtonHelper.getLoseCCButtons(player);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.tokens.lost").with("player", player.getRepresentation()),
                                Lang.of(game),
                                game));
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("redistributeCCButtons") // Buttons.REDISTRIBUTE_CCs
    public static void redistributeCCButtons(ButtonInteractionEvent event, Player player, Game game) {
        String message = Texts.getBean()
                .render(
                        Msg.of("common.tokens.redistribute")
                                .with("player", player.getRepresentationUnfogged())
                                .with("tokens", player.getCCRepresentation()),
                        Lang.of(game),
                        game);
        game.setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation());

        String factionChecker = player.factionButtonChecker();
        Button getTactic = Buttons.green(
                factionChecker + "increase_tactic_cc", Msg.of("common.tokens.gainTactic.button"), Lang.of(game));
        Button getFleet = Buttons.green(
                factionChecker + "increase_fleet_cc", Msg.of("common.tokens.gainFleet.button"), Lang.of(game));
        Button getStrat = Buttons.green(
                factionChecker + "increase_strategy_cc", Msg.of("common.tokens.gainStrategy.button"), Lang.of(game));
        Button loseTactic = Buttons.red(
                factionChecker + "decrease_tactic_cc", Msg.of("common.tokens.loseTactic.button"), Lang.of(game));
        Button loseFleet = Buttons.red(
                factionChecker + "decrease_fleet_cc", Msg.of("common.tokens.loseFleet.button"), Lang.of(game));
        Button loseStrat = Buttons.red(
                factionChecker + "decrease_strategy_cc", Msg.of("common.tokens.loseStrategy.button"), Lang.of(game));
        Button doneGainingCC = DoneButtonKind.REDISTRIBUTING_CC.bareBlue(factionChecker, Lang.of(game));
        Button resetCC =
                Buttons.gray(factionChecker + "resetCCs", Msg.of("common.tokens.restore.button"), Lang.of(game));

        List<Button> buttons =
                Arrays.asList(getTactic, getFleet, getStrat, loseTactic, loseFleet, loseStrat, doneGainingCC, resetCC);
        if (player.hasAbility("deliberate_action") && game.getPhaseOfGame().contains("status")) {
            buttons = Arrays.asList(getTactic, getFleet, getStrat, doneGainingCC, resetCC);
        }
        if (!game.isFowMode()) {
            MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), message, buttons);
        } else {
            MessageHelper.sendMessageToChannelWithButtons(player.getPrivateChannel(), message, buttons);
        }

        if (!game.isFowMode() && "statusHomework".equalsIgnoreCase(game.getPhaseOfGame())) {
            ReactionService.addReaction(event, game, player);
            game.setStoredValue("statusHomeworkReactionFor" + player.getFaction() + "Round" + game.getRound(), "added");
            for (Player p2 : game.getRealPlayers()) {
                if (p2.isNpc()
                        && game.getStoredValue(
                                        "statusHomeworkReactionFor" + p2.getFaction() + "Round" + game.getRound())
                                .isEmpty()) {
                    ReactionService.addReaction(event, game, p2);
                    game.setStoredValue(
                            "statusHomeworkReactionFor" + p2.getFaction() + "Round" + game.getRound(), "added");
                }
            }
        }

        if ("statusHomework".equalsIgnoreCase(game.getPhaseOfGame())) {
            boolean cyber = false;
            boolean malevolency = ObsidianPromissoryHandler.losesFleetTokenToMalevolency(player);
            boolean mahactMalev = false;
            for (String pn : player.getPromissoryNotes().keySet()) {
                if (!player.ownsPromissoryNote("ce") && "ce".equalsIgnoreCase(pn)) {
                    cyber = true;
                }
            }
            if (malevolency && !player.getMahactCC().isEmpty()) {
                malevolency = false;
                mahactMalev = true;
            }
            if (player.hasAbility("versatile")
                    || player.hasTech("hm")
                    || cyber
                    || malevolency
                    || player.hasTech("tf-inheritancesystems")) {
                int properGain = 2;
                String reasons = "";
                if (player.hasAbility("versatile")) {
                    properGain += 1;
                    reasons = "**Versatile** ";
                }
                if (player.hasTech("hm")) {
                    properGain += 1;
                    reasons += (properGain == 3 ? "" : ", ") + "_Hyper Metabolism_";
                }
                if (player.hasTech("tf-inheritancesystems")) {
                    properGain += 1;
                    reasons += (properGain == 3 ? "" : ", ") + "_Inheritance Systems_";
                }
                if (game.playerHasLeaderUnlockedOrAlliance(player, "ardentiacommander")) {
                    properGain += 1;
                    reasons += (properGain == 3 ? "" : ", ")
                            + Texts.getBean().render(Msg.of("common.tokens.commander"), Lang.of(game), game);
                }
                if (cyber) {
                    properGain += 1;
                    reasons += (properGain == 3 ? "" : ", ") + "_Cybernetic Enhancements_";
                }
                if (malevolency) {
                    properGain -= 1;
                    reasons += (properGain == 1 ? "" : ", ") + "_Malevolency_";
                }
                MessageHelper.sendMessageToChannel(
                        player.getCardsInfoThread(),
                        Texts.getBean()
                                .render(
                                        Msg.of("common.tokens.expected")
                                                .with("player", player.getRepresentationUnfogged())
                                                .with("count", properGain)
                                                .with("reasons", reasons),
                                        Lang.of(game),
                                        game));
                if (!player.getMahactCC().isEmpty() && mahactMalev) {
                    ObsidianPromissoryHandler.sendMahactFleetTokenReminder(player);
                }
            }
            if (game.isCcNPlasticLimit()) {
                MessageHelper.sendMessageToChannel(
                        player.getCardsInfoThread(),
                        Texts.getBean()
                                .render(
                                        Msg.of("common.tokens.fleetMinimum")
                                                .with("count", ButtonHelper.checkFleetInEveryTile(player, game)),
                                        Lang.of(game),
                                        game));
            }
        }
        if (player.hasAbility("multitasking")) {
            LunariumAbilityHandler.offerFactionSheetCCButtons(game, player);
        }
    }

    @ButtonHandler("spendAStratCC")
    public static void spendAStratCC(ButtonInteractionEvent event, Player player, Game game) {
        if (player.getStrategicCC() > 0) {
            ButtonHelperCommanders.resolveMuaatCommanderCheck(player, game, event);
        }
        String message = ButtonHelperSCs.deductCC(game, player, -1);
        ReactionService.addReaction(event, game, player, message);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    @ButtonHandler("reinforcements_cc_placement_")
    public static void reinforcementsCCPlacement(
            GenericInteractionCreateEvent event, Game game, Player player, String buttonID) {
        String planet = buttonID.replace("reinforcements_cc_placement_", "");
        String tileID = AliasHandler.resolveTile(planet.toLowerCase());
        Tile tile = game.getTile(tileID);
        if (tile == null) {
            tile = game.getTileByPosition(tileID);
        }
        if (tile == null) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("common.tokens.tile").with("tile", tileID), Lang.of(game), game));
            return;
        }
        CommandCounterHelper.addCC(event, player, tile);
        String message = Texts.getBean()
                .render(
                        Msg.of("common.tokens.placed")
                                .with("player", player.getFactionEmojiOrColor())
                                .with("system", Helper.getPlanetRepresentation(planet, game)),
                        Lang.of(game),
                        game);
        if (!game.isFowMode()) {
            ButtonHelper.updateMap(game, event);
        }
        ButtonHelper.sendMessageToRightStratThread(player, game, message, "construction");
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("gain_CC")
    public static void gainCC(ButtonInteractionEvent event, Player player, Game game) {
        gainCCNoDelete(event, player, game);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    @ButtonHandler("gainCCNoDelete")
    public static void gainCCNoDelete(ButtonInteractionEvent event, Player player, Game game) {
        String message = "";

        String message2 = Texts.getBean()
                .render(
                        Msg.of("scs.commandTokens.current")
                                .with("player", player.getRepresentationUnfogged())
                                .with("tokens", player.getCCRepresentation()),
                        Lang.of(game),
                        game);
        game.setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation());
        List<Button> buttons = ButtonHelper.getGainCCButtons(player);
        MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), message2, buttons);

        ReactionService.addReaction(event, game, player, message);
    }

    @ButtonHandler("confirm_cc")
    public static void confirmCC(ButtonInteractionEvent event, Game game, Player player) {
        String message = player.getTacticalCC() + "/" + player.getFleetCC();
        if (player.hasAbility("edict") || player.hasAbility("edict_y")) {
            message += "(+" + player.getMahactCC().size() + ")";
        }
        message += "/" + player.getStrategicCC();
        ReactionService.addReaction(
                event,
                game,
                player,
                true,
                false,
                Texts.getBean().render(Msg.of("common.tokens.confirmed").with("tokens", message), Lang.of(game), game));
    }

    @ButtonHandler("removeCCFromBoard_")
    public static void removeCCFromBoard(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        ButtonHelper.resolveRemovingYourCC(player, game, event, buttonID);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("placeCCBack_")
    public static void placeCCBack(ButtonInteractionEvent event, Player player, Game game, String buttonID) {
        String position = buttonID.split("_")[1];
        String message = Texts.getBean()
                .render(
                        Msg.of("common.tokens.errant")
                                .with("player", player.getRepresentationUnfogged())
                                .with("position", position),
                        Lang.of(game),
                        game);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
        ButtonHelper.deleteMessage(event);
        CommandCounterHelper.addCC(event, player, game.getTileByPosition(position));
    }
}
