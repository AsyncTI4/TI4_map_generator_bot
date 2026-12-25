package ti4.discord.interactions.buttons.handlers.edict.resolver;

import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.TechEmojis;

public class TfSpliceResolver implements EdictResolver {

    @Getter
    String edict = "tf-splice";

    private static List<Button> buttons(Player player) {
        String id = player.factionButtonChecker() + "startSplice_";
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(
                id + "7_all",
                Msg.of("common.initiateAbilitySplice.button"),
                Lang.of(player.getGame()),
                MiscEmojis.tf_ability));
        buttons.add(Buttons.gray(
                id + "2_all", Msg.of("agenda.edict.genomes.button"), Lang.of(player.getGame()), MiscEmojis.tf_genome));
        buttons.add(Buttons.blue(
                id + "6_all",
                Msg.of("common.initiateUnitUpgradeSplice.button"),
                Lang.of(player.getGame()),
                TechEmojis.UnitUpgradeTech));
        return buttons;
    }

    public void handle(ButtonInteractionEvent event, Game game, Player player) {
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), playerPing(player), buttons(player));
    }
}
