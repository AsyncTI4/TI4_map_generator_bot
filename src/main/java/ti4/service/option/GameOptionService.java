package ti4.service.option;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.i18n.Lang;
import ti4.i18n.LanguageFeature;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.service.transaction.BrokeredTransactionService;

@UtilityClass
public class GameOptionService {

    public static void offerGameOptionButtons(Game game, MessageChannel channel) {
        sendFactionReactOptionButtons(channel);
        sendHexBorderOptionButtons(channel);
        sendShowOwnedPNsInPlayerAreaButton(game, channel);
        if (!game.isFowMode()) {
            sendRulesLinksButton(game, channel);
            sendBrokeredTransactionsButton(game, channel);
        }
        if (LanguageFeature.isEnabled(game)) {
            sendLanguageButtons(game, channel);
        }
    }

    public static final String GAME_LANGUAGE_PREFIX = "gameLanguage_";

    private static void sendLanguageButtons(Game game, MessageChannel channel) {
        MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(
                channel, "Game language for shared channels and images.", languageButtons(game));
    }

    public static List<Button> languageButtons(Game game) {
        SupportedLanguage current = Lang.of(game);
        List<SupportedLanguage> choices = new ArrayList<>(SupportedLanguage.playerSelectable());
        if (LanguageFeature.pseudoAllowed()) {
            choices.add(SupportedLanguage.PSEUDO);
        }
        List<Button> buttons = new ArrayList<>();
        for (SupportedLanguage language : choices) {
            String id = GAME_LANGUAGE_PREFIX + language.tag();
            buttons.add(
                    language == current
                            ? Buttons.green(id, language.englishName())
                            : Buttons.gray(id, language.englishName()));
        }
        buttons.add(Buttons.DONE_DELETE_BUTTONS);
        return buttons;
    }

    private static void sendFactionReactOptionButtons(MessageChannel channel) {
        List<Button> factionReactButtons = new ArrayList<>();
        factionReactButtons.add(Buttons.blue("enableAidReacts_faction", "Enable Faction Reactions"));
        factionReactButtons.add(Buttons.blue("enableAidReacts_colour", "Enable Colour Reactions"));
        factionReactButtons.add(Buttons.blue("enableAidReacts_strategy", "Enable Strategy Card Reactions"));
        factionReactButtons.add(Buttons.green("enableAidReacts_all", "Enable All Reactions"));
        factionReactButtons.add(Buttons.red("disableAidReacts", "No Reactions"));
        factionReactButtons.add(Buttons.DONE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(
                channel,
                "Enable to have the bot react to player messages with their faction emoji, their colour emoji, their strategy card emoji, or all of the above.",
                factionReactButtons);
    }

    private static void sendHexBorderOptionButtons(MessageChannel channel) {
        List<Button> hexBorderButtons = new ArrayList<>();
        hexBorderButtons.add(Buttons.green("showHexBorders_dash", "Dashed line"));
        hexBorderButtons.add(Buttons.blue("showHexBorders_solid", "Solid line"));
        hexBorderButtons.add(Buttons.red("showHexBorders_off", "Off (default)"));
        hexBorderButtons.add(Buttons.DONE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(
                channel, "Show borders around systems with player's ships.", hexBorderButtons);
    }

    public static final Button showOwnedPNs_ON = Buttons.green("showOwnedPNsInPlayerArea_turnOFF", "ON");
    public static final Button showOwnedPNs_OFF = Buttons.red("showOwnedPNsInPlayerArea_turnON", "OFF");

    private static void sendShowOwnedPNsInPlayerAreaButton(Game game, MessageChannel channel) {
        List<Button> buttons = new ArrayList<>();
        if (game.isShowOwnedPNsInPlayerArea()) { // button shows current status
            buttons.add(showOwnedPNs_ON);
        } else {
            buttons.add(showOwnedPNs_OFF);
        }
        buttons.add(Buttons.DONE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(
                channel, "Show Owned Promissory Notes in Player Area?\n-# Click to toggle.", buttons);
    }

    public static final Button rulesLinks_ON = Buttons.green("injectRulesLinks_turnOFF", "ON");
    public static final Button rulesLinks_OFF = Buttons.red("injectRulesLinks_turnON", "OFF");

    private static void sendRulesLinksButton(Game game, MessageChannel channel) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(game.isInjectRulesLinks() ? rulesLinks_ON : rulesLinks_OFF);
        buttons.add(Buttons.DONE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(
                channel,
                "Link rules terms such as \"tactical action\" and \"production\" in bot messages to their entries on tirules2.com?\n-# Click to toggle.",
                buttons);
    }

    public static final Button brokeredTransactions_ON = Buttons.green("brokeredTransactions_turnOFF", "ON");
    public static final Button brokeredTransactions_OFF = Buttons.red("brokeredTransactions_turnON", "OFF");

    private static void sendBrokeredTransactionsButton(Game game, MessageChannel channel) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(BrokeredTransactionService.isEnabled(game) ? brokeredTransactions_ON : brokeredTransactions_OFF);
        buttons.add(Buttons.DONE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(
                channel,
                "Brokered transactions (house rule): when two players cannot transact, may they transact through one or more other players, each of whom approves it?\n-# Click to toggle.",
                buttons);
    }
}
