package ti4.service.game;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.settings.users.UserSettingsManager;

@UtilityClass
public class GameSurveyService {

    static String displayAnswer(Game game, String answer) {
        Msg label = switch (answer) {
            case "No Whispers" -> Msg.of("status.survey.answer.none");
            case "Limited Whispers" -> Msg.of("status.survey.answer.limited");
            case "Unlimited Whispers" -> Msg.of("status.survey.answer.all");
            case "Purge Supports" -> Msg.of("status.survey.answer.purge");
            case "Ban Support Swaps" -> Msg.of("status.survey.answer.swaps");
            case "Keep Default Rules" -> Msg.of("status.survey.answer.standard");
            case "Unanimous Agreement" -> Msg.of("status.survey.answer.unanimous");
            case "Majority Agreement" -> Msg.of("status.survey.answer.majority");
            case "3rd Party Arbitration" -> Msg.of("status.survey.answer.moderator");
            case "Might Win Make In Any Position" -> Msg.of("status.survey.answer.any");
            case "May Winmake If Cannot Win" -> Msg.of("status.survey.answer.lost");
            case "Will Not Winmake" -> Msg.of("status.survey.answer.never");
            case "Dislike Space Risk More" -> Msg.of("status.survey.answer.risk");
            case "Dislike Boat Float More" -> Msg.of("status.survey.answer.passive");
            case "No Strong Feelings" -> Msg.of("status.survey.answer.both");
            case "No Preference", "No Prefeference" -> Msg.of("status.survey.answer.empty");
            default -> null;
        };
        return label == null ? answer : Texts.getBean().render(label, Lang.of(game), game);
    }

    static List<Button> getUserSurveyButtons(String buttonID, SupportedLanguage language) {
        String questionNum = buttonID.split("_")[2];
        List<Button> buttons = new ArrayList<>();

        switch (questionNum) {
            case "1" -> {
                buttons.add(Buttons.red("answerSurvey_No Whispers_2", Msg.of("status.survey.answer.none"), language));
                buttons.add(Buttons.blue(
                        "answerSurvey_Limited Whispers_2", Msg.of("status.survey.answer.limited"), language));
                buttons.add(Buttons.green(
                        "answerSurvey_Unlimited Whispers_2", Msg.of("status.survey.answer.all"), language));
                buttons.add(Buttons.gray(
                        "answerSurvey_No Prefeference_2", Msg.of("status.survey.choice.skip.button"), language));
            }
            case "2" -> {
                buttons.add(
                        Buttons.red("answerSurvey_Purge Supports_3", Msg.of("status.survey.answer.purge"), language));
                buttons.add(Buttons.blue(
                        "answerSurvey_Ban Support Swaps_3", Msg.of("status.survey.answer.swaps"), language));
                buttons.add(Buttons.green(
                        "answerSurvey_Keep Default Rules_3", Msg.of("status.survey.answer.standard"), language));
                buttons.add(Buttons.gray(
                        "answerSurvey_No Preference_3", Msg.of("status.survey.choice.skip.button"), language));
            }
            case "3" -> {
                buttons.add(Buttons.red(
                        "answerSurvey_Unanimous Agreement_4", Msg.of("status.survey.answer.unanimous"), language));
                buttons.add(Buttons.blue(
                        "answerSurvey_Majority Agreement_4", Msg.of("status.survey.answer.majority"), language));
                buttons.add(Buttons.green(
                        "answerSurvey_3rd Party Arbitration_4",
                        Msg.of("status.survey.choice.moderator.button"),
                        language));
                buttons.add(Buttons.gray(
                        "answerSurvey_No Preference_4", Msg.of("status.survey.choice.skip.button"), language));
            }
            case "4" -> {
                buttons.add(Buttons.red(
                        "answerSurvey_Might Win Make In Any Position_5",
                        Msg.of("status.survey.choice.any.button"),
                        language));
                buttons.add(Buttons.blue(
                        "answerSurvey_May Winmake If Cannot Win_5",
                        Msg.of("status.survey.choice.lost.button"),
                        language));
                buttons.add(Buttons.green(
                        "answerSurvey_Will Not Winmake_5", Msg.of("status.survey.choice.never.button"), language));
                buttons.add(Buttons.gray(
                        "answerSurvey_No Preference_5", Msg.of("status.survey.choice.skip.button"), language));
            }
            case "5" -> {
                buttons.add(Buttons.red(
                        "answerSurvey_Dislike Space Risk More_6",
                        Msg.of("status.survey.choice.risk.button"),
                        language));
                buttons.add(Buttons.blue(
                        "answerSurvey_Dislike Boat Float More_6",
                        Msg.of("status.survey.choice.passive.button"),
                        language));
                buttons.add(Buttons.green(
                        "answerSurvey_No Strong Feelings_6", Msg.of("status.survey.choice.equal.button"), language));
                buttons.add(Buttons.gray(
                        "answerSurvey_No Preference_6", Msg.of("status.survey.choice.skip.button"), language));
            }
            case "6" -> {
                return buttons;
            }
        }

        return buttons;
    }

