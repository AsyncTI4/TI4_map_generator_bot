package ti4.discord.interactions.buttons.handlers.unit.monuments;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thurviali.ThurvialiAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thurviali.ThurvialiBreakthroughHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAgents;
import ti4.helpers.ButtonHelperExplore;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.CommandCounterHelper;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.HydromorphicHelper;
import ti4.helpers.NewStuffHelper;
import ti4.helpers.RandomHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.ExploreModel;
import ti4.model.Mapper;
import ti4.model.PlanetTypeModel.PlanetType;
import ti4.model.TechnologyModel;
import ti4.model.UnitModel;
import ti4.service.fow.FOWPlusService;
import ti4.service.game.MonumentsService;
import ti4.service.option.FOWOptionService.FOWOption;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.DestroyUnitService;
import ti4.service.unit.MoveUnitService;
import ti4.service.unit.RemoveUnitService.RemovedUnit;

@UtilityClass
public class TheodisiMonumentsHandler {
    private static final String ACCORD = "verydith_monument";
    private static final String THRONE = "thrones_monument";
    private static final String THRONE_IGNORE = "throneOfGluttonyIgnore_";
    private static final String THRONE_ACTION = "throneOfGluttonyTacticalPlayer";
    private static final String NECROPOLIS = "aeterna_monument";
    private static final String NECROPOLIS_CHOOSE = "necropolisChoose_";
    private static final String NECROPOLIS_PLACE = "necropolisPlace_";
    private static final String SALVAGE_WORKSHOP = "scrapyard_monument";

    public static void recordStabilizationBeacon(
            Game game, Player player, String planetName, boolean actualExhaustion) {
        if (game == null
                || !actualExhaustion
                || "setup".equalsIgnoreCase(game.getPhaseOfGame())
                || "playersetup".equalsIgnoreCase(game.getPhaseOfGame())
                || !MonumentsService.isMonumentOnBoard(game, player, "ponthous_monument")) return;
        Planet planet = MonumentsService.getPlayerMonumentPlanet(game, player);
        if (planet == null || !planetName.equals(planet.getName())) return;
        String entry = "stabilizationBeacon_" + planet.getResources() + "_" + planet.getInfluence() + "_" + planetName;
        List<String> spent = player.getSpentThingsThisWindow();
        for (int i = 0; i < spent.size(); i++) {
            if (spent.get(i).startsWith("stabilizationBeacon_") && spent.get(i).endsWith("_" + planetName)) {
                spent.set(i, entry);
                return;
            }
        }
        player.addSpentThing(entry);
    }

    private static final String MOTHER_OF_BEASTS = "motherOfBeasts_";

    public static void offerMotherOfBeasts(Game game, Player player, String planetName, boolean actualExhaustion) {
        if (game == null
                || !actualExhaustion
                || "setup".equalsIgnoreCase(game.getPhaseOfGame())
                || "playersetup".equalsIgnoreCase(game.getPhaseOfGame())
                || !MonumentsService.isMonumentOnBoard(game, player, "thurviali_monument")) return;
        Planet planet = MonumentsService.getPlayerMonumentPlanet(game, player);
        if (planet == null
                || !planetName.equals(planet.getName())
                || planet.getUnitCount(UnitType.Infantry, player) < 1) return;
        List<Button> buttons = motherOfBeastsDestinations(game, player, planetName);
        if (buttons.isEmpty()) return;
        NewStuffHelper.sendPaginated(
                player.getCorrectChannel(),
                Msg.of("homebrew.theodisiMonuments.youMayMove1InfantryFrom")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("planet", Helper.getPlanetRepresentation(planetName, game))
                        .build(game),
                buttons,
                List.of(Buttons.DECLINE_DELETE_BUTTONS),
                player.factionButtonChecker() + MOTHER_OF_BEASTS + planetName + "|");
    }

