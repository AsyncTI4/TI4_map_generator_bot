package ti4.service.leader.agent.modules.homebrew.beans;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.TechnologyModel.TechnologyType;
import ti4.service.leader.agent.AgentOutcome;
import ti4.service.leader.agent.AgentOutcome.Message;
import ti4.service.leader.agent.AgentUse;
import ti4.service.leader.agent.TargetedAgent;
import ti4.service.tech.ListTechService;

public final class MigoAgent extends TargetedAgent {

    static final String ID = "migoagent";
    private static final String SELECT_PLANET = "migoAgentSelectPlanet_";

    public MigoAgent() {
        super(ID, "N'ghaath, the Mi-Go");
    }

    @Override
    public Optional<String> unusableReason(Game game, Player user, Player target) {
        if (target == user) {
            return Optional.of("N'ghaath must target another player");
        }
        if (eligiblePlanets(game, target).isEmpty()) {
            return Optional.of(target.getFactionEmojiOrColor() + " has no ready planet with a technology specialty");
        }
        return Optional.empty();
    }

    @Override
    public AgentOutcome resolve(AgentUse<Player> use) {
        Player target = use.payload();
        return AgentOutcome.of(Message.addressedTo(
                target,
                ", choose the technology-specialty planet to exhaust with " + use.agentNameFor(target) + ".",
                planetButtons(use.game(), target)));
    }

    @ButtonHandler(SELECT_PLANET)
    static void selectPlanet(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String planetName = buttonID.substring(SELECT_PLANET.length());
        Planet planet = game.getPlanetsInfo().get(planetName);
        if (!isEligiblePlanet(player, planet)) {
            return;
        }

        player.exhaustPlanet(planetName);
        List<Button> buttons = new ArrayList<>(researchButtons(game, player, planet));
        buttons.add(Buttons.DONE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Msg.of("homebrew.migoAgent.exhaustedWithResearchATechnologyMatching")
                        .withPlayer(player)
                        .with("planet", Helper.getPlanetRepresentation(planetName, game))
                        .with("detail", (game.isFowMode() ? Msg.of("common.agent") : Arg.raw("N'ghaath")))
                        .build(game),
                buttons);

        ButtonHelper.deleteMessage(event);
    }

    private static List<Button> planetButtons(Game game, Player player) {
        return eligiblePlanets(game, player).stream()
                .map(planet -> Buttons.gray(
                        player.factionButtonChecker() + SELECT_PLANET + planet.getName(),
                        Helper.getPlanetRepresentation(planet.getName(), game)))
                .toList();
    }

    private static List<Planet> eligiblePlanets(Game game, Player player) {
        return player.getPlanets().stream()
                .map(game.getPlanetsInfo()::get)
                .filter(planet -> isEligiblePlanet(player, planet))
                .toList();
    }

    private static boolean isEligiblePlanet(Player player, Planet planet) {
        return planet != null
                && player.getPlanets().contains(planet.getName())
                && !player.getExhaustedPlanets().contains(planet.getName())
                && TechnologyType.mainFour.stream().anyMatch(planet::hasTechSpecialty);
    }

    private static List<Button> researchButtons(Game game, Player player, Planet planet) {
        return TechnologyType.mainFour.stream()
                .filter(planet::hasTechSpecialty)
                .flatMap(type -> ListTechService.getAllTechOfAType(game, type.toString(), player, false, true).stream())
                .distinct()
                .collect(java.util.stream.Collectors.collectingAndThen(
                        java.util.stream.Collectors.toList(),
                        techs -> ListTechService.getTechButtons(techs, player, "noPay")));
    }
}
