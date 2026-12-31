package ti4.i18n.leak;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.aeterna.AeternaAbilityHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.BeansMonumentHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsDSButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsPoKButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ComponentActionHelper;
import ti4.helpers.Storage;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;
import ti4.service.game.GameUndoNameService;
import ti4.service.planet.AddPlanetService;
import ti4.testUtils.BaseTi4Test;

/** Messages named in the "English text in Russian games" reports, checked with the detector that reported them. */
class RussianReportedMessagesTest extends BaseTi4Test {

    @Test
    void componentActionMenuHasNoEnglishLabelsForAnyOfficialComponent() {
        Game game = russianGame("componentmenu");
        Player player = game.addPlayer("1", "alice");
        player.setFaction(game, "sol");
        player.setColor("blue");
        // Every official component at once, so that each branch of the menu draws its button.
        Mapper.getTechs().values().stream()
                .filter(tech -> tech.getSource().isOfficial())
                .forEach(tech -> player.addTech(tech.getAlias()));
        Mapper.getLeaders().values().stream()
                .filter(leader -> leader.getSource().isOfficial())
                .forEach(leader -> {
                    player.addLeader(leader.getAlias());
                    player.getLeader(leader.getAlias()).ifPresent(owned -> owned.setLocked(false));
                });
        Mapper.getRelics().values().stream()
                .filter(relic -> relic.getSource().isOfficial() || relic.getSource() == ComponentSource.thirtyk)
                .forEach(relic -> player.addRelic(relic.getAlias()));
        Mapper.getActionCards().values().stream()
                .filter(card -> card.getSource().isOfficial())
                .forEach(card -> player.setActionCard(card.getAlias()));
        List.of("star_forge", "orbital_drop", "stall_tactics", "fabrication", "contraband_auction", "mantle_cracking")
                .forEach(player::addAbility);

        List<Button> buttons =
                ComponentActionHelper.getAllPossibleCompButtons(game, player, mock(ButtonInteractionEvent.class));

        assertThat(buttons).hasSizeGreaterThan(40);
        assertNoEnglish(buttons);
        assertThat(EnglishText.hasEnglishPhrase(
                        Msg.of("status.phaseControl.action").build(game)))
                .isFalse();
    }

    @Test
    void homebrewComponentButtonsKeepTheirNameInsideARussianLabel() {
        Game game = russianGame("homebrewbuttons");
        Player player = game.addPlayer("1", "alice");
        List<Button> buttons = List.of(
                MonumentsButtonHandler.getYinMonumentButton(player),
                BeansMonumentHandler.getTaMonumentButton(player),
                BeansMonumentHandler.getCrystellumMonumentButton(player),
                MonumentsPoKButtonHandler.getPhoenixCauldronButton(player),
                MonumentsPoKButtonHandler.getScepterButton(player),
                MonumentsDSButtonHandler.getMirrorforgeButton(player),
                AeternaAbilityHandler.getHalfMoonButton(player));

        assertNoEnglish(buttons);
        assertThat(buttons.getFirst().getLabel()).isEqualTo("Применить «The Blessed Sanctum»");
        game.setLanguage("en");
        assertThat(MonumentsButtonHandler.getYinMonumentButton(player).getLabel())
                .isEqualTo("Use The Blessed Sanctum");
    }

    @Test
    void undoLogLinesAreRussian() throws IOException {
        Game game = russianGame("undolanguage");
        Path directory = Storage.getGameUndoDirectory(game.getName());
        Files.createDirectories(directory);
        Path save = directory.resolve("undolanguage_1.txt");
        try {
            Files.writeString(
                    save,
                    "latest_command alice pressed button: Завершить ход (FFCC_sol_turn_end_now)\nlast_modified_date "
                            + System.currentTimeMillis() + "\n");
            assertThat(undoLine(game))
                    .startsWith("`undolanguage_1.txt` (00h:00m:")
                    .endsWith(" назад):  alice: кнопка «Завершить ход» (`FFCC_sol_turn_end_now`)")
                    .satisfies(line ->
                            assertThat(EnglishText.hasEnglishPhrase(line)).isFalse());
            game.setLanguage("en");
            assertThat(undoLine(game))
                    .startsWith("undolanguage_1.txt (00h:00m:")
                    .endsWith(" ago):  alice pressed button: Завершить ход (FFCC_sol_turn_end_now)");
        } finally {
            Files.deleteIfExists(save);
            Files.deleteIfExists(directory);
        }
    }

