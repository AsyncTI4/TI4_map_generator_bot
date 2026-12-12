package ti4.service.objectives;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.lunarium.LunariumAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.lunarium.LunariumBreakthroughHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.SecretObjectiveHelper;
import ti4.helpers.StringHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.SecretObjectiveModel;
import ti4.service.emoji.CardEmojis;
import ti4.service.game.RoundOneService;
import ti4.service.info.SecretObjectiveInfoService;

@UtilityClass
public class DrawSecretService {

    public static void drawSO(GenericInteractionCreateEvent event, Game game, Player player) {
        drawSO(event, game, player, 1, true);
    }

    public static void drawSO(
            GenericInteractionCreateEvent event, Game game, Player player, int count, boolean useTnelis) {
        Msg drewMsg = Msg.of("status.secret.drew")
                .with("player", Arg.player(player, PlayerForm.REPRESENTATION))
                .with("count", Arg.count(count));
        String tnelisNote = "";
        if (useTnelis && player.hasAbility("plausible_deniability")) {
            tnelisNote = "Drew a " + (count == 1 ? "second" : StringHelper.ordinal(count + 1))
                    + " secret objective due to **Plausible Deniability**.";
            count++;
        }
        List<String> idsDrawn = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            idsDrawn.add(game.drawSecretObjective(player.getUserID()));
        }
        if (event != null) {
            MessageHelper.sendMessageToEventChannel(
                    event, Texts.getBean().render(drewMsg, Lang.of(event, game), game) + tnelisNote);
        }
        SecretObjectiveInfoService.sendSecretObjectiveInfo(game, player);
        if (player.hasAbility("multitasking")) {
            LunariumAbilityHandler.offerFactionSheetCCButtons(game, player);
        }
        if (player.hasUnlockedBreakthrough("lunariumbt")) {
            LunariumBreakthroughHandler.offerDarkSideExploitationButtons(game, player);
        }
        if (useTnelis && player.hasAbility("plausible_deniability")) {
            SecretObjectiveHelper.sendSODiscardButtons(player);
        }
        if (event instanceof ButtonInteractionEvent bevent
                && bevent.getUser().getId().equals(player.getUserID())) {
            List<MessageEmbed> soEmbeds = idsDrawn.stream()
                    .map(Mapper::getSecretObjective)
                    .filter(Objects::nonNull)
                    .map(SecretObjectiveModel::getRepresentationEmbed)
                    .toList();
            bevent.getHook()
                    .setEphemeral(true)
                    .sendMessage(Texts.getBean().render(Msg.of("status.secret.drewList"), Lang.of(player), game))
                    .addEmbeds(soEmbeds)
                    .queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    public static void dealStartingSecretObjectives(GenericInteractionCreateEvent event, Game game) {
        if (!game.isSecretsOnlyMode()) {
            dealSOToAll(event, 2, game);
            return;
        }
        SecretsOnlyService.addModeCards(game);
        SecretsOnlyService.offerStartingSecretObjectives(game);
        game.getRealPlayers().forEach(player -> offerSecretDrawAbilities(game, player));
        if (game.getRound() == 1) {
            RoundOneService.roundOne(event, game);
        }
    }

    private static void offerSecretDrawAbilities(Game game, Player player) {
        if (player.hasAbility("multitasking")) {
            LunariumAbilityHandler.offerFactionSheetCCButtons(game, player);
        }
        if (player.hasUnlockedBreakthrough("lunariumbt")) {
            LunariumBreakthroughHandler.offerDarkSideExploitationButtons(game, player);
        }
    }

    public static void dealSOToAll(GenericInteractionCreateEvent event, int count, Game game) {
        if (count > 0) {
            for (Player player : game.getRealPlayers()) {
                for (int i = 0; i < count; i++) {
                    game.drawSecretObjective(player.getUserID());
                }
                if (player.hasAbility("plausible_deniability")) {
                    game.drawSecretObjective(player.getUserID());
                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            player.getRepresentation()
                                    + " due to **Plausible Deniability**, you were dealt an extra secret objective. Thus, you must also discard an extra secret objective.");
                }
                offerSecretDrawAbilities(game, player);
                SecretObjectiveInfoService.sendSecretObjectiveInfoWithHeaderText(
                        game,
                        player,
                        Texts.getBean()
                                .render(
                                        Msg.of("status.secret.dealtHeader")
                                                .with("player", Arg.player(player, PlayerForm.UNFOGGED)),
                                        Lang.of(player),
                                        game),
                        game.getRound() == 1,
                        false);
            }
        }
        MessageHelper.sendMessageToChannel(
                game.getMainGameChannel(),
                Msg.of("status.secret.dealtToAll")
                        .with("count", Arg.raw(String.valueOf(count)))
                        .with("emoji", Arg.raw(CardEmojis.SecretObjective.toString())),
                game);
        if (game.getRound() == 1) {
            RoundOneService.roundOne(event, game);
        }
    }
}
