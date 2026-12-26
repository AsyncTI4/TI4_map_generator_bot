package ti4.service.objectives;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.StatusHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.message.GameMessage;
import ti4.message.GameMessageManager;
import ti4.message.GameMessageType;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.PublicObjectiveModel;
import ti4.service.button.ReactionCheckService;
import ti4.service.emoji.CardEmojis;

@UtilityClass
public class ScoreForOthersService {

    public static final String START = "offerScoreForOthers";
    public static final String CHOOSE_PLAYER = "scoreForOthersPlayer_";
    public static final String CHOOSE_OBJECTIVE = "scoreForOthersObjective_";

    public static Button startButton(SupportedLanguage lang) {
        return Buttons.gray(START, Msg.of("status.scoring.forOthers.button"), lang);
    }

    public static List<Button> getPlayerButtons(Game game, Player actor) {
        return game.getRealPlayersExcludingThis(actor).stream()
                .filter(target -> !getScorableObjectives(game, target).isEmpty())
                .map(target -> FoWHelper.fogSafeTargetButton(CHOOSE_PLAYER + target.getFaction(), "gray", target))
                .toList();
    }

    public static List<Button> getObjectiveButtons(Game game, Player target) {
        return getScorableObjectives(game, target).stream()
                .map(objective -> objectiveButton(game, target, objective))
                .toList();
    }

    private static Button objectiveButton(Game game, Player target, String objective) {
        PublicObjectiveModel model = Mapper.getPublicObjective(objective);
        int index = game.getRevealedPublicObjectives().get(objective);
        String id = CHOOSE_OBJECTIVE + index + "_" + target.getFaction();
        String label = "(" + index + ") " + model.localizedName(Lang.of(game));
        return model.getPoints() == 2
                ? Buttons.blue(id, label, CardEmojis.Public2alt)
                : Buttons.green(id, label, CardEmojis.Public1alt);
    }

    static List<String> getScorableObjectives(Game game, Player target) {
        if (game.isFowMode()
                || !StatusHelper.isStatusScoring(game)
                || hasDecidedPublicScoring(game, target)
                || !Helper.canPlayerScorePOs(game, target)) {
            return List.of();
        }
        return StatusHelper.getQualifiedUnscoredPublicObjectives(game, target);
    }

    private static boolean hasDecidedPublicScoring(Game game, Player target) {
        return !game.getStoredValue(target.getFaction() + "round" + game.getRound() + "PO")
                .isEmpty();
    }

    public static boolean score(Game game, Player actor, Player target, int objectiveIndex) {
        String objective = getScorableObjectives(game, target).stream()
                .filter(id -> game.getRevealedPublicObjectives().get(id) == objectiveIndex)
                .findFirst()
                .orElse(null);
        if (objective == null) {
            return false;
        }
        announce(game, actor, target, objective);
        StatusHelper.poScoring(null, target, Constants.PO_SCORING + objectiveIndex, game, target.getCorrectChannel());
        if (hasDecidedPublicScoring(game, target)) {
            updateScoringPrompt(game, target);
        }
        return true;
    }

    private static void announce(Game game, Player actor, Player target, String objective) {
        SupportedLanguage lang = Lang.of(game);
        String message = Msg.of("status.scoring.forOthers.announce")
                .withPlayer(actor, PlayerForm.REPRESENTATION_NO_PING)
                .with("target", Arg.player(target, PlayerForm.REPRESENTATION_NO_PING))
                .with("objective", Arg.raw(Mapper.getPublicObjective(objective).localizedName(lang)))
                .build(lang);
        MessageHelper.sendMessageToChannel(game.getMainGameChannel(), message);
    }

    private static void updateScoringPrompt(Game game, Player target) {
        List<GameMessage> prompts = GameMessageManager.getAll(game.getName(), GameMessageType.STATUS_SCORING);
        String promptId = prompts.isEmpty() ? null : prompts.getLast().messageId();
        if (promptId != null) {
            reactAndRefreshSummary(game, target, promptId);
        }
        if (ReactionCheckService.haveAllPlayersDecidedScoring(game)) {
            ReactionCheckService.respondAllHaveScored(game);
            if (promptId != null) {
                GameMessageManager.remove(game.getName(), promptId);
            }
        }
    }

    private static void reactAndRefreshSummary(Game game, Player target, String promptId) {
        GameMessageManager.addReaction(game.getName(), target.getFaction(), promptId);
        TextChannel channel = game.getMainGameChannel();
        if (channel == null) {
            return;
        }
        channel.addReactionById(promptId, Helper.getPlayerReactionEmoji(game, target, promptId))
                .queue(Consumers.nop(), BotLogger::catchRestError);
        if (!game.getStoredValue("newStatusScoringMode").isEmpty()) {
            channel.editMessageById(promptId, StatusHelper.scoringPromptWithSummary(game))
                    .queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }
}
