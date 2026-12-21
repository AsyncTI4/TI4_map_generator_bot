package ti4.service.option;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.i18n.Lang;
import ti4.i18n.LanguageChangePolicy;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.service.transaction.BrokeredTransactionService;

@UtilityClass
public class GameOptionService {

    public static void offerGameOptionButtons(Game game, MessageChannel channel) {
        sendFactionReactOptionButtons(game, channel);
        sendHexBorderOptionButtons(game, channel);
        sendShowOwnedPNsInPlayerAreaButton(game, channel);
        if (!game.isFowMode()) {
            sendRulesLinksButton(game, channel);
            sendBrokeredTransactionsButton(game, channel);
        }
        sendLanguageButtons(game, channel);
    }

    public static final String GAME_LANGUAGE_PREFIX = "gameLanguage_";

    private static void sendLanguageButtons(Game game, MessageChannel channel) {
        MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(
                channel, Msg.of("setup.options.language"), Lang.of(game), game, languageButtons(game));
    }

    public static List<Button> languageButtons(Game game) {
        SupportedLanguage current = Lang.of(game);
        List<SupportedLanguage> choices = new ArrayList<>(SupportedLanguage.playerSelectable());
        if (LanguageChangePolicy.pseudoAllowed()) {
            choices.add(SupportedLanguage.PSEUDO);
        }
        List<Button> buttons = new ArrayList<>();
        for (SupportedLanguage language : choices) {
            String id = GAME_LANGUAGE_PREFIX + language.tag();
            String label = language == SupportedLanguage.PSEUDO
                    ? language.englishName()
                    : language.locale().getDisplayLanguage(current.locale());
            buttons.add(language == current ? Buttons.green(id, label) : Buttons.gray(id, label));
        }
        buttons.add(Buttons.doneDeleteButtons(Lang.of(game)));
        return buttons;
    }

    private static void sendFactionReactOptionButtons(Game game, MessageChannel channel) {
        List<Button> factionReactButtons = new ArrayList<>();
        factionReactButtons.add(
                Buttons.blue("enableAidReacts_faction", Msg.of("setup.options.faction.button"), Lang.of(game)));
        factionReactButtons.add(
                Buttons.blue("enableAidReacts_colour", Msg.of("setup.options.color.button"), Lang.of(game)));
        factionReactButtons.add(
                Buttons.blue("enableAidReacts_strategy", Msg.of("setup.options.strategy.button"), Lang.of(game)));
        factionReactButtons.add(
                Buttons.green("enableAidReacts_all", Msg.of("setup.options.all.button"), Lang.of(game)));
        factionReactButtons.add(Buttons.red("disableAidReacts", Msg.of("setup.options.none.button"), Lang.of(game)));
        factionReactButtons.add(Buttons.doneDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(
                channel, Msg.of("setup.options.reactions"), Lang.of(game), game, factionReactButtons);
    }

    private static void sendHexBorderOptionButtons(Game game, MessageChannel channel) {
        List<Button> hexBorderButtons = new ArrayList<>();
        hexBorderButtons.add(Buttons.green("showHexBorders_dash", Msg.of("setup.options.dash.button"), Lang.of(game)));
        hexBorderButtons.add(Buttons.blue("showHexBorders_solid", Msg.of("setup.options.solid.button"), Lang.of(game)));
        hexBorderButtons.add(Buttons.red("showHexBorders_off", Msg.of("setup.options.off.button"), Lang.of(game)));
        hexBorderButtons.add(Buttons.doneDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(
                channel, Msg.of("setup.options.borders"), Lang.of(game), game, hexBorderButtons);
    }

    public static Button notesButton(Game game) {
        return toggleButton(game, "showOwnedPNsInPlayerArea_", game.isShowOwnedPNsInPlayerArea());
    }

    public static Button rulesButton(Game game) {
        return toggleButton(game, "injectRulesLinks_", game.isInjectRulesLinks());
    }

    private static Button toggleButton(Game game, String prefix, boolean enabled) {
        return enabled
                ? Buttons.green(prefix + "turnOFF", Msg.of("setup.options.enabled.button"), Lang.of(game))
                : Buttons.red(prefix + "turnON", Msg.of("setup.options.disabled.button"), Lang.of(game));
    }

    private static void sendShowOwnedPNsInPlayerAreaButton(Game game, MessageChannel channel) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(notesButton(game));
        buttons.add(Buttons.doneDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(
                channel, Msg.of("setup.options.notes"), Lang.of(game), game, buttons);
    }

    private static void sendRulesLinksButton(Game game, MessageChannel channel) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(rulesButton(game));
        buttons.add(Buttons.doneDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(
                channel, Msg.of("setup.options.links"), Lang.of(game), game, buttons);
    }

    public static final Button brokeredTransactions_ON = Buttons.green("brokeredTransactions_turnOFF", "ON");
    public static final Button brokeredTransactions_OFF = Buttons.red("brokeredTransactions_turnON", "OFF");

    private static void sendBrokeredTransactionsButton(Game game, MessageChannel channel) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(BrokeredTransactionService.isEnabled(game) ? brokeredTransactions_ON : brokeredTransactions_OFF);
        buttons.add(Buttons.DONE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(
                channel,
                "Brokered transactions: when two players cannot transact, show buttons to ask other players to broker a chain of transactions between them?\n-# Click to toggle.",
                buttons);
    }
}
