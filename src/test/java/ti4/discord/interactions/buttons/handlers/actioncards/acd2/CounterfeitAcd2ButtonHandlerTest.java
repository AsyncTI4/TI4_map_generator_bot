package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper.ACStatus;
import ti4.helpers.ButtonHelper;
import ti4.helpers.RelicHelper;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.info.SecretObjectiveInfoService;
import ti4.testUtils.BaseTi4Test;

class CounterfeitAcd2ButtonHandlerTest extends BaseTi4Test {
    private Game game;
    private Player drawer;
    private Player other;
    private TextChannel mainChannel;
    private ButtonInteractionEvent event;

    @BeforeEach
    void setUp() {
        game = spy(new Game());
        game.setName("counterfeit-test");
        game.setAcDeckID("action_deck_2_pok");
        game.setActionCards(new ArrayList<>(List.of("counterfeit")));
        game.setRelics(List.of("obsidian"));
        game.setSecretObjectives(new ArrayList<>(
                Mapper.getDeck("secret_objectives_pok").getNewDeck().subList(0, 2)));
        drawer = game.addPlayer("101", "Drawer");
        drawer.setFaction("sol");
        drawer.setColor("blue");
        other = game.addPlayer("102", "Other");
        other.setFaction("hacan");
        other.setColor("yellow");
        mainChannel = mock(TextChannel.class);
        doReturn("game ping").when(game).getPing();
        doReturn(mainChannel).when(game).getMainGameChannel();
        event = mock(ButtonInteractionEvent.class);
    }

    @Test
    void obsidianWaitsForTheDrawerAndResolvesOnlyOnce() {
        try (var messages = mockStatic(MessageHelper.class);
                var buttons = mockStatic(ButtonHelper.class);
                var secrets = mockStatic(SecretObjectiveInfoService.class)) {
            RelicHelper.drawRelicAndNotify(drawer, event, game);

            assertThat(drawer.getRelics()).containsExactly("obsidian");
            assertThat(drawer.getSecrets()).isEmpty();
            messages.verify(() -> MessageHelper.sendMessageToChannel(
                    eq(mainChannel), argThat(msg -> "explore.relic.counterfeit.window".equals(msg.key())), eq(game)));
            String resume = offeredButton(messages, drawer, "explore.relic.counterfeit.resume", "resolveDrawnRelic_");

            CounterfeitAcd2ButtonHandler.resumeDraw(other, game, event, resume);
            assertThat(drawer.getSecrets()).isEmpty();

            CounterfeitAcd2ButtonHandler.resumeDraw(drawer, game, event, resume);
            CounterfeitAcd2ButtonHandler.resumeDraw(drawer, game, event, resume);
            assertThat(drawer.getSecrets()).hasSize(1);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"different deck", "absent", "discarded", "explore.relic.counterfeit.purged"})
    void relicResolvesImmediatelyWhenCounterfeitIsUnavailable(String condition) {
        switch (condition) {
            case "different deck" -> game.setAcDeckID("action_cards_pok");
            case "absent" -> game.getActionCards().clear();
            case "discarded", "explore.relic.counterfeit.purged" -> {
                game.getActionCards().clear();
                game.getDiscardActionCards().put("counterfeit", 1);
                if ("explore.relic.counterfeit.purged".equals(condition))
                    game.getDiscardACStatus().put("counterfeit", ACStatus.purged);
            }
            default -> throw new IllegalArgumentException(condition);
        }

        try (var messages = mockStatic(MessageHelper.class);
                var secrets = mockStatic(SecretObjectiveInfoService.class)) {
            RelicHelper.drawRelicAndNotify(drawer, event, game);

            assertThat(drawer.getSecrets()).hasSize(1);
            messages.verify(
                    () -> MessageHelper.sendMessageToChannel(eq(mainChannel), any(Msg.class), eq(game)), never());
        }
    }

    @Test
    void purgeTargetsThePendingDrawAndSkipsItsEffect() {
        game.getActionCards().clear();
        other.setActionCard("counterfeit", 1);
        try (var messages = mockStatic(MessageHelper.class);
                var buttons = mockStatic(ButtonHelper.class)) {
            RelicHelper.drawRelicAndNotify(drawer, event, game);
            String resume = offeredButton(messages, drawer, "explore.relic.counterfeit.resume", "resolveDrawnRelic_");
            drawer.addRelic("shard");
            game.discardActionCard(other.getUserID(), 1, true);

            CounterfeitAcd2ButtonHandler.resolveCounterfeit(other, game, event);
            String target =
                    offeredButton(messages, other, "explore.relic.counterfeit.chooseDraw", "counterfeitTarget_");
            CounterfeitAcd2ButtonHandler.resolveCounterfeitTarget(other, game, event, target);
            String purge = offeredButton(messages, drawer, "explore.relic.counterfeit.choice", "counterfeitPurge_");
            CounterfeitAcd2ButtonHandler.counterfeitPurge(drawer, game, event, purge);
            CounterfeitAcd2ButtonHandler.resumeDraw(drawer, game, event, resume);

            assertThat(drawer.getRelics()).containsExactly("shard");
            assertThat(drawer.getSecrets()).isEmpty();
            offeredButton(messages, drawer, "explore.relic.counterfeit.purged", "drawRelic");
        }
    }

    @Test
    void keepingTheRelicSpendsOneFleetTokenAndResolvesTheEffect() {
        try (var messages = mockStatic(MessageHelper.class);
                var buttons = mockStatic(ButtonHelper.class);
                var secrets = mockStatic(SecretObjectiveInfoService.class)) {
            drawer.setFleetCC(2);
            RelicHelper.drawRelicAndNotify(drawer, event, game);
            String resume = offeredButton(messages, drawer, "explore.relic.counterfeit.resume", "resolveDrawnRelic_");
            CounterfeitAcd2ButtonHandler.resolveCounterfeit(other, game, event);
            String target =
                    offeredButton(messages, other, "explore.relic.counterfeit.chooseDraw", "counterfeitTarget_");
            CounterfeitAcd2ButtonHandler.resolveCounterfeitTarget(other, game, event, target);

            CounterfeitAcd2ButtonHandler.resumeDraw(drawer, game, event, resume);
            assertThat(drawer.getSecrets()).isEmpty();

            String keep = offeredButton(messages, drawer, "explore.relic.counterfeit.choice", "counterfeitKeep_");
            CounterfeitAcd2ButtonHandler.counterfeitKeep(drawer, game, event, keep);
            CounterfeitAcd2ButtonHandler.counterfeitKeep(drawer, game, event, keep);
            assertThat(drawer.getFleetCC()).isEqualTo(1);
            assertThat(drawer.getSecrets()).hasSize(1);
        }
    }

    private static String offeredButton(
            MockedStatic<MessageHelper> messages, Player recipient, String messageKey, String idPrefix) {
        ArgumentCaptor<List<Button>> buttons = ArgumentCaptor.captor();
        messages.verify(() -> MessageHelper.sendMessageToCorrectChannelWithButtons(
                eq(recipient), argThat(msg -> msg.key().equals(messageKey)), buttons.capture()));
        String qualifiedPrefix = recipient.factionButtonChecker() + idPrefix;
        return buttons.getValue().stream()
                .map(Button::getCustomId)
                .filter(id -> id.startsWith(qualifiedPrefix))
                .findFirst()
                .orElseThrow()
                .substring(recipient.factionButtonChecker().length());
    }
}
