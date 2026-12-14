package ti4.service.leader.agent.modules.homebrew.beans;

import java.util.List;
import java.util.Optional;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.FoWHelper;
import ti4.message.MessageHelper;
import ti4.service.emoji.FactionEmojis;
import ti4.service.leader.agent.AgentLifecycle;
import ti4.service.leader.agent.AgentModule;
import ti4.service.leader.agent.AgentOutcome;
import ti4.service.leader.agent.AgentTargets;
import ti4.service.leader.agent.AgentUse;

public final class NatauAgent extends AgentModule<Player> {

    static final String ID = "natauagent";
    private static final String LEGACY_OFFER = "natauAgentOffer_";
    private static final String ACTIVE_PLAYER = "active";
    private static final String AGENT_ACTIVE = "natauAgentActive_";

    public NatauAgent() {
        super(ID, "Serael, the Natau");
    }

    public static Button cardsInfoButton(Player holder) {
        return Buttons.gray(
                ownedButtonId(holder, ID, ACTIVE_PLAYER), useLabel(holder, ID, "Natau Agent"), FactionEmojis.natau);
    }

    public static void offerAfterActivation(Game game, Player activePlayer) {
        if (!isAgentAnomaly(game, game.getTileByPosition(game.getActiveSystem()))) {
            return;
        }
        for (Player agentOwner : game.getRealPlayers()) {
            if (!agentOwner.hasUnexhaustedLeader(ID)) {
                continue;
            }
            if (game.isFowMode()
                    && !FoWHelper.getTilePositionsToShow(game, agentOwner).contains(game.getActiveSystem())) {
                continue;
            }
            MessageHelper.sendMessageToChannelWithButtons(
                    agentOwner.getCardsInfoThread(),
                    agentOwner.getRepresentationNoPing()
                            + ", you may exhaust Serael, the Natau agent to let the active player treat other non-home anomaly systems as adjacent to the active system this tactical action.",
                    List.of(
                            Buttons.gray(
                                    ownedButtonId(agentOwner, ID, FoWHelper.factionOrColorForButtonId(activePlayer)),
                                    useLabel(agentOwner, ID, "Natau Agent"),
                                    FactionEmojis.natau),
                            Buttons.DECLINE_DELETE_BUTTONS));
        }
    }

    // TODO: drop this once games started before the agent-module migration (2026-10-27) have finished.
    @ButtonHandler(LEGACY_OFFER)
    static void legacyOffer(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        AgentLifecycle.pressLegacyButton(event, game, player, ID, buttonID.substring(LEGACY_OFFER.length()));
    }

    @Override
    public Optional<Player> decode(Game game, Player user, String payload) {
        Player activePlayer = game.getActivePlayer();
        if (ACTIVE_PLAYER.equals(payload) || payload.isEmpty()) {
            return Optional.ofNullable(activePlayer);
        }
        return AgentTargets.player(game, payload).filter(target -> target == activePlayer);
    }

    @Override
    public Optional<String> unusableReason(Game game, Player user, Player activePlayer) {
        if (!isAgentAnomaly(game, game.getTileByPosition(game.getActiveSystem()))) {
            return Optional.of("The active system must be a non-home anomaly");
        }
        return Optional.empty();
    }

    @Override
    public AgentOutcome resolve(AgentUse<Player> use) {
        Player activePlayer = use.payload();
        use.game().setStoredValue(anomalyKey(activePlayer), "active");
        MessageHelper.sendMessageToChannel(
                activePlayer.getCorrectChannel(),
                activePlayer.getRepresentationNoPing()
                        + " treats other non-home anomaly systems as adjacent to the active system this tactical action with "
                        + (use.game().isFowMode() && activePlayer != use.user()
                                ? "an agent"
                                : "Serael, the Natau agent")
                        + ".");
        return AgentOutcome.none();
    }

    public static boolean treatsAsAdjacent(Game game, Player player, String position, String otherPosition) {
        if (player == null
                || player != game.getActivePlayer()
                || game.getActiveSystem().isEmpty()) {
            return false;
        }
        if (game.getStoredValue(anomalyKey(player)).isEmpty()) {
            return false;
        }
        String activeSystem = game.getActiveSystem();
        String anomalyPosition = position.equals(activeSystem) ? otherPosition : position;
        return (position.equals(activeSystem) || otherPosition.equals(activeSystem))
                && !anomalyPosition.equals(activeSystem)
                && isAgentAnomaly(game, game.getTileByPosition(anomalyPosition));
    }

    public static void clearAgentAdjacency(Game game, Player player) {
        game.removeStoredValue(anomalyKey(player));
    }

    private static boolean isAgentAnomaly(Game game, ti4.game.Tile tile) {
        return tile != null && !tile.isHomeSystem(game) && tile.isAnomaly(game, null);
    }

    private static String anomalyKey(Player player) {
        return AGENT_ACTIVE + player.getFaction();
    }
}
