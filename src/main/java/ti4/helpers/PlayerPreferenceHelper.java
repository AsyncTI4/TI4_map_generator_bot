package ti4.helpers;

import static org.apache.commons.lang3.StringUtils.capitalize;
import static org.apache.commons.lang3.StringUtils.isNotBlank;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.emoji.CardEmojis;
import ti4.settings.users.RefreshMapStyle;
import ti4.settings.users.UserSettings;
import ti4.settings.users.UserSettingsManager;

public final class PlayerPreferenceHelper {

    @ButtonHandler(value = "offerPlayerPref", save = false)
    public static void offerPlayerPreferences(Player player, ButtonInteractionEvent event, Game game) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.gray(
                "playerPref_autoSaboReact",
                Msg.of("cardsinfo.preferences.sabo.button"),
                Lang.of(game),
                CardEmojis.getACEmoji(player)));
        buttons.add(Buttons.gray("playerPref_afkTimes", Msg.of("cardsinfo.preferences.afk.button"), Lang.of(game)));
        buttons.add(Buttons.gray(
                "playerPref_tacticalAction", Msg.of("cardsinfo.preferences.tactical.button"), Lang.of(game)));
        buttons.add(Buttons.gray(
                "playerPref_autoNoWhensAfters",
                Msg.of("cardsinfo.preferences.agenda.button"),
                Lang.of(game),
                CardEmojis.Agenda));
        buttons.add(Buttons.gray(
                "playerPref_personalPingInterval", Msg.of("cardsinfo.preferences.ping.button"), Lang.of(game)));
        buttons.add(Buttons.gray(
                "playerPref_directHitManagement", Msg.of("cardsinfo.preferences.direct.button"), Lang.of(game)));
        if (player.getUserSettings().isShowTransactables())
            buttons.add(Buttons.gray(
                    "playerPref_hideTransactables", Msg.of("cardsinfo.preferences.hide.button"), Lang.of(game)));
        else
            buttons.add(Buttons.gray(
                    "playerPref_showTransactables", Msg.of("cardsinfo.preferences.show.button"), Lang.of(game)));
        buttons.add(Buttons.gray(
                "playerPref_refreshMapStyle", Msg.of("cardsinfo.preferences.refresh.button"), Lang.of(game)));
        if (FoWHelper.isFogQol01(game)) {
            if (player.getUserSettings().isFogMapOnTurnStart())
                buttons.add(Buttons.gray(
                        "playerPref_fogTurnMapOff", Msg.of("cardsinfo.preferences.fogOff.button"), Lang.of(game)));
            else
                buttons.add(Buttons.gray(
                        "playerPref_fogTurnMapOn", Msg.of("cardsinfo.preferences.fogOn.button"), Lang.of(game)));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                Msg.of("cardsinfo.preferences.prompt").with("player", player.getRepresentation()),
                game,
                buttons);
    }

    @ButtonHandler(value = "playerPref_", save = false)
    public static void resolvePlayerPref(Player player, ButtonInteractionEvent event, String buttonID, Game game) {
        String thing = buttonID.split("_")[1];
        switch (thing) {
            case "autoSaboReact" -> offerSetAutoPassOnSaboButtons(game, player);
            case "afkTimes" -> offerAFKTimeOptions(player);
            case "tacticalAction" -> {
                List<Button> buttons = new ArrayList<>();
                Msg msg = Msg.of("cardsinfo.preferences.distance").with("player", player.getRepresentation());
                buttons.add(Buttons.green(
                        "playerPrefDecision_true_distance",
                        Msg.of("cardsinfo.preferences.distance.button"),
                        Lang.of(game)));
                buttons.add(Buttons.green(
                        "playerPrefDecision_false_distance",
                        Msg.of("cardsinfo.preferences.ring.button"),
                        Lang.of(game)));
                MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, game, buttons);
            }
            case "autoNoWhensAfters" -> {
                List<Button> buttons = new ArrayList<>();
                Msg msg = Msg.of("cardsinfo.preferences.agenda").with("player", player.getRepresentation());
                buttons.add(Buttons.green(
                        "playerPrefDecision_true_agenda", Msg.of("cardsinfo.preferences.on.button"), Lang.of(game)));
                buttons.add(Buttons.green(
                        "playerPrefDecision_false_agenda", Msg.of("cardsinfo.preferences.off.button"), Lang.of(game)));
                MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, game, buttons);
            }
            case "directHitManagement" -> offerDirectHitManagementOptions(game, player);
            case "showTransactables" -> {
                UserSettings settings = player.getUserSettings();
                settings.setShowTransactables(true);
                UserSettingsManager.save(settings);
                MessageHelper.sendMessageToChannel(
                        player.getCardsInfoThread(), Msg.of("cardsinfo.preferences.saved"), player.getGame());
            }
            case "hideTransactables" -> {
                UserSettings settings = player.getUserSettings();
                settings.setShowTransactables(false);
                UserSettingsManager.save(settings);
                MessageHelper.sendMessageToChannel(
                        player.getCardsInfoThread(), Msg.of("cardsinfo.preferences.saved"), player.getGame());
            }
            case "refreshMapStyle" -> offerRefreshMapStyles(player);
            case "fogTurnMapOn" -> setFogMapOnTurnStart(player, true);
            case "fogTurnMapOff" -> setFogMapOnTurnStart(player, false);
        }
        ButtonHelper.deleteMessage(event);
    }

    private static void setFogMapOnTurnStart(Player player, boolean enabled) {
        UserSettings settings = player.getUserSettings();
        settings.setFogMapOnTurnStart(enabled);
        UserSettingsManager.save(settings);
        MessageHelper.sendMessageToChannel(
                player.getCardsInfoThread(), Msg.of("cardsinfo.preferences.saved"), player.getGame());
    }

    private static String refreshLabel(RefreshMapStyle style, Player player) {
        Msg label = switch (style) {
            case COMBINED -> Msg.of("cardsinfo.preferences.combined.button");
            case SPLIT -> Msg.of("cardsinfo.preferences.split.button");
            case SPLIT_PRIVATE -> Msg.of("cardsinfo.preferences.private.button");
        };
        return Texts.getBean().render(label, Lang.of(player), player.getGame());
    }

    private static void offerRefreshMapStyles(Player player) {
        RefreshMapStyle current = player.getUserSettings().getRefreshMapStyle();
        List<Button> buttons = new ArrayList<>();
        for (RefreshMapStyle style : RefreshMapStyle.values()) {
            String id = "playerPrefRefreshStyle_" + style.getValue();
            String label = refreshLabel(style, player);
            buttons.add(style == current ? Buttons.green(id, label) : Buttons.gray(id, label));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                Msg.of("cardsinfo.preferences.map").with("player", player.getRepresentation()),
                player.getGame(),
                buttons);
    }

    @ButtonHandler(value = "playerPrefRefreshStyle_", save = false)
    public static void resolveRefreshMapStyle(Player player, ButtonInteractionEvent event, String buttonID) {
        RefreshMapStyle.fromValue(buttonID.replace("playerPrefRefreshStyle_", ""))
                .ifPresent(style -> {
                    UserSettings settings = player.getUserSettings();
                    settings.setRefreshMapStyle(style);
                    UserSettingsManager.save(settings);
                    MessageHelper.sendMessageToChannel(
                            player.getCardsInfoThread(),
                            Msg.of("cardsinfo.preferences.style").with("style", refreshLabel(style, player)),
                            player.getGame());
                });
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("playerPrefDecision_")
    public static void resolvePlayerPrefDecision(Player player, ButtonInteractionEvent event, String buttonID) {
        String trueOrFalse = buttonID.split("_")[1];
        String distanceOrAgenda = buttonID.split("_")[2];
        if ("distance".equals(distanceOrAgenda)) {
            var userSettings = UserSettingsManager.get(player.getUserID());
            userSettings.setPrefersDistanceBasedTacticalActions("true".equals(trueOrFalse));
            UserSettingsManager.save(userSettings);
        } else {
            player.setAutoPassOnWhensAfters("true".equals(trueOrFalse));
            var userSettings = UserSettingsManager.get(player.getUserID());
            userSettings.setPrefersPassOnWhensAfters("true".equals(trueOrFalse));
            UserSettingsManager.save(userSettings);
        }
        MessageHelper.sendMessageToChannel(
                player.getCardsInfoThread(), Msg.of("cardsinfo.preferences.saved"), player.getGame());
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("wrongButtonEphemeral_")
    public static void resolveWrongButtonEphemeralPreference(
            Player player, ButtonInteractionEvent event, String buttonID) {
        boolean prefersEphemeral = Boolean.parseBoolean(buttonID.split("_")[1]);
        var userSettings = UserSettingsManager.get(player.getUserID());
        userSettings.setPrefersWrongButtonEphemeral(prefersEphemeral);
        UserSettingsManager.save(userSettings);
        String confirmation = Texts.getBean()
                .render(
                        Msg.of("cardsinfo.preferences.warning")
                                .with("visibility", prefersEphemeral ? "private" : "channel"),
                        Lang.of(player),
                        player.getGame());
        event.getMessage()
                .editMessage(confirmation)
                .setComponents(Collections.emptyList())
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public static void offerSetAutoPassOnSaboButtons(Game game, Player player2) {
        List<Button> buttons = new ArrayList<>();
        int x = 1;
        buttons.add(Buttons.gray("setAutoPassMedian_" + x, "" + x));
        x = 2;
        buttons.add(Buttons.gray("setAutoPassMedian_" + x, "" + x));
        x = 4;
        buttons.add(Buttons.gray("setAutoPassMedian_" + x, "" + x));
        x = 6;
        buttons.add(Buttons.gray("setAutoPassMedian_" + x, "" + x));
        x = 8;
        buttons.add(Buttons.gray("setAutoPassMedian_" + x, "" + x));
        x = 16;
        buttons.add(Buttons.gray("setAutoPassMedian_" + x, "" + x));
        x = 24;
        buttons.add(Buttons.gray("setAutoPassMedian_" + x, "" + x));
        x = 36;
        buttons.add(Buttons.gray("setAutoPassMedian_" + x, "" + x));
        buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));
        x = 0;
        buttons.add(
                Buttons.red("setAutoPassMedian_" + x, Msg.of("cardsinfo.preferences.disable.button"), Lang.of(game)));
        if (player2 == null) {
            for (Player player : game.getRealPlayers()) {
                var userSettings = UserSettingsManager.get(player.getUserID());
                if (userSettings.getAutoNoSaboInterval() > 0) {

                    player.setAutoSaboPassMedian(userSettings.getAutoNoSaboInterval());
                    if (userSettings.isPrefersPassOnWhensAfters()) {
                        if (!player.hasAbility("quash")
                                && !player.ownsPromissoryNote("rider")
                                && !player.getPromissoryNotes().containsKey("riderm")
                                && !player.hasAbility("radiance")
                                && !player.hasAbility("galactic_threat")
                                && !player.hasAbility("conspirators")
                                && !player.ownsPromissoryNote("riderx")
                                && !player.ownsPromissoryNote("riderm")
                                && !player.ownsPromissoryNote("ridera")
                                && !player.hasTechReady("gr")) {
                            player.setAutoPassOnWhensAfters(true);
                        }
                    }
                    continue;
                }
                Msg message =
                        Msg.of("cardsinfo.preferences.autopass").with("player", player.getRepresentationUnfogged());
                MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), message, game, buttons);
            }
        } else {
            Msg message = Msg.of("cardsinfo.preferences.autopass").with("player", player2.getRepresentationUnfogged());
            MessageHelper.sendMessageToChannelWithButtons(player2.getCardsInfoThread(), message, game, buttons);
        }
    }

    public static void offerAFKTimeOptions(Player player) {
        List<Button> buttons = getSetAFKButtons(player);

        var userSettings = UserSettingsManager.get(player.getUserID());
        if (isNotBlank(userSettings.getAfkHours())) {
            userSettings.setAfkHours(null);
            UserSettingsManager.save(userSettings);
        }

        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                Msg.of("cardsinfo.preferences.hours").with("player", player.getRepresentationUnfogged()),
                player.getGame(),
                buttons);
    }

    private static List<Button> getSetAFKButtons(Player player) {
        List<Button> buttons = new ArrayList<>();
        for (int x = 0; x < 24; x++) {
            buttons.add(Buttons.gray("setHourAsAFK_" + x, "" + x));
        }
        buttons.add(Buttons.doneRedDeleteButtons(Lang.of(player)));
        return buttons;
    }

    private static void offerDirectHitManagementOptions(Game game, Player player) {
        List<Button> buttons = getDirectHitManagementButtons(game, player);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                Msg.of("cardsinfo.preferences.risk").with("player", player.getRepresentationUnfogged()),
                player.getGame(),
                buttons);
    }

    private static List<Button> getDirectHitManagementButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        String stuffNotToSustain = ButtonHelperModifyUnits.stuffNotToSustainFor(game, player);
        String unit = "warsun";
        if (stuffNotToSustain.contains(unit)) {
            buttons.add(Buttons.red(
                    "riskDirectHit_" + unit + "_yes",
                    Msg.of("cardsinfo.preferences.allow.button").with("unit", capitalize(unit)),
                    Lang.of(game)));
        } else {
            buttons.add(Buttons.green(
                    "riskDirectHit_" + unit + "_no",
                    Msg.of("cardsinfo.preferences.avoid.button").with("unit", capitalize(unit)),
                    Lang.of(game)));
        }
        unit = "flagship";
        if (stuffNotToSustain.contains(unit)) {
            buttons.add(Buttons.red(
                    "riskDirectHit_" + unit + "_yes",
                    Msg.of("cardsinfo.preferences.allow.button").with("unit", capitalize(unit)),
                    Lang.of(game)));
        } else {
            buttons.add(Buttons.green(
                    "riskDirectHit_" + unit + "_no",
                    Msg.of("cardsinfo.preferences.avoid.button").with("unit", capitalize(unit)),
                    Lang.of(game)));
        }
        unit = "dreadnought";
        if (stuffNotToSustain.contains(unit)) {
            buttons.add(Buttons.red(
                    "riskDirectHit_" + unit + "_yes",
                    Msg.of("cardsinfo.preferences.allow.button").with("unit", capitalize(unit)),
                    Lang.of(game)));
        } else {
            buttons.add(Buttons.green(
                    "riskDirectHit_" + unit + "_no",
                    Msg.of("cardsinfo.preferences.avoid.button").with("unit", capitalize(unit)),
                    Lang.of(game)));
        }
        unit = "cruiser";
        if (player.hasTech("se2")) {
            if (stuffNotToSustain.contains(unit)) {
                buttons.add(Buttons.red(
                        "riskDirectHit_" + unit + "_yes",
                        Msg.of("cardsinfo.preferences.allow.button").with("unit", capitalize(unit)),
                        Lang.of(game)));
            } else {
                buttons.add(Buttons.green(
                        "riskDirectHit_" + unit + "_no",
                        Msg.of("cardsinfo.preferences.avoid.button").with("unit", capitalize(unit)),
                        Lang.of(game)));
            }
        }
        buttons.add(Buttons.doneDeleteButtons(Lang.of(game)));
        return buttons;
    }

    @ButtonHandler("riskDirectHit_")
    public static void resolveRiskDirectHit(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String yesOrNo = buttonID.split("_")[2];
        String unit = buttonID.split("_")[1];
        String stuffNotToSustain = ButtonHelperModifyUnits.stuffNotToSustainFor(game, player);
        if ("yes".equalsIgnoreCase(yesOrNo)) {
            stuffNotToSustain = stuffNotToSustain.replace(unit, "");
        } else {
            stuffNotToSustain += unit;
        }
        if (stuffNotToSustain.isEmpty()) {
            stuffNotToSustain = "none";
        }
        game.setStoredValue("stuffNotToSustainFor" + player.getFaction(), stuffNotToSustain);
        List<Button> systemButtons = getDirectHitManagementButtons(game, player);
        event.getMessage()
                .editMessage(event.getMessage().getContentRaw())
                .setComponents(ButtonHelper.turnButtonListIntoActionRowList(systemButtons))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler(value = "setHourAsAFK_", save = false)
    public static void resolveSetAFKTime(Player player, String buttonID, ButtonInteractionEvent event) {
        String time = buttonID.split("_")[1];

        var userSetting = UserSettingsManager.get(player.getUserID());
        userSetting.addAfkHour(time);
        UserSettingsManager.save(userSetting);

        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("cardsinfo.preferences.hour")
                        .with("emoji", player.getFactionEmoji())
                        .with("time", time),
                player.getGame());
    }
}
