package ti4.service.turn;

import java.util.List;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.ChannelType;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

@UtilityClass
public class TurnMessages {

    public static Msg turnStartHeader(Player player, int turn, int round) {
        return Msg.of("turn.start.header")
                .with("player", Arg.player(player, PlayerForm.UNFOGGED))
                .with("turn", Arg.count(turn))
                .with("turnNum", String.valueOf(turn))
                .with("round", String.valueOf(round));
    }

    public static Msg allOthersPassed() {
        return Msg.of("turn.start.allOthersPassed");
    }

    public static Msg nextPlayerNote(Player next, boolean pingNext, boolean anyPassed, int numUnpassed) {
        PlayerForm form = pingNext ? PlayerForm.UNFOGGED : PlayerForm.REPRESENTATION_NO_PING;
        Msg msg;
        if (!anyPassed) {
            msg = Msg.of("turn.start.nextPlayer.noneYetPassed");
        } else if (numUnpassed == 0) {
            msg = Msg.of("turn.start.nextPlayer.noOthersUnpassed");
        } else {
            msg = Msg.of("turn.start.nextPlayer.othersUnpassed")
                    .with("count", Arg.count(numUnpassed))
                    .with("countNum", String.valueOf(numUnpassed));
        }
        return msg.with("next", Arg.player(next, form));
    }

    public static Msg turnButtonsPrompt(@Nullable Object initiative) {
        if (initiative == null) {
            return Msg.of("turn.start.buttons");
        }
        return Msg.of("turn.start.buttonsWithInitiative").with("initiative", String.valueOf(initiative));
    }

    public static Msg statsChangedStartedTurn(Player player) {
        return Msg.of("fow.statsChanged.startedTurn").with("player", Arg.player(player, PlayerForm.REPRESENTATION));
    }

    public static Msg statsChangedEndedTurn(Player player) {
        return Msg.of("fow.statsChanged.endedTurn").with("player", Arg.player(player, PlayerForm.REPRESENTATION));
    }

    public static Msg fogTurnSummary(int turn, int round, String summary) {
        return Msg.of("turn.end.fogSummary")
                .with("turn", String.valueOf(turn))
                .with("round", String.valueOf(round))
                .with("summary", Arg.raw(summary));
    }

