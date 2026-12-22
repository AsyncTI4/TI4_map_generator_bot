package ti4.discord.interactions.commands.player;

import java.util.Map;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.AliasHandler;
import ti4.helpers.ColorChangeHelper;
import ti4.helpers.Constants;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;

class ChangeColor extends GameStateSubcommand {

    public ChangeColor() {
        super(Constants.CHANGE_COLOR, "Player Color Change", true, true);
        addOptions(new OptionData(OptionType.STRING, Constants.COLOR, "Color of units")
                .setRequired(true)
                .setAutoComplete(true));
        addOptions(
                new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction or Color for which you set stats")
                        .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        String newColor = AliasHandler.resolveColor(
                event.getOption(Constants.COLOR).getAsString().toLowerCase());
        if (!Mapper.isValidColor(newColor)) {
            MessageHelper.sendMessageToEventChannel(
                    event, Msg.of("command.changeColor.colorNotValid").build(getGame()));
            return;
        }

        Player player = getPlayer();
        Game game = getGame();
        Map<String, Player> players = game.getPlayers();
        for (Player playerInfo : players.values()) {
            if (playerInfo != player) {
                if (newColor.equals(playerInfo.getColor())) {
                    MessageHelper.sendMessageToEventChannel(
                            event,
                            Msg.of("command.changeColor.taken")
                                    .with(
                                            "actor",
                                            game.isFowMode()
                                                    ? Msg.of("fow.someoneCapital")
                                                            .build(game)
                                                    : Msg.of("command.changeColor.player")
                                                            .with("name", playerInfo.getUserName())
                                                            .build(game))
                                    .with("newColor", newColor)
                                    .build(game));
                    return;
                }
            }
        }

        if (!ColorChangeHelper.isColorAllowedForPlayer(newColor, player)) {
            MessageHelper.sendMessageToEventChannel(
                    event, Msg.of("command.changeColor.cannotUseColorHasBeen").build(game));
            return;
        }

        String oldColor = player.getColor();
        String oldRepresentation = player.getRepresentationNoPing();
        ColorChangeHelper.changePlayerColor(game, player, oldColor, newColor);
        MessageHelper.sendMessageToEventChannel(
                event,
                Msg.of("command.changeColor.changed")
                        .with("oldRepresentation", oldRepresentation)
                        .with("target", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING))
                        .build(game));
    }
}
