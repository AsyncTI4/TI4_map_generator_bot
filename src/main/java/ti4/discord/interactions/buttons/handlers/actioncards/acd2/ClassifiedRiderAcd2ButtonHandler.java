package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.RandomHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.emoji.CardEmojis;
import ti4.service.info.SecretObjectiveInfoService;

@UtilityClass
class ClassifiedRiderAcd2ButtonHandler {

    @ButtonHandler("resolveClassifiedRider")
    public static void resolveClassifiedRider(Player player, Game game, ButtonInteractionEvent event) {
        List<String> peekedSecrets = game.peekAtSecrets(3);
        if (peekedSecrets.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.classifiedRiderAcd2.deckEmpty")
                            .withPlayer(player)
                            .build(game));
            ButtonHelper.deleteMessage(event);
            return;
        }

        List<MessageEmbed> embeds = peekedSecrets.stream()
                .map(id -> Mapper.getSecretObjective(id).getRepresentationEmbed(true))
                .toList();
        List<Button> buttons = new ArrayList<>();
        for (String soId : peekedSecrets) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "resolveClassifiedRiderStep2_" + soId,
                    Msg.of("ac.effect.take.button").with("card", Arg.model(ModelType.SECRET_OBJECTIVE, soId)),
                    game,
                    CardEmojis.SecretObjective));
        }

        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageEmbedsToCardsInfoThread(
                player,
                Msg.of("ac.classifiedRiderAcd2.topCards")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("count", peekedSecrets.size())
                        .build(game),
                embeds);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                Msg.of("ac.classifiedRiderAcd2.choose")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                buttons);
    }

    @ButtonHandler("resolveClassifiedRiderStep2_")
    public static void resolveClassifiedRiderStep2(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String soId = buttonID.replace("resolveClassifiedRiderStep2_", "");
        if (!game.getSecretObjectives().contains(soId)) {
            Collections.shuffle(game.getSecretObjectives(), RandomHelper.current());
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    Msg.of("ac.classifiedRiderAcd2.unavailable")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(game));
            ButtonHelper.deleteMessage(event);
            return;
        }

        game.drawSpecificSecretObjective(soId, player.getUserID());
        Collections.shuffle(game.getSecretObjectives(), RandomHelper.current());
        ButtonHelper.deleteMessage(event);
        SecretObjectiveInfoService.sendSecretObjectiveInfo(game, player);
        MessageHelper.sendMessageToChannel(
                game.getActionsChannel(),
                Msg.of("ac.classifiedRiderAcd2.resolved")
                        .withFaction(player, PlayerForm.FACTION_EMOJI_OR_COLOR)
                        .build(game));
        MessageHelper.sendMessageToChannel(
                player.getCardsInfoThread(),
                Msg.of("ac.classifiedRiderAcd2.drew")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("card", Arg.model(ModelType.SECRET_OBJECTIVE, soId))
                        .build(game));
    }
}
