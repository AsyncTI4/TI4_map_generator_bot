package ti4.service.breakthrough;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.helpers.RegexHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.LeaderModel;
import ti4.model.Mapper;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.emoji.TI4Emoji;
import ti4.service.leader.RefreshLeaderService;
import ti4.service.regex.RegexService;

@UtilityClass
public class ThundersParadoxService {

    private String paradoxRep(Game game) {
        return Mapper.getBreakthrough("nomadbt").getNameRepresentation(Lang.of(game));
    }

    static Msg agentLabel(String action, String name) {
        return Msg.of("faction.thundersParadox.agent.button")
                .with("action", action)
                .with("name", name);
    }

    @ButtonHandler("startThundersParadox")
    private void startThundersParadox(ButtonInteractionEvent event, Game game, Player player) {
        if (player.hasUnlockedBreakthrough("nomadbt")) {
            List<Button> buttons = new ArrayList<>();
            String buttonPrefix = player.factionButtonChecker() + "useThundersParadox_step2_";
            for (Leader leader : player.getLeaders()) {
                if (leader.isExhausted() || !"agent".equals(leader.getType())) continue;

                String id = buttonPrefix + leader.getId();
                String name = leader.getLeaderModel().map(LeaderModel::getName).orElse(leader.getId());
                TI4Emoji emoji =
                        leader.getLeaderModel().map(LeaderModel::getLeaderEmoji).orElse(null);
                buttons.add(Buttons.blue(id, agentLabel("exhaust", name), Lang.of(game), emoji));
            }
            if (player.hasRelicReady("titanprototype"))
                buttons.add(Buttons.blue(
                        buttonPrefix + "titanprototype",
                        agentLabel("exhaust", "JR-XS455-O"),
                        Lang.of(game),
                        ExploreEmojis.Relic));
            if (player.hasRelicReady("absol_jr"))
                buttons.add(Buttons.blue(
                        buttonPrefix + "absol_jr",
                        agentLabel("exhaust", "JR-XS455-O"),
                        Lang.of(game),
                        ExploreEmojis.Relic));

            MessageHelper.sendMessageToChannelWithEmbed(
                    player.getCorrectChannel(),
                    null,
                    player.getBreakthroughModel("nomadbt").getRepresentationEmbed(false, Lang.of(player)));
            String message = Msg.of("faction.thundersParadox.using")
                    .withPlayer(player)
                    .with("name", paradoxRep(game))
                    .build(game);
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);

        } else {
            Player nomad = Helper.getPlayerFromUnlockedBreakthrough(game, "nomadbt");
            if (nomad != null) {
                String msg = Msg.of("faction.thundersParadox.request")
                        .with("nomad", Arg.player(nomad, PlayerForm.REPRESENTATION))
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("name", paradoxRep(game))
                        .build(nomad);
                MessageHelper.sendMessageToChannel(nomad.getCorrectChannel(), msg);
            }
        }
    }

    @ButtonHandler("useThundersParadox_step2_")
    private void useThundersParadoxStep2(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex = "useThundersParadox_step2_" + RegexHelper.agentRegex(game);
        RegexService.runMatcher(regex, buttonID, matcher -> {
            String leaderID = matcher.group("agent");

            String agent = "";
            if (player.hasUnexhaustedLeader(leaderID)) {
                Optional<Leader> leader = player.getLeaderByID(leaderID);
                Optional<LeaderModel> model = leader.flatMap(Leader::getLeaderModel);
                leader.ifPresent(l -> l.setExhausted(true));
                agent = model.map(agentModel -> agentModel.getNameRepresentation(Lang.of(game)))
                        .orElse("");
            } else if (player.hasRelicReady(leaderID)) {
                player.addExhaustedRelic(leaderID);
                agent = ExploreEmojis.Relic + " " + Mapper.getRelic(leaderID).localizedName(Lang.of(game));
            }
            String message = Msg.of("faction.thundersParadox.exhausted")
                    .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                    .with("agent", agent)
                    .with("found", Arg.yesNo(!agent.isEmpty()))
                    .build(game);
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);

            String msg2 = Msg.of("faction.thundersParadox.choosePlayer")
                    .withPlayer(player)
                    .build(game);
            List<Button> buttons = new ArrayList<>();
            String buttonPrefix = player.factionButtonChecker() + "useThundersParadox_step3_";
            for (Player p : game.getRealPlayers()) {
                boolean found = false;
                for (Leader l : p.getLeaders()) {
                    if ("agent".equals(l.getType())) {
                        found = true;
                        break;
                    }
                }
                if (found
                        || p.getExhaustedRelics().contains("titanprototype")
                        || p.getExhaustedRelics().contains("absol_jr"))
                    buttons.add(Buttons.green(buttonPrefix + p.getFaction(), null, p.fogSafeEmoji()));
            }
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg2, buttons);
            ButtonHelper.deleteMessage(event);
        });
    }

    @ButtonHandler("useThundersParadox_step3_")
    private void useThundersParadoxStep3(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex = "useThundersParadox_step3_" + RegexHelper.factionRegex(game);
        RegexService.runMatcher(regex, buttonID, matcher -> {
            Player p2 = game.getPlayerFromColorOrFaction(matcher.group("faction"));
            if (p2 != null) {
                String message = Msg.of("faction.thundersParadox.chooseAgent")
                        .withPlayer(player)
                        .with("target", Arg.player(p2, PlayerForm.REPRESENTATION_NO_PING))
                        .build(game);

                List<Button> buttons = new ArrayList<>();
                String buttonPrefix =
                        player.factionButtonChecker() + "useThundersParadox_step4_" + p2.getFaction() + "_";
                for (Leader leader : p2.getLeaders()) {
                    if (!leader.isExhausted() || !"agent".equals(leader.getType())) continue;

                    String id = buttonPrefix + leader.getId();
                    String name =
                            leader.getLeaderModel().map(LeaderModel::getName).orElse(leader.getId());
                    TI4Emoji emoji = leader.getLeaderModel()
                            .map(LeaderModel::getLeaderEmoji)
                            .orElse(null);
                    buttons.add(Buttons.blue(id, agentLabel("ready", name), Lang.of(game), emoji));
                }
                if (p2.getExhaustedRelics().contains("titanprototype"))
                    buttons.add(Buttons.blue(
                            buttonPrefix + "titanprototype",
                            agentLabel("ready", "JR-XS455-O"),
                            Lang.of(game),
                            ExploreEmojis.Relic));
                if (p2.getExhaustedRelics().contains("absol_jr"))
                    buttons.add(Buttons.blue(
                            buttonPrefix + "absol_jr",
                            agentLabel("ready", "JR-XS455-O"),
                            Lang.of(game),
                            ExploreEmojis.Relic));

                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
                ButtonHelper.deleteMessage(event);
            }
        });
    }

    @ButtonHandler("useThundersParadox_step4_")
    private void useThundersParadoxStep4(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex =
                "useThundersParadox_step4_" + RegexHelper.factionRegex(game) + "_" + RegexHelper.agentRegex(game);
        RegexService.runMatcher(regex, buttonID, matcher -> {
            Player p2 = game.getPlayerFromColorOrFaction(matcher.group("faction"));
            String leaderID = matcher.group("agent");

            if (p2 != null) {
                String agent = "";
                if (p2.hasLeader(leaderID)
                        && p2.getLeader(leaderID).map(Leader::isExhausted).orElse(true)) {
                    Optional<Leader> leader = p2.getLeaderByID(leaderID);
                    Optional<LeaderModel> model = leader.flatMap(Leader::getLeaderModel);
                    leader.ifPresent(l -> RefreshLeaderService.refreshLeader(p2, l, game));
                    agent = model.map(agentModel -> agentModel.getNameRepresentation(Lang.of(game)))
                            .orElse("");

                } else if (p2.hasRelic(leaderID) && p2.getExhaustedRelics().contains(leaderID)) {
                    p2.removeExhaustedRelic(leaderID);
                    agent = ExploreEmojis.Relic + " "
                            + Mapper.getRelic(leaderID).localizedName(Lang.of(game));
                }
                String message = Msg.of("faction.thundersParadox.readied")
                        .withPlayer(p2)
                        .with("agent", agent)
                        .with("name", paradoxRep(game))
                        .build(game);
                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
                ButtonHelper.deleteMessage(event);
            }
        });
    }
}
