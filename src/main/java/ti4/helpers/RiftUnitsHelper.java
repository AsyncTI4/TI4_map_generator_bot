package ti4.helpers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.nivyn.NivynPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.natau.NatauAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumPrimordialTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thrones.ThronesUnitHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.DiceHelper.Die;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.UnitModel;
import ti4.service.fow.RiftSetModeService;
import ti4.service.planet.AsgardLegendaryService;
import ti4.service.tactical.movement.RealityFieldImpactorService;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.ParsedUnit;
import ti4.service.unit.RemoveUnitService;

public final class RiftUnitsHelper {

    @ButtonHandler("riftUnit_")
    public static void riftUnitButton(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        String rest = buttonID.replace("riftUnit_", "").toLowerCase();
        String pos = rest.substring(0, rest.indexOf('_'));
        Tile tile = game.getTileByPosition(pos);
        rest = rest.replace(pos + "_", "");
        int amount = Integer.parseInt(rest.charAt(0) + "");
        rest = rest.substring(1);
        String unit = rest;
        for (int x = 0; x < amount; x++) {
            RiftRoll roll = riftUnit(unit, tile, game, event, player, null);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("common.riftUnits.rolled.single")
                            .withFaction(player)
                            .with("roll", roll.text())
                            .build(game));
        }
        String message = event.getMessage().getContentRaw();
        List<Button> systemButtons = getButtonsForRiftingUnitsInSystem(player, game, tile);
        event.getMessage()
                .editMessage(message)
                .setComponents(ButtonHelper.turnButtonListIntoActionRowList(systemButtons))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("wormholeUnit_")
    public static void wormholeUnitButton(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        String rest = buttonID.replace("wormholeUnit_", "").toLowerCase();
        String pos = rest.substring(0, rest.indexOf('_'));
        Tile tile = game.getTileByPosition(pos);
        rest = rest.replace(pos + "_", "");
        int amount = Integer.parseInt(rest.charAt(0) + "");
        rest = rest.substring(1);
        String unit = rest;
        for (int x = 0; x < amount; x++) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("common.wormhole.single")
                            .withFaction(player)
                            .with("roll", wormholeUnit(unit, tile, game, event, player))
                            .build(game));
        }
        String message = event.getMessage().getContentRaw();
        List<Button> systemButtons = getButtonsForWormholingUnitsInSystem(player, game, tile);
        event.getMessage()
                .editMessage(message)
                .setComponents(ButtonHelper.turnButtonListIntoActionRowList(systemButtons))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("riftAllUnits_")
    public static void riftAllUnitsButton(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        String pos = buttonID.replace("riftAllUnits_", "").toLowerCase();
        riftAllUnitsInASystem(pos, event, game, player, null);
    }

    @ButtonHandler("wormholeAllShips_")
    public static void wormholeAllUnitsButton(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        String pos = buttonID.replace("wormholeAllShips_", "").toLowerCase();
        wormholeAllUnitsInASystem(pos, event, game, player);
    }

    public static void riftAllUnitsInASystem(
            String pos, ButtonInteractionEvent event, Game game, Player player, Player cabal) {
        Tile tile = game.getTileByPosition(pos);

        for (Map.Entry<String, UnitHolder> entry : tile.getUnitHolders().entrySet()) {
            UnitHolder unitHolder = entry.getValue();
            if ((unitHolder instanceof Planet)) {
                continue;
            }
            Map<UnitKey, Integer> tileUnits = new HashMap<>(unitHolder.getUnits());
            for (Map.Entry<UnitKey, Integer> unitEntry : tileUnits.entrySet()) {
                if (!player.unitBelongsToPlayer(unitEntry.getKey())) continue;
                UnitModel unitModel = player.getUnitFromUnitKey(unitEntry.getKey());
                if (unitModel == null) continue;

                UnitKey key = unitEntry.getKey();
                if (key.unitType() == UnitType.Infantry
                        || key.unitType() == UnitType.Mech
                        || (!player.hasFF2Tech() && key.unitType() == UnitType.Fighter)
                        || (cabal != null
                                && (key.unitType() == UnitType.Fighter
                                        || key.unitType() == UnitType.Spacedock
                                        || key.unitType() == UnitType.Pds))) {
                    continue;
                }

                int totalUnits = unitEntry.getValue();
                String unitAsyncID = unitModel.getAsyncId();
                int damagedUnits = 0;
                if (unitHolder.getUnitDamage() != null
                        && unitHolder.getUnitDamage().get(key) != null) {
                    damagedUnits = unitHolder.getUnitDamage().get(key);
                }
                for (int x = 0; x < damagedUnits; x++) {
                    RiftRoll roll = riftUnit(unitAsyncID + "damaged", tile, game, event, player, cabal);
                    MessageHelper.sendMessageToChannel(player.getCorrectChannel(), rolledInSystem(game, player, roll));
                }
                totalUnits -= damagedUnits;
                for (int x = 0; x < totalUnits; x++) {
                    RiftRoll roll = riftUnit(unitAsyncID, tile, game, event, player, cabal);
                    MessageHelper.sendMessageToChannel(player.getCorrectChannel(), rolledInSystem(game, player, roll));
                }
            }
        }
        if (cabal == null) {
            String message = event.getMessage().getContentRaw();
            List<Button> systemButtons = getButtonsForRiftingUnitsInSystem(player, game, tile);
            event.getMessage()
                    .editMessage(message)
                    .setComponents(ButtonHelper.turnButtonListIntoActionRowList(systemButtons))
                    .queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    private static void wormholeAllUnitsInASystem(String pos, ButtonInteractionEvent event, Game game, Player player) {
        Tile tile = game.getTileByPosition(pos);

        for (Map.Entry<String, UnitHolder> entry : tile.getUnitHolders().entrySet()) {
            UnitHolder unitHolder = entry.getValue();
            if ((unitHolder instanceof Planet)) {
                continue;
            }
            Map<UnitKey, Integer> tileUnits = new HashMap<>(unitHolder.getUnits());
            for (Map.Entry<UnitKey, Integer> unitEntry : tileUnits.entrySet()) {
                if (!player.unitBelongsToPlayer(unitEntry.getKey())) continue;
                UnitModel unitModel = player.getUnitFromUnitKey(unitEntry.getKey());
                if (unitModel == null) continue;

                UnitKey key = unitEntry.getKey();
                if (key.unitType() == UnitType.Infantry
                        || key.unitType() == UnitType.Mech
                        || key.unitType() == UnitType.Spacedock
                        || (!player.hasFF2Tech() && key.unitType() == UnitType.Fighter)) {
                    continue;
                }

                int totalUnits = unitEntry.getValue();
                String unitAsyncID = unitModel.getAsyncId();
                int damagedUnits = 0;
                if (unitHolder.getUnitDamage() != null
                        && unitHolder.getUnitDamage().get(key) != null) {
                    damagedUnits = unitHolder.getUnitDamage().get(key);
                }
                for (int x = 0; x < damagedUnits; x++) {
                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            Msg.of("common.riftUnits.rolled.inSystem")
                                    .withFaction(player)
                                    .with("roll", wormholeUnit(unitAsyncID + "damaged", tile, game, event, player))
                                    .build(game));
                }
                totalUnits -= damagedUnits;
                for (int x = 0; x < totalUnits; x++) {
                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            Msg.of("common.riftUnits.rolled.inSystem")
                                    .withFaction(player)
                                    .with("roll", wormholeUnit(unitAsyncID, tile, game, event, player))
                                    .build(game));
                }
            }
        }
        String message = event.getMessage().getContentRaw();
        List<Button> systemButtons = getButtonsForRiftingUnitsInSystem(player, game, tile);
        event.getMessage()
                .editMessage(message)
                .setComponents(ButtonHelper.turnButtonListIntoActionRowList(systemButtons))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public record RiftRoll(Msg text, boolean destroyed) {}

    @RequiredArgsConstructor
    private enum RiftResult {
        SURVIVED("survived"),
        GHOLA_PENDING("gholaPending"),
        FAILED("failed"),
        FAILED_NO_DEBRIS("failedNoDebris");

        private final String messageOption;

        private boolean isDestroyed() {
            return this == FAILED || this == FAILED_NO_DEBRIS;
        }
    }

    public static String rolledInSystem(Game game, Player player, RiftRoll roll) {
        return Msg.of("common.riftUnits.rolled.inSystem")
                .withFaction(player)
                .with("roll", roll.text())
                .build(game);
    }

    public static RiftRoll riftUnit(
            String unit, Tile tile, Game game, GenericInteractionCreateEvent event, Player player, Player cabal) {
        boolean damaged = false;
        if (unit.contains("damaged")) {
            unit = unit.replace("damaged", "");
            damaged = true;
        }
        int threshold = 4;
        if (cabal != null && game.isTwilightsFallMode()) {
            threshold = 6;
        }
        Die d1 = new Die(threshold);
        UnitKey unitKey = Mapper.getUnitKey(AliasHandler.resolveUnit(unit), player.getColorID());
        boolean rerolled = !d1.isSuccess()
                && game.playerHasLeaderUnlockedOrAlliance(player, "kaltrimcommander")
                && d1.getResult() == 1;
        Die finalDie = rerolled ? new Die(threshold) : d1;
        RiftResult result = rollResult(finalDie, event, game, player, tile, unitKey, damaged, cabal);
        Msg text = Msg.of("common.riftUnits.roll")
                .with("damaged", Arg.yesNo(damaged))
                .with("unit", unitKey.unitEmoji())
                .with("tile", tile.getPosition())
                .with("die", d1.getGreenDieIfSuccessOrRedDieIfFailure())
                .with("rerolled", Arg.yesNo(rerolled))
                .with("newDie", finalDie.getGreenDieIfSuccessOrRedDieIfFailure())
                .with("result", result.messageOption);
        return new RiftRoll(text, result.isDestroyed());
    }

    private static RiftResult rollResult(
            Die die,
            GenericInteractionCreateEvent event,
            Game game,
            Player player,
            Tile tile,
            UnitKey unitKey,
            boolean damaged,
            Player cabal) {
        if (die.isSuccess()) {
            return RiftResult.SURVIVED;
        }
        if (ThronesUnitHandler.offerGholaAfterRiftRoll(event, game, player, tile, unitKey, damaged, cabal, die)) {
            return RiftResult.GHOLA_PENDING;
        }
        return failRift(event, game, player, tile, unitKey, damaged, cabal);
    }

    public static String resolveFailedRiftUnit(
            GenericInteractionCreateEvent event,
            Game game,
            Player player,
            Tile tile,
            UnitKey unitKey,
            boolean damaged,
            Player cabal) {
        RiftResult result = failRift(event, game, player, tile, unitKey, damaged, cabal);
        return Msg.of("common.riftUnits.resolved")
                .with("unit", unitKey.unitEmoji())
                .with("result", result.messageOption)
                .build(game);
    }

    private static RiftResult failRift(
            GenericInteractionCreateEvent event,
            Game game,
            Player player,
            Tile tile,
            UnitKey unitKey,
            boolean damaged,
            Player cabal) {
        String unit = unitKey.asyncID();
        RemoveUnitService.removeUnit(event, tile, game, new ParsedUnit(unitKey), damaged);
        if (cabal != null
                && cabal != player
                && !ButtonHelperFactionSpecific.isCabalBlockadedByPlayer(player, game, cabal)
                && !game.isTwilightsFallMode()) {
            ButtonHelperFactionSpecific.cabalEatsUnit(player, game, cabal, 1, unit, event);
        } else if (RiftSetModeService.isActive(game)) {
            RiftSetModeService.riftSetCabalEatsUnit(player, game, unit, event);
            return RiftResult.FAILED_NO_DEBRIS;
        }
        return RiftResult.FAILED;
    }

    private static String getWormholeUnit(String unit, boolean over5roll, Player player, Game game) {

        List<String> wormholeUnits = new ArrayList<>(List.of("ff", "dd", "ca", "dn", "cv", "fs", "ws"));
        if (!over5roll) {
            Collections.reverse(wormholeUnits);
        }
        boolean found = false;
        for (String u : wormholeUnits) {
            if ("ws".equalsIgnoreCase(u) && !player.hasWarsunTech()) {
                continue;
            }
            if (found
                    && ButtonHelperFactionSpecific.vortexButtonAvailable(
                            game, Mapper.getUnitKey(u, player.getColorID()))) {
                return u;
            }
            if (u.equalsIgnoreCase(unit)) {
                found = true;
            }
        }
        return unit;
    }

    private static Msg wormholeUnit(
            String unit, Tile tile, Game game, GenericInteractionCreateEvent event, Player player) {
        boolean damaged = false;
        if (unit.contains("damaged")) {
            unit = unit.replace("damaged", "");
            damaged = true;
        }
        Die d1 = new Die(6);

        UnitKey unitKey = Mapper.getUnitKey(AliasHandler.resolveUnit(unit), player.getColorID());
        String unitAfterWormhole = getWormholeUnit(unitKey.asyncID(), d1.isSuccess(), player, game);
        UnitKey unitKey2 = Mapper.getUnitKey(AliasHandler.resolveUnit(unitAfterWormhole), player.getColorID());
        boolean changed = !unitKey.asyncID().equalsIgnoreCase(unitAfterWormhole);
        if (changed) {
            var parsedUnit = new ParsedUnit(unitKey);

            RemoveUnitService.removeUnit(event, tile, game, parsedUnit, damaged);
            AddUnitService.addUnits(event, tile, game, player.getColor(), unitAfterWormhole);
        }

        return Msg.of("common.wormhole.roll")
                .with("damaged", Arg.yesNo(damaged))
                .with("unit", unitKey.unitEmoji())
                .with("tile", tile.getPosition())
                .with("die", d1.getGreenDieIfSuccessOrRedDieIfFailure())
                .with("result", changed ? "changed" : "unchanged")
                .with("newUnit", unitKey2.unitEmoji());
    }

    private static List<Button> getButtonsForRiftingUnitsInSystem(Player player, Game game, Tile tile) {
        String factionChecker = player.factionButtonChecker();
        List<Button> buttons = new ArrayList<>();

        for (Map.Entry<String, UnitHolder> entry : tile.getUnitHolders().entrySet()) {
            UnitHolder unitHolder = entry.getValue();
            Map<UnitKey, Integer> units = unitHolder.getUnits();

            if (!(unitHolder instanceof Planet)) {
                for (Map.Entry<UnitKey, Integer> unitEntry : units.entrySet()) {
                    UnitKey key = unitEntry.getKey();
                    if (!player.unitBelongsToPlayer(key)) continue;

                    UnitModel unitModel = player.getUnitFromUnitKey(key);
                    if (unitModel == null) continue;

                    UnitType unitType = key.unitType();
                    if ((!game.playerHasLeaderUnlockedOrAlliance(player, "sardakkcommander")
                                    && (unitType == UnitType.Infantry || unitType == UnitType.Mech))
                            || (!player.hasFF2Tech() && unitType == UnitType.Fighter)) {
                        continue;
                    }

                    String unitName = key.unitName();

                    int totalUnits = unitEntry.getValue();

                    int damagedUnits = 0;
                    if (unitHolder.getUnitDamage() != null
                            && unitHolder.getUnitDamage().get(key) != null) {
                        damagedUnits = unitHolder.getUnitDamage().get(key);
                    }
                    for (int x = 1; x < damagedUnits + 1 && x <= 2; x++) {
                        Button validTile2 = Buttons.red(
                                factionChecker + "riftUnit_" + tile.getPosition() + "_" + x + unitName + "damaged",
                                riftButtonLabel(x, unitModel, true),
                                Lang.of(game),
                                unitModel.getUnitEmoji());
                        buttons.add(validTile2);
                    }
                    totalUnits -= damagedUnits;
                    for (int x = 1; x < totalUnits + 1 && x <= 2; x++) {
                        Button validTile2 = Buttons.red(
                                factionChecker + "riftUnit_" + tile.getPosition() + "_" + x + unitName,
                                riftButtonLabel(x, unitModel, false),
                                Lang.of(game),
                                unitModel.getUnitEmoji());
                        buttons.add(validTile2);
                    }
                }
            }
        }
        buttons.add(Buttons.gray(
                factionChecker + "riftAllUnits_" + tile.getPosition(),
                Msg.of("common.riftUnits.riftAll.button"),
                Lang.of(game)));
        buttons.add(Buttons.blue(
                "getDamageButtons_" + tile.getPosition() + "_remove",
                Msg.of("common.riftUnits.removeTransported.button"),
                Lang.of(game)));
        buttons.add(Buttons.red(
                "doneRifting", Msg.of("common.riftUnits.doneRiftingUnitsAndRemoving.button"), Lang.of(game)));

        return buttons;
    }

    static Msg riftButtonLabel(int count, UnitModel unitModel, boolean damaged) {
        return Msg.of("common.riftUnits.rift.button")
                .with("count", count)
                .with("damaged", Arg.yesNo(damaged))
                .with("unit", unitModel.getBaseType());
    }

    private static List<Button> getButtonsForWormholingUnitsInSystem(Player player, Game game, Tile tile) {
        String factionChecker = player.factionButtonChecker();
        List<Button> buttons = new ArrayList<>();

        for (Map.Entry<String, UnitHolder> entry : tile.getUnitHolders().entrySet()) {
            UnitHolder unitHolder = entry.getValue();
            Map<UnitKey, Integer> units = unitHolder.getUnits();

            if (!(unitHolder instanceof Planet)) {
                for (Map.Entry<UnitKey, Integer> unitEntry : units.entrySet()) {
                    UnitKey key = unitEntry.getKey();
                    if (!player.unitBelongsToPlayer(key)) continue;

                    UnitModel unitModel = player.getUnitFromUnitKey(key);
                    if (unitModel == null) continue;

                    UnitType unitType = key.unitType();
                    if (((unitType == UnitType.Infantry || unitType == UnitType.Mech))
                            || (!player.hasFF2Tech() && unitType == UnitType.Fighter)) {
                        continue;
                    }

                    String unitName = key.unitName();

                    int totalUnits = unitEntry.getValue();

                    int damagedUnits = 0;
                    if (unitHolder.getUnitDamage() != null
                            && unitHolder.getUnitDamage().get(key) != null) {
                        damagedUnits = unitHolder.getUnitDamage().get(key);
                    }
                    for (int x = 1; x < damagedUnits + 1 && x <= 2; x++) {
                        Button validTile2 = Buttons.red(
                                factionChecker + "wormholeUnit_" + tile.getPosition() + "_" + x + unitName + "damaged",
                                Msg.of("common.wormhole.ship.button")
                                        .with("count", x)
                                        .with("damaged", Arg.yesNo(true))
                                        .with("unit", unitModel.getBaseType())
                                        .build(game),
                                unitModel.getUnitEmoji());
                        buttons.add(validTile2);
                    }
                    totalUnits -= damagedUnits;
                    for (int x = 1; x < totalUnits + 1 && x <= 2; x++) {
                        Button validTile2 = Buttons.red(
                                factionChecker + "wormholeUnit_" + tile.getPosition() + "_" + x + unitName,
                                Msg.of("common.wormhole.ship.button")
                                        .with("count", x)
                                        .with("damaged", Arg.yesNo(false))
                                        .with("unit", unitModel.getBaseType())
                                        .build(game),
                                unitModel.getUnitEmoji());
                        buttons.add(validTile2);
                    }
                }
            }
        }
        buttons.add(Buttons.gray(
                factionChecker + "wormholeAllShips_" + tile.getPosition(),
                Msg.of("common.wormhole.all.button").build(game)));
        buttons.add(Buttons.blue(
                "getDamageButtons_" + tile.getPosition() + "_remove",
                Msg.of("common.riftUnits.excess.button").build(game)));
        buttons.add(Buttons.red("doneRifting", Msg.of("common.riftUnits.doneWormholingShips.button"), Lang.of(game)));

        return buttons;
    }

    @ButtonHandler("doneRifting")
    public static void doneRifting(Game game, Player player, ButtonInteractionEvent event) {
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        Tile tile = null;
        if (game.getActiveSystem() != null) {
            tile = game.getTileByPosition(game.getActiveSystem());
        }
        if (tile != null && "82b".equalsIgnoreCase(tile.getTileID())) {
            for (Player p : game.getRealPlayers()) {
                if (FoWHelper.playerHasUnitsInSystem(p, tile)) {
                    return;
                }
            }
            String msg =
                    Msg.of("common.riftUnits.nexusUnflip").withPlayer(player).build(game);
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.green("unflipMallice", Msg.of("common.unflipMallice.button"), Lang.of(game)));
            buttons.add(Buttons.red("deleteButtons", Msg.of("common.leaveAlone.button"), Lang.of(game)));
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
        }
    }

    @ButtonHandler("getRiftButtons_")
    public static void offerRiftButtons(Player player, String buttonID, Game game) {
        if (NivynPromissoryHandler.ignoresAnomalies(player)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("homebrew.nivynGuidance.ignoreRifts")
                            .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                            .build(game));
        }
        if (ArcanumPrimordialTechHandler.planeShiftIgnoresAnomalies(game, player)
                || AsgardLegendaryService.isBifrostBridgeActive(game, player)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing()
                            + " ignores gravity-rift effects during this turn due to _"
                            + (AsgardLegendaryService.isBifrostBridgeActive(game, player)
                                    ? "Bifrost Bridge"
                                    : "Power Word: Plane Shift")
                            + "_.");
            return;
        }
        String tilePosition = buttonID.replace("getRiftButtons_", "");
        Tile tile = game.getTileByPosition(tilePosition);
        if (NatauAbilityHandler.commanderIgnoresAnomaly(game, player, tile, "rift")) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing() + " ignores the gravity rift using _Kaethos_.");
            return;
        }
        if (RealityFieldImpactorService.nullifies(game, tile)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("common.riftUnits.impactor")
                            .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                            .with("system", tile.getRepresentation(Lang.of(game)))
                            .build(game));
            return;
        }
        MessageChannel channel = player.getCorrectChannel();
        if (player.hasAbility("celestial_guides")) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing()
                            + " is rifting some units. However, because of their **Celestial Guides** ability, they do not roll.");
        } else if (player.hasRelic("circletofthevoid")) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("common.riftUnits.noRoll.circlet")
                            .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                            .build(game));
        } else if (player.hasTech("tf-crucible")) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("common.riftUnits.noRoll.crucible")
                            .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                            .build(game));
        } else {
            if (game.playerHasLeaderUnlockedOrAlliance(player, "thronescommander")) {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentationNoPing()
                                + " reminder that you have _Veythros_ the Thrones of Ruin commander, and may choose to ignore the effects of each anomaly. If you ignored the move bonus, you do not need to roll for rifting.");
            }
            MessageHelper.sendMessageToChannelWithButtons(
                    channel,
                    Msg.of("common.riftUnits.choose")
                            .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                            .build(game),
                    getButtonsForRiftingUnitsInSystem(player, game, tile));
        }
    }

    @ButtonHandler("getWeirdWormholeButtons_")
    public static void offerWeirdWormholeButtons(Player player, String buttonID, Game game) {
        String tilePosition = buttonID.replace("getWeirdWormholeButtons_", "");
        Tile tile = game.getTileByPosition(tilePosition);
        MessageChannel channel = player.getCorrectChannel();
        MessageHelper.sendMessageToChannelWithButtons(
                channel,
                Msg.of("common.wormhole.choose")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .build(game),
                getButtonsForWormholingUnitsInSystem(player, game, tile));
    }
}
