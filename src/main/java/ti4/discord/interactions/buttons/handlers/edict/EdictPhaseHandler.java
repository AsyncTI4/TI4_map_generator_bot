package ti4.discord.interactions.buttons.handlers.edict;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.AgendaModel;
import ti4.model.DeckModel;
import ti4.model.Mapper;
import ti4.service.leader.genome.homebrew.tknova.ActionGenome;

@UtilityClass
public class EdictPhaseHandler {

    public List<String> getEdictDeck(Game game) {
        DeckModel deck = Mapper.getDeck(game.getAgendaDeckID());
        if (!deck.getSource().isTwilightFallish()) return null;

        List<String> edicts = deck.getNewShuffledDeck();
        edicts.removeIf(edict -> ButtonHelper.isLawInPlay(game, edict));
        return edicts;
    }

    @ButtonHandler("edictPhase")
    public static void edictPhase(GenericInteractionCreateEvent event, Game game) {
        game.setPhaseOfGame("agenda");
        List<String> edicts = getEdictDeck(game);
        List<Button> buttons = new ArrayList<>();
        List<MessageEmbed> embeds = new ArrayList<>();
        Player tyrant = game.getTyrant();
        if (tyrant == null) {
            Button proceedToStrategyPhase =
                    Buttons.green("proceed_to_strategy", Msg.of("agenda.edict.proceed.button"), Lang.of(game));
            MessageHelper.sendMessageToChannelWithButton(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("agenda.edict.noTyrant"), Lang.of(game), game),
                    proceedToStrategyPhase);
            return;
        }
        ActionGenome.offerWhileEdictsAreDrawn(game, tyrant, edicts.subList(0, 3));
        for (int x = 0; x < 3; x++) {
            AgendaModel edict = Mapper.getAgenda(edicts.get(x));
            buttons.add(
                    Buttons.green(tyrant.factionButtonChecker() + "resolveEdict_" + edicts.get(x), edict.getName()));
            embeds.add(edict.getRepresentationEmbed(Lang.of(game)));
        }
        String msg = Texts.getBean()
                .render(Msg.of("agenda.edict.choose").with("player", tyrant.getRepresentation()), Lang.of(game), game);
        MessageHelper.sendMessageToChannelWithEmbedsAndButtons(tyrant.getCorrectChannel(), msg, embeds, buttons);
        ButtonHelper.deleteMessage(event);
    }
}
