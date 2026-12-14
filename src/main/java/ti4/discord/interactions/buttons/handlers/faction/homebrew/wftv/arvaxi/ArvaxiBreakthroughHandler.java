package ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.arvaxi;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.FoWHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;
import ti4.model.TechnologyModel;
import ti4.model.UnitModel;
import ti4.service.emoji.FactionEmojis;
import ti4.service.info.ExtraCardText;

@UtilityClass
public class ArvaxiBreakthroughHandler {

    private static final String BOON_TEXT =
            "The printed values of this unit have been adjusted: Cost -1, Combat -1, Move +1, Capacity +1.";
    private static final String CURSE_TEXT =
            "The printed values of this unit have been adjusted: Cost +1, Combat +1, Move -1, Capacity -1.";

    private static final String STORED_KEY = "arvaxiMobilizationEngine";

    public static TextDisplay mobilizationEngineCard() {
        return ExtraCardText.card(
                "arvaxi",
                ComponentSource.wftv,
                "Mobilization Engine",
                "Boon: " + BOON_TEXT + "\nCurse: " + CURSE_TEXT,
                null);
    }

    public static boolean hasEngineAttached(Game game) {
        return !game.getStoredValue(STORED_KEY).isEmpty();
    }

    public static boolean isAttachedToUnit(Game game, Player player, UnitModel unit) {
        String stored = game.getStoredValue(STORED_KEY);
        if (stored.isEmpty()) return false;
        int firstSep = stored.indexOf('_');
        int lastSep = stored.lastIndexOf('_');
        if (firstSep < 0 || firstSep == lastSep) return false;
        if (!player.getFaction().equals(stored.substring(0, firstSep))) return false;
        String techID = stored.substring(firstSep + 1, lastSep);
        UnitModel engineUnit = Mapper.getUnitModelByTechUpgrade(techID);
        return engineUnit != null && engineUnit.getAsyncId().equals(unit.getAsyncId());
    }

    public static boolean isBoon(Game game) {
        return game.getStoredValue(STORED_KEY).endsWith("_boon");
    }

    public static int getMoveMod(Game game, Player player, UnitModel unit) {
        if (!isAttachedToUnit(game, player, unit)) return 0;
        return isBoon(game) ? 1 : -1;
    }

    public static int getCostMod(Game game, Player player, UnitModel unit) {
        if (!isAttachedToUnit(game, player, unit)) return 0;
        return isBoon(game) ? -1 : 1;
    }

    public static int getCapacityMod(Game game, Player player, UnitModel unit) {
        return getMoveMod(game, player, unit);
    }

    private static String btRep() {
        return Mapper.getBreakthrough("arvaxibt").getNameRepresentation();
    }

