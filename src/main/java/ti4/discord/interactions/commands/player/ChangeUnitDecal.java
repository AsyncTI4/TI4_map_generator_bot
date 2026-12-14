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
                    Texts.getBean()
                            .render(
                                    Msg.of("common.changeUnitDecal.decalSetRemoved")
                                            .with("player", String.valueOf(player.getDecalSet())),
                                    Lang.of(getGame()),
                                    getGame()));
            player.setDecalSet(null);
            return;
        }
        if (!Mapper.isValidDecalSet(newDecalSet)) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.changeUnitDecal.decalSetNotValid")
                                            .with("newDecalSet", String.valueOf(newDecalSet)),
                                    Lang.of(getGame()),
                                    getGame()));
            player.setDecalSet(null);
            return;
        }
        if (!UnitDecalService.userMayUseDecal(player.getUserID(), newDecalSet)) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(Msg.of("common.changeUnitDecal.decalSetMayOnlyBe"), Lang.of(getGame()), getGame()));
            return;
        }

        player.setDecalSet(newDecalSet);
        MessageHelper.sendMessageToEventChannel(
                event,
                Texts.getBean()
                        .render(
                                Msg.of("common.action.changeUnitDecal.decals")
                                        .with("player", player.getFactionEmojiOrColor())
                                        .with("newDecalSet", newDecalSet),
                                Lang.of(player.getGame()),
                                player.getGame()));
    }
}
