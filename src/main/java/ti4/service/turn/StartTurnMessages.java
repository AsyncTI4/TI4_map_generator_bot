package ti4.service.turn;

import lombok.experimental.UtilityClass;
import ti4.game.Player;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.Texts;

@UtilityClass
public class StartTurnMessages {

    public static Msg tacticalActionButton(int tacticalTokens) {
        return Msg.of("turn.startButtons.tacticalAction.button").with("tokens", Arg.count(tacticalTokens));
    }

    public static Msg componentActionButton(int componentActions) {
        return Msg.of("turn.startButtons.componentAction.button").with("count", Arg.count(componentActions));
    }

    public static Msg playStrategyCardButton(String strategyCardName) {
        return Msg.of("turn.startButtons.playStrategyCard.button").with("strategyCard", strategyCardName);
    }

    public static Msg playNumberedStrategyCardButton(String strategyCardName, int initiative) {
        return Msg.of("turn.startButtons.playStrategyCardNumbered.button")
                .with("strategyCard", strategyCardName)
                .with("initiative", Arg.count(initiative));
    }

    public static Msg useLeaderAsNaaluAgentButton(String leaderId) {
        return Msg.of("turn.startButtons.leaderAsNaaluAgent.button")
                .with("leader", Arg.model(ModelType.LEADER, leaderId));
    }

    public static Msg useLeaderButton(String leaderId) {
        return Msg.of("turn.startButtons.useLeader.button").with("leader", Arg.model(ModelType.LEADER, leaderId));
    }

    public static Msg mahactCommanderButton() {
        return Msg.of("turn.startButtons.mahactCommander.button");
    }

    public static Msg ministerOfWarButton() {
        return Msg.of("turn.startButtons.ministerOfWar.button");
    }

    public static Msg thundersParadoxButton(boolean ownsBreakthrough) {
        if (ownsBreakthrough) {
            return Msg.of("turn.startButtons.thundersParadox.use.button");
        }
        return Msg.of("turn.startButtons.thundersParadox.request.button");
    }

    public static Msg neuralParasiteButton() {
        return Msg.of("turn.startButtons.neuralParasite.button");
    }

    public static Msg chaosMappingButton() {
        return Msg.of("turn.startButtons.chaosMapping.button");
    }

    public static Msg ahkSylFierButton() {
        return Msg.of("turn.startButtons.ahkSylFier.button");
    }

    public static Msg deployFlagshipButton() {
        return Msg.of("turn.startButtons.deployFlagship.button");
    }

    public static Msg releaseVortexerButton() {
        return Msg.of("turn.startButtons.releaseVortexer.button");
    }

    public static Msg payToIgnoreLawsButton() {
        return Msg.of("turn.startButtons.payToIgnoreLaws.button");
    }

    public static Msg transitDiodesButton() {
        return Msg.of("turn.startButtons.transitDiodes.button");
    }

    public static Msg psychoarcheologyButton() {
        return Msg.of("turn.startButtons.psychoarcheology.button");
    }

    public static Msg modifyUnitsButton() {
        return Msg.of("turn.startButtons.modifyUnits.button");
    }

    public static Msg sleeperTokenButton() {
        return Msg.of("turn.startButtons.sleeperToken.button");
    }

    public static Msg hyperGenomeButton() {
        return Msg.of("turn.startButtons.hyperGenome.button");
    }

    public static Msg refreshMapButton() {
        return Msg.of("turn.startButtons.refreshMap.button");
    }

    public static Msg showMapButton() {
        return Msg.of("turn.startButtons.showMap.button");
    }

    public static Msg showPlayerAreasButton() {
        return Msg.of("turn.startButtons.showPlayerAreas.button");
    }

    public static Msg anotherActionButton() {
        return Msg.of("turn.startButtons.anotherAction.button");
    }

    public static Msg ralNelHeroPrompt() {
        return Msg.of("turn.start.ralNelHero.prompt").with("leader", Arg.model(ModelType.LEADER, "ralnelhero"));
    }

    public static Msg ralNelHeroPresetButton() {
        return Msg.of("turn.start.ralNelHero.preset.button");
    }

    public static Msg puppetsPrePlayPrompt() {
        return Msg.of("ac.resolve.puppets.prePlayOffer");
    }

    public static Msg puppetsPrePlayButton() {
        return Msg.of("ac.resolve.puppets.prePlay.button");
    }

    public static Msg exhaustedStrategyCardPing(Player pinged, String strategyCardName) {
        return Msg.of("turn.start.exhaustedScPing")
                .with("player", Arg.player(pinged, PlayerForm.UNFOGGED))
                .with("strategyCard", strategyCardName);
    }

    public static Msg visionariaPing(Player pinged, String visionaria) {
        return Msg.of("turn.start.visionariaPing")
                .with("player", Arg.player(pinged, PlayerForm.UNFOGGED))
                .with("visionaria", Arg.raw(visionaria));
    }

