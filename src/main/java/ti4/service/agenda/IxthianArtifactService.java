package ti4.service.agenda;

import java.util.List;
import java.util.regex.Pattern;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.JdaService;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.persistence.GameManager;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperTwilightsFallActionCards;
import ti4.helpers.DiceHelper;
import ti4.helpers.DiceHelper.Die;
import ti4.helpers.Helper;
import ti4.helpers.RandomHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.async.DrumrollService;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.PlanetEmojis;
import ti4.service.emoji.TechEmojis;
import ti4.service.relic.HeartOfIxthService;

@UtilityClass
public class IxthianArtifactService {

    private static final Pattern HEADING_PREFIX_PATTERN = Pattern.compile("## ");

    @Nullable
    public static String watchPartyPing(Game game) {
        List<Role> roles = JdaService.guildPrimary.getRolesByName("Ixthian Watch Party", true);
        if (!game.isFowMode() && !roles.isEmpty()) {
            return roles.getFirst().getAsMention();
        }
        return null;
    }

    @Nullable
    public static TextChannel watchPartyChannel(Game game) {
        List<TextChannel> channels = JdaService.guildPrimary.getTextChannelsByName("ixthian-watch-party", true);
        if (!game.isFowMode() && !channels.isEmpty()) {
            return channels.getFirst();
        }
        return null;
    }