    private static List<Button> motherOfBeastsDestinations(Game game, Player player, String sourceName) {
        Tile source = game.getTileFromPlanet(sourceName);
        if (source == null) return List.of();
        List<Button> buttons = new ArrayList<>();
        for (String position : Adjacency.of(game, player).forEffects().from(source.getPosition())) {
            if (game.isFowMode()
                    && !FoWHelper.getTilePositionsToShow(game, player).contains(position)) continue;
            Tile tile = game.getTileByPosition(position);
            if (tile == null) continue;
            for (Planet target : tile.getPlanetUnitHolders()) {
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + MOTHER_OF_BEASTS + sourceName + "|" + target.getName(),
                        Helper.getPlanetRepresentation(target.getName(), game)));
            }
        }
        return buttons;
    }

    @ButtonHandler(MOTHER_OF_BEASTS)
    public static void moveMotherOfBeasts(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring(MOTHER_OF_BEASTS.length()).split("\\|", 2);
        if (parts.length != 2) return;
        String message =
                player.getRepresentationNoPing() + ", choose a planet in an adjacent system for _Mother of Beasts_.";
        String prefix = player.factionButtonChecker() + MOTHER_OF_BEASTS + parts[0] + "|";
        if (NewStuffHelper.turnPage(
                event,
                buttonID,
                message,
                () -> motherOfBeastsDestinations(game, player, parts[0]),
                List.of(Buttons.DECLINE_DELETE_BUTTONS),
                prefix)) return;
        Planet monument = MonumentsService.getPlayerMonumentPlanet(game, player);
        Tile source = game.getTileFromPlanet(parts[0]);
        Tile destination = game.getTileFromPlanet(parts[1]);
        Planet target = destination == null
                ? null
                : (Planet) destination.getUnitHolders().get(parts[1]);
        if (!MonumentsService.isMonumentOnBoard(game, player, "thurviali_monument")
                || monument == null
                || !parts[0].equals(monument.getName())
                || monument.getUnitCount(UnitType.Infantry, player) < 1
                || source == null
                || destination == null
                || target == null
                || !Adjacency.of(game, player)
                        .forEffects()
                        .from(source.getPosition())
                        .contains(destination.getPosition())) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "That infantry or destination is no longer available.");
            return;
        }
        boolean alreadyCoexisting = game.getPlanetsPlayerIsCoexistingOn(player).contains(parts[1]);
        String previous = game.getStoredValue("coexistFlag");
        game.setStoredValue("coexistFlag", "yes");
        try {
            MoveUnitService.moveUnits(
                    event, source, game, player.getColor(), "1 infantry " + parts[0], destination, parts[1]);
        } finally {
            if (previous.isEmpty()) game.removeStoredValue("coexistFlag");
            else game.setStoredValue("coexistFlag", previous);
        }
        ThurvialiAbilityHandler.checkRadiantGrafting(game);
        if (!alreadyCoexisting && game.getPlanetsPlayerIsCoexistingOn(player).contains(parts[1]))
            ThurvialiBreakthroughHandler.offerNeurografting(event, game, player, target);
        String notice = player.hasPlanet(parts[1])
                ? Msg.of("homebrew.theodisiMonuments.changeControl").build(game)
                : "";
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("homebrew.theodisiMonuments.moved1InfantryFromIntoCoexistence")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("planet", Helper.getPlanetRepresentation(parts[0], game))
                        .with("planet2", Helper.getPlanetRepresentation(parts[1], game))
                        .with("notice", notice)
                        .build(game));
        Player controller = game.getPlayerThatControlsPlanet(parts[1], true);
        if (game.isFowMode() && controller != null && controller != player) {
            FoWHelper.notifyAffectedInFog(
                    game,
                    controller,
                    Msg.of("homebrew.theodisiMonuments.anotherPlayerMoved1InfantryInto")
                            .withPlayer(controller, PlayerForm.REPRESENTATION)
                            .with("planet", Helper.getPlanetRepresentation(parts[1], game))
                            .build(game));
        }
        ButtonHelper.deleteMessage(event);
    }

    public static void offerFlagella(Game game, Player player, String planetName, boolean actualExhaustion) {
        if (game == null
                || !actualExhaustion
                || "setup".equalsIgnoreCase(game.getPhaseOfGame())
                || "playersetup".equalsIgnoreCase(game.getPhaseOfGame())
                || !MonumentsService.isMonumentOnBoard(game, player, "morpha_monument")) return;
        Planet planet = MonumentsService.getPlayerMonumentPlanet(game, player);
        if (planet == null || !planetName.equals(planet.getName())) return;
        List<Button> buttons = new ArrayList<>();
        for (var key : planet.getUnitKeysForPlayer(player)) {
            if (planet.getUnitCount(key) > 0) {
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "flagellaDestroy_" + planetName + "|"
                                + key.unitType().name(),
                        "Destroy 1 " + key.humanReadableName(),
                        key.unitEmoji()));
            }
        }
        if (buttons.isEmpty()) return;
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("homebrew.theodisiMonuments.youMayDestroy1OfYour")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("planet", Helper.getPlanetRepresentation(planetName, game))
                        .build(game),
                buttons);
    }

    @ButtonHandler("flagellaDestroy_")
    public static void useFlagella(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring("flagellaDestroy_".length()).split("\\|", 2);
        Planet planet = MonumentsService.getPlayerMonumentPlanet(game, player);
        if (parts.length != 2
                || planet == null
                || !parts[0].equals(planet.getName())
                || !MonumentsService.isMonumentOnBoard(game, player, "morpha_monument")) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "_Flagella_ is no longer on that planet.");
            return;
        }
        UnitType type;
        try {
            type = UnitType.valueOf(parts[1]);
        } catch (IllegalArgumentException e) {
            return;
        }
        var key = planet.getUnitKeysForPlayer(player).stream()
                .filter(k -> k.unitType() == type && planet.getUnitCount(k) > 0)
                .findFirst()
                .orElse(null);
        Tile tile = game.getTileFromPlanet(parts[0]);
        if (key == null || tile == null) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "That unit is no longer on the planet.");
            return;
        }
        DestroyUnitService.destroyUnit(event, tile, game, key, 1, planet, false);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("homebrew.theodisiMonuments.destroyed1OnUsingFlagella")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with(
                                "unit",
                                Msg.of("common.unitType.name")
                                        .with("unit", key.unitType().plainName())
                                        .with("name", key.humanReadableName()))
                        .with("planet", Helper.getPlanetRepresentation(parts[0], game))
                        .build(game));
        HydromorphicHelper.draw(game, player, 1);
        ButtonHelper.deleteMessage(event);
    }

    public static boolean canUnleashAsterith(Game game, Player player) {
        return MonumentsService.isMonumentOnBoard(game, player, "stoneborn_monument");
    }

    public static void unleashAsterith(Player player) {
        player.removeOwnedUnitByID("stoneborn_monument");
        player.addOwnedUnitByID("stoneborn_monumentback");
    }

    public static List<Button> getAsterithPurgeButtons(Game game, Player player, List<Button> purgeButtons) {
        Planet planet = MonumentsService.getPlayerMonumentPlanet(game, player);
        if (planet == null) return List.of();
        List<Button> alternatives = new ArrayList<>();
        for (Button button : purgeButtons) {
            String id = button.getCustomId();
            if (id == null) continue;
            int index = id.indexOf("purge_Frags_");
            if (index >= 0) {
                String payload = id.substring(index + "purge_Frags_".length());
                String[] parts = payload.split("_", 2);
                if (parts.length != 2 || !canUseAsterith(game, player, ButtonHelperExplore.getFragmentTrait(parts[0])))
                    continue;
                int count;
                try {
                    count = Integer.parseInt(parts[1]);
                } catch (NumberFormatException e) {
                    continue;
                }
                if (count < 1) continue;
                alternatives.add(Buttons.green(
                        player.factionButtonChecker() + "asterithPurge_yes_" + payload,
                        "Purge " + (count - 1) + " " + ButtonHelperExplore.getFragmentTrait(parts[0]) + " and exhaust "
                                + planet.getName()));
                continue;
            }
            index = id.indexOf("purgeSupermassiveFrag_");
            if (index < 0) continue;
            String fragmentId = id.substring(index + "purgeSupermassiveFrag_".length());
            ExploreModel fragment = Mapper.getExplore(fragmentId);
            if (fragment != null && canUseAsterith(game, player, fragment.getType())) {
                alternatives.add(Buttons.green(
                        player.factionButtonChecker() + "asterithSupermassive_yes_" + fragmentId,
                        "Exhaust " + planet.getName() + " instead of " + fragment.getName()));
            }
        }
        return alternatives;
    }

    public static boolean hasAsterithFragmentChoice(Game game, Player player) {
        return player.getFragments().stream()
                .map(Mapper::getExplore)
                .filter(java.util.Objects::nonNull)
                .anyMatch(fragment -> canUseAsterith(game, player, fragment.getType()));
    }

    public static List<Button> getAsterithRitualButtons(Game game, Player player) {
        Planet planet = MonumentsService.getPlayerMonumentPlanet(game, player);
        if (planet == null) return List.of();
        List<Button> buttons = new ArrayList<>();
        for (String id : player.getFragments()) {
            ExploreModel fragment = Mapper.getExplore(id);
            if (fragment != null && canUseAsterith(game, player, fragment.getType())) {
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "asterithRitual_" + id,
                        "Exhaust " + planet.getName() + " instead of " + fragment.getName()));
            }
        }
        return buttons;
    }

    public static List<Button> getAsterithFragmentButtons(Game game, Player player, String prefix) {
        Planet planet = MonumentsService.getPlayerMonumentPlanet(game, player);
        if (planet == null) return List.of();
        List<Button> buttons = new ArrayList<>();
        for (String id : player.getFragments()) {
            ExploreModel fragment = Mapper.getExplore(id);
            if (fragment != null
                    && Constants.FRAGMENT.equalsIgnoreCase(fragment.getResolution())
                    && canUseAsterith(game, player, fragment.getType())) {
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + prefix + id,
                        "Exhaust " + planet.getName() + " instead of " + fragment.getName()));
            }
        }
        return buttons;
    }

    @ButtonHandler("asterithRitual_")
    public static void useAsterithForRitual(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String fragmentId = buttonID.substring("asterithRitual_".length());
        ExploreModel fragment = Mapper.getExplore(fragmentId);
        String key = "ritualAscensionFragsPurged_" + player.getFaction();
        String selected = game.getStoredValue(key);
        if (!player.hasAbility("ritual_of_ascension")
                || fragment == null
                || !player.getFragments().contains(fragmentId)
                || (!selected.isEmpty() && selected.split("\\|").length >= 2)) return;
        if (!useAsterith(game, player, fragment.getType(), event)) return;
        game.setStoredValue(key, selected.isEmpty() ? "asterith-" + fragmentId : selected + "|asterith-" + fragmentId);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    public static List<Button> getAsterithRelicButtons(Game game, Player player) {
        Planet planet = MonumentsService.getPlayerMonumentPlanet(game, player);
        if (planet == null) return List.of();
        int required = game.isAgeOfExplorationMode()
                        || player.hasAbility("fabrication")
                        || player.getPromissoryNotes().containsKey("bmf")
                ? 1
                : 2;
        List<Button> buttons = new ArrayList<>();
        for (String trait : List.of("cultural", "industrial", "hazardous", "frontier")) {
            if (!canUseAsterith(game, player, trait)) continue;
            if (player.getFragments().stream()
                    .map(Mapper::getExplore)
                    .filter(java.util.Objects::nonNull)
                    .noneMatch(fragment -> trait.equalsIgnoreCase(fragment.getType()))) continue;
            List<String> fragments = player.getFragments().stream()
                    .filter(id -> {
                        ExploreModel fragment = Mapper.getExplore(id);
                        return fragment != null
                                && (trait.equalsIgnoreCase(fragment.getType())
                                        || "frontier".equalsIgnoreCase(fragment.getType()));
                    })
                    .limit(required)
                    .toList();
            if (fragments.size() < required) continue;
            String id = player.factionButtonChecker() + "asterithRelic_" + trait;
            buttons.add(Buttons.green(id, "Purge " + required + " " + trait + " and exhaust " + planet.getName()));
        }
        return buttons;
    }

    public static void addAsterithRelicPurgeButtons(Game game, Player player, List<Button> buttons) {
        List<Button> relicButtons = getAsterithRelicButtons(game, player);
        for (Button option : getAsterithPurgeButtons(game, player, buttons)) {
            String id = option.getCustomId();
            int index = id == null ? -1 : id.indexOf("asterithPurge_yes_");
            if (index >= 0) {
                String[] parts =
                        id.substring(index + "asterithPurge_yes_".length()).split("_", 2);
                if (parts.length == 2
                        && relicButtons.stream()
                                .anyMatch(relic -> relic.getCustomId()
                                        .endsWith("asterithRelic_" + ButtonHelperExplore.getFragmentTrait(parts[0]))))
                    continue;
            }
            buttons.add(option);
        }
        buttons.addAll(relicButtons);
    }

    @ButtonHandler("asterithRelic_")
    public static void resolveAsterithRelic(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String trait = buttonID.substring("asterithRelic_".length());
        int required = game.isAgeOfExplorationMode()
                        || player.hasAbility("fabrication")
                        || player.getPromissoryNotes().containsKey("bmf")
                ? 1
                : 2;
        List<String> fragments = player.getFragments().stream()
                .filter(id -> {
                    ExploreModel fragment = Mapper.getExplore(id);
                    return fragment != null
                            && (trait.equalsIgnoreCase(fragment.getType())
                                    || "frontier".equalsIgnoreCase(fragment.getType()));
                })
                .limit(required)
                .toList();
        if (fragments.size() != required
                || !canUseAsterith(game, player, trait)
                || player.getFragments().stream()
                        .map(Mapper::getExplore)
                        .filter(java.util.Objects::nonNull)
                        .noneMatch(fragment -> trait.equalsIgnoreCase(fragment.getType()))) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "Those fragments or _Asterith_ are no longer available.");
            return;
        }
        if (!useAsterith(game, player, trait, event)) return;
        if (!fragments.isEmpty()) {
            ButtonHelperExplore.resolvePurgedFragments(game, player, event, fragments);
            for (String fragment : fragments)
                ButtonHelperExplore.offerSupermassiveFragmentGainIfApplicable(game, player, event, fragment);
        }
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    public static boolean offerAsterithPurge(Game game, Player player, ButtonInteractionEvent event, String payload) {
        String[] parts = payload.split("_", 2);
        if (parts.length != 2 || !canUseAsterith(game, player, ButtonHelperExplore.getFragmentTrait(parts[0])))
            return false;
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentationNoPing()
                        + ", you may exhaust the planet containing _Asterith_ instead of purging 1 of these fragments.",
                List.of(
                        Buttons.green(player.factionButtonChecker() + "asterithPurge_yes_" + payload, "Use Asterith"),
                        Buttons.gray(player.factionButtonChecker() + "asterithPurge_no_" + payload, "Purge Normally")));
        ButtonHelper.deleteTheOneButton(event);
        return true;
    }

    @ButtonHandler("asterithPurge_")
    public static void resolveAsterithPurge(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring("asterithPurge_".length()).split("_", 3);
        if (parts.length != 3) return;
        int count;
        try {
            count = Integer.parseInt(parts[2]);
        } catch (NumberFormatException e) {
            return;
        }
        if (count < 1) return;
        if ("yes".equals(parts[0])) {
            List<String> fragments = player.getFragments().stream()
                    .filter(id -> {
                        ExploreModel fragment = Mapper.getExplore(id);
                        return !id.startsWith("supermassive")
                                && fragment != null
                                && ButtonHelperExplore.getFragmentTrait(parts[1])
                                        .equalsIgnoreCase(fragment.getType());
                    })
                    .limit(count - 1)
                    .toList();
            if (fragments.size() != count - 1) {
                MessageHelper.sendEphemeralMessageToEventChannel(event, "Those fragments are no longer available.");
                return;
            }
            if (!useAsterith(game, player, ButtonHelperExplore.getFragmentTrait(parts[1]), event)) return;
            if (!fragments.isEmpty()) ButtonHelperExplore.resolvePurgedFragments(game, player, event, fragments);
        } else {
            ButtonHelperExplore.purgeNormalFrags(game, player, event, parts[1] + "_" + count);
        }
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    public static boolean offerAsterithSupermassive(
            Game game, Player player, ButtonInteractionEvent event, String fragmentId) {
        ExploreModel fragment = Mapper.getExplore(fragmentId);
        if (fragment == null || !canUseAsterith(game, player, fragment.getType())) return false;
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentationNoPing()
                        + ", you may exhaust the planet containing _Asterith_ instead of purging this fragment.",
                List.of(
                        Buttons.green(
                                player.factionButtonChecker() + "asterithSupermassive_yes_" + fragmentId,
                                "Use Asterith"),
                        Buttons.gray(
                                player.factionButtonChecker() + "asterithSupermassive_no_" + fragmentId,
                                "Purge Normally")));
        ButtonHelper.deleteTheOneButton(event);
        return true;
    }

    @ButtonHandler("asterithSupermassive_")
    public static void resolveAsterithSupermassive(
            Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring("asterithSupermassive_".length()).split("_", 2);
        if (parts.length != 2 || !player.getFragments().contains(parts[1])) return;
        ExploreModel fragment = Mapper.getExplore(parts[1]);
        if (fragment == null || !parts[1].startsWith("supermassive")) return;
        if ("yes".equals(parts[0])) {
            if (!useAsterith(game, player, fragment.getType(), event)) return;
        } else {
            ButtonHelperExplore.resolvePurgedFragments(game, player, event, List.of(parts[1]));
            ButtonHelperExplore.offerSupermassiveFragmentGainIfApplicable(game, player, event, parts[1]);
        }
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    public static boolean canUseAsterith(Game game, Player player, String fragmentTrait) {
        Planet planet = MonumentsService.getPlayerMonumentPlanet(game, player);
        if (planet == null
                || !player.hasPlanet(planet.getName())
                || player.getExhaustedPlanets().contains(planet.getName())) return false;
        if (MonumentsService.isMonumentOnBoard(game, player, "stoneborn_monumentback")) return true;
        return MonumentsService.isMonumentOnBoard(game, player, "stoneborn_monument")
                && planet.getPlanetTypes().stream().anyMatch(trait -> trait.equalsIgnoreCase(fragmentTrait));
    }

    public static boolean useAsterith(Game game, Player player, String trait, ButtonInteractionEvent event) {
        if (!canUseAsterith(game, player, trait)) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "_Asterith_ is not available for that fragment.");
            return false;
        }
        Planet planet = MonumentsService.getPlayerMonumentPlanet(game, player);
        player.exhaustPlanet(planet.getName());
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("homebrew.theodisiMonuments.exhaustedWithAsterithInsteadOfPurging")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("planet", Helper.getPlanetRepresentation(planet.getName(), game))
                        .with(
                                "detail",
                                Msg.of("homebrew.planet.traitName.button").with("trait", trait))
                        .build(game));
        return true;
    }

    private static final String USE_ACCORD = "useAccordsSanctuary_";
    private static final String NEW_COLONY = "kairn_monument";
    private static final String NEW_COLONY_TRAITS = "newColonyTraits_";
    private static final String THREE_TRAITS = "attachment_threetraits.png";
    private static final String NEW_COLONY_CARD = "newColonyCard_";
    private static final List<String> EXPLORE_TRAITS =
            List.of(Constants.CULTURAL, Constants.INDUSTRIAL, Constants.HAZARDOUS);

    public static void offerSalvageWorkshop(Game game, List<RemovedUnit> units) {
        for (Player player : game.getRealPlayers()) {
            if (MonumentsService.getMonumentTile(game, player, SALVAGE_WORKSHOP) == null) continue;
            boolean destroyedShip = units.stream().anyMatch(unit -> {
                if (unit.getTotalRemoved() < 1 || !player.unitBelongsToPlayer(unit.unitKey())) return false;
                UnitModel model = player.getUnitFromUnitKey(unit.unitKey());
                return model != null && model.isNonFighterShip();
            });
            if (!destroyedShip) continue;
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing()
                            + ", one of your non-fighter ships was destroyed. You may use _Salvage Workshop_ to produce 1 unit.",
                    List.of(
                            Buttons.green(player.factionButtonChecker() + "useSalvageWorkshop", "Use Salvage Workshop"),
                            Buttons.DECLINE_DELETE_BUTTONS));
        }
    }

    @ButtonHandler("useSalvageWorkshop")
    public static void useSalvageWorkshop(Game game, Player player, ButtonInteractionEvent event) {
        Tile tile = MonumentsService.getMonumentTile(game, player, SALVAGE_WORKSHOP);
        Planet planet = MonumentsService.getPlayerMonumentPlanet(game, player);
        if (tile == null || planet == null) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "_Salvage Workshop_ is no longer on the board.");
            return;
        }
        String prefix = player.factionButtonChecker() + "placeOneNDone_dontskip_";
        List<Button> buttons = new ArrayList<>(
                Helper.getPlaceUnitButtons(event, player, game, tile, "salvageWorkshop", "placeOneNDone_dontskip"));
        buttons.removeIf(button -> {
            String id = button.getCustomId();
            if (id == null || !id.startsWith(prefix)) return true;
            String placement = id.substring(prefix.length());
            int separator = placement.indexOf('_');
            if (separator < 1) return true;
            String unit = placement.substring(0, separator);
            String location = placement.substring(separator + 1);
            return unit.startsWith("2") || !(location.equals(tile.getPosition()) || location.equals(planet.getName()));
        });
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        MessageHelper.sendSpendSummaryToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("homebrew.theodisiMonuments.produce1UnitWithSalvageWorkshop")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("system", tile.getRepresentationForButtons(game, player))
                        .with("buttonHelper", ButtonHelper.getListOfStuffAvailableToSpend(player, game, tile))
                        .build(game),
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    public static void offerNecropolis(Game game, List<RemovedUnit> units) {
        for (Player owner : game.getRealPlayers()) {
            Tile monument = MonumentsService.getMonumentTile(game, owner, NECROPOLIS);
            if (monument == null) continue;
            var adjacent = Adjacency.of(game, owner).forEffects().from(monument.getPosition());
            List<Button> buttons = new ArrayList<>();
            for (RemovedUnit unit : units) {
                if (unit.getTotalRemoved() < 1 || !adjacent.contains(unit.tile().getPosition())) continue;
                if (game.isFowMode()
                        && !FoWHelper.getTilePositionsToShow(game, owner)
                                .contains(unit.tile().getPosition())) continue;
                Player unitOwner = unit.getPlayer(game);
                UnitModel model = unitOwner == null ? null : unitOwner.getUnitFromUnitKey(unit.unitKey());
                if (model == null || model.getCost() < 0) continue;
                int cost = (int) Math.ceil(model.getCost());
                String id = owner.factionButtonChecker() + NECROPOLIS_CHOOSE
                        + unit.unitKey().unitType().name() + "|" + cost;
                Button button = Buttons.green(
                        id, "Use Necropolis: " + unit.unitKey().humanReadableName() + " (" + cost + " influence)");
                if (buttons.stream().noneMatch(b -> b.getCustomId().equals(id))) buttons.add(button);
            }
            if (buttons.isEmpty()) continue;
            buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
            MessageHelper.sendMessageToChannelWithButtons(
                    owner.getCardsInfoThread(),
                    owner.getRepresentationNoPing()
                            + ", a unit was destroyed adjacent to _Necropolis_. You may use it once per action:",
                    buttons);
        }
    }

    @ButtonHandler(NECROPOLIS_CHOOSE)
    public static void chooseNecropolis(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        Tile monument = MonumentsService.getMonumentTile(game, player, NECROPOLIS);
        String[] parts = buttonID.substring(NECROPOLIS_CHOOSE.length()).split("\\|", 2);
        if (monument == null || parts.length != 2) return;
        UnitType type;
        try {
            type = UnitType.valueOf(parts[0]);
            Integer.parseInt(parts[1]);
        } catch (IllegalArgumentException e) {
            return;
        }
        List<Button> buttons = new ArrayList<>();
        for (String position : Adjacency.of(game, player).forEffects().from(monument.getPosition())) {
            Tile tile = game.getTileByPosition(position);
            if (tile == null
                    || (game.isFowMode()
                            && !FoWHelper.getTilePositionsToShow(game, player).contains(position))
                    || tile.isHomeSystem(game)
                    || tile.getTileModel().isHyperlane()
                    || game.getRealPlayers().stream()
                            .anyMatch(p -> tile.containsPlayersUnitsWithModelCondition(p, UnitModel::getIsShip)))
                continue;
            if (type == UnitType.Infantry
                    || type == UnitType.Mech
                    || type == UnitType.Pds
                    || type == UnitType.Spacedock) {
                for (Planet planet : tile.getPlanetUnitHolders()) {
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + NECROPOLIS_PLACE + parts[0] + "|" + parts[1] + "|"
                                    + position + "|" + planet.getName(),
                            planet.getName()));
                }
            } else {
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + NECROPOLIS_PLACE + parts[0] + "|" + parts[1] + "|" + position
                                + "|space",
                        tile.getRepresentationForButtons(game, player)));
            }
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "There are no eligible systems for _Necropolis_.");
            return;
        }
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentationNoPing() + ", choose where to place 1 neutral " + type.humanReadableName()
                        + " with _Necropolis_:",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(NECROPOLIS_PLACE)
    public static void placeNecropolis(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring(NECROPOLIS_PLACE.length()).split("\\|", 4);
        Tile monument = MonumentsService.getMonumentTile(game, player, NECROPOLIS);
        if (parts.length != 4 || monument == null) return;
        UnitType type;
        int cost;
        try {
            type = UnitType.valueOf(parts[0]);
            cost = Integer.parseInt(parts[1]);
        } catch (IllegalArgumentException e) {
            return;
        }
        Tile tile = game.getTileByPosition(parts[2]);
        if (tile == null
                || tile.isHomeSystem(game)
                || tile.getTileModel().isHyperlane()
                || !Adjacency.of(game, player)
                        .forEffects()
                        .from(monument.getPosition())
                        .contains(parts[2])
                || game.getRealPlayers().stream()
                        .anyMatch(p -> tile.containsPlayersUnitsWithModelCondition(p, UnitModel::getIsShip))
                || !tile.getUnitHolders().containsKey(parts[3])) return;
        AddUnitService.addUnits(event, tile, game, game.getNeutralColor(), "1 " + type.getValue() + " " + parts[3]);
        List<Button> payment = new ArrayList<>(ButtonHelper.getExhaustButtonsWithTG(game, player, "inf"));
        payment.add(Buttons.DONE_EXHAUSTING_PLANETS_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("homebrew.theodisiMonuments.placed1NeutralInUsingNecropolis")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with(
                                "unit",
                                Msg.of("common.unitType.name")
                                        .with("unit", type.plainName())
                                        .with("name", type.humanReadableName()))
                        .with("system", tile.getRepresentationForButtons(game, player))
                        .with("cost", cost)
                        .build(game),
                payment);
        ButtonHelper.deleteMessage(event);
    }

    public static Player getThroneOwner(Game game) {
        return game.getRealPlayers().stream()
                .filter(p -> MonumentsService.getMonumentTile(game, p, THRONE) != null)
                .findFirst()
                .orElse(null);
    }

    public static boolean hasThroneInSystem(Game game, Tile tile) {
        if (game == null || tile == null) return false;
        if (tile.getUnitHolders().values().stream()
                .flatMap(holder -> holder.getUnitKeys().stream())
                .noneMatch(key -> key.unitType() == UnitType.Monument)) return false;
        Player owner = getThroneOwner(game);
        Tile monumentTile = owner == null ? null : MonumentsService.getMonumentTile(game, owner, THRONE);
        return monumentTile != null && monumentTile.getPosition().equals(tile.getPosition());
    }

    public static Button getThroneButton(Player player) {
        return Buttons.green(player.factionButtonChecker() + "ignoreThroneOfGluttony", "Ignore Throne of Gluttony");
    }

    public static boolean knowsThrone(Game game, Player player) {
        Player owner = getThroneOwner(game);
        if (owner == null) return false;
        Tile tile = MonumentsService.getMonumentTile(game, owner, THRONE);
        return !game.isFowMode()
                || owner == player
                || (tile != null
                        && FoWHelper.getTilePositionsToShow(game, player).contains(tile.getPosition()));
    }

    public static void remindThrone(Game game, Player player) {
        Player owner = getThroneOwner(game);
        if (owner == null) return;
        game.setStoredValue(THRONE_ACTION, player.getFaction());
        if (!knowsThrone(game, player)) return;
        Tile tile = MonumentsService.getMonumentTile(game, owner, THRONE);
        String location = tile.getRepresentationForButtons(game, player);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("homebrew.theodisiMonuments.throneOfGluttonyIsInIts")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("location", location)
                        .build(game));
    }

    @ButtonHandler("ignoreThroneOfGluttony")
    public static void ignoreThrone(Game game, Player player, ButtonInteractionEvent event) {
        Player owner = getThroneOwner(game);
        if (owner == null || owner == player || player.getTg() < 2) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event,
                    "You need 2 trade goods and another player's _Throne of Gluttony_ on the board to use this.");
            return;
        }
        Tile tile = MonumentsService.getMonumentTile(game, owner, THRONE);
        if (tile.getPosition().equals(game.getStoredValue(THRONE_IGNORE + player.getFaction()))) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "You are already ignoring this system's anomaly effects.");
            return;
        }
        player.setTg(player.getTg() - 2);
        owner.gainTG(2, true);
        ButtonHelperAgents.resolveArtunoCheck(owner, 2);
        game.setStoredValue(THRONE_IGNORE + player.getFaction(), tile.getPosition());
        String location = game.isFowMode()
                        && !FoWHelper.getTilePositionsToShow(game, player).contains(tile.getPosition())
                ? "an unseen system"
                : tile.getRepresentationForButtons(game, player);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("homebrew.theodisiMonuments.gave2TradeGoodsToIgnore")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("location", location)
                        .build(game));
        if (game.isFowMode()) {
            MessageHelper.sendMessageToChannel(
                    owner.getCorrectChannel(),
                    owner.getRepresentationNoPing() + " received 2 trade goods from _Throne of Gluttony_.");
        }
    }

    public static boolean ignoresThroneAnomalies(Game game, Player player, Tile tile) {
        if (game == null || player == null || tile == null) return false;
        Player owner = getThroneOwner(game);
        return owner != null
                && owner != player
                && player.getFaction().equals(game.getStoredValue(THRONE_ACTION))
                && tile == MonumentsService.getMonumentTile(game, owner, THRONE)
                && tile.getPosition().equals(game.getStoredValue(THRONE_IGNORE + player.getFaction()));
    }

    public static boolean isThroneSupernova(Game game, Player player, Tile tile) {
        if (game == null || tile == null) return false;
        String actionPlayer = game.getStoredValue(THRONE_ACTION);
        if (actionPlayer.isEmpty()) return false;
        if (player == null) player = game.getPlayerFromColorOrFaction(actionPlayer);
        if (player == null || !player.getFaction().equals(actionPlayer)) return false;
        Player owner = getThroneOwner(game);
        return owner != null && owner != player && tile == MonumentsService.getMonumentTile(game, owner, THRONE);
    }

    public static void clearThrone(Game game, Player player) {
        game.removeStoredValue(THRONE_IGNORE + player.getFaction());
        if (player.getFaction().equals(game.getStoredValue(THRONE_ACTION))) game.removeStoredValue(THRONE_ACTION);
    }

    public static void offerHallOfReverence(Game game) {
        for (Player owner : game.getRealPlayers()) {
            if (!MonumentsService.isMonumentOnBoard(game, owner, "revenant_monument")) continue;
            Planet planet = MonumentsService.getPlayerMonumentPlanet(game, owner);
            if (planet == null
                    || ButtonHelperFactionSpecific.remainingUnitsOfType(
                                    game, Units.getUnitKey(UnitType.Infantry, owner.getColorID()))
                            <= 0) continue;
            MessageHelper.sendMessageToChannelWithButtons(
                    owner.getCardsInfoThread(),
                    Msg.of("homebrew.theodisiMonuments.anAgentWasExhaustedToResolve")
                            .withPlayer(owner, PlayerForm.REPRESENTATION_NO_PING)
                            .with("planet", Helper.getPlanetRepresentation(planet.getName(), game))
                            .build(game),
                    List.of(
                            Buttons.green(
                                    owner.factionButtonChecker() + "useHallOfReverence_" + planet.getName(),
                                    "Use Hall of Reverence"),
                            Buttons.DECLINE_DELETE_BUTTONS));
        }
    }

    @ButtonHandler("useHallOfReverence_")
    public static void useHallOfReverence(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String planetName = buttonID.substring("useHallOfReverence_".length());
        Planet planet = MonumentsService.getPlayerMonumentPlanet(game, player);
        Tile tile = game.getTileFromPlanet(planetName);
        if (!MonumentsService.isMonumentOnBoard(game, player, "revenant_monument")
                || planet == null
                || !planetName.equals(planet.getName())
                || tile == null
                || ButtonHelperFactionSpecific.remainingUnitsOfType(
                                game, Units.getUnitKey(UnitType.Infantry, player.getColorID()))
                        <= 0) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "_Hall of Reverence_ can no longer place an infantry there.");
            return;
        }
        AddUnitService.addUnits(event, tile, game, player.getColor(), "1 infantry " + planetName);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("homebrew.theodisiMonuments.placed1InfantryOnUsingHall")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("planet", Helper.getPlanetRepresentation(planetName, game))
                        .build(game));
        ButtonHelper.deleteMessage(event);
    }

    public static boolean canPlaceTempleOfTheVoid(Game game, Player player, Tile tile) {
        return tile != null
                && Adjacency.of(game, player).forEffects().from(tile.getPosition()).stream()
                        .map(game::getTileByPosition)
                        .filter(java.util.Objects::nonNull)
                        .anyMatch(adjacent -> (adjacent.getTileModel() == null
                                        || !adjacent.getTileModel().isHyperlane())
                                && adjacent.getPlanetUnitHolders().isEmpty());
    }

    public static void resolveTempleOfTheVoid(Game game, Player player) {
        Tile monumentTile = MonumentsService.getMonumentTile(game, player, "oblivion_monument");
        if (monumentTile == null) return;
        var adjacent = Adjacency.of(game, player).forEffects().from(monumentTile.getPosition());
        String frontier = Mapper.getTokenID(Constants.FRONTIER);
        int placed = 0;
        for (Tile tile : game.getTileMap().values()) {
            if (tile == monumentTile
                    || !adjacent.contains(tile.getPosition())
                    || (tile.getTileModel() != null && tile.getTileModel().isHyperlane())
                    || !tile.getPlanetUnitHolders().isEmpty()
                    || tile.getSpaceUnitHolder().getTokenList().contains(frontier)) continue;
            tile.addToken(frontier, Constants.SPACE);
            placed++;
        }
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " placed " + (game.isFowMode() ? "" : placed + " ")
                        + "frontier tokens in systems without planets adjacent to the _Temple of the Void_ system.");
    }

    public static void readyMagiciansRest(Game game, Player player, String techId) {
        if (game == null || !MonumentsService.isMonumentOnBoard(game, player, "arcanum_monument")) return;
        Planet planet = MonumentsService.getPlayerMonumentPlanet(game, player);
        TechnologyModel tech = Mapper.getTech(techId);
        if (planet == null
                || tech == null
                || !player.getPlanets().contains(planet.getName())
                || !player.getExhaustedPlanets().contains(planet.getName())
                || planet.getTechSpecialities().stream().noneMatch(tech::isType)) return;
        player.refreshPlanet(planet.getName());
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("homebrew.theodisiMonuments.readiedWithMagicianSRest")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("planet", Helper.getPlanetRepresentation(planet.getName(), game))
                        .build(game));
    }

    public static Planet getReadyWarzonePlanet(Game game, Player player) {
        if (!MonumentsService.isMonumentOnBoard(game, player, "kryxos_monument")) return null;
        Planet planet = MonumentsService.getPlayerMonumentPlanet(game, player);
        return planet != null && player.hasPlanetReady(planet.getName()) ? planet : null;
    }

    public static void offerWarzoneLaboratory(Game game, Player player, TechnologyModel tech) {
        Planet planet = getReadyWarzonePlanet(game, player);
        if (planet == null || !tech.isUnitUpgrade()) return;
        List<net.dv8tion.jda.api.components.buttons.Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(
                player.factionButtonChecker() + "warzoneLaboratory_ignore_" + tech.getAlias(),
                "Ignore 1 Prerequisite"));
        Tile tile = game.getTileFromPlanet(planet.getName());
        if (tile != null
                && FoWHelper.playerHasShipsInSystem(player, tile)
                && Mapper.getUnitModelByTechUpgrade(tech.getAlias()) != null) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "warzoneLaboratory_produce_" + tech.getAlias(),
                    "Produce 1 Upgraded Unit"));
        }
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("homebrew.theodisiMonuments.youMayExhaustToUseWarzone")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("planet", Helper.getPlanetRepresentation(planet.getName(), game))
                        .build(game),
                buttons);
    }

    @ButtonHandler("warzoneLaboratory_")
    public static void resolveWarzoneLaboratory(
            Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring("warzoneLaboratory_".length()).split("_", 2);
        if (parts.length != 2) return;
        TechnologyModel tech = Mapper.getTech(parts[1]);
        Planet planet = getReadyWarzonePlanet(game, player);
        if (tech == null || !tech.isUnitUpgrade() || !player.hasTech(parts[1]) || planet == null) return;
        Tile tile = game.getTileFromPlanet(planet.getName());
        UnitModel unit = Mapper.getUnitModelByTechUpgrade(parts[1]);
        boolean produce = "produce".equals(parts[0]);
        if ((!produce && !"ignore".equals(parts[0]))
                || (produce && (tile == null || unit == null || !FoWHelper.playerHasShipsInSystem(player, tile))))
            return;
        player.exhaustPlanet(planet.getName());
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("homebrew.theodisiMonuments.exhaustedToWithWarzoneLaboratory")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("planet", Helper.getPlanetRepresentation(planet.getName(), game))
                        .with(
                                "detail",
                                (produce
                                        ? Msg.of("homebrew.choice.produce1UnitOfTheResearched")
                                        : Msg.of("homebrew.choice.ignore1Prerequisite")))
                        .build(game));
        if (produce) {
            List<net.dv8tion.jda.api.components.buttons.Button> choices = new ArrayList<>();
            String prefix = player.factionButtonChecker() + "placeOneNDone_dontskip_" + unit.getAsyncId() + "_";
            if (unit.getIsShip()) {
                choices.add(Buttons.green(prefix + tile.getPosition(), "Produce 1 " + unit.getBaseType()));
            } else {
                for (Planet destination : tile.getPlanetUnitHolders()) {
                    if (player.getPlanets().contains(destination.getName())) {
                        choices.add(
                                Buttons.green(prefix + destination.getName(), "Produce on " + destination.getName()));
                    }
                }
            }
            choices.add(Buttons.DECLINE_DELETE_BUTTONS);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing() + ", choose where to produce 1 " + unit.getBaseType() + ".",
                    choices);
        }
        ButtonHelper.deleteMessage(event);
    }

    public static void syncNewColonyTraits(Game game) {
        for (Player player : game.getRealPlayers()) {
            String key = NEW_COLONY_TRAITS + player.getFaction();
            String previous = game.getStoredValue(key);
            Planet current = MonumentsService.isMonumentOnBoard(game, player, NEW_COLONY)
                    ? MonumentsService.getPlayerMonumentPlanet(game, player)
                    : null;
            if (!previous.isEmpty() && (current == null || !previous.equals(current.getName()))) {
                Planet old = game.getPlanetsInfo().get(previous);
                if (old != null && !hasOtherThreeTraitSource(game, old)) old.removeToken(THREE_TRAITS);
                game.removeStoredValue(key);
            }
            if (current != null && !current.getTokenList().contains(THREE_TRAITS)) {
                current.addToken(THREE_TRAITS);
                game.setStoredValue(key, current.getName());
            }
        }
    }

    private static boolean hasOtherThreeTraitSource(Game game, Planet planet) {
        Tile tile = game.getTileFromPlanet(planet.getName());
        if (tile == null) return false;
        if (game.isMinorFactionsMode()
                && !tile.isHomeSystem(game)
                && planet.getPlanetModel().getPlanetTypes().contains(PlanetType.FACTION)) return true;
        if (game.getRealPlayers().stream()
                .anyMatch(p -> MonumentsService.isMonumentOnBoard(game, p, NEW_COLONY)
                        && planet == MonumentsService.getPlayerMonumentPlanet(game, p))) return true;
        return game.isTwilightsFallMode()
                && planet.hasStructures(game)
                && game.getRealPlayers().stream()
                        .anyMatch(p -> p.hasPlanet(planet.getName()) && p.hasTech("tf-terraform"));
    }

    public static void offerNewColony(Game game, Player player, String planet, boolean actualExhaustion) {
        if (game == null
                || !actualExhaustion
                || "setup".equalsIgnoreCase(game.getPhaseOfGame())
                || "playersetup".equalsIgnoreCase(game.getPhaseOfGame())
                || !MonumentsService.isMonumentOnBoard(game, player, NEW_COLONY)) return;
        Planet monumentPlanet = MonumentsService.getPlayerMonumentPlanet(game, player);
        if (monumentPlanet == null || !planet.equals(monumentPlanet.getName())) return;
        List<net.dv8tion.jda.api.components.buttons.Button> buttons = new ArrayList<>();
        boolean blindPick =
                game.isFowMode() && (FOWPlusService.isActive(game) || game.getFowOption(FOWOption.HIDE_EXPLORES));
        for (String trait : EXPLORE_TRAITS) {
            if (!game.getExploreDiscard(trait).isEmpty()) {
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "newColonyDiscard_" + trait,
                        blindPick ? "Random " + trait + " Discard" : "View " + trait + " Discard"));
            }
        }
        if (buttons.isEmpty()) return;
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationNoPing()
                        + ", you may choose an exploration card from a discard pile to shuffle into its deck with _New Colony_:",
                buttons);
    }

    @ButtonHandler("newColonyDiscard_")
    public static void showNewColonyDiscard(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String trait = buttonID.substring("newColonyDiscard_".length());
        if (!EXPLORE_TRAITS.contains(trait) || !MonumentsService.isMonumentOnBoard(game, player, NEW_COLONY)) return;
        List<net.dv8tion.jda.api.components.buttons.Button> buttons = newColonyCards(game, player, trait);
        if (buttons.isEmpty()) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "That exploration discard pile is empty.");
            return;
        }
        if (game.isFowMode() && (FOWPlusService.isActive(game) || game.getFowOption(FOWOption.HIDE_EXPLORES))) {
            String exploreId = RandomHelper.pickRandomFromList(game.getExploreDiscard(trait));
            game.addExplore(exploreId);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing() + " shuffled a random card from the " + trait
                            + " exploration discard pile into its deck with _New Colony_.");
            ButtonHelper.deleteMessage(event);
            return;
        }
        NewStuffHelper.sendPaginated(
                event.getMessageChannel(),
                player.getRepresentationNoPing()
                        + ", choose an exploration card to shuffle into its deck with _New Colony_:",
                buttons,
                List.of(Buttons.DECLINE_DELETE_BUTTONS),
                player.factionButtonChecker() + NEW_COLONY_CARD + trait + "|");
        ButtonHelper.deleteMessage(event);
    }

    private static List<net.dv8tion.jda.api.components.buttons.Button> newColonyCards(
            Game game, Player player, String trait) {
        List<net.dv8tion.jda.api.components.buttons.Button> buttons = new ArrayList<>();
        for (String id : game.getExploreDiscard(trait)) {
            var card = Mapper.getExplore(id);
            if (card != null)
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + NEW_COLONY_CARD + trait + "|" + id, card.getName()));
        }
        return buttons;
    }

    @ButtonHandler(NEW_COLONY_CARD)
    public static void chooseNewColonyCard(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring(NEW_COLONY_CARD.length()).split("\\|", 2);
        if (parts.length != 2
                || !EXPLORE_TRAITS.contains(parts[0])
                || !MonumentsService.isMonumentOnBoard(game, player, NEW_COLONY)) return;
        String prefix = player.factionButtonChecker() + NEW_COLONY_CARD + parts[0] + "|";
        if (NewStuffHelper.turnPage(
                event,
                buttonID,
                player.getRepresentationNoPing()
                        + ", choose an exploration card to shuffle into its deck with _New Colony_:",
                () -> newColonyCards(game, player, parts[0]),
                List.of(Buttons.DECLINE_DELETE_BUTTONS),
                prefix)) return;
        if (!game.getExploreDiscard(parts[0]).contains(parts[1]) || Mapper.getExplore(parts[1]) == null) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "That exploration card is no longer in the discard pile.");
            return;
        }
        game.addExplore(parts[1]);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " shuffled _"
                        + Mapper.getExplore(parts[1]).getName() + "_ into the " + parts[0]
                        + " exploration deck with _New Colony_.");
        ButtonHelper.deleteMessage(event);
    }

    public static int cathedralVotes(Game game, Player player, String planet, int votes) {
        Tile monumentTile = MonumentsService.getMonumentTile(game, player, "veylor_monument");
        return monumentTile != null && monumentTile == game.getTileFromPlanet(planet) ? votes * 3 : votes;
    }

    public static int cathedralExtraVotes(Game game, Player player, String planet, int totalVotes) {
        if (totalVotes <= 0
                || game.getLaws().containsKey("absol_government")
                || cathedralVotes(game, player, planet, 1) != 3) return 0;
        return totalVotes - totalVotes / 3;
    }

    public static void offerAccordsSanctuary(Game game, Player activePlayer) {
        Tile activeTile = game.getTileByPosition(game.getActiveSystem());
        if (activeTile == null || !CommandCounterHelper.hasCC(activePlayer, activeTile)) return;
        for (Player owner : game.getRealPlayers()) {
            Tile monumentTile = MonumentsService.getMonumentTile(game, owner, ACCORD);
            Planet planet = MonumentsService.getPlayerMonumentPlanet(game, owner);
            if (owner == activePlayer
                    || monumentTile == null
                    || monumentTile == activeTile
                    || planet == null
                    || !owner.hasPlanetReady(planet.getName())
                    || CommandCounterHelper.hasCC(activePlayer, monumentTile)) continue;
            MessageHelper.sendMessageToChannelWithButtons(
                    owner.getCardsInfoThread(),
                    owner.getRepresentationUnfogged() + ", you may exhaust " + planet.getName()
                            + " to move the active player's command token to _Accord's Sanctuary_'s system.",
                    java.util.List.of(
                            Buttons.green(
                                    owner.factionButtonChecker() + USE_ACCORD
                                            + FoWHelper.factionOrColorForButtonId(activePlayer) + "|"
                                            + activeTile.getPosition(),
                                    "Use Accord's Sanctuary"),
                            Buttons.DECLINE_DELETE_BUTTONS));
        }
    }

    @ButtonHandler(USE_ACCORD)
    public static void useAccordsSanctuary(Game game, Player owner, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring(USE_ACCORD.length()).split("\\|", 2);
        if (parts.length != 2) return;
        Player activePlayer = game.getPlayerFromColorOrFaction(parts[0]);
        Tile origin = game.getTileByPosition(parts[1]);
        Tile destination = MonumentsService.getMonumentTile(game, owner, ACCORD);
        Planet planet = MonumentsService.getPlayerMonumentPlanet(game, owner);
        if (activePlayer == null
                || activePlayer == owner
                || origin == null
                || destination == null
                || origin == destination
                || planet == null
                || !owner.hasPlanetReady(planet.getName())
                || !CommandCounterHelper.hasCC(activePlayer, origin)
                || CommandCounterHelper.hasCC(activePlayer, destination)) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "_Accord's Sanctuary_ can no longer move that command token.");
            return;
        }
        owner.exhaustPlanet(planet.getName());
        String token = Mapper.getCCID(activePlayer.getColor());
        origin.removeCC(token);
        destination.addCC(token);
        String movement = game.isFowMode()
                ? Msg.of("homebrew.theodisiMonuments.hiddenMove").build(game)
                : Msg.of("homebrew.theodisiMonuments.movedCommandToken")
                        .withPlayer(activePlayer, PlayerForm.REPRESENTATION_NO_PING)
                        .with("system", origin.getRepresentationForButtons(game, owner))
                        .with("system2", destination.getRepresentationForButtons(game, owner))
                        .build(game);
        MessageHelper.sendMessageToChannel(
                owner.getCorrectChannel(),
                Msg.of("homebrew.theodisiMonuments.exhaustedAndUsingAccordSSanctuary")
                        .withPlayer(owner, PlayerForm.REPRESENTATION_NO_PING)
                        .with("planet", Helper.getPlanetRepresentation(planet.getName(), game))
                        .with("movement", movement)
                        .build(game));
        FoWHelper.notifyAffectedInFog(
                game,
                activePlayer,
                Msg.of("homebrew.theodisiMonuments.yourCommandTokenInWasMoved")
                        .withPlayer(activePlayer, PlayerForm.REPRESENTATION)
                        .with("system", origin.getRepresentationForButtons(game, activePlayer))
                        .build(game));
        ButtonHelper.deleteMessage(event);
    }
}