    public static Msg visionariaPingTradeGoods(int tradeGoods) {
        return Msg.of("turn.start.visionariaPing.tradeGoods")
                .with("count", Arg.count(tradeGoods))
                .with("countNum", String.valueOf(tradeGoods));
    }

    public static Msg messageLink(String jumpLink) {
        return Msg.of("turn.start.messageLink").with("link", Arg.raw(jumpLink));
    }

    public static Msg followReminder(Player pinged, String strategyCardName) {
        return Msg.of("turn.start.followReminder")
                .with("player", Arg.player(pinged, PlayerForm.UNFOGGED))
                .with("strategyCard", strategyCardName);
    }

    public static Msg strategyPoolReminder(int strategyTokens) {
        return Msg.of("turn.start.strategyPool")
                .with("count", Arg.count(strategyTokens))
                .with("countNum", String.valueOf(strategyTokens));
    }

    public static Msg missedFollowsHeader(Player player) {
        return Msg.of("turn.start.missedFollows.header")
                .with("player", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING));
    }

    public static Msg proveEnduranceQueuePrompt(Player player) {
        return Msg.of("turn.start.proveEndurance.prompt")
                .with("player", Arg.player(player, PlayerForm.REPRESENTATION))
                .with("objective", Arg.model(ModelType.SECRET_OBJECTIVE, "pe"));
    }

    public static Msg proveEnduranceQueueButton() {
        return Msg.of("turn.start.proveEndurance.queue.button")
                .with("objective", Arg.model(ModelType.SECRET_OBJECTIVE, "pe"));
    }

    public static Msg proveEnduranceDeclineButton() {
        return Msg.of("turn.start.proveEndurance.decline.button")
                .with("objective", Arg.model(ModelType.SECRET_OBJECTIVE, "pe"));
    }

    public static Msg reviveInfantryPrompt(int stasisInfantry) {
        return Msg.of("turn.start.reviveInfantry.prompt")
                .with("count", Arg.count(stasisInfantry))
                .with("countNum", String.valueOf(stasisInfantry));
    }

    public static Msg reviveInfantryLost(Player player, boolean onSpaceDock) {
        Msg msg = onSpaceDock
                ? Msg.of("turn.start.reviveInfantry.lostNoSpaceDock")
                : Msg.of("turn.start.reviveInfantry.lostNoHomePlanet");
        return msg.with("player", Arg.player(player, PlayerForm.REPRESENTATION));
    }

    public static String pathName(Player player, String path) {
        if (Lang.of(player).isEnglish()) return path;
        Msg label = switch (path) {
            case "Tactical Action" -> Msg.of("common.browse.tactical.button");
            case "Component Action" -> Msg.of("common.browse.component.button");
            case "Strategic Action" -> Msg.of("common.browse.strategic.button");
            case "Pass Action" -> Msg.of("turn.pass.pass.button");
            default -> null;
        };
        return label == null ? path : Texts.getBean().render(label, Lang.of(player), player.getGame());
    }

    public static Msg pathPointsTowards(Player player, String path) {
        return Msg.of("turn.start.path.pointsTowards")
                .with("player", Arg.player(player, PlayerForm.REPRESENTATION))
                .with("path", Arg.raw(pathName(player, path)));
    }

    public static Msg pathPrompt(Player player) {
        return Msg.of("turn.start.path.prompt").with("player", Arg.player(player, PlayerForm.REPRESENTATION));
    }

    public static Msg acceptPathButton() {
        return Msg.of("turn.start.path.accept.button");
    }

    public static Msg refusePathButton() {
        return Msg.of("turn.start.path.refuse.button");
    }

    public static Msg redCreussWashPrompt(Player player, Player other) {
        return Msg.of("turn.start.redCreussWash.prompt")
                .with("player", Arg.player(player, PlayerForm.UNFOGGED))
                .with("other", Arg.player(other, PlayerForm.REPRESENTATION_NO_PING));
    }

    public static Msg fullWashButton() {
        return Msg.of("turn.start.redCreussWash.full.button");
    }

    public static Msg partialWashButton() {
        return Msg.of("turn.start.redCreussWash.partial.button");
    }

    public static Msg futureMessageToSelf(Player player, String storedMessage) {
        return Msg.of("turn.start.futureMessage.self")
                .with("player", Arg.player(player, PlayerForm.UNFOGGED))
                .with("message", Arg.raw(storedMessage));
    }

    public static Msg futureMessageDelivered(Player sender) {
        return Msg.of("turn.start.futureMessage.delivered").with("player", Arg.player(sender, PlayerForm.UNFOGGED));
    }

    public static Msg futureMessageFromThePast(String storedMessage) {
        return Msg.of("turn.start.futureMessage.fromThePast").with("message", Arg.raw(storedMessage));
    }
}
