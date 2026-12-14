package ti4.discord.interactions.buttons.handlers.planet;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Lang;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;
import ti4.service.tech.ListTechService;

@UtilityClass
public class MnemosyneLegendaryButtonHandler {

    public static final String MNEMOSYNE = "mnemosyne";
    private static final String PURGE = "innovativeFluxPurge_";
    private static final List<String> TECH_TYPES =
            List.of("propulsion", "biotic", "cybernetic", "warfare", "unitupgrade");

    public static void offerOnPass(Game game, Player player) {
        if (!player.hasPlanet(MNEMOSYNE)
                || player.getExhaustedPlanetsAbilities().contains(MNEMOSYNE)
                || player.getTechs().isEmpty()) {
            return;
        }
        List<Button> buttons = List.of(
                Buttons.green(
                        player.factionButtonChecker() + "planetAbilityExhaust_" + MNEMOSYNE, "Use Innovative Flux"),
                Buttons.declineDeleteButtons(Lang.forCorrectChannel(player)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", you may exhaust _Innovative Flux_ (Mnemosyne) to purge 1 technology"
                        + " you own and gain 1 technology with the same number of prerequisites.",
                buttons);
    }

    public static void offerPurge(Player player) {
        List<Button> buttons = new ArrayList<>();
        for (String techId : player.getTechs()) {
            TechnologyModel tech = Mapper.getTech(techId);
            if (tech == null) continue;
            buttons.add(Buttons.red(
                    player.factionButtonChecker() + PURGE + techId,
                    tech.getName() + " (" + prerequisites(tech) + ")",
                    tech.getCondensedReqsEmojis(true)));
        }
        buttons.add(Buttons.doneDeleteButtons(Lang.forCorrectChannel(player)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", choose 1 technology to purge. The number in brackets is how many"
                        + " prerequisites it has; you then gain 1 technology with the same number.",
                buttons);
    }

    @ButtonHandler(PURGE)
    public static void purge(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String techId = buttonID.substring(PURGE.length());
        TechnologyModel tech = Mapper.getTech(techId);
        if (tech == null || !player.hasPlanet(MNEMOSYNE) || !player.hasTech(techId)) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "That technology can't be purged now.");
            return;
        }
        player.exhaustPlanetAbility(MNEMOSYNE);
        player.purgeTech(techId);
        ButtonHelper.deleteMessage(event);
        int prerequisites = prerequisites(tech);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation(false, false) + " used _Innovative Flux_ to purge "
                        + tech.getNameRepresentation() + ".");
        List<TechnologyModel> options = gainOptions(game, player, prerequisites);
        if (options.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation() + ", there is no technology with " + prerequisites
                            + " prerequisites left for you to gain.");
            return;
        }
        List<Button> buttons = new ArrayList<>(ListTechService.getTechButtons(options, player, "free"));
        buttons.add(Buttons.doneDeleteButtons(Lang.forCorrectChannel(player)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", choose 1 technology with " + prerequisites + " prerequisites to gain.",
                buttons);
    }

    static List<TechnologyModel> gainOptions(Game game, Player player, int prerequisites) {
        Map<String, TechnologyModel> options = new LinkedHashMap<>();
        for (String type : TECH_TYPES) {
            for (TechnologyModel tech : ListTechService.getAllTechOfAType(game, type, player)) {
                if (prerequisites(tech) == prerequisites) options.putIfAbsent(tech.getAlias(), tech);
            }
        }
        return new ArrayList<>(options.values());
    }

    private static int prerequisites(TechnologyModel tech) {
        return tech.getRequirements().orElse("").length();
    }
}
