package ti4.service.unit;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.ResourceHelper;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.actioncards.bluereverie.WarGamesBrActionCardHandler;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.nokar.NokarUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ashen.AshenUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.crystellum.CrystellumAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.crystellum.CrystellumUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.dream.DreamUnitsHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.iron.IronSalvageRelicHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.iron.IronUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ta.TaUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.valhavn.ValhavnAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.UydaiUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.XinUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.valdyrjur.ValdyrjurUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising.RelayContingenciesHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.aeterna.AeternaAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.aeterna.AeternaPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.aeterna.AeternaTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.aeterna.AeternaUnitsHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.scrapyard.ScrapyardAbilitiesHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.scrapyard.ScrapyardBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.vanguard.VanguardLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.veylor.VeylorUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.tyris.TyrisAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.xan.XanUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.zephyrion.ZephyrionBountyHandler;
import ti4.discord.interactions.buttons.handlers.planet.MidgardLegendaryButtonHandler;
import ti4.discord.interactions.buttons.handlers.relics.theodisi.LostLegaciesRelicHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsDSButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TheodisiMonumentsHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TwilightsFallMonumentsButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.AliasHandler;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.ButtonHelperActionCards;
import ti4.helpers.ButtonHelperAgents;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.Constants;
import ti4.helpers.DisasterWatchHelper;
import ti4.helpers.Helper;
import ti4.helpers.RandomHelper;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitState;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.helpers.bluereverie.BlueReverieTechHelper;
import ti4.helpers.thirtyk.ThirtyKActionCardHooks;
import ti4.helpers.thundersedge.BreakthroughCommandHelper;
import ti4.helpers.thundersedge.TeHelperAbilities;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.UnitEmojis;
import ti4.service.unit.RemoveUnitService.RemovedUnit;

@UtilityClass
public class DestroyUnitService {

    public static void destroyAllUnitsInSystem(
            GenericInteractionCreateEvent event, Tile tile, Game game, boolean combat) {
        List<RemovedUnit> units = new ArrayList<>();
        for (UnitHolder uh : tile.getUnitHolders().values())
            units.addAll(RemoveUnitService.removeAllUnits(event, tile, game, uh));
        handleDestroyedUnits(event, game, units, combat);
    }

    public static void destroyAllUnits(
            GenericInteractionCreateEvent event, Tile tile, Game game, UnitHolder unitHolder, boolean combat) {
        List<RemovedUnit> units = RemoveUnitService.removeAllUnits(event, tile, game, unitHolder);
        handleDestroyedUnits(event, game, units, combat);
    }

    public static void destroyAllPlayerUnitsInSystem(
            GenericInteractionCreateEvent event, Game game, Player player, Tile tile, boolean combat) {
        List<RemovedUnit> units = new ArrayList<>();
        for (UnitHolder uh : tile.getUnitHolders().values())
            units.addAll(RemoveUnitService.removeAllPlayerUnits(event, game, player, tile, uh));
        handleDestroyedUnits(event, game, units, combat);
    }

    public static void destroyAllPlayerUnits(
            GenericInteractionCreateEvent event,
            Game game,
            Player player,
            Tile tile,
            UnitHolder unitHolder,
            boolean combat) {
        List<RemovedUnit> units = RemoveUnitService.removeAllPlayerUnits(event, game, player, tile, unitHolder);
        handleDestroyedUnits(event, game, units, combat);
    }

    public static void destroyAllPlayerNonStructureUnits(
            GenericInteractionCreateEvent event,
            Game game,
            Player player,
            Tile tile,
            UnitHolder unitHolder,
            boolean combat) {
        List<RemovedUnit> units =
                RemoveUnitService.removeAllPlayerNonStructureUnits(event, game, player, tile, unitHolder);
        handleDestroyedUnits(event, game, units, combat);
    }

    public static void destroyUnits(
            GenericInteractionCreateEvent event, Tile tile, Game game, String color, String unitList, boolean combat) {
        destroyUnits(event, tile, game, color, unitList, combat, true);
    }

    private static void destroyUnits(
            GenericInteractionCreateEvent event,
            Tile tile,
            Game game,
            String color,
            String unitList,
            boolean combat,
            boolean prioritizeDamagedUnits) {
        List<RemovedUnit> destroyedMap =
                RemoveUnitService.removeUnits(event, tile, game, color, unitList, prioritizeDamagedUnits);
        handleDestroyedUnits(event, game, destroyedMap, combat);
    }

