package ti4.service.franken;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.container.Container;
import net.dv8tion.jda.api.components.section.Section;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import net.dv8tion.jda.api.components.thumbnail.Thumbnail;
import net.dv8tion.jda.api.utils.messages.MessageCreateBuilder;
import net.dv8tion.jda.api.utils.messages.MessageEditBuilder;
import org.junit.jupiter.api.Test;
import ti4.game.Game;

class FrankenFactionDisplayTest {
    private final Game game = new Game();

    @Test
    void russianControlsKeepTheSameButtonIds() {
        game.setName("franken-test");
        game.setLanguage("ru");
        Container summary = Container.of(TITLE, TextDisplay.of("a".repeat(2300)), TextDisplay.of("b".repeat(2334)));
        Container page = FrankenFactionDisplay.draftPage(game, summary, 0, true);
        assertEquals(List.of("factionEmbedRefresh", "frankenFactionPage_1", "finishedBuilding"), buttonIds(page));
        ActionRow controls = (ActionRow) page.getComponents().getLast();
        assertEquals(
                List.of("Обновить информацию о фракции", "Далее", "Завершить создание фракции"),
                controls.getButtons().stream().map(Button::getLabel).toList());
        assertDoesNotThrow(() -> buildEdit(page));
    }

    private static final Section TITLE =
            Section.of(Thumbnail.fromUrl("https://example.com/avatar.png"), TextDisplay.of("Franken faction"));

    @Test
    void oversizedDraftDisplayCanBeEditedAndNavigated() {
        TextDisplay abilities = TextDisplay.of("a".repeat(2300));
        TextDisplay units = TextDisplay.of("b".repeat(2334));
        Container summary = Container.of(TITLE, abilities, units);
        assertThrows(IllegalStateException.class, () -> buildEdit(summary));

        Container first = FrankenFactionDisplay.draftPage(game, summary, 0, true);
        Container second = FrankenFactionDisplay.draftPage(game, summary, 1, true);
        assertDoesNotThrow(() -> buildEdit(first));
        assertDoesNotThrow(() -> buildEdit(second));
        assertEquals(List.of(TITLE, abilities), first.getComponents().subList(0, 2));
        assertEquals(List.of(TITLE, units), second.getComponents().subList(0, 2));
        assertEquals(List.of("factionEmbedRefresh", "frankenFactionPage_1", "finishedBuilding"), buttonIds(first));
        assertEquals(List.of("factionEmbedRefresh", "frankenFactionPage_0", "finishedBuilding"), buttonIds(second));
    }

    @Test
    void oversizedCategoryKeepsItsEntriesInTheFinishedSummary() {
        String units = "__Units__\n" + "> Example unit\n".repeat(350) + "> Final unit";
        Container summary = Container.of(TITLE, TextDisplay.of(units));
        List<Container> pages = FrankenFactionDisplay.paginate(summary, 0);
        assertEquals(2, pages.size());
        for (Container page : pages) {
            assertDoesNotThrow(() -> new MessageCreateBuilder()
                    .useComponentsV2()
                    .setComponents(List.of(page))
                    .build());
        }
        List<String> categoryText = pages.stream()
                .map(page -> ((TextDisplay) page.getComponents().getLast()).getContent())
                .toList();
        assertEquals(units, String.join("\n", categoryText));
    }

    @Test
    void stalePageFallsBackToTheRemainingPage() {
        Container summary = Container.of(TITLE, TextDisplay.of("__Units__\n> Example unit"));
        Container page = FrankenFactionDisplay.draftPage(game, summary, 4, false);
        assertDoesNotThrow(() -> buildEdit(page));
        assertEquals(List.of("factionEmbedRefresh"), buttonIds(page));
    }

    private static void buildEdit(Container container) {
        new MessageEditBuilder()
                .useComponentsV2()
                .setComponents(List.of(container))
                .build();
    }

    private static List<String> buttonIds(Container container) {
        ActionRow controls = (ActionRow) container.getComponents().getLast();
        return controls.getButtons().stream().map(Button::getCustomId).toList();
    }
}
