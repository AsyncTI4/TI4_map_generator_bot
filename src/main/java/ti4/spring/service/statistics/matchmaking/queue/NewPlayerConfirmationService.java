package ti4.spring.service.statistics.matchmaking.queue;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.AllArgsConstructor;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import org.springframework.stereotype.Service;
import ti4.game.persistence.DatabasePersistenceGate;
import ti4.game.persistence.GameManager;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.spring.context.SpringContext;
import ti4.spring.service.statistics.UserGameInfoService;

@Service
@AllArgsConstructor
public class NewPlayerConfirmationService {

    private final UnconfirmedPlayerRepository repository;

    public static NewPlayerConfirmationService getBean() {
        return SpringContext.getBean(NewPlayerConfirmationService.class);
    }

    public void askNewPlayersToConfirm(Message launchPost, List<Member> matchedPlayers) {
        if (DatabasePersistenceGate.isDisabled()) return;
        List<Member> newPlayers = matchedPlayers.stream()
                .filter(NewPlayerConfirmationService::hasNoCompletedGames)
                .toList();
        if (newPlayers.isEmpty()) return;

        repository.saveAll(newPlayers.stream()
                .map(player -> new UnconfirmedPlayer(launchPost.getId(), player.getId()))
                .toList());
        MessageHelper.sendMessageToChannel(
                launchPost.getChannel(),
                Msg.of("setup.queue.confirm")
                        .with("players", mentions(newPlayers))
                        .with("button", Msg.of("setup.createGame.joinGame.button"))
                        .build(Lang.forChannel(launchPost.getChannel())));
    }

    public void confirm(String launchPostId, String userId) {
        if (DatabasePersistenceGate.isDisabled()) return;
        repository.deleteById(UnconfirmedPlayer.idOf(launchPostId, userId));
    }

    public List<Member> findUnconfirmed(String launchPostId, List<Member> roster) {
        if (DatabasePersistenceGate.isDisabled()) return List.of();
        Set<String> unconfirmedIds = repository.findByLaunchPostId(launchPostId).stream()
                .map(UnconfirmedPlayer::getUserId)
                .collect(Collectors.toSet());
        return roster.stream()
                .filter(player -> unconfirmedIds.contains(player.getId()))
                .toList();
    }

    public void forgetLaunchPost(String launchPostId) {
        if (DatabasePersistenceGate.isDisabled()) return;
        repository.deleteByLaunchPostId(launchPostId);
    }

    public static String mentions(List<Member> players) {
        return players.stream().map(Member::getAsMention).collect(Collectors.joining(" "));
    }

    private static boolean hasNoCompletedGames(Member player) {
        return UserGameInfoService.countCompletedGamesThatAffectJoinLimit(GameManager.getManagedPlayer(player.getId()))
                == 0;
    }
}
