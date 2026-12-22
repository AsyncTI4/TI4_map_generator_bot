package ti4.service.breakthrough;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.AbilityModel;
import ti4.model.Mapper;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.FactionEmojis;

public final class DeepgloomService {

    public static void spendOneDebt(Game game, Player player, String ability) {
        String debtPool = "scheming".equals(ability) ? "scheming" : "stall tactics";
        List<Player> bts = game.getPlayersFromBreakthrough("yssarilbt");
        for (Player yss : bts) {
            if (yss.hasStoredValue("enableDeepgloomDebt")) {
                if (player.getDebtTokenCount(yss.getColor(), debtPool) > 0) {
                    player.removeDebtTokens(yss.getColor(), 1, debtPool);
                    int remaining = player.getDebtTokenCount(yss.getColor(), debtPool);

                    // Message to Player
                    String msg = Msg.of("faction.deepgloom.spent")
                            .withPlayer(yss, PlayerForm.REPRESENTATION_NO_PING)
                            .with("ability", Arg.model(ModelType.ABILITY, ability))
                            .with("remaining", remaining)
                            .build(player);
                    MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), msg);

                    // Message to Yssaril
                    String msg2 = Msg.of("faction.deepgloom.used")
                            .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                            .with("ability", Arg.model(ModelType.ABILITY, ability))
                            .with("remaining", remaining)
                            .build(yss);
                    MessageHelper.sendMessageToChannel(yss.getCardsInfoThread(), msg2);
                    return;
                }
            }
        }
    }

    @ButtonHandler("startYssarilbt")
    private static void startYssarilbt(Game game, Player player) {
        Button enableDisableDebt = player.hasStoredValue("enableDeepgloomDebt")
                ? Buttons.red(
                        "yssarilbtToggleDebt",
                        Msg.of("faction.disableDebt.button"),
                        Lang.of(game),
                        FactionEmojis.Yssaril)
                : Buttons.green(
                        "yssarilbtToggleDebt",
                        Msg.of("faction.enableDebt.button"),
                        Lang.of(game),
                        FactionEmojis.Yssaril);
        Button controlIndividually = Buttons.gray(
                "yssarilbtIndividualControl", Msg.of("faction.deepgloom.controlUsagePerPlayer.button"), Lang.of(game));
        Button revokeAll =
                Buttons.gray("yssarilbtRevokeAll", Msg.of("faction.revokeAllAccessDebtTokens.button"), Lang.of(game));

        List<Button> buttons = List.of(enableDisableDebt, controlIndividually, revokeAll);
        String debtMsg = Msg.of("faction.deepgloom.offer")
                .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                .with("stall", Arg.model(ModelType.ABILITY, "stall_tactics"))
                .with("scheming", Arg.model(ModelType.ABILITY, "scheming"))
                .build(player);
        MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), debtMsg, buttons);
    }

    @ButtonHandler("yssarilbtToggleDebt")
    private static void yssarilbtToggleDebt(ButtonInteractionEvent event, Game game, Player player) {
        boolean enable = !player.hasStoredValue("enableDeepgloomDebt");
        if (enable) {
            player.setStoredValue("enableDeepgloomDebt", "y");
            game.setDebtPoolIcon("Scheming", CardEmojis.ActionCard.emojiString());
            game.setDebtPoolIcon("Stall Tactics", CardEmojis.ActionCard.emojiString());
        } else {
            player.removeStoredValue("enableDeepgloomDebt");
        }

        String msg = Msg.of("faction.deepgloom.toggle")
                .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                .with("allow", Arg.yesNo(enable))
                .with("card", Arg.model(ModelType.BREAKTHROUGH, "yssarilbt"))
                .build(game);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);

        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("yssarilbtIndividualControl")
    private static void yssarilbtIndividual(ButtonInteractionEvent event, Game game, Player player) {
        List<Button> schemingButtons = getButtonsForAllowRevoke(game, player, "scheming");
        String schemingMsg = Msg.of("faction.deepgloom.individual")
                .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                .with("ability", Arg.model(ModelType.ABILITY, "scheming"))
                .build(player);
        MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), schemingMsg, schemingButtons);

        List<Button> stallButtons = getButtonsForAllowRevoke(game, player, "stall_tactics");
        String stallTactMsg = Msg.of("faction.deepgloom.individual")
                .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                .with("ability", Arg.model(ModelType.ABILITY, "stall_tactics"))
                .build(player);
        MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), stallTactMsg, stallButtons);

        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("yssarilbtRevokeAll")
    private static void yssarilbtRevokeAllAccess(ButtonInteractionEvent event, Game game, Player player) {
        List<Player> affected = new ArrayList<>();
        for (Player p2 : game.getPlayers().values()) {
            if (playerHasAccessToAbility(p2, "scheming") || playerHasAccessToAbility(p2, "stall_tactics"))
                affected.add(p2);
        }

        game.removeStoredValue("stalltacticsFactions");
        game.removeStoredValue("schemingFactions");
        player.removeStoredValue("enableDeepgloomDebt");

        String msg = Msg.of("faction.deepgloom.revoked")
                .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                .with("card", Arg.model(ModelType.BREAKTHROUGH, "yssarilbt"))
                .with("affected", Arg.choice(affected.isEmpty() ? "none" : "some"))
                .with(
                        "players",
                        String.join(
                                " ", affected.stream().map(Player::fogSafeEmoji).toList()))
                .build(game);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        ButtonHelper.deleteMessage(event);
    }

    public static boolean playerHasAccessToAbility(Player player, String ability) {
        if (!"scheming".equals(ability) && !"stall_tactics".equals(ability)) return false;
        return playerAllowedToUseAbilityUnlimited(player, ability)
                || playerAllowedToUseAbilityWithDebt(player, ability);
    }

    private static boolean playerAllowedToUseAbilityWithDebt(Player player, String ability) {
        String debtPool = "scheming".equals(ability) ? "scheming" : "stall tactics";
        List<Player> deepgloomPlayers = player.getGame().getPlayersFromBreakthrough("yssarilbt");
        for (Player yss : deepgloomPlayers) {
            if (yss.hasStoredValue("enableDeepgloomDebt")) {
                if (player.getDebtTokenCount(yss.getColor(), debtPool) > 0) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean playerAllowedToUseAbilityUnlimited(Player player, String ability) {
        String factions = switch (ability) {
            case "stall_tactics", "stalltactics" -> player.getGame().getStoredValue("stalltacticsFactions");
            case "scheming" -> player.getGame().getStoredValue("schemingFactions");
            default -> "";
        };
        return factions.contains(player.getFaction());
    }

    private static Msg accessLabel(String key, AbilityModel ability, String playerName) {
        return Msg.of(key)
                .with("ability", Arg.model(ModelType.ABILITY, ability.getAlias()))
                .with("player", Arg.raw(playerName));
    }

    private static List<Button> getButtonsForAllowRevoke(Game game, Player yssaril, String ability) {
        AbilityModel model = switch (ability) {
            case "scheming" -> Mapper.getAbility("scheming");
            case "stall_tactics", "stalltactics" -> Mapper.getAbility("stall_tactics");
            default -> null;
        };
        if (model == null) return List.of();

        String abilityPart = "scheming".equals(ability) ? "scheming" : "stalltactics";

        List<Button> buttons = new ArrayList<>();
        for (Player p2 : game.getRealPlayersExcludingThis(yssaril)) {
            String id = "yssarilbtStep2_" + abilityPart + "_" + p2.getFaction();
            String name = p2.getFogSafeDisplayName();
            if (playerAllowedToUseAbilityUnlimited(p2, ability)) {
                buttons.add(Buttons.red(
                        id,
                        accessLabel("faction.deepgloom.revoke.button", model, name),
                        Lang.of(game),
                        p2.fogSafeEmoji()));
            } else {
                buttons.add(Buttons.green(
                        id,
                        accessLabel("faction.deepgloom.allow.button", model, name),
                        Lang.of(game),
                        p2.fogSafeEmoji()));
            }
        }
        buttons.add(Buttons.doneDeleteButtons(Lang.of(game)));
        return buttons;
    }

    @ButtonHandler("yssarilbtStep2_")
    public static void yssarilbtStep2_(ButtonInteractionEvent event, Game game, Player yssaril, String buttonID) {
        String type = buttonID.split("_")[1];
        AbilityModel model = switch (type) {
            case "scheming" -> Mapper.getAbility("scheming");
            case "stalltactics" -> Mapper.getAbility("stall_tactics");
            default -> null;
        };
        if (model == null) return;

        String faction = buttonID.split("_")[2];
        String yssarilName = yssaril.getRepresentationNoPing();
        Player p2 = game.getPlayerFromColorOrFaction(faction);
        String p2Name = game.getPlayerFromColorOrFaction(faction).getFogSafeDisplayName();

        String key = type + "Factions";
        String factions = game.getStoredValue(key);

        boolean revoke = playerAllowedToUseAbilityUnlimited(p2, type);
        game.setStoredValue(key, revoke ? factions.replace(faction + "_", "") : factions + faction + "_");
        String msg = Msg.of("faction.deepgloom.access")
                .with("player", yssarilName)
                .with("allow", Arg.yesNo(!revoke))
                .with("ability", model.localizedName(Lang.of(game)))
                .with("target", p2Name)
                .build(game);
        MessageHelper.sendMessageToChannel(yssaril.getCorrectChannel(), msg);
        List<Button> buttons = getButtonsForAllowRevoke(game, yssaril, type);
        MessageHelper.editMessageButtons(event, buttons);
    }
}
