package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import ti4.discord.interactions.buttons.handlers.faction.base.mentak.MentakHeroRelocationHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

// Ipswitch, Loose Cannon places ships "from your reinforcements", so the plastic limits apply.
class MentakHeroReinforcementsTest extends BaseTi4Test {

    private Game game;
    private Player mentak;
    private Player letnev;
    private Tile combatTile;
    private Tile otherTile;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.newGameSetup();
        game.setName("mentak-hero-reinforcements-test");
        game.setCcNPlasticLimit(true);
        combatTile = new Tile("19", "101");
        otherTile = new Tile("20", "102");
        game.setTile(combatTile);
        game.setTile(otherTile);
        mentak = addPlayer("111", "mentak", "black");
        letnev = addPlayer("222", "letnev", "red");
    }

    @Test
    void placesTheShipWhileOneIsLeft() {
        assertThat(placedMessage(1, "flagship")).contains("placed 1 of the flagship ");

        assertThat(shipsInCombat(UnitType.Flagship)).isEqualTo(1);
    }

    @Test
    void neverPlacesASecondFlagship() {
        putElsewhere(UnitType.Flagship, 1);

        assertNoPlacedMessage(1, "flagship");

        assertThat(shipsInCombat(UnitType.Flagship)).isZero();
    }

    @Test
    void placesOnlyAsManyCarriersAsAreLeft() {
        putElsewhere(UnitType.Carrier, mentak.getUnitCap("cv") - 1);

        assertThat(placedMessage(2, "carrier")).contains("placed 1 of the carrier ");

        assertThat(shipsInCombat(UnitType.Carrier)).isEqualTo(1);
    }

    @Test
    void fightersAreNotLimited() {
        putElsewhere(UnitType.Fighter, 50);

        assertThat(placedMessage(3, "fighter")).contains("placed 3 of the fighters ");

        assertThat(shipsInCombat(UnitType.Fighter)).isEqualTo(3);
    }

    @Test
    void gamesWithoutPlasticLimitsAreNotLimited() {
        game.setCcNPlasticLimit(false);
        putElsewhere(UnitType.Flagship, 1);

        assertThat(placedMessage(1, "flagship")).contains("placed 1 of the flagship ");

        assertThat(shipsInCombat(UnitType.Flagship)).isEqualTo(1);
    }

    @Test
    void offersOnlySystemsWithoutMentaksCommandTokenWhenNoneAreLeft() {
        putElsewhere(UnitType.Flagship, 1);
        assertThat(relocationButtons(1, "flagship")).hasSize(2);

        otherTile.addCC(Mapper.getCCID(mentak.getColor()));

        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class)) {
            resolveHero(1, "flagship");
            messages.verify(
                    () -> MessageHelper.sendMessageToChannelWithButtons(any(), any(Msg.class), eq(game), anyList()),
                    never());
            messages.verify(() -> MessageHelper.sendMessageToChannel(any(), any(Msg.class), eq(game)));
        }
    }

    @Test
    void pressingASystemMovesOneShipUndamagedAndOffersTheRest() {
        putElsewhere(UnitType.Carrier, mentak.getUnitCap("cv"));
        otherTile.getSpaceUnitHolder().addDamagedUnit(key(UnitType.Carrier), 1);
        game.setStoredValue("mentakHero", mentak.getFaction());
        String button = relocationButtons(2, "carrier").getFirst().getCustomId();

        List<Button> next = press(button);

        assertThat(shipsInCombat(UnitType.Carrier)).isEqualTo(1);
        assertThat(combatTile.getSpaceUnitHolder().getDamagedUnitCount(key(UnitType.Carrier)))
                .isZero();
        assertThat(shipsElsewhere(UnitType.Carrier)).isEqualTo(mentak.getUnitCap("cv") - 1);
        assertThat(next.getFirst().getCustomId()).endsWith("_1");
    }

    @Test
    void nothingMovesOnceTheHeroHasEndedOrTheSystemGainedACommandToken() {
        putElsewhere(UnitType.Flagship, 1);
        String button = relocationButtons(1, "flagship").getFirst().getCustomId();

        press(button);
        assertThat(shipsInCombat(UnitType.Flagship)).isZero();

        game.setStoredValue("mentakHero", mentak.getFaction());
        otherTile.addCC(Mapper.getCCID(mentak.getColor()));
        press(button);
        assertThat(shipsInCombat(UnitType.Flagship)).isZero();
        assertThat(shipsElsewhere(UnitType.Flagship)).isEqualTo(1);
    }

    private int shipsElsewhere(UnitType type) {
        return otherTile.getSpaceUnitHolder().getUnitCount(key(type));
    }

    private List<Button> relocationButtons(int destroyed, String unit) {
        return sentButtons(() -> resolveHero(destroyed, unit));
    }

    private List<Button> press(String customId) {
        String buttonId = customId.substring(customId.indexOf("mentakHeroRelocate_"));
        return sentButtons(() -> MentakHeroRelocationHandler.relocateShip(game, mentak, null, buttonId));
    }

    private List<Button> sentButtons(Runnable action) {
        List<Button> sent = new ArrayList<>();
        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class)) {
            messages.when(() ->
                            MessageHelper.sendMessageToChannelWithButtons(any(), any(Msg.class), eq(game), anyList()))
                    .thenAnswer(call -> sent.addAll(call.getArgument(3)));
            action.run();
        }
        return sent;
    }

    private Player addPlayer(String id, String faction, String color) {
        Player player = game.addPlayer(id, faction);
        player.setFaction(game, faction);
        player.setColor(color);
        player.setUnitsOwned(new HashSet<>(Mapper.getFaction(faction).getUnits()));
        return player;
    }

    private UnitKey key(UnitType type) {
        return Units.getUnitKey(type, mentak.getColorID());
    }

    private void putElsewhere(UnitType type, int count) {
        otherTile.addUnit(Constants.SPACE, key(type), count);
    }

    private int shipsInCombat(UnitType type) {
        return combatTile.getSpaceUnitHolder().getUnitCount(key(type));
    }

    private String placedMessage(int destroyed, String unit) {
        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class)) {
            resolveHero(destroyed, unit);
            ArgumentCaptor<Msg> sent = ArgumentCaptor.forClass(Msg.class);
            messages.verify(() -> MessageHelper.sendMessageToEventChannel(any(), sent.capture(), eq(game)));
            return sent.getValue().build(SupportedLanguage.EN);
        }
    }

    private void assertNoPlacedMessage(int destroyed, String unit) {
        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class)) {
            resolveHero(destroyed, unit);
            messages.verify(() -> MessageHelper.sendMessageToEventChannel(any(), any(Msg.class), any()), never());
        }
    }

    private void resolveHero(int destroyed, String unit) {
        ButtonHelperFactionSpecific.mentakHeroProducesUnit(letnev, game, mentak, destroyed, unit, null, combatTile);
    }
}
