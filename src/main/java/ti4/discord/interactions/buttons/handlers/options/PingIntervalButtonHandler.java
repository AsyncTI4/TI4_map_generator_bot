package ti4.discord.interactions.buttons.handlers.options;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.player.PingIntervalService;
import ti4.settings.users.UserSettings;
import ti4.settings.users.UserSettingsManager;

@UtilityClass
class PingIntervalButtonHandler {

    @ButtonHandler(value = "playerPref_personalPingInterval", save = false)
    public static void offerPersonalPingOptions(GenericInteractionCreateEvent event) {
        SupportedLanguage lang = Lang.of(event, null);
        List<Button> buttons = getPersonalAutoPingButtons(lang);
        UserSettings userSettings = UserSettingsManager.get(event.getUser().getId());
        String message = Msg.of("common.pingInterval.choose")
                .with("user", event.getUser().getAsMention())
                .with("interval", String.valueOf(userSettings.getPersonalPingInterval()))
                .build(lang);
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
    }

    private static List<Button> getPersonalAutoPingButtons(SupportedLanguage lang) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.red("UserSetPersonalPingIntervalTo" + 0, Msg.of("common.pingInterval.off.button"), lang));
        for (int x = 1; x < 13; x++) {
            buttons.add(Buttons.gray("UserSetPersonalPingIntervalTo" + x, "" + x));
        }
        buttons.add(Buttons.gray("UserSetPersonalPingIntervalTo" + 24, "" + 24));
        buttons.add(Buttons.gray("UserSetPersonalPingIntervalTo" + 48, "" + 48));
        return buttons;
    }

    @ButtonHandler(value = "UserSetPersonalPingIntervalTo", save = false)
    public static void set(ButtonInteractionEvent event, String buttonID) {
        String pingIntervalRaw = buttonID.replace("UserSetPersonalPingIntervalTo", "");
        int pingInterval;
        try {
            pingInterval = Integer.parseInt(pingIntervalRaw);
        } catch (Exception e) {
            String message = Msg.of("common.pingInterval.error")
                    .with("value", pingIntervalRaw)
                    .build(Lang.of(event, null));
            MessageHelper.sendMessageToEventChannel(event, message);
            return;
        }
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        PingIntervalService.set(event, pingInterval);
    }
}
