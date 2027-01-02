package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.BreakthroughModel;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.model.RelicModel;
import ti4.model.TechnologyModel;
import ti4.model.UnitModel;
import ti4.service.emoji.LeaderEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.game.MonumentsService;
import ti4.service.leader.RefreshLeaderService;

@UtilityClass
class OvertimeAcd2ButtonHandler {

    @ButtonHandler("resolveOvertime")
    public static void resolveOvertime(Player player, Game game, ButtonInteractionEvent event) {
        if (player.getTg() < 3) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.overtimeAcd2.cannotAfford").withPlayer(player).build(game));
            event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
            return;
        }

        List<Button> buttons = getOvertimeButtons(game, player, 2);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.overtimeAcd2.nothingExhausted")
                            .withPlayer(player)
                            .build(game));
            event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
            return;
        }

        String spendMessage = Msg.of("ac.overtimeAcd2.spent")
                .withPlayer(player)
                .with("change", player.gainTG(-3))
                .build(game);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), spendMessage);
        sendOvertimeButtons(player, game, 2);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("resolveOvertimeStep2_")
    public static void resolveOvertimeStep2(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String payload = buttonID.replace("resolveOvertimeStep2_", "");
        String[] parts = payload.split("_", 3);
        if (parts.length < 3) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "overtime")),
                    game);
            ButtonHelper.deleteMessage(event);
            return;
        }

        int remaining;
        try {
            remaining = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "overtime")),
                    game);
            ButtonHelper.deleteMessage(event);
            return;
        }

        String readyItem = readyOvertimeComponent(player, game, parts[0], parts[2]);
        if (readyItem == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.overtimeAcd2.cannotReady").withPlayer(player).build(game));
            ButtonHelper.deleteMessage(event);
            return;
        }

        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.overtimeAcd2.readied")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("component", readyItem)
                        .build(game));
        ButtonHelper.deleteMessage(event);
        if (remaining > 1) {
            sendOvertimeButtons(player, game, remaining - 1);
        }
    }

    private static void sendOvertimeButtons(Player player, Game game, int remainingComponents) {
        List<Button> buttons = new ArrayList<>(getOvertimeButtons(game, player, remainingComponents));
        if (buttons.isEmpty()) {
            return;
        }
        buttons.add(Buttons.doneRedDeleteButtons(Lang.of(game)));

        String message = remainingComponents > 1
                ? Msg.of("ac.overtimeAcd2.chooseComponent")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game)
                : Msg.of("ac.overtimeAcd2.readyAnother")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game);
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
    }

    private static List<Button> getOvertimeButtons(Game game, Player player, int remainingComponents) {
        List<Button> buttons = new ArrayList<>();
        String prefix = "resolveOvertimeStep2_";

        for (String planet : player.getExhaustedPlanets()) {
            buttons.add(Buttons.green(
                    prefix + "planet_" + remainingComponents + "_" + planet,
                    Helper.getPlanetRepresentation(planet, game)));
        }

        for (String breakthrough : player.getBreakthroughIDs()) {
            if (player.isBreakthroughExhausted(breakthrough) && player.isBreakthroughUnlocked(breakthrough)) {
                BreakthroughModel breakthroughModel = Mapper.getBreakthrough(breakthrough);
                buttons.add(Buttons.blue(
                        prefix + "breakthrough_" + remainingComponents + "_" + breakthrough,
                        Msg.of("turn.ready.breakthroughNamed.button")
                                .with("name", Arg.model(ModelType.BREAKTHROUGH, breakthrough)),
                        game,
                        player.fogSafeEmoji()));
            }
        }

        for (Leader leader : player.getLeaders()) {
            if (leader.isExhausted()) {
                buttons.add(Buttons.gray(
                        prefix + "leader_" + remainingComponents + "_" + leader.getId(),
                        Msg.of("ac.overtimeAcd2.readyLeader.button")
                                .with("agent", Arg.yesNo(Constants.AGENT.equals(leader.getType())))
                                .with("name", Arg.model(ModelType.LEADER, leader.getId())),
                        game,
                        LeaderEmojis.getLeaderTypeEmoji(leader.getType())));
            }
        }

        for (String relic : player.getExhaustedRelics()) {
            RelicModel relicModel = Mapper.getRelic(relic);
            buttons.add(Buttons.red(
                    prefix + "relic_" + remainingComponents + "_" + relic,
                    Msg.of("turn.ready.relicNamed.button").with("name", Arg.model(ModelType.RELIC, relic)),
                    game));
        }

        for (String tech : player.getExhaustedTechs()) {
            TechnologyModel techModel = Mapper.getTech(tech);
            buttons.add(Buttons.green(
                    prefix + "tech_" + remainingComponents + "_" + tech,
                    Msg.of("ac.overtimeAcd2.readyTechnology.button")
                            .with("tech", Arg.model(ModelType.TECHNOLOGY, tech)),
                    game,
                    techModel.getCondensedReqsEmojis(true)));
        }

        for (String planet : player.getExhaustedPlanetsAbilities()) {
            PlanetModel planetModel = Mapper.getPlanet(planet);
            buttons.add(Buttons.blue(
                    prefix + "legendary_" + remainingComponents + "_" + planet,
                    Msg.of("turn.ready.abilityNamed.button").with("name", Arg.model(ModelType.PLANET, planet)),
                    game,
                    MiscEmojis.LegendaryPlanet));
        }

        for (UnitModel monument : MonumentsService.getExhaustedMonuments(game, player)) {
            buttons.add(Buttons.blue(
                    prefix + "monument_" + remainingComponents + "_" + monument.getId(),
                    Msg.of("turn.ready.monumentNamed.button").with("name", Arg.model(ModelType.UNIT, monument.getId())),
                    game));
        }

        return buttons;
    }

    private static String readyOvertimeComponent(Player player, Game game, String type, String componentId) {
        SupportedLanguage language = Lang.of(game);
        return switch (type) {
            case "planet" -> {
                if (!player.getExhaustedPlanets().remove(componentId)) {
                    yield null;
                }
                yield Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence(componentId, game);
            }
            case "breakthrough" -> {
                if (!player.isBreakthroughExhausted(componentId) || !player.isBreakthroughUnlocked(componentId)) {
                    yield null;
                }
                player.setBreakthroughExhausted(componentId, false);
                yield player.getBreakthroughModel(componentId).getNameRepresentation(language);
            }
            case "leader" -> {
                Leader leader = player.getLeaderByID(componentId).orElse(null);
                if (leader == null || !leader.isExhausted()) {
                    yield null;
                }
                RefreshLeaderService.refreshLeader(player, leader, game);
                yield leader.getLeaderModel()
                        .map(model -> model.getNameRepresentation(language))
                        .orElse(componentId);
            }
            case "relic" -> {
                if (!player.getExhaustedRelics().contains(componentId)) {
                    yield null;
                }
                player.removeExhaustedRelic(componentId);
                RelicModel relicModel = Mapper.getRelic(componentId);
                yield relicModel == null ? componentId : relicModel.getNameRepresentation(language);
            }
            case "tech" -> {
                if (!player.getExhaustedTechs().contains(componentId)) {
                    yield null;
                }
                player.refreshTech(componentId);
                TechnologyModel techModel = Mapper.getTech(componentId);
                yield techModel == null ? componentId : techModel.getNameRepresentation(language);
            }
            case "legendary" -> {
                if (!player.getExhaustedPlanetsAbilities().remove(componentId)) {
                    yield null;
                }
                PlanetModel planetModel = Mapper.getPlanet(componentId);
                yield planetModel == null ? componentId : planetModel.getLegendaryNameRepresentation(language);
            }
            case "monument" -> {
                if (!MonumentsService.readyMonument(game, player, componentId)) {
                    yield null;
                }
                UnitModel monument = Mapper.getUnit(componentId);
                yield monument == null
                        ? componentId
                        : Msg.of("planet.emelpar.monument")
                                .with("name", Arg.model(ModelType.UNIT, componentId))
                                .build(language);
            }
            default -> null;
        };
    }
}
