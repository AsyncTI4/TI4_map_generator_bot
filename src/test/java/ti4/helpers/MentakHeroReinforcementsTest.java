package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;

import java.util.HashSet;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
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