    @Test
    void joinNoticeIsRussianAndEnglishIsUnchanged() {
        Msg joined = Msg.of("common.support.joined").with("player", "<@1>");
        assertThat(joined.build(SupportedLanguage.EN)).isEqualTo("<@1> has joined the server!");
        assertThat(joined.build(SupportedLanguage.RU)).isEqualTo("<@1> теперь на сервере!");
    }

    @Test
    void vaylerianPlanetGainPromptsAreRussian() {
        Game game = russianGame("vayleriangain");
        Player player = vaylerianAboutToGainAPlanet(game);

        List<Prompt> prompts = promptsWhenGaining(player, "lodor", game);

        assertThat(prompts)
                .noneMatch(prompt -> EnglishText.hasEnglishPhrase(prompt.text()))
                .anyMatch(prompt -> prompt.text().contains("можете использовать агента «Ивин Кордуул»"))
                .anyMatch(prompt -> prompt.text().contains("способность **«Разграбление»**"));
        List<Button> buttons =
                prompts.stream().flatMap(prompt -> prompt.buttons().stream()).toList();
        assertNoEnglish(buttons);
        assertThat(buttons)
                .extracting(Button::getLabel)
                .contains("Использовать «Ивин Кордуул»", "Применить «Разграбление»");
    }

    @Test
    void vaylerianPlanetGainPromptsStayEnglishInEnglishGames() {
        Game game = new Game();
        game.setName("vayleriangainenglish");
        Player player = vaylerianAboutToGainAPlanet(game);

        List<Prompt> prompts = promptsWhenGaining(player, "lodor", game);

        assertThat(prompts)
                .anyMatch(prompt -> prompt.text()
                        .endsWith(", you may use Yvin Korduul, the Vaylerian agent to draw 1 action card."))
                .anyMatch(prompt -> prompt.text().contains("already used **Scour** this tactical action"));
        assertThat(prompts.stream().flatMap(prompt -> prompt.buttons().stream()))
                .extracting(Button::getLabel)
                .contains("Use Vaylerian Agent", "Use Scour");
    }

    @Test
    void everyoneJoinedNoticeIsRussian() {
        Msg joined = Msg.of("common.gameLaunchThread.allUsersJoinedServer").with("ping", "<@&1>");
        assertThat(EnglishText.hasEnglishPhrase(joined.build(SupportedLanguage.RU)))
                .isFalse();
        assertThat(joined.build(SupportedLanguage.EN))
                .isEqualTo("<@&1>, all users have now joined the server! Let the games begin!");
    }

    private record Prompt(String text, List<Button> buttons) {}

    private static Player vaylerianAboutToGainAPlanet(Game game) {
        Player player = game.addPlayer("1", "alice");
        player.setFaction(game, "vaylerian");
        player.setColor("blue");
        game.setTile(new Tile("26", "101"));
        game.setPhaseOfGame("action");
        game.setActivePlayerID("1");
        return player;
    }

    private static List<Prompt> promptsWhenGaining(Player player, String planet, Game game) {
        List<Prompt> prompts = new ArrayList<>();
        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class)) {
            messages.when(() -> MessageHelper.sendMessageToChannelWithButtons(any(), any(), anyList()))
                    .thenAnswer(call -> prompts.add(new Prompt(call.getArgument(1), call.getArgument(2))));
            AddPlanetService.addPlanet(player, planet, game);
        }
        return prompts;
    }

    private static String undoLine(Game game) {
        return GameUndoNameService.getUndoNamesToCommandText(game, 1).get("undolanguage_1.txt");
    }

    private static Game russianGame(String name) {
        Game game = new Game();
        game.setName(name);
        game.setLanguage("ru");
        return game;
    }

    private static void assertNoEnglish(List<Button> buttons) {
        assertThat(buttons).extracting(Button::getLabel).noneMatch(EnglishText::isEnglishLabel);
    }
}
