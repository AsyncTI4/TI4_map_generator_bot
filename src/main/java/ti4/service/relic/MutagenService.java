package ti4.service.relic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.deep.DeepAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.oblivion.OblivionUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.stoneborn.StonebornLeadersHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.draft.FrankenDraft;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.FactionPool;
import ti4.helpers.Helper;
import ti4.helpers.RandomHelper;
import ti4.helpers.thundersedge.DSHelperBreakthroughs;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.FactionModel;
import ti4.model.LeaderModel;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;
import ti4.model.TechnologyModel;
import ti4.service.leader.UnlockLeaderService;
import ti4.service.tech.PlayerTechService;

@UtilityClass
public class MutagenService {

    private static final Set<String> MUTAGENS =
            Set.of("mutagenhazardous", "mutagenindustrial", "mutagencultural", "mutagenfrontier");
    private static final String OPTIONS_KEY = "mutagenOptions_";
    private static final String REMAINING_KEY = "mutagenRemaining_";
    private static final String FACTION_KEY = "mutagenFaction_";
    private static final String CHOOSE_MUTAGEN_OPTION = "chooseMutagenOption_";

    public static boolean isMutagen(String relicID) {
        return MUTAGENS.contains(relicID);
    }

    public static int getMutagenCount(Player player) {
        return (int) player.getRelics().stream().filter(MUTAGENS::contains).count();
    }

