package ti4.discord.interactions.commands.player;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.UnitDecalService;

class ChangeUnitDecal extends GameStateSubcommand {

    public ChangeUnitDecal() {
        super(Constants.CHANGE_UNIT_DECAL, "Player Change Unit Decals", true, true);
        addOptions(new OptionData(
                        OptionType.STRING,
                        Constants.DECAL_SET,
                        "Decals for units. Enter 'none' to remove current decals.")
                .setRequired(true)
                .setAutoComplete(true));
        addOptions(
                new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction or Color for which you set stats")
                        .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Player player = getPlayer();

        String newDecalSet = event.getOption(Constants.DECAL_SET).getAsString().toLowerCase();
        if ("none".equals(newDecalSet)) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Msg.of("command.changeUnitDecal.decalSetRemoved")
                            .with("player", String.valueOf(player.getDecalSet()))
                            .build(getGame()));
            player.setDecalSet(null);
            return;
        }
        if (!Mapper.isValidDecalSet(newDecalSet)) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Msg.of("command.changeUnitDecal.decalSetNotValid")
                            .with("newDecalSet", String.valueOf(newDecalSet))
                            .build(getGame()));
            player.setDecalSet(null);
            return;
        }
        if (!UnitDecalService.userMayUseDecal(player.getUserID(), newDecalSet)) {
            MessageHelper.sendMessageToEventChannel(
                    event, Msg.of("command.changeUnitDecal.decalSetMayOnlyBe").build(getGame()));
            return;
        }

        player.setDecalSet(newDecalSet);
        MessageHelper.sendMessageToEventChannel(
                event,
                Msg.of("command.changeUnitDecal.decals")
                        .withPlayer(player, PlayerForm.FACTION_EMOJI_OR_COLOR)
                        .with("newDecalSet", newDecalSet)
                        .build(player.getGame()));
    }
}
