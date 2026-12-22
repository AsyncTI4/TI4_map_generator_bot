package ti4.service.leader.agent.modules.homebrew.beans;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.emoji.FactionEmojis;
import ti4.service.leader.agent.AgentOutcome;
import ti4.service.leader.agent.AgentOutcome.Message;
import ti4.service.leader.agent.AgentUse;
import ti4.service.leader.agent.TargetedAgent;

public final class ValhavnAgent extends TargetedAgent {

    static final String ID = "valhavnagent";

    public ValhavnAgent() {
        super(ID, "Thorberg Skafhógg, the Valhavn");
    }

    public static void offerAtEndOfTurn(Game game, Player target) {
        if (!target.isRealPlayer()) {
            return;
        }
        for (Player holder : game.getRealPlayers()) {
            if (!holder.hasUnexhaustedLeader(ID) || !canResolve(game, holder, target)) {
                continue;
            }
            MessageHelper.sendMessageToChannelWithButtons(
                    holder.getCardsInfoThread(),
                    holder.getRepresentationNoPing() + ", "
                            + (game.isFowMode() ? "another player" : target.getRepresentationNoPing())
                            + " ended their turn. You may use Thorberg Skafhógg, the Valhavn agent, to let them place units.",
                    List.of(
                            Buttons.gray(
                                    ownedButtonId(holder, ID, FoWHelper.factionOrColorForButtonId(target)),
                                    useLabel(holder, ID, "Valhavn Agent"),
                                    FactionEmojis.valhavn),
                            Buttons.DECLINE_DELETE_BUTTONS));
        }
    }

    @Override
    public AgentOutcome resolve(AgentUse<Player> use) {
        Player holder = use.user();
        Player target = use.payload();
        List<Button> pdsPlacements = pdsPlacementButtons(use.game(), target);
        AgentOutcome outcome = AgentOutcome.none().deletingPressedMessage();
        if (!pdsPlacements.isEmpty()) {
            outcome = outcome.and(Message.addressedTo(
                            target,
                            ", choose the planet on which to place 1 PDS with " + use.agentNameFor(target) + ".",
                            pdsPlacements)
                    .forEveryone()
                    .withPagedButtons());
        }
        if (holder != target) {
            List<Button> infantryPlacements = infantryPlacementButtons(use.game(), holder);
            if (!infantryPlacements.isEmpty()) {
                outcome = outcome.and(Message.addressedTo(
                                holder,
                                ", choose the planet on which to place 2 infantry with " + use.agentNameFor(holder)
                                        + ".",
                                infantryPlacements)
                        .inCorrectChannel()
                        .withPagedButtons());
            }
        }
        return outcome;
    }

    @Override
    public Optional<String> unusableReason(Game game, Player user, Player target) {
        return !canResolve(game, user, target)
                ? Optional.of(target.getRepresentationNoPing() + " has no legal Thorberg Skafhógg placements")
                : Optional.empty();
    }

    private static boolean canResolve(Game game, Player holder, Player target) {
        return !pdsPlacementButtons(game, target).isEmpty()
                || holder != target && !infantryPlacementButtons(game, holder).isEmpty();
    }

    private static List<Button> pdsPlacementButtons(Game game, Player target) {
        List<Button> buttons = new ArrayList<>();
        if (hasReinforcement(game, target, UnitType.Pds, 1)) {
            for (String planetName : target.getPlanets()) {
                if (game.getUnitHolderFromPlanet(planetName) == null) {
                    continue;
                }
                buttons.add(Buttons.green(
                        target.factionButtonChecker() + "placeOneNDone_skipbuild_pds_" + planetName,
                        Msg.of("common.blueReverieTech.place1PdsOn.button")
                                .with("planet", Helper.getPlanetRepresentation(planetName, game))
                                .build(game)));
            }
        }

        return buttons;
    }

    private static List<Button> infantryPlacementButtons(Game game, Player holder) {
        List<Button> buttons = new ArrayList<>();
        for (String planetName : pdsPlanets(game, holder)) {
            buttons.add(Buttons.green(
                    holder.factionButtonChecker() + "placeOneNDone_skipbuild_2gf_" + planetName,
                    Msg.of("common.yin.infantry.button")
                            .with("planet", Helper.getPlanetRepresentation(planetName, game))
                            .build(game)));
        }
        return buttons;
    }

    private static boolean hasReinforcement(Game game, Player player, UnitType unitType, int amount) {
        return ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, unitType.value, true) + amount
                <= player.getUnitCap(unitType.value);
    }

    private static List<String> pdsPlanets(Game game, Player player) {
        LinkedHashSet<String> planets = new LinkedHashSet<>();
        for (Tile tile : game.getTileMap().values()) {
            for (Planet planet : tile.getPlanetUnitHolders()) {
                if (planet.getUnitCount(UnitType.Pds, player) > 0) {
                    planets.add(planet.getName());
                }
            }
        }
        return List.copyOf(planets);
    }
}
