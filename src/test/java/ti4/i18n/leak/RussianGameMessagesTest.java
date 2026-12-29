package ti4.i18n.leak;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.veldyr.VeldyrUnitHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ActionCardResolvePrompts;
import ti4.helpers.ActionCardResolvePrompts.Target;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.NewStuffHelper;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.explore.ExploreService;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.tactical.TacticalActionService;
import ti4.testUtils.BaseTi4Test;

class RussianGameMessagesTest extends BaseTi4Test {

    @Test
    void auroraResearchBaseExploresInRussian() {
        Game game = russianGame();
        Player player = Mockito.spy(player(game, "veldyr"));
        Tile home = new Tile("18", "101");
        game.setTile(home);
        Mockito.doReturn(home).when(player).getHomeSystemTile();

        try (var messages = mockStatic(MessageHelper.class);
                var explore = mockStatic(ExploreService.class);
                var buttons = mockStatic(ButtonHelper.class)) {
            buttons.when(() -> ButtonHelper.veldyrBTExplore(any(), any(), anyString(), any()))
                    .thenCallRealMethod();
            ButtonHelper.veldyrBTExplore(game, player, "veldyrBTExplore", mock(ButtonInteractionEvent.class));
            assertRussian(sentText(messages), "Аврора");
        }
    }

    @Test
    void salvageYardPromptAndConfirmationAreRussian() {
        Game game = russianGame();
        Player player = player(game, "sol");
        List<String> deck = Mapper.getDeck(game.getAcDeckID()).getNewDeck();
        game.setActionCards(new ArrayList<>(deck));
        String card = deck.getFirst();

        try (var messages = mockStatic(MessageHelper.class);
                var cards = mockStatic(ActionCardHelper.class);
                var buttons = mockStatic(ButtonHelper.class)) {
            NewStuffHelper.resolveGarboziaTE(mock(ButtonInteractionEvent.class), game, player, "garbozia_pick" + card);
            assertRussian(sentText(messages), "Склад Утильсырья Дока И Пика");
        }
        assertRussian(Msg.of("planet.salvageYard.choose").build(game), "Склад Утильсырья Дока И Пика");
    }

    // The action card prompts used to append an English reminder to every card that needs a target.
    @ParameterizedTest
    @EnumSource(Target.class)
    void actionCardPromptsNameTheirTargetInRussian(Target target) {
        Game game = russianGame();
        var prompts = new ActionCardResolvePrompts(player(game, "sol"), game, "Саботаж", true);
        assertRussian(prompts.declare(target), "Напоминаем");
    }

    @Test
    void veldyrMechOfferIsRussian() {
        Game game = russianGame();
        Player player = player(game, "veldyr");
        player.addOwnedUnitByID("veldyr_mech");
        Tile tile = new Tile("19", "101");
        game.setTile(tile);
        tile.getPlanetUnitHolders()
                .getFirst()
                .addUnit(ti4.helpers.Units.getUnitKey(UnitType.Mech, player.getColorID()), 1);

        try (var messages = mockStatic(MessageHelper.class)) {
            VeldyrUnitHandler.offerMechReplacement(game, tile);
            var text = ArgumentCaptor.forClass(String.class);
            @SuppressWarnings("unchecked")
            ArgumentCaptor<List<Button>> buttons = ArgumentCaptor.forClass(List.class);
            messages.verify(
                    () -> MessageHelper.sendMessageToChannelWithButtons(any(), text.capture(), buttons.capture()));
            assertRussian(text.getValue(), "Штормовой Призыватель");
            assertThat(buttons.getValue())
                    .allSatisfy(button -> assertThat(button.getLabel()).doesNotContainPattern("[A-Za-z]"));
        }
    }

    @Test
    void hiredGunsMessagesAreRussian() {
        Game game = russianGame();
        Player nokar = player(game, "nokar");
        Player buyer = game.addPlayer("2", "bob");
        buyer.setFaction(game, "sol");
        buyer.setColor("red");
        game.setActivePlayerID("2");

        try (var messages = mockStatic(MessageHelper.class);
                var buttons = mockStatic(ButtonHelper.class);
                var tactical = mockStatic(TacticalActionService.class);
                var commanders = mockStatic(CommanderUnlockCheckService.class)) {
            var event = mock(ButtonInteractionEvent.class);
            ButtonHelperAbilities.fakeHiredGuns(nokar, game, event);
            ButtonHelperAbilities.startHiredGuns(nokar, game, event);
            assertRussian(sentText(messages), "Наёмники");
            var prompts = ArgumentCaptor.forClass(String.class);
            messages.verify(
                    () -> MessageHelper.sendMessageToChannelWithButtons(any(), prompts.capture(), any()),
                    Mockito.times(2));
            assertThat(prompts.getAllValues()).allSatisfy(text -> assertRussian(text, "корабл"));
        }
    }

    private static String sentText(MockedStatic<MessageHelper> messages) {
        var text = ArgumentCaptor.forClass(String.class);
        messages.verify(() -> MessageHelper.sendMessageToChannel(any(), text.capture()));
        return text.getValue();
    }

    private static void assertRussian(String text, String expected) {
        assertThat(text).contains(expected);
        assertThat(EnglishText.hasEnglishPhrase(text)).as(text).isFalse();
    }

    private static Player player(Game game, String faction) {
        Player player = game.addPlayer("1", "alice");
        player.setFaction(game, faction);
        player.setColor("blue");
        return player;
    }

    private static Game russianGame() {
        Game game = new Game();
        game.setName("test");
        game.setLanguage("ru");
        return game;
    }
}
