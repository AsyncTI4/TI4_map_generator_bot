package ti4.discord.interactions.commands.draft.manage;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.draft.DraftManager;

class DraftManagerRemovePlayer extends GameStateSubcommand {
    public DraftManagerRemovePlayer() {
        super(Constants.DRAFT_MANAGE_REMOVE_PLAYER, "Remove player from the draft", true, false);
        addOption(OptionType.USER, Constants.PLAYER, "Player to remove", false);
        addOption(
                OptionType.STRING,
                Constants.UNKNOWN_DRAFT_USER_ID_OPTION,
                "Player to remove (if not in game)",
                false,
                true);
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        DraftManager draftManager = game.getDraftManager();
        String playerUserId;
        if (event.getOption(Constants.PLAYER) != null) {
            playerUserId = event.getOption(Constants.PLAYER).getAsUser().getId();
        } else if (event.getOption(Constants.UNKNOWN_DRAFT_USER_ID_OPTION) != null) {
            playerUserId =
                    event.getOption(Constants.UNKNOWN_DRAFT_USER_ID_OPTION).getAsString();
        } else {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean().render(Msg.of("common.game.removePlayer"), Lang.of(game), game));
            return;
        }
        try {
            draftManager.removePlayer(playerUserId);
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.draftManagerRemovePlayer.removedPlayerFromDraft")
                                            .with("playerUserId", String.valueOf(playerUserId)),
                                    Lang.of(game),
                                    game));
        } catch (IllegalArgumentException e) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.draftManagerRemovePlayer.couldNotRemovePlayerFrom")
                                            .with("error", String.valueOf(e.getMessage())),
                                    Lang.of(game),
                                    game));
        }
    }
}
