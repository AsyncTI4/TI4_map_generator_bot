package ti4.helpers;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.service.statistics.StatisticsOptInOutService;
import ti4.settings.users.UserSettingsManager;

@UtilityClass
public class PlayerTitleHelper {

    public static void offerEveryoneTitlePossibilities(Game game) {
        for (Player player : game.getRealAndEliminatedPlayers()) {
            String msg = Msg.of("common.playerTitle.invitation")
                    .withPlayer(player, PlayerForm.REPRESENTATION)
                    .build(game);
            List<Button> buttons = new ArrayList<>();
            // buttons.add(Buttons.green("bestowTitleStep1_Life Of The Table", "Life Of The Table"));
            buttons.add(Buttons.green("bestowTitleStep1_Fun To Be Around", titleLabel(game, "Fun To Be Around")));
            buttons.add(Buttons.green(
                    "bestowTitleStep1_Trustworthy To A Fault", titleLabel(game, "Trustworthy To A Fault")));
            buttons.add(Buttons.green(
                    "bestowTitleStep1_You Made The Game Better", titleLabel(game, "You Made The Game Better")));
            buttons.add(Buttons.green("bestowTitleStep1_A Kind Soul", titleLabel(game, "A Kind Soul")));
            buttons.add(Buttons.green("bestowTitleStep1_A Good Ally", titleLabel(game, "A Good Ally")));
            buttons.add(Buttons.green(
                    "bestowTitleStep1_A Mahact Puppet Master", titleLabel(game, "A Mahact Puppet Master")));
            buttons.add(Buttons.green("bestowTitleStep1_Intergalactic Bard", titleLabel(game, "Intergalactic Bard")));

            // buttons.add(Buttons.blue("bestowTitleStep1_Lightning Fast", "Lightning Fast"));
            buttons.add(Buttons.blue("bestowTitleStep1_Fortune Favored", titleLabel(game, "Fortune Favored")));
            buttons.add(
                    Buttons.blue("bestowTitleStep1_Possesses Cursed Dice", titleLabel(game, "Possesses Cursed Dice")));
            buttons.add(Buttons.blue("bestowTitleStep1_A Great Hollywooder", titleLabel(game, "A Great Hollywooder")));
            buttons.add(Buttons.blue("bestowTitleStep1_A Worthy Opponent", titleLabel(game, "A Worthy Opponent")));
            buttons.add(
                    Buttons.blue("bestowTitleStep1_A Brilliant Tactician", titleLabel(game, "A Brilliant Tactician")));
            // buttons.add(Buttons.blue("bestowTitleStep1_A Master Diplomat", "A Master Diplomat"));
            buttons.add(Buttons.blue("bestowTitleStep1_Hard To Kill", titleLabel(game, "Hard To Kill")));
            buttons.add(Buttons.blue("bestowTitleStep1_Shard Fumbler", titleLabel(game, "Shard Fumbler")));
            buttons.add(Buttons.blue("bestowTitleStep1_Rules Master", titleLabel(game, "Rules Master")));
            buttons.add(Buttons.blue("bestowTitleStep1_Loose Cannon", titleLabel(game, "Loose Cannon")));
            buttons.add(Buttons.gray("bestowTitleStep1_Observer", titleLabel(game, "Observer")));

            buttons.add(Buttons.red("bestowTitleStep1_A Sneaky One", titleLabel(game, "A Sneaky One")));
            buttons.add(Buttons.red("bestowTitleStep1_You Made Me Mad", titleLabel(game, "You Made Me Mad")));
            buttons.add(Buttons.red(
                    "bestowTitleStep1_A Vuil'Raith In Xxcha Clothing",
                    titleLabel(game, "A Vuil'Raith In Xxcha Clothing")));
            // buttons.add(Buttons.red("bestowTitleStep1_Space Risker", "Space Risker"));
            buttons.add(Buttons.red("bestowTitleStep1_A Warlord", titleLabel(game, "A Warlord")));
            buttons.add(Buttons.red("bestowTitleStep1_Word Breaker", titleLabel(game, "Word Breaker")));
            buttons.add(Buttons.red("bestowTitleStep1_One To Be Feared", titleLabel(game, "One To Be Feared")));
            // buttons.add(Buttons.red("bestowTitleStep1_Spice Bringer", "Spice Bringer"));

            MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), msg);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCardsInfoThread(),
                    Msg.of("common.playerTitle.titlesHere").build(game),
                    buttons);
            var userSettings = UserSettingsManager.get(player.getUserID());
            if (!userSettings.isHasIndicatedStatPreferences()) {
                buttons = StatisticsOptInOutService.getOptInButtons(game, player);
                msg = Msg.of("common.playerTitle.permission")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .build(game);
                MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), msg);
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        Msg.of("common.playerTitle.submitDecisionTheseButtons").build(game),
                        buttons);
            } else if (Lang.of(game).isEnglish()) {
                msg = Msg.of("common.playerTitle.statistics").build(game);
                MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), msg);
            }
        }
    }

    @ButtonHandler(value = "bestowTitleStep1_", save = false)
    public static void resolveBestowTitleStep1(
            Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String title = buttonID.split("_")[1];
        String msg = Msg.of("common.playerTitle.recipient")
                .withPlayer(player, PlayerForm.REPRESENTATION)
                .with("title", titleLabel(game, title))
                .build(game);
        List<Button> buttons = new ArrayList<>();
        for (Player player2 : game.getRealPlayersNDummies()) {
            if (player2 == player) {
                continue;
            }
            buttons.add(Buttons.green(
                    "bestowTitleStep2_" + title + "_" + player2.getFaction(),
                    player2.getFactionModel().getFactionName() + " (" + player2.getUserName() + ")"));
        }
        MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("bestowTitleStep2_")
    public static void resolveBestowTitleStep2(
            Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String title = buttonID.split("_")[1];
        String faction = buttonID.split("_")[2];
        Player p2 = game.getPlayerFromColorOrFaction(faction);
        String msg = Msg.of("common.playerTitle.received")
                .withPlayer(p2, PlayerForm.REPRESENTATION)
                .with("title", titleLabel(game, title))
                .build(game);
        String titles = game.getStoredValue("TitlesFor" + p2.getUserID());
        if (titles.isEmpty()) {
            game.setStoredValue("TitlesFor" + p2.getUserID(), title);
        } else {
            game.setStoredValue("TitlesFor" + p2.getUserID(), titles + "_" + title);
        }
        MessageHelper.sendMessageToChannel(
                player.getCardsInfoThread(),
                Msg.of("common.playerTitle.successfullyBestowedTitle").build(game));
        MessageHelper.sendMessageToChannel(p2.getCardsInfoThread(), msg);
        ButtonHelper.deleteMessage(event);
    }

    static String titleLabel(Game game, String title) {
        return titleLabel(Lang.of(game), title);
    }

    static String titleLabel(SupportedLanguage language, String title) {
        Msg label = switch (title) {
            case "Fun To Be Around" -> Msg.of("common.playerTitle.funBeAround.button");
            case "Trustworthy To A Fault" -> Msg.of("common.playerTitle.trustworthyFault.button");
            case "You Made The Game Better" -> Msg.of("common.playerTitle.madeGameBetter.button");
            case "A Kind Soul" -> Msg.of("common.playerTitle.kindSoul.button");
            case "A Good Ally" -> Msg.of("common.playerTitle.goodAlly.button");
            case "A Mahact Puppet Master" -> Msg.of("common.playerTitle.mahactPuppetMaster.button");
            case "Intergalactic Bard" -> Msg.of("common.playerTitle.intergalacticBard.button");
            case "Fortune Favored" -> Msg.of("common.playerTitle.fortuneFavored.button");
            case "Possesses Cursed Dice" -> Msg.of("common.playerTitle.possessesCursedDice.button");
            case "A Great Hollywooder" -> Msg.of("common.playerTitle.greatHollywooder.button");
            case "A Worthy Opponent" -> Msg.of("common.playerTitle.worthyOpponent.button");
            case "A Brilliant Tactician" -> Msg.of("common.playerTitle.brilliantTactician.button");
            case "Hard To Kill" -> Msg.of("common.playerTitle.hardKill.button");
            case "Shard Fumbler" -> Msg.of("common.playerTitle.shardFumbler.button");
            case "Rules Master" -> Msg.of("common.playerTitle.rulesMaster.button");
            case "Loose Cannon" -> Msg.of("common.playerTitle.looseCannon.button");
            case "A Sneaky One" -> Msg.of("common.playerTitle.sneakyOne.button");
            case "You Made Me Mad" -> Msg.of("common.playerTitle.madeMeMad.button");
            case "A Vuil'Raith In Xxcha Clothing" -> Msg.of("common.playerTitle.vuilRaithXxchaClothing.button");
            case "A Warlord" -> Msg.of("common.playerTitle.warlord.button");
            case "Word Breaker" -> Msg.of("common.playerTitle.wordBreaker.button");
            case "One To Be Feared" -> Msg.of("common.playerTitle.oneBeFeared.button");
            case "Observer" -> Msg.of("common.playerTitle.observer.button");
            case "Life Of The Table" -> Msg.of("common.playerTitle.lifeOfTable");
            case "Lightning Fast" -> Msg.of("common.playerTitle.lightningFast");
            case "A Master Diplomat" -> Msg.of("common.playerTitle.masterDiplomat");
            case "Space Risker" -> Msg.of("common.playerTitle.spaceRisker");
            case "Spice Bringer" -> Msg.of("common.playerTitle.spiceBringer");
            default -> null;
        };
        return label == null ? title : label.build(language);
    }
}
