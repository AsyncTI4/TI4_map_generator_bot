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
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;
import ti4.model.TechnologyModel.TechnologyType;
import ti4.service.emoji.TechEmojis;
import ti4.service.tech.ListTechService;

@UtilityClass
class FieldTestAcd2ButtonHandler {

    static final String STORED_KEY_PREFIX = "fieldTestTech";

    @ButtonHandler("resolveFieldTest")
    public static void resolveFieldTest(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = techTypeButtons(player, game);
        buttons.add(Buttons.cancelDeleteButtons(Lang.of(game)));
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.effect.fieldType")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                buttons);
    }

    private static List<Button> techTypeButtons(Player player, Game game) {
        String idPrefix = player.factionButtonChecker() + "fieldTestType_";
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.blue(
                idPrefix + TechnologyType.PROPULSION.name(),
                Msg.of("common.propulsionTechnologies.button"),
                game,
                TechEmojis.PropulsionTech));
        buttons.add(Buttons.green(
                idPrefix + TechnologyType.BIOTIC.name(),
                Msg.of("common.bioticTechnologies.button"),
                game,
                TechEmojis.BioticTech));
        buttons.add(Buttons.gray(
                idPrefix + TechnologyType.CYBERNETIC.name(),
                Msg.of("common.cyberneticTechnologies.button"),
                game,
                TechEmojis.CyberneticTech));
        buttons.add(Buttons.red(
                idPrefix + TechnologyType.WARFARE.name(),
                Msg.of("common.warfareTechnologies.button"),
                game,
                TechEmojis.WarfareTech));
        buttons.add(Buttons.gray(
                idPrefix + TechnologyType.UNITUPGRADE.name(),
                Msg.of("common.unitUpgradeTechnologies.button"),
                game,
                TechEmojis.UnitUpgradeTech));
        return buttons;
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
                    Msg.of("ac.effect.noField")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .with("type", type.toString())
                            .build(game));
            return;
        }
        List<Button> buttons = new ArrayList<>();
        for (TechnologyModel tech : techs) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "fieldTestTech_" + tech.getAlias(),
                    tech.localizedName(Lang.of(game))));
        }
        buttons.add(Buttons.red("deleteButtons", Msg.of("ac.effect.back.button"), Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.effect.temporary")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                buttons);
    }

    @ButtonHandler("fieldTestTech_")
    public static void resolveFieldTestTech(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String techID = buttonID.replace("fieldTestTech_", "");
        TechnologyModel tech = Mapper.getTech(techID);
        ButtonHelper.deleteMessage(event);
        if (tech == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "field_test")),
                    game);
            return;
        }
        if (player.hasTech(techID)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.owned")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .with("tech", tech.localizedName(Lang.of(game)))
                            .build(game));
            return;
        }

        player.addTech(techID);
        game.setStoredValue(STORED_KEY_PREFIX + player.getFaction(), techID);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.effect.gained")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("tech", tech.localizedName(Lang.of(game)))
                        .build(game));
    }
}