    public static void postInitialButtons(GenericInteractionCreateEvent event, Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (Player target : game.getRealPlayers()) {
            if (!canSeeTechs(game, player, target)) continue;
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + "arvaxiEnginePlayer_" + FoWHelper.factionOrColorForButtonId(target),
                    game.isFowMode() ? target.getFactionNameOrColor() : StringUtils.capitalize(target.getFaction()),
                    target.getFactionEmojiOrColor()));
        }
        buttons.add(Buttons.red(
                player.factionButtonChecker() + "deleteButtons",
                Msg.of("common.arvaxiEngine.remove.button"),
                Lang.of(game)));

        String msg = Texts.getBean()
                .render(
                        Msg.of("common.arvaxiEngine.choose")
                                .with("player", player.getRepresentation())
                                .with("engine", btRep())
                                .with(
                                        "current",
                                        attachedTo(game)
                                                .map(where -> Texts.getBean()
                                                        .render(
                                                                Msg.of("common.arvaxiEngine.current")
                                                                        .with("where", where),
                                                                Lang.of(game),
                                                                game))
                                                .orElse("")),
                        Lang.of(game),
                        game);
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
    }

    public static MessageEmbed mobilizationEngineEmbed(Game game) {
        EmbedBuilder eb = new EmbedBuilder();
        eb.setTitle(FactionEmojis.arvaxi + " Mobilization Engine");
        eb.setDescription(Texts.getBean()
                .render(
                        Msg.of("common.arvaxiEngine.details")
                                .with("boon", BOON_TEXT)
                                .with("curse", CURSE_TEXT)
                                .with(
                                        "status",
                                        attachedTo(game)
                                                .map(where -> Texts.getBean()
                                                        .render(
                                                                Msg.of("common.arvaxiEngine.attached")
                                                                        .with("where", where),
                                                                Lang.of(game),
                                                                game))
                                                .orElseGet(() -> Texts.getBean()
                                                        .render(
                                                                Msg.of("common.arvaxiEngine.detached"),
                                                                Lang.of(game),
                                                                game))),
                        Lang.of(game),
                        game));
        return eb.build();
    }

    private static String sideName(Game game, String side) {
        return "boon".equals(side)
                ? Texts.getBean().render(Msg.of("common.arvaxiEngine.boon"), Lang.of(game), game)
                : Texts.getBean().render(Msg.of("common.arvaxiEngine.curse"), Lang.of(game), game);
    }

    private static Optional<String> attachedTo(Game game) {
        String existing = game.getStoredValue(STORED_KEY);
        int firstSep = existing.indexOf('_');
        int lastSep = existing.lastIndexOf('_');
        if (firstSep < 0 || firstSep == lastSep) {
            return Optional.empty();
        }
        String faction = existing.substring(0, firstSep);
        String techID = existing.substring(firstSep + 1, lastSep);
        String side = existing.substring(lastSep + 1);
        Player owner = game.getPlayerFromColorOrFaction(faction);
        TechnologyModel tech = Mapper.getTech(techID);
        String ownerName = owner != null ? owner.getRepresentationNoPing() : faction;
        String techName = tech != null ? tech.localizedName(Lang.of(game)) : techID;
        return Optional.of(Texts.getBean()
                .render(
                        Msg.of("common.arvaxiEngine.location")
                                .with("owner", ownerName)
                                .with("tech", techName)
                                .with("side", StringUtils.capitalize(sideName(game, side))),
                        Lang.of(game),
                        game));
    }

    @ButtonHandler("arvaxiEnginePlayer_")
    private static void chooseTargetTech(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String targetFaction = buttonID.replace("arvaxiEnginePlayer_", "");
        Player target = game.getPlayerFromColorOrFaction(targetFaction);
        if (target == null || !canSeeTechs(game, player, target)) return;
        ButtonHelper.deleteMessage(event);

        List<Button> buttons = new ArrayList<>();
        for (String techID : target.getTechs()) {
            TechnologyModel tech = Mapper.getTech(techID);
            if (tech == null || !tech.isUnitUpgrade()) continue;
            UnitModel unit = Mapper.getUnitModelByTechUpgrade(techID);
            if (unit == null || !unit.getIsShip() || "fighter".equalsIgnoreCase(unit.getBaseType())) continue;
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + "arvaxiEngineTech_" + targetFaction + "_" + techID,
                    tech.localizedName(Lang.of(game))));
        }

        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.arvaxiEngine.noUpgrades")
                                            .with("player", target.getRepresentationNoPing()),
                                    Lang.of(game),
                                    game));
            return;
        }
        buttons.add(Buttons.red(
                player.factionButtonChecker() + "deleteButtons",
                Msg.of("common.arvaxiEngine.remove.button"),
                Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.arvaxiBreakthrough.chooseWhichSUnitUpgrades")
                                        .with("target", String.valueOf(target.getRepresentationNoPing())),
                                Lang.of(game),
                                game),
                buttons);
    }

    @ButtonHandler("arvaxiEngineTech_")
    private static void chooseSide(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String remainder = buttonID.replace("arvaxiEngineTech_", "");
        int sep = remainder.indexOf('_');
        String targetFaction = remainder.substring(0, sep);
        String techID = remainder.substring(sep + 1);
        ButtonHelper.deleteMessage(event);

        TechnologyModel tech = Mapper.getTech(techID);
        String techName = tech != null ? tech.localizedName(Lang.of(game)) : techID;

        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(
                player.factionButtonChecker() + "arvaxiEngineAttach_" + targetFaction + "_" + techID + "_boon",
                Msg.of("common.arvaxiEngine.boonSide.button"),
                Lang.of(game)));
        buttons.add(Buttons.blue(
                player.factionButtonChecker() + "arvaxiEngineAttach_" + targetFaction + "_" + techID + "_curse",
                Msg.of("common.arvaxiEngine.curseSide.button"),
                Lang.of(game)));
        buttons.add(Buttons.red(
                player.factionButtonChecker() + "deleteButtons", Msg.of("common.cancel.button"), Lang.of(game)));

        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.arvaxiBreakthrough.chooseWhichSideMobilizationEngine")
                                        .with("techName", String.valueOf(techName)),
                                Lang.of(game),
                                game),
                buttons);
    }

    @ButtonHandler("arvaxiEngineAttach_")
    private static void attachEngine(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String remainder = buttonID.replace("arvaxiEngineAttach_", "");
        int lastSep = remainder.lastIndexOf('_');
        String side = remainder.substring(lastSep + 1);
        String factionAndTech = remainder.substring(0, lastSep);
        int firstSep = factionAndTech.indexOf('_');
        String targetFaction = factionAndTech.substring(0, firstSep);
        String techID = factionAndTech.substring(firstSep + 1);

        Player target = game.getPlayerFromColorOrFaction(targetFaction);
        TechnologyModel tech = Mapper.getTech(techID);
        String techName = tech != null ? tech.localizedName(Lang.of(game)) : techID;
        String targetName = target != null ? target.getRepresentationNoPing() : targetFaction;

        String storedFaction = target != null ? target.getFaction() : targetFaction;
        game.setStoredValue(STORED_KEY, storedFaction + "_" + techID + "_" + side);
        ButtonHelper.deleteMessage(event);

        String targetRep = target != null ? target.getRepresentation() : targetName;
        String effectText = "boon".equals(side) ? BOON_TEXT : CURSE_TEXT;
        String msg = Texts.getBean()
                .render(
                        Msg.of("common.arvaxiEngine.announce")
                                .with("player", player.getRepresentationNoPing())
                                .with("side", sideName(game, side))
                                .with("target", targetRep)
                                .with("tech", techName)
                                .with("engine", btRep())
                                .with("effect", effectText),
                        Lang.of(game),
                        game);
        if (target == null) {
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
            return;
        }
        String targetMsg = Texts.getBean()
                .render(
                        Msg.of("common.arvaxiEngine.notice")
                                .with("side", sideName(game, side))
                                .with("tech", techName)
                                .with("effect", effectText),
                        Lang.of(game),
                        game);
        FoWHelper.notifyPlayerAndAffectedInFog(game, player, msg, target, targetMsg);
    }

    private static boolean canSeeTechs(Game game, Player arvaxi, Player target) {
        return !game.isFowMode() || target == arvaxi || FoWHelper.canSeeStatsOfPlayer(game, target, arvaxi);
    }
}
