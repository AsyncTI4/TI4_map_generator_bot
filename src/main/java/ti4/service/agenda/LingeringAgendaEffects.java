package ti4.service.agenda;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Msg;

@UtilityClass
public class LingeringAgendaEffects {

    private static final String REMINDER_HEADING = "## ⚠️ ";

    public static String reminderFor(Player player, Game game) {
        return effectsOn(player, game).stream()
                .map(effect -> REMINDER_HEADING + effect.build(player) + "\n")
                .collect(Collectors.joining());
    }

    private static List<Msg> effectsOn(Player player, Game game) {
        List<Msg> effects = new ArrayList<>();
        if (isPending(game, "agendaChecksNBalancesAgainst")) {
            effects.add(Msg.of("agenda.preVote.checksAndBalances"));
        }
        if (isPending(game, "agendaConstitution")) {
            effects.add(Msg.of("agenda.preVote.newConstitution"));
        }
        if (isPending(game, "agendaArmsReduction")) {
            effects.add(Msg.of("agenda.preVote.armsReduction"));
        }
        if (isPending(game, "agendaRevolution")) {
            effects.add(Msg.of("agenda.preVote.antiIntellectualRevolution"));
        }
        if (game.getStoredValue("agendaRepGov").contains(player.getFaction())) {
            effects.add(Msg.of("agenda.preVote.representativeGovernment"));
        }
        return effects;
    }

    private static boolean isPending(Game game, String storedEffect) {
        return !game.getStoredValue(storedEffect).isEmpty();
    }
}
