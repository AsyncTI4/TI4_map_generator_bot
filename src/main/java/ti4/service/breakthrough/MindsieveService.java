package ti4.service.breakthrough;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.PromissoryNoteHelper;
import ti4.helpers.RegexHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.PromissoryNoteModel;
import ti4.model.StrategyCardModel;
import ti4.service.button.ReactionService;
import ti4.service.emoji.FactionEmojis;
import ti4.service.megagame.MegagameGroupService;
import ti4.service.regex.RegexService;
import ti4.service.strategycard.StrategyCardMessageService;
import ti4.service.transaction.HubrisAllianceRule;
import ti4.service.transaction.SendPromissoryService;

@UtilityClass
public class MindsieveService {
    private final String id = "naalubt";

    public String mindsieve() {
        return Mapper.getBreakthrough(id).getNameRepresentation();
    }

    public boolean canUseMindsieve(Player naalu, Player primary, StrategyCardModel scModel) {
        if (primary == null || scModel == null || scModel.usesAutomationForSCID("pok1leadership")) return false;
        if (!naalu.hasUnlockedBreakthrough(id)) return false;
        for (String pn : naalu.getPromissoryNotes().keySet()) {
            PromissoryNoteModel model = Mapper.getPromissoryNote(pn);
            if (naalu.getPromissoryNotesInPlayArea().contains(pn) || !ownerInGroup(naalu, pn)) continue;
            if (hidesAllianceFrom(naalu.getGame(), primary, model)) continue;
            return true;
        }
        return false;
    }

    private static boolean hidesAllianceFrom(Game game, Player primary, PromissoryNoteModel model) {
        return !game.isFowMode() && "Alliance".equals(model.getName()) && primary.hasAbility("hubris");
    }

    private static boolean ownerInGroup(Player naalu, String pn) {
        Game game = naalu.getGame();
        return !MegagameGroupService.isActive(game)
                || MegagameGroupService.allowsTarget(game, naalu, game.getPNOwner(pn));
    }

    public void serveMindsieveButtons(Game game, Player naalu, int sc) {
        Player primary = game.getPlayerFromSC(sc);
        StrategyCardModel scModel = game.getStrategyCardModelByInitiative(sc).orElse(null);
        if (!canUseMindsieve(naalu, primary, scModel)) return;

        StringBuilder msg = new StringBuilder(naalu.getRepresentation())
                .append(" since you have ")
                .append(mindsieve())
                .append(" you may send a promissory note to ")
                .append(primary.getColorIfCanSeeStats(naalu))
                .append(" instead of spending a command token to follow **")
                .append(scModel.getName())
                .append("**. If you wish to do so, please choose which promissory note to send.");

        List<Button> buttons = new ArrayList<>();
        for (String pn : naalu.getPromissoryNotes().keySet()) {
            PromissoryNoteModel model = Mapper.getPromissoryNote(pn);
            if (naalu.getPromissoryNotesInPlayArea().contains(pn) || !ownerInGroup(naalu, pn)) continue;
            if (hidesAllianceFrom(game, primary, model)) {
                String fmt = "\n-# Since they %s, you cannot send them your _Alliance_ promissory note.";
                String reason = game.isFrankenGame() ? "have the **Hubris** ability" : "are playing Mahact";
                msg.append(String.format(fmt, reason));
                continue;
            }
            Player owner = game.getPNOwner(pn);
            buttons.add(Buttons.green(
                    "mindsieveFollow_" + sc + "_" + pn,
                    "Send " + model.getName(),
                    PromissoryNoteHelper.ownerEmoji(game, owner, pn)));
        }
        buttons.add(
                Buttons.DONE_DELETE_BUTTONS.withLabel("Decline Mindsieve").withEmoji(FactionEmojis.Naalu.asEmoji()));
        MessageHelper.sendMessageToChannelWithButtons(naalu.getCardsInfoThread(), msg.toString(), buttons);
    }

    @ButtonHandler("mindsieveFollow_")
    private void followWithMindsieve(ButtonInteractionEvent event, Game game, Player naalu, String buttonID) {
        String regex = "mindsieveFollow_" + RegexHelper.intRegex("sc") + "_" + RegexHelper.pnRegex(game, naalu);
        RegexService.runMatcher(
                regex,
                buttonID,
                matcher -> {
                    int sc = Integer.parseInt(matcher.group("sc"));
                    String pn = matcher.group("pn");

                    Player primary = game.getPlayerFromSC(sc);
                    StrategyCardModel scModel =
                            game.getStrategyCardModelByInitiative(sc).orElse(null);
                    if (primary == null || scModel == null) {
                        MessageHelper.sendMessageToChannel(
                                event.getMessageChannel(),
                                Texts.getBean()
                                        .render(
                                                Msg.of("common.mindsieve.noPlayerCurrentlyHoldsStrategy"),
                                                Lang.of(game),
                                                game));
                        ButtonHelper.deleteMessage(event);
                        return;
                    }
                    if (HubrisAllianceRule.refuses(primary, pn)) {
                        MessageHelper.sendMessageToChannel(
                                naalu.getCardsInfoThread(), HubrisAllianceRule.refusal(naalu, primary));
                        return;
                    }
                    SendPromissoryService.sendPromissoryToPlayer(event, game, naalu, primary, pn);

                    if (!naalu.getFollowedSCs().contains(sc))
                        ButtonHelperFactionSpecific.resolveVadenSCDebt(naalu, sc, game, event);
                    naalu.addFollowedSC(sc, event);

                    StrategyCardMessageService.getStrategyCardMessage(game.getName(), game.getRound(), sc)
                            .ifPresent(scMessage ->
                                    ReactionService.addReaction(naalu, false, null, null, scMessage.messageId(), game));

                    if (game.isFowMode()) {
                        String privateMsg = naalu.getRepresentationUnfogged() + " sent a promissory note to "
                                + primary.getColorIfCanSeeStats(naalu) + " via " + mindsieve()
                                + " to perform the secondary ability of **" + scModel.getName()
                                + "** without spending a command token.";
                        MessageHelper.sendMessageToChannel(naalu.getCorrectChannel(), privateMsg);
                    } else {
                        MessageChannel scChannel = ButtonHelper.getSCFollowChannel(game, naalu, sc);
                        String publicMsg = naalu.getRepresentationUnfogged() + " sent a promissory note to "
                                + primary.getRepresentationUnfogged() + " via " + mindsieve()
                                + " to perform the secondary ability of **" + scModel.getName()
                                + "** without spending a command token.";
                        MessageHelper.sendMessageToChannel(scChannel, publicMsg);
                    }
                    ButtonHelper.deleteMessage(event);
                },
                e -> {
                    String message = "Failed to send promissory note using _Mindsieve_. ";
                    message += "Are you sure you still have that promissory note in your hand?";
                    MessageHelper.sendMessageToChannel(event.getMessageChannel(), message);
                });
    }
}
