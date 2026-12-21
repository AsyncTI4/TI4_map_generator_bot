package ti4.discord.interactions.buttons.handlers.options;

import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Lang;
import ti4.i18n.LanguageChangePolicy;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.option.GameOptionService;
import ti4.service.transaction.BrokeredTransactionService;

final class GameOptionButtonHandler {

    @ButtonHandler("enableAidReacts_")
    public static void enableAidReact(ButtonInteractionEvent event, Game game, String buttonID) {
        String value = buttonID.replace("enableAidReacts_", "");
        switch (value) {
            case "faction":
                game.setBotFactionReacts(true);
                break;
            case "colour":
                game.setBotColorReacts(true);
                break;
            case "strategy":
                game.setBotStratReacts(true);
                break;
            case "all":
                game.setBotFactionReacts(true);
                game.setBotColorReacts(true);
                game.setBotStratReacts(true);
                break;
        }
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(), Msg.of("setup.options.reactionSet").with("kind", value), game);
    }

    @ButtonHandler("disableAidReacts")
    public static void disableAidReact(ButtonInteractionEvent event, Game game) {
        game.setBotFactionReacts(false);
        game.setBotColorReacts(false);
        game.setBotStratReacts(false);
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), Msg.of("setup.options.reactionOff"), game);
    }

    @ButtonHandler("showHexBorders_")
    public static void editShowHexBorders(ButtonInteractionEvent event, Game game, String buttonID) {
        String value = buttonID.replace("showHexBorders_", "");
        game.setHexBorderStyle(value);
        MessageHelper.sendMessageToChannel(
                game.getMainGameChannel(), Msg.of("setup.options.borderSet").with("style", value), game);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(value = "offerGameOptionButtons", save = false)
    public static void offerGameOptionButtons(Game game, MessageChannel channel) {
        GameOptionService.offerGameOptionButtons(game, channel);
    }

    @ButtonHandler("showOwnedPNsInPlayerArea_turnON")
    public static void showOwnedPNsInPlayerArea_turnON(ButtonInteractionEvent event, Game game) {
        game.setShowOwnedPNsInPlayerArea(true);
        event.editButton(GameOptionService.notesButton(game)).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("showOwnedPNsInPlayerArea_turnOFF")
    public static void showOwnedPNsInPlayerArea_turnOFF(ButtonInteractionEvent event, Game game) {
        game.setShowOwnedPNsInPlayerArea(false);
        event.editButton(GameOptionService.notesButton(game)).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("injectRulesLinks_turnON")
    public static void injectRulesLinks_turnON(ButtonInteractionEvent event, Game game) {
        game.setInjectRulesLinks(true);
        event.editButton(GameOptionService.rulesButton(game)).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("injectRulesLinks_turnOFF")
    public static void injectRulesLinks_turnOFF(ButtonInteractionEvent event, Game game) {
        game.setInjectRulesLinks(false);
        event.editButton(GameOptionService.rulesButton(game)).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("brokeredTransactions_turnON")
    public static void brokeredTransactions_turnON(ButtonInteractionEvent event, Game game) {
        BrokeredTransactionService.setEnabled(game, true);
        event.editButton(GameOptionService.brokeredTransactions_ON).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("brokeredTransactions_turnOFF")
    public static void brokeredTransactions_turnOFF(ButtonInteractionEvent event, Game game) {
        BrokeredTransactionService.setEnabled(game, false);
        event.editButton(GameOptionService.brokeredTransactions_OFF).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler(GameOptionService.GAME_LANGUAGE_PREFIX)
    public static void setGameLanguage(ButtonInteractionEvent event, Game game, String buttonID) {
        SupportedLanguage language =
                SupportedLanguage.fromTag(buttonID.substring(GameOptionService.GAME_LANGUAGE_PREFIX.length()));
        if (language == SupportedLanguage.PSEUDO && !LanguageChangePolicy.pseudoAllowed()) {
            return;
        }
        if (!LanguageChangePolicy.canChange(game)) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, Msg.of("setup.options.locked"), game);
            return;
        }
        game.setLanguage(language.tag());
        event.editComponents(ButtonHelper.turnButtonListIntoActionRowList(GameOptionService.languageButtons(game)))
                .queue(Consumers.nop(), BotLogger::catchRestError);
        MessageChannel announceChannel =
                game.getActionsChannel() != null ? game.getActionsChannel() : event.getMessageChannel();
        MessageHelper.sendMessageToChannel(
                announceChannel,
                Msg.of("setup.options.changed")
                        .with(
                                "language",
                                language == SupportedLanguage.PSEUDO
                                        ? language.englishName()
                                        : language.locale()
                                                .getDisplayLanguage(
                                                        Lang.of(game).locale())),
                game);
    }

    @ButtonHandler("anonDeclare_")
    public static void handleEnvironmentChoice(
            ButtonInteractionEvent event, String buttonId, Game game, Player player) {
        String declaration = buttonId.split("_")[1];
        String old = game.getStoredValue(player.getUserID() + "anonDeclare");
        if (old.isEmpty()) {
            if (declaration.toLowerCase().contains("strong")) {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Msg.of("common.gameOption.someoneHasSaidThey")
                                .with("declaration", String.valueOf(declaration))
                                .build(game));
            } else {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Msg.of("common.gameOption.someoneHasSaidTheyPrefer")
                                .with("declaration", String.valueOf(declaration))
                                .build(game));
            }
        } else {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("common.gameOption.someoneHasChangedTheirPreference")
                            .with("old", String.valueOf(old))
                            .with("declaration", String.valueOf(declaration))
                            .build(game));
        }
        game.setStoredValue(player.getUserID() + "anonDeclare", declaration);
    }

    @ButtonHandler("setupBaseGameMode")
    public static void setupBaseGameMode(ButtonInteractionEvent event, Game game) {
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Msg.of("setup.options.baseWarning"),
                game,
                java.util.List.of(
                        Buttons.red(
                                "setupBaseGameMode_confirm", Msg.of("setup.options.continue.button"), Lang.of(game)),
                        Buttons.cancel(Lang.of(game))));
    }

    @ButtonHandler("setupBaseGameMode_confirm")
    public static void confirmSetupBaseGameMode(ButtonInteractionEvent event, Game game) {
        game.initializeBaseGameMiniMiltySettings().postMessageAndButtons(event);
    }
}
