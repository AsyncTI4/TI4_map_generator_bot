package ti4.i18n.leak;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.ManagedGame;
import ti4.helpers.ButtonHelperCommanders;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.Helper;
import ti4.helpers.SearchGameHelper;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;
import ti4.service.game.TeamSeatService;
import ti4.testUtils.BaseTi4Test;

class RussianCardNotesAndGameListTest extends BaseTi4Test {

    @Test
    void officialPromissoryNotesHaveNoEnglishInTheHandList() {
        Game game = russianGame();
        assertThat(Mapper.getPromissoryNotes().values())
                .filteredOn(note -> note.getSource().isOfficial() && note.getNotes() != null)
                .isNotEmpty()
                .allSatisfy(note -> {
                    assertThat(EnglishText.hasEnglishPhrase(note.getTextFormatted(game)))
                            .isFalse();
                    assertThat(note.getRepresentationEmbed(SupportedLanguage.RU).getDescription())
                            .doesNotContain(note.getNotes());
                });
    }

    @Test
    void publicObjectiveNotesAreRussian() {
        assertThat(Mapper.getPublicObjectives().values())
                .filteredOn(objective -> objective.getNotes() != null)
                .isNotEmpty()
                .allSatisfy(objective -> assertThat(objective
                                .getRepresentationEmbed(SupportedLanguage.RU)
                                .getDescription())
                        .doesNotContain(objective.getNotes()));
    }

    @ParameterizedTest
    @CsvSource({
        "ABILITY, abilities",
        "ACTION_CARD, action_cards",
        "AGENDA, agendas",
        "BREAKTHROUGH, breakthroughs",
        "GALACTIC_EVENT, galactic_events",
        "LEADER, leaders",
        "PROMISSORY_NOTE, promissory_notes",
        "PUBLIC_OBJECTIVE, public_objectives",
        "RELIC, relics",
        "SECRET_OBJECTIVE, secret_objectives",
        "TECHNOLOGY, technologies",
        "UNIT, units"
    })
    void notesOnCardsOfRussianGamesAreTranslated(ModelType type, String folder) throws IOException {
        List<String> untranslated = new ArrayList<>();
        for (JsonNode card : cardsWithNotes(folder)) {
            ComponentSource source =
                    ComponentSource.fromString(card.path("source").asText());
            if (source == null || !source.isOfficial() || source == ComponentSource.twilights_fall) continue;
            String id = card.path(card.has("alias") ? "alias" : "id").asText();
            String note = card.path("notes").asText();
            String russian = Mapper.getLocalizedText().field(type, id, "notes", note, SupportedLanguage.RU);
            if (russian.equals(note) || EnglishText.hasEnglishPhrase(russian)) untranslated.add(id);
        }
        assertThat(untranslated).isEmpty();
    }

    private static List<JsonNode> cardsWithNotes(String directory) throws IOException {
        ObjectMapper json = new ObjectMapper();
        List<JsonNode> cards = new ArrayList<>();
        try (Stream<Path> files = Files.walk(Path.of("src/main/resources/data", directory))) {
            for (Path file :
                    files.filter(path -> path.toString().endsWith(".json")).toList()) {
                json.readTree(file.toFile()).forEach(card -> {
                    if (card.hasNonNull("notes")) cards.add(card);
                });
            }
        }
        return cards;
    }

    @Test
    void cardsPrintTheirRussianNote() {
        assertThat(Mapper.getRelic("stellarconverter")
                        .getRepresentationEmbed(false, false, SupportedLanguage.RU)
                        .getFields()
                        .toString())
                .doesNotContain("You ");
        assertThat(Mapper.getTech("iihq").getRepresentation(true, SupportedLanguage.RU))
                .contains("Кустодия Вигилия")
                .doesNotContain("Custodia");
        assertThat(Mapper.getAgenda("execution").getRepresentation(null, SupportedLanguage.RU))
                .contains("по часовой стрелке");
        assertThat(Mapper.getAgenda("covert").getRepresentation(null, SupportedLanguage.RU))
                .contains("председатель берёт следующую карту")
                .satisfies(
                        text -> assertThat(EnglishText.hasEnglishPhrase(text)).isFalse());
    }

    @Test
    void homebrewProductionButtonsAreRussian() {
        Game game = russianGame();
        Player player = game.addPlayer("1", "alice");
        player.setFaction(game, "sol");
        player.setColor("blue");
        player.setUnitsOwned(Set.of("ghemina_flagship_lady", "celdauri_celagrom", "thrones_aurelion"));
        player.addAbility("desperados_br");
        Tile tile = new Tile("01", "301");
        game.setTile(tile);

        List<Button> buttons = Helper.getPlaceUnitButtons(null, player, game, tile, "warfare", "place");

        assertThat(buttons)
                .extracting(Button::getLabel)
                .contains("Произвести «Леди»", "Произвести «Келагром»", "Разместить эсминец («Отчаянные»)")
                .noneMatch(EnglishText::isEnglishLabel);
        game.setLanguage("en");
        assertThat(Helper.getPlaceUnitButtons(null, player, game, tile, "warfare", "place"))
                .extracting(Button::getLabel)
                .contains("Produce The Lady", "Produce The Celagrom", "Produce Aurelion", "Place Desperado Destroyer");
    }

