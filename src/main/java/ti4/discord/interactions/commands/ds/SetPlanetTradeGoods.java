package ti4.discord.interactions.commands.ds;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

class SetPlanetTradeGoods extends GameStateSubcommand {

    public SetPlanetTradeGoods() {
        super(
                Constants.SET_PLANET_COMMS,
                "Set commodity count (or trade goods) on a planet per Harvest or Facility powers",
                true,
                true);
        addOptions(new OptionData(OptionType.STRING, Constants.PLANET, "Planet")
                .setRequired(true)
                .setAutoComplete(true));
        addOptions(new OptionData(OptionType.INTEGER, "count", "Count")
                .setRequiredRange(0, 999)
                .setRequired(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        int count = Math.max(event.getOption("count").getAsInt(), 0);

        String planet = event.getOption("planet").getAsString().toLowerCase();
        int old;
        if ("uikos".equalsIgnoreCase(planet)) {
            old = getPlayer().getHarvestCounter();
            getPlayer().setHarvestCounter(count);
        } else {
            old = getGame().changeCommsOnPlanet(0, planet);
            getGame().changeCommsOnPlanet(count - old, planet);
        }
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.setPlanetTradeGoods.setCommoditiesUsedBe")
                                        .with(
                                                "planet",
                                                String.valueOf(Helper.getPlanetRepresentation(planet, getGame())))
                                        .with("count", String.valueOf(count))
                                        .with("old", String.valueOf(old)),
                                Lang.of(getGame()),
                                getGame()));
    }
}
