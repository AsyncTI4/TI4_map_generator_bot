package ti4.service.draft.draftables;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import ti4.game.Player;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.service.draft.DraftButtonService;
import ti4.service.draft.DraftChoice;
import ti4.service.draft.DraftManager;
import ti4.service.draft.DraftMessages;
import ti4.service.draft.Draftable;

/**
 * Provide several implementations for common draftable methods which require
 * each player to pick exactly N of its choices.
 */
public abstract class FixedNumberDraftable extends Draftable {

    /**
     * Get the number of total picks each player is allowed and required to make for this
     * draftable.
     *
     * @return the number of picks per player
     */
    public abstract int getNumPicksPerPlayer();

    @Override
    public String isValidDraftChoice(DraftManager draftManager, String playerUserId, DraftChoice choice) {
        if (!CommonDraftableValidators.hasRemainingChoices(
                draftManager, playerUserId, getType(), getNumPicksPerPlayer())) {
            return DraftButtonService.USER_MISTAKE_PREFIX
                    + Msg.of("setup.draft.pickLimit")
                            .with("count", getNumPicksPerPlayer())
                            .with("category", DraftMessages.category(draftManager.getGame(), this))
                            .build(draftManager.getGame());
        }

        return super.isValidDraftChoice(draftManager, playerUserId, choice);
    }

    @Override
    public List<DraftChoice> getDeterministicPick(
            DraftManager draftManager, String playerUserId, int numberOfSimultaneousPicks) {
        if (draftManager.getPlayerPicks(playerUserId, getType()).size() >= getNumPicksPerPlayer()) {
            return List.of();
        }
        // If you can only choose one thing from the draftable,
        // numberofSimultaneousPicks is irrelevant.
        List<DraftChoice> allChoices = getAllDraftChoices();
        List<DraftChoice> allPicks = draftManager.getAllPicksOfType(getType());
        List<DraftChoice> remainingChoices =
                allChoices.stream().filter(c -> !allPicks.contains(c)).toList();
        if (remainingChoices.size() <= getNumPicksPerPlayer()) {
            return remainingChoices;
        }
        return null;
    }

    @Override
    public String validateState(DraftManager draftManager) {
        // Ensure no two players have picked the same thing.
        List<DraftChoice> picks = draftManager.getAllPicksOfType(getType());
        Set<String> pickSet = new HashSet<>();
        for (DraftChoice choice : picks) {
            if (pickSet.contains(choice.choiceKey())) {
                return Msg.of("setup.draft.problem.duplicatePick")
                        .with("choice", choice.choiceKey())
                        .with("category", DraftMessages.category(draftManager.getGame(), this))
                        .build(draftManager.getGame());
            }
            pickSet.add(choice.choiceKey());
        }

        return null;
    }

    @Override
    public String whatsStoppingDraftEnd(DraftManager draftManager) {
        for (String playerUserId : draftManager.getPlayerStates().keySet()) {
            int pickCount = draftManager.getPlayerPicks(playerUserId, getType()).size();
            if (pickCount < getNumPicksPerPlayer()) {
                Player player = draftManager.getGame().getPlayer(playerUserId);
                return Msg.of("setup.draft.end.morePicks")
                        .with(
                                "player",
                                player == null ? Arg.raw(playerUserId) : Arg.player(player, PlayerForm.REPRESENTATION))
                        .with("count", getNumPicksPerPlayer() - pickCount)
                        .with("category", DraftMessages.category(draftManager.getGame(), this))
                        .build(draftManager.getGame());
            }
        }
        return null;
    }
}
