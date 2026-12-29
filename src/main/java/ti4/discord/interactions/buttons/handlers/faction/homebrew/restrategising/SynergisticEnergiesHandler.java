package ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising;

import java.util.Comparator;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.NewStuffHelper;
import ti4.i18n.Lang;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;
import ti4.service.emoji.FactionEmojis;

@UtilityClass
public class SynergisticEnergiesHandler {
    private static final String READY = "synergisticEnergiesReady_";
    private static final String MESSAGE = "Choose another exhausted technology to ready with _Synergistic Energies_. "
            + "You must also exhaust a relic fragment; exhausted fragments are not tracked.";

    public static Button cardsInfoButton(Player player) {
        return Buttons.gray(
                player.factionButtonChecker() + "exhaustTech_resnray", "Use Synergistic Energies", FactionEmojis.Naaz);
    }

    private static List<Button> readyButtons(Player player) {
        return player.getExhaustedTechs().stream()
                .filter(id -> !"resnray".equals(id) && player.hasTech(id))
                .map(Mapper::getTech)
                .filter(tech -> tech != null)
                .sorted(Comparator.comparing(TechnologyModel::getName))
                .map(tech -> Buttons.green(
                        player.factionButtonChecker() + READY + tech.getAlias(),
                        tech.localizedName(Lang.of(player.getGame()))))
                .toList();
    }

    public static void offer(Player player) {
        NewStuffHelper.sendPaginated(
                player.getCardsInfoThread(),
                MESSAGE,
                readyButtons(player),
                List.of(Buttons.DONE_DELETE_BUTTONS),
                player.factionButtonChecker() + READY);
    }

    @ButtonHandler(READY)
    public static void ready(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (NewStuffHelper.turnPage(
                event,
                buttonID,
                MESSAGE,
                () -> readyButtons(player),
                List.of(Buttons.DONE_DELETE_BUTTONS),
                player.factionButtonChecker() + READY)) return;
        String techId = buttonID.substring(READY.length());
        TechnologyModel tech = Mapper.getTech(techId);
        if (!player.hasTech("resnray")
                || "resnray".equals(techId)
                || !player.hasTech(techId)
                || !player.getExhaustedTechs().contains(techId)
                || tech == null) return;
        player.refreshTech(techId);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing()
                        + " readied _" + tech.localizedName(Lang.of(game))
                        + "_ using _Synergistic Energies_. A relic fragment must also be exhausted; this is not tracked.");
        ButtonHelper.deleteMessage(event);
    }
}