    public static void destroyUnit(
            GenericInteractionCreateEvent event,
            Tile tile,
            Game game,
            UnitKey key,
            int amt,
            UnitHolder unitHolder,
            boolean combat) {
        ParsedUnit unit = new ParsedUnit(key, amt, unitHolder.getName());
        destroyUnit(event, tile, game, unit, combat);
    }

    public static void destroyUnit(
            GenericInteractionCreateEvent event, Tile tile, Game game, ParsedUnit parsedUnit, boolean combat) {
        destroyUnit(event, tile, game, parsedUnit, combat, true);
    }

    public static void destroyUnit(
            GenericInteractionCreateEvent event,
            Tile tile,
            Game game,
            ParsedUnit parsedUnit,
            boolean combat,
            boolean prioritizeDamagedUnits) {
        var destroyedUnit = RemoveUnitService.removeUnit(event, tile, game, parsedUnit, prioritizeDamagedUnits);
        handleDestroyedUnits(event, game, destroyedUnit, combat);
    }

    public static void destroyUnit(
            GenericInteractionCreateEvent event,
            Tile tile,
            Game game,
            ParsedUnit parsedUnit,
            boolean combat,
            UnitState preferredState) {
        var destroyedUnit = RemoveUnitService.removeUnit(event, tile, game, parsedUnit, preferredState);
        handleDestroyedUnits(event, game, destroyedUnit, combat);
    }

    private static void handleDestroyedUnits(
            GenericInteractionCreateEvent event, Game game, List<RemovedUnit> units, boolean combat) {
        if (units.isEmpty()) {
            return;
        }
        ValdyrjurUnitHandler.resolveFenrirDestruction(event, game, units, combat);
        // batch up infantry for INF2-ish effects
        for (Player player : game.getRealPlayersNNeutral()) {
            int numInfantry = 0;
            for (RemovedUnit u : units) {
                if (player.unitBelongsToPlayer(u.unitKey()) && u.unitKey().unitType() == UnitType.Infantry) {
                    numInfantry += u.getTotalRemoved();
                }
            }

            if (numInfantry > 0) {
                ButtonHelper.resolveInfantryDestroy(
                        player, numInfantry, units.getFirst().tile());
            }
        }
        if (combat) {
            NokarUnitHandler.resolveSabers(event, game, units);
            AeternaTechHandler.offerThanatocyteLattice(event, game, units);
            ValhavnAbilityHandler.offerValhollsCall(event, game, units);

            for (Player player : game.getRealPlayers()) {
                Tile tile = units.getFirst().tile();
                if (IronUnitHandler.canOfferDominionRepair(game, player, tile, units)) {
                    MessageHelper.sendMessageToChannelWithButtons(
                            game.isFowMode() ? player.getCorrectChannel() : event.getMessageChannel(),
                            player.getRepresentation()
                                    + ", you may repair a unit using the Iron Dominion. This may happen once per round.",
                            IronUnitHandler.getDominionButton(player, tile));
                }
            }
        }
        ScrapyardAbilitiesHandler.offerRepurposedParts(event, game, units, combat);
        TheodisiMonumentsHandler.offerNecropolis(game, units);
        TheodisiMonumentsHandler.offerSalvageWorkshop(game, units);
        IronSalvageRelicHandler.offerSalvageCollectors(event, game, units, combat);
        ScrapyardBreakthroughHandler.offerCompactorCapture(event, game, units);
        AeternaAbilityHandler.offerCycleOfReclamationCapture(event, game, units, combat);
        AeternaUnitsHandler.addCryptControlTokenForDestroyedFighters(game, units);
        AeternaUnitsHandler.offerGraveyardEffectsForDestroyedUnits(event, game, units);
        AeternaPromissoryHandler.rollForStasisFighters(event, game, units);
        XinUnitHandler.captureSentinelDestroyedInfantry(event, game, units);
        UydaiUnitHandler.resolveDeathCommandos(event, game, units);
        TwilightsFallMonumentsButtonHandler.captureBlacktfDestroyedInfantry(event, game, units);
        MonumentsDSButtonHandler.resolveKortaliMonument(event, game, units);
        MonumentsDSButtonHandler.offerKyroReliquaryRelocation(event, game, units);
        if (combat) {
            LostLegaciesRelicHandler.offerNeutralReplacement(event, game, units);
            if (WarGamesBrActionCardHandler.isCombatActive(game)) {
                WarGamesBrActionCardHandler.replaceDestroyedNeutralUnits(event, game, units, true);
            }
        }
        MidgardLegendaryButtonHandler.offerMusterManheim(event, game, units, combat);
        TeHelperAbilities.offerStrandedStructureRemoval(event, game, units);
        ThirtyKActionCardHooks.afterUnitsDestroyed(event, game, units);

        // Handle other destroyed units individually
        for (RemovedUnit u : units) handleDestroyedUnit(event, game, units, u, combat);
    }

