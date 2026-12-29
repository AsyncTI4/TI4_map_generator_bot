package ti4.discord.interactions.buttons.handlers.faction.thundersedge.firmament;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising.DeepOrderHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.draft.DraftCategory;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ComponentActionHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.FactionModel;
import ti4.model.GenericCardModel;
import ti4.model.Mapper;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.UnitEmojis;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.leader.HeroUnlockCheckService;
import ti4.service.planet.AddPlanetService;

@UtilityClass
public class PuppetsOfTheBladeService {

    @ButtonHandler("componentActionRes_ability_puppetsoftheblade") // puppets of the blade
    private static void convertFactionToObsidian(ButtonInteractionEvent event, Game game, Player player) {
        if (!player.hasAbility("puppetsoftheblade")) return;

        // ABILITY: Puppets of the Blade [puppetsoftheblade]
        // If you have at least 1 plot card in your play area: ACTION
        //  - Your faction sheet, your leaders, and your faction's promissory note are purged
        //    from the game. Then, gain all of the faction components for 'The Obsidian'

        // ABILITY: The Blade's Orchestra [bladesorchestra]
        // When this faction comes into play:
        //  - flip your home system, double sided faction components, and all of your in-play plot cards.
        //    Then, ready Cronos Hollow and Tallin Hollow if you control them."

        // Update faction stuff
        flipFactionToObsidian(game, player);
        DeepOrderHandler.flipForObsidianInPlay(game);

        // Announce Plots
        SupportedLanguage language = Lang.of(game);
        String factionName = player.getRepresentationNoPing();
        StringBuilder plotInfo = new StringBuilder(Msg.of("faction.puppets.plotsRevealed")
                .with("player", factionName)
                .build(language));
        Map<Player, List<GenericCardModel>> puppetedPlots = new HashMap<>();
        for (String plotID : player.getPlotCards().keySet()) {
            GenericCardModel plot = Mapper.getPlot(plotID);
            plotInfo.append('\n').append(plot.getRepresentation(language));

            List<String> puppetedFactions = player.getPuppetedFactionsForPlot(plotID);
            if (puppetedFactions != null && !puppetedFactions.isEmpty()) {
                StringBuilder factions = new StringBuilder();
                for (String faction : puppetedFactions) {
                    Player p2 = game.getPlayerFromColorOrFaction(faction);
                    if (p2 != null) {
                        factions.append(p2.fogSafeEmoji()).append(' ');
                        puppetedPlots
                                .computeIfAbsent(p2, k -> new ArrayList<>())
                                .add(plot);
                    }
                }
                plotInfo.append('\n')
                        .append(Msg.of("faction.puppets.puppetedFor")
                                .with("plot", plot.localizedName(language))
                                .with("factions", factions.toString())
                                .build(language));
            }
        }
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), plotInfo.toString());

        for (Entry<Player, List<GenericCardModel>> entry : puppetedPlots.entrySet()) {
            Player puppet = entry.getKey();
            String plotNames = entry.getValue().stream()
                    .map(plot -> plot.localizedName(language))
                    .collect(Collectors.joining(", "));
            MessageHelper.sendMessageToChannel(
                    puppet.getCorrectChannel(),
                    Msg.of("faction.puppets.revealedToPuppet")
                            .withPlayer(puppet)
                            .with("faction", factionName)
                            .with("plots", plotNames)
                            .build(language));
        }

        // Serve relevant plot automation on reveal
        for (String plotID : player.getPlotCards().keySet()) {
            List<String> puppetedFactions = player.getPuppetedFactionsForPlot(plotID);
            if (puppetedFactions != null && !puppetedFactions.isEmpty()) {
                List<Player> puppets = new ArrayList<>();
                for (String faction : puppetedFactions) puppets.add(game.getPlayerFromColorOrFaction(faction));

                PlotCardsService.offerWhenRevealedEffect(player, plotID, puppets);
            }
        }

        // Overrode the componentAction, so serve the end of turn buttons manually
        ButtonHelper.deleteMessage(event);
        ComponentActionHelper.serveNextComponentActionButtons(event, game, player);
    }

    private static void flipFactionToObsidian(Game game, Player player) {
        List<String> outputStrings = new ArrayList<>(flipFirmamentComponentsToObsidianComponents(game, player));
        String msg = Msg.of("faction.puppets.componentsUpdated")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game)
                + "\n> " + String.join("\n> ", outputStrings);

        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        resolveFirmamentMechFlip(game, player);
    }

    private static List<String> flipFirmamentComponentsToObsidianComponents(Game game, Player player) {
        List<String> output = new ArrayList<>();
        output.add(flipFirmamentHomeSystem(player));
        output.addAll(flipFirmamentFactionTechs(player));
        output.addAll(flipFrankenFirmamentAbilities(player));
        output.addAll(flipFirmamentLeaders(player));
        output.add(flipFirmamentMech(player));
        output.add(flipFirmamentFlagship(player));
        output.add(flipFirmamentPromissoryNote(player));
        output.add(flipFirmamentBreakthrough(player));
        output.add(flipFirmamentMonument(game, player));

        if (!game.isFrankenGame()) {
            output.addAll(replaceFirmamentMetadata(game, player));
        }

        return output.stream().filter(Objects::nonNull).toList();
    }

    @Nullable
    private static String flipFirmamentHomeSystem(Player player) {
        Tile oldHome = player.getHomeSystemTile();
        if (oldHome == null) return null;
        if (!"96a".equals(oldHome.getTileID())) return null;
        Game game = player.getGame();
        // Replace the home system
        Tile newHome = new Tile("96b", oldHome.getPosition(), oldHome.getSpaceUnitHolder());
        newHome.inheritFogData(oldHome);

        // Move stuff on cronos to cronos hollow
        Planet cronos = oldHome.getUnitHolderFromPlanet("cronos");
        Planet cronosH = newHome.getUnitHolderFromPlanet("cronoshollow");
        cronosH.inheritEverythingFrom(cronos);

        // Move stuff on tallin to tallin hollow
        Planet tallin = oldHome.getUnitHolderFromPlanet("tallin");
        Planet tallinH = newHome.getUnitHolderFromPlanet("tallinhollow");
        tallinH.inheritEverythingFrom(tallin);

        player.removePlanet("cronos");
        player.removePlanet("tallin");
        player.addPlanet("cronoshollow");
        player.addPlanet("tallinhollow");
        game.removeTile(oldHome.getPosition());
        game.setTile(newHome);
        player.setHomeSystemPosition(newHome.getPosition());
        replaceAppliedFrankenItemAliases(player, DraftCategory.HOMESYSTEM, "firmament", "obsidian");

        return Msg.of("faction.puppets.homeSystemReplaced").build(player);
    }

    private static List<String> flipFirmamentFactionTechs(Player player) {
        List<String> outputs = new ArrayList<>();
        Map<String, String> techs = new HashMap<>();
        techs.put("planesplitter-firm", "planesplitter-obs");
        techs.put("parasite-firm", "parasite-obs");
        for (Entry<String, String> e : techs.entrySet()) {
            String oldTech = e.getKey();
            String newTech = e.getValue();

            if (player.getFactionTechs().contains(oldTech)) {
                player.removeFactionTech(oldTech);
                player.addFactionTech(newTech);
                replaceAppliedFrankenItemAliases(player, DraftCategory.TECH, oldTech, newTech);
                outputs.add(flippedText(player, ModelType.TECHNOLOGY, oldTech, newTech));
            }
            if (player.hasTech(oldTech)) {
                player.removeTech(oldTech);
                player.addTech(newTech);
            }
            if (!player.getGame().isFrankenGame()) {
                for (Player p2 : player.getGame().getRealPlayers()) {
                    if (p2 == player) {
                        continue;
                    }
                    if (p2.hasTech(oldTech)) {
                        p2.removeTech(oldTech);
                        p2.addTech(newTech);
                    }
                }
            }
        }
        return outputs;
    }

    private static List<String> flipFrankenFirmamentAbilities(Player player) {
        if (!player.getGame().isFrankenGame()) return List.of();

        List<String> outputs = new ArrayList<>();
        outputs.add(flipFirmamentAbility(player, "plotsplots", "marionettes"));
        outputs.add(flipFirmamentAbility(player, "puppetsoftheblade", "bladesorchestra"));
        return outputs.stream().filter(Objects::nonNull).toList();
    }

    @Nullable
    private static String flipFirmamentAbility(Player player, String oldAbility, String newAbility) {
        if (!player.hasAbility(oldAbility)) return null;

        player.removeAbility(oldAbility);
        player.addAbility(newAbility);
        replaceAppliedFrankenItemAliases(player, DraftCategory.ABILITY, oldAbility, newAbility);
        return flippedText(player, ModelType.ABILITY, oldAbility, newAbility);
    }

    private static String flippedText(Player player, ModelType type, String oldId, String newId) {
        return Msg.of("faction.puppets.flipped")
                .with("before", Arg.model(type, oldId))
                .with("after", Arg.model(type, newId))
                .build(player);
    }

    private static String flippedUnitText(Player player, UnitEmojis unitEmoji, String oldId, String newId) {
        return Msg.of("faction.puppets.flippedUnit")
                .with("emojis", FactionEmojis.Firma_Obs + " " + unitEmoji)
                .with("before", Arg.model(ModelType.UNIT, oldId))
                .with("after", Arg.model(ModelType.UNIT, newId))
                .build(player);
    }

    private static List<String> flipFirmamentLeaders(Player player) {
        List<String> output = new ArrayList<>();
        if (player.getGame().isFrankenGame()
                ? player.hasLeader("firmamentagent")
                : player.getLeaderByID("firmamentagent").isPresent()) {
            Leader oldLeader = player.getGame().isFrankenGame()
                    ? player.unsafeGetLeader("firmamentagent")
                    : player.getLeaderByID("firmamentagent").orElse(null);
            player.removeLeader(oldLeader);
            Leader newLeader = new Leader("obsidianagent");
            player.addLeader(newLeader);
            replaceAppliedFrankenItemAliases(player, DraftCategory.AGENT, "firmamentagent", "obsidianagent");
            output.add(flippedText(player, ModelType.LEADER, "firmamentagent", "obsidianagent"));
        }
        player.getLeaderByID("firmamentcommander").ifPresent(oldLeader -> {
            player.removeLeader(oldLeader);
            Leader newLeader = new Leader("obsidiancommander");
            player.addLeader(newLeader);
            CommanderUnlockCheckService.checkPlayer(player, "obsidian");
            replaceAppliedFrankenItemAliases(
                    player, DraftCategory.COMMANDER, "firmamentcommander", "obsidiancommander");
            output.add(flippedText(player, ModelType.LEADER, "firmamentcommander", "obsidiancommander"));
        });
        boolean frankenHero = player.getStoredList("appliedFrankenItems").contains("HERO:firmamenthero");
        boolean shouldFlipHero = !player.getGame().isFrankenGame() || frankenHero || player.hasLeader("firmamenthero");
        if (shouldFlipHero) {
            player.getLeaderByID("firmamenthero").ifPresent(player::removeLeader);
            player.addLeader("obsidianhero");
            HeroUnlockCheckService.checkIfHeroUnlocked(player.getGame(), player);
            if (frankenHero) {
                replaceAppliedFrankenItemAliases(player, DraftCategory.HERO, "firmamenthero", "obsidianhero");
            }
            output.add(flippedText(player, ModelType.LEADER, "firmamenthero", "obsidianhero"));
        }
        return output;
    }

    @Nullable
    private static String flipFirmamentMech(Player player) {
        if (!player.hasUnit("firmament_mech")) return null;
        player.removeOwnedUnitByID("firmament_mech");
        player.addOwnedUnitByID("obsidian_mech");
        replaceAppliedFrankenItemAliases(player, DraftCategory.MECH, "firmament_mech", "obsidian_mech");
        return flippedUnitText(player, UnitEmojis.mech, "firmament_mech", "obsidian_mech");
    }

    @Nullable
    private static String flipFirmamentFlagship(Player player) {
        if (!player.hasUnit("firmament_flagship")) return null;
        player.removeOwnedUnitByID("firmament_flagship");
        player.addOwnedUnitByID("obsidian_flagship");
        replaceAppliedFrankenItemAliases(player, DraftCategory.FLAGSHIP, "firmament_flagship", "obsidian_flagship");
        return flippedUnitText(player, UnitEmojis.flagship, "firmament_flagship", "obsidian_flagship");
    }

    @Nullable
    private static String flipFirmamentMonument(Game game, Player player) {
        if (!game.isMonumentsMode() || !player.hasUnit("firmament_monument")) return null;
        player.removeOwnedUnitByID("firmament_monument");
        player.addOwnedUnitByID("obsidian_monument");
        replaceAppliedFrankenItemAliases(player, DraftCategory.MONUMENT, "firmament_monument", "obsidian_monument");
        return Msg.of("homebrew.monuments.firmamentFlipped").build(game);
    }

    @Nullable
    private static String flipFirmamentPromissoryNote(Player player) {
        if (player.getGame().isFrankenGame()) return null;
        // Black Ops is automated by removing it from the list of notes owned,
        // which makes it annoying to resolve in franken.
        boolean modelOwnsPN = player.getFactionModel().getPromissoryNotes().contains("blackops");
        boolean frankenPN = player.getStoredList("appliedFrankenItems").contains("PN:blackops");
        if (!modelOwnsPN && !frankenPN) return null;

        boolean stillHas = player.getPromissoryNotesOwned().contains("blackops");
        player.removePromissoryNote("blackops");
        player.removeOwnedPromissoryNoteByID("blackops");
        player.setPromissoryNote("malevolency");
        player.addOwnedPromissoryNoteByID("malevolency");

        if (stillHas) {
            return flippedText(player, ModelType.PROMISSORY_NOTE, "blackops", "malevolency");
        }
        return Msg.of("faction.puppets.gainedNote")
                .with("note", Arg.model(ModelType.PROMISSORY_NOTE, "malevolency"))
                .build(player);
    }

    @Nullable
    private static String flipFirmamentBreakthrough(Player player) {
        if (!player.hasBreakthrough("firmamentbt")) return null;
        if (!player.changeBreakthrough("firmamentbt", "obsidianbt")) return null;
        replaceAppliedFrankenItemAliases(player, DraftCategory.BREAKTHROUGH, "firmamentbt", "obsidianbt");
        return flippedText(player, ModelType.BREAKTHROUGH, "firmamentbt", "obsidianbt");
    }

    private static void resolveFirmamentMechFlip(Game game, Player player) {
        if (!player.hasUnit("obsidian_mech")) return;
        List<String> planetNames = new ArrayList<>();
        for (String planet : game.getPlanetsPlayerIsCoexistingOn(player)) {
            UnitHolder uH = game.getUnitHolderFromPlanet(planet);
            if (uH != null && uH.getUnitCount(UnitType.Mech, player) > 0) {
                planetNames.add(Helper.getPlanetRepresentation(planet, game));
                AddPlanetService.addPlanet(player, planet, game);
            }
        }

        if (!planetNames.isEmpty()) {
            String msg = Msg.of("faction.puppets.planetsTaken")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .with("count", planetNames.size())
                            .with("mech", Arg.model(ModelType.UNIT, "obsidian_mech"))
                            .build(game)
                    + "\n> " + String.join("\n> ", planetNames);
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        }
    }

    private static List<String> replaceFirmamentMetadata(Game game, Player player) {
        // we do not want to update meta things in franken, because the faction name is not changing
        if (game.isFrankenGame()) return null;
        List<String> outputs = new ArrayList<>();

        // Replace faction sheet stuff
        FactionModel obsidian = Mapper.getFaction("obsidian");
        player.setFaction("obsidian");
        player.setFactionEmoji(null);
        player.setCommoditiesBase(obsidian.getCommodities());
        FactionModel firmament = Mapper.getFaction("firmament");
        for (String ability : firmament.getAbilities()) {
            player.removeAbility(ability);
        }
        for (String ability : obsidian.getAbilities()) {
            player.addAbility(ability);
        }
        outputs.add(Msg.of("faction.puppets.sheetUpdated")
                .with("faction", Arg.model(ModelType.FACTION, "obsidian"))
                .build(game));

        // Replace laws and stuff
        outputs.add(replaceLaws(game, "firmament", "obsidian"));

        // Replace stored value map data
        outputs.add(replaceStoredValues(game, "firmament", "obsidian"));

        return outputs;
    }

    @Nullable
    private static String replaceLaws(Game game, String oldFaction, String newFaction) {
        List<String> laws = new ArrayList<>(game.getLawsInfo().keySet());
        List<String> updated = new ArrayList<>();
        for (String law : laws) {
            if (game.getLawsInfo().get(law).equalsIgnoreCase(oldFaction)) {
                game.reviseLaw(game.getLaws().get(law), newFaction);
                updated.add(Mapper.getAgenda(law).localizedName(Lang.of(game)));
            }
        }
        if (updated.isEmpty()) return null;

        return Msg.of("faction.puppets.lawsUpdated")
                .with("laws", String.join(", ", updated))
                .build(game);
    }

    private static String replaceStoredValues(Game game, String oldAlias, String newAlias) {
        Map<String, String> storedValues = new HashMap<>(game.getStoredValueMap());

        List<String> legitKeyFormats = new ArrayList<>();
        legitKeyFormats.add("$<f>^"); // standalone faction name
        legitKeyFormats.add("<f>_");
        legitKeyFormats.add("_<f>");
        legitKeyFormats.add("<f>*"); // fin's queue system
        legitKeyFormats.add("For<f>"); // ccs, futuremessages, etc
        legitKeyFormats.add(" <f>");
        legitKeyFormats.add("<f>graviton");
        legitKeyFormats.add("<f>graviton");
        legitKeyFormats.add("<f>planetsExplored");
        legitKeyFormats.add("<f>queued");
        legitKeyFormats.add("<f>latest");
        legitKeyFormats.add("LookedAt<f>");
        for (int x : game.getSCList()) legitKeyFormats.add("Count" + x + "<f>^");
        for (int x = 1; x <= 10; ++x) {
            legitKeyFormats.add("Round" + x + "<f>^");
            legitKeyFormats.add("endofround" + x + "<f>^");
        }

        List<String> legitValueFormats = new ArrayList<>();
        legitValueFormats.add("$<f>^"); // standalone faction name
        legitValueFormats.add("<f>*"); // fin's queue system
        legitValueFormats.add("<f>_");
        legitValueFormats.add("_<f>");

        for (Entry<String, String> entry : storedValues.entrySet()) {
            String keyRx = "$" + entry.getKey() + "^", valueRx = "$" + entry.getValue() + "^";

            String newKey = null;
            for (String template : legitKeyFormats) {
                String oldFormat = template.replace("<f>", oldAlias);
                if (keyRx.contains(oldFormat)) {
                    String newFormat =
                            template.replace("<f>", newAlias).replace("$", "").replace("^", "");
                    oldFormat = oldFormat.replace("$", "").replace("^", "");
                    newKey = entry.getKey().replaceAll(oldFormat, newFormat);
                    break;
                }
            }

            String newValue = null;
            for (String template : legitValueFormats) {
                String oldFormat = template.replace("<f>", oldAlias);
                if (valueRx.contains(oldFormat)) {
                    String newFormat =
                            template.replace("<f>", newAlias).replace("$", "").replace("^", "");
                    oldFormat = oldFormat.replace("$", "").replace("^", "");
                    newValue = entry.getValue().replaceAll(oldFormat, newFormat);
                    break;
                }
            }

            if (newKey != null || newValue != null) {
                newKey = newKey == null ? entry.getKey() : newKey;
                newValue = newValue == null ? entry.getValue() : newValue;
                game.getStoredValueMap().remove(entry.getKey());
                game.getStoredValueMap().put(newKey, newValue);
            }
        }

        // Update Expedition Tokens
        if (oldAlias.equals(game.getExpeditions().getTradeGoods()))
            game.getExpeditions().setTradeGoods(newAlias);
        if (oldAlias.equals(game.getExpeditions().getFiveInf()))
            game.getExpeditions().setFiveInf(newAlias);
        if (oldAlias.equals(game.getExpeditions().getFiveRes()))
            game.getExpeditions().setFiveRes(newAlias);
        if (oldAlias.equals(game.getExpeditions().getTechSkip()))
            game.getExpeditions().setTechSkip(newAlias);
        if (oldAlias.equals(game.getExpeditions().getActionCards()))
            game.getExpeditions().setActionCards(newAlias);
        if (oldAlias.equals(game.getExpeditions().getSecret()))
            game.getExpeditions().setSecret(newAlias);

        return Msg.of("faction.puppets.storedValuesUpdated").build(game);
    }

    private static void replaceAppliedFrankenItemAliases(
            Player player, DraftCategory category, String oldItemID, String newItemID) {
        if (!player.getGame().isFrankenGame()) return;

        String oldAlias = category + ":" + oldItemID;
        long occurrences = player.getStoredList("appliedFrankenItems").stream()
                .filter(oldAlias::equals)
                .count();
        if (occurrences == 0) return;

        String newAlias = category + ":" + newItemID;
        for (long i = 0; i < occurrences; i++) {
            player.removeFromStoredList("appliedFrankenItems", oldAlias);
            player.addToStoredList("appliedFrankenItems", newAlias);
        }
    }
}