    @Test
    void myGamesListInARussianGameFollowsTheDiscordClient() {
        String russian = myGamesList(DiscordLocale.RUSSIAN, SupportedLanguage.RU);
        assertThat(EnglishText.hasEnglishPhrase(russian)).isFalse();
        assertThat(russian).contains("Партии игрока alice", "Сейчас ваш ход", "Примените второстепенные способности:");

        assertThat(myGamesList(DiscordLocale.ENGLISH_US, SupportedLanguage.EN))
                .contains("**__alice's Games__**\n", " - __It is your turn__", "\n> Please follow: ");
    }

    private static String myGamesList(DiscordLocale client, SupportedLanguage language) {
        Game game = russianGame();
        Player player = game.addPlayer("1", "alice");
        player.setFaction(game, "sol");
        player.setColor("blue");
        game.setActivePlayerID("1");
        game.setSCPlayed(1, true);

        ManagedGame managedGame = mock(ManagedGame.class);
        when(managedGame.getName()).thenReturn(game.getName());
        when(managedGame.getGame()).thenReturn(game);
        when(managedGame.getSeatUserId("1")).thenReturn("1");
        when(managedGame.isRealOrEliminatedPlayer("1")).thenReturn(true);
        User user = mock(User.class);
        when(user.getId()).thenReturn("1");
        when(user.getName()).thenReturn("alice");
        MessageChannelUnion channel = mock(MessageChannelUnion.class);
        when(channel.getName()).thenReturn(game.getName() + "-actions");
        when(managedGame.getLanguageTag()).thenReturn("ru");
        ButtonInteractionEvent event = mock(ButtonInteractionEvent.class);
        when(event.getChannel()).thenReturn(channel);
        when(event.getUserLocale()).thenReturn(client);
        when(event.getUser()).thenReturn(user);

        try (var games = mockStatic(GameManager.class, Mockito.CALLS_REAL_METHODS);
                var seats = mockStatic(TeamSeatService.class, Mockito.CALLS_REAL_METHODS);
                var messages = mockStatic(MessageHelper.class)) {
            games.when(GameManager::getManagedGames).thenReturn(List.of(managedGame));
            games.when(() -> GameManager.getManagedGame(game.getName())).thenReturn(managedGame);
            seats.when(() -> TeamSeatService.findSharedActiveFogSeats(anyString(), anyString()))
                    .thenReturn(List.of());
            SearchGameHelper.searchGames(user, event, false, false, false, true, false, true, false, false);
            var body = ArgumentCaptor.forClass(String.class);
            messages.verify(
                    () -> MessageHelper.sendMessageToThread(eq(channel), any(Msg.class), eq(language), body.capture()));
            return body.getValue();
        }
    }

    @Test
    void enigmaticDeviceSaysInRussianThatItIsNotARelic() {
        assertThat(Mapper.getRelic("enigmaticdevice")
                        .getRepresentationEmbed(false, false, SupportedLanguage.RU)
                        .getFooter()
                        .getText())
                .endsWith("ПРИМЕЧАНИЕ: НА САМОМ ДЕЛЕ ЭТО НЕ РЕЛИКВИЯ");
    }

    @Test
    void veldyrCommanderSummaryIsRussian() {
        Game game = Mockito.spy(russianGame());
        Player player = game.addPlayer("1", "alice");
        player.setFaction(game, "veldyr");
        player.setColor("blue");
        Player branchOfficeOwner = game.addPlayer("2", "bob");
        branchOfficeOwner.setFaction(game, "sol");
        branchOfficeOwner.setColor("red");
        branchOfficeOwner.addTech("gd");
        Mockito.doReturn(true).when(game).playerHasLeaderUnlockedOrAlliance(player, "veldyrcommander");

        try (var offices = mockStatic(ButtonHelperFactionSpecific.class);
                var messages = mockStatic(MessageHelper.class)) {
            offices.when(() -> ButtonHelperFactionSpecific.getPlayersWithBranchOffices(game, player))
                    .thenReturn(List.of(branchOfficeOwner));
            ButtonHelperCommanders.veldyrCommanderSummary(player, game);
            var body = ArgumentCaptor.forClass(String.class);
            messages.verify(() -> MessageHelper.sendMessageToChannel(any(), body.capture()));
            assertThat(body.getValue()).contains("Вера Кхаге");
            assertThat(EnglishText.hasEnglishPhrase(body.getValue())).isFalse();
        }
    }

    private static Game russianGame() {
        Game game = new Game();
        game.setName("test");
        game.setLanguage("ru");
        return game;
    }
}
