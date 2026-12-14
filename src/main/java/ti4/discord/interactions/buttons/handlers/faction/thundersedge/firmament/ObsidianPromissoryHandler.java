package ti4.discord.interactions.buttons.handlers.faction.thundersedge.firmament;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperHeroes;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

@UtilityClass
public class ObsidianPromissoryHandler {

    private static final String MALEVOLENCY = "malevolency";

    public static boolean losesFleetTokenToMalevolency(Player player) {
        return player.getPromissoryNotes().containsKey(MALEVOLENCY) && !player.ownsPromissoryNote(MALEVOLENCY);
    }

    public static void notifyMalevolencyReceived(Player receiver, String pnAlias) {
        if (!MALEVOLENCY.equals(pnAlias) || !losesFleetTokenToMalevolency(receiver)) return;
        MessageHelper.sendMessageToChannel(
                receiver.getCardsInfoThread(),
                "## " + receiver.getRepresentationUnfogged() + ", you received _Malevolency_. At the end of the"
                        + " status phase, you will remove 1 command token from your fleet pool. At the end of one of"
                        + " your tactical actions, you may spend 1 influence to give it to one of your neighbors.");
    }

    public static void sendStatusPhaseReminder(Player player) {
        if (!losesFleetTokenToMalevolency(player)) return;
        if (!player.getMahactCC().isEmpty()) {
            sendMahactFleetTokenReminder(player);
            return;
        }
        MessageHelper.sendMessageToChannel(
                player.getCardsInfoThread(),
                "## " + player.getRepresentationUnfogged() + ", a reminder you should gain 1 fewer command token"
                        + " here due to _Malevolency_.");
    }

    public static void sendMahactFleetTokenReminder(Player player) {
        MessageHelper.sendMessageToChannel(
                player.getCardsInfoThread(),
                "## " + player.getRepresentationUnfogged() + " you should gain your normal amount of tokens now, and"
                        + " then you will have the option to lose your own or another player's command token from your"
                        + " fleet pool due to _Malevolency_. Plan accordingly.");
    }

    public static void offerPassAtEndOfTacticalAction(Player player) {
        if (!player.hasPlayablePromissoryInHand(MALEVOLENCY)) return;
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green("resolvePNPlay_" + MALEVOLENCY, "Play Malevolency"));
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannel(
                player.getCardsInfoThread(),
                player.getRepresentationUnfogged() + ", a reminder you have _Malevolency_ promissory note; now is"
                        + " the window to cackle evilly and pass it on if you so wish.",
                buttons);
    }

    public static void resolvePlay(Game game, Player player, GenericInteractionCreateEvent event) {
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getFactionEmojiOrColor() + " is paying 1 influence to pass _Malevolency_ to a neighbor.");
        List<Button> buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, "inf");
        buttons.add(Buttons.DONE_EXHAUSTING_PLANETS_SPIT_IT_OUT);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Texts.getBean().render(Msg.of("common.game.influence"), Lang.of(game), game),
                buttons);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        List<Button> neighborButtons = new ArrayList<>();
        for (Player p2 : player.getAbilityNeighbours()) {
            neighborButtons.add(Buttons.green(
                    player.factionButtonChecker() + "passMalevolencyTo_" + p2.getFaction(),
                    p2.getFactionNameOrColor()));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", please choose the neighbor to pass the note to.",
                neighborButtons);
    }

    @ButtonHandler("passMalevolencyTo")
    public static void passMalevolencyTo(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Integer malevolencyIndex = player.getPromissoryNotes().get(MALEVOLENCY);
        if (malevolencyIndex == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing() + ", you do not have _Malevolency_ in your hand to pass.");
            return;
        }
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        if (p2 == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.obsidianPromissory.couldNotResolveNeighborPass"),
                                    Lang.of(game),
                                    game));
            return;
        }
        String id = "naaluHeroSend_" + p2.getFaction() + "_" + malevolencyIndex;
        ButtonHelperHeroes.resolveNaaluHeroSend(player, game, id, event);
    }
}
