package ti4.i18n.leak;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.thundersedge.firmament.PlotCardsService;
import ti4.discord.interactions.buttons.handlers.faction.thundersedge.firmament.PuppetsOfTheBladeService;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.NewStuffHelper;
import ti4.helpers.ObjectiveHelper;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.service.breakthrough.ValefarZService;
import ti4.service.breakthrough.VaultsOfTheHeirService;
import ti4.service.commodities.CommodityConversionService;
import ti4.service.game.SetOrderService;
import ti4.service.leader.NaaluCommanderService;
import ti4.service.unit.GalvanizeService;
import ti4.service.unit.HacanFlagshipService;
import ti4.testUtils.BaseTi4Test;

/** Messages whose text used to be put together in a variable, where the literal-send ratchet could not see it. */
class RussianVariableBuiltMessagesTest extends BaseTi4Test {

    private final ButtonInteractionEvent event = mock(ButtonInteractionEvent.class, RETURNS_DEEP_STUBS);

    @Test
    void pageButtonsFollowTheLanguage() {
        List<Button> all = new ArrayList<>();
        for (int i = 0; i < 60; i++) all.add(Buttons.gray("target" + i, "Цель " + i));

        List<Button> russian = NewStuffHelper.buttonPagination(all, null, "nav_", 25, 1, true, SupportedLanguage.RU);
        assertThat(russian).extracting(Button::getLabel).noneMatch(EnglishText::isEnglishLabel);
        assertThat(russian)
                .extracting(Button::getLabel)
                .contains("Предыдущая страница (1/3)", "Следующая страница (3/3)");

        assertThat(NewStuffHelper.paginateWithPinnedButtons(all, List.of(), "nav_", 25, 1))
                .extracting(Button::getLabel)
                .contains("Previous Page (1/3)", "Next Page (3/3)");
    }

    @Test
    void sharedMessagesAreRussian() {
        Game game = game("sharedvariables", "ru");
        Player player = player(game, "1", "hacan");
        player.setCommodities(3);
        player.setTg(0);

        List<String> texts = textsSentBy(game, () -> {
            HacanFlagshipService.startHacanFlagshipNormal(event, game, player, new Tile("18", "000"), 2);
            CommodityConversionService.convertAllComm(event, player, game);
            GalvanizeService.postToggleGalvanizeTiles(game, player);
            SetOrderService.setPlayerOrder(event, game, List.of());
            ObjectiveHelper.secondHalfOfPeakStage1(game, player, 1);
            ObjectiveHelper.secondHalfOfPeakStage2(game, player, 2);
        });

        assertThat(texts).hasSizeGreaterThanOrEqualTo(8).noneMatch(EnglishText::hasEnglishPhrase);
        assertThat(texts)
                .anyMatch(text -> text.endsWith("превращает продукцию (3) в товары (товары: 0->3)."))
                .anyMatch(text -> text.endsWith("общая цель II этапа на позиции 2:"));
    }

    @Test
    void sharedMessagesKeepTheirEnglishText() {
        Game game = game("sharedvariablesenglish", "en");
        Player player = player(game, "1", "hacan");
        player.setCommodities(1);
        player.setTg(4);

        List<String> texts = textsSentBy(game, () -> {
            CommodityConversionService.convertAllComm(event, player, game);
            ObjectiveHelper.secondHalfOfPeakStage1(game, player, 3);
        });

        assertThat(texts)
                .anyMatch(text -> text.endsWith(" converted their 1 commodity to a trade good (trade goods: 4->5)."))
                .anyMatch(text -> text.endsWith(", stage 1 public objective at location 3:"))
                .anyMatch(text -> text.endsWith(" peeked at the 3rd Stage 1 objective."));
    }

