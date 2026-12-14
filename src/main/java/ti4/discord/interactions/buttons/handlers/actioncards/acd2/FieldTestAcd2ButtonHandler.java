package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;
import ti4.model.TechnologyModel.TechnologyType;
import ti4.service.tech.ListTechService;

@UtilityClass
class FieldTestAcd2ButtonHandler {

    static final String STORED_KEY_PREFIX = "fieldTestTech";

    private static final TechnologyType[] TYPES = {
        TechnologyType.BIOTIC,
        TechnologyType.CYBERNETIC,
        TechnologyType.PROPULSION,
        TechnologyType.WARFARE,
        TechnologyType.UNITUPGRADE
    };

    @ButtonHandler("resolveFieldTest")
    public static void resolveFieldTest(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (TechnologyType type : TYPES) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "fieldTestType_" + type.name(),
                    Msg.of("ac.effect.type.button").with("type", type),
                    Lang.of(game)));
        }
        buttons.add(Buttons.cancelDeleteButtons(Lang.of(game)));
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("ac.effect.fieldType").with("player", player.getRepresentationUnfogged()),
                                Lang.of(game),
                                game),
                buttons);
    }

    @ButtonHandler("fieldTestType_")
    public static void resolveFieldTestType(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        TechnologyType type;
        try {
            type = TechnologyType.valueOf(buttonID.replace("fieldTestType_", ""));
        } catch (IllegalArgumentException e) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        List<TechnologyModel> techs = ListTechService.getAllTechOfAType(game, type.toString(), player, false, false);
        ButtonHelper.deleteMessage(event);
        if (techs.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("ac.effect.noField")
                                            .with("player", player.getRepresentationUnfogged())
                                            .with("type", type),
                                    Lang.of(game),
                                    game));
            return;
        }
        List<Button> buttons = new ArrayList<>();
        for (TechnologyModel tech : techs) {
            buttons.add(
                    Buttons.green(player.factionButtonChecker() + "fieldTestTech_" + tech.getAlias(), tech.getName()));
        }
        buttons.add(Buttons.red("deleteButtons", Msg.of("ac.effect.back.button"), Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("ac.effect.temporary").with("player", player.getRepresentationUnfogged()),
                                Lang.of(game),
                                game),
                buttons);
    }

    @ButtonHandler("fieldTestTech_")
    public static void resolveFieldTestTech(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String techID = buttonID.replace("fieldTestTech_", "");
        TechnologyModel tech = Mapper.getTech(techID);
        ButtonHelper.deleteMessage(event);
        if (tech == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), Msg.of("ac.effect.failed").with("card", "_Field Test_"), game);
            return;
        }
        if (player.hasTech(techID)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("ac.effect.owned")
                                            .with("player", player.getRepresentationUnfogged())
                                            .with("tech", tech.getName()),
                                    Lang.of(game),
                                    game));
            return;
        }

        player.addTech(techID);
        game.setStoredValue(STORED_KEY_PREFIX + player.getFaction(), techID);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("ac.effect.gained")
                                        .with("player", player.getRepresentationNoPing())
                                        .with("tech", tech.getName()),
                                Lang.of(game),
                                game));
    }
}