    @ButtonHandler("rollIxthian")
    public static void rollIxthian(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        if (game.getSpeakerUserID().equals(player.getUserID()) || "rollIxthianIgnoreSpeaker".equals(buttonID)) {
            rollIxthian(game, !game.isFowMode());
        } else {
            SupportedLanguage lang = Lang.forCorrectChannel(player);
            Button ixthianButton = Buttons.green(
                    "rollIxthianIgnoreSpeaker", Msg.of("agenda.ixthian.roll.button"), lang, PlanetEmojis.Mecatol);
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getChannel(), Msg.of("agenda.ixthian.rollAnyway"), lang, game, List.of(ixthianButton));
        }
        ButtonHelper.deleteMessage(event);
    }

    private static int drumrollSeconds() {
        int rand = 6 + RandomHelper.current().nextInt(6);
        if (RandomHelper.current().nextInt(5) == 0) { // random chance for an extra long wait
            rand += 8 + RandomHelper.current().nextInt(14);
        }
        return rand;
    }

    public static void rollIxthian(Game game, boolean publish) {
        String gameMsg = game.getPing();
        String gameName = game.getName();
        MessageChannel chan = game.getMainGameChannel();
        MessageChannel partyChan = watchPartyChannel(game);
        String watchMsg = watchPartyPing(game);

        Runnable onCompletion =
                () -> resolveIxthianRoll(GameManager.getManagedGame(gameName).getGame(), publish && partyChan != null);

        int sec = drumrollSeconds();
        if (publish && !game.isFowMode()) {
            DrumrollService.doDrumrollMirrored(chan, gameMsg, sec, onCompletion, partyChan, watchMsg);
        } else {
            DrumrollService.doDrumroll(chan, gameMsg, sec, onCompletion);
        }
    }

    private static final String techs =
            TechEmojis.Propulsion3.toString() + TechEmojis.Biotic3 + TechEmojis.Cybernetic3 + TechEmojis.Warfare3;
    private static final String booms = MiscEmojis.DoubleBoom.toString().repeat(4);

    private String resultMessage(Game game, Die result, boolean heartUsed, SupportedLanguage lang) {
        String icons = result.isSuccess() ^ heartUsed ? techs : booms;
        Msg msg = Msg.of("agenda.ixthian.result")
                .with("heart", heartUsed ? "yes" : "no")
                .with("die", Arg.raw(result.getGreenDieIfSuccessOrRedDieIfFailure()))
                .with("legacy", game.isTwilightsFallMode() ? "yes" : "no")
                .with("icons", Arg.raw(icons));
        return Texts.getBean().render(msg, lang, game);
    }

    private String watchPartyMessage(Game game, Die result, boolean heartUsed) {
        Msg msg = Msg.of("agenda.ixthian.watchParty")
                .with("game", Arg.raw(game.getName()))
                .with("result", Arg.raw(resultMessage(game, result, heartUsed, SupportedLanguage.EN)));
        return Texts.getBean().render(msg, SupportedLanguage.EN, game);
    }

    private int getIxthianThreshold(Game game) {
        if (game.getAgendaDeckID().toLowerCase().contains("absol")) return 7;
        return 6;
    }

    private static void resolveIxthianRoll(Game game, boolean publish) {
        TextChannel partyChan = watchPartyChannel(game);

        Die result = new Die(getIxthianThreshold(game));
        if (!result.eligibleForHeart() || !HeartOfIxthService.isHeartAvailable(game)) {
            if (result.isSuccess()) {
                resolveIxthianTech(game, result, false, publish);
            } else {
                resolveIxthianDestroy(game, result, false, publish);
            }
        } else {
            Player heartPlayer = HeartOfIxthService.getHeartOfIxthPlayer(game, true);
            String buttonID = heartPlayer.factionButtonChecker() + "resolveIxthian_" + result.getResult();
            buttonID += publish ? "_publish" : "";
            SupportedLanguage lang = Lang.forCorrectChannel(heartPlayer);
            Button good = Buttons.green(
                    buttonID, Msg.of("agenda.ixthian.getTechnology.button"), lang, TechEmojis.PropulsionTech);
            Button bad = Buttons.red(buttonID, Msg.of("agenda.ixthian.explode.button"), lang, MiscEmojis.DoubleBoom);

            List<Button> buttons = HeartOfIxthService.makeHeartOfIxthButtons(game, heartPlayer, good, bad, result);
            String rolled = HEADING_PREFIX_PATTERN
                    .matcher(resultMessage(game, result, false, lang))
                    .replaceFirst("");
            Msg msg = Msg.of("agenda.ixthian.heartOffer")
                    .with("result", Arg.raw(rolled))
                    .with("player", Arg.player(heartPlayer, PlayerForm.REPRESENTATION));
            MessageHelper.sendMessageToCorrectChannelWithButtons(heartPlayer, msg, buttons);

            if (game.isFowMode()) {
                MessageHelper.sendMessageToChannel(game.getMainGameChannel(), Msg.of("agenda.ixthian.deciding"), game);
            } else if (publish && partyChan != null) {
                MessageHelper.sendMessageToChannel(
                        partyChan,
                        Msg.of("agenda.ixthian.decidingWatchParty").with("game", Arg.raw(game.getName())),
                        SupportedLanguage.EN,
                        game);
            }
        }
    }

    @ButtonHandler("resolveIxthian")
    private void resolveIxthian(Game game, String buttonID) {
        boolean publish = buttonID.contains("_publish");
        boolean heart = buttonID.endsWith("_heart");
        int result = Integer.parseInt(buttonID.split("_")[1]);
        int threshold = getIxthianThreshold(game);
        Die res = DiceHelper.spoof(threshold, result);

        if (res.isSuccess() ^ heart) {
            resolveIxthianTech(game, res, heart, publish);
        } else {
            resolveIxthianDestroy(game, res, heart, publish);
        }
    }

    private void resolveIxthianTech(Game game, Die result, boolean usedHeart, boolean publish) {
        informGameAndWatchPartyAndExhaustHeart(game, result, usedHeart, publish);

        if (game.isFowMode()) {
            for (Player p : game.getRealPlayers()) {
                if (p.hasAbility("propagation")) {
                    offerPropagationTokens(game, p);
                } else {
                    MessageHelper.sendMessageToChannelWithButton(
                            p.getCorrectChannel(),
                            Texts.getBean()
                                    .render(Msg.of("agenda.ixthian.getTechnologies"), Lang.forCorrectChannel(p), game),
                            Buttons.GET_A_TECH);
                }
            }
            return;
        }

        if (Helper.getPlayerFromAbility(game, "propagation") != null) {
            offerPropagationTokens(game, Helper.getPlayerFromAbility(game, "propagation"));
        }
        MessageHelper.sendMessageToChannelWithButton(
                game.getMainGameChannel(),
                Texts.getBean().render(Msg.of("agenda.ixthian.getTechnologies"), Lang.of(game), game),
                Buttons.GET_A_TECH);
    }

    private void offerPropagationTokens(Game game, Player player) {
        List<Button> buttons = ButtonHelper.getGainCCButtons(player);
        MessageHelper.sendMessageToCorrectChannelWithButtons(
                player,
                Msg.of("agenda.ixthian.propagation")
                        .with("player", Arg.player(player, PlayerForm.REPRESENTATION))
                        .with("tokens", Arg.raw(player.getCCRepresentation())),
                buttons);
        game.setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation());
    }

    private void resolveIxthianDestroy(Game game, Die result, boolean usedHeart, boolean publish) {
        informGameAndWatchPartyAndExhaustHeart(game, result, usedHeart, publish);

        Tile tile = game.getMecatolTile();
        ButtonHelperTwilightsFallActionCards.sendDestroyButtonsForSpecificTileAndSurrounding(game, tile);
        Msg msg = Msg.of("agenda.ixthian.destroyUnits");
        if (game.isFowMode()) {
            for (Player p : game.getRealPlayers()) {
                MessageHelper.sendMessageToCorrectChannel(p, msg);
            }
            return;
        }
        MessageHelper.sendMessageToChannel(game.getMainGameChannel(), msg, game);
    }

    public void informGameAndWatchPartyAndExhaustHeart(Game game, Die result, boolean usedHeart, boolean publish) {
        if (usedHeart) {
            Player heartPlayer = HeartOfIxthService.getHeartOfIxthPlayer(game, true);
            HeartOfIxthService.exhaustHeartOfIxth(game, heartPlayer, !result.isSuccess());
        }

        String resultMsg = resultMessage(game, result, usedHeart, Lang.of(game));
        MessageHelper.sendMessageToChannel(game.getMainGameChannel(), resultMsg);
        TextChannel watchParty = watchPartyChannel(game);
        if (watchParty != null && !game.isFowMode() && publish) {
            String watchMsg = watchPartyMessage(game, result, usedHeart);
            MessageHelper.sendMessageToChannel(watchParty, watchMsg);
        }
    }
}
