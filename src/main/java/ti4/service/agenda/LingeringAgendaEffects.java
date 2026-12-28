package ti4.service.agenda;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

@UtilityClass
public class LingeringAgendaEffects {

    private static final String REMINDER_HEADING = "## ⚠️ ";
    private static final String ANNOUNCED_ROUND = "lingeringAgendaEffectsAnnouncedRound";

    public static String voteReminder(Player player, Game game) {
        return isPending(game, "agendaChecksNBalancesAgainst")
                ? REMINDER_HEADING + checksAndBalances().build(player) + "\n"
                : "";
    }

    public static void announceOnceAtAgendaPhaseStart(Game game) {
        String round = Integer.toString(game.getRound());
        if (isOutsideAgendaPhase(game) || round.equals(game.getStoredValue(ANNOUNCED_ROUND))) {
            return;
        }
        game.setStoredValue(ANNOUNCED_ROUND, round);
        String announcement = pendingEffects(game).stream()
                .map(effect -> REMINDER_HEADING + effect.build(game))
                .collect(Collectors.joining("\n"));
        if (!announcement.isEmpty()) {
            MessageHelper.sendMessageToChannel(game.getMainGameChannel(), announcement);
        }
    }

    private static boolean isOutsideAgendaPhase(Game game) {
        return "action".equalsIgnoreCase(game.getPhaseOfGame()) || isPending(game, "executiveOrder");
    }

    private static List<Msg> pendingEffects(Game game) {
        List<Msg> effects = new ArrayList<>();
        if (isPending(game, "agendaChecksNBalancesAgainst")) {
            effects.add(checksAndBalances());
        }
        if (isPending(game, "agendaConstitution")) {
            effects.add(Msg.of("agenda.phaseStart.newConstitution"));
        }
        if (isPending(game, "agendaArmsReduction")) {
            effects.add(Msg.of("agenda.phaseStart.armsReduction"));
        }
        if (isPending(game, "agendaRevolution")) {
            effects.add(Msg.of("agenda.phaseStart.antiIntellectualRevolution"));
        }
        if (isPending(game, "agendaRepGov")) {
            effects.add(Msg.of("agenda.phaseStart.representativeGovernment"));
        }
        return effects;
    }

    private static Msg checksAndBalances() {
        return Msg.of("agenda.preVote.checksAndBalances");
    }

    private static boolean isPending(Game game, String storedValue) {
        return !game.getStoredValue(storedValue).isEmpty();
    }
}
