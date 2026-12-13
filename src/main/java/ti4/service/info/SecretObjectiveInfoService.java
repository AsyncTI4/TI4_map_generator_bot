package ti4.service.info;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Helper;
import ti4.helpers.SecretObjectiveHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.SecretObjectiveModel;
import ti4.service.emoji.CardEmojis;
import ti4.service.objectives.fog.FogSecrets;

@UtilityClass
public class SecretObjectiveInfoService {

    public static void sendSecretObjectiveInfo(Game game, Player player, ButtonInteractionEvent event) {
        sendSecretObjectiveInfo(game, player, event, false, false);
    }

    public static void sendSecretObjectiveInfo(
            Game game,
            Player player,
            ButtonInteractionEvent event,
            boolean autoDiscardButtons,
            boolean autoScoreButtons) {
        String headerText = Texts.getBean().render(CardsInfoService.header(player, event), Lang.of(player), game);
        sendSecretObjectiveInfoWithHeaderText(game, player, headerText, autoDiscardButtons, autoScoreButtons);
    }

    public static void sendSecretObjectiveInfo(Game game, Player player, SlashCommandInteractionEvent event) {
        sendSecretObjectiveInfo(game, player, event, false, false);
    }

    public static void sendSecretObjectiveInfo(
            Game game,
            Player player,
            SlashCommandInteractionEvent event,
            boolean autoDiscardButtons,
            boolean autoScoreButtons) {
        String headerText = Texts.getBean().render(CardsInfoService.header(player, event), Lang.of(player), game);
        sendSecretObjectiveInfoWithHeaderText(game, player, headerText, autoDiscardButtons, autoScoreButtons);
    }

    public static void sendSecretObjectiveInfo(Game game, Player player) {
        sendSecretObjectiveInfo(game, player, false, false);
    }

    public static void sendSecretObjectiveInfoWithHeaderText(
            Game game, Player player, String headerText, boolean autoDiscardButtons, boolean autoScoreButtons) {
        MessageHelper.sendMessageToPlayerCardsInfoThread(player, headerText);
        sendSecretObjectiveInfo(game, player, autoDiscardButtons, autoScoreButtons);
    }

    public static void sendSecretObjectiveInfo(
            Game game, Player player, boolean autoDiscardButtons, boolean autoScoreButtons) {
        // SO INFO
        MessageHelper.sendMessageToPlayerCardsInfoThread(
                player, getSecretObjectiveCardInfo(game, player, Lang.of(player)));

        if (player.getSecretsUnscored().isEmpty()) return;

        // SCORE/DISCARD BUTTONS
        boolean canScore = autoScoreButtons || game.isSecretObjectiveScoringOpen();
        List<Button> buttons = new ArrayList<>();
        if (autoScoreButtons) {
            buttons.addAll(SecretObjectiveHelper.getUnscoredSecretObjectiveButtons(player));
        } else {
            Button scoreB =
                    Buttons.red("get_so_score_buttons", Msg.of("cardsinfo.secret.score.button"), Lang.of(player));
            if (canScore) buttons.add(scoreB);
        }
        Msg secretMsg = canScore ? Msg.of("cardsinfo.secret.choose") : Msg.of("cardsinfo.secret.onlyDiscard");
        if (autoDiscardButtons) {
            buttons.addAll(SecretObjectiveHelper.getUnscoredSecretObjectiveDiscardButtons(player));
        } else {
            Button discardB =
                    Buttons.blue("get_so_discard_buttons", Msg.of("cardsinfo.secret.discard.button"), Lang.of(player));
            buttons.add(discardB);
        }
        if (player.hasAbility("safe_harbor")) {
            buttons.add(Buttons.green("drawHeistObj_1", Msg.of("cardsinfo.secret.heistOne.button"), Lang.of(player)));
            buttons.add(Buttons.green("drawHeistObj_2", Msg.of("cardsinfo.secret.heistTwo.button"), Lang.of(player)));
            buttons.add(Buttons.gray("revealHeistObj", Msg.of("cardsinfo.secret.heistReveal.button"), Lang.of(player)));
            buttons.add(Buttons.red("removeHeistObj", Msg.of("cardsinfo.secret.heistRemove.button"), Lang.of(player)));
        }

        ThreadChannel cardsInfoThreadChannel = player.getCardsInfoThread();
        MessageHelper.sendMessageToChannelWithButtons(
                cardsInfoThreadChannel, secretMsg, Lang.of(player), game, buttons);
    }

    public static String getSecretObjectiveCardInfo(Game game, Player player) {
        return getSecretObjectiveCardInfo(game, player, Lang.of(player));
    }

    public static String phaseLabel(String phase, SupportedLanguage language) {
        return Texts.getBean().render(Msg.of("cardsinfo.secret.phase").with("phase", phase), language, null);
    }

