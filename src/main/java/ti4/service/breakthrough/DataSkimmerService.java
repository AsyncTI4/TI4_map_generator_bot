package ti4.service.breakthrough;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ActionCardHelper.ACStatus;
import ti4.helpers.ButtonHelper;
import ti4.helpers.NewStuffHelper;
import ti4.helpers.RegexHelper;
import ti4.i18n.Arg;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.ActionCardModel;
import ti4.model.Mapper;
import ti4.service.decks.ShowActionCardsService;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.FactionEmojis;
import ti4.service.leader.agent.modules.homebrew.wftv.ArvaxiAgent;

@UtilityClass
public class DataSkimmerService {

    static String skimmerName(Game game) {
        return Mapper.getBreakthrough("ralnelbt").localizedName(Lang.of(game));
    }

    public static void fixDataSkimmer(Game game, Player ralnel) {
        if (!ralnel.hasUnlockedBreakthrough("ralnelbt")) return;
        String factionChecker = ralnel.factionButtonChecker();

        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(
                factionChecker + "dataSkimmer_page0",
                Msg.of("common.actionMenu.use.button").with("name", skimmerName(game)),
                Lang.of(game),
                FactionEmojis.Ralnel));
        buttons.add(Buttons.red(
                factionChecker + "discardDataSkimmer",
                Msg.of("faction.dataSkimmer.discard.button").with("name", skimmerName(game)),
                Lang.of(game),
                CardEmojis.getACEmoji(game)));
        buttons.add(Buttons.doneDeleteButtons(Lang.of(game)));

        String message = Msg.of("faction.dataSkimmer.interact")
                .with("warning", Arg.yesNo(!ralnel.isPassed()))
                .with("name", skimmerName(game))
                .build(game);
        MessageHelper.sendMessageToChannelWithButtons(ralnel.getCorrectChannel(), message, buttons);
    }

    private static List<Button> getPickCardButtons(Game game, Player ralnel, String buttonPrefix) {
        List<Button> pickButtons = new ArrayList<>();
        Set<String> names = new HashSet<>();
        List<Entry<String, ActionCardModel>> cards = game.getDiscardACStatus().entrySet().stream()
                .filter(entry -> entry.getValue() == ACStatus.ralnelbt)
                .map(entry -> Map.entry(entry.getKey(), Mapper.getActionCard(entry.getKey())))
                .filter(entry -> names.add(entry.getValue().getName())) // filter duplicate names
                .sorted(Comparator.comparing(e -> e.getValue().getName()))
                .toList();
        cards.forEach(entry -> {
            String key = entry.getKey();
            ActionCardModel acModel = entry.getValue();
            int acNum = game.getDiscardActionCards().get(key);
            Button pick = Buttons.green(
                    buttonPrefix + "draw" + acNum, acModel.localizedName(Lang.of(game)), CardEmojis.getACEmoji(game));
            pickButtons.add(pick);
        });
        return pickButtons;
    }

    @ButtonHandler("dataSkimmer_")
    private static void handleDataSkimmer(ButtonInteractionEvent event, Game game, Player ralnel, String buttonID) {
        String buttonPrefix = ralnel.factionButtonChecker() + "dataSkimmer_";
        List<Button> pickButtons = getPickCardButtons(game, ralnel, buttonPrefix);
        List<Button> peekButton = List.of(
                Buttons.gray("peekDataSkimmer", Msg.of("faction.seeCardsDataSkimmer.button"), Lang.of(game), "👀"));

        String message = Msg.of(pickButtons.isEmpty() ? "faction.dataSkimmer.empty" : "faction.dataSkimmer.pick")
                .with("name", skimmerName(game))
                .build(game);
        if (NewStuffHelper.checkAndHandlePaginationChange(
                null, ralnel.getCorrectChannel(), pickButtons, peekButton, message, buttonPrefix, buttonID)) {
            ButtonHelper.deleteMessage(event);
            return; // no further handling necessary
        }

        String drawRegex = "dataSkimmer_draw" + RegexHelper.intRegex("ac");
        Matcher drawMatcher = Pattern.compile(drawRegex).matcher(buttonID);
        if (drawMatcher.matches()) {
            int acIndex = Integer.parseInt(drawMatcher.group("ac"));
            pickCardFromDiscard(game, ralnel, acIndex);
            discardCardsOnDataSkimmer(game, ralnel);
            ButtonHelper.deleteMessage(event);
        }
    }

    private static void pickCardFromDiscard(Game game, Player ralnel, int acNum) {
        String acID = ActionCardHelper.getDiscardedAcID(game, acNum);

        if (game.pickActionCard(ralnel.getUserID(), acNum)) {
            ActionCardModel acModel = Mapper.getActionCard(acID);
            String msg = Msg.of("faction.dataSkimmer.picked")
                    .withPlayer(ralnel)
                    .with("card", acModel.localizedName(Lang.of(game)))
                    .with("name", skimmerName(game))
                    .build(game);
            MessageHelper.sendMessageToChannel(ralnel.getCorrectChannel(), msg);
        } else {
            String msg = Msg.of("faction.dataSkimmer.pickFailed")
                    .with("name", skimmerName(game))
                    .build(game);
            MessageHelper.sendMessageToChannel(ralnel.getCorrectChannel(), msg);
        }
    }

    @ButtonHandler("discardDataSkimmer")
    private static void discardCardsOnDataSkimmer(Game game, Player ralnel) {
        if (!ralnel.hasUnlockedBreakthrough("ralnelbt")) return;

        List<String> discarded = new ArrayList<>();
        List<Entry<String, ACStatus>> pile =
                new ArrayList<>(game.getDiscardACStatus().entrySet());
        for (Entry<String, ACStatus> discard : pile) {
            if (discard.getValue() == ACStatus.ralnelbt) {
                discarded.add(discard.getKey());
                game.getDiscardACStatus().remove(discard.getKey());
            }
        }
        ActionCardHelper.serveReverseEngineerButtons(game, ralnel, discarded);
        discarded.forEach(acID -> ArvaxiAgent.postAgentOfferButtons(game, ralnel, acID));
    }

    @ButtonHandler(value = "peekDataSkimmer", save = false)
    public static void peekDataSkimmer(ButtonInteractionEvent event, Game game, Player player) {
        if (ActionCardHelper.hidesUnplayedDiscards(game, player)
                && (player == null || !player.hasUnlockedBreakthrough("ralnelbt"))) {
            event.getHook()
                    .sendMessage(Msg.of("faction.dataSkimmer.holderOnly")
                            .with("name", skimmerName(game))
                            .build(game))
                    .setEphemeral(true)
                    .queue(null, BotLogger::catchRestError);
            return;
        }
        String dataSkimmerText = ShowActionCardsService.getDataSkimmerDiscardText(game, true);
        List<String> splits = MessageHelper.splitLargeText(dataSkimmerText, 2000);
        for (String split : splits) {
            event.getHook().sendMessage(split).setEphemeral(true).queue(null, BotLogger::catchRestError);
        }
    }
}
