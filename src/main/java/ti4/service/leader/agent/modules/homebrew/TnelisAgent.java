package ti4.service.leader.agent.modules.homebrew;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.apache.commons.lang3.tuple.Pair;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.ids.AgentStepIds;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Arg;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.model.UnitModel;
import ti4.service.emoji.FactionEmojis;
import ti4.service.leader.agent.AgentLifecycle;
import ti4.service.leader.agent.AgentOutcome;
import ti4.service.leader.agent.AgentOutcome.Message;
import ti4.service.leader.agent.AgentTargets;
import ti4.service.leader.agent.AgentUse;
import ti4.service.leader.agent.TargetedAgent;
import ti4.service.tactical.postmovement.BombardmentButton;
import ti4.service.unit.UnitModelValueInjectionService;
import ti4.service.unit.UnitModelValueInjectionService.IntegerValueInjection;

public final class TnelisAgent extends TargetedAgent {

    static final String ID = "tnelisagent";
    private static final String SHIP_STEP = "tnelisAgentShip_";
    private static final String CHOSEN_SHIP_KEY = "tnelisAgentShip";
    private static final String SEPARATOR = "_";

    public TnelisAgent() {
        super(ID, "Davish S'Norri, the Tnelis");
    }

    public static Button button(Player tnelis) {
        return Buttons.gray(
                ownedButtonId(tnelis, ID, tnelis.getFaction()),
                useLabel(tnelis, ID, "Tnelis Agent"),
                FactionEmojis.tnelis);
    }

    @Override
    public Optional<String> unusableReason(Game game, Player user, Player target) {
        Optional<Tile> tile = activeSystem(game);
        if (tile.isEmpty()) {
            return Optional.of("Could not find the active system");
        }
        if (shipsWithAntiFighterBarrage(target, tile.get()).isEmpty()) {
            return Optional.of(target.getFactionEmojiOrColor()
                    + " has no ship with ANTI-FIGHTER BARRAGE in the space area of the active system");
        }
        return Optional.empty();
    }

    @Override
    public AgentOutcome resolve(AgentUse<Player> use) {
        Player shipOwner = use.payload();
        Tile tile = activeSystem(use.game()).orElseThrow();
        List<UnitModel> ships = shipsWithAntiFighterBarrage(shipOwner, tile);
        if (ships.size() == 1) {
            return chooseShip(use.game(), shipOwner, tile, ships.getFirst());
        }
        Player chooser = use.game().isFowMode() ? shipOwner : use.user();
        List<Button> buttons = ships.stream()
                .map(ship -> shipButton(chooser, shipOwner, ship, use.viaYssaril()))
                .toList();
        return AgentOutcome.of(Message.addressedTo(
                chooser, Msg.of("homebrew.tnelisAgent.chooseShip").with("agent", use.agentNameFor(chooser)), buttons));
    }

    private static Button shipButton(Player chooser, Player shipOwner, UnitModel ship, boolean viaYssaril) {
        return Buttons.green(
                ownedStepId(chooser, SHIP_STEP + ship.getAsyncId() + SEPARATOR + shipOwner.getFaction(), viaYssaril),
                Msg.of("homebrew.tnelisAgent.chooseShip.button").with("ship", Arg.model(ModelType.UNIT, ship.getId())),
                chooser,
                ship.getUnitEmoji());
    }

    @ButtonHandler(SHIP_STEP)
    static void resolveShipStep(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String shipAndOwner =
                StringUtils.removeStart(AgentStepIds.parse(buttonID).id(), SHIP_STEP);
        String asyncId = StringUtils.substringBefore(shipAndOwner, SEPARATOR);
        Optional<Tile> tile = activeSystem(game);
        Optional<Player> shipOwner = AgentTargets.player(game, StringUtils.substringAfter(shipAndOwner, SEPARATOR));
        if (tile.isPresent() && shipOwner.isPresent()) {
            shipsWithAntiFighterBarrage(shipOwner.get(), tile.get()).stream()
                    .filter(ship -> ship.getAsyncId().equals(asyncId))
                    .findFirst()
                    .map(ship -> chooseShip(game, shipOwner.get(), tile.get(), ship))
                    .ifPresent(outcome -> AgentLifecycle.deliver(outcome, event, player));
        }
        ButtonHelper.deleteMessage(event);
    }

    private static AgentOutcome chooseShip(Game game, Player shipOwner, Tile tile, UnitModel ship) {
        game.setStoredValue(
                CHOSEN_SHIP_KEY + shipOwner.getFaction(), tile.getPosition() + SEPARATOR + ship.getAsyncId());
        Button roll = BombardmentButton.rollButton(shipOwner, tile);
        return AgentOutcome.of(Message.addressedTo(
                shipOwner,
                Msg.of("homebrew.tnelisAgent.shipMayBombard")
                        .with("ship", Arg.model(ModelType.UNIT, ship.getId()))
                        .with("system", tile.getRepresentationForButtons(game, shipOwner)),
                List.of(roll.withCustomId(shipOwner.factionButtonChecker() + roll.getCustomId()))));
    }

    public static List<UnitModel> shipsWithAntiFighterBarrage(Player player, Tile tile) {
        return tile.getSpaceUnitHolder().getUnitAsyncIdsOnHolder(player.getColorID()).entrySet().stream()
                .filter(entry -> entry.getValue() > 0)
                .map(entry -> player.getPriorityUnitByAsyncID(entry.getKey(), null))
                .filter(unit -> unit != null && unit.getIsShip() && unit.getAfbDieCount(player) > 0)
                .toList();
    }

    public static Optional<UnitModel> bombardingShip(Player player, Tile tile) {
        String chosen = player.getGame().getStoredValue(CHOSEN_SHIP_KEY + player.getFaction());
        if (chosen.isEmpty() || !StringUtils.substringBefore(chosen, SEPARATOR).equals(tile.getPosition())) {
            return Optional.empty();
        }
        String asyncId = StringUtils.substringAfter(chosen, SEPARATOR);
        return shipsWithAntiFighterBarrage(player, tile).stream()
                .filter(ship -> ship.getAsyncId().equals(asyncId))
                .findFirst()
                .map(ship -> withBarrageAsBombardment(ship, player));
    }

    private static UnitModel withBarrageAsBombardment(UnitModel ship, Player player) {
        return UnitModelValueInjectionService.injectValues(
                ship,
                IntegerValueInjection.create()
                        .bombardDieCount(ship.getAfbDieCount(player), true)
                        .bombardHitsOn(ship.getAfbHitsOn(player), true));
    }

    public static void addBombardingShip(Player player, Tile tile, Map<Pair<UnitModel, UnitHolder>, Integer> units) {
        bombardingShip(player, tile)
                .ifPresent(ship -> units.merge(new ImmutablePair<>(ship, tile.getSpaceUnitHolder()), 1, Integer::sum));
    }

    public static void clearChosenShips(Game game) {
        game.getRealPlayers().forEach(player -> game.removeStoredValue(CHOSEN_SHIP_KEY + player.getFaction()));
    }
}
