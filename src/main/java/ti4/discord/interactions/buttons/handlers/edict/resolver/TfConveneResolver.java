package ti4.discord.interactions.buttons.handlers.edict.resolver;

import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.edict.EdictResolveButtonHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperTwilightsFall;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.VeiledHeartService;

public class TfConveneResolver implements EdictResolver {

    @Getter
    public String edict = "tf-convene";

    public void handle(ButtonInteractionEvent event, Game game, Player player) {
        game.setStoredValue("conveneStarter", player.getFaction());
        List<String> techs = ButtonHelperTwilightsFall.getDeckForSplicing(
                game, "ability", game.getRealPlayers().size());
        List<MessageEmbed> embeds = new ArrayList<>();
        List<Button> buttons = new ArrayList<>();

        for (String tech : techs) {
            buttons.add(Buttons.green(
                    "conveneStep1_" + tech,
                    Msg.of("agenda.edict.assign.button")
                            .with("ability", Mapper.getTech(tech).getName()),
                    Lang.of(game)));
            embeds.add(Mapper.getTech(tech).getRepresentationEmbed(false, false, Lang.of(game)));
        }
        MessageHelper.sendMessageToChannelWithEmbeds(
                player.getCorrectChannel(),
                Texts.getBean().render(Msg.of("agenda.edict.revealed"), Lang.of(game), game),
                embeds);

        Player speaker = game.getSpeaker();
        String addl = Texts.getBean()
                .render(Msg.of("agenda.edict.assign").with("player", player.getRepresentation()), Lang.of(game), game);
        MessageHelper.sendMessageToChannelWithButtons(speaker.getCorrectChannel(), playerPing(speaker, addl), buttons);
    }

    @ButtonHandler("conveneStep1_")
    public static void conveneStep1_(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String cardID = buttonID.split("_")[1];
        if (player == game.getSpeaker()
                && !game.getStoredValue("conveneStarter").isEmpty()) {
            Player tyrant = EdictResolveButtonHandler.getEdictResolver(game);
            game.removeStoredValue("conveneStarter");
            game.setStoredValue("convenePlayers", game.getStoredValue("convenePlayers") + tyrant.getFaction());
            String msg = Texts.getBean()
                    .render(
                            Msg.of("agenda.edict.obtained")
                                    .with("player", tyrant.getRepresentation())
                                    .with("ability", Mapper.getTech(cardID).getName()),
                            Lang.of(game),
                            game);
            if (game.isVeiledHeartMode()) {
                msg += " " + Texts.getBean().render(Msg.of("agenda.edict.veiled"), Lang.of(game), game);
                VeiledHeartService.doSilentAction(
                        VeiledHeartService.VeiledCardAction.DRAW,
                        VeiledHeartService.VeiledCardType.ABILITY,
                        tyrant,
                        cardID);
            } else {
                tyrant.addTech(cardID);
            }
            MessageHelper.sendMessageToChannelWithEmbed(
                    game.getActionsChannel(),
                    msg,
                    Mapper.getTech(cardID).getRepresentationEmbed(false, false, Lang.of(game)));
        } else {
            List<Button> buttons = new ArrayList<>();
            for (Player p2 : game.getRealPlayers()) {
                if (p2 == player || game.getStoredValue("convenePlayers").contains(p2.getFaction())) {
                    continue;
                }
                buttons.add(Buttons.green(
                        "conveneStep2_" + cardID + "_" + p2.getFaction(),
                        p2.getFactionNameOrColor(),
                        p2.fogSafeEmoji()));
            }
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("agenda.edict.recipient")
                                            .with("player", player.getRepresentation())
                                            .with(
                                                    "ability",
                                                    Mapper.getTech(cardID).getName()),
                                    Lang.of(game),
                                    game),
                    buttons);
        }

        Player tyrant = EdictResolveButtonHandler.getEdictResolver(game);
        String msg = game.isFowMode()
                ? Texts.getBean()
                        .render(
                                Msg.of("agenda.edict.below").with("player", tyrant.getRepresentationUnfogged()),
                                Lang.of(game),
                                game)
                : Texts.getBean()
                        .render(
                                Msg.of("agenda.edict.above").with("player", tyrant.getRepresentationUnfogged()),
                                Lang.of(game),
                                game);
        if (game.isFowMode()) {
            if (player.isSpeaker()) {
                List<Button> buttons = event.getMessage().getComponentTree().findAll(Button.class).stream()
                        .filter(b -> !b.getCustomId().contains(buttonID))
                        .toList();
                MessageHelper.sendMessageToChannelWithButtons(tyrant.getCorrectChannel(), msg, buttons);
                ButtonHelper.deleteMessage(event);
            } else {
                ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
            }
        } else {
            if (player.isSpeaker()) {
                MessageHelper.replyToMessage(event, msg);
            }
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        }
    }

    @ButtonHandler("conveneStep2_")
    public static void conveneStep2(ButtonInteractionEvent event, Game game, String buttonID, Player player) {
        String cardID = buttonID.split("_")[1];
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[2]);
        game.setStoredValue("convenePlayers", game.getStoredValue("convenePlayers") + p2.getFaction());

        String msg = Texts.getBean()
                .render(
                        Msg.of("agenda.edict.obtained")
                                .with("player", p2.getRepresentation())
                                .with("ability", Mapper.getTech(cardID).getName()),
                        Lang.of(game),
                        game);
        if (game.isVeiledHeartMode()) {
            msg += " " + Texts.getBean().render(Msg.of("agenda.edict.veiled"), Lang.of(game), game);
            VeiledHeartService.doSilentAction(
                    VeiledHeartService.VeiledCardAction.DRAW, VeiledHeartService.VeiledCardType.ABILITY, p2, cardID);
        } else {
            p2.addTech(cardID);
        }

        MessageHelper.sendMessageToChannelWithEmbed(
                game.getActionsChannel(),
                msg,
                Mapper.getTech(cardID).getRepresentationEmbed(false, false, Lang.of(game)));
        ButtonHelper.deleteMessage(event);
    }
}
