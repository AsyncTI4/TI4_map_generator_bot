package ti4.discord.interactions.commands.frankendraz;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.draft.DraftCategory;
import ti4.draft.FrankenDrazDraft;
import ti4.game.Game;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

class FrankenDrazFactionLimit extends GameStateSubcommand {
    private static final String LIMIT = "limit";

    FrankenDrazFactionLimit() {
        super("faction_limit", "Set the number of factions each player drafts", true, false);
        addOptions(new OptionData(OptionType.INTEGER, LIMIT, "Faction draft limit").setRequired(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        if (game.getActiveBagDraft() != null && !(game.getActiveBagDraft() instanceof FrankenDrazDraft)) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(Msg.of("setup.frankenDrazFactionLimit.commandCanOnlyBeUsed"), Lang.of(game), game));
            return;
        }

        int limit = event.getOption(LIMIT).getAsInt();
        if (limit < 1) {
            MessageHelper.sendMessageToEventChannel(
                    event, Texts.getBean().render(Msg.of("common.game.limit"), Lang.of(game), game));
            return;
        }

        game.setStoredValue("frankenLimit" + DraftCategory.FACTION, String.valueOf(limit));
        MessageHelper.sendMessageToEventChannel(
                event,
                Texts.getBean()
                        .render(
                                Msg.of("setup.frankenDrazFactionLimit.frankendrazFactionDraftLimitSet")
                                        .with("limit", String.valueOf(limit)),
                                Lang.of(game),
                                game));
    }
}
