package ti4.service.breakthrough;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.helpers.RegexHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.helpers.thundersedge.BreakthroughCommandHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.regex.RegexService;

@UtilityClass
public class EidolonMaximumService {

    private static final List<Msg> QUOTES = List.of(
            Msg.of("faction.eidolonMaximum.quote.ready"),
            Msg.of("faction.eidolonMaximum.quote.interlocks"),
            Msg.of("faction.eidolonMaximum.quote.dynatherms"),
            Msg.of("faction.eidolonMaximum.quote.infracells"),
            Msg.of("faction.eidolonMaximum.quote.megathrusters"),
            Msg.of("faction.eidolonMaximum.quote.go"),
            Msg.of("faction.eidolonMaximum.quote.legs"),
            Msg.of("faction.eidolonMaximum.quote.arms"),
            Msg.of("faction.eidolonMaximum.quote.head"));

    private boolean playerHasIdleMax(Player player) {
        return player.hasUnlockedBreakthrough("naazbt") && !player.hasActiveBreakthrough("naazbt");
    }

    public void sendEidolonMaximumFlipButtons(Game game, Player player) {
        checkIfAbleToFlip(game, player);
    }

    @ButtonHandler("checkEidolonMaximum")
    private void checkIfAbleToFlip(Game game, Player player) {
        if (!playerHasIdleMax(player)) return;

        for (Tile tile : ButtonHelper.getTilesOfPlayersSpecificUnits(game, player, UnitType.Mech)) {
            int count = 0;
            List<UnitHolder> availableSpots = new ArrayList<>();
            for (UnitHolder uh : tile.getUnitHolders().values()) {
                int x = uh.getUnitCount(UnitType.Mech, player);
                if (x > 0) availableSpots.add(uh);
                count += x;
            }
            if (count == 4) {
                sendFlipButtonsToCardsInfo(player, tile, availableSpots);
                return;
            }
        }
    }

    private void sendFlipButtonsToCardsInfo(Player player, Tile tile, List<UnitHolder> unitHolders) {
        String tileRep = tile.getRepresentationForButtons(player.getGame(), player);
        String msg = Msg.of("faction.eidolon.offer")
                .withPlayer(player, PlayerForm.UNFOGGED_NO_PING)
                .with("tile", tileRep)
                .with("card", Mapper.getBreakthrough("naazbt").getRepresentation(true, Lang.of(player)))
                .build(player);
        List<Button> buttons = new ArrayList<>();
        for (UnitHolder uh : unitHolders) {
            String id = "activateEidolonMaximum_" + tile.getPosition() + "_" + uh.getName();
            String label = Msg.of("faction.eidolon.space.button").build(player);
            if (!"space".equals(uh.getName()))
                label = Msg.of("faction.eidolon.planet.button")
                        .with("planet", Helper.getPlanetName(uh.getName(), Lang.of(player)))
                        .build(player);
            buttons.add(Buttons.green(id, label));
        }
        MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons);
    }

    @ButtonHandler("activateEidolonMaximum_")
    private void flipEidolonMaximum(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex = "activateEidolonMaximum_" + RegexHelper.posRegex(game) + "_"
                + RegexHelper.unitHolderRegex(game, "unitholder");
        RegexService.runMatcher(regex, buttonID, matcher -> {
            // fetch data
            Tile tile = game.getTileByPosition(matcher.group("pos"));
            String keepUnitHolder = matcher.group("unitholder");

            // validate that there are still 4 mechs here
            int mechs = tile.getUnitHolders().values().stream()
                    .mapToInt(h -> h.getUnitCount(UnitType.Mech, player))
                    .sum();
            if (mechs < 4) {
                MessageHelper.sendEphemeralMessageToEventChannel(
                        event, Msg.of("faction.eidolon.unavailable").build(player));
                ButtonHelper.deleteMessage(event);
                return;
            }

            // Remove all other mechs
            UnitKey mech = Units.getUnitKey(UnitType.Mech, player.getColorID());
            for (UnitHolder uh : tile.getUnitHolders().values()) {
                if (uh.getName().equals(keepUnitHolder) || uh.getUnitCount(mech) == 4) {
                    uh.removeUnit(mech, uh.getUnitCount(mech) - 1);
                } else {
                    uh.removeUnit(mech, uh.getUnitCount(mech));
                }
            }

            BreakthroughCommandHelper.activateBreakthrough(event, player, "naazbt");

            sendTimedQuoteSequence(player.getCorrectChannel(), Lang.of(player), 0);
        });
        ButtonHelper.deleteMessage(event);
    }

    private static void sendTimedQuoteSequence(MessageChannel channel, SupportedLanguage language, int index) {
        if (index >= QUOTES.size()) return;

        channel.sendMessage(QUOTES.get(index).build(language))
                .queueAfter(2, TimeUnit.SECONDS, _ -> sendTimedQuoteSequence(channel, language, index + 1));
    }
}
