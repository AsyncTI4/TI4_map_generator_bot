package ti4.cron;

import lombok.experimental.UtilityClass;
import ti4.game.Player;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;

@UtilityClass
class CronMessages {

    static final int ROTATING_PING_COUNT = 42;

    static Msg turnPing(Player player, int pingNumber) {
        String key =
                pingNumber > ROTATING_PING_COUNT ? "cron.autoping.ping.overflow" : "cron.autoping.ping." + pingNumber;
        return Msg.of(key).withPlayer(player, PlayerForm.UNFOGGED);
    }

    static Msg quickNudge(Player player) {
        return Msg.of("cron.autoping.quickNudge").withPlayer(player, PlayerForm.UNFOGGED);
    }

    static Msg gaveUp() {
        return Msg.of("cron.autoping.gaveUp");
    }

    static Msg fogPinged(int pingNumber) {
        return Msg.of("cron.autoping.fogPinged").with("pingNumber", String.valueOf(pingNumber));
    }

    static Msg combatReminder(Player player) {
        return Msg.of("cron.autoping.combat").withPlayer(player, PlayerForm.UNFOGGED);
    }

    static Msg disablePingOffer(Player player) {
        return Msg.of("cron.autoping.disableOffer").withPlayer(player, PlayerForm.REPRESENTATION_NO_PING);
    }

    static Msg disablePingButton() {
        return Msg.of("cron.autoping.disableOffer.disable.button");
    }

    static Msg deleteTheseButtons() {
        return Msg.of("common.deleteTheseButtons.button");
    }

    static Msg replacementReminder(String gamePing) {
        return Msg.of("cron.autoping.replacement").with("gamePing", gamePing);
    }

    static Msg scorePublicReminder(Player player) {
        return Msg.of("cron.autoping.scoring.public").withPlayer(player, PlayerForm.UNFOGGED);
    }

    static Msg scoreSecretReminder(Player player) {
        return Msg.of("cron.autoping.scoring.secret").withPlayer(player, PlayerForm.UNFOGGED);
    }

    static Msg scorePublicGroupReminder(String playerPings) {
        return Msg.of("cron.autoping.scoring.publicGroup").with("players", playerPings);
    }

    static Msg scoreSecretGroupReminder(String playerPings) {
        return Msg.of("cron.autoping.scoring.secretGroup").with("players", playerPings);
    }

    static Msg allocateTokensGroupReminder(String playerPings) {
        return Msg.of("cron.autoping.homework.group").with("players", playerPings);
    }

    static Msg homeworkWaitingOn(String playerNames) {
        return Msg.of("cron.autoping.homework.gmWaitingOn").with("players", playerNames);
    }

    static Msg readyForNextPhaseReminder(Player player, boolean agendaNext) {
        String key = agendaNext ? "cron.autoping.homework.readyForAgenda" : "cron.autoping.homework.readyForStrategy";
        return Msg.of(key).withPlayer(player, PlayerForm.UNFOGGED);
    }

    static Msg drawActionCardsReminder(Player player) {
        return Msg.of("cron.autoping.homework.drawActionCards").withPlayer(player, PlayerForm.UNFOGGED);
    }

    static Msg whensReminder(Player player) {
        return Msg.of("cron.autoping.agenda.whens").withPlayer(player, PlayerForm.UNFOGGED);
    }

    static Msg playWhenButton() {
        return Msg.of("common.playWhen.button");
    }

    static Msg aftersReminder(Player player) {
        return Msg.of("cron.autoping.agenda.afters").withPlayer(player, PlayerForm.UNFOGGED);
    }

    static Msg playAfterButton() {
        return Msg.of("common.playAfter.button");
    }

    static Msg voteReminder(Player player) {
        return Msg.of("cron.autoping.agenda.vote").withPlayer(player, PlayerForm.UNFOGGED);
    }

    static Msg strategyCardHalfTime(Player player, String strategyCardName) {
        return Msg.of("cron.fastScFollow.halfTime")
                .withPlayer(player, PlayerForm.UNFOGGED)
                .with("strategyCard", strategyCardName);
    }

    static Msg strategyCardMessageLink(String jumpLink) {
        return Msg.of("cron.fastScFollow.messageLink").with("link", jumpLink);
    }

    static Msg markedNotFollowing(Player player, String strategyCardName) {
        return Msg.of("cron.fastScFollow.markedNotFollowing")
                .withPlayer(player, PlayerForm.UNFOGGED)
                .with("strategyCard", strategyCardName);
    }

    static Msg techSummaryHeader(int round) {
        return Msg.of("cron.techSummary.header").with("round", String.valueOf(round));
    }

    static Msg techSummaryResearchAgreement() {
        return Msg.of("cron.techSummary.researchAgreement");
    }

    static Msg techSummaryNoTechnology() {
        return Msg.of("cron.techSummary.noTechnology");
    }
}
