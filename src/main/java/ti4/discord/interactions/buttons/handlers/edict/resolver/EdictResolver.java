package ti4.discord.interactions.buttons.handlers.edict.resolver;

import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.model.AgendaModel;
import ti4.model.Mapper;

public interface EdictResolver {

    String getEdict();

    void handle(ButtonInteractionEvent event, Game game, Player player);

    default String gamePing(Game game) {
        return gamePing(game, null);
    }

    default String gamePing(Game game, String addlMsg) {
        String msg = prompt(game, game.getPing());
        if (addlMsg != null && !addlMsg.isBlank()) return msg + "\n" + addlMsg.trim();
        return msg;
    }

    default String playerPing(Player player) {
        return playerPing(player, null);
    }

    default String playerPing(Player player, String addlMsg) {
        String msg = prompt(player.getGame(), player.getRepresentationUnfogged());
        if (addlMsg != null && !addlMsg.isBlank()) return msg + "\n" + addlMsg.trim();
        return msg;
    }

    private String prompt(Game game, String actor) {
        return Texts.getBean()
                .render(
                        Msg.of("agenda.edict.prompt")
                                .with("actor", actor)
                                .with("edict", edictModel().getName()),
                        Lang.of(game),
                        game);
    }

    default AgendaModel edictModel() {
        return Mapper.getAgenda(getEdict());
    }
}
