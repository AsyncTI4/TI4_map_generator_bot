package ti4.discord.interactions.commands.player;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;

class AbilityReady extends GameStateSubcommand {

    AbilityReady() {
        super(Constants.ABILITY_READY, "Ready a player ability", true, true);
        addOptions(new OptionData(OptionType.STRING, Constants.ABILITY, "Ability to ready")
                .setRequired(true)
                .setAutoComplete(true));
        addOptions(
                new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction or Color").setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Player player = getPlayer();
        String abilityId = event.getOption(Constants.ABILITY).getAsString();
        if (!player.hasAbility(abilityId)) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(Msg.of("common.game.abilityMissing"), Lang.of(player.getGame()), player.getGame()));
            return;
        }
        if (!player.removeExhaustedAbility(abilityId)) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(Msg.of("common.game.abilityReady"), Lang.of(player.getGame()), player.getGame()));
            return;
        }
        MessageHelper.sendMessageToEventChannel(
                event,
                Texts.getBean()
                        .render(
                                Msg.of("common.action.abilityReady.ready")
                                        .with("player", player.getRepresentationNoPing())
                                        .with(
                                                "name",
                                                Mapper.getAbility(abilityId).getName()),
                                Lang.of(player.getGame()),
                                player.getGame()));
    }
}
