package ti4.discord.interactions.buttons.handlers.edict.resolver;

import java.util.List;
import lombok.Getter;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelperTwilightsFallActionCards;
import ti4.helpers.DiceHelper.Die;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.agenda.IxthianArtifactService;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.TechEmojis;

public class TfLegacyOfIxthResolver implements EdictResolver {

    @Getter
    public String edict = "tf-legacy_of_ixth";

    private static List<Button> buttons(Game game) {
        return List.of(
                Buttons.green(
                        "drawSingularNewSpliceCard_ability",
                        Msg.of("common.draw1Ability.button"),
                        Lang.of(game),
                        MiscEmojis.tf_ability),
                Buttons.green(
                        "drawSingularNewSpliceCard_units",
                        Msg.of("common.draw1UnitUpgrade.button"),
                        Lang.of(game),
                        TechEmojis.UnitUpgradeTech),
                Buttons.green(
                        "drawSingularNewSpliceCard_genome",
                        Msg.of("common.draw1Genome.button"),
                        Lang.of(game),
                        MiscEmojis.tf_genome));
    }

    public void handle(ButtonInteractionEvent event, Game game, Player player) {
        Die d10 = new Die(6);

        IxthianArtifactService.informGameAndWatchPartyAndExhaustHeart(game, d10, false, true);
        if (d10.isSuccess()) {
            MessageHelper.sendMessageToChannelWithButtons(game.getMainGameChannel(), gamePing(game), buttons(game));
        } else {
            Tile tile = game.getMecatolTile();
            ButtonHelperTwilightsFallActionCards.sendDestroyButtonsForSpecificTileAndSurrounding(game, tile);
        }
    }
}
