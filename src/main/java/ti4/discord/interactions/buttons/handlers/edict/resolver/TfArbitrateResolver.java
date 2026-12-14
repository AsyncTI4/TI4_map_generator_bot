package ti4.discord.interactions.buttons.handlers.edict.resolver;

import java.util.List;
import lombok.Getter;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.TechEmojis;

public class TfArbitrateResolver implements EdictResolver {

    @Getter
    String edict = "tf-arbitrate";

    private static List<Button> buttons(Game game) {
        return List.of(
                Buttons.red(
                        "discardSpliceCard_ability",
                        Msg.of("agenda.edict.discardAbility.button"),
                        Lang.of(game),
                        MiscEmojis.tf_ability),
                Buttons.red(
                        "discardSpliceCard_units",
                        Msg.of("agenda.edict.discardUpgrade.button"),
                        Lang.of(game),
                        TechEmojis.UnitUpgradeTech),
                Buttons.red(
                        "discardSpliceCard_genome",
                        Msg.of("agenda.edict.discardGenome.button"),
                        Lang.of(game),
                        MiscEmojis.tf_genome),
                Buttons.green(
                        "drawSingularNewSpliceCard_ability",
                        Msg.of("agenda.edict.ability.button"),
                        Lang.of(game),
                        MiscEmojis.tf_ability),
                Buttons.green(
                        "drawSingularNewSpliceCard_units",
                        Msg.of("agenda.edict.upgrade.button"),
                        Lang.of(game),
                        TechEmojis.UnitUpgradeTech),
                Buttons.green(
                        "drawSingularNewSpliceCard_genome",
                        Msg.of("agenda.edict.genome.button"),
                        Lang.of(game),
                        MiscEmojis.tf_genome));
    }

    public void handle(ButtonInteractionEvent event, Game game, Player player) {
        String resolverRep = game.isFowMode()
                ? Texts.getBean().render(Msg.of("agenda.edict.hidden"), Lang.of(game), game)
                : player.getRepresentation();
        String msg = gamePing(
                game,
                Texts.getBean()
                        .render(Msg.of("agenda.edict.permission").with("player", resolverRep), Lang.of(game), game));
        MessageHelper.sendMessageToChannelWithButtons(game.getMainGameChannel(), msg, buttons(game));
    }
}