    public static void resolveMutagenPurge(
            ButtonInteractionEvent event, Game game, Player player, boolean volatileMutagenics) {
        if (!game.getStoredValue(REMAINING_KEY + player.getFaction()).isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("homebrew.mutagen.finishChoosing").withPlayer(player, PlayerForm.REPRESENTATION_NO_PING),
                    game);
            return;
        }
        game.removeStoredValue(OPTIONS_KEY + player.getFaction());
        game.removeStoredValue(REMAINING_KEY + player.getFaction());
        game.removeStoredValue(FACTION_KEY + player.getFaction());
        if (!volatileMutagenics && getMutagenCount(player) < 2) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("homebrew.mutagen.needTwoCards").withPlayer(player, PlayerForm.REPRESENTATION_NO_PING),
                    game);
            return;
        }
        if (volatileMutagenics && !player.hasRelic("volatile_mutagenics")) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("explore.doNotVolatileMutagenics").build(game));
            return;
        }

        List<String> options = drawMutagenOptions(game, player);
        FactionModel faction = Mapper.getFaction(game.getStoredValue(FACTION_KEY + player.getFaction()));
        if (faction == null) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("homebrew.mutagen.noUnusedFactions").withPlayer(player, PlayerForm.REPRESENTATION_NO_PING),
                    game);
            return;
        }

        if (!volatileMutagenics) {
            int purged = 0;
            for (String relicID : new ArrayList<>(player.getRelics())) {
                if (isMutagen(relicID)) {
                    player.removeRelic(relicID);
                    purged++;
                    if (purged == 2) {
                        break;
                    }
                }
            }
        }
        if (volatileMutagenics) {
            player.removeRelic("volatile_mutagenics");
            player.removeExhaustedRelic("volatile_mutagenics");
        }

        // Purging either kind of Mutagen is a single "purge 1 or more components" event.
        DSHelperBreakthroughs.doLanefirBtCheck(game, player);
        OblivionUnitHandler.doOblivionMechCheck(game, player);
        StonebornLeadersHandler.resolveTempusAfterNonActionCardComponentPurge(game, player);
        DeepAbilityHandler.offerEnergySiphon(player);

        if (options.isEmpty()) {
            game.removeStoredValue(FACTION_KEY + player.getFaction());
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    withDrawnFaction(
                            Msg.of("homebrew.mutagen.drewWithoutComponents"),
                            game,
                            player,
                            faction,
                            volatileMutagenics),
                    game);
            return;
        }
        int remaining = Math.min(volatileMutagenics ? 2 : 1, options.size());
        game.setStoredValue(OPTIONS_KEY + player.getFaction(), String.join(",", options));
        game.setStoredValue(REMAINING_KEY + player.getFaction(), Integer.toString(remaining));
        Msg message = withDrawnFaction(Msg.of("homebrew.mutagen.drew"), game, player, faction, volatileMutagenics)
                .with("count", remaining)
                .with("limited", Arg.yesNo(volatileMutagenics && remaining < 2));
        MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                player.getCorrectChannel(),
                message.build(game),
                getMutagenOptionEmbeds(options),
                getMutagenOptionButtons(player, options));
    }

    @ButtonHandler(CHOOSE_MUTAGEN_OPTION)
    public static void chooseMutagenOption(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String choice = buttonID.replace(CHOOSE_MUTAGEN_OPTION, "");
        List<String> options = new ArrayList<>(
                List.of(game.getStoredValue(OPTIONS_KEY + player.getFaction()).split(",")));
        int remaining;
        try {
            remaining = Integer.parseInt(game.getStoredValue(REMAINING_KEY + player.getFaction()));
        } catch (NumberFormatException e) {
            remaining = 0;
        }
        if (remaining < 1 || !options.remove(choice)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("homebrew.mutagen.componentUnavailable")
                            .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING),
                    game);
            return;
        }
        if (!isAvailable(game, player, choice)) {
            if (options.isEmpty()) {
                game.setStoredValue(OPTIONS_KEY + player.getFaction(), "");
                game.setStoredValue(REMAINING_KEY + player.getFaction(), "");
                game.removeStoredValue(FACTION_KEY + player.getFaction());
                ButtonHelper.deleteMessage(event);
            } else {
                game.setStoredValue(OPTIONS_KEY + player.getFaction(), String.join(",", options));
                MessageHelper.editMessageWithButtons(
                        event,
                        chooseMoreMessage(player, remaining).build(game),
                        getMutagenOptionButtons(player, options));
            }
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("homebrew.mutagen.componentUnavailable")
                            .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING),
                    game);
            return;
        }

        String[] choiceParts = choice.split("\\|", 2);
        if (choiceParts.length != 2) {
            return;
        }
        String type = choiceParts[0];
        String id = choiceParts[1];
        switch (type) {
            case "tech" -> {
                player.addFactionTech(id);
                PlayerTechService.addTech(event, game, player, id);
                MessageHelper.sendMessageToChannelWithEmbed(
                        event.getMessageChannel(),
                        Msg.of("homebrew.mutagen.gainedTechnology")
                                .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                                .build(game),
                        Mapper.getTech(id).getRepresentationEmbed());
            }
            case "agent" -> {
                player.addLeader(id);
                MessageHelper.sendMessageToChannelWithEmbed(
                        event.getMessageChannel(),
                        Msg.of("homebrew.mutagen.gainedAgent")
                                .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                                .build(game),
                        Mapper.getLeader(id).getRepresentationEmbed());
            }
            case "commander" -> {
                player.addLeader(id);
                game.addFakeCommander(id);
                UnlockLeaderService.unlockLeader(id, game, player);
            }
            default -> {
                return;
            }
        }

        remaining--;
        if (remaining == 0 || options.isEmpty()) {
            game.setStoredValue(OPTIONS_KEY + player.getFaction(), "");
            game.setStoredValue(REMAINING_KEY + player.getFaction(), "");
            game.removeStoredValue(FACTION_KEY + player.getFaction());
            ButtonHelper.deleteMessage(event);
            return;
        }
        game.setStoredValue(OPTIONS_KEY + player.getFaction(), String.join(",", options));
        game.setStoredValue(REMAINING_KEY + player.getFaction(), Integer.toString(remaining));
        MessageHelper.editMessageWithButtons(
                event, chooseMoreMessage(player, remaining).build(game), getMutagenOptionButtons(player, options));
    }

    private static Msg withDrawnFaction(
            Msg message, Game game, Player player, FactionModel faction, boolean volatileMutagenics) {
        return message.withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                .with("faction", faction.localizedName(Lang.of(game)))
                .with("source", volatileMutagenics ? "volatile" : "mutagens");
    }

    private static Msg chooseMoreMessage(Player player, int remaining) {
        return Msg.of("homebrew.mutagen.chooseMore")
                .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                .with("count", remaining);
    }

    private static List<String> drawMutagenOptions(Game game, Player player) {
        List<ComponentSource> configuredSources = null;
        if (game.getDraftSystemSettingsUnsafe() != null || game.getDraftSystemSettingsJson() != null) {
            configuredSources =
                    game.initializeDraftSystemSettings().getSourceSettings().getFactionSources();
        } else if (game.getMiltySettingsUnsafe() != null || game.getMiltyJson() != null) {
            configuredSources =
                    game.initializeMiltySettings().getSourceSettings().getFactionSources();
        }
        List<ComponentSource> draftSources = configuredSources;
        Set<ComponentSource> frankenSources = FrankenDraft.getEnabledFactionSources(game);
        List<FactionModel> factions = new ArrayList<>(Mapper.getFactionsValues().stream()
                .filter(faction -> frankenSources.contains(faction.getSource())
                        || (faction.getSource() == ComponentSource.twilights_fall && game.isTwilightsFallMode())
                        || (draftSources != null
                                ? draftSources.contains(faction.getSource())
                                : FactionPool.isInPool(game, faction.getSource())
                                        && (faction.getSource() != ComponentSource.pok || !game.isBaseGameMode())
                                        && (faction.getSource() != ComponentSource.thunders_edge
                                                || game.isThundersEdge())))
                .toList());
        factions.removeIf(faction -> game.getFactions().contains(faction.getAlias()));
        if (factions.isEmpty()) return List.of();
        Collections.shuffle(factions, RandomHelper.current());
        FactionModel faction = factions.getFirst();
        game.setStoredValue(FACTION_KEY + player.getFaction(), faction.getAlias());
        List<String> options = new ArrayList<>();
        faction.getFactionTech().stream()
                .filter(Mapper::isValidTech)
                .filter(techID -> {
                    TechnologyModel tech = Mapper.getTech(techID);
                    return tech.isFactionTech() && !tech.isUnitUpgrade() && isFactionTechAvailable(game, techID);
                })
                .distinct()
                .map(techID -> "tech|" + techID)
                .forEach(options::add);
        getEligibleLeaders(game, List.of(faction), "agent").stream()
                .map(id -> "agent|" + id)
                .forEach(options::add);
        getEligibleLeaders(game, List.of(faction), "commander").stream()
                .map(id -> "commander|" + id)
                .forEach(options::add);
        return options;
    }

    private static List<String> getEligibleLeaders(Game game, List<FactionModel> factions, String type) {
        return factions.stream()
                .filter(faction -> !game.getFactions().contains(faction.getAlias()))
                .flatMap(faction -> faction.getLeaders().stream())
                .filter(Mapper::isValidLeader)
                .filter(leaderID -> {
                    LeaderModel leader = Mapper.getLeader(leaderID);
                    return type.equalsIgnoreCase(leader.getType())
                            && !Constants.CALL_OF_THE_HAUNTED_LEADERS.contains(leaderID)
                            && Helper.getPlayerFromLeader(game, leaderID) == null
                            && !"unknown".equalsIgnoreCase(leader.getAbilityText())
                            && !game.getStoredValue("agent".equals(type) ? "fakeAgents" : "mercCommander")
                                    .contains(leaderID);
                })
                .distinct()
                .toList();
    }

    private static boolean isAvailable(Game game, Player player, String choice) {
        String[] choiceParts = choice.split("\\|", 2);
        if (choiceParts.length != 2) {
            return false;
        }
        String id = choiceParts[1];
        if ("tech".equals(choiceParts[0])) {
            return Mapper.isValidTech(id) && !player.hasTech(id) && isFactionTechAvailable(game, id);
        }
        if ("agent".equals(choiceParts[0]) || "commander".equals(choiceParts[0])) {
            return Mapper.isValidLeader(id) && Helper.getPlayerFromLeader(game, id) == null;
        }
        return false;
    }

    private static boolean isFactionTechAvailable(Game game, String techID) {
        return game.getRealPlayers().stream()
                .noneMatch(otherPlayer -> otherPlayer.hasTech(techID)
                        || otherPlayer.getFactionTechs().contains(techID));
    }

    private static List<Button> getMutagenOptionButtons(Player player, List<String> options) {
        return options.stream()
                .map(choice -> {
                    String[] choiceParts = choice.split("\\|", 2);
                    String id = choiceParts[1];
                    String name = "tech".equals(choiceParts[0])
                            ? Mapper.getTech(id).getName()
                            : Mapper.getLeader(id).getName();
                    return Buttons.green(player.factionButtonChecker() + CHOOSE_MUTAGEN_OPTION + choice, name);
                })
                .toList();
    }

    private static List<MessageEmbed> getMutagenOptionEmbeds(List<String> options) {
        return options.stream()
                .map(choice -> {
                    String[] choiceParts = choice.split("\\|", 2);
                    return "tech".equals(choiceParts[0])
                            ? Mapper.getTech(choiceParts[1]).getRepresentationEmbed()
                            : Mapper.getLeader(choiceParts[1]).getRepresentationEmbed();
                })
                .toList();
    }
}
