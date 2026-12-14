package ti4.service.franken;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.container.Container;
import net.dv8tion.jda.api.components.container.ContainerChildComponent;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import net.dv8tion.jda.api.entities.Message;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.utility.ContainerHelper;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.StringHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.componentsV2.ComponentPanel;
import ti4.message.componentsV2.MessageV2Builder;

@UtilityClass
public class FrankenFactionDisplay {
    public static final String PAGE_BUTTON_PREFIX = "frankenFactionPage_";
    private static final int DRAFT_CONTROLS_COMPONENT_COUNT = 5;

    public static Container draftPage(Player player, int requestedPage) {
        return draftPage(
                player.getGame(),
                player.getRepresentationContainer(),
                requestedPage,
                !"y".equals(player.getStoredValue("frankenBuilt")));
    }

    static Container draftPage(Game game, Container summary, int requestedPage, boolean canFinish) {
        List<Container> pages = paginate(summary, DRAFT_CONTROLS_COMPONENT_COUNT);
        int page = Math.clamp(requestedPage, 0, pages.size() - 1);
        List<Button> buttons = new ArrayList<>(
                List.of(Buttons.green("factionEmbedRefresh", Msg.of("setup.bag.refresh.button"), Lang.of(game))));
        buttons.addAll(ComponentPanel.pageButtons(
                index -> PAGE_BUTTON_PREFIX + index,
                page,
                pages.size(),
                Texts.getBean().render(Msg.of("setup.bag.back"), Lang.of(game), game),
                Texts.getBean().render(Msg.of("setup.bag.next"), Lang.of(game), game)));
        if (canFinish) {
            buttons.add(Buttons.red("finishedBuilding", Msg.of("setup.bag.done.button"), Lang.of(game)));
        }
        return ContainerHelper.appendComponents(pages.get(page), ActionRow.of(buttons));
    }

    public static List<Container> summaryPages(Player player) {
        return paginate(player.getRepresentationContainer(), 0);
    }

    static List<Container> paginate(Container summary, int reservedComponents) {
        List<? extends ContainerChildComponent> children = summary.getComponents();
        ContainerChildComponent title = children.getFirst();
        int characterBudget = Message.MAX_CONTENT_LENGTH_COMPONENT_V2 - MessageV2Builder.CountCharacters(title);
        int componentBudget = Message.MAX_COMPONENT_COUNT_IN_COMPONENT_TREE
                - MessageV2Builder.CountComponents(title)
                - reservedComponents
                - 1;

        List<Container> pages = new ArrayList<>();
        List<ContainerChildComponent> page = new ArrayList<>(List.of(title));
        int characters = 0;
        int components = 0;
        for (ContainerChildComponent child : children.subList(1, children.size())) {
            for (ContainerChildComponent part : splitOversizedText(child, characterBudget)) {
                int partCharacters = MessageV2Builder.CountCharacters(part);
                int partComponents = MessageV2Builder.CountComponents(part);
                if (characters + partCharacters > characterBudget || components + partComponents > componentBudget) {
                    pages.add(summary.withComponents(page));
                    page = new ArrayList<>(List.of(title));
                    characters = 0;
                    components = 0;
                }
                page.add(part);
                characters += partCharacters;
                components += partComponents;
            }
        }
        pages.add(summary.withComponents(page));
        return pages;
    }

    private static List<ContainerChildComponent> splitOversizedText(
            ContainerChildComponent child, int characterBudget) {
        if (child instanceof TextDisplay display && display.getContent().length() > characterBudget) {
            return StringHelper.chunkMessage(display.getContent(), characterBudget).stream()
                    .filter(StringUtils::isNotBlank)
                    .<ContainerChildComponent>map(TextDisplay::of)
                    .toList();
        }
        return List.of(child);
    }
}
