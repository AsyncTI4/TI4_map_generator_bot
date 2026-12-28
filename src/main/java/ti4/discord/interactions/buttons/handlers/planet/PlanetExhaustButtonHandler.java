package ti4.discord.interactions.buttons.handlers.planet;

import static org.apache.commons.lang3.StringUtils.countMatches;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.commands.planet.PlanetExhaustAbility;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.message.EditedPrompts;
import ti4.service.planet.PlanetService;

@UtilityClass
class PlanetExhaustButtonHandler {

    @ButtonHandler("planetAbilityExhaust_")
    public static void planetAbilityExhaust(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String planet = buttonID.replace("planetAbilityExhaust_", "");
        PlanetExhaustAbility.doAction(event, player, planet, game, true);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    @ButtonHandler("refresh_")
    public static void refresh(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String planetName = buttonID.split("_")[1];
        Player p2 = player;
        if (countMatches(buttonID, "_") > 1) {
            String faction = buttonID.split("_")[2];
            p2 = game.getPlayerFromColorOrFaction(faction);
        }

        PlanetService.refreshPlanet(p2, planetName);
        Message prompt = event.getMessage();
        boolean alreadyEdited = EditedPrompts.wasEdited(game, prompt);
        String readiedTally = readiedTally(
                prompt.getContentRaw(),
                alreadyEdited,
                player.getFactionEmojiOrColor(),
                Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence(planetName, game),
                Lang.of(game));
        prompt.editMessage(readiedTally).queue(Consumers.nop(), BotLogger::catchRestError);
        if (!alreadyEdited) {
            EditedPrompts.markEdited(game, prompt);
        }
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    static String readiedTally(
            String currentContent,
            boolean alreadyEdited,
            String readierEmojiOrColor,
            String planetRepresentation,
            SupportedLanguage lang) {
        if (alreadyEdited) {
            return currentContent + ", " + planetRepresentation;
        }
        return Msg.of("planet.readied.tally")
                .with("player", readierEmojiOrColor)
                .with("planet", planetRepresentation)
                .build(lang);
    }
}
