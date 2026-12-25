package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.FoWHelper;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.SecretObjectiveModel;
import ti4.service.info.KnownCardsService;
import ti4.service.info.KnownCardsService.KnownCardType;
import ti4.service.info.SecretObjectiveInfoService;

@UtilityClass
class BlackMarketIntelAcd2ButtonHandler {

    @ButtonHandler("resolveBlackMarketIntel")
    public static void resolveBlackMarketIntel(Player player, Game game, ButtonInteractionEvent event) {
        String so1 = game.drawSecretObjective(player.getUserID());
        String so2 = game.drawSecretObjective(player.getUserID());

        String publicMsg = player.getRepresentationNoPing()
                + " revealed and drew the top 2 cards of the secret objective deck using _Black Market Intel_: "
                + secretName(so1) + " and " + secretName(so2) + ".";
        MessageHelper.sendMessageToChannel(game.getActionsChannel(), publicMsg);

        SecretObjectiveInfoService.sendSecretObjectiveInfo(game, player);

        List<Player> eligiblePlayers = game.getRealPlayers().stream()
                .filter(p -> p != player && p.getSoScored() < 3)
                .toList();

        if (eligiblePlayers.isEmpty() || (so1 == null && so2 == null)) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    player.getRepresentationUnfogged()
                            + ", no eligible player found to receive a secret objective (all players have 3 or more scored secret objectives). You keep both.");
            ButtonHelper.deleteMessage(event);
            return;
        }

        List<String> drawnSecrets = Stream.of(so1, so2).filter(Objects::nonNull).toList();
        List<Button> buttons = getTargetButtons(player, eligiblePlayers, drawnSecrets);

        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentationUnfogged()
                        + ", choose a player with fewer than 3 scored secret objectives to give one of the drawn secret objectives to.",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("blackMarketIntelTarget_")
    public static void blackMarketIntelTarget(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        List<String> targetAndSecrets =
                List.of(buttonID.replace("blackMarketIntelTarget_", "").split("_"));
        Player target = game.getPlayerFromColorOrFaction(targetAndSecrets.getFirst());
        if (target == null) {
            MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), Msg.of("ac.effect.noRecipient"), game);
            ButtonHelper.deleteMessage(event);
            return;
        }

        List<Button> buttons = getSecretButtons(player, target, targetAndSecrets.subList(1, targetAndSecrets.size()));
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), Msg.of("ac.effect.noSecret"), game);
            ButtonHelper.deleteMessage(event);
            return;
        }

        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentationUnfogged() + ", choose which secret objective to give to "
                        + FoWHelper.identityOrColorIfCanSeeStats(game, target, player, target.getRepresentationNoPing())
                        + ".",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    static List<Button> getTargetButtons(Player player, List<Player> targets, List<String> drawnSecrets) {
        String drawnSecretNumbers = drawnSecrets.stream()
                .map(soID -> String.valueOf(player.getSecretsUnscored().get(soID)))
                .collect(Collectors.joining("_"));
        List<Button> buttons = new ArrayList<>();
        for (Player target : targets) {
            String buttonId = player.factionButtonChecker() + "blackMarketIntelTarget_" + target.getFaction() + "_"
                    + drawnSecretNumbers;
            buttons.add(FoWHelper.fogSafeTargetButton(buttonId, "blue", target, player));
        }
        return buttons;
    }

    static List<Button> getSecretButtons(Player player, Player target, List<String> drawnSecretNumbers) {
        List<Button> buttons = new ArrayList<>();
        for (Map.Entry<String, Integer> secret : player.getSecretsUnscored().entrySet()) {
            if (!drawnSecretNumbers.contains(String.valueOf(secret.getValue()))) continue;
            String soID = secret.getKey();
            SecretObjectiveModel soModel = Mapper.getSecretObjective(soID);
            String soName = soModel != null ? soModel.getName() : soID;
            String buttonId =
                    player.factionButtonChecker() + "blackMarketIntelGive_" + soID + "_" + target.getFaction();
            buttons.add(Buttons.blue(buttonId, soName));
        }
        return buttons;
    }

    private static String secretName(String soID) {
        if (soID == null) return "nothing (the deck is empty)";
        SecretObjectiveModel soModel = Mapper.getSecretObjective(soID);
        return "_" + (soModel != null ? soModel.getName() : soID) + "_";
    }

    @ButtonHandler("blackMarketIntelGive_")
    public static void blackMarketIntelGive(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String remainder = buttonID.replace("blackMarketIntelGive_", "");
        int lastUnderscore = remainder.lastIndexOf('_');
        if (lastUnderscore < 0) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        String soID = remainder.substring(0, lastUnderscore);
        String targetFaction = remainder.substring(lastUnderscore + 1);
        Player target = game.getPlayerFromColorOrFaction(targetFaction);

        if (target == null) {
            MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), Msg.of("ac.effect.noRecipient"), game);
            ButtonHelper.deleteMessage(event);
            return;
        }

        Integer soIdentifier = player.getSecretsUnscored().get(soID);
        if (soIdentifier == null) {
            MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), Msg.of("ac.effect.noSecret"), game);
            ButtonHelper.deleteMessage(event);
            return;
        }

        player.removeSecret(soIdentifier);
        target.setSecret(soID);
        KnownCardsService.recordCardPassed(
                player, target, KnownCardType.SECRET_OBJECTIVE, KnownCardsService.secretObjectiveName(soID));

        SecretObjectiveInfoService.sendSecretObjectiveInfo(game, player);
        SecretObjectiveInfoService.sendSecretObjectiveInfo(game, target);

        String publicGiveMsg = player.getRepresentationNoPing()
                + " gave a secret objective to "
                + FoWHelper.actorOrAnon(game, target, "another player")
                + " using _Black Market Intel_.";
        MessageHelper.sendMessageToChannel(game.getActionsChannel(), publicGiveMsg);

        if (!Objects.equals(player.getCardsInfoThread(), target.getCardsInfoThread())) {
            MessageHelper.sendMessageToChannel(
                    target.getCardsInfoThread(),
                    target.getRepresentationUnfogged()
                            + ", you received a secret objective from "
                            + FoWHelper.identityOrColorIfCanSeeStats(
                                    game, player, target, player.getRepresentationNoPing())
                            + " via _Black Market Intel_.");
        }

        ButtonHelper.deleteMessage(event);
    }
}
