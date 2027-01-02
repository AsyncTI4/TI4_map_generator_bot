package ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.valhavn;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.ChannelType;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.vanguard.VanguardAbilitiesHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.vanguard.VanguardBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.vanguard.VanguardLeadersHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAgents;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.emoji.FactionEmojis;
import ti4.service.planet.AddPlanetToPlayAreaService;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.RemoveUnitService;
import ti4.spring.service.gameevent.GameEventDraft;
import ti4.spring.service.gameevent.GameSubEvent;

@UtilityClass
public class ValhavnAbilityHandler {

    private static final String REAVE = "reave";
    private static final String REAVE_USED = "reaveUsed_";
    private static final String VALHOLLS_CALL_PLACE = "valhollsCallPlace_";
    private static final String BLOODLUST = "bloodlust";
    private static final String BLOODLUST_USED = "bloodlustUsed_";

    private static boolean canOfferBloodlust(Game game, Player player, Planet planet) {
        return player.hasAbility(BLOODLUST)
                && game.getStoredValue(getBloodlustUsedKey(player)).isEmpty()
                && !player.hasPlanet(planet.getName())
                && game.getStoredValue("valhavnBloodlustCombat_" + planet.getName())
                        .isEmpty()
                && planet.getUnitKeys().stream().allMatch(player::unitBelongsToPlayer);
    }

    public static boolean offerBloodlust(
            GenericInteractionCreateEvent event, Game game, Player player, Tile tile, Planet planet) {
        if (!canOfferBloodlust(game, player, planet)) {
            return false;
        }
        List<Button> buttons = List.of(
                Buttons.green(player.factionButtonChecker() + "useBloodlust_" + planet.getName(), "Use Bloodlust"),
                Buttons.gray(
                        player.factionButtonChecker() + "declineBloodlust_" + planet.getName(), "Continue Normally"));
        MessageHelper.sendMessageToChannelWithButtons(
                getResolutionChannel(event, game, player),
                Msg.of("homebrew.valhavnAbility.youMayUseBloodlustToResolve")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("planet", Helper.getPlanetRepresentation(planet.getName(), game))
                        .build(game),
                buttons);
        return true;
    }

    public static void resolveBloodlust(
            GenericInteractionCreateEvent event, Game game, Player player, Tile tile, Planet planet, boolean eligible) {
        if (!eligible
                || !player.hasAbility(BLOODLUST)
                || !game.getStoredValue(getBloodlustUsedKey(player)).isEmpty()
                || player.hasPlanet(planet.getName())) {
            return;
        }
        game.setStoredValue(getBloodlustUsedKey(player), "used");
        GameEventDraft.stage(game, new GameSubEvent.Combat("ground", tile.getPosition(), planet.getName(), null));
        game.setStoredValue(
                "currentActionSummary" + player.getFaction(),
                Msg.of("homebrew.valhavnAbility.wonAGroundCombatOnWith")
                        .with("faction", game.getStoredValue("currentActionSummary" + player.getFaction()))
                        .with("planet", Helper.getPlanetRepresentation(planet.getName(), game))
                        .build(game));
        MessageHelper.sendMessageToChannel(
                getResolutionChannel(event, game, player),
                Msg.of("homebrew.valhavnAbility.wonAGroundCombatOnWith2")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("planet", Helper.getPlanetRepresentation(planet.getName(), game))
                        .build(game));
        offerGroundCombatWinEffects(event, game, player, planet);
    }

