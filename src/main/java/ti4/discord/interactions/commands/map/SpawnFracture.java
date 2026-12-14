package ti4.discord.interactions.commands.map;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.map.FractureService;

public class SpawnFracture extends GameStateSubcommand {
    public SpawnFracture() {
        super(Constants.FRACTURE, "Add The Fracture tiles, neutral units, and ingress tokens to the map", true, true);
        addOption(OptionType.STRING, Constants.FACTION_COLOR, "Faction that triggered The Fracture", true, true);
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        Player player = CommandHelper.getPlayerFromEvent(game, event);
        if (player == null) {
            MessageHelper.sendMessageToEventChannel(
                    event, Texts.getBean().render(Msg.of("common.game.playerLookup"), Lang.of(game), game));
            return;
        }

        if (!FractureService.canFractureEnterPlay(game)) {
            MessageHelper.sendMessageToEventChannel(event, FractureService.whyFractureCannotEnterPlay(game));
            return;
        }

        FractureService.spawnFracture(event, game);
        FractureService.spawnIngressTokens(event, game, player, null);
    }
}