    @Test
    void factionMessagesAreRussian() {
        Game game = game("factionvariables", "ru");
        Player mahact = player(game, "1", "mahact");
        Player nekro = player(game, "2", "nekro");
        Player naalu = player(game, "3", "naalu");
        mahact.addTech("amd");
        naalu.getLeader("naalucommander").orElseThrow().setLocked(false);

        List<String> texts = textsSentBy(game, () -> {
            VaultsOfTheHeirService.postInitialButtons(event, game, mahact);
            ValefarZService.resolveValefarZ(event, game, nekro, "valefarZ_mahact");
            ButtonHelperAbilities.autoneticMemoryStep3b(event, game, mahact);
            NaaluCommanderService.secondHalfOfNaaluCommander(event, game, naalu);
        });

        assertThat(texts).hasSizeGreaterThanOrEqualTo(6).noneMatch(EnglishText::hasEnglishPhrase);
    }

    @Test
    void plotCardMessagesAreRussianAndHideThePuppetInFog() {
        Game game = game("plotvariables", "ru");
        Player obsidian = player(game, "1", "obsidian");
        Player puppet = player(game, "2", "sol");
        obsidian.setPlotCard("siphon");
        obsidian.setPlotCardFaction("siphon", "sol");

        List<String> open = textsSentBy(game, () -> PlotCardsService.resolveSiphon(game, puppet, 2));
        assertThat(open).isNotEmpty().noneMatch(EnglishText::hasEnglishPhrase);
        assertThat(open.getFirst())
                .contains(puppet.getRepresentationNoPing())
                .endsWith("вы получаете 2 товара (0->2).");

        game.setFowMode(true);
        List<String> fog = textsSentBy(game, () -> PlotCardsService.resolveSiphon(game, puppet, 1));
        assertThat(fog.getFirst())
                .doesNotContain(puppet.getRepresentationNoPing())
                .endsWith("вы получаете 1 товар (2->3).");
    }

    @Test
    void flippingToTheObsidianIsRussian() throws ReflectiveOperationException {
        Game game = game("flipvariables", "ru");
        Player player = player(game, "1", "firmament");
        game.setActivePlayerID("1");
        player.addOwnedUnitByID("firmament_mech");
        player.addOwnedUnitByID("firmament_flagship");
        player.addLeader("firmamentagent");
        // The button router calls this private handler by reflection too.
        Method flip = PuppetsOfTheBladeService.class.getDeclaredMethod(
                "convertFactionToObsidian", ButtonInteractionEvent.class, Game.class, Player.class);
        flip.setAccessible(true);

        List<String> texts = textsSentBy(game, () -> flip.invoke(null, event, game, player));

        assertThat(player.getFaction()).isEqualTo("obsidian");
        assertThat(texts).isNotEmpty().noneMatch(EnglishText::hasEnglishPhrase);
        assertThat(texts.stream().filter(text -> text.contains("обновлены следующие компоненты")))
                .singleElement()
                .satisfies(text -> assertThat(text)
                        .contains(
                                "_«Гадюка EX-23»_ → _«Гадюка Опустошённая»_", "_«Майру Вос»_ → _«Вос Опустошённый»_"));
    }

    @FunctionalInterface
    private interface Action {
        void run() throws ReflectiveOperationException;
    }

    /** Everything handed to MessageHelper as text: String arguments, and Msg arguments built in the game's language. */
    private static List<String> textsSentBy(Game game, Action action) {
        List<String> texts = new ArrayList<>();
        try (MockedStatic<MessageHelper> messages = mockStatic(MessageHelper.class, call -> {
            for (Object argument : call.getArguments()) {
                if (argument instanceof String text) texts.add(text);
                if (argument instanceof Msg msg) texts.add(msg.build(game));
            }
            return null;
        })) {
            action.run();
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
        return texts;
    }

    private static Game game(String name, String language) {
        Game game = new Game();
        game.setName(name);
        game.newGameSetup();
        game.setLanguage(language);
        return game;
    }

    private static Player player(Game game, String id, String faction) {
        Player player = game.addPlayer(id, "user" + id);
        player.setFaction(game, faction);
        player.setColor(List.of("blue", "red", "green").get(Integer.parseInt(id) - 1));
        return player;
    }
}