    private static void offerGroundCombatWinEffects(
            GenericInteractionCreateEvent event, Game game, Player player, Planet planet) {
        if (player.hasTech("dxa")) {
            MessageHelper.sendMessageToChannelWithButtons(
                    getResolutionChannel(event, game, player),
                    Msg.of("homebrew.valhavnAbility.youMayUseDacxiveAnimatorsTo")
                            .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                            .with("planet", Helper.getPlanetRepresentation(planet.getName(), game))
                            .build(game),
                    ButtonHelper.getDacxiveButtons(planet.getName(), player));
        }
        if (player.hasTech("dxa_br") && !player.hasTechReady("dxa_br")) {
            player.refreshTech("dxa_br");
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), player.getRepresentation() + " readied _Daxcive Animators_.");
        }
        Button commanderUnlock = VanguardLeadersHandler.getCommanderUnlockButton(player);
        if (commanderUnlock != null) {
            MessageHelper.sendMessageToChannelWithButton(
                    getResolutionChannel(event, game, player),
                    player.getRepresentationNoPing()
                            + ", you may unlock _Shieldbrother Michael_ after winning this ground combat.",
                    commanderUnlock);
        }
        VanguardBreakthroughHandler.offerTrainingDummiesGroundCombatReward(player);
        VanguardAbilitiesHandler.sendFundamentalsButton(player);
        if (player.hasAbility("war_stories")) {
            MessageHelper.sendMessageToChannelWithButtons(
                    getResolutionChannel(event, game, player),
                    player.getRepresentationNoPing()
                            + ", you may use **War Stories** to explore a planet you control after winning this combat.",
                    List.of(
                            Buttons.green(
                                    "warStoriesPlanetExplore",
                                    Msg.of("homebrew.explorePlanetControl.button"),
                                    Lang.of(game)),
                            Buttons.DECLINE_DELETE_BUTTONS));
        }
        if (player.hasTech("thvanguardy")
                && game.getStoredValue("vanguardReinforce" + player.getFaction())
                        .isEmpty()
                && !game.getActiveSystem().isEmpty()) {
            MessageHelper.sendMessageToChannelWithButtons(
                    getResolutionChannel(event, game, player),
                    player.getRepresentationNoPing()
                            + ", you must use _Reinforce_ to give the active system PRODUCTION 3 until the end of this action.",
                    List.of(Buttons.green(
                            player.factionButtonChecker() + "useVanguardReinforce",
                            "Use Reinforce",
                            FactionEmojis.vanguard)));
        }
    }

    public static void offerValhollsCall(Player player, int amount) {
        List<Button> buttons = getValhollsCallButtons(player.getGame(), player);
        if (buttons.isEmpty()) return;
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        for (int i = 0; i < amount; i++) {
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + ", you may place the destroyed infantry on a planet in your home system or a planet you control containing your PDS using _Úlfhéthnar_.",
                    buttons);
        }
    }

    @ButtonHandler(VALHOLLS_CALL_PLACE)
    public static void resolveValhollsCall(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String planetName = buttonID.replace(VALHOLLS_CALL_PLACE, "");
        Planet planet = game.getUnitHolderFromPlanet(planetName);
        Tile tile = game.getTileFromPlanet(planetName);
        if (planet == null
                || tile == null
                || !player.hasUnit("valhavn_infantry3")
                || !(tile == player.getHomeSystemTile()
                        || (player.getPlanets().contains(planetName)
                                && planet.getUnitCount(UnitType.Pds, player) > 0))) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        AddUnitService.addUnits(event, tile, game, player.getColor(), "1 infantry " + planetName);
        MessageHelper.sendMessageToChannel(
                getResolutionChannel(event, game, player),
                Msg.of("homebrew.valhavnAbility.usedValhLlSCallTo")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("planet", Helper.getPlanetRepresentation(planetName, game))
                        .build(game));
        ButtonHelper.deleteMessage(event);
    }

    public static boolean offerReave(
            GenericInteractionCreateEvent event, Game game, Player player, Tile tile, Planet planet) {
        if (!canOfferReave(game, player, tile, planet)) {
            return false;
        }

        List<Button> buttons = List.of(
                Buttons.green(player.factionButtonChecker() + "useReave_" + planet.getName(), "Use Reave"),
                Buttons.gray(player.factionButtonChecker() + "declineReave_" + planet.getName(), "Decline"));
        MessageHelper.sendMessageToChannelWithButtons(
                getResolutionChannel(event, game, player),
                player.getRepresentation() + ", use **Reave** to move your ground forces from "
                        + Helper.getPlanetRepresentation(planet.getName(), game)
                        + " to space and gain 1 command token and 2 trade goods?",
                buttons);
        return true;
    }

    private static boolean offerReaveForBloodlust(
            GenericInteractionCreateEvent event, Game game, Player player, Tile tile, Planet planet) {
        if (!canOfferReave(game, player, tile, planet)) {
            return false;
        }
        List<Button> buttons = List.of(
                Buttons.green(player.factionButtonChecker() + "useReaveBloodlust_" + planet.getName(), "Use Reave"),
                Buttons.gray(player.factionButtonChecker() + "declineReaveBloodlust_" + planet.getName(), "Decline"));
        MessageHelper.sendMessageToChannelWithButtons(
                getResolutionChannel(event, game, player),
                player.getRepresentation() + ", use **Reave** to move your ground forces from "
                        + Helper.getPlanetRepresentation(planet.getName(), game)
                        + " to space and gain 1 command token and 2 trade goods?",
                buttons);
        return true;
    }

    @ButtonHandler("useBloodlust_")
    public static void useBloodlust(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String planetName = buttonID.replace("useBloodlust_", "");
        Planet planet = game.getUnitHolderFromPlanet(planetName);
        Tile tile = game.getTileFromPlanet(planetName);
        if (planet == null
                || tile == null
                || !player.hasAbility(BLOODLUST)
                || !game.getStoredValue(getBloodlustUsedKey(player)).isEmpty()
                || player.hasPlanet(planetName)) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        if (!offerReaveForBloodlust(event, game, player, tile, planet)) {
            resolveBloodlust(event, game, player, tile, planet, true);
            AddPlanetToPlayAreaService.gainControl(event, tile, planet, game, player);
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("declineBloodlust_")
    public static void declineBloodlust(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String planetName = buttonID.replace("declineBloodlust_", "");
        Planet planet = game.getUnitHolderFromPlanet(planetName);
        Tile tile = game.getTileFromPlanet(planetName);
        if (planet != null
                && tile != null
                && !player.hasPlanet(planetName)
                && !offerReave(event, game, player, tile, planet)) {
            AddPlanetToPlayAreaService.gainControl(event, tile, planet, game, player);
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("useReave_")
    public static void useReave(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String planetName = buttonID.replace("useReave_", "");
        Planet planet = game.getUnitHolderFromPlanet(planetName);
        Tile tile = game.getTileFromPlanet(planetName);
        if (!player.hasAbility(REAVE)
                || !game.getStoredValue(getUsedKey(player)).isEmpty()
                || player.hasPlanet(planetName)
                || planet == null
                || tile == null) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        resolveReave(event, game, player, tile, planet);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("useReaveBloodlust_")
    public static void useReaveBloodlust(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String planetName = buttonID.replace("useReaveBloodlust_", "");
        Planet planet = game.getUnitHolderFromPlanet(planetName);
        Tile tile = game.getTileFromPlanet(planetName);
        if (planet == null
                || tile == null
                || !player.hasAbility(REAVE)
                || !player.hasAbility(BLOODLUST)
                || !game.getStoredValue(getUsedKey(player)).isEmpty()
                || player.hasPlanet(planetName)) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        resolveBloodlust(event, game, player, tile, planet, true);
        resolveReave(event, game, player, tile, planet);
        ButtonHelper.deleteMessage(event);
    }

    private static void resolveReave(ButtonInteractionEvent event, Game game, Player player, Tile tile, Planet planet) {
        game.setStoredValue(getUsedKey(player), "used");
        for (UnitKey key : List.copyOf(planet.getUnitKeysForPlayer(player))) {
            var unit = player.getUnitFromUnitKey(key);
            if (unit == null || !unit.getIsGroundForce()) continue;
            var removed = RemoveUnitService.removeUnit(
                    event, tile, game, player, planet, key.unitType(), planet.getUnitCount(key));
            AddUnitService.addUnits(
                    event,
                    game,
                    removed.stream()
                            .map(removedUnit -> removedUnit.onUnitHolder(tile.getSpaceUnitHolder()))
                            .toList());
        }
        String gain = player.gainTG(2, true);
        ButtonHelperAgents.resolveArtunoCheck(player, 2);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + " used **Reave**, moved their ground forces from "
                        + Helper.getPlanetRepresentation(planet.getName(), game)
                        + " to space, and gained 2 trade goods "
                        + gain + ". Gain 1 command token.",
                ButtonHelper.getGainCCButtons(player));
    }

    @ButtonHandler("declineReaveBloodlust_")
    public static void declineReaveBloodlust(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String planetName = buttonID.replace("declineReaveBloodlust_", "");
        Planet planet = game.getUnitHolderFromPlanet(planetName);
        Tile tile = game.getTileFromPlanet(planetName);
        if (planet != null && tile != null && !player.hasPlanet(planetName)) {
            resolveBloodlust(event, game, player, tile, planet, true);
            AddPlanetToPlayAreaService.gainControl(event, tile, planet, game, player);
            offerReaveReady(game, player, planetName);
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("declineReave_")
    public static void declineReave(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String planetName = buttonID.replace("declineReave_", "");
        Planet planet = game.getUnitHolderFromPlanet(planetName);
        Tile tile = game.getTileFromPlanet(planetName);
        if (planet != null && tile != null) {
            AddPlanetToPlayAreaService.gainControl(event, tile, planet, game, player);
            offerReaveReady(game, player, planetName);
        }
        ButtonHelper.deleteMessage(event);
    }

    private static void offerReaveReady(Game game, Player player, String planet) {
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", you may use **Reave** to ready "
                        + Helper.getPlanetRepresentation(planet, game) + ".",
                List.of(
                        Buttons.green(player.factionButtonChecker() + "valhavnReaveReady_" + planet, "Ready Planet"),
                        Buttons.DECLINE_DELETE_BUTTONS));
    }

    @ButtonHandler("valhavnReaveReady_")
    public static void readyReavePlanet(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String planet = buttonID.substring("valhavnReaveReady_".length());
        if (!player.hasAbility(REAVE)
                || !player.hasPlanet(planet)
                || !game.getStoredValue(getUsedKey(player)).isEmpty()) return;
        game.setStoredValue(getUsedKey(player), "used");
        player.refreshPlanet(planet);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " readied " + Helper.getPlanetRepresentation(planet, game)
                        + " using **Reave**.");
        ButtonHelper.deleteMessage(event);
    }

    public static void clearReaveTurnUse(Game game) {
        for (Player player : game.getRealPlayers()) {
            game.removeStoredValue(getUsedKey(player));
        }
    }

    public static void clearBloodlustActionUse(Game game) {
        for (Player player : game.getRealPlayers()) {
            game.removeStoredValue(getBloodlustUsedKey(player));
        }
        game.getStoredValueMap().keySet().stream()
                .filter(key -> key.startsWith("valhavnBloodlustCombat_"))
                .toList()
                .forEach(game::removeStoredValue);
    }

    public static void recordGroundCombat(Game game, String planet) {
        if (game.getRealPlayers().stream().anyMatch(player -> player.hasAbility(BLOODLUST))) {
            game.setStoredValue("valhavnBloodlustCombat_" + planet, "yes");
        }
    }

    private static boolean canOfferReave(Game game, Player player, Tile tile, Planet planet) {
        return player.hasAbility(REAVE)
                && !player.hasPlanet(planet.getName())
                && game.getStoredValue(getUsedKey(player)).isEmpty()
                && game.getPlayerThatControlsPlanet(planet.getName()) != null
                && game.getPlayerThatControlsPlanet(planet.getName()) != player;
    }

    private static List<Button> getValhollsCallButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (String planetName : game.getPlanetsInfo().keySet()) {
            Planet planet = game.getUnitHolderFromPlanet(planetName);
            Tile tile = game.getTileFromPlanet(planetName);
            if (planet == null
                    || tile == null
                    || !(tile == player.getHomeSystemTile()
                            || (player.hasPlanet(planetName) && planet.getUnitCount(UnitType.Pds, player) > 0))) {
                continue;
            }
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + VALHOLLS_CALL_PLACE + planetName,
                    Helper.getPlanetRepresentation(planetName, game)));
        }
        return buttons;
    }

    private static String getUsedKey(Player player) {
        return REAVE_USED + player.getFaction();
    }

    private static String getBloodlustUsedKey(Player player) {
        return BLOODLUST_USED + player.getFaction();
    }

    private static MessageChannel getResolutionChannel(GenericInteractionCreateEvent event, Game game, Player player) {
        return game.isFowMode()
                        || event == null
                        || event.getMessageChannel().getType() == ChannelType.GUILD_PRIVATE_THREAD
                ? player.getCorrectChannel()
                : event.getMessageChannel();
    }
}