    @ButtonHandler("purgeSupports")
    public static void purgeSupports(ButtonInteractionEvent event, String buttonID, Game game) {
        ButtonHelper.deleteMessage(event);
        if (buttonID.contains("confirmed")) {
            for (Player p2 : game.getRealPlayers()) {
                p2.removeOwnedPromissoryNoteByID(p2.getColor() + "_sftt");
                p2.removePromissoryNote(p2.getColor() + "_sftt");
            }
            game.setStoredValue("removeSupports", "true");

            MessageHelper.sendMessageToChannel(event.getChannel(), Msg.of("status.survey.purged"), game);
        } else {
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.red("purgeSupportsconfirmed", Msg.of("status.actions.purge.button"), Lang.of(game)));
            buttons.add(Buttons.gray("deleteButtons", Msg.of("setup.create.mistake.button"), Lang.of(game)));
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getChannel(), Msg.of("status.survey.confirm"), game, buttons);
        }
    }

    @ButtonHandler("purgeOverrule")
    public static void purgeOverrule(ButtonInteractionEvent event, String buttonID, Game game) {
        ButtonHelper.deleteMessage(event);
        if (buttonID.contains("confirmed")) {
            game.setStoredValue("removeOverrule", "true");
            boolean removed = game.getActionCards().removeIf("overrule"::equals);

            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    removed ? Msg.of("setup.create.purged") : Msg.of("setup.create.purgeLater"),
                    game);
        } else {
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.red("purgeOverruleconfirmed", Msg.of("setup.create.purge.button"), Lang.of(game)));
            buttons.add(Buttons.gray("deleteButtons", Msg.of("setup.create.mistake.button"), Lang.of(game)));
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getChannel(), Msg.of("setup.create.purgeConfirm"), game, buttons);
        }
    }

    @ButtonHandler("noSupportSwaps")
    public static void noSupportSwaps(ButtonInteractionEvent event, String buttonID, Game game) {
        game.setNoSwapMode(true);
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannel(event.getChannel(), Msg.of("status.survey.noSwaps"), game);
    }

    @ButtonHandler("setLimitedWhispers")
    public static void setLimitedWhispers(ButtonInteractionEvent event, String buttonID, Game game) {
        game.setLimitedWhispersMode(true);
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannel(event.getChannel(), Msg.of("status.survey.hidden"), game);
    }

    @ButtonHandler(value = "answerSurvey_", save = false)
    public static void answerSurvey(GenericInteractionCreateEvent event, String buttonID) {
        String questionNum = buttonID.split("_")[2];
        String answer = buttonID.split("_")[1];
        SupportedLanguage language = Lang.of(event, null);
        List<Button> buttons = getUserSurveyButtons(buttonID, language);
        User user = event.getUser();
        var userSettings = UserSettingsManager.get(user.getId());
        String msg = user.getAsMention();
        switch (questionNum) {
            case "1" -> {
                userSettings.setHasAnsweredSurvey(true);
                msg = Texts.getBean()
                        .render(
                                Msg.of("status.survey.question.whisper").with("user", user.getAsMention()),
                                language,
                                null);
            }
            case "2" -> {
                userSettings.setWhisperPref(answer);
                msg = Texts.getBean()
                        .render(
                                Msg.of("status.survey.question.support").with("user", user.getAsMention()),
                                language,
                                null);
            }
            case "3" -> {
                userSettings.setSupportPref(answer);
                msg = Texts.getBean()
                        .render(
                                Msg.of("status.survey.question.rollback").with("user", user.getAsMention()),
                                language,
                                null);
            }
            case "4" -> {
                userSettings.setTakebackPref(answer);
                msg = Texts.getBean()
                        .render(Msg.of("status.survey.question.win").with("user", user.getAsMention()), language, null);
            }

            case "5" -> {
                userSettings.setWinmakingPref(answer);
                msg = Texts.getBean()
                        .render(
                                Msg.of("status.survey.question.style").with("user", user.getAsMention()),
                                language,
                                null);
            }
            case "6" -> {
                userSettings.setMetaPref(answer);
                msg = Texts.getBean()
                        .render(
                                Msg.of("status.survey.question.complete").with("user", user.getAsMention()),
                                language,
                                null);
            }
        }
        if (event instanceof SlashCommandInteractionEvent sevent) {
            if (buttons.isEmpty()) {
                MessageHelper.sendMessageToChannel(sevent.getChannel(), msg);
            } else {
                MessageHelper.sendMessageToChannelWithButtons(sevent.getChannel(), msg, buttons);
            }
        }
        if (event instanceof ButtonInteractionEvent bevent) {
            ButtonHelper.deleteMessage(bevent);
            if (buttons.isEmpty()) {
                MessageHelper.sendMessageToChannel(bevent.getChannel(), msg);
            } else {
                MessageHelper.sendMessageToChannelWithButtons(bevent.getChannel(), msg, buttons);
            }
        }
        UserSettingsManager.save(userSettings);
    }
}
