package ti4.service.leader.agent.modules.homebrew;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.service.combat.CombatRollService;
import ti4.service.emoji.FactionEmojis;
import ti4.service.leader.agent.AgentLifecycle;
import ti4.service.leader.agent.AgentModule;
import ti4.service.leader.agent.AgentOutcome;
import ti4.service.leader.agent.AgentOutcome.Message;
import ti4.service.leader.agent.AgentUse;

public final class GheminaAgent extends AgentModule<GheminaAgent.Hit> {
    private static final String ID = "gheminaagent";
    private static final String CHOOSE = "gheminaagent_";
    private static final String CHOOSE_PLANET = "gheminaagentPlanet_";

    public record Hit(Tile tile, String type, Planet planet, Player target, Player opponent) {}

    public GheminaAgent() {
        super(ID, "Skarvald & Torvar, the Ghemina");
    }

    public static Button button(Player owner, Tile tile, String combatType, Player p1, Player p2) {
        List<Planet> planets = tile.getPlanetUnitHolders();
        String location = "ground".equalsIgnoreCase(combatType) && planets.size() == 1
                ? planets.getFirst().getName()
                : "any";
        return Buttons.gray(
                owner.factionButtonChecker() + CHOOSE + tile.getPosition() + "|" + combatType + "|" + location + "|"
                        + p1.getColorID() + "|" + p2.getColorID(),
                "Use Skarvald & Torvar",
                FactionEmojis.ghemina);
    }

    @ButtonHandler(CHOOSE)
    public static void choosePlayer(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring(CHOOSE.length()).split("\\|", 5);
        Tile tile = parts.length == 5 ? game.getTileByPosition(parts[0]) : null;
        Player first = parts.length == 5 ? game.getPlayerFromColorOrFaction(parts[3]) : null;
        Player second = parts.length == 5 ? game.getPlayerFromColorOrFaction(parts[4]) : null;
        if (tile == null || first == null || second == null || !player.hasUnexhaustedLeader(ID)) return;
        List<Button> buttons = new ArrayList<>();
        buttons.add(targetButton(player, tile, parts[1], parts[2], first, second));
        if (first != second) buttons.add(targetButton(player, tile, parts[1], parts[2], second, first));
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        AgentLifecycle.deliver(
                AgentOutcome.of(Message.addressedTo(
                        player, ", choose which combat player produces 1 additional hit.", buttons)),
                event,
                player);
    }

    private static Button targetButton(
            Player owner, Tile tile, String type, String planet, Player target, Player opponent) {
        String payload = tile.getPosition() + "|" + type + "|" + planet + "|" + target.getColorID() + "|"
                + opponent.getColorID();
        String id = "ground".equalsIgnoreCase(type) && "any".equals(planet)
                ? owner.factionButtonChecker() + CHOOSE_PLANET + payload
                : ownedButtonId(owner, ID, payload);
        return Buttons.green(id, target.getColorDisplayName(), target.fogSafeEmoji());
    }

    @ButtonHandler(CHOOSE_PLANET)
    public static void choosePlanet(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] parts = buttonID.substring(CHOOSE_PLANET.length()).split("\\|", 5);
        Tile tile = parts.length == 5 ? game.getTileByPosition(parts[0]) : null;
        Player target = parts.length == 5 ? game.getPlayerFromColorOrFaction(parts[3]) : null;
        Player opponent = parts.length == 5 ? game.getPlayerFromColorOrFaction(parts[4]) : null;
        if (tile == null
                || target == null
                || opponent == null
                || target == opponent
                || !player.hasUnexhaustedLeader(ID)) return;
        List<Button> buttons = new ArrayList<>();
        for (Planet planet : tile.getPlanetUnitHolders()) {
            String payload = tile.getPosition() + "|ground|" + planet.getName() + "|" + target.getColorID() + "|"
                    + opponent.getColorID();
            buttons.add(Buttons.green(ownedButtonId(player, ID, payload), "Combat on " + planet.getName()));
        }
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        AgentLifecycle.deliver(
                AgentOutcome.of(Message.addressedTo(player, ", choose the ground combat planet.", buttons)),
                event,
                player);
        ButtonHelper.deleteMessage(event);
    }

    @Override
    public Optional<Hit> decode(Game game, Player user, String payload) {
        String[] parts = payload.split("\\|", 5);
        Tile tile = parts.length == 5 ? game.getTileByPosition(parts[0]) : null;
        Player target = parts.length == 5 ? game.getPlayerFromColorOrFaction(parts[3]) : null;
        Player opponent = parts.length == 5 ? game.getPlayerFromColorOrFaction(parts[4]) : null;
        if (tile == null || target == null || opponent == null || target == opponent) return Optional.empty();
        UnitHolder holder =
                "ground".equalsIgnoreCase(parts[1]) ? tile.getUnitHolders().get(parts[2]) : null;
        if (!"space".equalsIgnoreCase(parts[1]) && !(holder instanceof Planet)) return Optional.empty();
        return Optional.of(new Hit(tile, parts[1], holder instanceof Planet planet ? planet : null, target, opponent));
    }

    @Override
    public AgentOutcome resolve(AgentUse<Hit> use) {
        Game game = use.game();
        Hit hit = use.payload();
        MessageChannel channel = game.isFowMode()
                ? hit.opponent().getCorrectChannel()
                : use.event() == null
                        ? use.user().getCorrectChannel()
                        : use.event().getMessageChannel();
        if (hit.planet() != null) {
            CombatRollService.sendGroundCombatHitAssignment(
                    game,
                    hit.target(),
                    hit.opponent(),
                    hit.tile(),
                    hit.planet(),
                    1,
                    use.event(),
                    use.agentNameFor(hit.opponent()),
                    channel);
        } else {
            CombatRollService.sendSpaceAssignHitsButtons(use.event(), game, hit.opponent(), hit.tile(), 1, channel);
        }
        String targetName =
                game.isFowMode() ? "The selected player" : hit.target().getRepresentationNoPing();
        AgentOutcome outcome = AgentOutcome.of(
                Message.plain(use.user(), targetName + " produced 1 additional hit with _Skarvald & Torvar_."));
        if (game.isFowMode() && hit.target() != use.user()) {
            outcome = outcome.and(Message.addressedTo(hit.target(), " produced 1 additional hit from an agent.")
                    .inCorrectChannel());
        }
        return outcome.deletingPressedMessage();
    }
}