    public static Msg endOfTurnMapCaption(Player player, int turn, int round) {
        return Msg.of("turn.end.mapCaption")
                .with("turn", String.valueOf(turn))
                .with("round", String.valueOf(round))
                .with("player", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING));
    }

    public static Msg fogEndOfTurnHeader(Player player, int turn, int round) {
        return Msg.of("turn.end.fogHeader")
                .with("turn", String.valueOf(turn))
                .with("round", String.valueOf(round))
                .with("player", Arg.player(player, PlayerForm.REPRESENTATION));
    }

    public static Msg endedTurn(Player player) {
        return Msg.of("turn.end.endedTurn").with("player", Arg.player(player, PlayerForm.UNFOGGED_NO_PING));
    }

    public static Msg turnSummaryLine(Player player, int turn, String summary) {
        return Msg.of("turn.end.summaryLine")
                .with("turn", String.valueOf(turn))
                .with("player", Arg.player(player, PlayerForm.FACTION_EMOJI))
                .with("summary", Arg.raw(summary));
    }

    public static Msg sandbagPrompt(Player player) {
        return Msg.of("turn.end.sandbag.prompt").with("player", Arg.player(player, PlayerForm.REPRESENTATION));
    }

    public static Msg sandbagAllowButton() {
        return Msg.of("turn.end.sandbag.allow.button");
    }

    public static Msg sandbagManualButton() {
        return Msg.of("turn.end.sandbag.manual.button");
    }

    public static Msg treasureHuntersShuffled() {
        return Msg.of("turn.end.treasureHunters");
    }

    public static Msg styxWin(Player player) {
        return Msg.of("turn.end.styxWin").with("player", Arg.player(player, PlayerForm.REPRESENTATION));
    }

    public static Msg puppetsPrompt() {
        return Msg.of("turn.end.puppets.prompt");
    }

    public static Msg puppetsSabotagedButton() {
        return Msg.of("turn.end.puppets.sabotaged.button");
    }

    public static Msg puppetsNotSabotagedButton() {
        return Msg.of("turn.end.puppets.notSabotaged.button");
    }

    public static Msg proveEnduranceLastPass() {
        return Msg.of("turn.end.proveEndurance").with("objective", Arg.model(ModelType.SECRET_OBJECTIVE, "pe"));
    }

    public static Msg endTurnButton(int abilities) {
        if (abilities > 0) {
            return Msg.of("turn.end.endTurnWithAbilities.button")
                    .with("count", Arg.count(abilities))
                    .with("countNum", String.valueOf(abilities));
        }
        return Msg.of("turn.end.endTurn.button");
    }

    public static Msg endOfTurnAbilitiesPrompt() {
        return Msg.of("turn.end.abilities.prompt");
    }

    public static Msg setPathBeforeEndingTurn() {
        return Msg.of("turn.end.pathFirst");
    }

    public static Msg chooseNextPath() {
        return Msg.of("turn.end.choosePath");
    }

    public static Msg notActivePlayerToEndTurn() {
        return Msg.of("turn.end.notActivePlayer");
    }

    public static Msg confirmEndTurnWhenNotActive() {
        return Msg.of("turn.end.confirmNotActive");
    }

    public static Msg notActivePlayerToPass() {
        return Msg.of("turn.pass.notActivePlayer");
    }

    public static Msg strategyCardsNotPlayed() {
        return Msg.of("turn.pass.scsNotPlayed");
    }

    public static Msg passed(Player player, boolean autoPass) {
        return Msg.of(autoPass ? "turn.pass.passedPreset" : "turn.pass.passed")
                .with("player", Arg.player(player, PlayerForm.UNFOGGED_NO_PING));
    }

    public static Msg ordinianUnused() {
        return Msg.of("turn.pass.ordinianUnused").with("planet", Arg.model(ModelType.PLANET, "ordinian"));
    }

    public static Msg passMapCaption(Player player, int turn, int round) {
        return Msg.of("turn.pass.mapCaption")
                .with("turn", String.valueOf(turn))
                .with("round", String.valueOf(round))
                .with("player", Arg.player(player, PlayerForm.FACTION_EMOJI));
    }

    public static Msg passButton(int abilities) {
        if (abilities > 0) {
            return Msg.of("turn.pass.passWithAbilities.button")
                    .with("count", Arg.count(abilities))
                    .with("countNum", String.valueOf(abilities));
        }
        return Msg.of("turn.pass.pass.button");
    }

    public static Msg passingAbilitiesPrompt() {
        return Msg.of("turn.pass.abilities.prompt");
    }

    public static Msg petraPrompt(Player player) {
        return Msg.of("turn.pass.petra.prompt")
                .with("player", Arg.player(player, PlayerForm.REPRESENTATION))
                .with("planet", Arg.model(ModelType.PLANET, "petra"));
    }

    public static Msg petraButton(String legendaryAbilityName) {
        return Msg.of("turn.pass.petra.button").with("ability", Arg.raw(legendaryAbilityName));
    }

    public static Msg aiDevelopmentAlgorithmOffer(Player player) {
        return Msg.of("turn.pass.aida.offer")
                .with("player", Arg.player(player, PlayerForm.REPRESENTATION))
                .with("tech", Arg.model(ModelType.TECHNOLOGY, "absol_aida"));
    }

    public static Msg aiDevelopmentAlgorithmButtonPrompt(Player player) {
        return Msg.of("turn.pass.aida.useButton").with("player", Arg.player(player, PlayerForm.UNFOGGED));
    }

    public static Msg aiDevelopmentAlgorithmPropagation(Player player, String commandTokens) {
        return Msg.of("turn.pass.aida.propagation")
                .with("player", Arg.player(player, PlayerForm.REPRESENTATION))
                .with("ability", Arg.model(ModelType.ABILITY, "propagation"))
                .with("tokens", Arg.raw(commandTokens));
    }

    public static Msg deliberateActionOffer(Player player) {
        return Msg.of("turn.pass.deliberateAction.offer")
                .with("player", Arg.player(player, PlayerForm.REPRESENTATION))
                .with("ability", Arg.model(ModelType.ABILITY, "deliberate_action"));
    }

    public static Msg deliberateActionTokens(Player player, String commandTokens) {
        return Msg.of("turn.pass.deliberateAction.tokens")
                .with("player", Arg.player(player, PlayerForm.UNFOGGED))
                .with("tokens", Arg.raw(commandTokens));
    }

    public static Msg lazaxGateFoldingPlaced(Player player) {
        return lazaxGateFolding("turn.pass.lazaxGateFolding.placed", player)
                .with("planet", Arg.model(ModelType.PLANET, "mr"));
    }

    public static Msg lazaxGateFoldingFailed(Player player) {
        return lazaxGateFolding("turn.pass.lazaxGateFolding.failed", player);
    }

    public static Msg lazaxGateFoldingNoOtherUnits(Player player) {
        return lazaxGateFolding("turn.pass.lazaxGateFolding.noOtherUnits", player)
                .with("planet", Arg.model(ModelType.PLANET, "mr"));
    }

    private static Msg lazaxGateFolding(String key, Player player) {
        return Msg.of(key)
                .with("player", Arg.player(player, PlayerForm.REPRESENTATION))
                .with("tech", Arg.model(ModelType.TECHNOLOGY, "lgf_br"));
    }

    public static Msg appliedBiothermics(Player player, int before, int after) {
        return Msg.of("turn.pass.appliedBiothermics")
                .with("player", Arg.player(player, PlayerForm.REPRESENTATION))
                .with("tech", Arg.model(ModelType.TECHNOLOGY, "dskolug"))
                .with("before", String.valueOf(before))
                .with("after", String.valueOf(after));
    }

    public static Msg flaahOrbitals(Player player) {
        return Msg.of("turn.pass.flaahOrbitals").with("player", Arg.player(player, PlayerForm.REPRESENTATION));
    }

    public static Msg endTurnPromptAnotherAction() {
        return Msg.of("turn.end.prompt.anotherAction");
    }

    public static Msg endTurnPromptAnotherActionNoPeriod() {
        return Msg.of("turn.end.prompt.anotherActionNoPeriod");
    }

    public static Msg endTurnPromptAnAction() {
        return Msg.of("turn.end.prompt.anAction");
    }

    public static Msg endTurnPromptEndTurn() {
        return Msg.of("turn.end.prompt.endTurn");
    }

    public static void sendEndTurnPrompt(
            @Nullable MessageChannel channel, Player player, Msg prompt, List<Button> buttons) {
        if (channel == null) {
            return;
        }
        MessageHelper.sendTurnButtonsToChannel(
                channel, prompt, promptLanguage(channel, player), player.getGame(), buttons);
    }

    public static SupportedLanguage promptLanguage(@Nullable MessageChannel channel, Player player) {
        if (channel != null && channel.getType() == ChannelType.GUILD_PRIVATE_THREAD) {
            return Lang.of(player);
        }
        return Lang.forCorrectChannel(player);
    }

    public static String render(List<Msg> lines, SupportedLanguage lang, @Nullable Game game) {
        Texts texts = Texts.getBean();
        return lines.stream().map(line -> texts.render(line, lang, game)).collect(Collectors.joining("\n"));
    }
}
