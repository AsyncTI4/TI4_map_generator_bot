package ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.tyris;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperCommanders;
import ti4.helpers.Helper;
import ti4.helpers.RelicHelper;
import ti4.message.MessageHelper;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.UnitEmojis;
import ti4.service.leader.PlayHeroService;

@UtilityClass
public class TyrisLeaderHandler {
    private static final String HERO_BUTTON = "leader_tyrishero";

    public static void resolveMechAction(Player player, Game game, ButtonInteractionEvent event) {
        String successMessage = player.getFactionEmoji()
                + " spent 1 strategy token using Chrono-Tactician Xelthar, the Tyris Commander ("
                + player.getStrategicCC() + "->" + (player.getStrategicCC() - 1) + ").";
        if (!player.hasRelicReady("emelpar")) {
            player.setStrategicCC(player.getStrategicCC() - 1);
            ButtonHelperCommanders.resolveMuaatCommanderCheck(
                    player, game, event, FactionEmojis.tyris + " **Tyris Commander**");
        } else {
            player.addExhaustedRelic("emelpar");
            successMessage = player.getFactionEmoji() + " used the _" + RelicHelper.sillySpelling()
                    + "_ to use Chrono-Tactician Xelthar, the Tyris Commander.";
        }
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), successMessage);
        List<Button> buttons = new ArrayList<>(
                Helper.getPlanetPlaceUnitButtons(player, game, "mech", "placeOneNDone_skipbuildcomponent"));
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                "Please choose the planet you wish to place 1 " + UnitEmojis.mech + " mech on.",
                buttons);
    }

    public static void addCommanderActionButton(
            Player p1, String factionChecker, String prefix, List<Button> compButtons) {
        if (p1.getStrategicCC() <= 0 && !p1.hasRelicReady("emelpar")) return;
        compButtons.add(Buttons.green(
                factionChecker + prefix + "ability_tyrisCommanderMech", "Place Mech for 1 Token", FactionEmojis.tyris));
    }

    public static void offerInfantry(Game game, Player player) {
        List<Button> buttons =
                new ArrayList<>(Helper.getPlanetPlaceUnitButtons(player, game, "gf", "placeOneNDone_skipbuild"));
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentationUnfogged()
                        + " you may use Chrono-Tactician Xelthar to place 1 "
                        + UnitEmojis.infantry + " infantry on a planet you control.",
                buttons);
    }

    @ButtonHandler(HERO_BUTTON)
    public static void playHero(Game game, Player player, ButtonInteractionEvent event) {
        if (!player.isActivePlayer() || !player.hasLeaderUnlocked("tyrishero")) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "You can only use Fatebreaker Azhurak at the start of your turn with the hero unlocked.");
            return;
        }
        PlayHeroService.playHero(event, game, player, player.unsafeGetLeader("tyrishero"));
        ButtonHelper.deleteMessage(event);
    }

    public static void activateHero(Game game, Player player) {
        game.setStoredValue("tyrisHeroTurn_" + player.getFaction(), heroTurn(game, player));
    }

    public static boolean isHeroActiveThisTurn(Game game, Player player) {
        return heroTurn(game, player).equals(game.getStoredValue("tyrisHeroTurn_" + player.getFaction()));
    }

    private static String heroTurn(Game game, Player player) {
        return game.getRound() + "_" + player.getInRoundTurnCount();
    }

    public static void offerHeroAtStartOfTurn(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(
                player.factionButtonChecker() + HERO_BUTTON,
                "Use Fatebreaker Azhurak (Unlimited Actions)",
                FactionEmojis.tyris));
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentationUnfogged()
                        + ", you may use Fatebreaker Azhurak at the start of this turn for unlimited actions.",
                buttons);
    }
}
