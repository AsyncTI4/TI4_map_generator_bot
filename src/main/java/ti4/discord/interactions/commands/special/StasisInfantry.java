package ti4.discord.interactions.commands.special;

import java.util.function.Consumer;
import java.util.function.Supplier;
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
import ti4.service.player.PlayerStatsService;

class StasisInfantry extends GameStateSubcommand {

    StasisInfantry() {
        super(Constants.STASIS_INFANTRY, "Add/Remove Infantry to Stasis Capsule", true, true);
        addOptions(new OptionData(OptionType.STRING, Constants.COUNT, "Infantry count").setRequired(true));
        addOptions(new OptionData(OptionType.USER, Constants.PLAYER, "Player for which you set stats"));
        addOptions(
                new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction or Color for which you set stats")
                        .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Player player = getPlayer();
        String count = event.getOption(Constants.COUNT).getAsString();
        setValue(event, player::setStasisInfantry, player::getStasisInfantry, count);
    }

    private static void setValue(
            SlashCommandInteractionEvent event, Consumer<Integer> consumer, Supplier<Integer> supplier, String value) {
        try {
            boolean setValue = !value.startsWith("+") && !value.startsWith("-");
            int number = Integer.parseInt(value);
            int existingNumber = supplier.get();
            String explanation = "";
            if (setValue) {
                consumer.accept(number);
                String messageToSend =
                        PlayerStatsService.getSetValueMessage(Constants.COUNT, number, existingNumber, explanation);
                MessageHelper.sendMessageToChannel(event.getMessageChannel(), messageToSend);
            } else {
                int newNumber = existingNumber + number;
                newNumber = Math.max(newNumber, 0);
                consumer.accept(newNumber);
                String messageToSend = PlayerStatsService.getChangeValueMessage(
                        Constants.COUNT, number, existingNumber, newNumber, explanation);
                MessageHelper.sendMessageToChannel(event.getMessageChannel(), messageToSend);
            }
        } catch (Exception e) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.stasisInfantry.couldNotParseNumber")
                                            .with("constants", String.valueOf(Constants.COUNT)),
                                    Lang.of(event, null),
                                    null));
        }
    }

    @Override
    public boolean isSuspicious(SlashCommandInteractionEvent event) {
        return true;
    }
}
