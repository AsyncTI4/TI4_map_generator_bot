package ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.verydith;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;

@UtilityClass
public class VerydithLeadersHandler {
    private static final String CHOOSE_PLAYER = "chooseVerydithPlayer_";
    private static final String SELECT_SYSTEM = "selectVerydithHeroSystem_";

    // Commander
    public static void checkVerydithCommander(Game activeMap) {
        for (Tile tile : activeMap.getTileMap().values()) {
            boolean hasCommandToken = activeMap.getRealPlayers().stream().anyMatch(tile::hasPlayerCC);
            for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
                if (!(unitHolder instanceof Planet planet)) {
                    continue;
                }
                boolean controlledByCommanderHolder = activeMap.getRealPlayers().stream()
                        .anyMatch(player -> activeMap.playerHasLeaderUnlockedOrAlliance(player, "verydithcommander")
                                && player.getPlanets().contains(planet.getName()));
                if (hasCommandToken && controlledByCommanderHolder) {
                    if (!planet.getTokenList().contains(Constants.VERYDITH_ATTACHMENT_PNG)) {
                        planet.addToken(Constants.VERYDITH_ATTACHMENT_PNG);
                    }
                } else {
                    planet.removeToken(Constants.VERYDITH_ATTACHMENT_PNG);
                }
            }
        }
    }

    // Hero
    public static void startVerydithHero(GenericInteractionCreateEvent event, Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (Player target : game.getRealPlayers()) {
            if (target == player) {
                continue;
            }
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + CHOOSE_PLAYER + target.getColor(),
                    target.getFactionNameOrColor(),
                    target.getFactionEmojiOrColor()));
        }

        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentation()
                        + ", select the player whose command token you would like to place in a system.",
                buttons);
    }

    @ButtonHandler(CHOOSE_PLAYER)
    public static void selectVerydithHeroSystem(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (game == null || player == null) {
            return;
        }

        String payload = buttonID.replace(CHOOSE_PLAYER, "");
        Player targetPlayer = game.getPlayerFromColorOrFaction(payload);
        if (targetPlayer == null) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("common.game.playerMissing"), Lang.of(game), game));
            ButtonHelper.deleteMessage(event);
            return;
        }

        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);

        List<Button> systems = new ArrayList<>();
        String targetCCId = Mapper.getCCID(targetPlayer.getColor());
        for (Tile tile : ButtonHelper.getTilesWithShipsInTheSystem(player, game)) {
            if (tile.hasCC(targetCCId)) {
                continue;
            }

            systems.add(Buttons.green(
                    player.factionButtonChecker() + SELECT_SYSTEM + targetPlayer.getColor() + "|" + tile.getPosition(),
                    tile.getRepresentationForButtons(game, player)));
        }

        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentationNoPing() + ", select the system in which to place one of "
                        + targetPlayer.getFactionNameOrColor() + "'s command tokens.",
                systems);
    }

    @ButtonHandler(SELECT_SYSTEM)
    public static void resolveVerydithHero(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (game == null || player == null) {
            return;
        }

        String[] payload = buttonID.replace(SELECT_SYSTEM, "").split("\\|", 2);
        if (payload.length != 2) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        String faction = payload[0];
        String tilePos = payload[1];

        Player target = game.getPlayerFromColorOrFaction(faction);
        Tile tile = game.getTileByPosition(tilePos);
        if (target == null) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("common.game.playerMissing"), Lang.of(game), game));
            ButtonHelper.deleteMessage(event);
            return;
        }
        if (tile == null) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("common.game.tileMissing"), Lang.of(game), game));
            ButtonHelper.deleteMessage(event);
            return;
        }

        String targetCCId = Mapper.getCCID(target.getColor());
        tile.addCC(targetCCId);

        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentation() + " added 1 of " + target.getFactionNameOrColor() + "'s command tokens to "
                        + tile.getRepresentation() + " using _Aranth Vel_, the Verydith Hero.");
        VerydithBreakthroughHandler.notifyTokenOwnerInFog(game, player, target, tile);

        ButtonHelper.deleteMessage(event);
    }
}
