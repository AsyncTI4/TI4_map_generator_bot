package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.UnusedCommanderHelper;
import ti4.i18n.Arg;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;

@UtilityClass
class AllianceRiderAcd2ButtonHandler {

    private static final String ALLIANCE_RIDER_CURRENT_ALLY = "allianceRiderCurrentAlly";
    private static final String ALLIANCE_RIDER_PURGED_ALLIES = "allianceRiderPurgedAllies";

    @ButtonHandler("allianceRiderRandomAlly")
    public static void resolveAllianceRiderRandomAlly(Player player, Game game, ButtonInteractionEvent event) {
        Set<String> purgedAllies = new HashSet<>(getStoredCommanderList(game, ALLIANCE_RIDER_PURGED_ALLIES));
        String allyCommander = UnusedCommanderHelper.getUnusedCommander(game, purgedAllies);
        if (allyCommander == null || allyCommander.isBlank()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.allianceRiderAcd2.noneAvailable")
                            .withPlayer(player)
                            .build(game));
            return;
        }

        game.setStoredValue(ALLIANCE_RIDER_CURRENT_ALLY, allyCommander);
        ButtonHelper.deleteMessage(event);

        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.blue(
                player.factionButtonChecker() + "allianceRiderGainAlly",
                Msg.of("ac.allianceRiderAcd2.gainAlly.button"),
                game));
        buttons.add(Buttons.red(
                player.factionButtonChecker() + "allianceRiderPurgeAlly",
                Msg.of("ac.allianceRiderAcd2.purgeAlly.button"),
                game));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.allianceRiderAcd2.choose").withPlayer(player).build(game),
                buttons);
        MessageHelper.sendMessageToChannelWithEmbed(
                player.getCorrectChannel(),
                Msg.of("ac.allianceRiderAcd2.revealed").withPlayer(player).build(game),
                Mapper.getLeader(allyCommander).getRepresentationEmbed());
    }

    @ButtonHandler("allianceRiderGainAlly")
    public static void resolveAllianceRiderGainAlly(Player player, Game game, ButtonInteractionEvent event) {
        String allyCommander = game.getStoredValue(ALLIANCE_RIDER_CURRENT_ALLY);
        if (allyCommander.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.allianceRiderAcd2.nothingToGain")
                            .withPlayer(player)
                            .build(game));
            return;
        }

        if (player.hasLeader(allyCommander)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.allianceRiderAcd2.alreadyInPlay")
                            .withPlayer(player)
                            .build(game));
            game.setStoredValue(ALLIANCE_RIDER_CURRENT_ALLY, "");
            return;
        }

        player.addLeader(allyCommander);
        game.addFakeCommander(allyCommander);
        player.getLeader(allyCommander).ifPresent(leader -> leader.setLocked(false));
        game.setStoredValue(ALLIANCE_RIDER_CURRENT_ALLY, "");
        ButtonHelper.deleteMessage(event);

        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.allianceRiderAcd2.gained")
                        .withPlayer(player)
                        .with("ally", Arg.model(ModelType.LEADER, allyCommander))
                        .build(game));
    }

    @ButtonHandler("allianceRiderPurgeAlly")
    public static void resolveAllianceRiderPurgeAlly(Player player, Game game, ButtonInteractionEvent event) {
        String allyCommander = game.getStoredValue(ALLIANCE_RIDER_CURRENT_ALLY);
        if (allyCommander.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.allianceRiderAcd2.nothingToPurge")
                            .withPlayer(player)
                            .build(game));
            return;
        }

        Set<String> purgedAllies = new HashSet<>(getStoredCommanderList(game, ALLIANCE_RIDER_PURGED_ALLIES));
        purgedAllies.add(allyCommander);
        game.setStoredValue(ALLIANCE_RIDER_PURGED_ALLIES, String.join(",", purgedAllies));
        game.setStoredValue(ALLIANCE_RIDER_CURRENT_ALLY, "");
        ButtonHelper.deleteMessage(event);

        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.allianceRiderAcd2.purged")
                        .withPlayer(player)
                        .with("ally", Arg.model(ModelType.LEADER, allyCommander))
                        .build(game));
    }

    private static List<String> getStoredCommanderList(Game game, String storageKey) {
        String storedValue = game.getStoredValue(storageKey);
        if (storedValue.isBlank()) {
            return new ArrayList<>();
        }
        return new ArrayList<>(List.of(storedValue.split(",")));
    }
}
