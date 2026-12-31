package ti4.service.breakthrough;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.helpers.RegexHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.RemoveCommandCounterService;
import ti4.service.emoji.PlanetEmojis;
import ti4.service.regex.RegexService;

@UtilityClass
public class PsychosporeService {

    private String psychosporeRep(Game game) {
        return Mapper.getBreakthrough("arborecbt").getNameRepresentation(Lang.of(game));
    }

    public List<Button> getPsychosporeButtons(Game game, Player player) {
        String prefix = "resolvePsychospore";
        Predicate<Tile> canUsePsychospore = Tile.tileHasPlayersInfAndCC(player);
        return ButtonHelper.getTilesWithPredicateForAction(player, game, prefix, canUsePsychospore, false);
    }

    public void postInitialButtons(GenericInteractionCreateEvent event, Game game, Player player) {
        List<Button> buttons = getPsychosporeButtons(game, player);
        String message = Msg.of("faction.psychospore.choose")
                .with("card", psychosporeRep(game))
                .build(game);
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
    }

    @ButtonHandler("resolvePsychospore_")
    private void resolvePsychospore(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String rx = "resolvePsychospore_" + RegexHelper.posRegex(game);
        ButtonHelper.deleteMessage(event);
        RegexService.runMatcher(rx, buttonID, matcher -> {
            String pos = matcher.group("pos");

            // Remove Token
            Tile tile = game.getTileByPosition(pos);
            String msg = Msg.of("faction.psychospore.removed")
                    .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                    .with("tile", tile.getRepresentationForButtons(game, player))
                    .with("card", psychosporeRep(game))
                    .build(game);
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
            RemoveCommandCounterService.fromTile(event, player, tile);

            // Place an infantry
            List<Button> bonusInfantry = new ArrayList<>();
            for (String planetOrSpace : tile.getUnitHolders().keySet()) {
                String place = planetOrSpace + ("space".equals(planetOrSpace) ? tile.getPosition() : "");
                String id = player.factionButtonChecker() + "placeOneNDone_skipbuild_gf_" + place;
                if (!"space".equalsIgnoreCase(planetOrSpace)
                        && !player.getPlanetsAllianceMode().contains(planetOrSpace)) {
                    continue;
                }
                String label = Helper.getUnitHolderRepresentation(tile, planetOrSpace, game, player);
                bonusInfantry.add(Buttons.green(id, label, PlanetEmojis.getPlanetEmoji(planetOrSpace)));
            }
            bonusInfantry.add(Buttons.gray("deleteButtons", Msg.of("faction.psychospore.skip.button"), Lang.of(game)));
            String postPsychosporeMsg = Msg.of("faction.psychospore.place")
                    .withPlayer(player, PlayerForm.UNFOGGED)
                    .build(game);
            MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(
                    player.getCorrectChannel(), postPsychosporeMsg, bonusInfantry);
        });
    }
}
