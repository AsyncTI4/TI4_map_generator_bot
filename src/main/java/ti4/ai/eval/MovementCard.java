package ti4.ai.eval;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.game.Game;
import ti4.game.Player;
import ti4.model.ActionCardModel;
import ti4.model.Mapper;

public enum MovementCard {
    FLANK_SPEED(MoveBoost.FLANK_SPEED, null),
    LOST_STAR_CHART("lost_star", MoveEnablers.Enabler.LOST_STAR_CHART),
    NAV_SUITE("nav_suite", MoveEnablers.Enabler.NAV_SUITE),
    SILENCE_OF_SPACE("silence_space", MoveEnablers.Enabler.SILENCE_OF_SPACE),
    TAIVRA("taivra", MoveEnablers.Enabler.TAIVRA),
    MENDOSA("mendosa", MoveEnablers.Enabler.MENDOSA);

    private static final double CARD_COST = 1.5;
    private static final double AGENT_COST = 0.5;

    private final String automationId;
    private final MoveEnablers.Enabler enabler;

    MovementCard(String automationId, MoveEnablers.Enabler enabler) {
        this.automationId = automationId;
        this.enabler = enabler;
    }

    public Optional<String> agent() {
        return enabler == null ? Optional.empty() : enabler.agent();
    }

    public double cost() {
        return agent().isPresent() ? AGENT_COST : CARD_COST;
    }

    public String automationId() {
        return automationId;
    }

    public boolean isCard(String alias) {
        ActionCardModel model = Mapper.getActionCard(alias);
        return model != null && automationId.equals(model.getAutomationID());
    }

    public static Optional<MovementCard> of(String alias) {
        for (MovementCard card : values()) {
            if (card.isCard(alias)) return Optional.of(card);
        }
        return Optional.empty();
    }

    public Optional<String> held(Player seat) {
        if (agent().isPresent()) {
            return agent().filter(seat::hasUnexhaustedLeader)
                    .filter(agent -> AiExperiments.enabled(seat, Experiment.KIT_LEADERS))
                    .filter(agent -> !EnemyShortcuts.imagined(seat.getGame(), seat));
        }
        if (this == SILENCE_OF_SPACE && !ShipPassage.on(seat)) return Optional.empty();
        return ImaginedTurn.actionCards(seat).keySet().stream()
                .filter(this::isCard)
                .sorted()
                .findFirst();
    }

    public boolean played(Game game, Player seat) {
        return enabler == null
                ? !game.getStoredValue(ShipSpeed.FLANK_SPEED_BOOST).isEmpty()
                : MoveEnablers.played(game, seat, enabler);
    }

    public boolean assumed(Player seat) {
        return enabler == null ? MoveBoost.active(seat) : MoveEnablers.assumed(seat, enabler);
    }

    public <T> T assuming(Player seat, Supplier<T> evaluation) {
        return enabler == null
                ? MoveBoost.withOneMore(seat, evaluation)
                : MoveEnablers.assuming(seat, enabler, evaluation);
    }

    public static <T> T assumingAll(Player seat, List<MovementCard> cards, Supplier<T> evaluation) {
        Supplier<T> wrapped = evaluation;
        for (MovementCard card : cards) {
            Supplier<T> inner = wrapped;
            wrapped = () -> card.assuming(seat, inner);
        }
        return wrapped.get();
    }

    public static boolean anyAssumed(Player seat) {
        for (MovementCard card : values()) {
            if (card.assumed(seat)) return true;
        }
        return false;
    }
}
