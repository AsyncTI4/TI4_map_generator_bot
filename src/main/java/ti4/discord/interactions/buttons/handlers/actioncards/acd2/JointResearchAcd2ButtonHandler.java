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
import ti4.helpers.FoWHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;
import ti4.service.tech.PlayerTechService;

@UtilityClass
class JointResearchAcd2ButtonHandler {

    @ButtonHandler("resolveJointResearch")
    public static void resolveJointResearch(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (String techID : player.getTechs()) {
            TechnologyModel tech = Mapper.getTech(techID);
            if (tech == null || tech.isFactionTech()) {
                continue;
            }
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "jointResearchTech_" + techID, tech.localizedName(Lang.of(game))));
        }
        ButtonHelper.deleteMessage(event);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.jointResearchAcd2.noTechnology")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(game));
            return;
        }
        buttons.add(Buttons.doneRedDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.jointResearchAcd2.chooseTechnology")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                buttons);
    }

    @ButtonHandler("jointResearchTech_")
    public static void resolveJointResearchTech(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String techID = buttonID.replace("jointResearchTech_", "");
        TechnologyModel tech = Mapper.getTech(techID);
        ButtonHelper.deleteMessage(event);
        if (tech == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "joint_research")),
                    game);
            return;
        }

        List<Button> buttons = new ArrayList<>();
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player || p2.getTechs().contains(techID)) {
                continue;
            }
            String id = player.factionButtonChecker() + "jointResearchGive_" + p2.getFaction() + "_" + techID;
            buttons.add(FoWHelper.fogSafeTargetButton(id, "gray", p2));
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.jointResearchAcd2.noRecipient")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .with("tech", Arg.model(ModelType.TECHNOLOGY, techID))
                            .build(game));
            return;
        }
        buttons.add(Buttons.doneRedDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.jointResearchAcd2.chooseRecipient")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("tech", Arg.model(ModelType.TECHNOLOGY, techID))
                        .build(game),
                buttons);
    }

    @ButtonHandler("jointResearchGive_")
    public static void resolveJointResearchGive(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.replace("jointResearchGive_", "").split("_", 2);
        ButtonHelper.deleteMessage(event);
        if (parts.length < 2) {
            return;
        }
        Player target = game.getPlayerFromColorOrFaction(parts[0]);
        String techID = parts[1];
        TechnologyModel tech = Mapper.getTech(techID);
        if (target == null || tech == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "joint_research")),
                    game);
            return;
        }
        if (target.getTechs().contains(techID)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.jointResearchAcd2.alreadyOwned")
                            .withPlayer(target, PlayerForm.REPRESENTATION_NO_PING)
                            .with("tech", Arg.model(ModelType.TECHNOLOGY, techID))
                            .build(game));
            return;
        }

        PlayerTechService.addTech(event, game, target, techID);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.jointResearchAcd2.gave")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("tech", Arg.model(ModelType.TECHNOLOGY, techID))
                        .with("target", Arg.player(target, PlayerForm.REPRESENTATION_NO_PING))
                        .build(game));
    }
}
