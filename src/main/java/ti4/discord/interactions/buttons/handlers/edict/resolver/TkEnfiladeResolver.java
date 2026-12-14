package ti4.discord.interactions.buttons.handlers.edict.resolver;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Space;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.helpers.RegexHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitState;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.emoji.UnitEmojis;
import ti4.service.regex.RegexService;
import ti4.service.unit.DestroyUnitService;
import ti4.service.unit.ParseUnitService;

public class TkEnfiladeResolver implements EdictResolver {

    @Getter
    public String edict = "tk-enfilade";

    private static List<Button> tyrantButtons(Player player) {
        String id = player.factionButtonChecker() + "enfilade_";
        List<Button> buttons = new ArrayList<>(placeButtons(player.getGame(), player));
        buttons.add(
                Buttons.red(id + "destroy", Msg.of("agenda.edict.destroy.button"), Lang.of(player.getGame()), "💥"));
        return buttons;
    }

    private static List<Button> placeButtons(Game game, Player player) {
        String id = (player != null ? player.factionButtonChecker() : "") + "enfilade_";
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(id + "sd", Msg.of("agenda.edict.dock.button"), Lang.of(game), UnitEmojis.spacedock));
        buttons.add(Buttons.green(id + "pds", Msg.of("agenda.edict.pds.button"), Lang.of(game), UnitEmojis.pds));
        return buttons;
    }

    public void handle(ButtonInteractionEvent event, Game game, Player player) {
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(), playerPing(player), tyrantButtons(player));

        String addl = Texts.getBean().render(Msg.of("agenda.edict.after"), Lang.of(game), game);
        MessageHelper.sendMessageToChannelWithButtons(
                game.getMainGameChannel(), gamePing(game, addl), placeButtons(game, null));
    }

    @ButtonHandler("enfilade_")
    private static void resolveEnfilade(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        boolean primaryResolved = false;
        if (event.getButton().getCustomId().contains("FFCC")) {
            primaryResolved = true;
            ButtonHelper.deleteMessage(event);
        }
        String ident = player.getRepresentationUnfogged();
        switch (buttonID) {
            case "enfilade_sd" -> {
                List<Button> buttons = Helper.getPlanetPlaceUnitButtons(player, game, "sd", "placeOneNDone_skipbuild");
                String message =
                        Texts.getBean().render(Msg.of("agenda.edict.dock").with("player", ident), Lang.of(game), game);
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
            }
            case "enfilade_pds" -> {
                List<Button> buttons = Helper.getPlanetPlaceUnitButtons(player, game, "pds", "placeOneNDone_skipbuild");
                String message =
                        Texts.getBean().render(Msg.of("agenda.edict.pds").with("player", ident), Lang.of(game), game);
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
            }
            case "enfilade_destroy" -> {
                List<Button> buttons = getTargetButtonsForEnfiladeDestroy(game, player);
                String message = Texts.getBean()
                        .render(Msg.of("agenda.edict.target").with("player", ident), Lang.of(game), game);
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
                primaryResolved = false;
            }
        }
        if (primaryResolved && game.isFowMode()) {
            String msg = Texts.getBean().render(Msg.of("agenda.edict.resolvedEnfilade"), Lang.of(game), game);
            MessageHelper.sendMessageToChannel(game.getMainGameChannel(), msg);
        }
    }

    private static List<Button> getTargetButtonsForEnfiladeDestroy(Game game, Player player) {
        Map<String, Integer> visibleTargets = new HashMap<>();
        for (Tile t : game.getTileMap().values()) {
            if (t.hasFog(player) || t.isHomeSystem(game)) continue;
            for (Player p2 : game.getRealPlayersExcludingThis(player)) {
                int amt = t.getUnitHolders().values().stream()
                        .map(uh -> uh.countPlayersUnitsWithModelCondition(player, UnitModel::getIsStructure))
                        .mapToInt(Integer::intValue)
                        .sum();
                visibleTargets.put(p2.getFaction(), amt);
            }
        }

        List<Button> buttons = new ArrayList<>();
        for (Player p2 : game.getRealPlayersExcludingThis(player)) {
            int targets = visibleTargets.get(p2.getFaction());
            if (targets == 0) continue;

            String id = player.factionButtonChecker() + "enfiladeTarget_" + p2.getFaction();
            String label = Texts.getBean()
                    .render(
                            Msg.of("agenda.edict.structures")
                                    .with("count", targets)
                                    .with("player", p2.getFactionNameOrColor()),
                            Lang.of(game),
                            game);
            buttons.add(Buttons.red(id, label, p2.fogSafeEmoji()));
        }
        return buttons;
    }

    @ButtonHandler("enfiladeTarget_")
    private static void enfiladeTarget(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String victimFaction = buttonID.replace("enfiladeTarget_", "");
        Player victim = game.getPlayerFromColorOrFaction(victimFaction);

        List<Button> buttons = new ArrayList<>();
        for (Tile t : game.getTileMap().values()) {
            if (t.hasFog(player) || t.isHomeSystem(game)) continue;

            for (UnitHolder uh : t.getUnitHolders().values()) {
                String partialID = player.factionButtonChecker() + "enfiladeDestroy_" + victim.getFaction();
                partialID += "_" + t.getPosition() + "_" + uh.getName() + "_";

                for (UnitKey key : uh.getUnitKeysForPlayer(victim)) {
                    UnitModel model = victim.getUnitFromUnitKey(key);
                    if (!model.getIsStructure()) continue;

                    for (UnitState state : UnitState.values()) {
                        if (uh.getUnitCountForState(key, state) == 0) continue;
                        String stateDescr = state.humanDescr() + (state == UnitState.none ? "" : " ");

                        String id = partialID + key.unitType().getValue() + "_" + state.name();
                        String label = uh instanceof Space
                                ? Texts.getBean()
                                        .render(
                                                Msg.of("agenda.edict.space")
                                                        .with("state", stateDescr)
                                                        .with("unit", key.humanReadableName())
                                                        .with("tile", t.getPosition()),
                                                Lang.of(game),
                                                game)
                                : Texts.getBean()
                                        .render(
                                                Msg.of("agenda.edict.planet")
                                                        .with("state", stateDescr)
                                                        .with("unit", key.humanReadableName())
                                                        .with("planet", uh.getRepresentation(game)),
                                                Lang.of(game),
                                                game);
                        buttons.add(Buttons.red(id, label, key.unitEmoji()));
                    }
                }
            }
        }
        String msg = Texts.getBean()
                .render(
                        Msg.of("agenda.edict.whichStructure")
                                .with("player", player.getRepresentationUnfogged())
                                .with("victim", victim.fogSafeEmoji()),
                        Lang.of(game),
                        game);
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("enfiladeDestroy_")
    private static void enfiladeDestroy(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String rx = "enfiladeDestroy_" + RegexHelper.colorRegex(game) + "_" + RegexHelper.posRegex() + "_"
                + RegexHelper.unitHolderRegex(game, "uh");
        rx += "_" + RegexHelper.unitTypeRegex() + "_" + RegexHelper.unitStateRegex();
        RegexService.runMatcher(rx, buttonID, matcher -> {
            Player target = game.getPlayerFromColorOrFaction(matcher.group("color"));
            UnitType type = Units.findUnitType(matcher.group("unittype"));
            UnitState state = Units.findUnitState(matcher.group("state"));
            Tile tile = game.getTileByPosition(matcher.group("pos"));
            UnitHolder uh = tile.getUnitHolders().get(matcher.group("uh"));

            var unit = ParseUnitService.simpleParsedUnit(target, type, uh, 1);
            DestroyUnitService.destroyUnit(event, tile, game, unit, false, state);

            Msg destroyed = uh instanceof Space
                    ? Msg.of("agenda.edict.spaceDestroyed").with("tile", tile.getPosition())
                    : Msg.of("agenda.edict.planetDestroyed").with("planet", uh.getRepresentation(game));

            if (game.isFowMode()) {
                Msg msg = destroyed
                        .with("unit", type.getUnitTypeEmoji())
                        .with("player", player.getRepresentationUnfogged())
                        .with("owner", target.getRepresentation());
                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg, game);
            }
            Msg msg = destroyed
                    .with("unit", type.getUnitTypeEmoji())
                    .with("player", player.getRepresentationNoPing())
                    .with("owner", target.getRepresentationUnfogged());
            MessageHelper.sendMessageToChannel(target.getCorrectChannel(), msg, game);

            ButtonHelper.deleteMessage(event);
        });
    }
}