    private static String getSecretObjectiveCardInfo(Game game, Player player, SupportedLanguage language) {

        Map<String, Integer> scoredSecretObjective = new LinkedHashMap<>(player.getSecretsScored());
        for (String id : game.getSoToPoList()) {
            scoredSecretObjective.remove(id);
        }
        StringBuilder sb = new StringBuilder();
        int index = 1;

        // SCORED SECRET OBJECTIVES
        sb.append(Texts.getBean().render(Msg.of("cardsinfo.secret.scored"), language, game))
                .append(player.getSoScored());
        if (!game.isSecretsOnlyMode()) {
            sb.append('/').append(player.getMaxSOCount());
        }
        sb.append("):").append('\n');
        if (scoredSecretObjective.isEmpty()) {
            sb.append(Texts.getBean().render(Msg.of("cardsinfo.secret.none"), language, game));
        } else {
            for (Map.Entry<String, Integer> so : scoredSecretObjective.entrySet()) {
                SecretObjectiveModel soModel = Mapper.getSecretObjective(so.getKey());
                sb.append(index)
                        .append("\\. ")
                        .append(CardEmojis.SecretObjectiveAlt)
                        .append(" _")
                        .append(soModel.localizedName(language))
                        .append("_ `(")
                        .append(so.getValue())
                        .append(")`\n");
                index++;
            }
        }
        sb.append('\n');

        return sb.append(unscoredSecrets(game, player, language, index)).toString();
    }

    static String unscoredSecrets(Game game, Player player, SupportedLanguage language, int index) {
        StringBuilder sb = new StringBuilder();
        Map<String, Integer> secretObjective = player.getSecrets();
        // UNSCORED SECRET OBJECTIVES
        sb.append(Texts.getBean().render(Msg.of("cardsinfo.secret.unscored"), language, game));
        if (game.isSecretsOnlyMode()) {
            sb.append(" (")
                    .append(player.getSecretsUnscored().size())
                    .append('/')
                    .append(player.getMaxSOCount())
                    .append(')');
        }
        sb.append(":__").append('\n');
        if (secretObjective != null) {
            if (secretObjective.isEmpty()) {
                sb.append(Texts.getBean().render(Msg.of("cardsinfo.secret.none"), language, game));
            } else {
                for (Map.Entry<String, Integer> so : secretObjective.entrySet()) {
                    SecretObjectiveModel soModel = Mapper.getSecretObjective(so.getKey());
                    sb.append(index)
                            .append("\\. ")
                            .append(CardEmojis.SecretObjectiveAlt)
                            .append(" _")
                            .append(soModel.localizedName(language))
                            .append("_ - ")
                            .append(phaseLabel(soModel.getPhase(), language))
                            .append(" `(")
                            .append(Helper.leftpad("" + so.getValue(), 3))
                            .append(")`\n> ")
                            .append(soModel.getText());
                    if (soModel.getPoints() > 1) {
                        sb.append(" (")
                                .append(soModel.getPoints())
                                .append(" "
                                        + Texts.getBean().render(Msg.of("cardsinfo.secret.points"), language, game));
                    }
                    index++;

                    int threshold = ListPlayerInfoService.getObjectiveThreshold(so.getKey(), game);
                    if (threshold > 0 && FogSecrets.isFogSecret(game, so.getKey())) {
                        if (ListPlayerInfoService.getPlayerProgressOnObjective(so.getKey(), game, player)
                                >= threshold) {
                            sb.append(" ✅");
                        }
                    } else if (threshold > 0) {
                        sb.append(" (")
                                .append(ListPlayerInfoService.getPlayerProgressOnObjective(so.getKey(), game, player))
                                .append('/')
                                .append(threshold)
                                .append(")");
                    }
                    if (soModel.getNotes() != null) {
                        sb.append("\n> -# [").append(soModel.getNotes()).append("]");
                    }
                    sb.append('\n');
                }
            }
        }
        return sb.toString();
    }

    public static String getSecretObjectiveRepresentationShort(String soID) {
        StringBuilder sb = new StringBuilder();
        SecretObjectiveModel so = Mapper.getSecretObjective(soID);
        String soName = so.getName();
        sb.append(CardEmojis.SecretObjectiveAlt)
                .append("_")
                .append(soName)
                .append("_")
                .append('\n');
        return sb.toString();
    }

    public static String getSecretObjectiveRepresentationNoNewLine(String soID, SupportedLanguage language) {
        return getSecretObjectiveRepresentation(soID, false, language);
    }

    public static String getSecretObjectiveRepresentation(String soID) {
        return getSecretObjectiveRepresentation(soID, SupportedLanguage.EN);
    }

    public static String getSecretObjectiveRepresentation(String soID, SupportedLanguage language) {
        return getSecretObjectiveRepresentation(soID, true, language);
    }

    private static String getSecretObjectiveRepresentation(String soID, boolean newLine, SupportedLanguage language) {
        StringBuilder sb = new StringBuilder();
        SecretObjectiveModel so = Mapper.getSecretObjective(soID);
        if (so == null) {
            return "Unknown Secret Objective: " + soID;
        }
        String soName = so.localizedName(language);
        String soPhase = so.getPhase();
        String soDescription = so.getText();
        sb.append(CardEmojis.SecretObjectiveAlt)
                .append("_")
                .append(soName)
                .append("_")
                .append(" (")
                .append(phaseLabel(soPhase, language))
                .append("): ")
                .append(soDescription);
        if (so.getNotes() != null) {
            sb.append("\n> -# [").append(so.getNotes()).append("]");
        }
        if (newLine) {
            sb.append('\n');
        }
        return sb.toString();
    }
}
