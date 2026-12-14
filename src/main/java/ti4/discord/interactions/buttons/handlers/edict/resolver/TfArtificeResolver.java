package ti4.discord.interactions.buttons.handlers.edict.resolver;

import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperTwilightsFall;
import ti4.helpers.RelicHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.RelicModel;
import ti4.service.VeiledHeartService;

public class TfArtificeResolver implements EdictResolver {

    @Getter
    public String edict = "tf-artifice";

    public void handle(ButtonInteractionEvent event, Game game, Player player) {
        int vpDifference = game.getHighestScore() - player.getTotalVictoryPoints();

        MessageChannel channel = player.getCorrectChannel();
        if (vpDifference < 1) {
            RelicHelper.drawRelicAndNotify(player, event, game);
            ButtonHelperTwilightsFall.drawParadigm(game, player, event, false, false);
            game.removeStoredValue("artificeParadigms");
            MessageHelper.sendMessageToChannel(
                    channel,
                    Texts.getBean()
                            .render(
                                    Msg.of("agenda.edict.ahead").with("player", player.getRepresentationNoPing()),
                                    Lang.of(game),
                                    game));
        } else {
            ButtonHelperTwilightsFall.drawParadigm(game, player, event, false, true);
            String relic = game.getAllRelics().getFirst();
            RelicModel mod = Mapper.getRelic(relic);
            MessageHelper.sendMessageToChannelWithEmbed(
                    channel,
                    Texts.getBean()
                            .render(
                                    Msg.of("agenda.edict.relic").with("player", player.getRepresentationNoPing()),
                                    Lang.of(game),
                                    game),
                    mod.getRepresentationEmbed());

            String msg = Texts.getBean()
                    .render(
                            Msg.of("agenda.edict.behind")
                                    .with("player", player.getRepresentation())
                                    .with("count", vpDifference),
                            Lang.of(game),
                            game);
            List<Button> buttons = new ArrayList<>();
            for (int x = 0; x <= vpDifference; x++) {
                int relics = x;
                int paradigms = vpDifference - x;

                String id = player.factionButtonChecker() + "artificeStep2_" + relics + "_" + paradigms;
                buttons.add(Buttons.green(
                        id,
                        Msg.of("agenda.edict.split.button")
                                .with("relics", relics)
                                .with("paradigms", paradigms),
                        Lang.of(game)));
            }
            MessageHelper.sendMessageToChannelWithButtons(channel, msg, buttons);
        }
    }

    @ButtonHandler("artificeStep2")
    public static void artificeStep2(ButtonInteractionEvent event, Game game, String buttonID, Player player) {
        int relics = Integer.parseInt(buttonID.split("_")[1]);
        int paradigms = Integer.parseInt(buttonID.split("_")[2]);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("agenda.edict.extraCards")
                                        .with("player", player.getRepresentationNoPing())
                                        .with("relics", relics)
                                        .with("paradigms", paradigms),
                                Lang.of(game),
                                game));
        if (relics > 0) {
            RelicHelper.drawWithAdvantage(player, game, 1 + relics);
        } else {
            RelicHelper.drawRelicAndNotify(player, event, game);
        }
        if (paradigms > 0) {
            List<Button> buttons = new ArrayList<>();
            for (int x = 0; x < paradigms; x++) {
                ButtonHelperTwilightsFall.drawParadigm(game, player, event, false, true);
            }
            for (String paradigm : game.getStoredValue("artificeParadigms").split("_")) {
                if (Mapper.getLeader(paradigm) == null) {
                    continue;
                }
                buttons.add(Buttons.green(
                        "keepArtificeParadigm_" + paradigm,
                        Msg.of("agenda.edict.keep.button")
                                .with("name", Mapper.getLeader(paradigm).getName()),
                        Lang.of(game)));
            }
            MessageHelper.sendMessageToChannel(
                    game.isVeiledHeartMode() ? player.getCardsInfoThread() : player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("agenda.edict.pick").with("player", player.getRepresentation()),
                                    Lang.of(game),
                                    game),
                    buttons);
            if (game.isVeiledHeartMode()) {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("agenda.edict.choosing")
                                                .with("player", player.getRepresentationNoPing()),
                                        Lang.of(game),
                                        game));
            }
        } else {
            game.removeStoredValue("artificeParadigms");
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("keepArtificeParadigm")
    public static void keepArtificeParadigm(ButtonInteractionEvent event, Game game, String buttonID, Player player) {
        String paradigm = buttonID.split("_")[1];
        List<String> drawn =
                new ArrayList<>(List.of(game.getStoredValue("savedParadigms").split("_")));
        for (String paradigmToLose : game.getStoredValue("artificeParadigms").split("_")) {
            if (!paradigmToLose.equalsIgnoreCase(paradigm)) {
                if (game.isVeiledHeartMode()) {
                    VeiledHeartService.doAction(
                            VeiledHeartService.VeiledCardAction.DISCARD,
                            VeiledHeartService.VeiledCardType.PARADIGM,
                            player,
                            paradigmToLose);
                }
                player.removeLeader(paradigmToLose);
                drawn.remove(paradigmToLose);
            }
        }
        game.setStoredValue("savedParadigms", String.join("_", drawn));

        MessageHelper.sendMessageToChannel(
                game.isVeiledHeartMode() ? player.getCardsInfoThread() : player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("agenda.edict.kept")
                                        .with("player", player.getRepresentation())
                                        .with(
                                                "paradigm",
                                                Mapper.getLeader(paradigm).getName()),
                                Lang.of(game),
                                game));
        if (game.isVeiledHeartMode()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("agenda.edict.discarded").with("player", player.getRepresentationNoPing()),
                                    Lang.of(game),
                                    game));
        }
        game.removeStoredValue("artificeParadigms");

        ButtonHelper.deleteMessage(event);
    }
}
