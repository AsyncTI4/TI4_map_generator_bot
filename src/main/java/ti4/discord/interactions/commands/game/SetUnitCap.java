package ti4.discord.interactions.commands.game;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Player;
import ti4.helpers.AliasHandler;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

class SetUnitCap extends GameStateSubcommand {

    public SetUnitCap() {
        super(Constants.SET_UNIT_CAP, "Particular unit amount in reinforcements for a player.", true, true);
        addOptions(new OptionData(
                        OptionType.STRING, Constants.FACTION_COLOR, "Color or faction that you're setting unit cap for")
                .setAutoComplete(true)
                .setRequired(true));
        addOptions(new OptionData(OptionType.STRING, Constants.UNIT_NAME, "Unit that you're setting the cap for")
                .setRequired(true));
        addOptions(new OptionData(OptionType.INTEGER, Constants.UNIT_CAP, "Unit Cap")
                .setRequiredRange(0, 99)
                .setRequired(true));
        addOptions(new OptionData(OptionType.BOOLEAN, Constants.EVERYONE, "Apply Cap to everyone?").setRequired(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        int unitCap = event.getOption(Constants.UNIT_CAP).getAsInt();
        if (unitCap > 99) {
            unitCap = 99;
        }
        String unit = event.getOption(Constants.UNIT_NAME).getAsString();
        String unitID = AliasHandler.resolveUnit(unit);

        boolean everyone = event.getOption(Constants.EVERYONE).getAsBoolean();
        if (everyone) {
            for (Player player : getGame().getRealPlayersNDummies()) {
                player.setUnitCap(unitID, unitCap);
            }
            String msg = Texts.getBean()
                    .render(
                            Msg.of("common.action.setUnitCap.all")
                                    .with("unit", unit)
                                    .with("unitCap", unitCap)
                                    .with("detail", getGame().getPing()),
                            Lang.of(getGame()),
                            getGame());
            MessageHelper.sendMessageToChannel(event.getChannel(), msg);
        } else {

            Player player = getPlayer();
            player.setUnitCap(unitID, unitCap);
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.action.setUnitCap.one")
                                            .with("unit", unit)
                                            .with("unitCap", unitCap)
                                            .with("recipient", player.getRepresentation()),
                                    Lang.of(getGame()),
                                    getGame()));
        }
    }
}
