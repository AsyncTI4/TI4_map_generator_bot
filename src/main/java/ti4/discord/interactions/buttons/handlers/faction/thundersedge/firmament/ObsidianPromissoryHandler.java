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
import ti4.message.MessageHelper;
import ti4.model.Mapper;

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
                Msg.of("faction.obsidianPromissory.received")
                        .with("player", receiver.getRepresentationUnfogged())
                        .build(receiver));
    }

    public static void sendStatusPhaseReminder(Player player) {
        if (!losesFleetTokenToMalevolency(player)) return;
        if (!player.getMahactCC().isEmpty()) {
            sendMahactFleetTokenReminder(player);
            return;
        }
        MessageHelper.sendMessageToChannel(
                player.getCardsInfoThread(),
                Msg.of("faction.obsidianPromissory.statusReminder")
                        .with("player", player.getRepresentationUnfogged())
                        .build(player));
    }

    public static void sendMahactFleetTokenReminder(Player player) {
        MessageHelper.sendMessageToChannel(
                player.getCardsInfoThread(),
                Msg.of("faction.obsidianPromissory.mahactReminder")
                        .with("player", player.getRepresentationUnfogged())
                        .build(player));
    }

    public static void offerPassAtEndOfTacticalAction(Player player) {
        if (!player.hasPlayablePromissoryInHand(MALEVOLENCY)) return;
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(
                "resolvePNPlay_" + MALEVOLENCY,
                Msg.of("transaction.pn.play.button")
                        .with("pn", Mapper.getPromissoryNote(MALEVOLENCY).localizedName(Lang.of(player))),
                Lang.of(player)));
        buttons.add(Buttons.declineDeleteButtons(Lang.of(player)));
        MessageHelper.sendMessageToChannel(
                player.getCardsInfoThread(),
                Msg.of("faction.obsidianPromissory.passWindow")
                        .with("player", player.getRepresentationUnfogged())
                        .build(player),
                buttons);
    }

    public static void resolvePlay(Game game, Player player, GenericInteractionCreateEvent event) {
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("faction.obsidianPromissory.paying")
                        .with("player", player.getFactionEmojiOrColor())
                        .build(game));
        List<Button> buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, "inf");
        buttons.add(Buttons.doneExhaustingPlanetsSpitItOut(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(), Msg.of("common.spend1Influence").build(game), buttons);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        List<Button> neighborButtons = new ArrayList<>();
        for (Player p2 : player.getAbilityNeighbours()) {
            neighborButtons.add(Buttons.green(
                    player.factionButtonChecker() + "passMalevolencyTo_" + p2.getFaction(),
                    p2.getFactionNameOrColor()));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("faction.obsidianPromissory.chooseNeighbor")
                        .with("player", player.getRepresentation())
                        .build(game),
                neighborButtons);
    }

    @ButtonHandler("passMalevolencyTo")
    public static void passMalevolencyTo(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Integer malevolencyIndex = player.getPromissoryNotes().get(MALEVOLENCY);
        if (malevolencyIndex == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("faction.obsidianPromissory.notInHand")
                            .with("player", player.getRepresentationNoPing())
                            .build(game));
            return;
        }
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        if (p2 == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("faction.obsidianPromissory.couldNotResolveNeighborPass")
                            .build(game));
            return;
        }
        String id = "naaluHeroSend_" + p2.getFaction() + "_" + malevolencyIndex;
        ButtonHelperHeroes.resolveNaaluHeroSend(player, game, id, event);
    }
}