    // TODO: Jazz add the rest of the destroy code here
    private static void handleDestroyedUnit(
            GenericInteractionCreateEvent event,
            Game game,
            List<RemovedUnit> allUnits,
            RemovedUnit unit,
            boolean combat) {
        int totalAmount = unit.getTotalRemoved();
        Player player = game.getPlayerFromColorOrFaction(unit.unitKey().colorID());
        RelayContingenciesHandler.offerAfterDestruction(game, player, unit);

        if (game.isMonumentsMode()) {
            if (unit.unitKey().unitType() == UnitType.Monument && game.getActiveSystem() != null) {
                for (Player secretHolder : game.getRealPlayers()) {
                    if (secretHolder == player
                            || !secretHolder.getSecretsUnscored().containsKey("tam")) {
                        continue;
                    }
                    Button scoreButton = Buttons.green(
                            secretHolder.factionButtonChecker() + "scoreToppleAMonument",
                            "Score Topple a Monument",
                            CardEmojis.SecretObjective);
                    MessageHelper.sendMessageToChannelWithButton(
                            secretHolder.getCardsInfoThread(),
                            secretHolder.getRepresentation() + ", a monument was destroyed during a tactical action. "
                                    + "If you destroyed another player's monument, you can score _Topple a Monument_.",
                            scoreButton);
                }
            }
        }
        if (player != null && player.hasAbility("fragmentation")) {
            CrystellumAbilityHandler.resolveFragmentation(event, game, player, unit);
        }
        if (combat && player != null) {
            if (player.hasUnit("ashen_dreadnought") || player.hasUnit("ashen_dreadnought2")) {
                AshenUnitHandler.offerAshfallEngineOnDestroy(event, game, player, unit);
            }
        }

        List<Player> capturing = CaptureUnitService.listCapturingFlagshipPlayers(game, allUnits, unit);
        List<Player> devours = CaptureUnitService.listCapturingCombatPlayers(game, unit);
        Player stasisFieldGeneratorsCapturer = BlueReverieTechHelper.consumeStasisFieldGeneratorsCapture(game, unit);
        if (combat) {
            capturing.addAll(devours);
        }

        if (game.isTwilightsFallMode() && (unit.unitKey().unitType() == UnitType.Fighter)) {
            for (Player p2 : game.getRealPlayersExcludingThis(player)) {
                if (p2.ownsUnit("tf-vortexer")) {
                    for (String pos :
                            Adjacency.of(game, p2).withSelf().into(unit.tile().getPosition())) {
                        if (game.getTileByPosition(pos).getSpaceUnitHolder().getUnitCount(UnitType.Carrier, p2) > 0) {
                            capturing.add(p2);
                            break;
                        }
                    }
                }
            }
        }

        List<Player> killers = CaptureUnitService.listProbableKiller(game, unit);
        VanguardLeadersHandler.offerCommander(event, game, unit, killers, combat);

        switch (unit.unitKey().unitType()) {
            case Infantry -> {
                capturing.addAll(CaptureUnitService.listCapturingMechPlayers(game, allUnits, unit));
                AshenUnitHandler.resolveFlagshipBombardmentInfantryDeath(event, game, player, unit);
            }
            case Fighter -> {
                if (player != null && player.hasUnit("crystellum_fighter3")) {
                    AddUnitService.addUnits(
                            event, player.getNomboxTile(), game, player.getColor(), totalAmount + " fighter");

                    String fighterText = totalAmount <= 10
                            ? UnitEmojis.fighter.toString().repeat(totalAmount)
                            : UnitEmojis.fighter + "×" + totalAmount;

                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            player.getRepresentation() + " captured " + fighterText + " with SHARD SWARM.");
                }
            }
            case Mech -> {
                handleSelfAssemblyRoutines(event, player, totalAmount, game, combat, unit);
                if (player != null && player.hasUnit("ashen_mech")) {
                    AshenUnitHandler.resolveAshenMechDestroy(game, player, unit);
                }
                if (player.hasUnit("dream_mech")) {
                    DreamUnitsHandler.offerRecurringMechButtons(
                            event, game, player, totalAmount, unit.uh().getName(), unit.unitKey());
                }
                if (player.hasUnit("mykomentori_mech") || player.hasTech("tf-specops")) {
                    for (int x = 0; x < totalAmount; x++) {
                        ButtonHelper.rollMykoMechRevival(game, player);
                    }
                }
                if (player.hasUnit("cheiran_mech")) {
                    AddUnitService.addUnits(
                            event,
                            unit.tile(),
                            game,
                            player.getColor(),
                            totalAmount + " infantry " + unit.uh().getName());
                    String message = "> Added " + totalAmount + " infantry to the planet following " + totalAmount
                            + " Nauplius (Cheiran mech) being destroyed.\n";
                    MessageHelper.sendMessageToEventChannel(event, message);
                }
                if (player.hasUnit("veylor_mech")) {
                    VeylorUnitHandler.checkVeylorMech(game);
                }
                if (player.hasUnit("tyris_mech")) {
                    TyrisAbilityHandler.offerCCForDestroyedReverb(player);
                }
            }
            case Dreadnought -> {
                if (player != null && player.hasUnit("cheiran_dreadnought")) {
                    for (int i = 0; i < totalAmount; i++) {
                        AddUnitService.addUnits(event, unit.tile(), game, player.getColor(), "1 ff");
                        MessageHelper.sendMessageToChannel(
                                event == null || game.isFowMode()
                                        ? player.getCorrectChannel()
                                        : event.getMessageChannel(),
                                Msg.of("homebrew.chitinHulk.placedFighter")
                                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                                        .build(game));
                    }
                }
                if (player != null && player.hasUnit("cheiran_dreadnought2")) {
                    for (int i = 0; i < totalAmount; i++) {
                        List<Button> buttons = new ArrayList<>();
                        buttons.add(Buttons.green(
                                player.factionButtonChecker() + "placeOneNDone_skipbuild_ff_"
                                        + unit.tile().getPosition(),
                                Msg.of("homebrew.chitinHulk.placeFighter.button"),
                                game,
                                FactionEmojis.cheiran));
                        buttons.add(Buttons.green(
                                player.factionButtonChecker() + "placeOneNDone_skipbuild_dd_"
                                        + unit.tile().getPosition(),
                                Msg.of("homebrew.chitinHulk.placeDestroyer.button"),
                                game,
                                FactionEmojis.cheiran));
                        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
                        MessageHelper.sendMessageToChannelWithButtons(
                                event == null || game.isFowMode()
                                        ? player.getCorrectChannel()
                                        : event.getMessageChannel(),
                                Msg.of("homebrew.chitinHulk.mayPlaceShip")
                                        .withPlayer(player)
                                        .build(game),
                                buttons);
                    }
                }
            }
            case Warsun -> {
                if (player != null && player.hasUnit("xan_flagship")) {
                    XanUnitHandler.offerFlagshipReplace(event, game, player);
                }
                if (player != null && game.isMuaatManiaMode()) {
                    String msg = Msg.of("common.destroyUnit.muaatMania.defeated")
                            .withPlayer(player)
                            .build(game);
                    List<Button> buttons = new ArrayList<>();
                    buttons.add(Buttons.green("claimMMBoon", Msg.of("common.claimBoon.button"), Lang.of(game)));
                    for (String planet : player.getPlanets()) {
                        buttons.add(Buttons.blue(
                                "buyoutPlanet_" + planet + "_" + player.getFaction(),
                                Msg.of("common.destroyUnit.buy.button")
                                        .with("planet", Helper.getPlanetRepresentation(planet, game))
                                        .build(game)));
                    }
                    buttons.add(Buttons.red(
                            "finishMMElimination_" + player.getFaction(),
                            Msg.of("common.destroyUnit.muaatMania.finish.button"),
                            Lang.of(game)));
                    MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg, buttons);
                }
            }
            case Flagship -> {
                UnitModel destroyedFlagship = player == null ? null : player.getUnitFromUnitKey(unit.unitKey());
                if (destroyedFlagship != null && "crystellum_flagship".equals(destroyedFlagship.getId())) {
                    CrystellumUnitHandler.offerFractalRebuild(event, game, player, unit.tile());
                }
                if (player != null && player.hasUnit("ta_flagship")) {
                    TaUnitHandler.clearWorldshaperOnFlagshipDestroy(player, unit);
                }
                if (player != null && player.hasUnit("yin_flagship")) {
                    String message1 = "Moments before disaster in game " + game.getName() + ".";
                    DisasterWatchHelper.postTileInDisasterWatch(game, event, unit.tile(), 0, message1);
                    UnitHolder uh = unit.tile().getSpaceUnitHolder();
                    for (Player player_ : game.getPlayers().values()) {
                        destroyAllPlayerNonStructureUnits(event, game, player_, unit.tile(), uh, combat);
                    }
                    int randomJokeChance = RandomHelper.current().nextInt(1, 3);
                    File audioFile = ResourceHelper.getFile("voices/yin/", "Bomb" + randomJokeChance + ".mp3");
                    if (audioFile.exists()) {
                        MessageHelper.sendFileToChannel(event.getMessageChannel(), audioFile);
                    }
                    DisasterWatchHelper.postTileInDisasterWatch(
                            game, event, unit.tile(), 0, player.getRepresentation() + " has detonated the bomb.");
                }
            }
            default -> Consumers.nop();
        }

        if (stasisFieldGeneratorsCapturer != null) {
            capturing.removeIf(capturer -> capturer == stasisFieldGeneratorsCapturer);
        }
        Set<String> counted = new HashSet<>();
        for (Player cabal : capturing) {
            if (!counted.add(cabal.getColorID())) continue;
            CaptureUnitService.executeCapture(event, game, cabal, unit);
        }
        if (stasisFieldGeneratorsCapturer != null) {
            BlueReverieTechHelper.captureWithStasisFieldGenerators(event, game, stasisFieldGeneratorsCapturer, unit);
        }
        if (player != null
                && combat
                && player.hasAbility("heroism")
                && (unit.unitKey().unitType() == UnitType.Infantry
                        || unit.unitKey().unitType() == UnitType.Fighter)) {
            ButtonHelperFactionSpecific.cabalEatsUnit(
                    player, game, player, totalAmount, unit.unitKey().unitName(), event);
        }
        Player mentakHero = game.getPlayerFromColorOrFaction(game.getStoredValue("mentakHero"));
        if (mentakHero != null && combat) {
            ButtonHelperFactionSpecific.mentakHeroProducesUnit(
                    player, game, mentakHero, totalAmount, unit.unitKey().unitName(), event, unit.tile());
        }
        if (player != null
                && player.hasTech("nekroc4y")
                && !combat
                && unit.tile() != player.getHomeSystemTile()
                && player.getHomeSystemTile() != null) {
            UnitModel uni = player.getUnitFromUnitKey(unit.unitKey());
            if (uni != null && uni.getIsShip()) {
                if (player.hasUnit("ghoti_flagship")
                        || CheckUnitContainmentService.getTilesContainingPlayersUnits(game, player, UnitType.Spacedock)
                                .contains(player.getHomeSystemTile())) {
                    List<Button> buttons = new ArrayList<>();
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + "useNekroNullRef",
                            "Use Null Reference (Upon Each Destroy)",
                            FactionEmojis.Nekro));
                    buttons.add(Buttons.red("deleteButtons", "Decline", FactionEmojis.Nekro));
                    MessageHelper.sendMessageToChannelWithButtons(
                            player.getCorrectChannel(),
                            player.getRepresentation()
                                    + ", you may produce one of your recently destroyed ships in your home system.",
                            buttons);
                }
            }
        }
        if (game.isTotalWarMode() && player != null) {
            UnitModel uni = player.getUnitFromUnitKey(unit.unitKey());
            int cost = (int) Math.ceil(uni.getCost());
            int winnings = cost * unit.getTotalRemoved();
            if (killers.isEmpty()) {
                List<Button> buttons = new ArrayList<>();
                for (Player p2 : game.getRealPlayers()) {
                    buttons.add(Buttons.gray(
                            "totalWarCommGain_" + winnings + "_" + p2.getFaction(), p2.getFactionNameOrColor()));
                }
                buttons.add(Buttons.red("deleteButtons", Msg.of("common.noOne.button"), Lang.of(game)));
                String msg = Msg.of("common.destroyUnit.totalWar.chooseKiller")
                        .withPlayer(player)
                        .with("count", unit.getTotalRemoved())
                        .with("unit", unit.unitKey().unitType().getUnitTypeEmoji())
                        .build(game);
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
            } else {

                Player killer = killers.getFirst();
                if (killer.isRealPlayer()) {
                    String planet = ButtonHelperActionCards.getBestResPlanetInHomeSystem(killer, game);
                    if (planet.isEmpty()) {
                        MessageHelper.sendMessageToChannel(
                                player.getCorrectChannel(),
                                Msg.of("common.couldNotFindPlanetPlace").build(game));

                    } else {
                        int newAmount = game.changeCommsOnPlanet(winnings, planet);
                        MessageHelper.sendMessageToChannel(
                                killer.getCorrectChannel(),
                                Msg.of("common.destroyUnit.addedCommoditiesToThePlanetOf")
                                        .withPlayer(killer, PlayerForm.REPRESENTATION_NO_PING)
                                        .with("winnings", winnings)
                                        .with("planet", Helper.getPlanetRepresentation(planet, game))
                                        .with("newAmount", newAmount)
                                        .with("unit", unit.getTotalRemoved())
                                        .with("player2", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING))
                                        .with("emoji", unit.unitKey().unitType().getUnitTypeEmoji())
                                        .build(game));
                    }
                }
            }
        }
        if (game.isAgeOfFightersMode() && player != null) {
            UnitModel uni = player.getUnitFromUnitKey(unit.unitKey());
            if (uni != null && uni.getIsShip() && uni.getUnitType() != UnitType.Fighter) {
                String unitID = AliasHandler.resolveUnit(uni.getBaseType());
                player.setUnitCap(unitID, player.getUnitCap(unitID) - 1);
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Msg.of("common.destroyUnit.ageOfFighters.purged")
                                .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                                .with("unit", unit.unitKey().unitType().getUnitTypeEmoji())
                                .with("remaining", player.getUnitCap(unitID))
                                .with("command", Arg.command("/game " + Constants.SET_UNIT_CAP))
                                .build(game));
            }
        }
        if (player != null) {
            String unitTypeString =
                    unit.unitKey().unitType().humanReadableName().toLowerCase();
            Player activePlayer = game.getActivePlayer();
            if (!game.getStoredValue("bounties" + player.getFaction() + unitTypeString)
                            .isEmpty()
                    && activePlayer != null
                    && activePlayer.hasAbility("marked_prey")
                    && !activePlayer.equals(player)) {
                ZephyrionBountyHandler.claimBounty(
                        game, activePlayer, player, unit.unitKey().unitType(), combat);
            }
        }
    }

    private static void handleSelfAssemblyRoutines(
            GenericInteractionCreateEvent event,
            Player player,
            int min,
            Game game,
            boolean combat,
            RemovedUnit destroyedMech) {
        if (player.hasActiveBreakthrough("naazbt")) {
            BreakthroughCommandHelper.deactivateBreakthrough(player, "naazbt");
        }
        if (player.hasTech("sar")) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("common.destroyUnit.selfAssembly")
                            .withPlayer(player)
                            .with("count", min)
                            .with("old", player.getTg())
                            .with("new", player.getTg() + min)
                            .build(game));
            for (int x = 0; x < min; x++) {
                player.setTg(player.getTg() + 1);
                ButtonHelperAbilities.pillageCheck(player, game);
            }
            ButtonHelperAgents.resolveArtunoCheck(player, 1);
        }
        if (combat && destroyedMech.uh() instanceof Planet) {
            BlueReverieTechHelper.offerSelfAssemblyRoutinesGroundCombatChoice(
                    event, game, player, destroyedMech.tile(), destroyedMech.uh(), min);
        }
    }
}
