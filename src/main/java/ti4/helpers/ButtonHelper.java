package ti4.helpers;

import static org.apache.commons.lang3.StringUtils.*;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.MessageTopLevelComponent;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.actionrow.ActionRowChildComponent;
import net.dv8tion.jda.api.components.actionrow.ActionRowChildComponentUnion;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.replacer.ComponentReplacer;
import net.dv8tion.jda.api.components.tree.MessageComponentTree;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.MessageReaction;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.entities.emoji.EmojiUnion;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.interactions.components.ComponentInteraction;
import net.dv8tion.jda.api.requests.restaction.ThreadChannelAction;
import net.dv8tion.jda.api.utils.FileUpload;
import net.dv8tion.jda.internal.utils.tuple.ImmutablePair;
import net.dv8tion.jda.internal.utils.tuple.Pair;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.function.Consumers;
import org.springframework.util.StringUtils;
import ti4.ResourceHelper;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.DoneButtonKind;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.TransitRiderLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.agenda.resolver.TheodisiAgendaResolver;
import ti4.discord.interactions.buttons.handlers.explore.beans.BeansExploreHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.BeansRelicHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.choir.ChoirBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.choir.ChoirLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.deep.DeepAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.deep.DeepBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.migo.MigoPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.natau.NatauLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.valhavn.ValhavnUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.KaltrimTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.SarcosaBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.SarcosaUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.XinTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.frmisc.xyrix.XyrixPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.frmisc.xyrix.XyrixTomeHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.jotunn.JotunnAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.jotunn.JotunnLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.aeterna.AeternaAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.aeterna.AeternaBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.oblivion.OblivionUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.ponthous.PonthousUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.scrapyard.ScrapyardAbilitiesHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.stoneborn.StonebornTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.stoneborn.StonebornUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thurviali.ThurvialiTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thurviali.ThurvialiUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.vanguard.VanguardUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.verydith.VerydithLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.xytheris.XytherisAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.xytheris.XytherisLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.arvaxi.ArvaxiBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.kalora.KaloraUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.lunarium.LunariumAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.tyris.TyrisAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.tyris.TyrisBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.tyris.TyrisLeaderHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.zephyrion.ZephyrionAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.thundersedge.firmament.ObsidianPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.planet.IxthLegendaryButtonHandler;
import ti4.discord.interactions.buttons.handlers.planet.TheodisiLegendaryButtonHandler;
import ti4.discord.interactions.buttons.handlers.relics.theodisi.BlueReverieRelicHandler;
import ti4.discord.interactions.buttons.handlers.relics.theodisi.LostLegaciesRelicHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.BeansMonumentHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsBRButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsDSButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TwilightsFallMonumentsButtonHandler;
import ti4.discord.interactions.buttons.ids.ActionCardButtonRefs;
import ti4.discord.interactions.buttons.ids.AgentButtonIds;
import ti4.discord.interactions.buttons.ids.AutoAssignGroundHitsButtonIds;
import ti4.discord.interactions.buttons.ids.DifferentDestinationIds;
import ti4.discord.interactions.buttons.ids.RingButtonIds;
import ti4.discord.interactions.commands.tokens.AddTokenCommand;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.discord.interactions.selections.selectmenus.SelectFaction;
import ti4.discord.utility.DiscordThreadUtility;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Space;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.ManagedPlayer;
import ti4.helpers.DiceHelper.Die;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitState;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.helpers.bluereverie.BlueReverieTechHelper;
import ti4.helpers.thundersedge.BreakthroughCommandHelper;
import ti4.helpers.thundersedge.TeHelperAbilities;
import ti4.helpers.thundersedge.TeHelperTechs;
import ti4.helpers.thundersedge.TeHelperUnits;
import ti4.i18n.Arg;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.image.io.ImageResources;
import ti4.image.map.MapRenderPipeline;
import ti4.image.tile.SystemContextImage;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.MessageHelper;
import ti4.model.ColorModel;
import ti4.model.ExploreModel;
import ti4.model.FactionModel;
import ti4.model.MapPositionMapper;
import ti4.model.Mapper;
import ti4.model.NamedCombatModifierModel;
import ti4.model.PlanetModel;
import ti4.model.PromissoryNoteModel;
import ti4.model.PublicObjectiveModel;
import ti4.model.Source.ComponentSource;
import ti4.model.TechnologyModel;
import ti4.model.TechnologyModel.TechnologyType;
import ti4.model.TileHelper;
import ti4.model.TileModel;
import ti4.model.TileModel.TileBack;
import ti4.model.UnitModel;
import ti4.service.RemoveCommandCounterService;
import ti4.service.ShowGameService;
import ti4.service.VeiledHeartService;
import ti4.service.abilities.MahactTokenService;
import ti4.service.actioncard.CorruptionTimingService;
import ti4.service.agenda.IsPlayerElectedService;
import ti4.service.breakthrough.ParticleSynthesisService;
import ti4.service.breakthrough.ValefarZService;
import ti4.service.button.ReactionService;
import ti4.service.combat.CombatRollService;
import ti4.service.combat.CombatRollType;
import ti4.service.combat.CombatStatsService;
import ti4.service.combat.CombatUnitSelectionHelper;
import ti4.service.combat.SpaceCannonOffenceWindow;
import ti4.service.decks.ShowActionCardsService;
import ti4.service.draft.PlayerSetupService;
import ti4.service.draft.PlayerSetupState;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.ColorEmojis;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.PlanetEmojis;
import ti4.service.emoji.SourceEmojis;
import ti4.service.emoji.TechEmojis;
import ti4.service.emoji.TileEmojis;
import ti4.service.emoji.UnitEmojis;
import ti4.service.explore.ExploreService;
import ti4.service.fow.BlindSelectionService;
import ti4.service.fow.FOWCombatThreadMirroring;
import ti4.service.fow.FOWPlusService;
import ti4.service.fow.GMService;
import ti4.service.fow.PlanetTargetService;
import ti4.service.game.GameColorsService;
import ti4.service.game.MonumentsService;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.leader.UnlockLeaderService;
import ti4.service.leader.agent.modules.NaazAgent;
import ti4.service.leader.agent.modules.homebrew.CheiranAgent;
import ti4.service.leader.agent.modules.homebrew.FreeSystemsAgent;
import ti4.service.leader.agent.modules.homebrew.KhraskAgent;
import ti4.service.leader.agent.modules.homebrew.LanefirAgent;
import ti4.service.leader.agent.modules.homebrew.LiZhoAgent;
import ti4.service.leader.agent.modules.homebrew.OlradinAgent;
import ti4.service.leader.agent.modules.homebrew.theodisi.RevenantStratumAgent;
import ti4.service.leader.genome.ExperimentalGenome;
import ti4.service.leader.genome.homebrew.tknova.SwarmGenome;
import ti4.service.map.RefractureRulesService;
import ti4.service.map.SystemPickerService;
import ti4.service.megagame.MegagameGroupService;
import ti4.service.megagame.MegagameScThreads;
import ti4.service.megagame.MegagameWarnings;
import ti4.service.milty.MiltyDraftTile;
import ti4.service.objectives.CustomObjective;
import ti4.service.planet.AddPlanetService;
import ti4.service.planet.PlanetService;
import ti4.service.strategycard.StrategyCardThreads;
import ti4.service.tech.ShowTechDeckService;
import ti4.service.transaction.HubrisAllianceRule;
import ti4.service.transaction.SendDebtService;
import ti4.service.transaction.SendPromissoryService;
import ti4.service.turn.EndTurnService;
import ti4.service.turn.StartTurnMessages;
import ti4.service.turn.StartTurnService;
import ti4.service.turn.TurnMessages;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.CheckUnitContainmentService;
import ti4.service.unit.RemoveUnitService;
import ti4.spring.api.image.GameImageService;
import ti4.spring.context.SpringContext;
import ti4.website.AsyncTi4WebsiteHelper;

@UtilityClass
public class ButtonHelper {

    private static final int AC_HAND_LIMIT = 7;
    private static final int SANCTIONS_AC_HAND_LIMIT = 3;
    private static final int ABSOL_SANCTIONS_FAVOURED_AC_HAND_LIMIT = 5;
    private static final int UNLIMITED_AC_HAND = 999;

    public static void deleteTheOneButton(GenericInteractionCreateEvent event) {
        if (event instanceof ButtonInteractionEvent) {
            deleteButtonAndDeleteMessageIfEmpty(event);
        }
    }

    public static List<Tile> getTilesOfPlayersSpecificUnits(Game game, Player p1, Units.UnitType... type) {
        var unitTypes = new ArrayList<Units.UnitType>();
        Collections.addAll(unitTypes, type);

        return game.getTileMap().values().stream()
                .filter(t -> t.containsPlayersUnitsWithKeyCondition(p1, unit -> unitTypes.contains(unit.unitType())))
                .toList();
    }

    public static String getButtonRepresentation(Button button) {
        return getButtonRepresentation(button, true);
    }

    public static String getButtonRepresentation(Button button, boolean includeId) {
        String id = button.getCustomId();
        String label = button.getLabel();
        EmojiUnion emoji = button.getEmoji();
        return (emoji != null ? emoji.getFormatted() : "") + "__**" + (label.isEmpty() ? " " : label) + "**__"
                + (includeId ? "  `[" + id + "]`" : "");
    }

    public static boolean doesPlayerHaveFSHere(String flagshipID, Player player, Tile tile) {
        if (tile == null || tile.getSpaceUnitHolder().getUnitCount(UnitType.Flagship, player.getColor()) < 1) {
            return false;
        }
        return ValefarZService.hasFlagshipAbility(player.getGame(), player, flagshipID);
    }

    public static boolean doesPlayerHaveMechHere(String mechID, Player player, Tile tile) {
        return doesPlayerHaveUnitHere(mechID, player, tile);
    }

    public static boolean doesPlayerHaveUnitHere(String unitID, Player player, Tile tile) {
        UnitModel model = Mapper.getUnit(unitID);
        if (model == null || !player.hasUnit(unitID) || tile == null) {
            return false;
        }
        for (UnitHolder uH : tile.getUnitHolders().values()) {
            if (uH.getUnitCount(model.getUnitType(), player.getColor()) > 0) {
                return true;
            }
        }

        return false;
    }

    public static Tile getTileWithCoatl(Game game) {
        Tile tileC = null;
        if (!game.isOrdinianC1Mode()) {
            return null;
        }
        for (Tile tile : game.getTileMap().values()) {
            if (tile.getSpaceUnitHolder().getTokenList().contains("token_custc1.png")
                    || tile.getSpaceUnitHolder().getTokenList().contains("token_custvpc1.png")) {
                return tile;
            }
        }
        return null;
    }

    public static boolean isCoatlHealed(Game game) {

        return (getTileWithCoatl(game) != null)
                && !getTileWithCoatl(game).getSpaceUnitHolder().getTokenList().contains("token_custc1.png");
    }

    public static Player getPlayerWhoControlsCoatl(Game game) {
        Player controller = null;
        Tile tile = getTileWithCoatl(game);
        if (!game.isOrdinianC1Mode() || tile == null) {
            return null;
        }
        for (Player p2 : game.getRealPlayers()) {
            if (FoWHelper.playerHasActualShipsInSystem(p2, tile)) {
                return p2;
            }
        }
        return null;
    }

    private static String render(Msg msg, SupportedLanguage lang, Game game) {
        return Texts.getBean().render(msg, lang, game);
    }

    private static void sendToCorrectChannel(Player player, Msg msg) {
        MessageHelper.sendMessageToCorrectChannel(player, msg);
    }

    private static void sendToCorrectChannel(Player player, Msg msg, List<Button> buttons) {
        MessageHelper.sendMessageToCorrectChannelWithButtons(player, msg, buttons);
    }

    private static void sendToCardsInfo(Player player, Msg msg, List<Button> buttons) {
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(), msg, Lang.of(player), player.getGame(), buttons);
    }

    private static Arg.Value planetArg(String planet, Game game) {
        return Arg.raw(Helper.getPlanetRepresentation(planet, game));
    }

    private static Arg.Value systemArg(Tile tile, Game game, Player player) {
        return Arg.raw(tile.getRepresentationForButtons(game, player));
    }

    private static Arg.Value nameArg(Player player) {
        return Arg.raw(player.getRepresentation());
    }

    private static Arg.Value unfoggedArg(Player player) {
        return Arg.raw(player.getRepresentationUnfogged());
    }

    private static Arg.Value emojiArg(Player player) {
        return Arg.raw(player.getFactionEmoji());
    }

    private static String infantryGroup(int amount) {
        return amount <= 10 ? UnitEmojis.infantry.toString().repeat(amount) : UnitEmojis.infantry + "×" + amount;
    }

    public static void resolveInfantryRemoval(Player player, int totalAmount, Tile tile) {

        if (player.hasUnit("tf-yinclone")) {
            sendToCorrectChannel(
                    player,
                    Msg.of("combat.infantry.autoRevived.statusPhase")
                            .with("units", Arg.raw(infantryGroup(totalAmount))));
            player.setStasisInfantry(player.getStasisInfantry() + totalAmount);
        }
        Game game = player.getGame();
        if (game.isTwilightsFallMode() && tile != null) {
            for (Player p2 : game.getRealPlayersExcludingThis(player)) {
                if (p2.ownsUnit("tf-vortexer")) {
                    for (String pos : Adjacency.of(game, p2).withSelf().into(tile.getPosition())) {
                        if (game.getTileByPosition(pos).getSpaceUnitHolder().getUnitCount(UnitType.Carrier, p2) > 0) {
                            ButtonHelperFactionSpecific.cabalEatsUnit(player, game, p2, totalAmount, "infantry", null);
                            break;
                        }
                    }
                }
            }
        }
        if (player.getUnitsOwned().contains("pharadn_infantry")
                || player.getUnitsOwned().contains("pharadn_infantry2")) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    (totalAmount <= 10
                                    ? UnitEmojis.infantry.toString().repeat(totalAmount)
                                    : UnitEmojis.infantry + "×" + totalAmount)
                            + " died and were captured.");
            AddUnitService.addUnits(
                    null, player.getNomboxTile(), player.getGame(), player.getColor(), totalAmount + " infantry");
            if (game.getPhaseOfGame().contains("action")
                    && totalAmount > 1
                    && player.hasUnit("pharadn_mech")
                    && !isLawInPlay(game, "articles_war")
                    && getNumberOfUnitsOnTheBoard(game, player, "mech", true) < 4) {
                String message3 = Texts.getBean()
                        .render(
                                Msg.of("common.gameplay.drop").with("player", player.getRepresentation()),
                                Lang.of(game),
                                game);
                List<Button> buttons = new ArrayList<>(
                        Helper.getPlanetPlaceUnitButtons(player, game, "mech", "placeOneNDone_skipbuild"));
                buttons.add(Buttons.red("deleteButtons", Msg.of("common.gameplay.declineDrop.button"), Lang.of(game)));
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message3, buttons);
            }
        }
        if (player.hasAbility("phoenix_rising")) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    (totalAmount <= 10
                                    ? UnitEmojis.infantry.toString().repeat(totalAmount)
                                    : UnitEmojis.infantry + "×" + totalAmount)
                            + " died and were captured.");
            AddUnitService.addUnits(
                    null, player.getNomboxTile(), player.getGame(), player.getColor(), totalAmount + " infantry");
        }
    }

    public static void resolveInfantryDestroy(Player player, int totalAmount, Tile tile) {
        resolveInfantryRemoval(player, totalAmount, tile);
        if (totalAmount <= 0
                || (!player.hasInf2Tech()
                        && !player.hasUnit("mahact_infantry")
                        && !player.hasUnit("tk-twilightlegionnaire"))) return;
        if (player.getUnitsOwned().contains("pharadn_infantry")
                || player.getUnitsOwned().contains("pharadn_infantry2")
                || player.hasAbility("phoenix_rising")
                || player.hasUnit("death_commandos3")
                || player.hasUnit("tf-yinclone")) return;

        if (player.hasTech("cl2")) {
            ButtonHelperFactionSpecific.offerMahactInfButtons(player, player.getGame());
            sendToCorrectChannel(
                    player,
                    Msg.of("combat.infantry.autoRevived.homeSystem")
                            .with("units", Arg.raw(infantryGroup(totalAmount))));
            player.setStasisInfantry(player.getStasisInfantry() + totalAmount);
            return;
        } else {
            if (player.hasUnit("mahact_infantry") || player.hasUnit("tk-twilightlegionnaire")) {
                ButtonHelperFactionSpecific.offerMahactInfButtons(player, player.getGame());
                return;
            }
        }
        if (player.hasTech("dsqhetinf")) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    (totalAmount <= 10
                                    ? UnitEmojis.infantry.toString().repeat(totalAmount)
                                    : UnitEmojis.infantry + "×" + totalAmount)
                            + " died and auto-revived. You will be able to place all of these units on a planet with your space docks at the beginning of your turn.");
            player.setStasisInfantry(player.getStasisInfantry() + totalAmount);
            return;
        }

        int reviveTarget = (player.hasTech("so2") || player.hasTech("tf-specops")) ? 5 : 6;
        if (player.getGame().playerHasLeaderUnlockedOrAlliance(player, "valhavncommander")) {
            reviveTarget -= getNumberOfUnitsOnTheBoard(player.getGame(), player, "pds", false);
        }
        reviveTarget = Math.max(1, reviveTarget);

        if (totalAmount == 1) {
            Die dice = new Die(reviveTarget);
            if (dice.isSuccess()) {
                player.setStasisInfantry(player.getStasisInfantry() + 1);
            }
            Msg message = Msg.of("combat.infantry.revive.one")
                    .with("unit", Arg.raw(UnitEmojis.infantry.toString()))
                    .with("die", Arg.raw(dice.getGreenDieIfSuccessOrRedDieIfFailure()))
                    .with("result", Arg.raw(dice.isSuccess() ? "success" : "failure"));
            SupportedLanguage lang = Lang.forCorrectChannel(player);
            String text = render(message, lang, player.getGame());
            if (!dice.isSuccess() && RandomHelper.isOneInX(20)) {
                text += render(
                        Msg.of("combat.infantry.revive.forgotten")
                                .with("pronoun", Arg.raw(RandomHelper.isOneInX(2) ? "his" : "her"))
                                .with("feature", Arg.raw(RandomHelper.isOneInX(2) ? "face" : "name")),
                        lang,
                        player.getGame());
            }
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), text);
            return;
        }

        while (totalAmount > 0) {
            int amount = totalAmount;
            if (totalAmount > 50) {
                int batches = (totalAmount - 1) / 50 + 1;
                amount = totalAmount / batches;
            }

            StringBuilder dice = new StringBuilder();
            int revive = 0;
            for (int x = 0; x < amount; x++) {
                Die die = new Die(reviveTarget);
                dice.append(die.getGreenDieIfSuccessOrRedDieIfFailure());
                revive += die.isSuccess() ? 1 : 0;
            }
            int failed = amount - revive;
            String outcome = revive == 0 ? "none" : failed == 0 ? "all" : "some";
            sendToCorrectChannel(
                    player,
                    Msg.of("combat.infantry.revive.many")
                            .with("units", Arg.raw(infantryGroup(amount)))
                            .with("dice", Arg.raw(dice.toString()))
                            .with("outcome", Arg.raw(outcome))
                            .with("survivors", Arg.raw(revive == 0 ? "" : infantryGroup(revive))));
            player.setStasisInfantry(player.getStasisInfantry() + revive);
            totalAmount -= amount;
        }
    }

    public static List<Button> getDacxiveButtons(String planet, Player player) {
        List<Button> buttons = new ArrayList<>();
        SupportedLanguage lang = Lang.forCorrectChannel(player);
        buttons.add(Buttons.green(
                player.factionButtonChecker() + "dacxive_" + planet, Msg.of("combat.dacxive.resolve.button"), lang));
        buttons.add(Buttons.red(
                player.factionButtonChecker() + "deleteButtons", Msg.of("combat.dacxive.decline.button"), lang));
        return buttons;
    }

    public static List<Button> getScavengerExosButtons(Player player) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(
                "draw_1_ACDelete",
                Msg.of("common.gameplay.draw.button"),
                Lang.of(player.getGame()),
                FactionEmojis.vaylerian));
        buttons.add(Buttons.red(
                player.factionButtonChecker() + "deleteButtons",
                Msg.of("common.gameplay.skipExos.button"),
                Lang.of(player.getGame())));
        return buttons;
    }

    public static List<Button> getForcedPNSendButtons(Game game, Player receiver, Player sender) {
        return getForcedPNSendButtons(game, receiver, sender, "naaluHeroSend_");
    }

    public static List<Button> getAgreedPNSendButtons(Game game, Player receiver, Player sender) {
        // TODO: normal games still block an agreed generic promissory note trade with Astromantic Cloak (Steel),
        //  which should only stop forced takes.
        if (!game.isFowMode()) return getForcedPNSendButtons(game, receiver, sender);
        return getPNSendButtons(game, receiver, sender, "naaluHeroSend_");
    }

    private static List<Button> getForcedPNSendButtons(Game game, Player receiver, Player sender, String buttonPrefix) {
        if (XinTechHandler.hasAstromanticCloakSteel(sender)) {
            MessageHelper.sendMessageToChannel(
                    receiver.getCorrectChannel(),
                    receiver.getRepresentation() + ", you cannot forcibly take "
                            + sender.getRepresentationNoPing() + "'s Promissory Notes"
                            + (game.isFowMode() ? "." : " because they have _Astromantic Cloak (Steel)_!"));
            return new ArrayList<>();
        }
        return getPNSendButtons(game, receiver, sender, buttonPrefix);
    }

    private static List<Button> getPNSendButtons(Game game, Player receiver, Player sender, String buttonPrefix) {
        List<Button> stuffToTransButtons = new ArrayList<>();
        String idNPC = "";
        List<String> nullOwnerPNs = new ArrayList<>();
        for (String pnShortHand : sender.getPromissoryNotes().keySet()) {
            if (sender.getPromissoryNotesInPlayArea().contains(pnShortHand)
                    || HubrisAllianceRule.hidesFromSender(game, receiver, pnShortHand)) {
                continue;
            }
            if (game.isNoSwapMode()) {
                if (pnShortHand.endsWith("sftt")
                        && sender.getPromissoryNotesInPlayArea().contains(receiver.getColor() + "_sftt")) {
                    continue;
                }
            }
            PromissoryNoteModel promissoryNote = Mapper.getPromissoryNote(pnShortHand);
            Player owner = game.getPNOwner(pnShortHand);
            if (owner == null) {
                nullOwnerPNs.add(pnShortHand);
                continue;
            }
            String pnPayload =
                    receiver.getFaction() + "_" + sender.getPromissoryNotes().get(pnShortHand);
            Button transact;
            if (game.isFowMode()) {
                transact = Buttons.green(
                        buttonPrefix + pnPayload,
                        PromissoryNoteHelper.ownerColorPrefix(owner, pnShortHand) + promissoryNote.getName());
            } else {
                idNPC = "naaluHeroSend_" + pnPayload;
                transact = Buttons.green(buttonPrefix + pnPayload, promissoryNote.getName(), owner.getFactionEmoji());
            }
            stuffToTransButtons.add(transact);
        }
        for (String pn : nullOwnerPNs) {
            sender.removePromissoryNote(pn);
        }

        if (sender.isNpc() && !idNPC.isEmpty()) {
            ButtonHelperHeroes.resolveNaaluHeroSend(sender, game, idNPC, null);
        }
        return stuffToTransButtons;
    }

    public static void sendForcedPNSendButtonsToOtherPlayers(Game game, Player receiver, String instructions) {
        sendForcedPNSendButtonsToOtherPlayers(game, receiver, instructions, "naaluHeroSend_");
    }

    public static List<Player> sendForcedPNSendButtonsToOtherPlayers(
            Game game, Player receiver, String instructions, String buttonPrefix) {
        List<Player> playersAwaitingChoice = new ArrayList<>();
        for (Player sender : game.getRealPlayers()) {
            if (sender == receiver) {
                continue;
            }
            List<Button> stuffToTransButtons = getForcedPNSendButtons(game, receiver, sender, buttonPrefix);
            String message = sender.getRepresentationUnfogged() + ", " + instructions;
            MessageHelper.sendMessageToChannelWithButtons(sender.getCardsInfoThread(), message, stuffToTransButtons);
            if (!stuffToTransButtons.isEmpty() && !sender.isNpc()) {
                playersAwaitingChoice.add(sender);
            }
        }
        return playersAwaitingChoice;
    }

    public static boolean shouldKeleresRiderExist(Game game) {
        return game.getPNOwner("ridera") != null
                || game.getPNOwner("riderm") != null
                || game.getPNOwner("riderx") != null
                || game.getPNOwner("rider") != null;
    }

    public static void rollMykoMechRevival(Game game, Player player) {
        String msg;
        if (game.isTwilightsFallMode()) {
            Die d1 = new Die(5);
            msg = player.getFactionEmoji() + UnitEmojis.mech + " rolled a "
                    + d1.getGreenDieIfSuccessOrRedDieIfFailure();
            if (d1.isSuccess()) {
                msg +=
                        " and revived. You will be prompted to place 1 mech on a home system planet at the start of your turn.";
                ButtonHelperFactionSpecific.increaseMykoMech(game, player);
            } else {
                msg += " and failed. No revival.";
            }
        } else {
            Die d1 = new Die(6);
            msg = player.getFactionEmoji() + UnitEmojis.mech + " rolled a "
                    + d1.getGreenDieIfSuccessOrRedDieIfFailure();
            if (d1.isSuccess()) {
                msg +=
                        " and revived. You will be prompted to replace 1 infantry with 1 mech at the start of your turn.";
                ButtonHelperFactionSpecific.increaseMykoMech(game, player);
            } else {
                msg += " and failed. No revival.";
            }
        }
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
    }

    @ButtonHandler("pingGame")
    public static void pingGame(Game inferredGame, ButtonInteractionEvent event, Player player, String buttonID) {
        Game gameToPing = inferredGame;
        // Prefer the game encoded in the button id here, because inferredGame only works when the button was pressed
        // from that game's channel.
        if (gameToPing == null && buttonID.startsWith("pingGame_")) {
            gameToPing = GameManager.reload(buttonID.replace("pingGame_", ""));
        }
        if (gameToPing == null) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean()
                            .render(Msg.of("common.gameplay.gameMissing"), Lang.of(event, inferredGame), inferredGame));
            return;
        }

        Guild gameGuild = gameToPing.getGuild();
        if (gameGuild == null) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.gameplay.noServer").with("name", gameToPing.getName()),
                                    Lang.of(gameToPing),
                                    gameToPing));
            return;
        }

        Helper.fixGameChannelPermissions(gameGuild, gameToPing);
        MessageHelper.sendMessageToChannel(
                gameToPing.getBotMapUpdatesThread(),
                Texts.getBean()
                        .render(
                                Msg.of("common.gameplay.ping").with("ping", gameToPing.getPing()),
                                Lang.of(gameToPing),
                                gameToPing));
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Texts.getBean().render(Msg.of("common.gameplay.attempted"), Lang.of(gameToPing), gameToPing));
    }

    @ButtonHandler("resendInvite")
    public static void pingGame(Game game, ButtonInteractionEvent event, String buttonID) {
        Guild guild = event.getJDA().getGuildById(buttonID.replace("resendInvite_", ""));
        if (guild == null) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("common.gameplay.guild"), Lang.of(game), game));
            return;
        }
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.gameplay.invite").with("url", Helper.getGuildInviteURL(guild, 15)),
                                Lang.of(game),
                                game));
    }

    @ButtonHandler("statusInfRevival_")
    public static void placeInfantryFromRevival(
            Game game, ButtonInteractionEvent event, Player player, String buttonID) {
        String planet = buttonID.split("_")[1];
        String amount;
        if (countMatches(buttonID, "_") > 1) {
            amount = buttonID.split("_")[2];
        } else {
            amount = "1";
        }

        Tile tile = game.getTileFromPlanet(planet);
        UnitHolder planetHolder = game.getUnitHolderFromPlanet(planet);
        if (player.hasTech("dsqhetinf")
                && !BeansMonumentHandler.isValhavnMonumentPlanet(game, player, planet)
                && (planetHolder == null || planetHolder.getUnitCount(UnitType.Spacedock, player) == 0)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("common.gameplay.commando"), Lang.of(game), game));
            return;
        }
        AddUnitService.addUnits(event, tile, game, player.getColor(), amount + " inf " + planet);
        player.setStasisInfantry(player.getStasisInfantry() - Integer.parseInt(amount));
        sendToCorrectChannel(
                player,
                Msg.of("combat.infantry.placedRevived")
                        .with("player", Arg.raw(player.getFactionEmoji()))
                        .with("amount", Arg.raw(amount))
                        .with("planet", Arg.raw(Helper.getPlanetRepresentation(planet, game)))
                        .with("left", Arg.raw(String.valueOf(player.getStasisInfantry()))));
        if (player.getStasisInfantry() == 0) {
            deleteMessage(event);
        }
    }

    public static MessageChannel getSCFollowChannel(Game game, Player player, int scNum) {
        if (scNum < 1 || scNum > 8) {
            return player.getCorrectChannel();
        }
        String threadName = StrategyCardThreads.threadName(game, getStratName(getStratName(scNum), game));
        List<ThreadChannel> threadChannels = game.getMainGameChannel().getThreadChannels();
        for (ThreadChannel threadChannel_ : threadChannels) {
            if (threadChannel_.getName().equalsIgnoreCase(threadName)) {
                return threadChannel_;
            }
        }
        List<ThreadChannel> hiddenThreadChannels =
                game.getActionsChannel().retrieveArchivedPublicThreadChannels().complete();
        for (ThreadChannel threadChannel_ : hiddenThreadChannels) {
            if (threadChannel_.getName().equalsIgnoreCase(threadName)) {
                return threadChannel_;
            }
        }
        return player.getCorrectChannel();
    }

    public static Set<String> getTypesOfPlanetPlayerHas(Game game, Player player) {
        Set<String> types = new HashSet<>();
        for (String planet : player.getPlanetsAllianceMode()) {
            Planet unitHolder = game.getPlanetsInfo().get(planet);
            if (unitHolder == null) continue;

            types.addAll(unitHolder.getPlanetTypes());
        }
        return types;
    }

    public static List<Button> getPlaceStatusInfButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        int infCount = player.getStasisInfantry();
        if (infCount == 0) {
            return buttons;
        }
        Tile tile = player.getHomeSystemTile();
        if (tile == null) {
            return buttons;
        }
        int middleVal = (int) Math.round(Math.sqrt(infCount));
        SupportedLanguage lang = Lang.of(player);
        for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
            if (unitHolder instanceof Planet && !((Planet) unitHolder).isSpaceStation(game)) {
                if (player.getPlanets().contains(unitHolder.getName())) {
                    String prefixID = player.factionButtonChecker() + "statusInfRevival_" + unitHolder.getName() + "_";
                    String planetName = Helper.getPlanetRepresentation(unitHolder.getName(), game);
                    buttons.add(Buttons.green(prefixID + "1", placeRevivedLabel(1, planetName), lang));
                    if (middleVal > 1) {
                        buttons.add(
                                Buttons.green(prefixID + middleVal, placeRevivedLabel(middleVal, planetName), lang));
                    }
                    if (infCount > 1) {
                        buttons.add(Buttons.green(prefixID + infCount, placeRevivedLabel(infCount, planetName), lang));
                    }
                }
            }
        }
        addValhavnMonumentInfantryRevivalButtons(buttons, game, player, infCount);
        if (player.ownsUnit("cymiae_infantry2") || player.ownsUnit("tf-yinclone")) {
            buttons = new ArrayList<>();
            for (String planet : player.getPlanets()) {
                if (game.getTileFromPlanet(planet) != null) {
                    buttons.add(Buttons.green(
                            "statusInfRevival_" + planet + "_1",
                            Msg.of("combat.infantry.placeOneAnywhere.button")
                                    .with("planet", Arg.raw(Helper.getPlanetRepresentation(planet, game))),
                            lang));
                }
            }
            addValhavnMonumentInfantryRevivalButtons(buttons, game, player, 1);
        }
        if (player.hasTech("dsqhetinf")) {
            buttons = new ArrayList<>();
            for (String planet : player.getPlanets()) {
                if (game.getTileFromPlanet(planet) != null
                        && game.getUnitHolderFromPlanet(planet).getUnitCount(UnitType.Spacedock, player) > 0) {
                    buttons.add(Buttons.green(
                            "statusInfRevival_" + planet + "_1",
                            "Place 1 Infantry On " + Helper.getPlanetRepresentation(planet, game)));
                    if (infCount > 1) {
                        buttons.add(Buttons.green(
                                "statusInfRevival_" + planet + "_" + infCount,
                                "Place " + infCount + " Infantry On " + Helper.getPlanetRepresentation(planet, game)));
                    }
                }
            }
            addValhavnMonumentInfantryRevivalButtons(buttons, game, player, infCount);
        }
        return buttons;
    }

    private static Msg placeRevivedLabel(int count, String planetName) {
        return Msg.of("combat.infantry.placeRevived.button")
                .with("count", Arg.raw(String.valueOf(count)))
                .with("planet", Arg.raw(planetName));
    }

    private static void addValhavnMonumentInfantryRevivalButtons(
            List<Button> buttons, Game game, Player player, int infantryCount) {
        Tile monumentTile = MonumentsService.getMonumentTile(game, player, "valhavn_monument");
        if (monumentTile == null) {
            return;
        }
        for (Planet planet : monumentTile.getPlanetUnitHolders()) {
            if (!BeansMonumentHandler.isValhavnMonumentPlanet(game, player, planet.getName())) {
                continue;
            }
            String prefix = player.factionButtonChecker() + "statusInfRevival_" + planet.getName() + "_";
            if (buttons.stream().anyMatch(button -> button.getCustomId().startsWith(prefix))) {
                continue;
            }
            String suffix = " Infantry on " + Helper.getPlanetRepresentation(planet.getName(), game);
            buttons.add(Buttons.green(prefix + "1", "Place 1" + suffix));
            if (infantryCount > 1) {
                buttons.add(Buttons.green(prefix + infantryCount, "Place " + infantryCount + suffix));
            }
        }
    }

    public static List<Button> getExhaustButtonsWithTG(Game game, Player player) {
        return getExhaustButtonsWithTG(game, player, "both");
    }

    public static List<Button> getExhaustButtonsWithTG(Game game, Player player, String whatIsItFor) {
        List<Button> buttons = Helper.getPlanetExhaustButtons(player, game, whatIsItFor);
        if (whatIsItFor.contains("tgsonly")) {
            buttons = new ArrayList<>();
        }
        SupportedLanguage lang = Lang.forCorrectChannel(player);
        if (player.getTg() > 0
                || (game.playerHasLeaderUnlockedOrAlliance(player, "titanscommander")
                        && !whatIsItFor.contains("inf"))) {
            buttons.add(Buttons.red("reduceTG_1_" + whatIsItFor, spendLabel("tradeGoods", 1), lang));
        }
        if (player.getTg() > 1) {
            buttons.add(Buttons.red("reduceTG_2_" + whatIsItFor, spendLabel("tradeGoods", 2), lang));
        }
        if (player.getTg() > 2) {
            buttons.add(Buttons.red("reduceTG_3_" + whatIsItFor, spendLabel("tradeGoods", 3), lang));
        }
        buttons.addAll(BeansRelicHandler.getHamitsTreasurePaymentButtons(game, player, whatIsItFor));
        if (KaltrimTechHandler.canSpendCapturedInfantry(player)) {
            buttons.add(KaltrimTechHandler.getSpendCapturedInfantryButton(player, whatIsItFor));
        }
        if (player.hasUnexhaustedLeader("keleresagent") && player.getCommodities() > 0) {
            buttons.add(Buttons.red("reduceComm_1_" + whatIsItFor, spendLabel("commodities", 1), lang));
        }
        if (player.hasUnexhaustedLeader("keleresagent") && player.getCommodities() > 1) {
            buttons.add(Buttons.red("reduceComm_2_" + whatIsItFor, spendLabel("commodities", 2), lang));
        }
        if (player.hasUnexhaustedLeader("olradinagent")) {
            buttons.add(OlradinAgent.button(player));
        }
        if (player.getNombox().hasUnits()
                && !whatIsItFor.contains("inf")
                && !whatIsItFor.contains("both")
                && (player.hasAbility("amalgamation")
                        || player.hasAbility("devour")
                        || player.hasAbility("riftmeld"))) {
            buttons.add(Buttons.gray(
                    "getReleaseButtons", Msg.of("common.browse.release.button"), Lang.of(game), FactionEmojis.Cabal));
        }
        if (player.hasUnexhaustedLeader("experimentalagent") && !whatIsItFor.contains("inf")) {
            buttons.add(ExperimentalGenome.button(player));
        }
        if (player.getNombox().hasUnits() && player.hasAbility("mark_of_pharadn")) {
            buttons.add(Buttons.gray(
                    "getReleaseButtons", Msg.of("common.browse.release.button"), Lang.of(game), FactionEmojis.pharadn));
        }
        if ("res".equalsIgnoreCase(whatIsItFor)
                && TwilightsFallMonumentsButtonHandler.canSpendBlacktfCapturedInfantry(game, player)) {
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + "spendBlacktfCapturedInfantry",
                    Msg.of("common.browse.captured.button"),
                    Lang.of(game),
                    FactionEmojis.blacktf));
        }
        if (player.getNombox().hasUnits() && (player.hasAbility("forged_in_fire"))) {
            buttons.add(Buttons.gray(
                    "getReleaseButtons", Msg.of("common.browse.release.button"), Lang.of(game), FactionEmojis.ashen));
        }
        if (player.hasUnexhaustedLeader("khraskagent")
                && (whatIsItFor.contains("inf") || whatIsItFor.contains("both"))) {
            buttons.add(KhraskAgent.button(player));
        }
        if (player.hasAbility("diplomats")
                && !ButtonHelperAbilities.getDiplomatButtons(game, player).isEmpty()) {
            buttons.add(Buttons.gray(
                    "getDiplomatsButtons",
                    Msg.of("common.browse.diplomats.button"),
                    Lang.of(game),
                    FactionEmojis.freesystems));
        }
        if (whatIsItFor.contains("tech") && MigoPromissoryHandler.hasExtractionScience(player, game)) {
            buttons.add(MigoPromissoryHandler.getExtractionScienceSpendButton(player, whatIsItFor));
        }
        if ((whatIsItFor.contains("res") || whatIsItFor.contains("both"))
                && player.hasUnlockedBreakthrough("tyrisbt")) {
            TyrisBreakthroughHandler.getPlaceButton(player, game).ifPresent(buttons::add);
        }
        buttons.add(Buttons.gray("resetSpend_" + whatIsItFor, Msg.of("turn.payment.resetSpend.button"), lang));
        return buttons;
    }

    private static Msg spendLabel(String what, int count) {
        return Msg.of("turn.payment.spend.button").with("what", Arg.raw(what)).with("count", Arg.count(count));
    }

    private static Msg readyLabel(String name) {
        return Msg.of("turn.ready.button").with("name", Arg.raw(name));
    }

    public static List<Player> getPlayersWhoHaveNoSC(Player player, Game game) {
        List<Player> playersWhoDontHaveSC = new ArrayList<>();
        for (Player p2 : game.getRealPlayers()) {
            if (!p2.getSCs().isEmpty() || p2 == player) {
                continue;
            }
            playersWhoDontHaveSC.add(p2);
        }
        if (playersWhoDontHaveSC.isEmpty()) {
            playersWhoDontHaveSC.add(player);
        }
        return playersWhoDontHaveSC;
    }

    public static List<Player> getPlayersWhoHaventReacted(String messageId, Game game) {
        if (messageId == null || "".equalsIgnoreCase(messageId)) {
            return Collections.emptyList();
        }
        TextChannel mainGameChannel = game.getMainGameChannel();
        if (mainGameChannel == null) {
            return Collections.emptyList();
        }
        List<Player> playersWhoAreMissed = new ArrayList<>();
        try {
            Message mainMessage =
                    mainGameChannel.retrieveMessageById(messageId).completeAfter(100, TimeUnit.MILLISECONDS);
            for (Player player : game.getPlayers().values()) {
                if (!player.isRealPlayer()) {
                    continue;
                }

                String faction = player.getFaction();
                if (faction == null || faction.isEmpty() || "null".equals(faction)) {
                    continue;
                }

                Emoji reactionEmoji = Helper.getPlayerReactionEmoji(game, player, messageId);
                MessageReaction reaction = mainMessage.getReaction(reactionEmoji);
                if (reaction == null) {
                    playersWhoAreMissed.add(player);
                }
            }
            return playersWhoAreMissed;
        } catch (Exception e) {
            return playersWhoAreMissed;
        }
    }

    public static String playerHasDMZPlanet(Player player, Game game) {
        String dmzPlanet = "no";
        for (String planet : player.getPlanets()) {
            if (planet.contains("custodia")
                    || planet.contains("ghoti")
                    || planet.startsWith("ocean")
                    || planet.startsWith("bannerhall")) {
                continue;
            }
            Planet p = game.getPlanetsInfo().get(planet);
            if (p == null) {
                BotLogger.warning(new LogOrigin(player), "Null unitholder for planet " + planet);
                continue;
            }
            Set<String> tokenList = p.getTokenList();
            if (tokenList.stream().anyMatch(token -> token.contains("dmz_large") || token.contains("dmz"))) {
                dmzPlanet = planet;
                break;
            }
        }
        return dmzPlanet;
    }

    public static List<Button> getTradePlanetsWithAlliancePartnerButtons(Player p1, Player receiver, Game game) {
        List<Button> buttons = new ArrayList<>();
        if (!p1.getAllianceMembers().contains(receiver.getFaction())) {
            return buttons;
        }
        for (String planet : p1.getPlanets()) {
            if (planet.contains("custodia") || planet.contains("ghoti")) {
                continue;
            }
            UnitHolder unitHolder = getUnitHolderFromPlanetName(planet, game);
            if (unitHolder != null && unitHolder.getUnitColorsOnHolder().contains(receiver.getColorID())) {
                String refreshed = "refreshed";
                if (p1.getExhaustedPlanets().contains(planet)) {
                    refreshed = "exhausted";
                }
                buttons.add(Buttons.gray(
                        "resolveAlliancePlanetTrade_" + planet + "_" + receiver.getFaction() + "_" + refreshed,
                        Helper.getPlanetRepresentation(planet, game)));
            }
        }
        return buttons;
    }

    public static void removeUser(
            GenericInteractionCreateEvent event, Game game, Player player, StringBuilder stringBuilder) {

        Map<String, PromissoryNoteModel> promissoryNotes = Mapper.getPromissoryNotes();
        if (player == null) return;
        if (player.getColor() == null
                || player.getFaction() == null
                || "null".equalsIgnoreCase(player.getFaction())
                || !player.isRealPlayer()
                || "".equalsIgnoreCase(player.getFaction())) {
            if (!game.isMuaatManiaMode()
                    || !player.isEliminated()) { // Muaat mania is more likely to accidentally do this
                game.removePlayer(player.getUserID());
            }
        } else {
            if (!player.getPlanetsForScoring(true).isEmpty() && !game.isConventionsOfWarAbandonedMode()) {
                MessageHelper.sendMessageToEventChannel(event, Msg.of("setup.eliminate.notEligible"), game);
                return;
            }
            if (game.getSpeakerUserID().equalsIgnoreCase(player.getUserID())) {
                boolean foundSpeaker = false;
                for (Player p4 : Helper.getSpeakerOrderFromThisPlayer(player, game)) {
                    if (foundSpeaker) {
                        game.setSpeakerUserID(p4.getUserID());
                        break;
                    }
                    if (p4 == player) {
                        foundSpeaker = true;
                    }
                }
            }
            player.setNpc(false);
            // send back all the PNs of others that the player was holding
            Set<String> pns = new HashSet<>(player.getPromissoryNotes().keySet());
            for (String pnID : pns) {
                PromissoryNoteModel pn = promissoryNotes.get(pnID);
                if (pn != null
                        && !pn.getOwner().equalsIgnoreCase(player.getColor())
                        && !pn.getOwner().equalsIgnoreCase(player.getFaction())) {
                    Player p2 = game.getPlayerFromColorOrFaction(pn.getOwner());
                    player.removePromissoryNote(pnID);
                    if (p2 == null) {
                        BotLogger.warning(
                                new LogOrigin(event),
                                "Could not find player when removing eliminated player's PN: " + pn.getOwner());
                    } else {
                        p2.setPromissoryNote(pnID);
                        PromissoryNoteHelper.sendPromissoryNoteInfo(game, p2, false);
                    }
                }
            }

            // Purge all the PNs of the eliminated player that other players were holding
            for (Player p2 : game.getPlayers().values()) {
                pns = new HashSet<>(p2.getPromissoryNotes().keySet());
                for (String pnID : pns) {
                    PromissoryNoteModel pn = promissoryNotes.get(pnID);
                    if (pn != null
                            && (pn.getOwner().equalsIgnoreCase(player.getColor())
                                    || pn.getOwner().equalsIgnoreCase(player.getFaction()))) {
                        p2.removePromissoryNote(pnID);
                        PromissoryNoteHelper.sendPromissoryNoteInfo(game, p2, false);
                    }
                }
            }
            // Remove all the players units and ccs from the board
            for (Tile tile : game.getTileMap().values()) {
                tile.removeAllUnits(player.getColor());
                if (!"null".equalsIgnoreCase(player.getColor())
                        && CommandCounterHelper.hasCC(event, player.getColor(), tile)) {
                    RemoveCommandCounterService.fromTile(player.getColor(), tile, game);
                }
            }
            // discard all of a players ACs
            Map<String, Integer> acs = new LinkedHashMap<>(player.getActionCards());
            for (Map.Entry<String, Integer> ac : acs.entrySet()) {
                game.discardActionCard(player.getUserID(), ac.getValue());
                String sb = "Player: " + player.getUserName() + " - " + "Discarded action card:" + "\n"
                        + Mapper.getActionCard(ac.getKey()).getRepresentation(game) + "\n";
                MessageHelper.sendMessageToChannel(game.getMainGameChannel(), sb);
            }
            ActionCardHelper.serveReverseEngineerButtons(game, player, new ArrayList<>(acs.keySet()));

            // release all of a players captured units
            for (Player p2 : game.getPlayers().values()) {
                ButtonHelperFactionSpecific.releaseAllUnits(player, game, p2, event);
            }

            // unscore all of a players SOs
            acs = new LinkedHashMap<>(player.getSecretsScored());
            for (int so : acs.values()) {
                game.unscoreSecretObjective(player.getUserID(), so);
            }
            // discard all of a players SOs

            acs = new LinkedHashMap<>(player.getSecrets());
            for (int so : acs.values()) {
                game.discardSecretObjective(player.getUserID(), so);
            }
            // return SCs
            Set<Integer> scs = new HashSet<>(player.getSCs());
            for (int sc : scs) {
                player.removeSC(sc);
            }
            player.setEliminated(true);
            player.setDummy(true);
            if (MegagameGroupService.isActive(game)) {
                MessageHelper.sendMessageToChannel(
                        game.getMainGameChannel(),
                        player.getFaction() + " was eliminated; the strategy card groups need a GM.\n"
                                + MegagameWarnings.asText(game));
            }
            if (!game.isFowMode()) {
                Helper.addMapPlayerPermissionsToGameChannels(event.getGuild(), game.getName());
            }
            if (game.getRealPlayers().size() == 1) {
                if (Helper.checkEndGame(game, game.getRealPlayers().getFirst())) {
                    List<Button> buttons = new ArrayList<>();
                    if (!game.isFowMode()) {
                        buttons.add(Buttons.green("gameEnd", Msg.of("status.reactions.end.button"), Lang.of(game)));
                        buttons.add(Buttons.blue("rematch", Msg.of("status.reactions.rematch.button"), Lang.of(game)));
                    } else {
                        buttons.add(Buttons.green(
                                "gameEndConfirmation", Msg.of("common.browse.endDelete.button"), Lang.of(game)));
                    }
                    buttons.add(Buttons.red("deleteButtons", Msg.of("common.browse.mistake.button"), Lang.of(game)));
                    MessageHelper.sendMessageToChannelWithButtons(
                            game.getMainGameChannel(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("common.browse.victory")
                                                    .with("ping", game.getPing())
                                                    .with(
                                                            "winner",
                                                            game.getRealPlayers()
                                                                    .getFirst()
                                                                    .getRepresentationNoPing()),
                                            Lang.of(game),
                                            game),
                            buttons);
                }
            }
        }

        Guild guild = event.getGuild();
        Member removedMember = guild.getMemberById(player.getUserID());
        List<Role> roles = guild.getRolesByName(game.getName(), true);
        if (removedMember != null && roles.size() == 1) {
            guild.removeRoleFromMember(removedMember, roles.getFirst())
                    .queue(Consumers.nop(), BotLogger::catchRestError);
        }
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.gray(
                player.factionButtonChecker() + "removePlayerPermissions_" + player.getFaction(),
                Msg.of("common.gameplay.revoke.button").with("name", player.getUserName()),
                Lang.of(game)));
        buttons.add(Buttons.red("deleteButtons", Msg.of("common.gameplay.stay.button"), Lang.of(game)));
        String msg = Texts.getBean()
                .render(
                        Msg.of("common.gameplay.leave").with("player", player.getRepresentation()),
                        Lang.of(game),
                        game);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg, buttons);
        stringBuilder.append(Texts.getBean()
                .render(
                        Msg.of("common.gameplay.eliminated")
                                .with("name", player.getUserName())
                                .with("gameName", game.getName()),
                        Lang.of(game),
                        game));
    }

    @ButtonHandler("eliminatePlayer_")
    public static void eliminatePlayer(Game game, ButtonInteractionEvent event, String buttonID) {
        Player player = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        StringBuilder stringBuilder = new StringBuilder();
        removeUser(event, game, player, stringBuilder);
        Helper.fixGameChannelPermissions(event.getGuild(), game);
        deleteMessage(event);
        MessageHelper.sendMessageToChannel(game.getActionsChannel(), stringBuilder.toString());
    }

    @ButtonHandler("rapidMobilizationSetup_")
    public static void rapidMobilization(Game game, ButtonInteractionEvent event, String buttonID) {
        Player player = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        if (event != null) {
            deleteMessage(event);
        }
        Tile tile = game.getTileByPosition(player.getPlayerStatsAnchorPosition());
        if (tile == null) {
            tile = player.getHomeSystemTile();
        }
        if (tile != null) {
            for (String pos2 : FoWHelper.getAdjacentTilesAndNotThisTile(game, tile.getPosition(), player, false)) {
                Tile tile2 = game.getTileByPosition(pos2);
                if (tile2 != null && !tile2.getUnitHolders().isEmpty()) {
                    for (UnitHolder unitHolder : tile2.getPlanetUnitHolders()) {
                        AddUnitService.addUnits(
                                null, tile2, game, player.getColor(), "1 infantry " + unitHolder.getName());
                    }
                }
            }
            player.clearExhaustedPlanets(false);
        }
        if (game.isThundersEdge()) {
            BreakthroughCommandHelper.unlockAllBreakthroughs(game, player);
        }

        List<Button> buttons2 = new ArrayList<>();
        for (String planet : player.getPlanets()) {
            buttons2.add(Buttons.gray("rapidMobilizationSD_" + planet, Helper.getPlanetRepresentation(planet, game)));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.gameplay.rapid").with("player", player.getRepresentation()),
                                Lang.of(game),
                                game),
                buttons2);

        if (player.hasAbility("propagation")) {
            List<Button> buttons = getGainCCButtons(player);
            String message = Texts.getBean()
                    .render(
                            Msg.of("common.gameplay.propagation")
                                    .with("player", player.getRepresentation())
                                    .with("tokens", player.getCCRepresentation()),
                            Lang.of(game),
                            game);
            game.setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation());
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.gameplay.researchTokens").with("player", player.getRepresentation()),
                                    Lang.of(game),
                                    game));
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
        } else {
            MessageHelper.sendMessageToChannelWithButton(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.gameplay.research").with("player", player.getRepresentation()),
                                    Lang.of(game),
                                    game),
                    Buttons.green("acquireAFreeTech", Msg.of("scs.technology.getTechnology.button"), Lang.of(game)));
            if ("nomad".equalsIgnoreCase(player.getFaction())) {
                MessageHelper.sendMessageToChannelWithButton(
                        player.getCorrectChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("common.gameplay.second").with("player", player.getRepresentation()),
                                        Lang.of(game),
                                        game),
                        Buttons.green(
                                "acquireAFreeTech", Msg.of("scs.technology.getTechnology.button"), Lang.of(game)));
            }
        }
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.gameplay.rapidDone").with("player", player.getRepresentation()),
                                Lang.of(game),
                                game));
    }

    @ButtonHandler("rapidMobilizationSD_")
    public static void rapidMobilizationSD(Game game, ButtonInteractionEvent event, String buttonID, Player player) {
        deleteMessage(event);
        String planet = buttonID.split("_")[1];
        Tile tile = game.getTileFromPlanet(planet);
        if (player.hasUnit("saar_spacedock")) {
            AddUnitService.addUnits(event, tile, game, player.getColor(), "1 spacedock");
        } else {
            AddUnitService.addUnits(event, tile, game, player.getColor(), "1 spacedock " + planet);
        }
        AddUnitService.addUnits(event, tile, game, player.getColor(), "1 flagship, 3 fighter");
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.gameplay.rapidPlaced")
                                        .with("player", player.getRepresentation())
                                        .with("planet", Helper.getPlanetRepresentation(planet, game)),
                                Lang.of(game),
                                game));
    }

    @ButtonHandler("removePlayerPermissions_")
    public static void removePlayerPermissions(Game game, ButtonInteractionEvent event, String buttonID) {
        Player player = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        List<GuildChannel> channels = event.getGuild().getChannels().stream()
                .filter(c -> c.getName().startsWith(game.getName()))
                .toList();
        for (GuildChannel channel : channels) {
            Helper.removePlayerPermissionsToGameChannel(event.getGuild(), channel, player.getUserID());
        }
        deleteMessage(event);
        MessageHelper.sendMessageToChannel(game.getActionsChannel(), "Removed Permissions");
    }

    @ButtonHandler("resolveAlliancePlanetTrade_")
    public static void resolveAllianceMemberPlanetTrade(
            Player p1, Game game, ButtonInteractionEvent event, String buttonID) {
        String dmzPlanet = buttonID.split("_")[1];
        String receiverFaction = buttonID.split("_")[2];
        String exhausted = buttonID.split("_")[3];
        Player p2 = game.getPlayerFromColorOrFaction(receiverFaction);
        if (p2 == null) {
            MessageHelper.sendMessageToChannel(
                    p1.getCorrectChannel(),
                    Texts.getBean().render(Msg.of("common.gameplay.otherPlayer"), Lang.of(game), game));
            return;
        }
        AddPlanetService.addPlanet(p2, dmzPlanet, game, event, true);
        if (!"exhausted".equalsIgnoreCase(exhausted)) {
            p2.refreshPlanet(dmzPlanet);
        }
        List<Button> goAgainButtons = new ArrayList<>();
        SupportedLanguage lang = Lang.forCorrectChannel(p1);
        Button button = Buttons.gray("transactWith_" + p2.getColor(), Msg.of("common.faction.more.button"), lang);
        Button done = Buttons.gray("finishTransaction_" + p2.getColor(), Msg.of("common.faction.finish.button"), lang);
        String ident = p1.getFactionEmojiOrColor();
        Msg message2 = Msg.of("transaction.planet.traded")
                .with("player", Arg.raw(ident))
                .with("planet", planetArg(dmzPlanet, game))
                .with("receiver", Arg.raw(p2.getFactionEmojiOrColor()));
        goAgainButtons.add(button);
        goAgainButtons.add(done);
        goAgainButtons.add(Buttons.green(
                "demandSomething_" + p2.getColor(), Msg.of("transaction.planet.expectReturn.button"), lang));
        if (!TransactionHelper.useNewTransactionModel(game)) {
            sendToCorrectChannel(p1, message2);
            sendToCardsInfo(
                    p1, Msg.of("transaction.planet.complete").with("player", Arg.raw(ident + ",")), goAgainButtons);
            MessageHelper.sendMessageToChannel(p2.getCardsInfoThread(), message2, Lang.of(p2), game);
            deleteMessage(event);
        }
    }

    @ButtonHandler("resolveDMZTrade_")
    public static void resolveDMZTrade(Player p1, Game game, ButtonInteractionEvent event, String buttonID) {
        String dmzPlanet = buttonID.split("_")[1];
        String receiverFaction = buttonID.split("_")[2];
        Player p2 = game.getPlayerFromColorOrFaction(receiverFaction);
        if (p2 == null) {
            MessageHelper.sendMessageToChannel(
                    p1.getCorrectChannel(),
                    Texts.getBean().render(Msg.of("common.gameplay.otherPlayer"), Lang.of(game), game));
            return;
        }
        AddPlanetService.addPlanet(p2, dmzPlanet, game, event, false);
        List<Button> goAgainButtons = new ArrayList<>();
        SupportedLanguage lang = Lang.forCorrectChannel(p1);
        Button button = Buttons.gray("transactWith_" + p2.getColor(), Msg.of("common.faction.more.button"), lang);
        Button done = Buttons.gray("finishTransaction_" + p2.getColor(), Msg.of("common.faction.finish.button"), lang);
        String ident = p1.getFactionEmojiOrColor();
        Msg message2 = Msg.of("transaction.planet.traded")
                .with("player", Arg.raw(ident))
                .with("planet", planetArg(dmzPlanet, game))
                .with("receiver", Arg.raw(p2.getFactionEmojiOrColor()));
        goAgainButtons.add(button);
        goAgainButtons.add(done);
        goAgainButtons.add(
                Buttons.green("demandSomething_" + p2.getColor(), Msg.of("common.faction.return.button"), lang));

        if (!TransactionHelper.useNewTransactionModel(game)) {
            if (game.isFowMode()) {
                MessageHelper.sendMessageToChannel(p1.getPrivateChannel(), message2, lang, game);
                MessageHelper.sendMessageToChannelWithButtons(
                        p1.getPrivateChannel(),
                        Msg.of("transaction.planet.complete").with("player", Arg.raw(ident + ",")),
                        lang,
                        game,
                        goAgainButtons);
                MessageHelper.sendMessageToChannel(p2.getPrivateChannel(), message2, Lang.of(p2), game);
            } else {
                MessageHelper.sendMessageToChannel(game.getMainGameChannel(), message2, game);
                MessageHelper.sendMessageToChannelWithButtons(
                        game.getMainGameChannel(),
                        Msg.of("transaction.planet.complete").with("player", Arg.raw(ident)),
                        game,
                        goAgainButtons);
            }
        }
        deleteMessage(event);
        sendToCorrectChannel(
                p2,
                Msg.of("transaction.planet.received")
                        .with("player", unfoggedArg(p2))
                        .with("planet", planetArg(dmzPlanet, game)));
    }

    public static boolean canIBuildGFInSpace(Player player, Tile tile, String kindOfBuild) {
        Map<String, UnitHolder> unitHolders = tile.getUnitHolders();

        if ("arboCommander".equalsIgnoreCase(kindOfBuild)
                || "freelancers".equalsIgnoreCase(kindOfBuild)
                || "genericBuild".equalsIgnoreCase(kindOfBuild)
                || "muaatagent".equalsIgnoreCase(kindOfBuild)
                || "solBtBuild".equalsIgnoreCase(kindOfBuild)) {
            return true;
        }
        if (doesPlayerHaveFSHere("arborec_flagship", player, tile)
                && kindOfBuild.toLowerCase().contains("arbohero")) {
            return true;
        }
        boolean tileHasShips = tile.containsPlayersUnitsWithModelCondition(player, UnitModel::getIsShip);
        if (player.hasAbility("voidmaker") && tile.getPlanetUnitHolders().isEmpty() && tileHasShips) {
            return true;
        }
        if (player.hasUnlockedBreakthrough("ghostbt")
                && !tile.getWormholes(player.getGame()).isEmpty()
                && tileHasShips) {
            return true;
        }
        if ((player.hasTech("tf-networkeddeployment") || player.hasTech("nc"))
                && CommandCounterHelper.hasCC(player, tile)) {
            return true;
        }
        if (player.hasAbility("rallying_cry")
                && tile.getSpaceUnitHolder()
                                .countPlayersUnitsWithModelCondition(
                                        player, unit -> unit.getIsShip() && unit.getUnitType() != UnitType.Fighter)
                        == 1) {
            return true;
        }
        for (UnitHolder unitHolder : unitHolders.values()) {
            if (unitHolder instanceof Planet) {
                continue;
            }

            for (UnitKey unitKey : unitHolder.getUnitKeys()) {
                if (player.unitBelongsToPlayer(unitKey)) {
                    UnitModel model = player.getUnitFromUnitKey(unitKey);
                    if (model == null) continue;
                    if (model.getProductionValue() > 0) return true;
                    if (player.hasUnit("ghoti_flagship") && "flagship".equalsIgnoreCase(model.getBaseType())) {
                        return true;
                    }
                }
            }
        }
        if (tile.getUnitHolders().size() == 1 && player.hasTech("dsmorty")) {
            return true;
        }
        if (player.hasTech("tf-mr") && tile.getSpaceUnitHolder().getUnitCount(UnitType.Warsun, player) > 0) {
            return true;
        }

        return (player.hasTech("mr")) && tile.getTileModel().isSupernova();
    }

    @ButtonHandler("forceARefresh_")
    public static void forceARefresh(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        if (p2 == null) return;
        if (game.isFowMode()) {
            sendToCorrectChannel(
                    player,
                    Msg.of("scs.trade.forced.byYou")
                            .with("player", emojiArg(player))
                            .with("target", Arg.raw(p2.getFactionEmojiOrColor())));
            sendToCorrectChannel(p2, Msg.of("scs.trade.forced.hidden").with("player", unfoggedArg(p2)));
        } else {
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    Msg.of("scs.trade.forced.public")
                            .with("player", unfoggedArg(p2))
                            .with("trader", Arg.raw(player.getRepresentationNoPing())),
                    game);
        }
        deleteButtonAndDeleteMessageIfEmpty(event);
        if (!p2.getFollowedSCs().contains(5)) {
            ButtonHelperFactionSpecific.resolveVadenSCDebt(p2, 5, game, event);
        }
        p2.addFollowedSC(5, event);
        ButtonHelperStats.replenishComms(event, game, p2, true);
    }

    public static List<Button> getForcedRefreshButtons(Game game, Player player, List<Player> followingPlayers) {
        List<Button> buttons = new ArrayList<>();
        for (Player p2 : followingPlayers) {
            if (p2 == player) {
                continue;
            }
            if (game.isFowMode()) {
                buttons.add(Buttons.gray("forceARefresh_" + p2.getFaction(), p2.getColor()));
            } else {
                Button button = Buttons.gray(
                        "forceARefresh_" + p2.getFaction(), p2.getFactionModel().getShortName());
                String factionEmojiString = p2.getFactionEmoji();
                button = button.withEmoji(Emoji.fromFormatted(factionEmojiString));
                buttons.add(button);
            }
        }
        buttons.add(Buttons.DONE_RED_DELETE_BUTTONS);
        return buttons;
    }

    private static void resolveTACheck(Game game, Player player) {
        for (Player p2 : game.getRealPlayers()) {
            if (p2.getFaction().equalsIgnoreCase(player.getFaction())
                    || player.getAllianceMembers().contains((p2.getFaction()))) {
                continue;
            }
            if (p2.getPromissoryNotes().containsKey(player.getColor() + "_ta")) {
                List<Button> buttons = new ArrayList<>();
                SupportedLanguage lang = Lang.of(p2);
                buttons.add(Buttons.green("useTA_" + player.getColor(), Msg.of("scs.trade.useAgreement.button"), lang));
                buttons.add(Buttons.red("deleteButtons", Msg.of("common.browse.decline.button"), lang));
                sendToCardsInfo(p2, Msg.of("scs.trade.offerAgreement").with("player", unfoggedArg(p2)), buttons);
            }
        }
    }

    @ButtonHandler(value = "offerDeckButtons", save = false)
    public static void offerDeckButtons(ButtonInteractionEvent event, Game game) {
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), Msg.of("common.browse.pick"), game, deckButtons(game));
    }

    static List<Button> deckButtons(Game game) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.gray(
                "showDeck_frontier", Msg.of("common.browse.frontier.button"), Lang.of(game), ExploreEmojis.Frontier));
        buttons.add(Buttons.blue(
                "showDeck_cultural", Msg.of("common.browse.cultural.button"), Lang.of(game), ExploreEmojis.Cultural));
        buttons.add(Buttons.red(
                "showDeck_hazardous",
                Msg.of("common.browse.hazardous.button"),
                Lang.of(game),
                ExploreEmojis.Hazardous));
        buttons.add(Buttons.green(
                "showDeck_industrial",
                Msg.of("common.browse.industrial.button"),
                Lang.of(game),
                ExploreEmojis.Industrial));
        buttons.add(Buttons.gray("showDeck_all", Msg.of("common.browse.all.button"), Lang.of(game)));
        buttons.add(Buttons.blue(
                "showDeck_propulsion",
                Msg.of("common.browse.propulsion.button"),
                Lang.of(game),
                TechEmojis.PropulsionTech));
        buttons.add(Buttons.red(
                "showDeck_warfare", Msg.of("common.browse.warfare.button"), Lang.of(game), TechEmojis.WarfareTech));
        buttons.add(Buttons.gray(
                "showDeck_cybernetic",
                Msg.of("common.browse.cybernetic.button"),
                Lang.of(game),
                TechEmojis.CyberneticTech));
        buttons.add(Buttons.green(
                "showDeck_biotic", Msg.of("common.browse.biotic.button"), Lang.of(game), TechEmojis.BioticTech));
        buttons.add(Buttons.green(
                "showDeck_unitupgrade",
                Msg.of("common.browse.upgrades.button"),
                Lang.of(game),
                TechEmojis.UnitUpgradeTech));
        buttons.add(Buttons.gray(
                "showDeck_ac", Msg.of("common.browse.discards.button"), Lang.of(game), CardEmojis.ActionCard));
        buttons.add(Buttons.gray(
                "showDeck_unplayedAC", Msg.of("common.browse.unplayed.button"), Lang.of(game), CardEmojis.ActionCard));
        if (!game.isFowMode() && HydromorphicHelper.isDeckAvailable(game)) {
            buttons.add(Buttons.gray(
                    "showDeck_hydromorphic",
                    Msg.of("common.browse.hydro.button"),
                    Lang.of(game),
                    CardEmojis.HydromorphicCard));
        }
        buttons.add(Buttons.gray(
                "showDeck_agenda", Msg.of("common.browse.agenda.button"), Lang.of(game), CardEmojis.Agenda));
        buttons.add(Buttons.gray(
                "showDeck_relic", Msg.of("common.browse.relics.button"), Lang.of(game), ExploreEmojis.Relic));
        buttons.add(Buttons.gray(
                "showDeck_unscoredSO",
                Msg.of("common.browse.secrets.button"),
                Lang.of(game),
                CardEmojis.SecretObjective));
        buttons.add(Buttons.gray(
                "showObjInfo_both", Msg.of("common.browse.public.button"), Lang.of(game), CardEmojis.Public1));
        buttons.add(Buttons.gray(
                "showDeck_tiles", Msg.of("common.browse.tiles.button"), Lang.of(game), TileEmojis.TileBlueBack));
        return buttons;
    }

    @ButtonHandler(value = "showSpliceDecks", save = false)
    public static void showSpliceDecks(ButtonInteractionEvent event, Game game) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.gray("showDeck_genome", Msg.of("common.browse.genomes.button"), Lang.of(game)));
        buttons.add(Buttons.blue(
                "showDeck_units", Msg.of("common.browse.units.button"), Lang.of(game), TechEmojis.UnitUpgradeTech));
        buttons.add(Buttons.red(
                "showDeck_ability", Msg.of("common.browse.abilities.button"), Lang.of(game), TechEmojis.BioticTech));
        buttons.add(Buttons.green("showDeck_paradigm", Msg.of("common.browse.heroes.button"), Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), Msg.of("common.browse.pick"), game, buttons);
    }

    // Implemented in ShowAgendasButtonHandler for some reason!?
    @ButtonHandler(value = "showDeck_", save = false)
    public static void resolveDeckChoice(Game game, ButtonInteractionEvent event, String buttonID, Player player) {
        String deck = buttonID.replace("showDeck_", "");
        switch (deck) {
            case "ac" -> ShowActionCardsService.showDiscard(game, event, false);
            case "hydromorphic" -> HydromorphicHelper.showUnplayedDeck(game, event);
            case "agenda" -> AgendaHelper.showDiscards(game, event);
            case "relic" -> RelicHelper.showRemaining(event.getMessageChannel(), false, game, player);
            case "unscoredSO" -> SecretObjectiveHelper.showUnscored(game, event);
            case "genome", "ability", "units", "paradigm" ->
                ButtonHelperTwilightsFall.sendSpliceDeck(game, deck, event);
            case Constants.PROPULSION,
                    Constants.WARFARE,
                    Constants.CYBERNETIC,
                    Constants.BIOTIC,
                    Constants.UNIT_UPGRADE -> ShowTechDeckService.displayTechDeck(game, event, deck);
            case Constants.CULTURAL, Constants.INDUSTRIAL, Constants.HAZARDOUS, Constants.FRONTIER, "all" -> {
                List<String> types = new ArrayList<>();
                String msg = Texts.getBean().render(Msg.of("common.browse.details"), Lang.of(game), game);
                List<Button> buttons = new ArrayList<>();
                buttons.add(
                        Buttons.green("showTextOfDeck_" + deck, Msg.of("common.browse.full.button"), Lang.of(game)));
                buttons.add(Buttons.red("deleteButtons", Msg.of("common.browse.no.button"), Lang.of(game)));
                if ("all".equalsIgnoreCase(deck)) { // Show all explores
                    types.add(Constants.CULTURAL);
                    types.add(Constants.INDUSTRIAL);
                    types.add(Constants.HAZARDOUS);
                    types.add(Constants.FRONTIER);
                } else {
                    types.add(deck);
                }
                ExploreService.secondHalfOfExpInfo(types, event, game, false);
                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), msg, buttons);
            }
            case "tiles" -> EventHelper.showRemainingTiles(game, event);
            default ->
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Texts.getBean()
                                .render(Msg.of("common.browse.unsupported").with("deck", deck), Lang.of(game), game));
        }
        deleteMessage(event);
    }

    @ButtonHandler(value = "showTextOfDeck_", save = false)
    public static void resolveShowFullTextDeckChoice(
            Game game, ButtonInteractionEvent event, String buttonID, Player player) {
        String type = buttonID.split("_")[1];
        List<String> types = new ArrayList<>();
        if ("all".equalsIgnoreCase(type)) {
            types.add(Constants.CULTURAL);
            types.add(Constants.INDUSTRIAL);
            types.add(Constants.HAZARDOUS);
            types.add(Constants.FRONTIER);
            ExploreService.secondHalfOfExpInfo(
                    types, event.getMessageChannel(), event.getUser().getId(), game, false, true);
        } else {
            types.add(type);
            ExploreService.secondHalfOfExpInfo(
                    types, event.getMessageChannel(), event.getUser().getId(), game, false, true);
        }
        deleteMessage(event);
    }

    public static boolean isLawInPlay(Game game, String lawID) {
        return anyLawInPlay(game, lawID);
    }

    public static boolean anyLawInPlay(Game game, String... lawIDs) {
        if ("yes".equalsIgnoreCase(game.getStoredValue("lawsDisabled"))) {
            return false;
        }
        return Arrays.stream(lawIDs).anyMatch(lawID -> game.getLaws().containsKey(lawID));
    }

    @ButtonHandler("drawStatusACs")
    public static void drawStatusACs(Game game, Player player, ButtonInteractionEvent event) {
        if (hasDrawnStatusACs(game, player)) {
            if (event != null) {
                ReactionService.addReaction(
                        event,
                        game,
                        player,
                        true,
                        false,
                        render(Msg.of("status.actionCards.alreadyDrawn"), Lang.of(game), game));
            }
            return;
        }
        announceAndDrawStatusACs(
                game, player, msg -> ReactionService.addReaction(event, game, player, true, false, msg));
    }

    @Nullable
    public static String drawStatusACsForSummary(Game game, Player player) {
        if (hasDrawnStatusACs(game, player)) {
            return null;
        }
        StringBuilder line = new StringBuilder();
        announceAndDrawStatusACs(
                game,
                player,
                msg -> line.append(player.getRepresentation(false, false))
                        .append(' ')
                        .append(msg));
        return line.toString();
    }

    private static boolean hasDrawnStatusACs(Game game, Player player) {
        return game.getCurrentACDrawStatusInfo().contains(player.getFaction());
    }

    private static void announceAndDrawStatusACs(Game game, Player player, Consumer<String> announce) {
        SupportedLanguage lang = Lang.of(game);
        List<String> modifiers = new ArrayList<>();
        int amount = 1;
        boolean hadPoliticalStability = player.getPlayableActionCards().contains("stability");
        boolean heldCorruptionBeforeDraw = CorruptionTimingService.isHeld(player);

        if (player.hasTech("nm")) {
            modifiers.add(render(
                    Msg.of("status.actionCards.modifier.neuralMotivator")
                            .with("emoji", Arg.emoji(TechEmojis.BioticTech)),
                    lang,
                    game));
            amount++;
        }
        if (game.playerHasLeaderUnlockedOrAlliance(player, "morphacommander")) {
            modifiers.add(FactionEmojis.morpha + "_Pyra, the Morpha Commander_ (+1 action card)");
            amount++;
        }
        if (player.hasTech("tf-inheritancesystems")) {
            modifiers.add(render(
                    Msg.of("status.actionCards.modifier.inheritanceSystems")
                            .with("emoji", Arg.emoji(MiscEmojis.tf_ability)),
                    lang,
                    game));
            amount++;
        }
        if (isLawInPlay(game, "absol_minspolicy")) {
            modifiers.add(CardEmojis.AgendaAlt + " _Minister of Policy_ (-1 action card)");
            amount--;
        }
        int slumberBonus = getSlumberstateBonusACs(game, player);
        if (slumberBonus > 0) {
            modifiers.add(render(
                    Msg.of("status.actionCards.modifier.slumberstate")
                            .with("emoji", Arg.emoji(FactionEmojis.Titans))
                            .with("count", slumberBonus),
                    lang,
                    game));
            amount += slumberBonus;
        }

        int displayAmt = amount;
        if (player.hasAbility("scheming")) {
            displayAmt++;
            modifiers.add(render(
                    Msg.of("status.actionCards.modifier.scheming").with("emoji", Arg.emoji(FactionEmojis.Yssaril)),
                    lang,
                    game));
        }
        String msg = render(Msg.of("status.actionCards.drawing").with("count", displayAmt), lang, game);
        if (!modifiers.isEmpty()) {
            msg += " " + render(Msg.of("status.actionCards.modifiers"), lang, game);
            msg += "\n> " + String.join("\n> ", modifiers);
        }
        announce.accept(msg);
        ActionCardHelper.drawActionCardsSilent(player, amount);

        if (IsPlayerElectedService.isPlayerElected(game, player, "minister_policy") && !player.hasAbility("scheming")) {
            sendToCorrectChannel(
                    player, Msg.of("status.actionCards.ministerOfPolicy").with("player", emojiArg(player)));

            boolean hasStabilityPreMinister = player.getPlayableActionCards().contains("stability");
            ActionCardHelper.drawActionCardsSilent(player, 1);
            boolean hasStabilityPostMinister = player.getPlayableActionCards().contains("stability");

            if (!hadPoliticalStability && hasStabilityPreMinister) {
                MessageHelper.sendMessageToChannel(
                        player.getCardsInfoThread(),
                        Msg.of("status.actionCards.politicalStability.playable").with("player", nameArg(player)),
                        Lang.of(player),
                        game);
            } else if (!hadPoliticalStability && hasStabilityPostMinister) {
                MessageHelper.sendMessageToChannel(
                        player.getCardsInfoThread(),
                        Msg.of("status.actionCards.politicalStability.tooLate").with("player", nameArg(player)),
                        Lang.of(player),
                        game);
            }
        }

        CorruptionTimingService.markIfDrawnSince(game, player, heldCorruptionBeforeDraw);
        game.setCurrentACDrawStatusInfo(game.getCurrentACDrawStatusInfo() + "_" + player.getFaction());
        ButtonHelperActionCards.checkForAssigningPublicDisgrace(game, player);
        ButtonHelperActionCards.checkForPlayingManipulateInvestments(game, player);
        ButtonHelperActionCards.checkForPlayingSummit(game, player);
    }

    private static int getSlumberstateBonusACs(Game game, Player player) {
        Player titans = Helper.getPlayerFromUnlockedBreakthrough(game, "titansbt");
        if (titans != null) {
            int slumberBonus = 0;
            Predicate<Planet> countPlanetForSlumber = p -> player.getPlanets().contains(p.getName());
            if (player == titans) countPlanetForSlumber = countPlanetForSlumber.negate();

            List<String> colorsCoexisting = game.getTileMap().values().stream()
                    .flatMap(t -> t.getPlanetUnitHolders().stream())
                    .filter(countPlanetForSlumber)
                    .filter(p -> p.getUnitColorsOnHolder().contains(player.getColorID()))
                    .flatMap(p -> p.getUnitColorsOnHolder().stream())
                    .toList();
            if (player == titans) {
                colorsCoexisting = new ArrayList<>();
                for (String planet : game.getPlanetsPlayerIsCoexistingOn(player)) {
                    for (Player p2 : game.getRealPlayers()) {
                        if (p2.getPlanets().contains(planet) && p2 != player) {
                            colorsCoexisting.add(p2.getColorID());
                        }
                    }
                }
            }
            List<String> seenColors = new ArrayList<>();

            for (String col : colorsCoexisting) {
                Player p2 = game.getPlayerFromColorOrFaction(col);
                if (player == p2 || player.getAllianceMembers().contains(p2.getFaction())) {
                } else if (player == titans && !seenColors.contains(col)) {
                    slumberBonus++;
                    seenColors.add(col);
                } else if (p2 == titans) {
                    slumberBonus++;
                    break;
                }
            }
            return slumberBonus;
        }
        return 0;
    }

    @ButtonHandler("markResolved")
    public static void markResolved(ButtonInteractionEvent event) {
        deleteAllButtons(event);
        event.getMessage().addReaction(Emoji.fromUnicode("✅")).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public static void resolveMinisterOfCommerceCheck(Game game, Player player, GenericInteractionCreateEvent event) {
        resolveTACheck(game, player);
        for (String law : game.getLaws().keySet()) {
            if ("minister_commerce".equalsIgnoreCase(law) || "absol_minscomm".equalsIgnoreCase(law)) {
                if (game.getLawsInfo().get(law).equalsIgnoreCase(player.getFaction())
                        || game.getLawsInfo().get(law).equalsIgnoreCase(player.getColor())) {
                    int numOfNeighbors = player.getAbilityNeighbours().size();
                    Msg message = Msg.of("agenda.ministerOfCommerce.triggered")
                            .with("player", unfoggedArg(player))
                            .with("count", numOfNeighbors)
                            .with("before", player.getTg())
                            .with("after", player.getTg() + numOfNeighbors);
                    player.setTg(numOfNeighbors + player.getTg());
                    ButtonHelperAgents.resolveArtunoCheck(player, numOfNeighbors);
                    sendToCorrectChannel(player, message);
                    ButtonHelperAbilities.pillageCheck(player, game);
                }
            }
        }
        if (player.hasUnlockedBreakthrough("axisbt")) {
            int numOfNeighbors = getNumberOfUnitUpgrades(player);
            String message = player.getRepresentationUnfogged()
                    + " _Axis Breakthrough_ triggered, so your trade goods have increased due to your "
                    + numOfNeighbors
                    + " unit upgrade technologies (" + player.getTg() + "->" + (player.getTg() + numOfNeighbors)
                    + ").";
            player.setTg(numOfNeighbors + player.getTg());
            ButtonHelperAgents.resolveArtunoCheck(player, numOfNeighbors);
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
            ButtonHelperAbilities.pillageCheck(player, game);
        }
        if (player.hasAbility("bestow")) {
            int commod = Math.min(player.getCommodities(), 2);
            String message = Texts.getBean()
                    .render(
                            Msg.of("common.gameplay.bestow")
                                    .with("player", player.getRepresentation())
                                    .with("stock", player.getCommoditiesRepresentation())
                                    .with("count", commod),
                            Lang.of(game),
                            game);
            commod = Math.min(commod, 2);
            Button convert = Buttons.green(
                    "convert_2_comms",
                    Msg.of("common.gameplay.convert.button").with("count", commod),
                    Lang.of(game),
                    MiscEmojis.Wash);
            Button gain =
                    Buttons.blue("gain_2_comms", Msg.of("common.gameplay.gain.button"), Lang.of(game), MiscEmojis.comm);
            List<Button> buttons = List.of(convert, gain);
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
        }
    }

    public static int getNumberOfInfantryOnPlanet(String planetName, Game game, Player player) {
        UnitHolder unitHolder = getUnitHolderFromPlanetName(planetName, game);
        UnitKey infKey = Units.getUnitKey(UnitType.Infantry, player.getColorID());
        if (unitHolder != null) return unitHolder.getUnitCount(infKey);
        return 0;
    }

    public static int getNumberOfMechsOnPlanet(String planetName, Game game, Player player) {
        UnitHolder unitHolder = getUnitHolderFromPlanetName(planetName, game);
        UnitKey infKey = Units.getUnitKey(UnitType.Mech, player.getColorID());
        if (unitHolder != null) return unitHolder.getUnitCount(infKey);
        return 0;
    }

    public static boolean isTileSmothered(Game game, Tile tile, Player player) {
        if (player.hasTech("dsxinystar")) {
            return false;
        }
        return isSmotheredByPresence(game, tile, player) || TeHelperUnits.affectedByQuietus(game, player, tile);
    }

    private static boolean isSmotheredByPresence(Game game, Tile tile, Player player) {
        for (Player p2 : game.getRealPlayersExcludingThis(player)) {
            if (!p2.hasTech("tf-smotheringpresence")) continue;
            for (String tilePos : Adjacency.of(game, p2).withSelf().into(tile.getPosition())) {
                Tile t2 = game.getTileByPosition(tilePos);
                if (t2 == null) continue;
                for (UnitHolder uH : t2.getUnitHolders().values()) {
                    if (uH.getUnitCount(UnitType.Pds, p2.getColor()) > 0
                            || uH.getUnitCount(UnitType.Spacedock, p2.getColor()) > 0) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public static int resolveOnActivationEnemyAbilities(
            Game game, Tile activeSystem, Player player, boolean justChecking, ButtonInteractionEvent event) {
        if (activeSystem == null) return 0;

        int numberOfAbilities = 0;
        if (game.getStoredValue("allianceModeSimultaneousAction").isEmpty()
                && !player.getAllianceMembers().isEmpty()) {
            for (Player p2 : game.getRealPlayers()) {
                if (p2 != player && player.getAllianceMembers().contains(p2.getFaction()) && p2.getTacticalCC() > 0) {
                    String msg = Texts.getBean()
                            .render(
                                    Msg.of("tactical.reaction.simultaneous")
                                            .with("player", p2.getRepresentationNoPing())
                                            .with("system", activeSystem.getRepresentationForButtons()),
                                    Lang.of(game),
                                    game);
                    List<Button> buttons = new ArrayList<>();
                    buttons.add(Buttons.gray(
                            "startSimultaneousTacticalAction",
                            Msg.of("tactical.reaction.simultaneous.button")
                                    .with("system", activeSystem.getRepresentationForButtons()),
                            Lang.of(game)));
                    MessageHelper.sendMessageToChannelWithButtons(p2.getCardsInfoThread(), msg, buttons);
                }
            }
        }
        if (!game.isFowMode()
                && activeSystem.isAsteroidField()
                && !activeSystem.isZelianAsteroidField()
                && !player.hasTech("amd")
                && !player.hasTech("wavelength")
                && !player.hasTech("absol_amd")
                && !player.getRelics().contains("circletofthevoid")) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("tactical.reaction.asteroid")
                                            .with("player", player.getRepresentationNoPing()),
                                    Lang.of(game),
                                    game));
            if (player.getFakeRelics().contains("salvage_carrier")) {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Texts.getBean().render(Msg.of("tactical.reaction.salvage"), Lang.of(game), game));
            }
        }
        if (!game.isFowMode()
                && activeSystem.isAsteroidField()
                && !activeSystem.isZelianAsteroidField()
                && RandomHelper.current().nextInt(1, 11) == 10) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("tactical.reaction.odds").with("player", player.getRepresentationNoPing()),
                                    Lang.of(game),
                                    game));
        }
        if (!game.isFowMode()
                && activeSystem.isScar(game)
                && !player.getRelics().contains("circletofthevoid")
                && !player.hasUnlockedBreakthrough("nivynbt")
                && !player.hasTech("tf-singularitypoint")
                && !player.hasTech("dsxinystar")) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean().render(Msg.of("tactical.reaction.scar"), Lang.of(game), game));
        }

        if (!game.isFowMode() && TeHelperUnits.affectedByQuietus(game, player, activeSystem)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean().render(Msg.of("tactical.reaction.quietus"), Lang.of(game), game));
        }

        // TODO: normal games only remind in Twilight's Fall mode and also remind dsxinystar holders; use the fog rule.
        boolean remindOfSmothering = game.isFowMode()
                ? !player.hasTech("dsxinystar") && isSmotheredByPresence(game, activeSystem, player)
                : game.isTwilightsFallMode() && isSmotheredByPresence(game, activeSystem, player);
        if (remindOfSmothering) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean().render(Msg.of("tactical.reaction.presence"), Lang.of(game), game));
        }
        if (game.isL1Hero()) {
            return 0;
        }
        String activePlayerident = player.getRepresentation();
        MessageChannel channel = game.getActionsChannel();
        Player ghostPlayer = Helper.getPlayerFromUnit(game, "ghost_mech");
        if (!game.isFowMode()
                && ghostPlayer != null
                && ghostPlayer != player
                && getNumberOfUnitsOnTheBoard(game, ghostPlayer, "mech", false) > 0
                && !isLawInPlay(game, "articles_war")) {
            event.getHook()
                    .sendMessage(Texts.getBean()
                            .render(
                                    Msg.of("tactical.reaction.creuss").with("player", player.getRepresentation()),
                                    Lang.of(game),
                                    game))
                    .setEphemeral(true)
                    .queue(Consumers.nop(), BotLogger::catchRestError);
        }
        if (!game.isFowMode() && isLawInPlay(game, "minister_peace")) {
            if (FoWHelper.otherPlayersHaveUnitsInSystem(player, activeSystem, game)) {
                for (Player p2 : game.getRealPlayers()) {
                    if (IsPlayerElectedService.isPlayerElected(game, p2, "minister_peace")) {
                        if (p2 != player) {
                            List<Button> buttons2 = new ArrayList<>();
                            Button hacanButton = Buttons.gray(
                                    "ministerOfPeace",
                                    Msg.of("tactical.reaction.peace.button"),
                                    Lang.of(game),
                                    CardEmojis.Agenda);
                            buttons2.add(hacanButton);
                            MessageHelper.sendMessageToChannelWithButtons(
                                    p2.getCardsInfoThread(),
                                    Texts.getBean().render(Msg.of("tactical.reaction.peace"), Lang.of(game), game),
                                    buttons2);
                            event.getHook()
                                    .sendMessage(Texts.getBean()
                                            .render(
                                                    Msg.of("tactical.reaction.minister")
                                                            .with("player", player.getRepresentation()),
                                                    Lang.of(game),
                                                    game))
                                    .setEphemeral(true)
                                    .queue(Consumers.nop(), BotLogger::catchRestError);
                        }
                    }
                }
            }
        }
        if (FoWHelper.isTileAdjacentToAnAnomaly(game, game.getActiveSystem(), player)) {
            for (Player empy : game.getRealPlayersExcludingThis(player)) {
                if (empy.hasTech("as")
                        && empy.getAbilityNeighbours().contains(player)
                        && (!game.isFowMode()
                                || FoWHelper.getTilePositionsToShow(game, empy).contains(game.getActiveSystem()))) {
                    List<Button> aetherButtons = new ArrayList<>();
                    aetherButtons.add(Buttons.gray(
                            "declareUse_Aetherstream",
                            Msg.of("tactical.reaction.stream.button"),
                            Lang.of(game),
                            FactionEmojis.Empyrean));
                    MessageHelper.sendMessageToChannelWithButtons(
                            empy.getCardsInfoThread(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("tactical.reaction.stream")
                                                    .with("player", player.getRepresentationNoPing())
                                                    .with("system", game.getActiveSystem()),
                                            Lang.of(game),
                                            game),
                            aetherButtons);
                }
            }
        }
        if (doesPlayerHaveFSHere("arborec_flagship", player, activeSystem)) {
            Button arboCommander = Buttons.green(
                    player.factionButtonChecker() + "arboHeroBuild_" + activeSystem.getPosition() + "deleteThisMessage",
                    Msg.of("tactical.reaction.flagship.button"),
                    Lang.of(game));
            Button decline = Buttons.red("deleteButtons", Msg.of("tactical.reaction.skipBuild.button"), Lang.of(game));
            List<Button> buttons = List.of(arboCommander, decline);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("tactical.reaction.flagship").with("player", player.getRepresentation()),
                                    Lang.of(game),
                                    game),
                    buttons);
        }
        if (doesPlayerHaveUnitHere("tk-warden", player, activeSystem)) {
            UnitHolder space = activeSystem.getSpaceUnitHolder();
            boolean noPlanets = activeSystem.getPlanetUnitHolders().isEmpty();
            boolean hasFrontier = space.getTokenList().contains(Mapper.getTokenID(Constants.FRONTIER));
            if (noPlanets && !hasFrontier) {
                AddTokenCommand.addToken(event, activeSystem, Constants.FRONTIER, game);

                String msg = Texts.getBean()
                        .render(
                                Msg.of("tactical.reaction.warden")
                                        .with("player", player.getRepresentationNoPing())
                                        .with("system", activeSystem.getRepresentationForButtons(game, player))
                                        .with("ship", UnitEmojis.destroyer.toString())
                                        .with("faction", FactionEmojis.Empyrean.toString()),
                                Lang.of(game),
                                game);
                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
            }
        }

        for (Player nonActivePlayer : game.getPlayers().values()) {
            if (!nonActivePlayer.isRealPlayer()
                    || nonActivePlayer.isPlayerMemberOfAlliance(player)
                    || nonActivePlayer.getFaction().equalsIgnoreCase(player.getFaction())) {
                continue;
            }
            if (game.isFowMode()) {
                channel = nonActivePlayer.getPrivateChannel();
            }
            String factionCheckerForNonActive = "FFCC_" + nonActivePlayer.getFaction() + "_";
            String ident = nonActivePlayer.getRepresentationUnfogged();
            // eres
            if (nonActivePlayer.hasTech("ers")
                    && FoWHelper.playerHasActualShipsInSystem(nonActivePlayer, activeSystem)) {
                if (justChecking) {
                    if (!game.isFowMode()) {
                        MessageHelper.sendMessageToChannel(
                                channel,
                                Texts.getBean()
                                        .render(Msg.of("tactical.reaction.siphonsWarning"), Lang.of(game), game));
                    }
                    numberOfAbilities++;
                } else {
                    int cTG = nonActivePlayer.getTg();
                    nonActivePlayer.setTg(cTG + 4);
                    MessageHelper.sendMessageToChannel(
                            channel,
                            Texts.getBean()
                                    .render(
                                            Msg.of("tactical.reaction.siphons")
                                                    .with("player", ident)
                                                    .with("before", cTG)
                                                    .with("after", nonActivePlayer.getTg()),
                                            Lang.of(game),
                                            game));
                    ButtonHelperAgents.resolveArtunoCheck(nonActivePlayer, 4);
                    ButtonHelperAbilities.pillageCheck(nonActivePlayer, game);
                }
            }
            // keleres_fs ~ish
            if (doesPlayerHaveFSHere("keleres_flagship", nonActivePlayer, activeSystem)
                    || doesPlayerHaveFSHere("sigma_keleresa_flagship_1", nonActivePlayer, activeSystem)
                    || doesPlayerHaveFSHere("sigma_keleresa_flagship_2", nonActivePlayer, activeSystem)
                    || doesPlayerHaveUnitHere("tk-publicani", nonActivePlayer, activeSystem)) {

                int infToPay = nonActivePlayer.hasUnit("sigma_keleresa_flagship_2") ? 4 : 2;
                String unitName = Texts.getBean().render(Msg.of("tactical.reaction.artemiris"), Lang.of(game), game);
                if (doesPlayerHaveUnitHere("tk-publicani", nonActivePlayer, activeSystem)) {
                    infToPay = activeSystem.getSpaceUnitHolder().getUnitCount(UnitType.Carrier, nonActivePlayer) * 2;
                    unitName = UnitEmojis.carrier.toString() + FactionEmojis.Keleres + " _Publicani_";
                }

                if (justChecking) {
                    if (!game.isFowMode()) {
                        MessageHelper.sendMessageToChannel(
                                channel,
                                Texts.getBean()
                                        .render(
                                                Msg.of("tactical.reaction.influenceWarning")
                                                        .with("amount", infToPay)
                                                        .with("unit", unitName),
                                                Lang.of(game),
                                                game));
                    }
                    numberOfAbilities++;
                } else {
                    List<Button> buttons = getExhaustButtonsWithTG(game, player, "inf");
                    Button doneExhausting = Buttons.doneExhaustingPlanetsSpitItOut(Lang.of(game));
                    buttons.add(doneExhausting);
                    MessageHelper.sendMessageToChannel(
                            channel,
                            Texts.getBean()
                                    .render(
                                            Msg.of("tactical.reaction.influence")
                                                    .with("player", activePlayerident)
                                                    .with("amount", infToPay)
                                                    .with("unit", unitName),
                                            Lang.of(game),
                                            game));
                    MessageHelper.sendMessageToChannelWithButtons(
                            channel,
                            Texts.getBean().render(Msg.of("tactical.reaction.planets"), Lang.of(game), game),
                            buttons);
                }
            }
            // neuroglaive
            boolean hasNg = nonActivePlayer.hasTech("ng") || nonActivePlayer.hasTech("absol_ng");
            if (hasNg && FoWHelper.playerHasActualShipsInSystem(nonActivePlayer, activeSystem)) {
                if (justChecking) {
                    if (!game.isFowMode()) {
                        MessageHelper.sendMessageToChannel(
                                channel,
                                Texts.getBean().render(Msg.of("tactical.reaction.neuroWarning"), Lang.of(game), game));
                    }
                    numberOfAbilities++;
                } else {
                    MahactTokenService.removeFleetCC(
                            game,
                            player,
                            Texts.getBean().render(Msg.of("tactical.reaction.neuroReason"), Lang.of(game), game));
                    if (game.isFowMode()) {
                        MessageHelper.sendMessageToChannel(
                                channel,
                                Texts.getBean()
                                        .render(
                                                Msg.of("tactical.reaction.neuro")
                                                        .with("player", ident),
                                                Lang.of(game),
                                                game));
                    }
                }
            }
            // subliminal intuition
            if (nonActivePlayer.hasTech("balunag")
                    && FoWHelper.playerHasActualShipsInSystem(nonActivePlayer, activeSystem)) {
                if (justChecking) {
                    if (!game.isFowMode()) {
                        MessageHelper.sendMessageToChannel(
                                channel,
                                Texts.getBean().render(Msg.of("tactical.reaction.intuition"), Lang.of(game), game));
                    }
                    numberOfAbilities++;
                } else {
                    LunariumAbilityHandler.offerSubliminalIntuitionButtons(channel, nonActivePlayer);
                }
            }
            if (FoWHelper.playerHasUnitsInSystem(nonActivePlayer, activeSystem)) {
                if (nonActivePlayer.getPlayableActionCards().contains("fsb")) {
                    MessageHelper.sendMessageToChannel(
                            nonActivePlayer.getCardsInfoThread(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("tactical.reaction.supply")
                                                    .with("player", nonActivePlayer.getRepresentation()),
                                            Lang.of(game),
                                            game));
                }
                if (nonActivePlayer.getPromissoryNotes().containsKey(player.getColor() + "_cf")) {
                    MessageHelper.sendMessageToChannel(
                            nonActivePlayer.getCardsInfoThread(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("tactical.reaction.ceasefire")
                                                    .with("player", nonActivePlayer.getRepresentation()),
                                            Lang.of(game),
                                            game));
                }
            }

            if (CommandCounterHelper.hasCC(nonActivePlayer, activeSystem)
                    && nonActivePlayer.getPlayableActionCards().contains("counterstroke")) {
                List<Button> reverseButtons = new ArrayList<>();
                String key = "counterstroke";
                Integer counterstrokeValue = nonActivePlayer.getActionCards().get(key);
                if (counterstrokeValue == null) {
                    counterstrokeValue = game.getDiscardActionCards().get(key);
                }
                reverseButtons.add(Buttons.green(
                        Constants.AC_PLAY_FROM_HAND
                                + counterstrokeValue + "_counterstroke_"
                                + activeSystem.getPosition(),
                        Msg.of("tactical.reaction.counterstroke.button")
                                .with("system", activeSystem.getRepresentationForButtons(game, nonActivePlayer)),
                        Lang.of(game)));
                reverseButtons.add(Buttons.declineDeleteButtons(Lang.of(game)));
                String cyberMessage = Texts.getBean()
                        .render(
                                Msg.of("tactical.reaction.counterstroke")
                                        .with("player", nonActivePlayer.getRepresentationUnfogged())
                                        .with(
                                                "system",
                                                activeSystem.getRepresentationForButtons(game, nonActivePlayer)),
                                Lang.of(game),
                                game);
                MessageHelper.sendMessageToChannelWithButtons(
                        nonActivePlayer.getCardsInfoThread(), cyberMessage, reverseButtons);
            }
            if (CommandCounterHelper.hasCC(nonActivePlayer, activeSystem)
                    && nonActivePlayer.getPlayableActionCards().contains("tk-riposte")) {
                List<Button> reverseButtons = new ArrayList<>();
                String key = "tk-riposte";
                Integer riposteValue = nonActivePlayer.getActionCards().get(key);
                if (riposteValue == null) {
                    riposteValue = game.getDiscardActionCards().get(key);
                }
                reverseButtons.add(Buttons.green(
                        Constants.AC_PLAY_FROM_HAND + riposteValue + "_riposte_" + activeSystem.getPosition(),
                        Msg.of("tactical.reaction.riposte.button")
                                .with("system", activeSystem.getRepresentationForButtons(game, nonActivePlayer)),
                        Lang.of(game)));
                reverseButtons.add(Buttons.declineDeleteButtons(Lang.of(game)));
                String msg = Texts.getBean()
                        .render(
                                Msg.of("tactical.reaction.riposte")
                                        .with("player", nonActivePlayer.getRepresentationUnfogged())
                                        .with(
                                                "system",
                                                activeSystem.getRepresentationForButtons(game, nonActivePlayer)),
                                Lang.of(game),
                                game);
                MessageHelper.sendMessageToChannelWithButtons(
                        nonActivePlayer.getCardsInfoThread(), msg, reverseButtons);
            }
            boolean hasNonFF = activeSystem
                            .getSpaceUnitHolder()
                            .countPlayersUnitsWithModelCondition(nonActivePlayer, UnitModel::isNonFighterShip)
                    > 0;
            if (nonActivePlayer.getPlayableActionCards().contains("tk-incubate") && hasNonFF) {
                List<Button> buttons = new ArrayList<>();
                String key = "tk-incubate";
                Integer incubateValue = nonActivePlayer.getActionCards().get(key);
                if (incubateValue == null) {
                    incubateValue = game.getDiscardActionCards().get(key);
                }
                buttons.add(Buttons.green(
                        Constants.AC_PLAY_FROM_HAND + incubateValue + "_incubate_" + activeSystem.getPosition(),
                        Msg.of("tactical.reaction.incubate.button")
                                .with("system", activeSystem.getRepresentationForButtons(game, nonActivePlayer)),
                        Lang.of(game)));
                buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));
                String msg = Texts.getBean()
                        .render(
                                Msg.of("tactical.reaction.incubate")
                                        .with("player", nonActivePlayer.getRepresentationUnfogged())
                                        .with(
                                                "system",
                                                activeSystem.getRepresentationForButtons(game, nonActivePlayer)),
                                Lang.of(game),
                                game);
                MessageHelper.sendMessageToChannelWithButtons(nonActivePlayer.getCardsInfoThread(), msg, buttons);
            }
            if (nonActivePlayer.ownsUnit("nivyn_mech")
                    && CheckUnitContainmentService.getTilesContainingPlayersUnits(game, nonActivePlayer, UnitType.Mech)
                            .contains(activeSystem)) {
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.gray(
                        "nivynMechStep1_",
                        Msg.of("tactical.reaction.nivyn.button"),
                        Lang.of(game),
                        FactionEmojis.nivyn));
                buttons.add(Buttons.red(
                        factionCheckerForNonActive + "deleteButtons",
                        Msg.of("tactical.reaction.declineWound.button"),
                        Lang.of(game)));
                MessageHelper.sendMessageToChannelWithButtons(
                        nonActivePlayer.getCorrectChannel(),
                        Texts.getBean()
                                .render(Msg.of("tactical.reaction.wound").with("player", ident), Lang.of(game), game),
                        buttons);
            }
            if (game.playerHasLeaderUnlockedOrAlliance(nonActivePlayer, "arboreccommander")
                    && Helper.getProductionValue(nonActivePlayer, game, activeSystem, false, true) > 0) {
                if (justChecking) {
                    if (!game.isFowMode()) {
                        MessageHelper.sendMessageToChannel(
                                channel,
                                Texts.getBean()
                                        .render(Msg.of("tactical.reaction.dirzugaWarning"), Lang.of(game), game));
                    }
                    numberOfAbilities++;
                } else {
                    Button arboCommander = Buttons.green(
                            factionCheckerForNonActive + "arboCommanderBuild_" + activeSystem.getPosition(),
                            Msg.of("tactical.reaction.build.button"),
                            Lang.of(game));
                    Button decline = Buttons.red(
                            factionCheckerForNonActive + "deleteButtons",
                            Msg.of("tactical.reaction.declineCommander.button"),
                            Lang.of(game));
                    List<Button> buttons = List.of(arboCommander, decline);
                    MessageHelper.sendMessageToChannelWithButtons(
                            nonActivePlayer.getCorrectChannel(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("tactical.reaction.dirzuga").with("player", ident),
                                            Lang.of(game),
                                            game),
                            buttons);
                }
            }
            Player ralnel = nonActivePlayer;
            if (nonActivePlayer.hasAbility("survivalinstinct")
                    && FoWHelper.playerHasActualShipsInSystem(nonActivePlayer, activeSystem)
                    && TeHelperAbilities.getSurvivalInstinctSystemButtons(game, ralnel, activeSystem, null)
                                    .size()
                            > 1) {
                List<Button> buttons =
                        TeHelperAbilities.getSurvivalInstinctSystemButtons(game, ralnel, activeSystem, null);
                MessageHelper.sendMessageToChannelWithButtons(
                        ralnel.getCorrectChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("tactical.reaction.survival").with("player", ralnel.getRepresentation()),
                                        Lang.of(game),
                                        game),
                        buttons);
            }

            if (nonActivePlayer.hasLeaderUnlocked("celdaurihero")
                    && FoWHelper.playerHasPlanetsInSystem(nonActivePlayer, activeSystem)
                    && !activeSystem.isMecatol(game)) {
                if (justChecking) {
                    if (!game.isFowMode()) {
                        MessageHelper.sendMessageToChannel(
                                channel,
                                Texts.getBean().render(Msg.of("tactical.reaction.heroWarning"), Lang.of(game), game));
                    }
                    numberOfAbilities++;
                } else {
                    Button gainTG = Buttons.green(
                            factionCheckerForNonActive + "purgeCeldauriHero_" + activeSystem.getPosition(),
                            Msg.of("tactical.reaction.hero.button"),
                            Lang.of(game));
                    Button decline = Buttons.red(
                            factionCheckerForNonActive + "deleteButtons",
                            Msg.of("tactical.reaction.skipHero.button"),
                            Lang.of(game));
                    List<Button> buttons = List.of(gainTG, decline);
                    MessageHelper.sendMessageToChannelWithButtons(
                            nonActivePlayer.getCorrectChannel(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("tactical.reaction.hero").with("player", ident),
                                            Lang.of(game),
                                            game),
                            buttons);
                }
            }
            if (nonActivePlayer.hasAnyUnit("mahact_mech", "mahact_mech_y")
                    && nonActivePlayer.hasMechInSystem(activeSystem)
                    && nonActivePlayer.getMahactCC().contains(player.getColor())
                    && !isLawInPlay(game, "articles_war")) {
                String mechName = nonActivePlayer.hasUnit("mahact_mech_y") ? "Starlancer Y" : "Starlancer";
                String tokenLocation = nonActivePlayer.hasAbility("primacy")
                        ? Texts.getBean().render(Msg.of("tactical.reaction.primacy"), Lang.of(game), game)
                        : Texts.getBean().render(Msg.of("tactical.reaction.fleet"), Lang.of(game), game);
                if (justChecking) {
                    if (!game.isFowMode()) {
                        MessageHelper.sendMessageToChannel(
                                channel,
                                Texts.getBean()
                                        .render(
                                                Msg.of("tactical.reaction.mechWarning")
                                                        .with("mech", mechName),
                                                Lang.of(game),
                                                game));
                    }
                    numberOfAbilities++;
                } else {
                    Button gainTG = Buttons.green(
                            factionCheckerForNonActive + "mahactMechHit_" + activeSystem.getPosition() + "_"
                                    + player.getColor(),
                            Msg.of("tactical.reaction.return.button").with("color", player.getColor()),
                            Lang.of(game));
                    Button decline = Buttons.red(
                            factionCheckerForNonActive + "deleteButtons",
                            Msg.of("tactical.reaction.declineMech.button"),
                            Lang.of(game));
                    List<Button> buttons = List.of(gainTG, decline);
                    MessageHelper.sendMessageToChannelWithButtons(
                            nonActivePlayer.getCorrectChannel(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("tactical.reaction.mech")
                                                    .with("player", ident)
                                                    .with("color", player.getColor())
                                                    .with("pool", tokenLocation)
                                                    .with("mech", mechName),
                                            Lang.of(game),
                                            game),
                            buttons);
                }
            }
            if (nonActivePlayer.hasUnit("sigma_naalu_mech")
                    && nonActivePlayer.hasMechInSystem(activeSystem)
                    && !isLawInPlay(game, "articles_war")) {
                if (justChecking) {
                    if (!game.isFowMode()) {
                        MessageHelper.sendMessageToChannel(
                                channel,
                                Texts.getBean()
                                        .render(Msg.of("tactical.reaction.harbingerWarning"), Lang.of(game), game));
                    }
                    numberOfAbilities++;
                } else {
                    MessageHelper.sendMessageToChannel(
                            nonActivePlayer.getCorrectChannel(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("tactical.reaction.harbinger")
                                                    .with("player", ident),
                                            Lang.of(game),
                                            game));
                }
            }
            if (nonActivePlayer.hasTechReady("nf")
                    && FoWHelper.playerHasShipsInSystem(nonActivePlayer, activeSystem)
                    && nonActivePlayer.getStrategicCC() > 0) {
                if (justChecking) {
                    if (!game.isFowMode()) {
                        MessageHelper.sendMessageToChannel(
                                channel,
                                Texts.getBean().render(Msg.of("tactical.reaction.nullWarning"), Lang.of(game), game));
                    }
                    numberOfAbilities++;
                } else {
                    Button gainTG = Buttons.green(
                            factionCheckerForNonActive + "nullificationField_" + activeSystem.getPosition() + "_"
                                    + player.getColor(),
                            Msg.of("tactical.reaction.nullify.button"),
                            Lang.of(game));
                    Button decline = Buttons.red(
                            factionCheckerForNonActive + "deleteButtons",
                            Msg.of("tactical.reaction.skipNull.button"),
                            Lang.of(game));
                    List<Button> buttons = List.of(gainTG, decline);
                    MessageHelper.sendMessageToChannelWithButtons(
                            channel,
                            Texts.getBean()
                                    .render(
                                            Msg.of("tactical.reaction.nullify").with("player", ident),
                                            Lang.of(game),
                                            game),
                            buttons);
                }
            }
            if (game.playerHasLeaderUnlockedOrAlliance(nonActivePlayer, "yssarilcommander")
                    && FoWHelper.playerHasUnitsInSystem(nonActivePlayer, activeSystem)) {
                if (justChecking) {
                    if (!game.isFowMode()) {
                        MessageHelper.sendMessageToChannel(
                                channel,
                                Texts.getBean().render(Msg.of("tactical.reaction.ataWarning"), Lang.of(game), game));
                    }
                    numberOfAbilities++;
                } else {
                    Button lookAtACs = Buttons.green(
                            factionCheckerForNonActive + "yssarilcommander_ac_" + player.getFaction(),
                            Msg.of("tactical.reaction.actions.button").with("count", player.getAcCount()),
                            Lang.of(game));
                    Button lookAtPNs = Buttons.green(
                            factionCheckerForNonActive + "yssarilcommander_pn_" + player.getFaction(),
                            Msg.of("tactical.reaction.notes.button").with("count", player.getPnCount()),
                            Lang.of(game));
                    Button lookAtSOs = Buttons.green(
                            factionCheckerForNonActive + "yssarilcommander_so_" + player.getFaction(),
                            (IsPlayerElectedService.isPlayerElected(game, player, "censure")
                                            ? Msg.of("tactical.reaction.censured.button")
                                            : Msg.of("tactical.reaction.objectives.button"))
                                    .with("count", player.getSo()),
                            Lang.of(game));
                    Button decline = Buttons.red(
                            factionCheckerForNonActive + "deleteButtons",
                            Msg.of("tactical.reaction.skipAta.button"),
                            Lang.of(game));
                    List<Button> buttons = List.of(lookAtACs, lookAtPNs, lookAtSOs, decline);
                    MessageHelper.sendMessageToChannelWithButtons(
                            nonActivePlayer.getCorrectChannel(),
                            Texts.getBean()
                                    .render(Msg.of("tactical.reaction.ata").with("player", ident), Lang.of(game), game),
                            buttons);
                }
            }
            if (nonActivePlayer.hasTech("tf-stymie")
                    && !game.isFowMode()
                    && FoWHelper.playerHasUnitsInSystem(nonActivePlayer, activeSystem)) {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("tactical.reaction.stymie").with("player", player.getRepresentation()),
                                        Lang.of(game),
                                        game));
            }
            List<String> pns = new ArrayList<>(player.getPromissoryNotesInPlayArea());
            for (String pn : pns) {
                Player pnOwner = game.getPNOwner(pn);
                if (pnOwner == null
                        || !pnOwner.isRealPlayer()
                        || !pnOwner.getFaction().equalsIgnoreCase(nonActivePlayer.getFaction())) {
                    continue;
                }
                PromissoryNoteModel pnModel = Mapper.getPromissoryNotes().get(pn);
                if (pnModel.returnsWhenActivatingSystemWithOwnerUnits()
                        && FoWHelper.playerHasUnitsInSystem(pnOwner, activeSystem)) {
                    if (justChecking) {
                        if (!game.isFowMode()) {
                            MessageHelper.sendMessageToChannel(
                                    channel,
                                    Texts.getBean()
                                            .render(
                                                    Msg.of("tactical.reaction.noteWarning")
                                                            .with("note", pnModel.getName()),
                                                    Lang.of(game),
                                                    game));
                        }
                        numberOfAbilities++;
                    } else {
                        SendPromissoryService.returnPromissoryFromPlayAreaToOwner(event, game, player, pnOwner, pn);

                        if ("dspntold".equalsIgnoreCase(pn)) {
                            player.setFleetCC(player.getFleetCC() - 1);
                            checkFleetInEveryTile(player, game);
                            MessageHelper.sendMessageToChannel(
                                    channel,
                                    Texts.getBean()
                                            .render(
                                                    Msg.of("tactical.reaction.allegiant")
                                                            .with("player", player.getRepresentation()),
                                                    Lang.of(game),
                                                    game));
                        }
                    }
                }
            }
        }
        return numberOfAbilities;
    }

    public static boolean checkForTechSkips(Game game, String planetName) {
        Planet planet = game.getPlanetsInfo().get(planetName);
        return planet != null && !planet.getTechSpecialities().isEmpty();
    }

    public static String getTechSkipAttachments(Game game, String planetName) {
        Tile tile = game.getTile(AliasHandler.resolveTile(planetName));
        if (tile == null) {
            List<String> fakePlanets = new ArrayList<>(List.of(
                    "custodiavigilia",
                    "ghoti",
                    "ocean1",
                    "ocean2",
                    "ocean3",
                    "ocean4",
                    "ocean5",
                    "triad",
                    "grove",
                    "bannerhall1",
                    "bannerhall2",
                    "bannerhall3"));
            if (!fakePlanets.contains(planetName))
                BotLogger.warning(
                        new LogOrigin(game), "Couldn't find tile for " + planetName + " in game " + game.getName());
            return "none";
        }
        UnitHolder unitHolder = tile.getUnitHolders().get(planetName);
        if (unitHolder == null) {
            BotLogger.warning(
                    new LogOrigin(game), "Couldn't find unitholder for " + planetName + " in game " + game.getName());
            return "none";
        }
        Set<String> tokenList = unitHolder.getTokenList();
        if (CollectionUtils.containsAny(
                tokenList,
                "attachment_warfare.png",
                "attachment_cybernetic.png",
                "attachment_biotic.png",
                "attachment_propulsion.png")) {
            String type = "warfare";
            if (tokenList.contains("attachment_" + type + ".png")) {
                return type;
            }
            type = "cybernetic";
            if (tokenList.contains("attachment_" + type + ".png")) {
                return type;
            }
            type = "propulsion";
            if (tokenList.contains("attachment_" + type + ".png")) {
                return type;
            }
            type = "biotic";
            if (tokenList.contains("attachment_" + type + ".png")) {
                return type;
            }
        }
        return "none";
    }

    public static List<Button> getXxchaAgentReadyButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        SupportedLanguage lang = Lang.forCorrectChannel(player);
        for (String planet : player.getExhaustedPlanets()) {
            buttons.add(Buttons.green(
                    "refresh_" + planet + "_" + player.getFaction(),
                    readyLabel(Helper.getPlanetRepresentation(planet, game)),
                    lang));
        }
        buttons.add(Buttons.red("deleteButtons_spitItOut", Msg.of("common.gameplay.delete.button"), Lang.of(game)));
        return buttons;
    }

    public static List<Button> getAllTechsToReady(Player player) {
        List<Button> buttons = new ArrayList<>();
        SupportedLanguage lang = Lang.forCorrectChannel(player);
        for (String tech : player.getExhaustedTechs()) {
            buttons.add(Buttons.green(
                    "biostimsReady_tech_" + tech,
                    readyLabel(Mapper.getTechs().get(tech).getName()),
                    lang));
        }
        return buttons;
    }

    public static void sendAllTechsNTechSkipPlanetsToReady(
            Game game, GenericInteractionCreateEvent event, Player player, boolean absol) {
        List<Button> buttons = new ArrayList<>();
        SupportedLanguage lang = Lang.of(event, game);
        for (String tech : player.getExhaustedTechs()) {
            buttons.add(Buttons.green(
                    "biostimsReady_tech_" + tech,
                    readyLabel(Mapper.getTechs().get(tech).getName()),
                    lang));
        }
        if (!absol) {
            for (String planet : player.getExhaustedPlanets()) {
                if (checkForTechSkips(game, planet)) {
                    buttons.add(Buttons.green(
                            "biostimsReady_planet_" + planet,
                            readyLabel(Helper.getPlanetRepresentation(planet, game)),
                            lang));
                }
            }
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Msg.of("turn.ready.choose").with("planets", Arg.raw(absol ? "no" : "yes")),
                lang,
                game,
                buttons);
    }

    public static void sendAllAgentsAndAbilitiesToReady(GenericInteractionCreateEvent event, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (String planet : player.getExhaustedPlanets()) {
            buttons.add(Buttons.green(
                    "belkoseaYellowTechReady_planet_" + planet,
                    "Ready " + Helper.getPlanetRepresentation(planet, player.getGame())));
        }
        for (String ability : player.getExhaustedPlanetsAbilities()) {
            buttons.add(Buttons.green("belkoseaYellowTechReady_ability_" + ability, "Ready " + ability + " Ability"));
        }
        String msg = "Please choose a component to ready.";

        for (String relic : player.getExhaustedRelics()) {
            buttons.add(Buttons.green(
                    "belkoseaYellowTechReady_relic_" + relic,
                    "Ready " + Mapper.getRelic(relic).getName() + " Relic"));
        }
        for (Leader leader : player.getLeaders()) {
            if (leader.isExhausted()) {
                buttons.add(Buttons.green(
                        "belkoseaYellowTechReady_leader_" + leader.getId(),
                        "Ready " + Mapper.getLeader(leader.getId()).getName() + " Leader"));
            }
        }
        for (String breakthrough : player.getBreakthroughIDs()) {
            if (player.isBreakthroughUnlocked(breakthrough) && player.isBreakthroughExhausted(breakthrough)) {
                buttons.add(Buttons.green(
                        "belkoseaYellowTechReady_breakthrough_" + breakthrough,
                        "Ready " + Mapper.getBreakthrough(breakthrough).getName() + " Breakthrough"));
            }
        }
        for (UnitModel monument : MonumentsService.getExhaustedMonuments(player.getGame(), player)) {
            buttons.add(Buttons.green(
                    "belkoseaYellowTechReady_monument_" + monument.getId(),
                    "Ready " + monument.getName() + " Monument"));
        }
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), msg, buttons);
    }

    public static void celdauriRedTech(Player player, Game game, GenericInteractionCreateEvent event) {
        List<Button> buttonsToRemoveCC = new ArrayList<>();
        if (player.getStrategicCC() > 0) {
            player.setStrategicCC(player.getStrategicCC() - 1);
            ButtonHelperCommanders.resolveMuaatCommanderCheck(
                    player,
                    game,
                    event,
                    FactionEmojis.celdauri + " " + TechEmojis.WarfareTech + "Emergency Mobilization Protocols");
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentation()
                            + " spent 1 command token from their strategy pool to remove command token from a system where they have a space dock.");
        }
        String factionChecker = player.factionButtonChecker();
        for (Tile tile : getTilesWithYourCC(player, game, event)) {
            if (CheckUnitContainmentService.getTilesContainingPlayersUnits(game, player, UnitType.Spacedock)
                    .contains(tile)) {
                buttonsToRemoveCC.add(Buttons.green(
                        factionChecker + "removeCCFromBoard_celdauriRedTech_" + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)));
            }
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Texts.getBean().render(Msg.of("common.gameplay.token"), Lang.of(game), game),
                buttonsToRemoveCC);
    }

    public static void sendAbsolX89NukeOptions(Game game, GenericInteractionCreateEvent event, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (String planet : player.getPlanets()) {
            buttons.add(Buttons.green(
                    "absolX89Nuke_" + planet, "War Crime " + Helper.getPlanetRepresentation(planet, game)));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Texts.getBean().render(Msg.of("common.gameplay.target"), Lang.of(game), game),
                buttons);
    }

    public static List<Button> getPsychoTechPlanets(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (String planet : player.getReadiedPlanets()) {
            if (checkForTechSkips(game, planet)) {
                buttons.add(Buttons.green(
                        "psychoExhaust_" + planet,
                        Msg.of("turn.psychoarcheology.exhaust.button")
                                .with("planet", Arg.raw(Helper.getPlanetRepresentation(planet, game))),
                        Lang.forCorrectChannel(player)));
            }
        }
        buttons.add(Buttons.DELETE_BUTTONS);
        return buttons;
    }

    @ButtonHandler("psychoExhaust_")
    public static void resolvePsychoExhaust(Game game, ButtonInteractionEvent event, Player player, String buttonID) {
        int oldTg = player.getTg();
        player.setTg(oldTg + 1);
        String planet = buttonID.split("_")[1];
        player.exhaustPlanet(planet);
        MessageHelper.sendMessageToEventChannel(
                event,
                Msg.of("turn.psychoarcheology.exhausted")
                        .with("player", Arg.raw(player.getFactionEmoji()))
                        .with("planet", Arg.raw(Helper.getPlanetRepresentation(planet, game)))
                        .with("before", Arg.raw(String.valueOf(oldTg)))
                        .with("after", Arg.raw(String.valueOf(player.getTg()))),
                game);
        ButtonHelperAbilities.pillageCheck(player, game);
        ButtonHelperAgents.resolveArtunoCheck(player, 1);
        deleteButtonAndDeleteMessageIfEmpty(event);
    }

    @ButtonHandler("biostimsReady_")
    public static void bioStimsReady(Game game, GenericInteractionCreateEvent event, Player player, String buttonID) {
        buttonID = buttonID.replace("biostimsReady_", "");
        String last = buttonID.substring(buttonID.lastIndexOf('_') + 1);
        if (buttonID.contains("tech_")) {
            last = buttonID.replace("tech_", "");
            player.refreshTech(last);
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Msg.of("turn.ready.readiedTech")
                            .with("player", Arg.raw(player.getRepresentation(false, false)))
                            .with("tech", Arg.raw(Mapper.getTech(last).getRepresentation(false))),
                    game);
            CommanderUnlockCheckService.checkPlayer(player, "kolume");
        } else {
            player.refreshPlanet(last);
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Msg.of("turn.ready.readiedPlanet")
                            .with("player", Arg.player(player, Arg.PlayerForm.REPRESENTATION))
                            .with("planet", Arg.raw(Helper.getPlanetRepresentation(last, game))),
                    game);
        }
        deleteMessage(event);
    }

    public static boolean isPlayerOverLimit(Game game, Player player) {
        if (player.hasAbility("crafty")) {
            return false;
        }
        int limit = getACLimit(game, player);
        return player.getAcCount() > limit;
    }

    public static int getACLimit(Game game, Player player) {
        if (player.hasAbility("crafty")) {
            return UNLIMITED_AC_HAND;
        }
        return baseACLimit(game, player) + acLimitBonus(game, player);
    }

    public static int getACLimitUnderSanctions(Game game, Player player) {
        if (player.hasAbility("crafty")) {
            return UNLIMITED_AC_HAND;
        }
        int base = areActionCardsImmuneToLaws(player) ? AC_HAND_LIMIT : SANCTIONS_AC_HAND_LIMIT;
        return base + acLimitBonus(game, player);
    }

    public static boolean areActionCardsImmuneToLaws(Player player) {
        return player.hasTech("frmiscxyrixg");
    }

    private static int baseACLimit(Game game, Player player) {
        if (areActionCardsImmuneToLaws(player)) {
            return AC_HAND_LIMIT;
        }
        if (isLawInPlay(game, "absol_sanctions")) {
            return absolSanctionsACLimit(game, player);
        }
        if (isLawInPlay(game, "sanctions") && !game.isAbsolMode()) {
            return SANCTIONS_AC_HAND_LIMIT;
        }
        return AC_HAND_LIMIT;
    }

    private static int absolSanctionsACLimit(Game game, Player player) {
        String electedFaction = game.getLawsInfo().get("absol_sanctions");
        boolean elected = electedFaction != null && electedFaction.equalsIgnoreCase(player.getFaction());
        boolean controlsTokenOnLaw = game.getStoredValue(
                        "controlTokensOnAgenda" + game.getLaws().get("absol_sanctions"))
                .contains(player.getColor());
        return elected || controlsTokenOnLaw ? ABSOL_SANCTIONS_FAVOURED_AC_HAND_LIMIT : SANCTIONS_AC_HAND_LIMIT;
    }

    private static int acLimitBonus(Game game, Player player) {
        int bonus = 0;
        if (player.getTechs().contains("absol_nm")) {
            bonus += 3;
        }
        if (player.getRelics().contains("e6-g0_network")) {
            bonus += 2;
        }
        if (player.hasAbility("neurotropic_dormant")) {
            bonus += 1;
        }
        if (player.hasAbility("neurotropic_active")) {
            bonus += 2;
        }
        if (game.playerHasLeaderUnlockedOrAlliance(player, "xyrixcommander")) {
            bonus += 3;
        }
        return bonus;
    }

    public static void checkACLimit(Game game, Player player) {
        int limit = getACLimit(game, player);
        if (isPlayerOverLimit(game, player)) {
            MessageChannel channel = game.getMainGameChannel();
            if (game.isFowMode()) {
                channel = player.getPrivateChannel();
            }
            Arg.Value ident = Arg.player(player, Arg.PlayerForm.UNFOGGED);
            MessageHelper.sendMessageToChannel(
                    channel,
                    Msg.of("ac.handLimit.exceeding")
                            .with("player", ident)
                            .with("limit", Arg.raw(String.valueOf(limit))),
                    game.isFowMode() ? Lang.of(player) : Lang.of(game),
                    game);
            sendToCardsInfo(
                    player,
                    Msg.of("ac.handLimit.discard").with("player", ident),
                    ActionCardHelper.getDiscardActionCardButtons(player, false));
        }
    }

    public static void updateMap(Game game, GenericInteractionCreateEvent event) {
        updateMap(game, event, "");
    }

    public static void updateMap(Game game, GenericInteractionCreateEvent event, Msg message) {
        updateMap(game, event, Texts.getBean().render(message, Lang.of(game), game));
    }

    public static void updateMap(Game game, GenericInteractionCreateEvent event, String message) {
        String threadName = game.getName() + "-bot-map-updates";
        List<ThreadChannel> threadChannels = game.getActionsChannel().getThreadChannels();
        MapRenderPipeline.queue(game, event, DisplayType.all, fileUpload -> {
            if (game.isFowMode()) {
                if (!event.getMessageChannel().getName().contains("announcements")) {
                    MessageHelper.sendFileUploadToChannel(event.getMessageChannel(), fileUpload);
                }
                return;
            }

            List<Button> buttonsWeb = Buttons.mapImageButtons(game);
            Consumer<Message> persistMessageId =
                    msg -> SpringContext.getBean(GameImageService.class).saveDiscordMessage(game.getName(), msg);

            for (ThreadChannel thread : threadChannels) {
                if (threadName.equals(thread.getName())) {
                    sendFileWithCorrectButtons(thread, fileUpload, message, buttonsWeb, game, persistMessageId);
                    return;
                }
            }

            sendFileWithCorrectButtons(
                    event.getMessageChannel(), fileUpload, message, buttonsWeb, game, persistMessageId);
        });
    }

    public static void sendFileWithCorrectButtons(
            MessageChannel channel, FileUpload fileUpload, String message, List<Button> buttons, Game game) {
        sendFileWithCorrectButtons(channel, fileUpload, message, buttons, game, null);
    }

    public static void sendFileWithCorrectButtons(
            MessageChannel channel,
            FileUpload fileUpload,
            String message,
            List<Button> buttons,
            Game game,
            @Nullable Consumer<Message> onSuccess) {
        if (!AsyncTi4WebsiteHelper.uploadsEnabled() || game.isFowMode()) {
            MessageHelper.sendFileToChannelAndAddLinkToButtons(channel, fileUpload, message, buttons, onSuccess);
        } else {
            MessageHelper.sendFileToChannelWithButtonsAfter(channel, fileUpload, message, buttons, onSuccess);
        }
    }

    public static boolean canMoveOutOfLockedSystems(Player player, Game game) {
        if (game.isDominusOrb()
                || game.isL1Hero()
                || player.hasTech("tf-desperados")
                || player.hasAbility("desperados_br")
                || player.hasTech("tf-fraactalspikedrives")
                || !player.getStoredValue("phantomEnergy").isEmpty()
                || player.hasTech("fsd")) {
            return true;
        }
        return player.getLeader("nomadhero").map(Leader::isActive).orElse(false);
    }

    public static boolean canMoveOutOfLockedSystems(Player player, Game game, Tile tile) {
        return ChoirLeadersHandler.hasActiveFuneralProcession(player)
                || (DeepBreakthroughHandler.hasEventHorizonAllowance(game, player)
                        && tile.getPlanetUnitHolders().isEmpty())
                || canMoveOutOfLockedSystems(player, game)
                || NatauLeadersHandler.canMoveOutOfLockedAnomaly(game, player, tile);
    }

    public static int getAllTilesWithAlphaNBetaNUnits(Player player, Game game) {
        int count = 0;
        for (Tile tile : game.getTileMap().values().stream()
                .filter(t -> t.containsPlayersUnits(player))
                .toList()) {
            if (FoWHelper.playerHasUnitsInSystem(player, tile)
                    && FoWHelper.doesTileHaveAlphaOrBeta(game, tile.getPosition())) {
                count += 1;
            }
        }
        return count;
    }

    public static int getNumberOfGroundForces(Player player, UnitHolder uH) {
        if (uH == null || player == null) return 0;
        return uH.countPlayersUnitsWithModelCondition(player, UnitModel::getIsGroundForce);
    }

    public static int getNumberOfTilesPlayerIsInWithNoPlanets(Game game, Player player) {
        int count = 0;
        for (Tile tile : game.getTileMap().values()) {
            if (FoWHelper.playerHasUnitsInSystem(player, tile)
                    && tile.getPlanetUnitHolders().isEmpty()) {
                count++;
            }
        }
        return count;
    }

    public static int getNumberOfUncontrolledNonLegendaryPlanets(Game game) {
        int count = 0;
        for (Tile tile : game.getTileMap().values()) {
            for (Planet plan : tile.getPlanetUnitHolders()) {
                if (plan.getName().contains("mallice")) {
                    continue;
                }
                if (plan.isLegendary()) {
                    continue;
                }
                boolean unowned = true;
                for (Player player : game.getRealPlayers()) {
                    if (player.getPlanets().contains(plan.getName())) {
                        unowned = false;
                        break;
                    }
                }
                if (unowned) {
                    count++;
                }
            }
        }
        return count;
    }

    public static int getNumberOfNonHomeAnomaliesPlayerIsIn(Game game, Player player) {
        int count = 0;
        int asteroids = 0;
        int grav = 0;
        int nebula = 0;
        int totalNumber = 0;
        for (Tile tile : game.getTileMap().values()) {
            if (FoWHelper.playerHasUnitsInSystem(player, tile) && tile.isAnomaly() && !tile.isHomeSystem(game)) {
                if (tile.isGravityRift(game, player) && grav < 1) {
                    grav = 1;
                }
                if (tile.isNebula(game) && nebula < 1) {
                    nebula = 1;
                }
                if (tile.isAsteroidField() && asteroids < 1) {
                    asteroids = 1;
                }
                if (!tile.isGravityRift(game, player) && !tile.isNebula(game) && !tile.isAsteroidField()) {
                    count = 1;
                }

                totalNumber++;
            }
        }

        return Math.min(count + asteroids + grav + nebula, totalNumber);
    }

    public static int getNumberOfAsteroidsPlayerIsIn(Game game, Player player) {
        int count = 0;
        for (Tile tile : game.getTileMap().values()) {
            if (tile.isAsteroidField() && FoWHelper.playerHasShipsInSystem(player, tile)) {
                count++;
            }
        }
        return count;
    }

    public static int getNumberOfXTypePlanets(Player player, Game game, String type, boolean alliance) {

        return getNumberOfXTypePlanets(player, game, type, alliance, false);
    }

    public static int getNumberOfXTypePlanets(Player player, Game game, String type, boolean alliance, boolean secret) {
        int count = 0;
        List<String> planets = player.getPlanetsAllianceMode();
        if (!alliance) {
            planets = new ArrayList<>();
            Set<Planet> planetUh = player.getPlanetsForScoring(secret);
            for (Planet plan : planetUh) {
                planets.add(plan.getName());
            }
        }
        for (String planet : planets) {
            Planet p = game.getPlanetsInfo().get(planet);
            if (p != null && p.getPlanetTypes().contains(type)) {
                count++;
            }
        }
        return count;
    }

    public static int checkHighestProductionSystem(Player player, Game game) {
        int count = 0;
        for (Tile tile : game.getTileMap().values()) {
            if (FoWHelper.playerHasUnitsInSystem(player, tile)
                    && Helper.getProductionValue(player, game, tile, false) > count) {
                count = Helper.getProductionValue(player, game, tile, false);
            }
        }
        if (count > 0 && game.playerHasLeaderUnlockedOrAlliance(player, "gledgecommander")) {
            count -= getNumberOfUnitsOnTheBoard(game, player, "sd");
        }
        return count;
    }

    public static int checkHighestCostSystem(Player player, Game game) {
        int count = 0;
        for (Tile tile : game.getTileMap().values()) {
            if (FoWHelper.playerHasShipsInSystem(player, tile) && checkValuesOfNonFighterShips(player, tile) > count) {
                count = checkValuesOfNonFighterShips(player, tile);
            }
        }
        return count;
    }

    @ButtonHandler("addMinorFactionsInfantry")
    public static void addMinorFactionsInfantry(Game game, ButtonInteractionEvent event) {

        if (!game.isMinorFactionsMode()) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(), Texts.getBean().render(Msg.of("common.gameplay.minor"), Lang.of(game), game));
            return;
        }
        if (game.getRealPlayers().size() < 3 && game.getPlayers().size() > 3) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean().render(Msg.of("common.gameplay.minorSetup"), Lang.of(game), game));
            return;
        }
        String neutral = game.getNeutralColor();
        for (Tile tile : game.getTileMap().values()) {
            if (tile.isHomeSystem() && !tile.isHomeSystem(game)) {
                int size = tile.getPlanetUnitHolders().size();

                for (UnitHolder planet : tile.getPlanetUnitHolders()) {
                    if (size == 3) {
                        AddUnitService.addUnits(event, tile, game, neutral, "1 infantry " + planet.getName());
                    }
                    if (size == 1) {
                        AddUnitService.addUnits(event, tile, game, neutral, "3 infantry " + planet.getName());
                    }
                    if (size == 2) {
                        AddUnitService.addUnits(event, tile, game, neutral, "2 infantry " + planet.getName());
                        size = 3;
                    }
                }
            }
        }
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                Texts.getBean().render(Msg.of("common.gameplay.minorInfantry"), Lang.of(game), game));

        deleteMessage(event);
    }

    public static int checkNumberNonFighterShips(Player player, Tile tile) {
        return checkNumberNonFighterShips(player, tile, true);
    }

    public static int checkNumberNonFighterShips(Player player, Tile tile, boolean includeMechs) {
        int count = 0;
        UnitHolder space = tile.getUnitHolders().get("space");
        for (UnitKey unit : space.getUnitKeys()) {
            if (!player.unitBelongsToPlayer(unit)) continue;

            List<UnitModel> unitModels = player.getUnitsByAsyncID(unit.asyncID());
            if (unitModels.isEmpty()) continue;

            UnitModel removedUnit = unitModels.getFirst();
            if (removedUnit.getIsShip() && !removedUnit.getAsyncId().contains("ff")) {
                count += space.getUnitCount(unit);
            } else if (includeMechs
                    && "mech".equalsIgnoreCase(removedUnit.getBaseType())
                    && player.hasUnit("naaz_mech_space")
                    && !player.hasUnit("naaz_voltron")) {
                count += space.getUnitCount(unit);
            }
        }
        for (UnitHolder uH : tile.getPlanetUnitHolders()) {
            for (UnitKey unit : uH.getUnitKeys()) {
                if (!player.unitBelongsToPlayer(unit)) continue;

                List<UnitModel> unitModels = player.getUnitsByAsyncID(unit.asyncID());
                if (unitModels.isEmpty()) continue;

                UnitModel removedUnit = unitModels.getFirst();
                if (removedUnit.getIsShip() && !removedUnit.getAsyncId().contains("ff")) {
                    count += uH.getUnitCount(unit);
                }
            }
        }
        return count;
    }

    public static int checkNumberShips(Player player, Tile tile) {
        int count = 0;
        UnitHolder space = tile.getUnitHolders().get("space");
        for (UnitKey unit : space.getUnitKeys()) {
            if (!player.unitBelongsToPlayer(unit)) continue;

            if (!player.getUnitsByAsyncID(unit.asyncID()).isEmpty()) {
                UnitModel removedUnit = player.getUnitsByAsyncID(unit.asyncID()).getFirst();
                if (removedUnit.getIsShip()) {
                    count += space.getUnitCount(unit);
                }
            } else {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentation() + " you have no unitModel for the unit " + unit.unitName()
                                + " in tile " + tile.getPosition());
            }
        }
        return count;
    }

    public static int checkNumberNonFighterShipsWithoutSpaceCannon(Player player, Tile tile) {
        int count = 0;
        UnitHolder space = tile.getUnitHolders().get("space");
        for (UnitKey unit : space.getUnitKeys()) {
            if (!player.unitBelongsToPlayer(unit)) continue;

            UnitModel removedUnit = player.getUnitsByAsyncID(unit.asyncID()).getFirst();
            if (removedUnit.getIsShip()
                    && !removedUnit.getAsyncId().contains("ff")
                    && removedUnit.getSpaceCannonDieCount() == 0) {
                count += space.getUnitCount(unit);
            }
        }
        return count;
    }

    public static int checkTypesOfNonFighterShips(Player player, Tile tile) {
        int count = 0;
        UnitHolder space = tile.getUnitHolders().get("space");
        for (UnitKey unit : space.getUnitKeys()) {
            if (!player.unitBelongsToPlayer(unit)) continue;

            UnitModel removedUnit = player.getUnitFromUnitKey(unit);
            if (removedUnit.getIsShip() && !removedUnit.getAsyncId().contains("ff")) {
                count += 1;
            }
        }
        return count;
    }

    private static int checkValuesOfNonFighterShips(Player player, Tile tile) {
        int count = 0;
        UnitHolder space = tile.getUnitHolders().get("space");
        for (UnitKey unit : space.getUnitKeys()) {
            if (!player.unitBelongsToPlayer(unit)) continue;

            UnitModel removedUnit = player.getUnitFromUnitKey(unit);
            if (removedUnit.getIsShip() && !removedUnit.getAsyncId().contains("ff")) {
                count += (int) removedUnit.getCost() * space.getUnitCount(unit);
            }
        }
        return count;
    }

    public static float checkValuesOfUnits(Player player, Tile tile, String type) {
        float count = 0;
        for (UnitHolder uh : tile.getUnitHolders().values()) {
            for (UnitKey unit : uh.getUnitKeys()) {
                if (!player.unitBelongsToPlayer(unit)) continue;
                UnitModel removedUnit = player.getUnitFromUnitKey(unit);
                if (removedUnit == null) continue;

                if (removedUnit.getIsShip() || removedUnit.getIsGroundForce()) {
                    if (("ground".equalsIgnoreCase(type) && removedUnit.getIsShip())
                            || ("space".equalsIgnoreCase(type) && removedUnit.getIsGroundForce())) {
                        continue;
                    }
                    count += removedUnit.getCost() * uh.getUnitCount(unit);
                }
            }
        }
        return Math.round(count * 10) / 10.0f;
    }

    public static float checkUnitAbilityValuesOfUnits(Player player, Game game, Tile tile) {
        float count = 0;
        for (UnitHolder uh : tile.getUnitHolders().values()) {
            for (UnitKey unit : uh.getUnitKeys()) {
                if (!player.unitBelongsToPlayer(unit)) continue;
                UnitModel removedUnit = player.getUnitFromUnitKey(unit);
                if (removedUnit == null) continue;

                float hitChance;
                if (removedUnit.getAfbDieCount(player) > 0) {
                    hitChance = ((11.0f - removedUnit.getAfbHitsOn(player)) / 10);
                    if (game.playerHasLeaderUnlockedOrAlliance(player, "jolnarcommander")
                            || player.hasTech("tf-tacticalbrilliance")) {
                        hitChance = 1 - ((1 - hitChance) * (1 - hitChance));
                    }
                    count += removedUnit.getAfbDieCount(player) * hitChance * uh.getUnitCount(unit);
                }
                if (removedUnit.getSpaceCannonDieCount(player) > 0) {
                    hitChance = ((11.0f - removedUnit.getSpaceCannonHitsOn(player)) / 10);
                    if (game.playerHasLeaderUnlockedOrAlliance(player, "jolnarcommander")
                            || player.hasTech("tf-tacticalbrilliance")) {
                        hitChance = 1 - ((1 - hitChance) * (1 - hitChance));
                    }
                    count += removedUnit.getSpaceCannonDieCount(player) * hitChance * uh.getUnitCount(unit);
                }
                if (removedUnit.getBombardDieCount() > 0) {
                    hitChance = ((11.0f - removedUnit.getBombardHitsOn()) / 10);
                    if (game.playerHasLeaderUnlockedOrAlliance(player, "jolnarcommander")
                            || player.hasTech("tf-tacticalbrilliance")) {
                        hitChance = 1 - ((1 - hitChance) * (1 - hitChance));
                    }
                    float combatValue = removedUnit.getBombardDieCount() * hitChance * uh.getUnitCount(unit);
                    if (player.hasTech("x89c4")) {
                        combatValue *= 2.0f;
                    }
                    count += combatValue;
                }
            }
        }
        return Math.round(count * 10) / 10.0f;
    }

    public static float checkCombatValuesOfUnits(Player player, Tile tile, String type) {
        float count = 0;
        for (UnitHolder uh : tile.getUnitHolders().values()) {
            for (UnitKey unit : uh.getUnitKeys()) {
                if (!player.unitBelongsToPlayer(unit)) continue;
                UnitModel removedUnit = player.getUnitFromUnitKey(unit);
                if (removedUnit == null) continue;

                float unrelententing = 0;
                if (player.hasAbility("unrelenting")) {
                    unrelententing = 0.1f;
                } else if (player.hasAbility("fragile")) {
                    unrelententing = -0.1f;
                }
                if (removedUnit.getIsShip() || removedUnit.getIsGroundForce()) {
                    if (("ground".equalsIgnoreCase(type) && removedUnit.getIsShip())
                            || ("space".equalsIgnoreCase(type) && removedUnit.getIsGroundForce())) {
                        continue;
                    }
                    float combatValue = removedUnit.getCombatDieCount()
                            * ((11.0f - removedUnit.getCombatHitsOn()) / 10 + unrelententing)
                            * uh.getUnitCount(unit);

                    if ("ground".equalsIgnoreCase(type) && player.hasTech("x89c4")) {
                        combatValue *= 2.0f;
                    }

                    count += combatValue;
                }
            }
        }
        return Math.round(count * 10) / 10.0f;
    }

    public static int checkHPOfUnits(Player player, Tile tile, String type) {
        int count = 0;
        for (UnitHolder uh : tile.getUnitHolders().values()) {
            for (UnitKey unit : uh.getUnitKeys()) {
                if (!player.unitBelongsToPlayer(unit)) continue;
                UnitModel removedUnit = player.getUnitFromUnitKey(unit);
                if (removedUnit == null) continue;

                if (removedUnit.getIsShip() || removedUnit.getIsGroundForce()) {
                    if (("ground".equalsIgnoreCase(type) && removedUnit.getIsShip())
                            || ("space".equalsIgnoreCase(type) && removedUnit.getIsGroundForce())) {
                        continue;
                    }
                    int sustain = 0;
                    if (removedUnit.getSustainDamage()) {
                        sustain = 1;
                        if (doesSustainCancelTwoHits(player, removedUnit)) {
                            sustain = 2;
                        }
                    }

                    int totalUnits = uh.getUnitCount(unit);
                    int undamagedUnits = totalUnits - uh.getDamagedUnitCount(unit);
                    count += totalUnits;
                    count += undamagedUnits * sustain;
                }
            }
        }
        return count;
    }

    public static boolean doesSustainCancelTwoHits(Player player, UnitModel unitModel) {
        return player != null
                && (player.hasTech("nes")
                        || (player.ownsUnit("kryxos_flagship3")
                                && unitModel != null
                                && unitModel.getUnitType() == UnitType.Flagship));
    }

    public static int howManyDifferentDebtPlayerHas(Player player) {
        int count = 0;
        for (String color : player.getDebtTokens(Constants.VADEN_DEBT_POOL).keySet()) {
            if (player.getDebtTokens(Constants.VADEN_DEBT_POOL).get(color) > 0) {
                count++;
            }
        }
        return count;
    }

    public static int getNumberOfPlanetsWithStructuresNotInHS(Player player, Game game) {
        int count = 0;
        for (String planet : player.getPlanetsAllianceMode()) {
            if (planet.toLowerCase().contains("custodia") || planet.contains("ghoti")) {
                continue;
            }
            Tile tile = game.getTileFromPlanet(planet);
            if (tile != null && tile.isHomeSystem(game)) {
                continue;
            }
            Planet p = getUnitHolderFromPlanetName(planet, game);
            if (p != null
                    && (p.getUnitCount(UnitType.Spacedock, player.getColor()) > 0
                            || p.getUnitCount(UnitType.Pds, player.getColor()) > 0
                            || p.getUnitCount(UnitType.Monument, player.getColor()) > 0
                            || (p.getUnitCount(UnitType.Mech, player.getColor()) > 0 && player.hasAbility("byssus")))) {
                count++;
            }
            if (p != null) {
                for (String token : p.getTokenList()) {
                    if (player.getPlanets().contains(p.getName()) && token.contains("superweapon")) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    public static int getNumberOfStructuresOnNonHomePlanets(Player player, Game game) {
        int count = 0;
        for (String planet : player.getPlanetsAllianceMode()) {
            if (planet.toLowerCase().contains("custodia") || planet.contains("ghoti")) {
                continue;
            }
            Tile tile = game.getTileFromPlanet(planet);
            if (tile != null && tile.isHomeSystem(game)) {
                continue;
            }
            Planet p = getUnitHolderFromPlanetName(planet, game);
            if (p != null) {
                count += p.getUnitCount(UnitType.Spacedock, player.getColor());
                count += p.getUnitCount(UnitType.Pds, player.getColor());
                count += p.getUnitCount(UnitType.Monument, player.getColor());
                if (player.hasAbility("byssus")) {
                    count += p.getUnitCount(UnitType.Mech, player.getColor());
                }
                for (String token : p.getTokenList()) {
                    if (player.getPlanets().contains(p.getName()) && token.contains("superweapon")) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    public static List<String> getPlanetsWithStructures(Player player, Game game) {
        List<String> planets = new ArrayList<>();
        for (String planet : player.getPlanetsAllianceMode()) {
            if (planet.toLowerCase().contains("custodia") || planet.contains("ghoti")) {
                continue;
            }
            Planet p = getUnitHolderFromPlanetName(planet, game);
            if (p != null
                    && (p.getUnitCount(UnitType.Spacedock, player.getColor()) > 0
                            || p.getUnitCount(UnitType.Pds, player.getColor()) > 0
                            || p.getUnitCount(UnitType.Monument, player.getColor()) > 0
                            || (p.getUnitCount(UnitType.Mech, player.getColor()) > 0 && player.hasAbility("byssus")))) {
                planets.add(planet);
                continue;
            }
            if (p != null) {
                for (String token : p.getTokenList()) {
                    if (player.getPlanets().contains(p.getName()) && token.contains("superweapon")) {
                        planets.add(planet);
                    }
                }
            }
        }
        return planets;
    }

    public static List<String> getPlanetsWithUnits(Player player, Game game) {
        List<String> planets = new ArrayList<>();
        for (String planet : player.getPlanetsAllianceMode()) {
            if (planet.toLowerCase().contains("custodia") || planet.contains("ghoti")) {
                continue;
            }
            Planet p = getUnitHolderFromPlanetName(planet, game);
            if (p != null
                    && (p.getUnitCount(UnitType.Spacedock, player.getColor()) > 0
                            || p.getUnitCount(UnitType.Pds, player.getColor()) > 0
                            || p.getUnitCount(UnitType.Infantry, player.getColor()) > 0
                            || (p.getUnitCount(UnitType.Mech, player.getColor()) > 0))) {
                planets.add(planet);
            }
        }
        return planets;
    }

    public static int getNumberOfUnitsNotInOrAdjacentToHS(Player player, Game game, UnitType unitType) {
        int count = 0;
        Tile hs = player.getHomeSystemTile();
        if (hs == null) return 0;
        var adjacentToHS = Adjacency.of(game, player).into(hs.getPosition());
        for (Tile tile : game.getTileMap().values()) {
            if (tile == hs || adjacentToHS.contains(tile.getPosition())) continue;
            for (UnitHolder uh : tile.getUnitHolders().values()) {
                count += uh.getUnitCount(unitType, player.getColor());
            }
        }
        return count;
    }

    public static int getNumberOfSystemsWithShipsNotAdjacentToHS(Player player, Game game) {
        int count = 0;
        Tile hs = player.getHomeSystemTile();
        if (hs == null) {
            BotLogger.warning(
                    new LogOrigin(player), "not finding a HS for " + player.getFaction() + " in " + game.getName());
            return 0;
        }
        Set<String> adjacentToHS = Adjacency.of(game, player).into(hs.getPosition());
        for (Tile tile : game.getTileMap().values()) {
            if (tile == hs) {
                continue;
            }
            if (FoWHelper.playerHasShipsInSystem(player, tile) && !adjacentToHS.contains(tile.getPosition())) {
                count++;
            }
        }
        return count;
    }

    public static int getAmountOfSpecificUnitsOnPlanets(Player player, Game game, String unit) {
        int num = 0;
        for (Tile tile : game.getTileMap().values()) {
            for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
                if (unitHolder instanceof Planet planet) {
                    UnitKey unitID = Mapper.getUnitKey(AliasHandler.resolveUnit(unit), player.getColor());
                    num += planet.getUnitCount(unitID);
                }
            }
        }
        return num;
    }

    public static List<String> getPlanetsWithSpecificUnit(Player player, Tile tile, String unit) {
        List<String> planetsWithUnit = new ArrayList<>();
        if (tile == null) return planetsWithUnit;

        for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
            if (unitHolder instanceof Planet planet) {
                UnitKey key = Mapper.getUnitKey(AliasHandler.resolveUnit(unit), player.getColor());
                if (planet.getUnitKeys().contains(key)) {
                    planetsWithUnit.add(planet.getName());
                }
            }
        }
        return planetsWithUnit;
    }

    private static void doButtonsForSleepers(Player player, Game game, Tile tile, ButtonInteractionEvent event) {
        String factionChecker = player.factionButtonChecker();
        if (!player.hasAbility("awaken") || game.isTwilightsFallMode()) {
            return;
        }
        for (String planet : tile.getPlanetsWithSleeperTokens()) {
            List<Button> planetsWithSleepers = new ArrayList<>();
            planetsWithSleepers.add(Buttons.green(
                    factionChecker + "replaceSleeperWith_pds_" + planet,
                    Msg.of("common.gameplay.pds.button").with("planet", Helper.getPlanetRepresentation(planet, game)),
                    Lang.of(game)));
            if (getNumberOfUnitsOnTheBoard(game, player, "mech") < 4
                    && player.hasUnit("titans_mech")
                    && !tile.isScar()
                    && !isLawInPlay(game, "articles_war")) {
                planetsWithSleepers.add(Buttons.green(
                        factionChecker + "replaceSleeperWith_mech_" + planet,
                        Msg.of("common.gameplay.mech.button")
                                .with("planet", Helper.getPlanetRepresentation(planet, game)),
                        Lang.of(game)));
            }
            planetsWithSleepers.add(Buttons.deleteButtons(Lang.of(game)));
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getMessageChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.gameplay.replace")
                                            .with("planet", Helper.getPlanetRepresentation(planet, game)),
                                    Lang.of(game),
                                    game),
                    planetsWithSleepers);
        }
    }

    private static List<Button> getButtonsForTurningPDSIntoFS(Player player, Game game, Tile tile) {
        String factionChecker = player.factionButtonChecker();
        List<Button> planetsWithPDS = new ArrayList<>();
        if (!(player.hasUnit("titans_flagship")
                || player.hasUnit("sigma_ul_flagship_1")
                || player.hasUnit("sigma_ul_flagship_2"))) {
            return planetsWithPDS;
        }
        if (getNumberOfUnitsOnTheBoard(game, player, "fs") < 1) {
            for (String planet : getPlanetsWithSpecificUnit(player, tile, "pds")) {
                planetsWithPDS.add(Buttons.green(
                        factionChecker + "replacePDSWithFS_" + planet,
                        Msg.of("tactical.ouranos.replacePds.button").with("planet", Arg.raw(planet)),
                        Lang.forCorrectChannel(player)));
            }
        }
        planetsWithPDS.add(Buttons.DELETE_BUTTONS);
        return planetsWithPDS;
    }

    public static List<Button> getButtonsForRemovingASleeper(Player player, Game game) {
        String factionChecker = player.factionButtonChecker();
        List<Button> planetsWithSleepers = new ArrayList<>();
        for (String planet : game.getAllPlanetsWithSleeperTokens()) {
            planetsWithSleepers.add(Buttons.green(
                    factionChecker + "removeSleeperFromPlanet_" + planet,
                    Msg.of("tactical.sleeper.remove.button").with("planet", planetArg(planet, game)),
                    Lang.forCorrectChannel(player)));
        }
        planetsWithSleepers.add(Buttons.DELETE_BUTTONS);
        return planetsWithSleepers;
    }

    public static void resolveTitanShenanigansOnActivation(
            Player player, Game game, Tile tile, ButtonInteractionEvent event) {
        if (game.isTwilightsFallMode()) {
            return;
        }
        List<Button> buttons = getButtonsForTurningPDSIntoFS(player, game, tile);
        if (buttons.size() > 1) {
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("common.gameplay.ouranos"), Lang.of(game), game),
                    buttons);
        }
        doButtonsForSleepers(player, game, tile, event);
    }

    public static List<Player> getOtherPlayersWithShipsInTheSystem(Player player, Game game, Tile tile) {
        List<Player> playersWithShips = new ArrayList<>();
        for (Player p2 : game.getRealPlayersNDummies()) {
            if (p2 == player) continue;
            if (FoWHelper.playerHasShipsInSystem(p2, tile)) {
                playersWithShips.add(p2);
            }
        }
        return playersWithShips;
    }

    public static List<Player> getPlayersWithShipsInTheSystem(Game game, Tile tile) {
        List<Player> playersWithShips = new ArrayList<>();
        for (Player player : game.getRealPlayersNDummies()) {
            if (FoWHelper.playerHasShipsInSystem(player, tile)) {
                playersWithShips.add(player);
            }
        }
        return playersWithShips;
    }

    public static List<Player> getOtherPlayersWithUnitsInTheSystem(Player player, Game game, Tile tile) {
        List<Player> playersWithShips = new ArrayList<>();
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player) continue;
            if (FoWHelper.playerHasUnitsInSystem(p2, tile)) {
                playersWithShips.add(p2);
            }
        }
        return playersWithShips;
    }

    public static List<Player> getPlayersWithUnitsInTheSystem(Game game, Tile tile) {
        List<Player> playersWithShips = new ArrayList<>();
        for (Player player : game.getRealPlayersNDummies()) {
            if (FoWHelper.playerHasUnitsInSystem(player, tile)) {
                playersWithShips.add(player);
            }
        }
        return playersWithShips;
    }

    public static List<Player> getPlayersWithUnitsOnAPlanet(Game game, UnitHolder unitHolder) {
        List<Player> playersWithUnits = new ArrayList<>();
        for (Player p2 : game.getPlayers().values()) {
            if (FoWHelper.playerHasUnitsOnPlanet(p2, unitHolder)) {
                playersWithUnits.add(p2);
            }
        }
        return playersWithUnits;
    }

    public static List<Player> getPlayersWithUnitsOnAPlanet(Game game, Tile tile, String planet) {
        return getPlayersWithUnitsOnAPlanet(game, tile.getUnitHolderFromPlanet(planet));
    }

    public static List<Tile> getTilesWithYourCC(Player player, Game game, GenericInteractionCreateEvent event) {
        List<Tile> tilesWithCC = new ArrayList<>();
        for (Map.Entry<String, Tile> tileEntry : new HashMap<>(game.getTileMap()).entrySet()) {
            if (CommandCounterHelper.hasCC(event, player.getColor(), tileEntry.getValue())) {
                Tile tile = tileEntry.getValue();
                tilesWithCC.add(tile);
            }
        }
        return tilesWithCC;
    }

    public static void resolveRemovingYourCC(
            Player player, Game game, GenericInteractionCreateEvent event, String buttonID) {
        Player removingPlayer = player;
        buttonID = buttonID.replace("removeCCFromBoard_", "");
        String whatIsItFor = buttonID.split("_")[0];
        String pos = buttonID.split("_")[1];
        Tile tile = game.getTileByPosition(pos);
        String tileRep = tile.getRepresentationForButtons(game, player);
        String ident = game.isFowMode() ? player.getFactionEmojiOrColor() : player.getRepresentationNoPing();
        String msg = Texts.getBean()
                .render(
                        Msg.of("tactical.token.removed").with("player", ident).with("system", tileRep),
                        Lang.of(game),
                        game);
        if (whatIsItFor.contains("mahactAgent")) {
            String faction = whatIsItFor.replace("mahactAgent", "");
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
            Player mahact = player;
            player = game.getPlayerFromColorOrFaction(faction);
            if (game.isFowMode()) {
                msg = Texts.getBean()
                        .render(
                                Msg.of("tactical.token.hidden")
                                        .with("player", player.getRepresentationUnfogged())
                                        .with("system", tileRep),
                                Lang.of(game),
                                game);
            } else {
                msg = Texts.getBean()
                        .render(
                                Msg.of("tactical.token.agent")
                                        .with("player", player.getRepresentationUnfogged())
                                        .with("actor", ident)
                                        .with("system", tileRep)
                                        .with("copy", mahact.hasUnexhaustedLeader("yssarilagent") ? "yes" : "no"),
                                Lang.of(game),
                                game);
            }
        }

        if (whatIsItFor.contains("unexpectedOtherPerson")) {
            String faction = buttonID.split("_")[2];
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
            player = game.getPlayerFromColorOrFaction(faction);
            if (game.isFowMode()) {
                msg = Texts.getBean()
                        .render(
                                Msg.of("tactical.token.hidden")
                                        .with("player", player.getRepresentationUnfogged())
                                        .with("system", tileRep),
                                Lang.of(game),
                                game);
            } else {
                msg = Texts.getBean()
                        .render(
                                Msg.of("tactical.token.flux")
                                        .with("player", player.getRepresentationUnfogged())
                                        .with("actor", ident)
                                        .with("system", tileRep),
                                Lang.of(game),
                                game);
            }
        }
        msg += ".";

        RemoveCommandCounterService.fromTile(player.getColor(), tile, game, removingPlayer);

        String factionChecker = player.factionButtonChecker();
        if ("mahactCommander".equalsIgnoreCase(whatIsItFor)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("tactical.token.mahact")
                                            .with("player", ident)
                                            .with("count", player.getTacticalCC() - 1)
                                            .with("system", tile.getRepresentationForButtons(game, player)),
                                    Lang.of(game),
                                    game));
            player.setTacticalCC(player.getTacticalCC() - 1);
            List<Button> conclusionButtons = new ArrayList<>();
            conclusionButtons.add(getEndTurnButton(game, player));
            TurnMessages.sendEndTurnPrompt(
                    event.getMessageChannel(), player, TurnMessages.endTurnPromptEndTurn(), conclusionButtons);
        } else if (!game.isFowMode() || FoWHelper.playerIsInSystem(game, tile, player, false)) {
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        }

        if ("warfare".equalsIgnoreCase(whatIsItFor)) {
            SupportedLanguage lang = Lang.of(event, game);
            List<Button> redistributeButton = new ArrayList<>();
            Button redistribute = Buttons.green(
                    player.factionButtonChecker() + "redistributeCCButtons_deleteThisMessage",
                    Msg.of("tactical.token.warfare.button"),
                    Lang.of(game));
            redistributeButton.add(redistribute);
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getMessageChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("tactical.token.warfare").with("player", player.getRepresentation()),
                                    Lang.of(game),
                                    game),
                    redistributeButton);
        }
        resolveAfterCommandTokenRemoved(game, player, tile);
    }

    public static void resolveAfterCommandTokenRemoved(Game game, Player player, Tile tile) {
        for (Player toldar : game.getRealPlayers()) {
            if (doesPlayerHaveFSHere("toldar_flagship", toldar, tile)) {
                if (player == toldar) {
                    continue;
                }
                String msg2 = Texts.getBean()
                        .render(
                                Msg.of("tactical.token.errant")
                                        .with("player", player.getRepresentation())
                                        .with("system", tile.getRepresentationForButtons()),
                                Lang.of(game),
                                game);
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.gray(
                        "placeCCBack_" + tile.getPosition(), Msg.of("tactical.token.decline.button"), Lang.of(game)));
                buttons.add(Buttons.red("lose1CC", Msg.of("tactical.token.spend.button"), Lang.of(game)));
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg2, buttons);
            }
        }
        for (Player verydith : game.getRealPlayers()) {
            if (game.playerHasLeaderUnlockedOrAlliance(verydith, "verydithcommander")) {
                VerydithLeadersHandler.checkVerydithCommander(game);
            }
        }
    }

    public static void resolveMahactMechAbilityUse(
            Player mahact, Player target, Game game, Tile tile, ButtonInteractionEvent event) {
        String mechName = mahact.hasUnit("mahact_mech_y") ? "Starlancer Y" : "Starlancer";
        MahactTokenService.removeMahactToken(mahact, target.getColor());
        if (!game.isNaaluAgent() && !game.isWarfareAction()) {
            CommandCounterHelper.addCC(
                    event, target, tile, true, game.getStoredValue("absolLux").isEmpty());
        }

        sendToCorrectChannel(
                mahact,
                Msg.of("turn.tokens.mahactMechRemoved")
                        .with("player", Arg.player(mahact, Arg.PlayerForm.UNFOGGED))
                        .with("color", Arg.raw(target.getColor()))
                        .with("location", Arg.raw(mahact.hasAbility("primacy") ? "primacy" : "fleetPool")));
        checkFleetInEveryTile(mahact, game);
        List<Button> conclusionButtons = new ArrayList<>();
        conclusionButtons.add(getEndTurnButton(game, target));
        List<Button> buttons = getGainCCButtons(target);
        String trueIdentity = target.getRepresentationUnfogged();
        String message2 = Texts.getBean()
                .render(
                        Msg.of("tactical.token.gain")
                                .with("player", trueIdentity)
                                .with("tokens", target.getCCRepresentation()),
                        Lang.of(game),
                        game);
        game.setStoredValue("originalCCsFor" + target.getFaction(), target.getCCRepresentation());
        sendToCorrectChannel(
                target,
                Msg.of("scs.commandTokens.current")
                        .with("player", Arg.player(target, Arg.PlayerForm.UNFOGGED))
                        .with("tokens", Arg.raw(target.getCCRepresentation())),
                buttons);
        sendToCorrectChannel(
                target,
                Msg.of("turn.tokens.hitByMahactMech")
                        .with("player", Arg.raw(target.getRepresentation(true, true)))
                        .with("struck", Arg.raw(RandomHelper.isOneInX(1000) ? "yes" : "no"))
                        .with("unit", Arg.raw(mechName)),
                conclusionButtons);
        deleteMessage(event);
    }

    public static void resolveNullificationFieldUse(
            Player mahact, Player target, Game game, Tile tile, ButtonInteractionEvent event) {
        mahact.setStrategicCC(mahact.getStrategicCC() - 1);
        mahact.exhaustTech("nf");
        mahact.exhaustTech("tf-nf");
        ButtonHelperCommanders.resolveMuaatCommanderCheck(
                mahact, game, event, FactionEmojis.Xxcha + " " + TechEmojis.CyberneticTech + "Nullification Field");
        if (!game.isNaaluAgent() && !game.isWarfareAction()) {
            CommandCounterHelper.addCC(
                    event, target, tile, true, game.getStoredValue("absolLux").isEmpty());
        }
        sendToCorrectChannel(
                mahact,
                Msg.of("turn.tokens.spentStrategyToken").with("player", Arg.player(mahact, Arg.PlayerForm.UNFOGGED)));
        List<Button> conclusionButtons = new ArrayList<>();
        conclusionButtons.add(getEndTurnButton(game, target));

        sendToCorrectChannel(target, turnEndedBy(target, "nullificationField"), conclusionButtons);
        deleteMessage(event);
    }

    public static void offerMMBoon(Player p1, Game game) {
        MessageHelper.sendMessageToChannel(
                p1.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.browse.earned").with("player", p1.getFactionEmoji()),
                                Lang.of(game),
                                game));
        List<Button> buttons = new ArrayList<>();
        buttons.add(
                Buttons.gray("redeemMMBoon_5tg", Msg.of("common.browse.goods.button"), Lang.of(game), MiscEmojis.tg));
        buttons.add(Buttons.gray("redeemMMBoon_secondary", Msg.of("common.browse.follow.button"), Lang.of(game)));
        buttons.add(Buttons.gray("redeemMMBoon_commander", Msg.of("common.browse.leaders.button"), Lang.of(game)));
        buttons.add(Buttons.gray(
                "redeemMMBoon_relic", Msg.of("common.actionMenu.get.button"), Lang.of(game), ExploreEmojis.Relic));
        buttons.add(Buttons.gray("redeemMMBoon_ac", Msg.of("common.browse.draw.button"), Lang.of(game)));
        buttons.add(Buttons.gray("redeemMMBoon_ingress", "Ingress"));
        buttons.add(Buttons.gray("redeemMMBoon_uu", Msg.of("common.browse.upgrade.button"), Lang.of(game)));
        MessageHelper.sendMessageToChannel(
                p1.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.actionMenu.reward").with("player", p1.getRepresentation()),
                                Lang.of(game),
                                game),
                buttons);
    }

    @ButtonHandler("draw7AC")
    public static void draw7AC(Player p1, Game game, ButtonInteractionEvent event, String buttonID) {
        ActionCardHelper.drawActionCards(p1, 7 - p1.getActionCards().size());
        deleteMessage(event);
        MessageHelper.sendMessageToChannel(p1.getCorrectChannel(), p1.getRepresentationNoPing() + " drew up to 7 AC.");
    }

    @ButtonHandler("claimMMBoon")
    public static void claimMMBoon(Player p1, Game game, ButtonInteractionEvent event, String buttonID) {
        offerMMBoon(p1, game);
        deleteTheOneButton(event);
    }

    @ButtonHandler("finishMMElimination_")
    public static void finishMMElimination(Player p1, Game game, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        List<String> planets = new ArrayList<>(p2.getPlanets());
        game.setupNeutralPlayer();
        for (String planet : planets) {
            Player player = game.getPlayerFromColorOrFaction("neutral");
            Tile tile = game.getTileFromPlanet(planet);
            UnitHolder planetU = game.getUnitHolderFromPlanet(planet);
            if (planetU != null) {
                String list = planetU.getPlayersUnitListOnHolder(p2);
                if (list != null && !list.isEmpty()) {
                    list = list.replace(",", " " + planet + ",");
                    list += " " + planet;
                    RemoveUnitService.removeUnits(event, tile, game, p2.getColor(), list);
                    AddUnitService.addUnits(event, tile, game, player.getColor(), list);
                } else {
                    AddPlanetService.addPlanet(player, planet, game);
                }
            } else {
                AddPlanetService.addPlanet(player, planet, game);
            }
        }
        StringBuilder stringBuilder = new StringBuilder();
        if (!p2.isDummy()) {
            removeUser(event, game, p2, stringBuilder);
        }
        deleteMessage(event);
    }

    @ButtonHandler("buyoutPlanet_")
    public static void buyoutPlanet(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String planet = buttonID.split("_")[1];
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[2]);
        Tile tile = game.getTileFromPlanet(planet);
        UnitHolder planetU = game.getUnitHolderFromPlanet(planet);

        if (planetU != null) {
            String list = planetU.getPlayersUnitListOnHolder(p2);
            if (list != null && !list.isEmpty()) {
                list = list.replace(",", " " + planet + ",");
                list += " " + planet;
                RemoveUnitService.removeUnits(event, tile, game, p2.getColor(), list);
                AddUnitService.addUnits(event, tile, game, player.getColor(), list);
            } else {
                AddPlanetService.addPlanet(player, planet, game);
            }
        } else {
            AddPlanetService.addPlanet(player, planet, game);
        }
        List<Button> buttons = getExhaustButtonsWithTG(game, player, "both");
        Button DoneExhausting = Buttons.DONE_EXHAUSTING_PLANETS_SPIT_IT_OUT;
        buttons.add(DoneExhausting);
        sendToCorrectChannel(player, Msg.of("turn.payment.payForPlanet").with("player", nameArg(player)), buttons);
        deleteTheOneButton(event);
    }

    @ButtonHandler("redeemMMBoon_")
    public static void redeemMMBoon(Player p1, Game game, ButtonInteractionEvent event, String buttonID) {
        String reward = buttonID.split("_")[1];
        switch (reward) {
            case "relic" -> RelicHelper.drawRelicAndNotify(p1, event, game);
            case "ingress" -> TeHelperTechs.initializePlanesplitterStep1(game, p1);
            case "commander" -> {
                BreakthroughHelper.resolveYinBreakthroughAbility(game, p1);
                String leaderID = UnusedCommanderHelper.getUnusedAgent(game);
                p1.addLeader(leaderID);
                UnlockLeaderService.unlockLeader(
                        leaderID,
                        game,
                        p1,
                        p1.getRepresentation() + " has acquired a new agent, "
                                + Mapper.getLeader(leaderID).getName() + "!");
            }
            case "ac" -> {
                List<Button> acButtons = new ArrayList<>();
                acButtons.add(
                        Buttons.blue("getDiscardButtonsACs", Msg.of("common.gameplay.discard.button"), Lang.of(game)));
                acButtons.add(Buttons.green("draw7AC", Msg.of("common.gameplay.refill.button"), Lang.of(game)));
                MessageHelper.sendMessageToChannelWithButtons(
                        p1.getCorrectChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("common.gameplay.refill").with("player", p1.getRepresentationUnfogged()),
                                        Lang.of(game),
                                        game),
                        acButtons);
            }
            case "uu" ->
                MessageHelper.sendMessageToChannelWithButton(
                        p1.getCorrectChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("common.gameplay.upgrade")
                                                .with("player", p1.getRepresentationUnfogged()),
                                        Lang.of(game),
                                        game),
                        Buttons.green(
                                "acquireAFreeTech", Msg.of("scs.technology.getTechnology.button"), Lang.of(game)));
            case "secondary" ->
                MessageHelper.sendMessageToChannelWithButtons(
                        p1.getCorrectChannel(),
                        p1.getRepresentationUnfogged()
                                + " use buttons to resolve an SC secondary"
                                + "-# Reminder that you may only do one of these.",
                        ButtonHelperAbilities.getGraceButtons(game, p1, 9));
            default -> {
                p1.gainTG(5, true);
                MessageHelper.sendMessageToChannel(
                        p1.getCorrectChannel(), p1.getRepresentationNoPing() + " gained 5 tg.");
            }
        }
        deleteMessage(event);
    }

    @ButtonHandler("ministerOfPeace")
    public static void resolveMinisterOfPeace(Player minister, Game game, ButtonInteractionEvent event) {
        Player target = game.getActivePlayer();

        if (target == null || target == minister) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean().render(Msg.of("common.gameplay.noTarget"), Lang.of(game), game));
            return;
        }
        Tile tile = game.getTileByPosition(game.getActiveSystem());
        if (tile == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean().render(Msg.of("common.gameplay.noSystem"), Lang.of(game), game));
            return;
        }
        boolean success = game.removeLaw(game.getLaws().get("minister_peace"));
        if (success) {
            String msg = Texts.getBean().render(Msg.of("common.gameplay.discarded"), Lang.of(game), game);
            MessageHelper.sendMessageToChannel(event.getChannel(), msg);
            if (game.isFowMode()) {
                MessageHelper.sendMessageToChannel(
                        game.getMainGameChannel(),
                        Msg.of("agenda.ministerOfPeace.discardedPing").with("ping", Arg.raw(game.getPing())),
                        game);
            }
        } else {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(), Texts.getBean().render(Msg.of("common.gameplay.noLaw"), Lang.of(game), game));
            return;
        }

        if (!game.isNaaluAgent() && !game.isWarfareAction()) {
            CommandCounterHelper.addCC(
                    event, target, tile, true, game.getStoredValue("absolLux").isEmpty());
        }
        sendToCorrectChannel(
                minister,
                Msg.of("agenda.ministerOfPeace.used").with("player", Arg.player(minister, Arg.PlayerForm.UNFOGGED)));
        List<Button> conclusionButtons = new ArrayList<>();
        conclusionButtons.add(getEndTurnButton(game, target));

        sendToCorrectChannel(target, turnEndedBy(target, "ministerOfPeace"), conclusionButtons);
        deleteButtonAndDeleteMessageIfEmpty(event);
    }

    private static Msg turnEndedBy(Player target, String source) {
        return Msg.of("turn.tokens.hitByTurnEnder")
                .with("player", Arg.player(target, Arg.PlayerForm.UNFOGGED))
                .with("struck", Arg.raw(RandomHelper.isOneInX(1000) ? "yes" : "no"))
                .with("source", Arg.raw(source));
    }

    private static void appendFactionIcon(Game game, StringBuilder sb, String key, Boolean privateGame) {
        // parse IDs like "control_blk.png" and "command_red.png"
        String colorTokenRegex = "[a-z]+_" + RegexHelper.colorRegex(game) + "\\.png";
        Matcher tokenMatch = Pattern.compile(colorTokenRegex).matcher(key);
        if (tokenMatch.matches()) {
            String colorID = tokenMatch.group("color");
            String color = Mapper.getColorName(colorID);
            Player player = game.getPlayerFromColorOrFaction(color);
            if ((privateGame != null && privateGame) || player == null) {
                sb.append(" (").append(color).append(") ");
            } else {
                sb.append(player.getFactionEmoji())
                        .append(' ')
                        .append(" (")
                        .append(color)
                        .append(") ");
            }
        }
    }

    public static String getTileSummaryMessage(
            Game game, boolean justUnits, Tile tile, GenericInteractionCreateEvent event) {
        return getTileSummaryMessage(game, justUnits, tile, event, null);
    }

    public static String getCombatTileSummaryMessage(
            Game game,
            Tile tile,
            GenericInteractionCreateEvent event,
            String combatType,
            @Nullable String combatHolderName,
            List<Player> combatPlayers) {
        return getTileSummaryMessage(
                game, true, tile, event, new CombatSummaryContext(combatType, combatHolderName, combatPlayers));
    }

    private static String getTileSummaryMessage(
            Game game,
            boolean justUnits,
            Tile tile,
            GenericInteractionCreateEvent event,
            @Nullable CombatSummaryContext combatSummaryContext) {
        String tileName = ImageResources.tilePath(tile);
        tileName = tileName.substring(tileName.indexOf('_') + 1);
        tileName = tileName.substring(0, tileName.indexOf(".png"));
        tileName = " - " + tileName + "[" + tile.getTileID() + "]";
        if (justUnits) {
            tileName = tile.getRepresentationForButtons();
        } else {
            tileName = tile.getPosition() + tileName;
        }
        StringBuilder sb = new StringBuilder();
        SupportedLanguage lang = Lang.of(game);
        sb.append(render(Msg.of("tactical.tileSummary.title").with("tile", Arg.raw(tileName)), lang, game))
                .append('\n');
        Map<String, String> planetRepresentations = Mapper.getPlanetRepresentations();
        Boolean privateGame = FoWHelper.isPrivateGame(game, event);
        for (Map.Entry<String, UnitHolder> entry : tile.getUnitHolders().entrySet()) {
            String name = entry.getKey();
            String representation = planetRepresentations.get(name);
            if (representation == null) {
                representation = name;
            }
            UnitHolder unitHolder = entry.getValue();

            if (unitHolder instanceof Planet planet) {
                sb.append(Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence(representation, game));
                if (!justUnits) {
                    appendSentence(
                            sb,
                            Msg.of("tactical.tileSummary.resources")
                                    .with("resources", planet.getResources())
                                    .with("influence", planet.getInfluence()),
                            lang,
                            game);
                }
            } else {
                sb.append(
                        Constants.SPACE.equals(name)
                                ? render(Msg.of("tactical.tileSummary.space"), lang, game)
                                : StringUtils.capitalize(representation));
            }
            sb.append('\n');
            if (!justUnits) {
                boolean hasCC = false;
                for (String cc : unitHolder.getCcList()) {
                    if (!hasCC) {
                        sb.append(render(Msg.of("tactical.tileSummary.commandTokens"), lang, game))
                                .append(' ');
                        hasCC = true;
                    }
                    appendFactionIcon(game, sb, cc, privateGame);
                }
                if (hasCC) {
                    sb.append('\n');
                }
                boolean hasToken = false;
                Map<String, String> tokensToName = Mapper.getTokensToName();
                for (String token : unitHolder.getTokenList()) {
                    if (!hasToken) {
                        sb.append(render(Msg.of("tactical.tileSummary.tokens"), lang, game))
                                .append(' ');
                        hasToken = true;
                    }
                    for (Map.Entry<String, String> entry_ : tokensToName.entrySet()) {
                        String key = entry_.getKey();
                        String value = entry_.getValue();
                        if (token.contains(key)) {
                            sb.append(value).append(' ');
                        }
                    }
                }
                if (hasToken) {
                    sb.append('\n');
                }
                boolean hasControl = false;
                for (String control : unitHolder.getControlList()) {
                    if (!hasControl) {
                        sb.append(render(Msg.of("tactical.tileSummary.controlCounters"), lang, game))
                                .append(' ');
                        hasControl = true;
                    }
                    appendFactionIcon(game, sb, control, privateGame);
                }
                if (hasControl) {
                    sb.append('\n');
                }
            }

            Map<UnitKey, Integer> units = unitHolder.getUnits();
            for (String playerColor : unitHolder.getUnitColorsOnHolder()) {
                for (Map.Entry<UnitKey, Integer> unitEntry : units.entrySet()) {
                    UnitKey unitKey = unitEntry.getKey();
                    String color = AliasHandler.resolveColor(unitKey.colorID());
                    if (color == null || !unitKey.colorID().equalsIgnoreCase(playerColor)) continue;
                    Player player = game.getPlayerFromColorOrFaction(color);
                    if (player == null) continue;
                    UnitModel unitModel = player.getUnitFromUnitKey(unitKey);
                    sb.append(player.getFactionEmojiOrColor()).append(ColorEmojis.getColorEmojiWithName(color));
                    sb.append(" `").append(unitEntry.getValue()).append("x` ");
                    if (unitModel != null) {
                        sb.append(unitModel.getUnitEmoji()).append(' ');
                        sb.append(privateGame ? unitModel.getBaseType() : unitModel.getName());
                        for (UnitState state : List.of(UnitState.dmg_glv, UnitState.dmg, UnitState.glv)) {
                            int count = unitHolder.getUnitCountForState(unitModel.getUnitType(), player, state);
                            if (count > 0) {
                                appendSentence(
                                        sb,
                                        Msg.of("tactical.tileSummary.unitState")
                                                .with("count", count)
                                                .with("state", state.name()),
                                        lang,
                                        game);
                            }
                        }
                        // sb.append(getCombatProfileForTileSummary(
                        //                 game, tile, unitHolder, unitModel, player, combatSummaryContext))
                        sb.append('\n');
                    } else {
                        sb.append(unitKey).append('\n');
                    }
                }
            }

            sb.append("----------\n");
        }
        return sb.toString();
    }

    private static String getCombatProfileForTileSummary(
            Game game,
            Tile tile,
            UnitHolder unitHolder,
            UnitModel unitModel,
            Player player,
            @Nullable CombatSummaryContext combatSummaryContext) {
        if (game.isFowMode()
                || combatSummaryContext == null
                || !combatSummaryContext.combatPlayers().contains(player)) {
            return "";
        }
        boolean participates = CombatUnitSelectionHelper.collectCombatRoundUnits(
                        tile, combatSummaryContext.getCombatUnitHolder(tile, unitHolder), player)
                .containsKey(unitModel);
        CombatStatsService.CombatRoundProfile combatRoundProfile = CombatStatsService.getCombatRoundProfile(
                participates, unitModel, player, tile, combatSummaryContext.opponentFor(player));
        if (!combatRoundProfile.participates()) {
            return "";
        }

        if (combatRoundProfile.diceCount() == 1) {
            return " `[Combat " + combatRoundProfile.hitsOn() + "+]`";
        }
        return " `[Combat " + combatRoundProfile.diceCount() + "x" + combatRoundProfile.hitsOn() + "+]`";
    }

    /**
     * Encapsulates the combat metadata needed to annotate a generic tile summary with
     * combat-specific unit information, without threading nullable combat arguments
     * through the public tile-summary API.
     */
    private record CombatSummaryContext(
            String combatType, @Nullable String combatHolderName, List<Player> combatPlayers) {

        private boolean isGroundCombat() {
            return "ground".equalsIgnoreCase(combatType);
        }

        private boolean isSpaceCombat() {
            return "space".equalsIgnoreCase(combatType);
        }

        private @Nullable Player opponentFor(Player player) {
            return combatPlayers.stream().filter(p -> p != player).findFirst().orElse(null);
        }

        private UnitHolder getCombatUnitHolder(Tile tile, UnitHolder currentUnitHolder) {
            if (isGroundCombat()) {
                return currentUnitHolder;
            }
            return tile.getUnitHolders().get(Constants.SPACE);
        }
    }

    public static int checkNetGain(Player player, String ccs) {
        int[] oldCCs = parseCCRepresentation(ccs);
        if (oldCCs == null) {
            BotLogger.warning("Unable to calculate command token net gain from malformed CC string: `" + ccs + "`");
            return 0;
        }

        return (player.getTacticalCC() - oldCCs[0])
                + (player.getFleetCC() - oldCCs[1])
                + (player.getStrategicCC() - oldCCs[2]);
    }

    public static void resetCCs(Player player, String ccs) {
        int[] oldCCs = parseCCRepresentation(ccs);
        if (oldCCs == null) {
            BotLogger.warning("Unable to reset command tokens from malformed CC string: `" + ccs + "`");
            return;
        }
        player.setTacticalCC(oldCCs[0]);
        player.setStrategicCC(oldCCs[2]);
        player.setFleetCC(oldCCs[1]);
    }

    private static int[] parseCCRepresentation(String ccs) {
        // Old button messages can outlive the stored CC snapshot, so malformed input must fail closed.
        if (ccs == null || ccs.isBlank()) {
            return null;
        }

        String[] parts = ccs.trim().split("/");
        if (parts.length != 3) {
            return null;
        }

        try {
            return new int[] {Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2])};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static List<Button> getButtonsToRemoveYourCC(
            Player player, Game game, GenericInteractionCreateEvent event, String whatIsItFor) {
        return getButtonsToRemoveYourCC(player, game, event, whatIsItFor, player);
    }

    public static List<Button> getButtonsToRemoveYourCC(
            Player player, Game game, GenericInteractionCreateEvent event, String whatIsItFor, Player p2) {
        List<Button> buttonsToRemoveCC = new ArrayList<>();
        String factionChecker = player.factionButtonChecker();
        for (Tile tile : getTilesWithYourCC(p2, game, event)) {
            if (whatIsItFor.contains("heartOfDominion")) {
                if (tile.getSpaceUnitHolder().getUnitCount(UnitType.Flagship, p2) == 0) {
                    continue;
                }
            }
            if (whatIsItFor.contains("kjal")) {
                String pos = whatIsItFor.split("_")[1];
                if (!pos.equalsIgnoreCase(tile.getPosition())
                        && !FoWHelper.getAdjacentTiles(game, pos, p2, false).contains(tile.getPosition())) {
                    continue;
                }
            }
            if (whatIsItFor.contains("intervention") && FoWHelper.otherPlayersHaveUnitsInSystem(p2, tile, game)) {
                continue;
            }
            if (FOWPlusService.preventRemovingCCFromTile(game, p2, tile)) {
                continue;
            }
            String id = factionChecker + "removeCCFromBoard_" + whatIsItFor.replace("_", "") + "_" + tile.getPosition()
                    + "_" + p2.getFaction();
            buttonsToRemoveCC.add(Buttons.green(
                    id,
                    Msg.of("tactical.token.removeFrom.button").with("system", systemArg(tile, game, p2)),
                    Lang.forCorrectChannel(player)));
        }
        return buttonsToRemoveCC;
    }

    public static List<Button> getButtonsToSwitchWithAllianceMembers(Player player, Game game, boolean fromButton) {
        List<Button> buttonsToRemoveCC = new ArrayList<>();
        for (Player player2 : game.getRealPlayers()) {
            if (player.getAllianceMembers().contains(player2.getFaction())) {
                buttonsToRemoveCC.add(Buttons.green(
                                "swapToFaction_" + player2.getFaction(),
                                Msg.of("turn.alliance.swapTo.button").with("faction", Arg.raw(player2.getFaction())),
                                Lang.of(player))
                        .withEmoji(Emoji.fromFormatted(player2.getFactionEmoji())));
            }
        }
        if (fromButton) {
            buttonsToRemoveCC.add(Buttons.DELETE_BUTTONS);
        }

        return buttonsToRemoveCC;
    }

    public static List<Button> getButtonsToExploreAllPlanets(Player player, Game game) {
        return getButtonsToExploreAllPlanets(player, game, false);
    }

    public static List<Button> getButtonsToExploreAllPlanets(Player player, Game game, boolean onlyReady) {
        List<Button> buttons = new ArrayList<>();
        for (String plan : player.getPlanetsAllianceMode()) {
            if (onlyReady && player.getExhaustedPlanets().contains(plan)) {
                continue;
            }
            var planet = game.getPlanetsInfo().get(plan);
            if (planet != null && isNotBlank(planet.getOriginalPlanetType())) {
                List<Button> planetButtons = getPlanetExplorationButtons(game, planet, player);
                buttons.addAll(planetButtons);
            }
        }
        return buttons;
    }

    public static List<Button> getButtonsToExploreReadiedPlanets(Player player, Game game) {
        List<Button> buttons = new ArrayList<>();
        for (String plan : player.getPlanetsAllianceMode()) {
            Planet planetReal = game.getPlanetsInfo().get(plan);
            if (planetReal != null
                    && isNotBlank(planetReal.getOriginalPlanetType())
                    && !player.getExhaustedPlanets().contains(planetReal.getName())) {
                List<Button> planetButtons = getPlanetExplorationButtons(game, planetReal, player, true, false);
                buttons.addAll(planetButtons);
            }
        }
        return buttons;
    }

    public static List<Button> getButtonsForAgentSelection(Game game, String agent) {
        return AgendaRiderHelper.getPlayerOutcomeButtons(game, null, AgentButtonIds.format(agent), null);
    }

    @ButtonHandler("deleteMessage_") // deleteMessage_{Optional String to send to the event channel after}
    public static void deleteMessage(GenericInteractionCreateEvent event) {
        if (event instanceof ButtonInteractionEvent bevent) {
            bevent.getHook().deleteOriginal().queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    public static void deleteMessageDelay(GenericInteractionCreateEvent event, int delaySeconds) {
        if (event instanceof ButtonInteractionEvent bevent) {
            if (delaySeconds > 20) delaySeconds = 20;
            bevent.getHook().deleteOriginal().queueAfter(delaySeconds, TimeUnit.SECONDS);
        }
    }

    @ButtonHandler("editMessage_") // editMessage_{Optional String to edit the message to}
    public static void editMessage(GenericInteractionCreateEvent event) {}

    public static void deleteAllButtons(ButtonInteractionEvent event) {
        if (event == null) return;
        event.getMessage()
                .editMessageComponents(Collections.emptyList())
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public static void deleteButtonAndDeleteMessageIfEmpty(GenericInteractionCreateEvent event) {
        if (event instanceof ButtonInteractionEvent bevent) {
            deleteButtonAndDeleteMessageIfEmpty(bevent, true);
        }
    }

    public static void deleteButtonsWithPartialID(GenericInteractionCreateEvent event, String partialID) {
        if (!(event instanceof ButtonInteractionEvent bevent)) return;

        boolean containsRealButton = false;
        List<Button> buttons = new ArrayList<>();
        for (ActionRow row : bevent.getMessage().getComponentTree().findAll(ActionRow.class)) {
            for (ActionRowChildComponent item : row.getComponents()) {
                if (!(item instanceof Button b)) continue;
                if (b.getCustomId() == null) continue;
                buttons.add(b);
            }
        }
        List<Button> newButtons = new ArrayList<>();
        for (Button button : buttons) {
            if (!button.getCustomId().contains(partialID)) {
                if (!button.getCustomId().contains("deleteButtons")
                        && !button.getCustomId().contains("ultimateUndo")) {
                    containsRealButton = true;
                }
                newButtons.add(button);
            }
        }
        if (containsRealButton) {
            MessageHelper.editMessageButtons(bevent, newButtons);
        } else {
            deleteMessage(bevent);
        }
    }

    public static void deleteButtonAndDeleteMessageIfEmpty(ButtonInteractionEvent event, boolean deleteMessage) {
        int uniqueId = event.getButton().getUniqueId();

        MessageComponentTree updatedTree =
                removeButtonsSafely(event.getMessage().getComponentTree(), b -> b.getUniqueId() == uniqueId);

        deleteButtonAndDeleteMessageIfEmpty(event, updatedTree, deleteMessage);
    }

    private static MessageComponentTree removeButtonsSafely(MessageComponentTree tree, Predicate<Button> shouldRemove) {
        return tree.replace(ComponentReplacer.of(
                ActionRow.class,
                row -> row.getComponents().stream().anyMatch(c -> c instanceof Button b && shouldRemove.test(b)),
                row -> {
                    List<ActionRowChildComponentUnion> kept = row.getComponents().stream()
                            .filter(c -> !(c instanceof Button b && shouldRemove.test(b)))
                            .toList();

                    // If we'd end up with an empty row, remove the row entirely (null = remove)
                    return kept.isEmpty() ? null : ActionRow.of(kept);
                }));
    }

    public static void deleteButtonAndDeleteMessageIfEmpty(
            ButtonInteractionEvent event, String customButtonId, boolean deleteMessage) {
        MessageComponentTree updatedTree =
                removeButtonsSafely(event.getMessage().getComponentTree(), b -> customButtonId.equals(b.getCustomId()));

        deleteButtonAndDeleteMessageIfEmpty(event, updatedTree, deleteMessage);
    }

    private static void deleteButtonAndDeleteMessageIfEmpty(
            ButtonInteractionEvent event, MessageComponentTree updatedTree, boolean deleteMessage) {
        boolean hasRealButton = updatedTree.findAll(Button.class).stream()
                .map(Button::getCustomId)
                .filter(Objects::nonNull)
                .anyMatch(id -> !"deleteButtons".equalsIgnoreCase(DoneButtonKind.toLegacyHandlerId(id))
                        && !id.contains("ultimateUndo")
                        && !id.contains("cabalHeroAll"));

        if (deleteMessage && !hasRealButton) {
            event.getHook().deleteOriginal().queue(Consumers.nop(), BotLogger::catchRestError);
        } else {
            event.getMessage().editMessageComponents(updatedTree).queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    public static void findOrCreateThreadWithMessage(Game game, String requestedThreadName, String message) {
        String threadName = DiscordThreadUtility.fitThreadName(requestedThreadName);
        TextChannel channel = game.getMainGameChannel();
        // Use existing thread, if it exists
        for (ThreadChannel threadChannel_ : channel.getThreadChannels()) {
            if (threadChannel_.getName().equals(threadName)) {
                MessageHelper.sendMessageToChannel(threadChannel_, message);
                return;
            }
        }
        channel.retrieveArchivedPublicThreadChannels().queue(hiddenThreadChannels -> {
            for (ThreadChannel threadChannel_ : hiddenThreadChannels) {
                if (threadChannel_.getName().equals(threadName)) {
                    MessageHelper.sendMessageToChannel(threadChannel_, message);
                    return;
                }
            }
            String msg = "New Thread for " + threadName;

            channel.sendMessage(msg).queue(m -> {
                ThreadChannel.AutoArchiveDuration duration = ThreadChannel.AutoArchiveDuration.TIME_3_DAYS;
                if (threadName.contains("undo-log")) duration = ThreadChannel.AutoArchiveDuration.TIME_1_HOUR;

                ThreadChannelAction threadChannel = channel.createThreadChannel(threadName, m.getId());
                threadChannel = threadChannel.setAutoArchiveDuration(duration);
                threadChannel.queue(tc -> MessageHelper.sendMessageToChannel(tc, message + game.getPing()));
            });
        });
    }

    public static void saveButtons(ButtonInteractionEvent event, Game game, Player player) {
        game.setSavedButtons(new ArrayList<>());
        if (event.getMessage().isEphemeral()) {
            return;
        }
        String exhaustedMessage = event.getMessage().getContentRaw();
        if ("".equalsIgnoreCase(exhaustedMessage)) {
            exhaustedMessage = "Updated";
        }
        if (event.getMessageChannel() instanceof ThreadChannel) {
            game.setStoredValue("savedChannelType", "thread");
        } else {
            game.setStoredValue("savedChannelType", "channel");
        }
        game.setSavedChannelID(event.getMessageChannel().getId());
        game.setSavedMessage(exhaustedMessage);
        List<Button> buttons = new ArrayList<>();
        for (ActionRow row : event.getMessage().getComponentTree().findAll(ActionRow.class)) {
            List<ActionRowChildComponentUnion> buttonRow = row.getComponents();
            for (ActionRowChildComponent component : buttonRow) {
                if (component instanceof Button button) {
                    buttons.add(button);
                }
            }
        }

        for (Button button : buttons) {
            if (button.getCustomId() == null || button.getCustomId().contains("ultimateUndo")) {
                continue;
            }
            String builder = player.getFaction() + ";" + button.getCustomId().replace(";", "fin66") + ";"
                    + button.getLabel() + ";" + button.getStyle();
            if (button.getEmoji() != null
                    && !"".equalsIgnoreCase(button.getEmoji().toString())) {
                builder += ";" + button.getEmoji().getFormatted();
            }
            game.saveButton(builder.replace(",", ""));
        }
    }

    public static List<Button> getSavedButtons(Game game) {
        List<Button> buttons = new ArrayList<>();
        for (String buttonString : game.getSavedButtons()) {
            int x = 0;
            if (game.getPlayerFromColorOrFaction(buttonString.split(";")[x]) != null) {
                x = 1;
            }
            String id = buttonString.split(";")[x].replace("fin66", ";");
            String label = buttonString.split(";")[x + 1];
            if (label.isEmpty()) {
                label = "Edited";
            }
            String style = buttonString.split(";")[x + 2].toLowerCase();
            String emoji = "";
            if (countMatches(buttonString, ";") > x + 2) {
                emoji = buttonString.split(";")[x + 3];
                if (emoji.startsWith("CustomEmoji")) {
                    String name = substringBetween(emoji, ":", "(");
                    String emojiID = substringBetween(emoji, "=", ")");
                    emoji = "<:" + name + ":" + emojiID + ">";
                } else if (emoji.startsWith("UnicodeEmoji")) {
                    String unicode = substringBetween(emoji, "=", ")");
                    emoji = Emoji.fromUnicode(unicode).getFormatted();
                }
            }
            if ("success".equalsIgnoreCase(style)) {
                if (!emoji.isEmpty()) {
                    buttons.add(Buttons.green(id, label, emoji));
                } else {
                    buttons.add(Buttons.green(id, label));
                }
            } else if ("danger".equalsIgnoreCase(style)) {
                if (!emoji.isEmpty()) {
                    buttons.add(Buttons.red(id, label, emoji));
                } else {
                    buttons.add(Buttons.red(id, label));
                }
            } else if ("secondary".equalsIgnoreCase(style)) {
                if (!emoji.isEmpty()) {
                    buttons.add(Buttons.gray(id, label, emoji));
                } else {
                    buttons.add(Buttons.gray(id, label));
                }
            } else {
                if (!emoji.isEmpty()) {
                    buttons.add(Buttons.blue(id, label, emoji));
                } else {
                    buttons.add(Buttons.blue(id, label));
                }
            }
        }
        return buttons;
    }

    public static boolean doesPlayerOwnAPlanetInThisSystem(Tile tile, Player player, Game game) {
        for (String planet : player.getPlanets()) {
            Tile t2 = null;
            try {
                t2 = game.getTileFromPlanet(planet);
            } catch (Error ignored) {

            }
            if (t2 != null && t2.getPosition().equalsIgnoreCase(tile.getPosition())) {
                return true;
            }
        }
        return false;
    }

    public static boolean isTileLegendary(Tile tile) {
        for (UnitHolder planet : tile.getUnitHolders().values()) {
            if (planet instanceof Planet planetHolder) {
                if (planetHolder.isLegendary()) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean isPlanetLegendaryOrTechSkip(String planetName, Game game) {
        Planet unitHolder = getUnitHolderFromPlanetName(planetName, game);
        Planet planetHolder = unitHolder;
        if (planetHolder == null) return false;
        return planetHolder.isLegendary() || checkForTechSkips(game, planetName);
    }

    public static boolean isPlanetTechSkip(String planetName, Game game) {
        Planet unitHolder = getUnitHolderFromPlanetName(planetName, game);
        Planet planetHolder = unitHolder;
        if (planetHolder == null) return false;
        return checkForTechSkips(game, planetName);
    }

    public static boolean isPlanetLegendaryOrHome(
            String planetName, Game game, boolean onlyIncludeYourHome, Player p1) {
        if (planetName.toLowerCase().contains("custodia")) {
            return true;
        }
        PlanetModel planetModel = Mapper.getPlanet(planetName);
        if (planetModel != null && planetModel.isLegendary() && !planetModel.isSpaceStation()) {
            return true;
        }
        if (planetModel != null && planetModel.isSpaceStation()) {
            return false;
        }
        Planet unitHolder = getUnitHolderFromPlanetName(planetName, game);
        Planet planetHolder = unitHolder;
        Tile tile = game.getTileFromPlanet(planetName);
        if (planetHolder == null || tile == null) return false;

        boolean hasAbility = planetHolder.isLegendary();
        if (tile.isHomeSystem(game)) {
            if (onlyIncludeYourHome && p1 != null && p1.getPlayerStatsAnchorPosition() != null) {
                if (tile.getPosition().equalsIgnoreCase(p1.getPlayerStatsAnchorPosition())) {
                    return true;
                }
                if ("ghost".equalsIgnoreCase(p1.getFaction()) && "creuss".equalsIgnoreCase(planetName)) {
                    return true;
                }
            } else {
                return true;
            }
        }
        return hasAbility;
    }

    public static int checkFleetInEveryTile(Player player, Game game) {
        int highest = 0;
        for (Tile tile : game.getTileMap().values()) {

            if (FoWHelper.playerHasUnitsInSystem(player, tile)) {
                highest = Math.max(highest, checkFleetAndCapacity(player, game, tile)[0]);
            }
        }
        Helper.isCCCountCorrect(player);
        checkACLimit(game, player);
        return highest;
    }

    public static int[] checkFleetAndCapacity(Player player, Game game, Tile tile) {
        return checkFleetAndCapacity(player, game, tile, false, true);
    }

    public static int[] checkFleetAndCapacity(Player player, Game game, Tile tile, boolean ignoreFighters) {
        return checkFleetAndCapacity(player, game, tile, ignoreFighters, true);
    }

    public static int[] checkFleetAndCapacity(
            Player player, Game game, Tile tile, boolean ignoreFighters, boolean issuePing) {
        FleetAssessment assessment = assessFleetAndCapacity(player, game, tile, ignoreFighters);
        if (!assessment.wasAssessed()) {
            return assessment.counts();
        }
        if (assessment.unlocksLetnevCommander()) {
            CommanderUnlockCheckService.checkPlayer(player, "letnev");
        }
        if (issuePing) {
            remindAboutFlotilla(player, game, tile, assessment);
            reportViolations(player, game, tile, assessment);
        }
        return assessment.counts();
    }

    public static int[] fleetAndCapacity(Player player, Game game, Tile tile, boolean ignoreFighters) {
        return assessFleetAndCapacity(player, game, tile, ignoreFighters).counts();
    }

    public static FleetCheck fleetCheck(Player player, Game game, Tile tile) {
        FleetAssessment assessment = assessFleetAndCapacity(player, game, tile, false);
        return new FleetCheck(
                assessment.counts(),
                assessment.fleetSupplyViolated(),
                assessment.capacityViolated(),
                assessment.capacitySlack());
    }

    public record FleetCheck(int[] counts, boolean fleetSupplyViolated, boolean capacityViolated, int capacitySlack) {}

    public static String fleetAndCapacitySummary(Player player, Game game, Tile tile) {
        FleetAssessment assessment = assessFleetAndCapacity(player, game, tile, false);
        if (!assessment.wasAssessed()) {
            return "";
        }
        int[] counts = assessment.counts();
        return render(
                Msg.of("tactical.fleet.summary")
                        .with("fleet", counts[0])
                        .with("fleetLimit", assessment.fleetLimit())
                        .with("capacity", counts[1])
                        .with("capacityLimit", counts[2] + counts[3]),
                Lang.forCorrectChannel(player),
                game);
    }

    private static void remindAboutFlotilla(Player player, Game game, Tile tile, FleetAssessment assessment) {
        if (!player.hasAbility("flotilla")) {
            return;
        }
        UnitHolder space = tile.getUnitHolders().get("space");
        int infantry = space.getUnitCount(UnitType.Infantry, player.getColor());
        int destroyers = space.getUnitCount(UnitType.Destroyer, player.getColor());
        if (infantry <= (assessment.capitalShips() + destroyers) / 2) {
            return;
        }
        String msg = player.getRepresentation()
                + ", reminder that your **Flotilla** ability says you can't have more infantry than non-fighter ships in the space area of a system. "
                + "You seem to be violating this in "
                + tile.getRepresentationForButtons(game, player)
                + ".";
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        GMService.logPlayerActivity(game, player, msg);
    }

    private static void reportViolations(Player player, Game game, Tile tile, FleetAssessment assessment) {
        if (!assessment.violated() || game.getStoredValue("violatedSystems").contains(tile.getPosition())) {
            return;
        }
        List<Button> buttons = new ArrayList<>();
        SupportedLanguage lang = Lang.forCorrectChannel(player);
        buttons.add(Buttons.blue(
                "getDamageButtons_" + tile.getPosition() + "_remove",
                Msg.of("tactical.fleet.removeUnits.button").with("system", systemArg(tile, game, player)),
                lang));
        buttons.add(
                Buttons.gray("viewViolatingSystem_" + tile.getPosition(), Msg.of("common.gameplay.view.button"), lang));
        buttons.add(Buttons.red("deleteButtons", Msg.of("common.gameplay.dismiss.button"), lang));

        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(), violationText(assessment, lang, game), buttons);
        game.setStoredValue("violatedSystems", game.getStoredValue("violatedSystems") + tile.getPosition() + "_");
        GMService.logPlayerActivity(game, player, violationText(assessment, SupportedLanguage.EN, game));
    }

    private static String violationText(FleetAssessment assessment, SupportedLanguage lang, Game game) {
        return assessment.violations().stream()
                .map(violation -> render(violation, lang, game) + "\n")
                .collect(Collectors.joining());
    }

    @ButtonHandler(value = "viewViolatingSystem_", save = false)
    public static void viewViolatingSystem(ButtonInteractionEvent event, String buttonID, Game game, Player player) {
        String position = buttonID.replace("viewViolatingSystem_", "");
        MessageHelper.sendEphemeralFileInResponseToButtonPress(
                SystemContextImage.upload(game, event, 0, position, player), event);
    }

    private record FleetAssessment(
            int[] counts,
            boolean wasAssessed,
            int fleetLimit,
            int capitalShips,
            boolean fleetSupplyViolated,
            boolean capacityViolated,
            int capacitySlack,
            boolean violated,
            List<Msg> violations) {

        static FleetAssessment unassessed(int[] counts) {
            return new FleetAssessment(counts, false, 0, 0, false, false, Integer.MAX_VALUE, false, List.of());
        }

        static FleetAssessment assessed(
                int[] counts,
                int fleetLimit,
                int capitalShips,
                boolean fleetSupplyViolated,
                boolean capacityViolated,
                int capacitySlack,
                boolean violated,
                List<Msg> violations) {
            return new FleetAssessment(
                    counts,
                    true,
                    fleetLimit,
                    capitalShips,
                    fleetSupplyViolated,
                    capacityViolated,
                    capacitySlack,
                    violated,
                    violations);
        }

        boolean unlocksLetnevCommander() {
            return capitalShips > 8 && !fleetSupplyViolated;
        }
    }

    private static FleetAssessment assessFleetAndCapacity(Player player, Game game, Tile tile, boolean ignoreFighters) {
        String tileRepresentation = tile.getRepresentation();
        int[] values = {0, 0, 0, 0};
        if (tileRepresentation == null || "null".equalsIgnoreCase(tileRepresentation)) {
            return FleetAssessment.unassessed(values);
        }
        if (tileRepresentation.toLowerCase().contains("nombox")) {
            return FleetAssessment.unassessed(values);
        }
        if (!game.isCcNPlasticLimit()) {
            return FleetAssessment.unassessed(values);
        }
        int armadaValue = 0;
        if (player == null) {
            return FleetAssessment.unassessed(values);
        }
        if (player.isNpc() && player.isDummy()) {
            return FleetAssessment.unassessed(values);
        }
        if ("neutral".equals(player.getFaction()) && Constants.dicecordId.equals(player.getUserID())) {
            return FleetAssessment.unassessed(values);
        }
        if (player.hasAbility("armada")) {
            armadaValue = 2;
        }
        if (player.hasTech("dsghotg") && tile == player.getHomeSystemTile()) {
            armadaValue += 3;
        }

        int capacity = 0;
        int numInfNFightersNMechs = 0;
        int numOfCapitalShips = 0;
        int fightersIgnored = 0;
        int totalPdsInSystem = 0;
        int numFighter2s = 0;
        int numFighter2sFleet = 0;
        int evolvedWarformsMechsInSpace = 0;
        Set<String> testingYardShipTypes = new HashSet<>();
        boolean capacityViolated = false;
        boolean fleetSupplyViolated = false;
        String tooManyDocks = "";
        String tooManyPDS = "";
        int fleetCap = (player.getFleetCC()
                        + armadaValue
                        + ((player.hasAbility("edict") || player.hasAbility("edict_y"))
                                ? player.getMahactCC().size()
                                : 0)
                        + tile.getFleetSupplyBonusForPlayer(player))
                * 2;
        // fleetCap is double to more easily deal with half-capacity, e.g., Naalu Fighter II

        if (player.getLeader("letnevhero").map(Leader::isActive).orElse(false)) {
            fleetCap += 1000;
        }
        if (doesPlayerHaveFSHere("blacktf_flagship", player, tile)) {
            capacity += 100;
        }
        if (doesPlayerHaveFSHere("tf-echoofascension", player, tile)) {
            capacity += 2;
        }
        if (MonumentsService.hasMonument(game, player, "ardentia_monument")
                && MonumentsService.isInOrAdjacentToMonumentSystem(game, player, "ardentia_monument", tile)) {
            fleetCap += 2;
        }
        for (UnitHolder capChecker : tile.getUnitHolders().values()) {
            Map<UnitModel, Integer> unitsByQuantity = getAllUnits(capChecker, player);
            int numDocks = 0, numPDS = 0;
            for (Map.Entry<UnitModel, Integer> entry : unitsByQuantity.entrySet()) {
                UnitModel unit = entry.getKey();
                if ("space".equalsIgnoreCase(capChecker.getName())) {
                    capacity += unit.getCapacityValue() * entry.getValue();
                    if (game.playerHasLeaderUnlockedOrAlliance(player, "choircommander")
                            && unit.getIsShip()
                            && unit.getCapacityValue() > 0) {
                        UnitKey unitKey = Units.getUnitKey(unit.getUnitType(), player.getColorID());
                        capacity += Math.max(0, entry.getValue() - capChecker.getDamagedUnitCount(unitKey));
                    }
                    capacity += TwilightsFallMonumentsButtonHandler.getBlueTfMonumentCapacity(
                                    game, player, unit.getUnitType(), unit.getCapacityValue())
                            * entry.getValue();
                    if (ArvaxiBreakthroughHandler.hasEngineAttached(game)) {
                        capacity += ArvaxiBreakthroughHandler.getCapacityMod(game, player, unit) * entry.getValue();
                    }
                    if (unit.getUnitType() == UnitType.Carrier
                            && (player.hasUnit("lunarium_carrier") || player.hasUnit("lunarium_carrier2"))) {
                        capacity += player.getSoScored() * entry.getValue();
                    }
                    if (player.hasRelic("metali_void_pods") && unit.getCapacityValue() > 0) {
                        capacity += entry.getValue();
                    }
                }
                if ("spacedock".equalsIgnoreCase(unit.getBaseType())
                        && !"space".equalsIgnoreCase(capChecker.getName())) {
                    numDocks += entry.getValue();
                    if (player.ownsUnit("cabal_spacedock")) {
                        fightersIgnored += 6;
                    } else if (player.ownsUnit("cabal_spacedock2")) {
                        fightersIgnored += 12;
                    } else if (player.ownsUnit("absol_cabal_spacedock2")) {
                        fightersIgnored += 10;
                        fleetCap += 2;
                    } else if (player.ownsUnit("absol_spacedock2")) {
                        fightersIgnored += 5;
                        fleetCap += 2;
                    } else if (player.ownsUnit("xan_spacedock")) {
                        fightersIgnored += 3;
                        fleetCap += 2;
                    } else if (player.ownsUnit("xan_spacedock2")) {
                        fightersIgnored += 3;
                        fleetCap += 6;
                    } else if (player.ownsUnit("aeterna_spacedock2")) {
                        fightersIgnored += 8;
                    } else if (player.ownsUnit("aeterna_spacedock")) {
                        fightersIgnored += 4;
                    } else if (player.ownsUnit("iron_spacedock")) {
                        fightersIgnored += 4;
                    } else if (player.ownsUnit("iron_spacedock2")) {
                        fightersIgnored += 8;
                    } else if (!player.hasUnit("mykomentori_spacedock") && !player.hasUnit("mykomentori_spacedock2")) {
                        fightersIgnored += 3;
                    }
                }
                if ("pds".equalsIgnoreCase(unit.getBaseType()) && !"space".equalsIgnoreCase(capChecker.getName())) {
                    numPDS += entry.getValue();
                    totalPdsInSystem += entry.getValue();
                }
            }
            if ("space".equalsIgnoreCase(capChecker.getName())) {
                for (UnitKey unitKey : capChecker.getUnitKeysForPlayer(player)) {
                    capacity += XytherisLeadersHandler.getMyrixAgentBonus(game, player, tile, capChecker, unitKey);
                }
            }
            if (player.getPlanets().contains(capChecker.getName())) {
                for (String token : capChecker.getTokenList()) {
                    if (token.contains("facilitynavalbase")) {
                        fightersIgnored += 4;
                        fleetCap += 2;
                    }
                }
            }

            for (Player p2 : game.getRealPlayersExcludingThis(player)) {
                if (player.getAllianceMembers().contains(p2.getFaction())) {
                    Map<UnitModel, Integer> unitsByQuantity2 = getAllUnits(capChecker, p2);
                    for (Map.Entry<UnitModel, Integer> entry : unitsByQuantity2.entrySet()) {
                        UnitModel unit = entry.getKey();
                        if ("space".equalsIgnoreCase(capChecker.getName())) {
                            capacity += unit.getCapacityValue() * entry.getValue();
                            if (game.playerHasLeaderUnlockedOrAlliance(p2, "choircommander")
                                    && unit.getIsShip()
                                    && unit.getCapacityValue() > 0) {
                                UnitKey unitKey = Units.getUnitKey(unit.getUnitType(), p2.getColorID());
                                capacity += Math.max(0, entry.getValue() - capChecker.getDamagedUnitCount(unitKey));
                            }
                        }
                        if ("spacedock".equalsIgnoreCase(unit.getBaseType())
                                && !"space".equalsIgnoreCase(capChecker.getName())) {
                            if (p2.ownsUnit("cabal_spacedock")) {
                                fightersIgnored += 6;
                            } else if (p2.ownsUnit("cabal_spacedock2")) {
                                fightersIgnored += 12;
                            } else if (!p2.hasUnit("mykomentori_spacedock") && !p2.hasUnit("mykomentori_spacedock2")) {
                                fightersIgnored += 3;
                            }
                        }
                    }
                }
            }
            if (capChecker.getUnitCount(UnitType.PlenaryOrbital, player.getColor()) > 0) {
                fightersIgnored += 8;
            }
            if ((capChecker instanceof Planet p) && numDocks > 1) {
                tooManyDocks = p.getRepresentation(game);
            }
            if ((capChecker instanceof Planet p) && numPDS > 2 && !isLawInPlay(game, "defense_act")) {
                tooManyPDS = p.getRepresentation(game);
            }
        }
        if (player.hasUnlockedBreakthrough("vyserixbt")) {
            fightersIgnored += 3 * totalPdsInSystem;
        }
        if (game.isMonumentsMode()
                && MonumentsService.isMonumentOnBoard(game, player, "mykomentori_monument")
                && MonumentsService.isInOrAdjacentToMonumentSystem(game, player, "mykomentori_monument", tile)) {
            fightersIgnored += 3;
        }
        int ignoredFs = 0;
        int xytherisPdsInSpace = 0;

        UnitHolder spaceHolder = tile.getSpaceUnitHolder();
        List<String> unitTypesCounted = new ArrayList<>();
        Map<UnitModel, Integer> unitsByQuantity = getAllUnits(spaceHolder, player);
        boolean ironCommanderMechExemption = game.playerHasLeaderUnlockedOrAlliance(player, "ironcommander")
                && unitsByQuantity.entrySet().stream()
                        .anyMatch(entry -> entry.getValue() > 0
                                && entry.getKey().getIsShip()
                                && entry.getKey().getCapacityValue() > 0);
        for (Map.Entry<UnitModel, Integer> entry : unitsByQuantity.entrySet()) {
            UnitModel unit = entry.getKey();
            if (entry.getValue() <= 0) continue;
            if (!unitTypesCounted.contains(unit.getBaseType())) {
                boolean xytherisPds = unit.getUnitType() == UnitType.Pds
                        && player.hasUnlockedBreakthrough("xytherisbt")
                        && player.hasUpgradedUnit("pds2");
                if (xytherisPds
                        || (game.isMonumentsMode() && "pinktf_monument".equals(unit.getId()))
                        || "fighter".equalsIgnoreCase(unit.getBaseType())
                        || "infantry".equalsIgnoreCase(unit.getBaseType())
                        || "mech".equalsIgnoreCase(unit.getBaseType())
                        || (unit.getUnitType() == UnitType.Destroyer
                                && ScrapyardAbilitiesHandler.isDestroyerTransportRigActive(game, player, tile))) {
                    if ("fighter".equalsIgnoreCase(unit.getBaseType()) && player.hasFF2Tech()) {
                        numFighter2s += entry.getValue() - fightersIgnored;
                        if (numFighter2s < 0) {
                            numFighter2s = 0;
                        }
                    }
                    if ("naaz_voltron".equalsIgnoreCase(unit.getId())) {
                        numFighter2s++;
                    }
                    if ("mech".equalsIgnoreCase(unit.getBaseType()) && player.hasAbility("evolved_warforms")) {
                        evolvedWarformsMechsInSpace += entry.getValue();
                    }
                    if (xytherisPds) {
                        xytherisPdsInSpace += entry.getValue();
                    }
                    if ("fighter".equalsIgnoreCase(unit.getBaseType())) {
                        ignoredFs = Math.min(fightersIgnored, entry.getValue());
                        int numCountedFighters = unit.getCapacityUsed() * entry.getValue() - fightersIgnored;
                        if (numCountedFighters < 0) {
                            numCountedFighters = 0;
                        }
                        numInfNFightersNMechs += numCountedFighters;
                    } else {
                        int capUsed = unit.getCapacityUsed();
                        if (ironCommanderMechExemption && unit.getUnitType() == UnitType.Mech) {
                            capUsed = 0;
                        }
                        if (player.hasUnit("tk-boundsentinel") && unit.getUnitType() == UnitType.Mech) capUsed = 0;
                        if ("tyris_infantry".equals(unit.getId()) || "tyris_infantry2".equals(unit.getId())) {
                            numInfNFightersNMechs += entry.getValue() / 2;
                        } else {
                            numInfNFightersNMechs += capUsed * entry.getValue();
                        }
                    }
                    if (entry.getValue() > 0) {
                        unitTypesCounted.add(unit.getBaseType());
                    }
                } else if (unit.getIsShip()) {
                    if (player.hasAbility("capital_fleet") && unit.getBaseType().contains("destroyer")) {
                        numOfCapitalShips += entry.getValue();
                    } else if (player.hasTech("tf-capitaldominance")
                            && unit.getBaseType().contains("destroyer")) {
                        // destroyers dont count towards fleet
                    } else {
                        numOfCapitalShips += entry.getValue() * 2;
                    }
                    if (player.hasAbility("testing_yard")
                            && tile.getPosition()
                                    .equals(player.getHomeSystemTile().getPosition())) {
                        testingYardShipTypes.add(unit.getBaseType());
                    }
                    unitTypesCounted.add(unit.getBaseType());
                }
            }
        }
        if (player.hasAbility("tempest_squads")
                && player.isActivePlayer()
                && tile.getPosition().equals(game.getActiveSystem())) {
            int infantry = tile.getSpaceUnitHolder().getUnitCount(UnitType.Infantry, player);
            numInfNFightersNMechs = Math.max(0, numInfNFightersNMechs - Math.min(2, infantry));
        }
        if (!testingYardShipTypes.isEmpty()) {
            numOfCapitalShips = Math.max(0, numOfCapitalShips - (2 * testingYardShipTypes.size()));
        }
        if (TwilightsFallMonumentsButtonHandler.hasPurpleTfMonumentInSpace(game, player, tile)) {
            numOfCapitalShips = Math.max(0, numOfCapitalShips - 2);
        }
        if (tile.hasPlayerCC(player) && player.hasTech("rgs")) {
            numOfCapitalShips = Math.max(0, numOfCapitalShips - 2);

            if (FoWHelper.playerHasShipsInSystem(player, tile)) {
                capacity += 2;
            }
        }
        if (tile.getPlanetUnitHolders().isEmpty() && game.playerHasLeaderUnlockedOrAlliance(player, "deepcommander")) {
            numOfCapitalShips = Math.max(0, numOfCapitalShips - 2);
        }
        if (numOfCapitalShips > fleetCap) {
            fleetSupplyViolated = true;
        }
        if (capacity > 0
                && game.playerHasLeaderUnlockedOrAlliance(player, "vayleriancommander")
                && tile.getPosition().equals(game.getActiveSystem())
                && player == game.getActivePlayer()) {
            capacity += 2;
        }
        capacity += ArcanumBreakthroughHandler.getPowerWordWishCapacityBonus(game, player, tile);
        int ageOfFightersFleet;
        if (game.isAgeOfFightersMode()) {
            if (player.hasTech("hcf2") || player.hasTech("absol_hcf2") || player.hasUnit("tf-hcf")) {
                ageOfFightersFleet = Math.min(numFighter2s, fleetCap - numOfCapitalShips);
            } else {
                ageOfFightersFleet = Math.min(numFighter2s, (fleetCap - numOfCapitalShips) / 2);
            }
            capacity += ageOfFightersFleet;
        }

        int capacitySlack = capacity - numInfNFightersNMechs;
        if (numInfNFightersNMechs > capacity) {
            int overflow = numInfNFightersNMechs - capacity;
            int fighter2Overflow = Math.min(overflow, numFighter2s);
            if (fighter2Overflow > 0) {
                if (player.hasTech("hcf2") || player.hasTech("absol_hcf2") || player.hasUnit("tf-hcf")) {
                    numFighter2sFleet += fighter2Overflow;
                } else {
                    numFighter2sFleet += fighter2Overflow * 2;
                }
                overflow -= fighter2Overflow;
            }

            if (overflow > 0 && player.hasAbility("evolved_warforms")) {
                int mechOverflow = Math.min(overflow, evolvedWarformsMechsInSpace);
                if (mechOverflow > 0) {
                    numOfCapitalShips += mechOverflow * 2;
                    overflow -= mechOverflow;
                }
            }

            if (overflow > 0) {
                int pdsOverflow = Math.min(overflow, xytherisPdsInSpace);
                if (pdsOverflow > 0) {
                    numInfNFightersNMechs -= pdsOverflow;
                    numOfCapitalShips += pdsOverflow * 2;
                    overflow -= pdsOverflow;
                }
            }

            if (overflow > 0) {
                capacityViolated = true;
            } else {
                if (numFighter2sFleet + numOfCapitalShips > fleetCap) {
                    fleetSupplyViolated = true;
                }
            }
        }
        List<Msg> violations = new ArrayList<>();
        boolean structuresViolated = false;

        if (spaceHolder.getUnitCount(UnitType.Spacedock, player) > 0) {
            if (!(player.hasUnit("absol_saar_spacedock")
                    || player.hasUnit("saar_spacedock")
                    || player.hasAbility("miniaturization")
                    || player.hasAbility("radiant_grafting_flight")
                    || player.hasUnit("tf-floatingfactory")
                    || player.hasTech("ffac2")
                    || player.hasTech("absol_ffac2"))) {
                structuresViolated = true;
            }
        }
        if (spaceHolder.getUnitCount(UnitType.Pds, player) > 0) {
            if (!(player.hasAnyUnit("mirveda_pds", "mirveda_pds2", "tk-keshnu")
                    || player.hasAbility("miniaturization")
                    || player.hasAbility("radiant_grafting_flight")
                    || (player.hasUnlockedBreakthrough("xytherisbt") && player.hasUpgradedUnit("pds2")))) {
                structuresViolated = true;
            }
        }
        if (structuresViolated) {
            violations.add(Msg.of("tactical.fleet.floatingStructure")
                    .with("player", unfoggedArg(player))
                    .with("system", Arg.raw(tile.getRepresentation())));
        }
        if (fleetSupplyViolated) {
            violations.add(Msg.of("tactical.fleet.supplyViolated")
                    .with("player", unfoggedArg(player))
                    .with("system", Arg.raw(tile.getRepresentation()))
                    .with("tokens", player.getEffectiveFleetCC())
                    .with("extra", Math.max(0, fleetCap / 2 - player.getEffectiveFleetCC()))
                    .with("total", fleetCap / 2)
                    .with("filled", (numFighter2sFleet + numOfCapitalShips + 1) / 2));
        }
        if (capacityViolated) {
            violations.add(Msg.of("tactical.fleet.capacityViolated")
                    .with("player", unfoggedArg(player))
                    .with("system", Arg.raw(tile.getRepresentation()))
                    .with("capacity", capacity)
                    .with("count", numInfNFightersNMechs - numFighter2s));
        }

        if (!tooManyDocks.isEmpty()) {
            violations.add(Msg.of("tactical.fleet.tooManySpaceDocks")
                    .with("player", unfoggedArg(player))
                    .with("places", Arg.raw(tooManyDocks)));
        }
        if (!tooManyPDS.isEmpty()) {
            violations.add(Msg.of("tactical.fleet.tooManyPds")
                    .with("player", unfoggedArg(player))
                    .with("places", Arg.raw(tooManyPDS)));
        }

        if (numInfNFightersNMechs <= capacity) {
            numFighter2s = 0;
        }
        if (ignoreFighters) {
            int[] capNCap = {
                ((numOfCapitalShips + 1) / 2),
                numInfNFightersNMechs - numFighter2s + ignoredFs,
                capacity,
                fightersIgnored
            };

            return FleetAssessment.assessed(
                    capNCap,
                    fleetCap / 2,
                    numOfCapitalShips,
                    fleetSupplyViolated,
                    capacityViolated,
                    capacitySlack,
                    capacityViolated
                            || fleetSupplyViolated
                            || structuresViolated
                            || !tooManyDocks.isEmpty()
                            || !tooManyPDS.isEmpty(),
                    violations);
        }
        int[] capNCap2 = {
            ((numFighter2sFleet + numOfCapitalShips + 1) / 2),
            numInfNFightersNMechs - numFighter2s + ignoredFs,
            capacity,
            fightersIgnored,
            numFighter2s
        };
        return FleetAssessment.assessed(
                capNCap2,
                fleetCap / 2,
                numOfCapitalShips,
                fleetSupplyViolated,
                capacityViolated,
                capacitySlack,
                capacityViolated
                        || fleetSupplyViolated
                        || structuresViolated
                        || !tooManyDocks.isEmpty()
                        || !tooManyPDS.isEmpty(),
                violations);
    }

    // TODO: customRexLegendary and this helper have no callers; remove them?
    private static List<String> getAllPlanetsAdjacentToTileNotOwnedByPlayer(Tile tile, Game game, Player player) {
        List<String> planets = new ArrayList<>();
        for (String pos2 : FoWHelper.getAdjacentTiles(game, tile.getPosition(), player, false)) {
            Tile tile2 = game.getTileByPosition(pos2);
            for (Planet planetUnit2 : tile2.getPlanetUnitHolders()) {
                Planet planetReal2 = planetUnit2;
                String planet2 = planetReal2.getName();
                if (!player.getPlanetsAllianceMode().contains(planet2)) {
                    planets.add(planet2);
                }
            }
        }
        return planets;
    }

    public static List<Button> customRexLegendary(Player player, Game game) {
        List<Button> buttons = new ArrayList<>();
        Tile rex = game.getMecatolTile();
        List<String> planetsToCheck = getAllPlanetsAdjacentToTileNotOwnedByPlayer(rex, game, player);
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player) {
                continue;
            }
            for (String planet2 : p2.getPlanetsAllianceMode()) {
                PlanetModel mod = Mapper.getPlanet(planet2);
                if (mod.getLegendaryAbilityName() != null
                        && !mod.getLegendaryAbilityName().isEmpty()
                        && !planetsToCheck.contains(planet2)) {
                    planetsToCheck.add(planet2);
                }
            }
        }
        for (String planet : planetsToCheck) {
            Planet planetUnit2 = game.getPlanetsInfo().get(planet);
            if (planetUnit2 != null) {
                for (Player p2 : game.getRealPlayers()) {
                    if (p2 == player) {
                        continue;
                    }

                    String planetRepresentation2 = planetUnit2.getRepresentation(game);
                    if (planetUnit2.getUnitCount(UnitType.Mech, p2) > 0) {
                        buttons.add(Buttons.green(
                                "specialRex_" + planet + "_" + p2.getFaction() + "_infantry",
                                "Remove 1 Infantry From " + planetRepresentation2));
                    }
                    if (planetUnit2.getUnitCount(UnitType.Infantry, p2) > 0) {
                        buttons.add(Buttons.blue(
                                "specialRex_" + planet + "_" + p2.getFaction() + "_mech",
                                "Remove 1 Mech From " + planetRepresentation2));
                    }
                }
            }
        }
        return buttons;
    }

    @ButtonHandler("buttonID.startsWith")
    public static void resolveSpecialRex(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        String planet = buttonID.split("_")[1];
        String faction = buttonID.split("_")[2];
        Player p2 = game.getPlayerFromColorOrFaction(faction);
        if (p2 == null) return;

        String mechOrInf = buttonID.split("_")[3];
        String msg = player.getFactionEmojiOrColor() + " used the special Mecatol Rex power to remove 1 " + mechOrInf
                + " on " + Helper.getPlanetRepresentation(planet, game) + ".";
        RemoveUnitService.removeUnits(
                event, game.getTileFromPlanet(planet), game, p2.getColor(), "1 " + mechOrInf + " " + planet);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        deleteMessage(event);
    }

    public static List<Button> getEchoAvailableSystems(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            if (tile.getPlanetUnitHolders().isEmpty()
                    && !ImageResources.tilePath(tile).toLowerCase().contains("hyperlane")) {
                buttons.add(Buttons.green(
                        "echoPlaceFrontier_" + tile.getPosition(), tile.getRepresentationForButtons(game, player)));
            }
        }
        BlindSelectionService.filterForBlindPositionSelection(game, player, buttons, "echoPlaceFrontier");
        return buttons;
    }

    @ButtonHandler("takeMonument_")
    public static void resolveTakeMonument(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String planet = buttonID.split("_")[1];
        String customPOName = "Monument on " + Helper.getPlanetName(planet);
        if (game.getCustomPublicVP().containsKey(customPOName)) {
            int poIndex = game.getCustomPublicVP().get(customPOName);
            for (Player p : game.getRealPlayers()) {
                if (p.getPlanets().contains(planet)) {
                    game.unscorePublicObjective(p.getUserID(), poIndex);
                    break;
                }
            }
            game.scorePublicObjective(player.getUserID(), poIndex);
            Helper.checkEndGame(game, player);
        }
        AddPlanetService.addPlanet(player, planet, game);
        deleteMessage(event);
    }

    @ButtonHandler("destroyMonument_")
    public static void resolveDestroyMonument(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String planet = buttonID.split("_")[1];
        String customPOName = "Monument on " + Helper.getPlanetName(planet);
        if (game.getCustomPublicVP().containsKey(customPOName)) {
            int poIndex = game.getCustomPublicVP().get(customPOName);
            for (Player p : game.getRealPlayers()) {
                if (p.getPlanets().contains(planet)) {
                    game.unscorePublicObjective(p.getUserID(), poIndex);
                    break;
                }
            }
        }
        UnitHolder uH = game.getUnitHolderFromPlanet(planet);
        uH.removeAllUnits(game.getPlayerFromColorOrFaction("neutral").getColor());
        AddPlanetService.addPlanet(player, planet, game);
        deleteMessage(event);
    }

    @ButtonHandler("echoPlaceFrontier_")
    public static void resolveEchoPlaceFrontier(
            Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String pos = buttonID.split("_")[1];
        Tile tile = game.getTileByPosition(pos);
        // getEchoAvailableSystems' own rule: no planets, not a hyperlane. Blind Target skips the list, so it
        // has to be re-checked here too.
        if (tile == null
                || !tile.getPlanetUnitHolders().isEmpty()
                || ImageResources.tilePath(tile).toLowerCase().contains("hyperlane")) {
            PlanetTargetService.fizzle(event, player);
            return;
        }
        AddTokenCommand.addToken(event, tile, Constants.FRONTIER, game);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getFactionEmoji() + " placed a frontier token in "
                        + tile.getRepresentationForButtons(game, player) + ".");
        deleteMessage(event);
    }

    public static Button getPassButton(Game game, Player player) {
        int passingAbilities = getPassingAbilities(player, game).size();
        String buttonId = passingAbilities > 0 ? "passingAbilities" : "passForRound";
        return Buttons.red(
                player.factionButtonChecker() + buttonId,
                TurnMessages.passButton(passingAbilities),
                Lang.forCorrectChannel(player));
    }

    public static List<Button> getPassingAbilities(Player player, Game game) {
        String factionChecker = player.factionButtonChecker();
        List<Button> passButtons = new ArrayList<>();
        if (player.hasAbility("heroism")) {
            passButtons.add(Buttons.gray(factionChecker + "resolveHeroism", "Return Captured Units"));
        }
        List<String> implementedLegendaryPlanets = List.of(
                "ordinianc4", // Codex 4
                "garbozia", // Thunders Edge
                "faunus",
                "ordinian",
                "uikos",
                "industrex");
        for (String planet : implementedLegendaryPlanets) {
            String prettyPlanet = Mapper.getPlanet(planet).getName();
            if (player.getPlanets().contains(planet)
                    && !player.getExhaustedPlanetsAbilities().contains(planet)) {
                passButtons.add(Buttons.green(
                        factionChecker + "planetAbilityExhaust_" + planet,
                        Msg.of("turn.endOfTurn.planetAbility.button").with("planet", Arg.raw(prettyPlanet)),
                        Lang.forCorrectChannel(player)));
            }
        }

        if (player.hasReadyBreakthrough("ralnelbt")) {
            passButtons.add(Buttons.green(
                    factionChecker + "dataSkimmer_page0",
                    Msg.of("turn.endOfTurn.dataSkimmer.button"),
                    Lang.forCorrectChannel(player),
                    FactionEmojis.Ralnel));
        }

        if (player.hasRelicReady("waning_moonphase")) {
            passButtons.add(AeternaAbilityHandler.getWaningMoonButton(player));
        }
        Button avarinButton = TheodisiLegendaryButtonHandler.getAvarinPassButton(player);
        if (avarinButton != null) {
            passButtons.add(avarinButton);
        }

        if (player.hasReadyBreakthrough("veldyrbt") || player.hasTech("tf-harnessedaurora")) {
            passButtons.add(Buttons.green(
                    factionChecker + "veldyrBTExplore", "Explore Frontier Deck At Home", FactionEmojis.veldyr));
        }

        passButtons.addAll(getEndOfTurnAbilities(player, game));
        return passButtons;
    }

    @ButtonHandler("resolveHeroism")
    public static void resolveHeroism(Game game, Player player, ButtonInteractionEvent event) {
        if (!player.hasAbility("heroism")) return;
        int gloryTokens = 3 - ButtonHelperAgents.getGloryTokensLeft(game).size();
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentation() + ", there are " + gloryTokens
                        + " **Glory** tokens on the board. For each token, you may return 4 of your captured units to gain 1 command token, up to "
                        + gloryTokens + " command tokens.",
                ButtonHelperFactionSpecific.getReleaseButtons(player, game));
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentation() + ", choose where to gain command tokens from **Heroism**.",
                getGainCCButtons(player));
        deleteButtonAndDeleteMessageIfEmpty(event);
    }

    @ButtonHandler("veldyrBTExplore")
    public static void veldyrBTExplore(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        String pos = player.getHomeSystemTile().getPosition();
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + " is using _Aurora Research Base_ to explore the frontier deck in their home system.");
        Tile tile = game.getTileByPosition(pos);
        ExploreService.expFront(event, tile, game, player, true);
        deleteButtonAndDeleteMessageIfEmpty(event);
    }

    public static List<Button> getBalanceButtons(Player player) {
        List<Button> buttons2 = new ArrayList<>();
        if (player.getStarbalanceCounter() + player.getSteelbalanceCounter() < 8) {
            buttons2.add(Buttons.green(
                    "balanceToken_gain_star", Msg.of("common.gameplay.star.button"), Lang.of(player.getGame())));
            buttons2.add(Buttons.green(
                    "balanceToken_gain_steel", Msg.of("common.gameplay.steel.button"), Lang.of(player.getGame())));
        }
        if (player.getSteelbalanceCounter() > 1) {
            buttons2.add(Buttons.gray(
                    "balanceToken_flip_star", Msg.of("common.gameplay.toStar.button"), Lang.of(player.getGame())));
        }
        if (player.getStarbalanceCounter() > 1) {
            buttons2.add(Buttons.gray(
                    "balanceToken_flip_steel", Msg.of("common.gameplay.toSteel.button"), Lang.of(player.getGame())));
        }
        return buttons2;
    }

    @ButtonHandler("balanceToken_")
    public static void balanceToken(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        String action = buttonID.split("_")[1];
        String type = buttonID.split("_")[2];
        String msg = player.getRepresentation() + " gained 1 " + type + " balance token.";
        if ("steel".equalsIgnoreCase(type)) {
            player.setSteelbalanceCounter(player.getSteelbalanceCounter() + 1);
            if ("flip".equalsIgnoreCase(action)) {
                msg += " They lost 1 star token";
                player.setStarbalanceCounter(player.getStarbalanceCounter() - 1);
            }
        } else {
            player.setStarbalanceCounter(player.getStarbalanceCounter() + 1);
            if ("flip".equalsIgnoreCase(action)) {
                msg += " They lost 1 steel token";
                player.setSteelbalanceCounter(player.getSteelbalanceCounter() - 1);
            }
        }
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        BlueReverieHelper.checkXinHarmony(game);
        deleteMessage(event);
    }

    public static Button getEndTurnButton(Game game, Player player) {
        int abilities = getEndOfTurnAbilities(player, game).size();
        return Buttons.red(
                player.factionButtonChecker() + "endOfTurnAbilities",
                TurnMessages.endTurnButton(abilities),
                Lang.forCorrectChannel(player));
    }

    public static List<Button> getEndOfTurnAbilities(Player player, Game game) {
        List<Button> endButtons = new ArrayList<>();

        if (player.hasRelic("beans_temporal_distortion")) {
            endButtons.add(BeansExploreHandler.temporalDistortionButton(player));
        }

        Button cenotaphCircuitButton = ChoirBreakthroughHandler.getCenotaphCircuitButton(game, player);
        if (cenotaphCircuitButton != null) {
            endButtons.add(cenotaphCircuitButton);
        }
        Button tomeOfNegotiation = XyrixTomeHandler.getNegotiationEndTurnButton(game, player);
        if (tomeOfNegotiation != null) {
            endButtons.add(tomeOfNegotiation);
        }

        if (RefractureRulesService.canUseExperiment(game, player)) {
            endButtons.add(Buttons.gray(
                    player.factionButtonChecker() + "refractureExperimentStart",
                    "Use Experiment",
                    PlanetEmojis.getPlanetEmojiOrNull("experiment")));
        }

        if (player.hasRelicReady("full_moonphase")) {
            endButtons.add(AeternaAbilityHandler.getFullMoonButton(player));
        }
        Button stalactiumButton = StonebornUnitHandler.getStalactiumEndTurnButton(game, player);
        if (stalactiumButton != null) {
            endButtons.add(stalactiumButton);
        }
        Button cosmicBoonButton = LostLegaciesRelicHandler.getCosmicBoonTokenButton(game, player);
        if (cosmicBoonButton != null) endButtons.add(cosmicBoonButton);
        Button celyonButton = TheodisiLegendaryButtonHandler.getCelyonEndTurnButton(player);
        if (celyonButton != null) {
            endButtons.add(celyonButton);
        }
        Button seatOfPowerButton = TheodisiAgendaResolver.getSeatOfPowerButton(game, player);
        if (seatOfPowerButton != null) {
            endButtons.add(seatOfPowerButton);
        }

        // Legendary Planets
        List<String> implementedLegendaryPlanets = List.of(
                "mallice", // PoK
                "hexmallice",
                "mirage",
                "hopesend",
                "primor",
                "mrte", // Thunders Edge
                "thundersedge",
                "silence", // DS
                "prism",
                "emelpar",
                "echo",
                "domna",
                "illusion", // Other
                "phantasm",
                "eko", // Ixth
                "lapidus",
                "lloyd",
                "libertalia");
        SupportedLanguage lang = Lang.forCorrectChannel(player);
        for (String planet : implementedLegendaryPlanets) {
            Msg label = Msg.of("turn.endOfTurn.planetAbility.button")
                    .with("planet", Arg.raw(Mapper.getPlanet(planet).getName()));

            if (player.hasPlanet(planet)
                    && !player.getExhaustedPlanetsAbilities().contains(planet)) {
                if ("mrte".equalsIgnoreCase(planet)
                        && player.getSecretsUnscored().isEmpty()) {
                    continue;
                }
                if (!IxthLegendaryButtonHandler.isEndOfTurnAbilityUsable(game, player, planet)) {
                    continue;
                }
                String id = player.factionButtonChecker() + "planetAbilityExhaust_" + planet;
                endButtons.add(Buttons.green(id, label, lang, PlanetEmojis.getPlanetEmojiOrNull(planet)));
            }
        }

        // Expeditions
        String expeditionText = game.getExpeditions().getTopLevelExpeditionButtonText();
        boolean thundersEdgeOnBoard = game.getTileFromPlanet("thundersedge") != null;
        if (expeditionText != null && !thundersEdgeOnBoard && game.isThundersEdge() && !game.isTwilightsFallMode()) {
            endButtons.add(Buttons.gray(player.factionButtonChecker() + "expeditionInfoAndButtons", expeditionText));
        }

        boolean hasStratCC =
                player.getStrategicCC() > 0 || player.hasRelicReady("emelpar") || player.hasRelicReady("absol_emelpar");
        // Technologies
        List<String> endOfTurnTechs = List.of(
                "pi",
                "absol_pi",
                "tf-singularitypoint",
                "bs",
                "absol_bs",
                "dsceldr",
                "dsbelky",
                "miltymod_hm",
                "absol_hm",
                "tf-industrialjuggernaut",
                "absol_nm",
                "absol_pa",
                "betaro",
                "bazephy");
        for (String tech : endOfTurnTechs) {
            if (!player.hasTechReady(tech)) continue;

            // Check for special requirements
            if ("dsceldr".equals(tech) && !hasStratCC) continue;
            if ("absol_pa".equals(tech) && player.getActionCards().size() < 2) continue;
            if ("betaro".equals(tech)
                    && (player.getReadiedPlanets().isEmpty()
                            || player.getExhaustedPlanets().isEmpty())) continue;

            // Add the button
            TechnologyModel model = Mapper.getTech(tech);
            boolean use = "absol_pa".equals(tech) || "tf-industrialjuggernaut".equals(tech);
            endButtons.add(Buttons.red(
                    player.factionButtonChecker() + (use ? "use" : "exhaust") + "Tech_" + tech,
                    Msg.of("turn.endOfTurn.tech.button")
                            .with("verb", Arg.raw(use ? "use" : "exhaust"))
                            .with("tech", Arg.raw(model.getName())),
                    lang));
        }
        if (player.hasTechReady("bio_br")) {
            endButtons.add(BlueReverieTechHelper.getBioplasmosisEndTurnButton(player));
        }
        if (player.hasTechReady("l4_br")) {
            endButtons.add(Buttons.gray(
                    player.factionButtonChecker() + "repairUnitsL4",
                    "Repair All Your Damaged Units",
                    FactionEmojis.Letnev));
        }

        // Agents
        if (player.hasUnexhaustedLeader("naazagent")) {
            endButtons.add(NaazAgent.button(player));
        }
        if (player.hasUnexhaustedLeader("lizhoagent")) {
            endButtons.add(LiZhoAgent.button(player));
        }
        if (player.hasUnexhaustedLeader("cheiranagent")) {
            CheiranAgent.button(game, player).ifPresent(endButtons::add);
        }
        if (player.hasUnexhaustedLeader("freesystemsagent")) {
            FreeSystemsAgent.button(game, player).ifPresent(endButtons::add);
        }
        SwarmGenome.endOfTurnOffer(player).ifPresent(endButtons::add);

        // OTHER stuff
        if (!player.hasAbility("arms_dealers")) {
            for (String shipOrder : getPlayersShipOrders(player)) {
                if (!Helper.getTileWithShipsNTokenPlaceUnitButtons(
                                player, game, "dreadnought", "placeOneNDone_skipbuild", null)
                        .isEmpty()) {
                    endButtons.add(Buttons.green(
                            player.factionButtonChecker() + "resolveShipOrder_" + shipOrder,
                            "Use " + Mapper.getRelic(shipOrder).getName()));
                }
            }
        }
        if (player.hasRelic("absol_tyrantslament") && !player.hasUnit("tyrantslament")) {
            endButtons.add(Buttons.green(
                    "deployTyrant", Msg.of("common.gameplay.deploy.button"), Lang.of(game), SourceEmojis.Absol));
        }
        if (player.hasRelicReady("kadlinsstaff")) {
            endButtons.add(BlueReverieRelicHandler.getKadlinButton(player));
        }
        if (player.getPathTokenCounter() > 4) {
            endButtons.add(Buttons.green(
                    player.factionButtonChecker() + "cashInPathTokens",
                    "Spend 5 or 8 Path Tokens For Secondary",
                    FactionEmojis.uydai));
        }
        if (player.hasAbility("the_starlit_path")) {
            endButtons.add(
                    Buttons.green(player.factionButtonChecker() + "startPath", "Choose A Path", FactionEmojis.uydai));
        }
        if (game.playerHasLeaderUnlockedOrAlliance(player, "ravencommander")) {
            endButtons.add(Buttons.green(
                    player.factionButtonChecker() + "ravenMigration", "Use Migration", FactionEmojis.raven));
        }
        if (player.hasTech("tf-armsbrokerage")) {
            endButtons.add(Buttons.green(
                    player.factionButtonChecker() + "useAxisBT", "Use Arms Brokerage", FactionEmojis.axis));
        }
        if (player.hasReadyBreakthrough("cheiranbt") || player.hasTech("tf-matriphagy")) {
            endButtons.add(Buttons.green(
                    player.factionButtonChecker() + "exhaustBT_cheiranbt",
                    "Exhaust Cheiran Breakthrough",
                    FactionEmojis.cheiran));
        }
        if (player.hasReadyBreakthrough("florzenbt")) {
            endButtons.add(Buttons.green(
                    player.factionButtonChecker() + "useFlorzenBT",
                    "Exhaust Florzen Breakthrough",
                    FactionEmojis.florzen));
        }
        if (SarcosaUnitHandler.canUseNauclisExplore(game, player)) {
            endButtons.add(SarcosaUnitHandler.offerNauclisExplore(player));
        }
        return endButtons;
    }

    public static List<String> getPlayersShipOrders(Player player) {
        List<String> shipOrders = new ArrayList<>();
        for (String relic : player.getRelics()) {
            if (relic.toLowerCase().contains("axisorder")
                    && !player.getExhaustedRelics().contains(relic)) {
                shipOrders.add(relic);
            }
        }
        return shipOrders;
    }

    public static List<String> getPlayersStarCharts(Player player) {
        List<String> starCharts = new ArrayList<>();
        for (String relic : player.getRelics()) {
            if (relic.toLowerCase().contains("starchart")) {
                starCharts.add(relic);
            }
        }
        return starCharts;
    }

    public static void starChartStep0(Player player, List<String> newTileIDs) {
        List<Button> buttons = new ArrayList<>();
        for (String newTileID : newTileIDs) {
            TileModel tile = TileHelper.getTileById(newTileID);
            buttons.add(Buttons.green(player.factionButtonChecker() + "starChartsStep1_" + newTileID, tile.getName()));
        }
        sendToCorrectChannel(player, Msg.of("explore.newSystem.chooseSystem").with("player", nameArg(player)), buttons);
    }

    public static void starChartStep1(Game game, Player player, String newTileID) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            if (tile.isEdgeOfBoard(game)
                    && tile.getPosition().length() > 2
                    && !tile.isFracture()
                    && (game.isDiscordantStarsMode() || FoWHelper.playerHasShipsInSystem(player, tile))) {
                if (game.isAgeOfExplorationMode() && tile.isHomeSystem(game)) {
                    continue;
                }
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "starChartsStep2_" + newTileID + "_" + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)));
            }
        }
        if (buttons.isEmpty()) {
            sendToCorrectChannel(player, Msg.of("explore.newSystem.noLocations").with("player", nameArg(player)));
        } else {
            sendToCorrectChannel(
                    player, Msg.of("explore.newSystem.chooseEdge").with("player", nameArg(player)), buttons);
            DeepAbilityHandler.offerEnergySiphon(player);
        }
    }

    @ButtonHandler("starChartsStep2_")
    public static void starChartStep2(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        deleteMessage(event);
        String newTileID = buttonID.split("_")[1];
        String pos = buttonID.split("_")[2];
        List<String> directlyAdjacentTiles = MapPositionMapper.getAdjacentTilePositions(pos);
        List<String> usedPos = new ArrayList<>();

        List<String> redTilesToPullFrom = new ArrayList<>(List.of(
                // Source:  https://discord.com/channels/943410040369479690/1009507056606249020/1140518249088434217
                //
                // https://cdn.discordapp.com/attachments/1009507056606249020/1140518248794820628/Starmap_Roll_Helper.xlsx

                "39",
                "40",
                "41",
                "42",
                "43",
                "44",
                "45",
                "46",
                "47",
                "48",
                "49",
                "50",
                "67",
                "68",
                "77",
                "78",
                "79",
                "80",
                "113",
                "114",
                "115",
                "116",
                "117",
                "d117",
                "d118",
                "d119",
                "d120",
                "d121",
                "d122",
                "d123"));

        redTilesToPullFrom.removeAll(
                game.getTileMap().values().stream().map(Tile::getTileID).toList());
        String storedPurgedTiles = game.getStoredValue(Constants.PURGED_MAP_TILES);
        if (!storedPurgedTiles.isBlank()) {
            redTilesToPullFrom.removeAll(List.of(storedPurgedTiles.split(",")));
        }
        if (!game.isDiscordantStarsMode() && !game.isUnchartedSpaceStuff()) {
            redTilesToPullFrom.removeAll(redTilesToPullFrom.stream()
                    .filter(tileID -> tileID.contains("d"))
                    .toList());
        }

        if ("unknown".equalsIgnoreCase(newTileID)) {
            DiceHelper.Die d1 = new DiceHelper.Die(5);

            Msg rolled = Msg.of("explore.newSystem.rolled")
                    .with("player", nameArg(player))
                    .with("roll", d1.getResult());
            if (d1.getResult() > 4 || redTilesToPullFrom.isEmpty()) {
                sendToCorrectChannel(player, rolled.with("back", d1.getResult() < 5 ? "blueNoRedLeft" : "blue"));
                List<MiltyDraftTile> unusedBlueTiles = new ArrayList<>(Helper.getUnusedTiles(game).stream()
                        .filter(tile -> tile.getTierList().isBlue())
                        .toList());

                List<MiltyDraftTile> tileToPullFromUnshuffled = new ArrayList<>(unusedBlueTiles);
                Collections.shuffle(unusedBlueTiles, RandomHelper.current());

                if (unusedBlueTiles.isEmpty()) {
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(),
                            Texts.getBean().render(Msg.of("common.gameplay.tiles"), Lang.of(game), game));
                    return;
                }

                List<MessageEmbed> tileEmbeds = new ArrayList<>();
                List<String> ids = new ArrayList<>();

                Tile tile = unusedBlueTiles.getFirst().getTile();
                TileModel tileModel = tile.getTileModel();
                tileEmbeds.add(tileModel.getRepresentationEmbed(false));
                ids.add(tile.getTileID());

                String tileString = String.join(
                        ",",
                        tileToPullFromUnshuffled.stream()
                                .map(t -> t.getTile().getTileID())
                                .toList());
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Msg.of("explore.newSystem.drew")
                                .with("player", nameArg(player))
                                .with("back", "blue")
                                .with("tiles", Arg.raw(tileString)),
                        game);
                event.getMessageChannel()
                        .sendMessageEmbeds(tileEmbeds)
                        .queue(Consumers.nop(), BotLogger::catchRestError);
                newTileID = ids.getFirst();
            } else {
                sendToCorrectChannel(player, rolled.with("back", "red"));

                List<String> tileToPullFromUnshuffled = new ArrayList<>(redTilesToPullFrom);
                Collections.shuffle(redTilesToPullFrom, RandomHelper.current());

                if (redTilesToPullFrom.isEmpty()) {
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(),
                            Texts.getBean().render(Msg.of("common.gameplay.tiles"), Lang.of(game), game));
                    return;
                }

                List<MessageEmbed> tileEmbeds = new ArrayList<>();
                List<String> ids = new ArrayList<>();

                String tileID = redTilesToPullFrom.getFirst();
                ids.add(tileID);
                TileModel tile = TileHelper.getTileById(tileID);
                tileEmbeds.add(tile.getRepresentationEmbed(false));

                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Msg.of("explore.newSystem.drew")
                                .with("player", nameArg(player))
                                .with("back", "red")
                                .with("tiles", Arg.raw(tileToPullFromUnshuffled.toString())),
                        game);

                event.getMessageChannel()
                        .sendMessageEmbeds(tileEmbeds)
                        .queue(Consumers.nop(), BotLogger::catchRestError);

                newTileID = ids.getFirst();
            }
        }

        for (String pos2 : directlyAdjacentTiles) {
            Tile tile = game.getTileByPosition(pos2);
            if (tile != null
                    && tile.isEdgeOfBoard(game)
                    && !pos2.equalsIgnoreCase(pos)
                    && !usedPos.contains(pos2)
                    && !"silver_flame".equals(tile.getTileID())) {
                if (game.isAgeOfExplorationMode() && tile.isHomeSystem(game)) {
                    continue;
                }
                usedPos.add(pos2);
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "starChartsStep3_" + newTileID + "_" + tile.getPosition() + "_"
                                + pos,
                        tile.getRepresentationForButtons(game, player)));
            }

            if (tile == null || "silver_flame".equals(tile.getTileID())) {
                for (String pos3 : MapPositionMapper.getAdjacentTilePositions(pos2)) {
                    Tile tile2 = game.getTileByPosition(pos3);
                    if (tile2 != null
                            && tile2.isEdgeOfBoard(game)
                            && !pos3.equalsIgnoreCase(pos)
                            && !usedPos.contains(pos3)
                            && !"silver_flame".equals(tile2.getTileID())) {
                        if (game.isAgeOfExplorationMode() && tile2.isHomeSystem(game)) {
                            continue;
                        }
                        usedPos.add(pos3);
                        buttons.add(Buttons.green(
                                player.factionButtonChecker() + "starChartsStep3_" + newTileID + "_"
                                        + tile2.getPosition() + "_" + pos,
                                tile2.getRepresentationForButtons(game, player)));
                    }
                }
            }
        }
        sendToCorrectChannel(player, Msg.of("explore.newSystem.chooseSecond").with("player", nameArg(player)), buttons);
    }

    @ButtonHandler("cosmicConStep3_")
    public static void cosmicConStep3(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        deleteMessage(event);
        String newTileID = buttonID.split("_")[1];
        String pos = buttonID.split("_")[2];
        Tile tile = new Tile(newTileID, pos);
        game.setTile(tile);
        sendToCorrectChannel(
                player,
                Msg.of("explore.newSystem.added")
                        .with("player", nameArg(player))
                        .with("system", systemArg(tile, game, player)));
        if (tile.getPlanetUnitHolders().isEmpty()) {
            AddTokenCommand.addToken(event, tile, Constants.FRONTIER, game);
        }
        for (UnitHolder uH : tile.getPlanetUnitHolders()) {
            uH.addToken("token_relictoken.png");
        }
        Player neutral = game.getNeutral();
        switch (newTileID) {
            case "ef1" -> AddUnitService.addUnits(event, tile, game, neutral.getColor(), "2 cv, 2 ff, 2 inf p");
            case "ef2" -> AddUnitService.addUnits(event, tile, game, neutral.getColor(), "fs, 3 ff, 1 mech h");
            case "ef3" -> AddUnitService.addUnits(event, tile, game, neutral.getColor(), "1 dd, 1 inf p");
            case "ef4" -> AddUnitService.addUnits(event, tile, game, neutral.getColor(), "1 dn, 1 ff");
            case "ef7" ->
                AddUnitService.addUnits(
                        event,
                        tile,
                        game,
                        neutral.getColor(),
                        "6 ff, 1 inf n, 1 inf hypnos, 1 inf hecate, 1 sd hecate, 1 sd n");
            case "ef10" -> AddUnitService.addUnits(event, tile, game, neutral.getColor(), "ws, 4 ff, 1 inf m");
            case "ef12" ->
                AddUnitService.addUnits(event, tile, game, neutral.getColor(), "2 cr, 2 ff, 1 inf c, 1 sd c");
            default -> {
                // No neutral units to add for this tile
            }
        }
        if (game.isDangerousWildsMode()) {
            boolean added = false;
            for (UnitHolder uH : tile.getPlanetUnitHolders()) {
                if (getTypeOfPlanet(game, uH.getName()).contains("hazardous")) {
                    int neutralUnitsToAdd = Helper.getPlanetResources(uH.getName(), game);
                    if (neutralUnitsToAdd > 0) {
                        added = true;
                        AddUnitService.addUnits(
                                event, tile, game, neutral.getColor(), neutralUnitsToAdd + " infantry " + uH.getName());
                    }
                }
            }
            if (added) {
                MessageHelper.sendMessageToChannel(
                        game.getMainGameChannel(),
                        Texts.getBean().render(Msg.of("common.gameplay.neutral"), Lang.of(game), game));
            }
        }
    }

    @ButtonHandler("starChartsStep3_")
    public static void starChartStep3(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        deleteMessage(event);
        String newTileID = buttonID.split("_")[1];
        String pos = buttonID.split("_")[2];
        String pos2 = buttonID.split("_")[3];
        List<String> directlyAdjacentTiles = MapPositionMapper.getAdjacentTilePositions(pos);
        List<String> directlyAdjacentTiles2 = MapPositionMapper.getAdjacentTilePositions(pos2);
        String inBoth = "";
        for (String pos3 : directlyAdjacentTiles) {
            Tile tile3 = game.getTileByPosition(pos3);
            if (directlyAdjacentTiles2.contains(pos3) && (tile3 == null || "silver_flame".equals(tile3.getTileID()))) {
                inBoth = pos3;
                break;
            }
        }

        if (inBoth.isEmpty()) {
            sendToCorrectChannel(player, Msg.of("explore.newSystem.notFound").with("player", nameArg(player)));
        } else {
            Tile tile = new Tile(newTileID, inBoth);
            game.setTile(tile);
            sendToCorrectChannel(
                    player,
                    Msg.of("explore.newSystem.added")
                            .with("player", nameArg(player))
                            .with("system", systemArg(tile, game, player)));
            if (tile.getPlanetUnitHolders().isEmpty()) {
                AddTokenCommand.addToken(event, tile, Constants.FRONTIER, game);
            }
            if (game.isDangerousWildsMode()) {
                Player neutral = game.getNeutral();
                boolean added = false;
                for (UnitHolder uH : tile.getPlanetUnitHolders()) {
                    if (getTypeOfPlanet(game, uH.getName()).contains("hazardous")) {
                        int neutralUnitsToAdd = Helper.getPlanetResources(uH.getName(), game);
                        if (neutralUnitsToAdd > 0) {
                            added = true;
                            AddUnitService.addUnits(
                                    event,
                                    tile,
                                    game,
                                    neutral.getColor(),
                                    neutralUnitsToAdd + " infantry " + uH.getName());
                        }
                    }
                }
                if (added) {
                    MessageHelper.sendMessageToChannel(
                            game.getMainGameChannel(),
                            Texts.getBean().render(Msg.of("common.gameplay.neutral"), Lang.of(game), game));
                }
            }
        }
    }

    @ButtonHandler("confirmSecondAction")
    public static void confirmSecondAction(ButtonInteractionEvent event, Game game, Player player) {
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        Msg anotherAction =
                Msg.of("turn.secondAction.taking").with("player", Arg.player(player, Arg.PlayerForm.REPRESENTATION));
        sendToCorrectChannel(
                player, anotherAction, StartTurnService.getStartOfTurnButtons(player, game, true, event, true));

        if (!player.hasTech("fl")
                && !player.hasTech("absol_fl")
                && !player.hasPlanet("thundersedge")
                && !game.playerHasLeaderUnlockedOrAlliance(player, "kelerescommander")
                && !player.hasAbility("arrow_of_time")
                && !TyrisLeaderHandler.isHeroActiveThisRound(game, player)) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event,
                    Msg.of("turn.secondAction.warning")
                            .with("player", Arg.player(player, Arg.PlayerForm.REPRESENTATION)),
                    game);
        }
        GMService.logPlayerActivity(game, player, render(anotherAction, SupportedLanguage.EN, game));
    }

    @ButtonHandler("healCoatl")
    public static void healCoatl(ButtonInteractionEvent event, Game game, Player player) {
        deleteButtonAndDeleteMessageIfEmpty(event);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(), "# " + player.getRepresentation() + " healed the Coatl!");
        String message2 = player.getRepresentationUnfogged()
                + ", please choose the planets you wish to exhaust to spend " + MiscEmojis.Resources_6 + ".";
        List<Button> buttons = getExhaustButtonsWithTG(game, player, "res");
        Button doneExhausting = Buttons.DONE_EXHAUSTING_PLANETS_DELETE_BUTTONS;
        buttons.add(doneExhausting);

        Tile tile = getTileWithCoatl(game);
        tile.removeToken("token_custc1.png", "space");
        tile.addToken("token_custvpc1.png", "space");
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message2, buttons);
    }

    @ButtonHandler("addToken_")
    public static void addTokenToTile(ButtonInteractionEvent event, Game game, String buttonID) {
        // addtoken_(tokenname)_(pos)(_planet)?(_stay)?
        String regex = "addToken_" + RegexHelper.tokenRegex() + "_" + RegexHelper.posRegex(game)
                + RegexHelper.optional("_" + RegexHelper.unitHolderRegex(game, "planet"))
                + RegexHelper.optional("_stay");
        Matcher matcher = Pattern.compile(regex).matcher(buttonID);
        if (matcher.matches()) {
            String token = matcher.group("token");
            String pos = matcher.group("pos");
            String planet = matcher.group("planet");

            Tile tile = game.getTileByPosition(pos);
            if (planet == null) {
                AddTokenCommand.addToken(event, tile, token, game);
            } else {
                tile.addToken(token, planet);
            }

            if (!buttonID.endsWith("_stay")) {
                deleteMessage(event);
            } else {
                deleteButtonAndDeleteMessageIfEmpty(event);
            }
        }
    }

    public static void checkForPrePassing(Game game, Player player) {
        game.setStoredValue("Pre Pass " + player.getFaction(), "");
        boolean hadAnyUnplayedSCs = false;
        for (Integer SC : player.getSCs()) {
            if (!game.getPlayedSCs().contains(SC)) {
                hadAnyUnplayedSCs = true;
            }
        }
        if (player.getTacticalCC() == 0 && !hadAnyUnplayedSCs && !player.isPassed()) {
            SupportedLanguage lang = Lang.of(player);
            List<Button> scButtons = new ArrayList<>();
            scButtons.add(Buttons.green(
                    "resolvePreassignment_Pre Pass " + player.getFaction(),
                    Msg.of("cardsinfo.passOnNextTurn.button"),
                    lang));
            scButtons.add(Buttons.declineDeleteButtons(lang));
            sendToCardsInfo(
                    player,
                    Msg.of("turn.prePass.offer").with("player", Arg.player(player, Arg.PlayerForm.REPRESENTATION)),
                    scButtons);
        }
    }

    public static int getKyroHeroSC(Game game) {
        if (game.getStoredValue("kyroHeroSC").isEmpty()) {
            return 1000;
        } else {
            return Integer.parseInt(game.getStoredValue("kyroHeroSC"));
        }
    }

    public static List<Button> getPossibleRings(Player player, Game game) {
        String factionChecker = player.factionButtonChecker();
        List<Button> ringButtons = new ArrayList<>();
        Set<String> visibleFOWPositions =
                FOWPlusService.blindActivationActive(game) ? FoWHelper.getTilePositionsToShow(game, player) : null;
        Tile centerTile = game.getTileByPosition("000");
        if (game.getStoredValue("borrowedAuthorityColor").isEmpty()
                && centerTile != null
                && FOWPlusService.canActivatePosition("000", player, game, visibleFOWPositions)) {
            if (!CommandCounterHelper.hasCC(player, centerTile) || game.isWarfareAction() || game.isL1Hero()) {
                Button rex = Buttons.green(
                        factionChecker + "ringTile_000",
                        centerTile.getRepresentationForButtons(game, player),
                        centerTile.getTileEmoji(player));
                ringButtons.add(rex);
            }
        }
        int rings = game.getRingCount();
        for (Tile tile : CheckUnitContainmentService.getTilesContainingPlayersUnits(game, player, UnitType.Spacedock)) {
            if (!canActivateTile(game, player, tile, visibleFOWPositions)) continue;
            ringButtons.add(Buttons.green(
                    factionChecker + "ringTile_" + tile.getPosition(),
                    tile.getRepresentationForButtons(game, player),
                    UnitEmojis.spacedock));
        }
        boolean smartPicker = SystemPickerService.isEnabled(game);
        for (int x = 1; x < rings + 1 && !smartPicker; x++) {
            Button ringX = Buttons.green(factionChecker + RingButtonIds.numberedRingId(x), "Ring #" + x);
            ringButtons.add(ringX);
        }
        String cornerStr = "Corners";
        if (game.getTileByPosition("frac1") != null) cornerStr += " & Fracture";
        Button corners = Buttons.green(factionChecker + "ring_corners", cornerStr);
        ringButtons.add(corners);
        if (FOWPlusService.blindActivationActive(game)) {
            FOWPlusService.filterRingButtons(ringButtons, player, game, visibleFOWPositions);
        }
        if (smartPicker) {
            SystemPickerService.dropUnknownSystems(ringButtons, player, game);
            SystemPickerService.addFirstStep(ringButtons, player, game);
        }
        if (FOWPlusService.blindActivationActive(game) || SystemPickerService.isSegmented(game)) {
            ringButtons.add(Buttons.red(factionChecker + "blindTileSelection~MDL", "Blind Tile"));
        }
        return ringButtons;
    }

    public static boolean canActivateTile(Game game, Player player, Tile tile) {
        return canActivateTile(game, player, tile, null);
    }

    public static boolean canActivateTile(Game game, Player player, Tile tile, @Nullable Set<String> visiblePositions) {
        if (tile == null || (tile.getTileModel() != null && tile.getTileModel().isHyperlane())) return false;
        if (game.isNaaluAgent() && tile.isHomeSystem(game)) return false;
        if (!FOWPlusService.canActivatePosition(tile.getPosition(), player, game, visiblePositions)) return false;
        if ("silver_flame".equalsIgnoreCase(tile.getTileID())) return false;
        if (game.isMonumentsMode()) {
            if (game.getRealPlayers().stream()
                    .anyMatch(monumentOwner -> monumentOwner != player
                            && MonumentsService.isMonumentOnBoard(game, monumentOwner, "rhodun_monumentback")
                            && tile == MonumentsService.getMonumentTile(game, monumentOwner, "rhodun_monumentback")
                            && game.getTileMap().values().stream()
                                    .anyMatch(fractureTile ->
                                            fractureTile.isFracture() && fractureTile.containsPlayersUnits(player)))) {
                return false;
            }
        }
        if (TransitRiderLLButtonHandler.isActive(game, player)
                && !getOtherPlayersWithUnitsInTheSystem(player, game, tile).isEmpty()
                && (!game.isFowMode()
                        || (visiblePositions != null
                                        ? visiblePositions
                                        : FoWHelper.getTilePositionsToShow(game, player))
                                .contains(tile.getPosition()))) {
            return false;
        }
        String borrowedAuthorityColor = game.getStoredValue("borrowedAuthorityColor");
        if (!borrowedAuthorityColor.isEmpty()
                && (tile.isHomeSystem(game)
                        || tile.isMecatol(game)
                        || FoWHelper.otherPlayersHaveUnitsInSystem(player, tile, game)
                        || CommandCounterHelper.hasCC(null, borrowedAuthorityColor, tile))) {
            return false;
        }
        if (tile.isAsteroidField()) {
            for (Player p2 : game.getRealPlayers()) {
                if ((p2.hasTech("cm") || p2.hasTech("tf-nomadic"))
                        && p2 != player
                        && FoWHelper.playerHasActualShipsInSystem(p2, tile)) {
                    return false;
                }
            }
        }
        if (game.isWarfareAction()) return true;

        return !CommandCounterHelper.hasCC(null, player.getColor(), tile) || game.isL1Hero();
    }

    public static List<Button> getTileInARing(Player player, Game game, String buttonID) {
        return getTileInARing(player, game, buttonID, null);
    }

    public static List<Button> getTileInARing(
            Player player, Game game, String buttonID, @Nullable Set<String> visiblePositions) {
        String factionChecker = player.factionButtonChecker();
        List<Button> ringButtons = new ArrayList<>();
        String ringNum = buttonID.replace("ring_", "");

        if ("corners".equalsIgnoreCase(ringNum)) {
            List<String> cornerPositions = new ArrayList<>(List.of("tl", "tr", "bl", "br"));
            game.getTileMap().keySet().stream()
                    .filter(position -> position.startsWith("frac"))
                    .sorted()
                    .forEach(cornerPositions::add);
            for (String pos : cornerPositions) {
                Tile t = game.getTileByPosition(pos);
                if (canActivateTile(game, player, t, visiblePositions)) {
                    Button corners = Buttons.green(
                            factionChecker + "ringTile_" + pos,
                            t.getRepresentationForButtons(game, player),
                            t.getTileEmoji(player));
                    ringButtons.add(corners);
                }
            }
        } else {
            int ringN;
            if (ringNum.contains("_")) {
                ringN = Integer.parseInt(ringNum.substring(0, ringNum.indexOf('_')));
            } else {
                ringN = Integer.parseInt(ringNum);
            }
            int totalTiles = ringN * 6;
            if (ringNum.contains("_")) {
                String side = ringNum.substring(ringNum.lastIndexOf('_') + 1);
                if ("left".equalsIgnoreCase(side)) {
                    for (int x = totalTiles / 2; x < totalTiles + 1; x++) {
                        String pos = ringN + "" + x;
                        Tile tile = game.getTileByPosition(pos);
                        if (canActivateTile(game, player, tile, visiblePositions)) {
                            String id = factionChecker + "ringTile_" + pos;
                            String label = tile.getRepresentationForButtons(game, player);
                            ringButtons.add(Buttons.green(id, label, tile.getTileEmoji(player)));
                        }
                    }
                    String pos = ringN + "01";
                    Tile tile = game.getTileByPosition(pos);
                    if (canActivateTile(game, player, tile, visiblePositions)) {
                        String id = factionChecker + "ringTile_" + pos;
                        String label = tile.getRepresentationForButtons(game, player);
                        ringButtons.add(Buttons.green(id, label, tile.getTileEmoji(player)));
                    }
                } else {
                    for (int x = 1; x < (totalTiles / 2) + 1; x++) {
                        String pos = ringN + "" + x;
                        if (x < 10) {
                            pos = ringN + "0" + x;
                        }
                        Tile tile = game.getTileByPosition(pos);
                        if (canActivateTile(game, player, tile, visiblePositions)) {
                            String id = factionChecker + "ringTile_" + pos;
                            String label = tile.getRepresentationForButtons(game, player);
                            ringButtons.add(Buttons.green(id, label, tile.getTileEmoji(player)));
                        }
                    }
                }
            } else {
                if (ringN < 5) {
                    for (int x = 1; x < totalTiles + 1; x++) {
                        String pos = ringN + "" + x;
                        if (x < 10) {
                            pos = ringN + "0" + x;
                        }
                        Tile tile = game.getTileByPosition(pos);
                        if (canActivateTile(game, player, tile, visiblePositions)) {
                            String id = factionChecker + "ringTile_" + pos;
                            String label = tile.getRepresentationForButtons(game, player);
                            ringButtons.add(Buttons.green(id, label, tile.getTileEmoji(player)));
                        }
                    }
                } else {
                    ringButtons.add(Buttons.green(
                            factionChecker + "ring_" + ringN + "_left",
                            Msg.of("common.browse.left.button"),
                            Lang.of(game)));
                    ringButtons.add(Buttons.green(
                            factionChecker + "ring_" + ringN + "_right",
                            Msg.of("common.browse.right.button"),
                            Lang.of(game)));
                }
            }
        }
        ringButtons.add(Buttons.red(
                DifferentDestinationIds.FROM_RING_PICKER, Msg.of("common.browse.ring.button"), Lang.of(game)));
        ringButtons.add(Buttons.red("resetTacticalMovement", Msg.of("common.browse.reset.button"), Lang.of(game)));
        return ringButtons;
    }

    public static int getNumberOfUnitUpgrades(Player player) {
        int count = 0;
        List<String> types = new ArrayList<>();
        for (String tech : player.getTechs()) {
            TechnologyModel techM = Mapper.getTech(tech);
            if (techM.isUnitUpgrade()) {
                if (!types.contains(techM.getBaseUpgrade().orElse("bleh"))) {
                    count++;
                    types.add(tech);
                }
            }
        }
        for (String unitID : player.getUnitsOwned()) {
            UnitModel unit = Mapper.getUnit(unitID);
            if (unit != null && unit.getSource().isTwilightFallish() && unit.getIsUpgrade()) {
                count++;
            }
        }
        count += VeiledHeartService.countVeiledCards(VeiledHeartService.VeiledCardType.UNIT, player);
        return count;
    }

    public static int getNumberOfNonUnitUpgrades(Player player) {
        int count = 0;
        for (String tech : player.getTechs()) {
            TechnologyModel techM = Mapper.getTech(tech);
            if (!techM.isUnitUpgrade()) {
                count++;
            }
        }
        return count;
    }

    public static int getNumberOfCertainTypeOfTech(Player player, TechnologyType type) {
        int count = 0;
        for (String tech : player.getTechs()) {
            TechnologyModel techM = Mapper.getTech(tech);
            if (techM == null) {
                continue;
            }
            if (player.getSingularityTechs().contains(tech)) {
                continue;
            }
            if (techM.getTypes().contains(type)) {
                count += player.getGame().playerHasLeaderUnlockedOrAlliance(player, "revenantvanguardcommander")
                                && techM.getRequirements().isEmpty()
                        ? 2
                        : 1;
            }
        }
        return count;
    }

    public static void exploreDET(Player player, Game game, ButtonInteractionEvent event) {

        Tile tile = game.getTileByPosition(game.getActiveSystem());

        if (!tile.isHomeSystem(game) && player.hasUnlockedBreakthrough("lizhobt")) {
            List<Button> buttons = new ArrayList<>();
            for (Planet planet : tile.getPlanetUnitHolders()) {
                if (FoWHelper.otherPlayersHaveUnitsOnPlanet(player, planet)) {
                    buttons.add(Buttons.green(
                            "lizhoBtStep1_" + planet.getName(),
                            "Coexist On " + Helper.getPlanetRepresentation(planet.getName(), game)));
                }
            }
            if (!buttons.isEmpty()) {
                buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentation()
                                + ", you may use _Professional Intrigue_ to move 1 infantry on the game board into coexistence on one of the planets in the active system.",
                        buttons);
            }
        }
        if (game.isOrdinianC1Mode()) {
            Tile cTile = getTileWithCoatl(game);
            Player cControler = getPlayerWhoControlsCoatl(game);
            int coatlControlID = game.revealedIndex(CustomObjective.COATL_CONTROL);
            int coatlHSID = game.revealedIndex(CustomObjective.COATL_HS);
            boolean scored;
            for (Player p2 : game.getRealPlayers()) {
                if (p2.getHomeSystemTile() == cTile) {
                    scored = game.scorePublicObjective(p2.getUserID(), coatlHSID);
                    if (scored) {
                        MessageHelper.sendMessageToChannel(
                                p2.getCorrectChannel(),
                                p2.getRepresentation()
                                        + " has gained 1 victory point for having the Coatl in their home system.");
                        Helper.checkEndGame(game, p2);
                    }
                } else {
                    scored = game.unscorePublicObjective(p2.getUserID(), coatlHSID);
                    if (scored) {
                        MessageHelper.sendMessageToChannel(
                                p2.getCorrectChannel(),
                                p2.getRepresentation()
                                        + " has lost 1 victory point for no longer having the Coatl in their home system.");
                    }
                }
                if (isCoatlHealed(game)) {
                    if (p2.getFaction().equalsIgnoreCase(cControler.getFaction())) {
                        scored = game.scorePublicObjective(p2.getUserID(), coatlControlID);
                        if (scored) {
                            MessageHelper.sendMessageToChannel(
                                    p2.getCorrectChannel(),
                                    p2.getRepresentation()
                                            + " has gained 1 victory point for controlling the healed Coatl.");
                            Helper.checkEndGame(game, p2);
                        }
                    } else {
                        scored = game.unscorePublicObjective(p2.getUserID(), coatlControlID);
                        if (scored) {
                            MessageHelper.sendMessageToChannel(
                                    p2.getCorrectChannel(),
                                    p2.getRepresentation()
                                            + " has lost 1 victory point for no longer controlling the healed Coatl.");
                        }
                    }
                }
            }
        }
        if (player.hasAbility("reclamation")) {
            for (Planet uH : tile.getPlanetUnitHolders()) {
                if (game.mecatols().contains(uH.getName())
                        && game.getStoredValue("planetsTakenThisRound").contains(uH.getName())) {
                    AddUnitService.addUnits(event, tile, game, player.getColor(), "sd mr, pds mr");
                    sendToCorrectChannel(
                            player, Msg.of("tactical.reclamation.mecatol").with("player", unfoggedArg(player)));
                    CommanderUnlockCheckService.checkPlayer(player, "titans", "saar", "rohdhna", "cheiran", "celdauri");
                    int randomJokeChance = RandomHelper.current().nextInt(1, 6);
                    if (randomJokeChance == 5) {
                        randomJokeChance = RandomHelper.current().nextInt(1, 3);
                        File audioFile =
                                ResourceHelper.getFile("voices/winnu/", "reclmation" + randomJokeChance + ".mp3");
                        if (audioFile.exists()) {
                            MessageHelper.sendFileToChannel(player.getCorrectChannel(), audioFile);
                        }
                    }
                } else {
                    if (game.isTwilightsFallMode()
                            && uH.isLegendary()
                            && game.getStoredValue("planetsTakenThisRound").contains(uH.getName())) {
                        AddUnitService.addUnits(
                                event, tile, game, player.getColor(), "sd " + uH.getName() + ", pds " + uH.getName());
                        sendToCorrectChannel(
                                player, Msg.of("tactical.reclamation.legendary").with("player", unfoggedArg(player)));
                    }
                }
            }
        }
        if (!game.getStoredValue("hiredGunsInPlay").isEmpty()) {
            Player nokar = game.getPlayerFromColorOrFaction(
                    game.getStoredValue("hiredGunsInPlay").split("_")[0]);
            Player activePlay = game.getPlayerFromColorOrFaction(
                    game.getStoredValue("hiredGunsInPlay").split("_")[1]);
            if (activePlay == player && nokar != null) {
                game.removeStoredValue("hiredGunsInPlay");
                UnitHolder space = tile.getSpaceUnitHolder();
                for (UnitKey key : space.getUnitKeys()) {
                    if (nokar.unitBelongsToPlayer(key)
                            && nokar.getUnitFromUnitKey(key).getIsShip()) {
                        int amt = space.getUnitCount(key);
                        RemoveUnitService.removeUnit(event, tile, game, nokar, space, key.unitType(), amt);
                        AddUnitService.addUnits(event, tile, game, player.getColor(), amt + " " + key.asyncID());
                    }
                }
                String msg = player.getRepresentationUnfogged() + ", all of the units sold to you by "
                        + nokar.getFactionEmoji()
                        + " that remained in the active system were converted into your ships.";
                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
            }
        }
        if (doesPlayerHaveFSHere("lanefir_flagship", player, tile)) {
            List<Button> button2 = scanlinkResolution(player, tile, game);
            if (!button2.isEmpty()) {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("common.gameplay.dusk").with("player", player.getRepresentation()),
                                        Lang.of(game),
                                        game));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        Texts.getBean().render(Msg.of("common.gameplay.explore"), Lang.of(game), game),
                        button2);
            }
        }
        if (player.hasAbility("secret_maps")) {
            String msg = player.getRepresentation()
                    + ", you may use your **Secret Maps** ability to explore a planet with a PRODUCTION unit that you did not explore this turn.";
            List<Button> buttons = new ArrayList<>();
            for (Planet planetUnit : tile.getPlanetUnitHolders()) {
                Planet planetReal = planetUnit;
                String planet = planetReal.getName();
                if (isNotBlank(planetReal.getOriginalPlanetType())
                        && player.getPlanetsAllianceMode().contains(planet)
                        && Helper.getProductionValueOfUnitHolder(player, game, tile, planetUnit) > 0
                        && !game.getStoredValue(player.getFaction() + "planetsExplored")
                                .contains(planetUnit.getName() + "*")) {
                    List<Button> planetButtons = getPlanetExplorationButtons(game, planetReal, player);
                    buttons.addAll(planetButtons);
                }
            }
            if (!buttons.isEmpty()) {
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
            }
        }
        ObsidianPromissoryHandler.offerPassAtEndOfTacticalAction(player);
        if ((player.hasUnit("winnu_mech") || player.hasUnit("tk-antiquarian")) && !isLawInPlay(game, "articles_war")) {
            for (UnitHolder uH : tile.getPlanetUnitHolders()) {
                int mechCount = uH.getUnitCount(UnitType.Mech, player.getColor());
                if (mechCount > 0
                        && game.getStoredValue("planetsTakenThisRound").contains(uH.getName())) {
                    String planet = uH.getName();
                    SupportedLanguage lang = Lang.forCorrectChannel(player);
                    List<Button> buttons = new ArrayList<>();
                    buttons.add(Buttons.green(
                            "winnuStructure_sd_" + planet,
                            Msg.of("tactical.production.placeSpaceDockOn.button")
                                    .with("planet", planetArg(planet, game)),
                            lang,
                            UnitEmojis.spacedock));
                    buttons.add(Buttons.green(
                            "winnuStructure_pds_" + planet,
                            Msg.of("tactical.reclaimer.placePds.button").with("planet", planetArg(planet, game)),
                            lang,
                            UnitEmojis.pds));
                    buttons.add(Buttons.deleteButtons(lang));
                    sendToCorrectChannel(
                            player,
                            Msg.of("tactical.reclaimer.placeStructures")
                                    .with("player", unfoggedArg(player))
                                    .with("count", mechCount),
                            buttons);
                }
            }
        }
        if (player.hasUnit("kalora_mech")) {
            KaloraUnitHandler.offerMechButtons(player, game, tile);
        }
        if (player.hasUnexhaustedLeader("sardakkagent")
                && ButtonHelperAgents.getSardakkAgentButtons(game, player).size() > 0) {
            List<Button> buttons = new ArrayList<>();
            buttons.addAll(ButtonHelperAgents.getSardakkAgentButtons(game, player));
            buttons.add(Buttons.declineDeleteButtons(Lang.forCorrectChannel(player)));
            sendToCorrectChannel(
                    player, Msg.of("tactical.sardakkAgent.offer").with("player", unfoggedArg(player)), buttons);
        }
        if (player.hasUnit("qhet_mech") && !isLawInPlay(game, "articles_war")) {
            for (UnitHolder uH : tile.getPlanetUnitHolders()) {
                if (game.getStoredValue("planetsTakenThisRound").contains(uH.getName())) {
                    String planet = uH.getName();

                    for (int x = 0; x < uH.getUnitCount(UnitType.Mech, player.getColor()); x++) {
                        List<Button> buttons = new ArrayList<>();
                        buttons.add(Buttons.green(
                                "qhetMechProduce_" + planet,
                                "Produce 2 infantry on " + Helper.getPlanetRepresentation(planet, game),
                                UnitEmojis.infantry));
                        buttons.add(Buttons.DELETE_BUTTONS);
                        MessageHelper.sendMessageToChannelWithButtons(
                                player.getCorrectChannel(),
                                player.getRepresentationUnfogged()
                                        + ", please choose if you wish to produce 2 infantry following the death of a Basilisk.",
                                buttons);
                    }
                }
            }
        }
        if (player.hasUnit("kollecc_mech") && !isLawInPlay(game, "articles_war")) {
            for (UnitHolder uH : tile.getPlanetUnitHolders()) {
                if (uH.getUnitCount(UnitType.Mech, player.getColor()) > 0) {
                    List<Button> buttons = new ArrayList<>();
                    String planet = uH.getName();
                    buttons.add(Buttons.green(
                            "kolleccMechCapture_" + planet + "_mech",
                            "Capture 1 Mech on " + Helper.getPlanetRepresentation(planet, game),
                            UnitEmojis.mech));
                    if (uH.getUnitCount(UnitType.Infantry, player.getColor()) > 0) {
                        buttons.add(Buttons.green(
                                "kolleccMechCapture_" + planet + "_infantry",
                                "Capture 1 Infantry on " + Helper.getPlanetRepresentation(planet, game),
                                UnitEmojis.infantry));
                    }
                    Button tgButton = Buttons.DELETE_BUTTONS;
                    buttons.add(tgButton);
                    MessageHelper.sendMessageToChannelWithButtons(
                            player.getCorrectChannel(),
                            player.getRepresentationUnfogged()
                                    + ", use buttons to resolve capturing up to 2 ground forces on each planet with your mechs.",
                            buttons);
                }
            }
        }
        if (!FoWHelper.playerHasShipsInSystem(player, tile)) {
            return;
        }
        boolean hasFrontierToken =
                tile.getUnitHolders().get("space").getTokenList().contains(Mapper.getTokenID(Constants.FRONTIER));
        if ((player.hasTech("det") || game.isCptiExploreMode() || player.hasTech("antimatter"))
                && (hasFrontierToken || MonumentsService.treatsSystemAsGhotiAnchorpointFrontier(game, player, tile))) {
            resolveFullFrontierExplore(game, player, tile, event);
            if (player.hasAbility("phantom_energy")) {
                TyrisAbilityHandler.postPhantomEnergyButtons(game, player, tile);
            }
        }
    }

    public static void resolveFullFrontierExplore(
            Game game, Player player, Tile tile, GenericInteractionCreateEvent event) {
        if (XyrixPromissoryHandler.offerAdditionalFrontierExplore(event, game, player, tile)) {
            return;
        } else if (player.hasAbility("voidsailors")) {
            String cardID1 = game.drawExplore(Constants.FRONTIER);
            String cardID2 = game.drawExplore(Constants.FRONTIER);
            ExploreModel card1 = Mapper.getExplore(cardID1);
            ExploreModel card2 = Mapper.getExplore(cardID2);
            String name1 = card1.getName();
            String name2 = card2.getName();
            Button resolveExplore1 = Buttons.green(
                    "resFrontier_" + cardID1 + "_" + tile.getPosition() + "_" + cardID2,
                    Msg.of("common.gameplay.choose.button").with("card", name1),
                    Lang.of(game));
            Button resolveExplore2 = Buttons.green(
                    "resFrontier_" + cardID2 + "_" + tile.getPosition() + "_" + cardID1,
                    Msg.of("common.gameplay.choose.button").with("card", name2),
                    Lang.of(game));
            List<Button> buttons = List.of(resolveExplore1, resolveExplore2);
            // code to draw 2 explores and get their names
            // Send Buttons to decide which one to explore
            String message = Texts.getBean()
                    .render(
                            Msg.of("common.gameplay.decide").with("player", player.getRepresentationUnfogged()),
                            Lang.of(game),
                            game);

            if (!game.isFowMode() && event.getChannel() != game.getActionsChannel()) {

                String pF = player.getFactionEmoji();
                MessageHelper.sendMessageToChannel(
                        game.getActionsChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("common.gameplay.sailors")
                                                .with("player", pF)
                                                .with("first", name1)
                                                .with("second", name2)
                                                .with("system", tile.getRepresentation()),
                                        Lang.of(game),
                                        game));

            } else {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("common.gameplay.found")
                                                .with("first", name1)
                                                .with("second", name2)
                                                .with("system", tile.getRepresentation()),
                                        Lang.of(game),
                                        game));
            }
            MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);

            String msg2 = Texts.getBean().render(Msg.of("common.gameplay.abilities"), Lang.of(game), game);
            msg2 += name1 + ": " + card1.getText() + "\n";
            msg2 += name2 + ": " + card2.getText() + "\n";
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg2);
        } else if (LanefirAgent.canRedraw(player)) {
            String cardID = game.drawExplore(Constants.FRONTIER);
            ExploreModel card = Mapper.getExplore(cardID);
            String name1 = card.getName();
            List<Button> buttons = LanefirAgent.frontierButtons(player, cardID, tile);
            String message = LanefirAgent.offerMessage(game, player);
            if (!game.isFowMode() && event.getChannel() != game.getActionsChannel()) {
                String pF = player.getFactionEmoji();
                MessageHelper.sendMessageToChannel(
                        game.getActionsChannel(), pF + " found a " + name1 + " in " + tile.getRepresentation() + ".");
            } else {
                String pF = player.getFactionEmoji();
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        pF + "Found a " + name1 + " and in " + tile.getRepresentation() + ".");
            }
            MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
            String msg2 = "As a reminder of the text, the card reads as: \n";
            msg2 += name1 + ": " + card.getText() + "\n";
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg2);
        } else {
            ExploreService.expFront(event, tile, game, player);
        }

        if (player.hasAbility("migrant_fleet")) {
            String msg3 = player.getRepresentation()
                    + " after you resolve the frontier exploration, you may use your **Migrant Explorers** ability to explore a planet you control in an adjacent system.";
            List<Button> buttons = new ArrayList<>();
            for (String pos : FoWHelper.getAdjacentTilesAndNotThisTile(game, tile.getPosition(), player, false)) {
                Tile tile2 = game.getTileByPosition(pos);
                for (Planet uH : tile2.getPlanetUnitHolders()) {
                    String planet = uH.getName();
                    if (isNotBlank(uH.getOriginalPlanetType())
                            && player.getPlanetsAllianceMode().contains(planet)) {
                        List<Button> planetButtons = getPlanetExplorationButtons(game, uH, player);
                        buttons.addAll(planetButtons);
                    }
                }
            }
            if (!buttons.isEmpty()) {
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg3, buttons);
            }
        }
    }

    @ButtonHandler("sendTradeHolder_")
    public static void sendTradeHolderSomething(
            Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        String tgOrDebt = buttonID.split("_")[1];
        Player tradeHolder = null;
        for (Player p2 : game.getRealPlayers()) {
            if (p2.getSCs().contains(5)) {
                tradeHolder = p2;
                break;
            }
        }
        if (buttonID.split("_").length > 2) {
            tradeHolder = game.getPlayerFromColorOrFaction(buttonID.split("_")[2]);
        }
        if (tradeHolder == null) {
            BotLogger.warning(
                    new LogOrigin(event, player), "`ButtonHelper.sendTradeHolderSomething` tradeHolder was **null**");
            return;
        }
        Msg msg;
        if ("tg".equalsIgnoreCase(tgOrDebt)) {
            TransactionHelper.checkTransactionLegality(game, player, tradeHolder);
            if (player.getTg() > 0) {
                tradeHolder.setTg(tradeHolder.getTg() + 1);
                player.setTg(player.getTg() - 1);
            } else {
                MessageHelper.sendMessageToEventChannel(
                        event, Msg.of("scs.trade.sendHolder.noTradeGoods").with("player", unfoggedArg(player)), game);
                return;
            }
            msg = Msg.of("scs.trade.sendHolder.tradeGood");
        } else {
            SendDebtService.sendDebt(player, tradeHolder, 1);
            msg = Msg.of("scs.trade.sendHolder.debt");
        }
        MessageHelper.sendMessageToEventChannel(
                event, msg.with("player", nameArg(player)).with("holder", nameArg(tradeHolder)), game);
        CommanderUnlockCheckService.checkPlayer(tradeHolder, "hacan");
    }

    public static boolean doesPlanetHaveAttachmentTechSkip(Tile tile, String planet) {
        UnitHolder unitHolder = tile.getUnitHolders().get(planet);
        return unitHolder.getTokenList().contains(Mapper.getAttachmentImagePath(Constants.WARFARE))
                || unitHolder.getTokenList().contains(Mapper.getAttachmentImagePath(Constants.CYBERNETIC))
                || unitHolder.getTokenList().contains(Mapper.getAttachmentImagePath(Constants.BIOTIC))
                || unitHolder.getTokenList().contains(Mapper.getAttachmentImagePath("encryptionkey"))
                || unitHolder.getTokenList().contains(Mapper.getAttachmentImagePath(Constants.PROPULSION));
    }

    // "tfawaken_"
    @ButtonHandler("tfawaken_")
    public static void resolveTFAwaken(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String pos = buttonID.split("_")[1];
        String planetName = buttonID.split("_")[2];
        RemoveUnitService.removeUnits(
                event, game.getTileByPosition(pos), game, player.getColor(), "1 infantry " + planetName);
        AddUnitService.addUnits(event, game.getTileByPosition(pos), game, player.getColor(), "1 pds " + planetName);
        Msg successMessage = Msg.of("tactical.awaken.replaced")
                .with("player", emojiArg(player))
                .with("infantry", Arg.emoji(UnitEmojis.infantry))
                .with("planet", planetArg(planetName, game));
        sendToCorrectChannel(player, successMessage);
        deleteMessage(event);
    }

    @ButtonHandler("absolsdn_")
    public static void resolveAbsolScanlink(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        if (buttonID.contains("Decline")) {
            String drawColor = buttonID.split("_")[2];
            String cardID = buttonID.split("_")[3];
            String planetName = buttonID.split("_")[4];
            Tile tile = game.getTileFromPlanet(planetName);
            if (tile == null) return;
            String messageText = Texts.getBean()
                    .render(
                            Msg.of("common.gameplay.explored")
                                    .with("player", player.getRepresentation())
                                    .with("trait", ExploreEmojis.getTraitEmoji(drawColor))
                                    .with(
                                            "planet",
                                            Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence(
                                                    planetName, game))
                                    .with("tile", tile.getPosition()),
                            Lang.of(game),
                            game);
            ExploreService.resolveExplore(event, cardID, tile, planetName, messageText, player, game);
            if (game.playerHasLeaderUnlockedOrAlliance(player, "florzencommander")
                    && game.getPhaseOfGame().contains("agenda")) {
                PlanetService.refreshPlanet(player, planetName);
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Texts.getBean().render(Msg.of("common.gameplay.florzen"), Lang.of(game), game));
                if (!game.isFowMode()) AgendaHelper.listVoteCount(game, game.getMainGameChannel());
            }
            if (game.playerHasLeaderUnlockedOrAlliance(player, "lanefircommander")) {
                UnitKey infKey = Mapper.getUnitKey("gf", player.getColor());
                tile.getUnitHolders().get(planetName).addUnit(infKey, 1);
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Texts.getBean().render(Msg.of("common.gameplay.lanefir"), Lang.of(game), game));
            }
            if (player.hasTech("dslaner")) {
                player.setAtsCount(player.getAtsCount() + 1);
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(), player.getRepresentation() + " put 1 commodity on _ATS Armaments_.");
            }
        } else {
            int oldTg = player.getTg();
            player.setTg(oldTg + 1);
            ButtonHelperAbilities.pillageCheck(player, game);
            ButtonHelperAgents.resolveArtunoCheck(player, 1);
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentation()
                            + " used _Scanlink Drone Network_ to decline exploration and gained 1 trade good (trade goods went from "
                            + oldTg + "->" + player.getTg() + ").");
            String planetID = buttonID.split("_")[2];
            if (player.hasAbility("awaken")
                    && !game.getAllPlanetsWithSleeperTokens().contains(planetID)
                    && player.getPlanets().contains(planetID)
                    && !game.isTwilightsFallMode()) {
                Button placeSleeper = Buttons.green(
                        "putSleeperOnPlanet_" + planetID,
                        Msg.of("common.gameplay.place.button")
                                .with("planet", Helper.getPlanetRepresentation(planetID, game)),
                        Lang.of(game),
                        MiscEmojis.Sleeper);
                Button decline =
                        Buttons.red("deleteButtons", Msg.of("common.gameplay.skipSleeper.button"), Lang.of(game));
                List<Button> buttons = List.of(placeSleeper, decline);
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        Texts.getBean().render(Msg.of("common.gameplay.sleeper"), Lang.of(game), game),
                        buttons);
            }
        }
        deleteMessage(event);
    }

    public static List<Button> getAbsolOrbitalButtons(Game game, Tile tile, Player player) {
        List<Button> buttons = new ArrayList<>();
        if (tile == null) return buttons;

        for (Planet planetUnit : tile.getPlanetUnitHolders()) {
            Planet planetReal = planetUnit;
            String planet = planetReal.getName();
            if (player.getPlanetsAllianceMode().contains(planet)
                    && planetUnit.getUnitCount(UnitType.Spacedock, player.getColor()) < 1) {
                String planetId = planetReal.getName();
                String planetRepresentation = Helper.getPlanetRepresentation(planetId, game);
                buttons.add(Buttons.green(
                        "addAbsolOrbital_" + game.getActiveSystem() + "_" + planetId,
                        planetRepresentation,
                        SourceEmojis.Absol));
            }
        }
        return buttons;
    }

    @ButtonHandler("addAbsolOrbital_")
    public static void addAbsolOrbital(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        Tile tile = game.getTileByPosition(buttonID.split("_")[1]);
        UnitHolder uH = tile.getUnitHolders().get(buttonID.split("_")[2]);
        AddUnitService.addUnits(event, tile, game, player.getColor(), "plenaryorbital " + uH.getName());
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getFactionEmoji() + " added an Plenary Orbital to "
                        + Mapper.getPlanet(uH.getName()).getName() + ".");
        player.addOwnedUnitByID("plenaryorbital");
        deleteMessage(event);
    }

    public static List<Button> scanlinkResolution(Player player, Tile tile, Game game) {
        List<Button> buttons = new ArrayList<>();
        if (tile == null) return buttons;

        for (Planet planetUnit : tile.getPlanetUnitHolders()) {
            Planet planetReal = planetUnit;
            String planet = planetReal.getName();
            if (FoWHelper.playerHasUnitsOnPlanet(player, tile, planet)
                    && player.getPlanetsAllianceMode().contains(planet)) {
                List<Button> planetButtons = getPlanetExplorationButtons(game, planetReal, player, false, true);
                buttons.addAll(planetButtons);
            }
        }
        return buttons;
    }

    public static List<Button> argentBreakthroughResolution(Player player, Tile tile, Game game) {
        List<Button> buttons = new ArrayList<>();
        if (tile == null) return buttons;

        for (String pos : FoWHelper.getAdjacentTilesAndNotThisTile(game, tile.getPosition(), player, false)) {
            Tile tile2 = game.getTileByPosition(pos);
            if (!FoWHelper.otherPlayersHaveUnitsInSystem(player, tile2, game)
                    && !CommandCounterHelper.hasCC(player, tile2)
                    && FoWHelper.playerHasUnitsInSystem(player, tile2)) {
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "placeWingTransferCC_" + pos,
                        tile2.getRepresentationForButtons(),
                        FactionEmojis.Argent));
            }
        }
        buttons.add(Buttons.DONE_RED_DELETE_BUTTONS);
        return buttons;
    }

    public static List<Button> lanefirFSResolution(Player player, Game game) {
        Tile tile = game.getTileByPosition(game.getActiveSystem());
        List<Button> buttons = new ArrayList<>();
        for (UnitHolder planetUnit : tile.getUnitHolders().values()) {
            if ("space".equalsIgnoreCase(planetUnit.getName())) {
                continue;
            }
            Planet planetReal = (Planet) planetUnit;
            String planet = planetReal.getName();
            if (isNotBlank(planetReal.getOriginalPlanetType())
                    && player.getPlanetsAllianceMode().contains(planet)) {
                List<Button> planetButtons = getPlanetExplorationButtons(game, planetReal, player);
                buttons.addAll(planetButtons);
            }
        }
        return buttons;
    }

    public static String explorationLabel(Game game, String planet, String trait, boolean showTrait) {
        return abbreviate(
                Texts.getBean()
                        .render(
                                Msg.of("explore.planet.label")
                                        .with("planet", planet)
                                        .with("trait", showTrait ? trait : "none"),
                                Lang.of(game),
                                game),
                80);
    }

    public static List<Button> getPlanetExplorationButtons(Game game, Planet planet, Player player) {
        return getPlanetExplorationButtons(game, planet, player, false, false);
    }

    public static List<Button> getPlanetExplorationButtons(
            Game game, Planet planet, Player player, boolean impressment, boolean scanlink) {
        if (planet == null || game == null) return null;

        String planetId = planet.getName();
        String planetRepresentation = Helper.getPlanetRepresentation(planetId, game);
        List<Button> buttons = new ArrayList<>();
        Set<String> explorationTraits = new HashSet<>(planet.getPlanetTypes());

        if (player.hasAbility("black_markets")
                && (explorationTraits.contains("cultural")
                        || explorationTraits.contains("industrial")
                        || explorationTraits.contains("hazardous"))) {
            Set<String> traits = getTypesOfPlanetPlayerHas(game, player);
            explorationTraits.addAll(traits);
        }

        for (String trait : explorationTraits) {
            if (List.of("cultural", "industrial", "hazardous").contains(trait)) {
                String source = impressment ? "dsdihmy_" : (scanlink ? "scanlink_" : "filler_");
                String buttonId = player.factionButtonChecker() + "movedNExplored_" + source + planetId + "_" + trait;
                String buttonLabel = explorationLabel(game, planetRepresentation, trait, explorationTraits.size() > 1);
                buttons.add(Buttons.gray(buttonId, buttonLabel, ExploreEmojis.getTraitEmoji(trait)));
                StonebornTechHandler.addDormantXenolithExploreButton(buttons, player, planetId, trait);
                XyrixTomeHandler.addIndustrializationExploreButton(buttons, game, player, planetId);
                if (player.hasUnlockedBreakthrough("kolleccbt") && player.hasReadyBreakthrough("kolleccbt")) {
                    String buttonId2 = player.factionButtonChecker() + "movedNExplored_" + source + planetId + "_"
                            + trait + "kolleccbt";
                    String buttonLabel2 = abbreviate(
                            Texts.getBean()
                                    .render(
                                            Msg.of("explore.planet.discard")
                                                    .with("trait", trait)
                                                    .with("planet", planetRepresentation),
                                            Lang.of(game),
                                            game),
                            80);
                    buttons.add(Buttons.gray(buttonId2, buttonLabel2, ExploreEmojis.getTraitEmoji(trait)));
                }
            }
        }
        if (!buttons.isEmpty() && player.hasReadyBreakthrough("bentorbt")) {
            String trait = "frontier";

            String buttonId = player.factionButtonChecker() + "movedNExplored_filler_" + planetId + "_" + trait;
            String buttonLabel = abbreviate(
                    Texts.getBean()
                            .render(
                                    Msg.of("explore.planet.frontier").with("planet", planetRepresentation),
                                    Lang.of(game),
                                    game),
                    80);
            buttons.add(Buttons.gray(buttonId, buttonLabel, ExploreEmojis.Frontier));
        }
        if (game.isMonumentsMode()) {
            if (MonumentsService.isMonumentOnBoard(game, player, "augurs_monument")
                    && planet != MonumentsService.getPlayerMonumentPlanet(game, player)) {
                buttons.add(MonumentsDSButtonHandler.getAiConclaveButton(game, player));
            }
        }
        RevenantStratumAgent.addExploreButtons(buttons, game, player, planet);
        return buttons;
    }

    public static void resolveEmpyCommanderCheck(
            Player player, Game game, Tile tile, GenericInteractionCreateEvent event) {
        for (Player p2 : game.getRealPlayers()) {
            if (p2 != player
                    && CommandCounterHelper.hasCC(event, p2.getColor(), tile)
                    && (game.playerHasLeaderUnlockedOrAlliance(p2, "empyreancommander")
                            || p2.hasTech("tf-overwatch"))) {
                MessageChannel channel = game.getMainGameChannel();
                if (game.isFowMode()) {
                    channel = p2.getPrivateChannel();
                }
                RemoveCommandCounterService.fromTile(p2.getColor(), tile, game);
                String message = Texts.getBean()
                        .render(
                                Msg.of("tactical.token.xuange").with("player", p2.getRepresentationUnfogged()),
                                Lang.of(game),
                                game);
                MessageHelper.sendMessageToChannel(channel, message);
            }
        }
        if (game.isErwansGambitMode()) {
            if (tile.isMecatol(game)
                    && game.isCustodiansScored()
                    && game.getStoredValue("unclaimedRelicLocations").contains("mr")) {
                Die d1 = new Die(10);
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentation() + " rolled " + d1.getResult() + " for their retrieval roll.");
                if (d1.isSuccess()) {
                    game.setStoredValue(
                            "unclaimedRelicLocations",
                            game.getStoredValue("unclaimedRelicLocations").replace("mr", ""));
                    RelicHelper.drawRelicAndNotify(player, event, game);
                }
            }
            if (tile.isHomeSystem() && "mentak".equalsIgnoreCase(player.getFaction())) {
                for (Player p2 : game.getRealPlayers()) {
                    if (tile == p2.getHomeSystemTile()
                            && game.getStoredValue("unclaimedRelicLocations").contains(p2.getFaction())) {
                        Die d1 = new Die(5);
                        MessageHelper.sendMessageToChannel(
                                player.getCorrectChannel(),
                                player.getRepresentation() + " rolled " + d1.getResult()
                                        + " for their retrieval roll.");
                        if (d1.isSuccess()) {
                            game.setStoredValue(
                                    "unclaimedRelicLocations",
                                    game.getStoredValue("unclaimedRelicLocations")
                                            .replace(p2.getFaction(), ""));
                            RelicHelper.drawRelicAndNotify(player, event, game);
                        }
                    }
                }
            }
        }
    }

    public static List<Tile> getTilesWithShipsInTheSystem(Player player, Game game) {
        List<Tile> buttons = new ArrayList<>();
        for (Map.Entry<String, Tile> tileEntry : new HashMap<>(game.getTileMap()).entrySet()) {
            if (FoWHelper.playerHasActualShipsInSystem(player, tileEntry.getValue())) {
                Tile tile = tileEntry.getValue();
                buttons.add(tile);
            }
        }
        return buttons;
    }

    public static List<Tile> getTilesWithUnitsInTheSpaceArea(Player player, Game game) {
        List<Tile> buttons = new ArrayList<>();
        for (Map.Entry<String, Tile> tileEntry : new HashMap<>(game.getTileMap()).entrySet()) {
            if (FoWHelper.playerHasShipsInSystem(player, tileEntry.getValue())) {
                Tile tile = tileEntry.getValue();
                buttons.add(tile);
            }
        }
        return buttons;
    }

    public static List<Tile> getTilesWithTrapsInTheSystem(Game game) {
        List<Tile> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            for (UnitHolder planet : tile.getPlanetUnitHolders()) {
                for (String id : planet.getTokenList()) {
                    if (id.contains("attachment_lizhotrap") && !buttons.contains(tile)) {
                        buttons.add(tile);
                        break;
                    }
                }
            }
        }
        return buttons;
    }

    public static List<Tile> getTilesForCheiranHero(Player player, Game game) {
        List<Tile> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            for (UnitHolder planet : tile.getPlanetUnitHolders()) {
                if (planet.getUnitCount(UnitType.Spacedock, player.getColor()) > 0
                        || planet.getUnitCount(UnitType.Pds, player.getColor()) > 0
                        || (planet.getUnitCount(UnitType.Mech, player.getColor()) > 0 && player.hasAbility("byssus"))) {
                    buttons.add(tile);
                    break;
                }
            }
        }
        return buttons;
    }

    public static List<Button> getTilesToModify(Player player, Game game) {
        return getTilesWithUnitsForModifyUnitsButton(player, game, "genericModify", true);
    }

    public static List<Button> getDomnaStepOneTiles(Player player, Game game) {
        return getTilesWithShipsForAction(player, game, "domnaStepOne", false);
    }

    /** @returns a list of buttons with id: {@code FFCC_<action>_<position>} */
    public static List<Button> getTilesWithUnitsForAction(
            Player player, Game game, String action, boolean includeDelete) {
        Predicate<Tile> hasPlayerUnits = tile -> tile.containsPlayersUnits(player);
        return getTilesWithPredicateForAction(player, game, action, hasPlayerUnits, includeDelete);
    }

    /** @returns a list of buttons with id: {@code FFCC_<action>_<position>} */
    public static List<Button> getTilesWithShipsForAction(
            Player player, Game game, String action, boolean includeDelete) {
        Predicate<Tile> hasPlayerShips =
                tile -> tile.containsPlayersUnitsWithModelCondition(player, UnitModel::getIsShip);
        return getTilesWithPredicateForAction(player, game, action, hasPlayerShips, includeDelete);
    }

    /** @returns a list of buttons with id: {@code FFCC_<action>_<position>} */
    public static List<Button> getAllTilesToModify(Player player, Game game, String action, boolean includeDelete) {
        Predicate<Tile> tRue = tile -> true;
        return getTilesWithPredicateForAction(player, game, action, tRue, includeDelete);
    }

    /** @returns a list of buttons with id: {@code FFCC_<action>_<position>} */
    private static List<Button> getTilesWithUnitsForModifyUnitsButton(
            Player player, Game game, String action, boolean includeDelete) {
        Predicate<Tile> hasPlayerUnits = tile -> tile.containsPlayersUnits(player);
        List<Button> buttons = new ArrayList<>(16);
        buttons.addAll(getTilesWithPredicateForAction(player, game, action, hasPlayerUnits, includeDelete));
        buttons.add(Buttons.green(
                "modifyUnitsAllTiles" + "deleteThisMessage",
                Msg.of("tactical.modifyUnits.showAllTiles.button"),
                Lang.forCorrectChannel(player)));
        return buttons;
    }

    /** @returns a list of buttons with id: {@code FFCC_<action>_<position>} */
    public static List<Button> getTilesWithPredicateForAction(
            Player player, Game game, String action, Predicate<Tile> predicate, boolean includeDelete) {
        String factionChecker = player.factionButtonChecker();
        List<Button> buttons = new ArrayList<>();
        for (Map.Entry<String, Tile> tileEntry : new HashMap<>(game.getTileMap()).entrySet()) {
            Tile tile = tileEntry.getValue();
            if (predicate.negate().test(tile)) continue;

            String buttonID = factionChecker + action + "_" + tileEntry.getKey();
            Button validTile = Buttons.green(buttonID, tile.getRepresentationForButtons(game, player));
            buttons.add(validTile);
        }
        if (includeDelete) {
            buttons.add(Buttons.red(
                    factionChecker + "deleteButtons",
                    Msg.of("tactical.modifyUnits.deleteTheseButtons.button"),
                    Lang.forCorrectChannel(player)));
        }
        return buttons;
    }

    /** @returns a list of buttons with id: {@code FFCC_<action>_<position>_<unittype>_<unitstate>} */
    public List<Button> getUnitsOnHolderForAction(
            Player player, UnitHolder holder, String pos, String labelStart, String action, boolean includeDelete) {
        String ffcc = player.factionButtonChecker();
        List<Button> buttons = new ArrayList<>();
        for (UnitKey key : holder.getUnitKeysForPlayer(player)) {
            for (UnitState state : holder.getNonZeroUnitStates(key)) {
                String id = ffcc + action + "_" + pos + "_" + key.unitTypeVal() + "_" + state.name();
                String label = labelStart;
                label += state == UnitState.none ? "" : (state.humanDescr() + " ");
                label += key.humanReadableName();
                buttons.add(Buttons.red(id, label, key.unitEmoji()));
            }
        }
        return buttons;
    }

    public static Set<String> getTypeOfPlanet(Game game, String planet) {
        Planet unitHolder = game.getPlanetsInfo().get(planet);
        if (unitHolder == null) return new HashSet<>();
        return unitHolder.getPlanetTypes();
    }

    public static void offerBuildOrRemove(Player player, Game game, Tile tile) {
        String factionChecker = player.factionButtonChecker();
        List<Button> buttons = new ArrayList<>();
        Button buildButton = Buttons.green(
                factionChecker + "genericBuild_" + tile.getPosition(),
                Msg.of("common.gameplay.build.button").with("system", tile.getRepresentationForButtons(game, player)),
                Lang.of(game));
        buttons.add(buildButton);
        Button remove = Buttons.red(
                factionChecker + "getDamageButtons_" + tile.getPosition() + "_remove",
                Msg.of("common.gameplay.remove.button").with("system", tile.getRepresentationForButtons(game, player)),
                Lang.of(game));
        buttons.add(remove);
        Button validTile2 =
                Buttons.gray(factionChecker + "deleteButtons", Msg.of("common.gameplay.delete.button"), Lang.of(game));
        buttons.add(validTile2);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Texts.getBean().render(Msg.of("common.gameplay.units"), Lang.of(game), game),
                buttons);
    }

    @ButtonHandler("combatRoll_")
    public static void resolveCombatRoll(
            Player player, Game game, GenericInteractionCreateEvent event, String buttonID) {
        if (buttonID.contains("_spacecannonoffence")) {
            SpaceCannonOffenceWindow.resolve(game, player, buttonID.split("_")[1]);
        }
        resolveCombatRoll(player, game, event, buttonID, true);
    }

    private static void resolveCombatRoll(
            Player player, Game game, GenericInteractionCreateEvent event, String buttonID, boolean first) {
        if (player == game.getActivePlayer()
                && !game.getStoredValue("hiredGunsInPlay").isEmpty()) {
            Player nokar = game.getPlayerFromColorOrFaction(
                    game.getStoredValue("hiredGunsInPlay").split("_")[0]);
            Player activePlay = game.getPlayerFromColorOrFaction(
                    game.getStoredValue("hiredGunsInPlay").split("_")[1]);
            if (player == activePlay && nokar != player) {
                resolveCombatRoll(nokar, game, event, buttonID, false);
            }
        }

        String[] idInfo = buttonID.split("_");
        String pos = idInfo[1];
        String unitHolderName = idInfo[2];
        String rollTypeString = "";
        if (idInfo.length > 3) {
            rollTypeString = idInfo[3];
        }
        Tile tile = game.getTileByPosition(pos);

        if (tile.isScar(game)
                && !player.hasUnlockedBreakthrough("nivynbt")
                && !player.hasTech("tf-singularitypoint")
                && !player.hasTech("dsxinystar")) {
            if (List.of("afb", "bombardment", "spacecannonoffence", "spacecannondefence")
                    .contains(rollTypeString)) {
                MessageHelper.sendMessageToEventChannel(
                        event,
                        Msg.of("combat.entropicScar.noUnitAbility")
                                .with("player", Arg.player(player, Arg.PlayerForm.REPRESENTATION))
                                .with("roll", Arg.raw(rollTypeString)),
                        game);
                return;
            }
        }
        if (!player.getAllianceMembers().isEmpty() && first) {
            for (Player p2 : game.getRealPlayers()) {
                if (p2 != player && player.getAllianceMembers().contains(p2.getFaction())) {
                    if ("space".equalsIgnoreCase(unitHolderName)) {
                        if (FoWHelper.playerHasShipsInSystem(player, tile)) {
                            resolveCombatRoll(p2, game, event, buttonID, false);
                        }
                    } else {
                        if (FoWHelper.playerHasUnitsOnPlanet(player, game.getUnitHolderFromPlanet(unitHolderName))) {
                            resolveCombatRoll(p2, game, event, buttonID, false);
                        }
                    }
                }
            }
        }

        CombatRollType rollType = CombatRollType.combatround;
        switch (rollTypeString) {
            case "afb" -> rollType = CombatRollType.AFB;
            case "bombardment" -> rollType = CombatRollType.bombardment;
            case "spacecannonoffence" -> rollType = CombatRollType.SpaceCannonOffence;
            case "spacecannondefence" -> rollType = CombatRollType.SpaceCannonDefence;
            default -> {}
        }
        if (rollType == CombatRollType.SpaceCannonDefence) {
            for (Player target : game.getRealPlayers()) {
                boolean hasQhetInfantry = target != player
                        && target.hasAnyUnit("qhet_infantry", "qhet_infantry2")
                        && tile.getUnitHolders().values().stream()
                                .anyMatch(unitHolder ->
                                        unitHolder.getUnitCount(UnitType.Infantry, target.getColor()) > 0);
                boolean hasValhavnCommander = target != player
                        && game.playerHasLeaderUnlockedOrAlliance(target, "valhavncommander")
                        && tile.getUnitHolders().values().stream()
                                .anyMatch(unitHolder ->
                                        unitHolder.getUnitCount(UnitType.Infantry, target.getColor()) > 0);
                if (hasQhetInfantry) {
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(),
                            (game.isFowMode() ? Msg.of("common.gameplay.hidden") : Msg.of("common.gameplay.qhet"))
                                    .with("target", target.getRepresentationNoPing()),
                            game);
                }
                if (hasValhavnCommander) {
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(),
                            (game.isFowMode() ? Msg.of("common.gameplay.hidden") : Msg.of("common.gameplay.valhavn"))
                                    .with("target", target.getRepresentationNoPing()),
                            game);
                }
                UnitHolder invadedPlanet = game.getUnitHolderFromPlanet(unitHolderName);
                if (target != player
                        && (target.hasTech("l4") || target.hasTech("l4_br"))
                        && invadedPlanet != null
                        && FoWHelper.playerHasUnitsOnPlanet(target, invadedPlanet)) {
                    MessageHelper.sendMessageToChannel(
                            game.isFowMode() ? player.getCorrectChannel() : event.getMessageChannel(),
                            game.isFowMode()
                                    ? Texts.getBean().render(Msg.of("common.gameplay.protected"), Lang.of(game), game)
                                    : Texts.getBean()
                                            .render(
                                                    Msg.of("common.gameplay.l4")
                                                            .with("player", player.getRepresentation()),
                                                    Lang.of(game),
                                                    game));
                }
            }
        }
        if (buttonID.contains("deleteTheseButtons") && event instanceof ButtonInteractionEvent bevent) {
            deleteAllButtons(bevent);
        } else {
            game.removeStoredValue("assignedBombardment" + player.getFaction());
        }
        CombatRollService.secondHalfOfCombatRoll(
                player, game, event, game.getTileByPosition(pos), unitHolderName, rollType);
        if (buttonID.contains("bombardment") && isLawInPlay(game, "conventions")) {
            boolean relevant = false;
            for (UnitHolder unitHolder : game.getTileByPosition(pos).getPlanetUnitHolders()) {
                String planet = unitHolder.getName();
                if (getTypeOfPlanet(game, planet).contains("cultural")) {
                    relevant = true;
                }
            }
            if (relevant) {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Texts.getBean().render(Msg.of("common.gameplay.bombardment"), Lang.of(game), game));
            }
        }
    }

    public static String putInfWithMechsForStarforge(
            String pos, String successMessage, Game game, Player player, ButtonInteractionEvent event) {
        Set<String> tiles = Adjacency.of(game, player).withSelf().into(pos);
        StringBuilder successMessageBuilder = new StringBuilder(successMessage);
        for (String tilePos : tiles) {
            Tile tile = game.getTileByPosition(tilePos);
            if (tile == null) continue;
            for (UnitHolder unitHolder : tile.getUnitHolders().values()) {

                String colorID = Mapper.getColorID(player.getColor());
                UnitType mech = UnitType.Mech;
                if (unitHolder.getUnitCount(mech, colorID) > 0) {
                    int numMechs = unitHolder.getUnitCount(mech, colorID);
                    String planetName = "";
                    if (!"space".equalsIgnoreCase(unitHolder.getName())) {
                        planetName = " " + unitHolder.getName();
                    }
                    AddUnitService.addUnits(event, tile, game, player.getColor(), numMechs + " infantry" + planetName);

                    successMessageBuilder
                            .append('\n')
                            .append(player.getFactionEmoji())
                            .append(" placed ")
                            .append(numMechs)
                            .append(' ')
                            .append(UnitEmojis.infantry)
                            .append(" with the mechs in ")
                            .append(tile.getRepresentationForButtons(game, player));
                }
            }
        }
        successMessage = successMessageBuilder.toString();

        return successMessage;
    }

    public static void resolveTransitDiodesStep1(Game game, Player player) {
        sendToCorrectChannel(
                player,
                Msg.of("tactical.transitDiodes.choosePlanet")
                        .with("player", Arg.player(player, Arg.PlayerForm.REPRESENTATION)),
                getTransitDiodesPlanetButtons(game, player));
    }

    public static List<Button> getTransitDiodesPlanetButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (String planet : player.getPlanetsAllianceMode()) {
            if (planet.toLowerCase().contains("custodia")
                    || planet.contains("ghoti")
                    || planet.contains("ocean")
                    || planet.contains("bannerhall")) {
                continue;
            }
            if (game.getUnitHolderFromPlanet(planet) == null
                    || game.getUnitHolderFromPlanet(planet).isSpaceStation()) {
                continue;
            }

            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "transitDiodes_" + planet,
                    Helper.getPlanetRepresentation(planet, game)));
        }
        buttons.add(Buttons.red(
                player.factionButtonChecker() + "deleteButtons",
                Msg.of("common.done.button"),
                Lang.forCorrectChannel(player)));
        return buttons;
    }

    @ButtonHandler("transitDiodes_")
    public static void resolveTransitDiodesStep2(
            Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        List<Button> buttons = getButtonsForMovingGroundForcesToAPlanet(game, buttonID.split("_")[1], player);
        deleteButtonAndDeleteMessageIfEmpty(event);
        sendToCorrectChannel(
                player,
                Msg.of("tactical.transitDiodes.chooseTroops")
                        .with("player", Arg.player(player, Arg.PlayerForm.REPRESENTATION))
                        .with("planet", Arg.raw(Helper.getPlanetRepresentation(buttonID.split("_")[1], game))),
                buttons);
    }

    public static List<Button> getButtonsForMovingGroundForcesToAPlanet(Game game, String planetName, Player player) {
        List<Button> buttons = new ArrayList<>(getGroundForceMoveButtonsWithoutDone(game, planetName, player));
        buttons.add(Buttons.red(
                player.factionButtonChecker() + "deleteButtons",
                Msg.of("tactical.groundForceMove.done.button"),
                Lang.forCorrectChannel(player)));
        return buttons;
    }

    public static List<Button> getGroundForceMoveButtonsWithoutDone(Game game, String planetName, Player player) {
        List<Button> buttons = new ArrayList<>();
        String moveStep = player.factionButtonChecker() + "mercerMove_" + planetName + "_";
        SupportedLanguage lang = Lang.forCorrectChannel(player);
        String destinationName = Helper.getPlanetRepresentation(planetName, game);
        boolean bioplasmosis = game.getPhaseOfGame().contains("status");
        Tile destination = game.getTileFromPlanet(planetName);
        for (Tile tile : game.getTileMap().values()) {
            if (bioplasmosis && destination != null) {
                if (!FoWHelper.getAdjacentTiles(game, destination.getPosition(), player, false, true)
                        .contains(tile.getPosition())) {
                    continue;
                }
            }
            for (UnitHolder uH : tile.getUnitHolders().values()) {
                if (uH.getName().equalsIgnoreCase(planetName)) {
                    continue;
                }
                if (uH.getUnitCount(UnitType.Infantry, player.getColor()) > 0) {
                    if (uH instanceof Planet) {
                        buttons.add(Buttons.green(
                                moveStep + tile.getPosition() + "_" + uH.getName() + "_infantry",
                                Msg.of("tactical.groundForceMove.button")
                                        .with("unit", Arg.raw("infantry"))
                                        .with("from", Arg.raw("planet"))
                                        .with("source", Arg.raw(Helper.getPlanetRepresentation(uH.getName(), game)))
                                        .with("planet", Arg.raw(destinationName)),
                                lang));
                    } else {
                        if (!bioplasmosis) {
                            buttons.add(Buttons.green(
                                    moveStep + tile.getPosition() + "_" + uH.getName() + "_infantry",
                                    Msg.of("tactical.groundForceMove.button")
                                            .with("unit", Arg.raw("infantry"))
                                            .with("from", Arg.raw("spaceTo"))
                                            .with("source", Arg.raw(tile.getPosition()))
                                            .with("planet", Arg.raw(destinationName)),
                                    lang));
                        }
                    }
                }
                if (uH.getUnitCount(UnitType.Mech, player.getColor()) > 0
                        && (game.isTwilightsFallMode() || !game.getPhaseOfGame().contains("status"))) {
                    if (uH instanceof Planet) {
                        buttons.add(Buttons.green(
                                moveStep + tile.getPosition() + "_" + uH.getName() + "_mech",
                                Msg.of("tactical.groundForceMove.button")
                                        .with("unit", Arg.raw("mech"))
                                        .with("from", Arg.raw("planet"))
                                        .with("source", Arg.raw(Helper.getPlanetRepresentation(uH.getName(), game)))
                                        .with("planet", Arg.raw(destinationName)),
                                lang));
                    } else {
                        if (!bioplasmosis) {
                            buttons.add(Buttons.green(
                                    moveStep + tile.getPosition() + "_" + uH.getName() + "_mech",
                                    Msg.of("tactical.groundForceMove.button")
                                            .with("unit", Arg.raw("mech"))
                                            .with("from", Arg.raw("space"))
                                            .with("source", Arg.raw(tile.getPosition()))
                                            .with("planet", Arg.raw(destinationName)),
                                    lang));
                        }
                    }
                }
                if (player.hasAnyUnit("titans_pds", "jotunn_pds") || player.hasTech("ht2")) {
                    if (uH.getUnitCount(UnitType.Pds, player.getColor()) > 0) {
                        if (uH instanceof Planet) {
                            buttons.add(Buttons.green(
                                    moveStep + tile.getPosition() + "_" + uH.getName() + "_pds",
                                    Msg.of("tactical.groundForceMove.button")
                                            .with("unit", Arg.raw("pds"))
                                            .with("from", Arg.raw("planet"))
                                            .with("source", Arg.raw(Helper.getPlanetRepresentation(uH.getName(), game)))
                                            .with("planet", Arg.raw(destinationName)),
                                    lang));
                        } else {
                            buttons.add(Buttons.green(
                                    moveStep + tile.getPosition() + "_" + uH.getName() + "_pds",
                                    Msg.of("tactical.groundForceMove.button")
                                            .with("unit", Arg.raw("pds"))
                                            .with("from", Arg.raw("space"))
                                            .with("source", Arg.raw(tile.getRepresentation()))
                                            .with("planet", Arg.raw(destinationName)),
                                    lang));
                        }
                    }
                }
            }
        }
        return buttons;
    }

    public static Planet getUnitHolderFromPlanetName(String planetName, Game game) {
        String planet = AliasHandler.resolvePlanet(planetName.toLowerCase());
        Tile tile = game.getTileFromPlanet(planet);
        if (tile == null) return null;
        return tile.getUnitHolderFromPlanet(planet);
    }

    public static List<MessageTopLevelComponent> turnButtonListIntoActionRowList(List<Button> buttons) {
        List<MessageTopLevelComponent> actionRows = new ArrayList<>();
        List<ActionRowChildComponent> buttonRow = new ArrayList<>();
        for (Button button : buttons) {
            if (buttonRow.size() == 5) {
                actionRows.add(ActionRow.of(buttonRow));
                buttonRow = new ArrayList<>();
            }
            if (buttons.size() < 26 || !isCountTwoVariant(button.getCustomId())) {
                buttonRow.add(button);
            }
        }
        if (!buttonRow.isEmpty()) {
            actionRows.add(ActionRow.of(buttonRow));
        }

        return actionRows;
    }

    static boolean isCountTwoVariant(String customId) {
        if (customId == null) return false;
        for (String token : customId.split("_")) {
            if ("2".equals(token)) return true;
            if (token.length() > 1 && token.charAt(0) == '2' && Character.isLetter(token.charAt(1))) return true;
        }
        return false;
    }

    @ButtonHandler("addLegendaryMecatol")
    public static void addLegendaryMecatol(Game game, ButtonInteractionEvent event) {
        game.setStoredValue("useNewRex", "Yes");
        MessageHelper.sendMessageToChannel(
                event.getChannel(), Texts.getBean().render(Msg.of("common.gameplay.mecatol"), Lang.of(game), game));
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("addNewSCs")
    public static void addNewSCs(Game game, ButtonInteractionEvent event) {
        game.setStoredValue("useNewSCs", "Yes");
        MessageHelper.sendMessageToChannel(
                event.getChannel(), Texts.getBean().render(Msg.of("common.gameplay.strategies"), Lang.of(game), game));
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("addNewRelics")
    public static void addNewRelics(Game game, ButtonInteractionEvent event) {
        game.setStoredValue("useNewRelics", "Yes");
        MessageHelper.sendMessageToChannel(
                event.getChannel(), Texts.getBean().render(Msg.of("common.gameplay.relics"), Lang.of(game), game));
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("addEntropicScar")
    public static void addEntropicScar(Game game, ButtonInteractionEvent event) {
        game.setStoredValue("useEntropicScar", "Yes");
        MessageHelper.sendMessageToChannel(
                event.getChannel(), Texts.getBean().render(Msg.of("common.gameplay.scar"), Lang.of(game), game));
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("unflipMallice")
    public static void unflipMallice(Game game, Player player, ButtonInteractionEvent event) {
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);

        if (player.getPlanets().contains("mallice")) {
            player.removePlanet("mallice");
        }
        Tile tile = game.getTileFromPlanet("mallice");

        if (tile != null && "82b".equals(tile.getTileID())) {
            boolean hasCC = tile.hasPlayerCC(player);
            String position = tile.getPosition();
            game.removeTile(position);
            String planetTileName = AliasHandler.resolveTile("82a");
            if (!MapPositionMapper.isTilePositionValid(position)) {
                MessageHelper.replyToMessage(event, "Position tile not allowed");
                return;
            }

            String tileName = Mapper.getTileID(planetTileName);
            String tilePath = ImageResources.tile(tileName);
            if (tilePath == null) {
                MessageHelper.replyToMessage(
                        event,
                        Texts.getBean()
                                .render(
                                        Msg.of("common.gameplay.missingTile").with("tile", planetTileName),
                                        Lang.of(game),
                                        game));
                return;
            }
            tile = new Tile(planetTileName, position);
            game.setTile(tile);
            if (hasCC) {
                CommandCounterHelper.addCC(event, player, tile);
            }
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean().render(Msg.of("common.gameplay.mallice"), Lang.of(game), game));
        }
    }

    @ButtonHandler("addIonStorm_")
    public static void addIonStorm(Game game, String buttonID, ButtonInteractionEvent event, Player player) {
        String pos = buttonID.substring(buttonID.lastIndexOf('_') + 1);
        Tile tile = game.getTileByPosition(pos);
        if (buttonID.contains("alpha")) {
            String tokenFilename = Mapper.getTokenID("ionalpha");
            tile.addToken(tokenFilename, Constants.SPACE);
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.gameplay.alpha")
                                            .with("system", tile.getRepresentation())
                                            .with("emoji", MiscEmojis.WHalpha),
                                    Lang.of(game),
                                    game));

        } else {
            String tokenFilename = Mapper.getTokenID("ionbeta");
            tile.addToken(tokenFilename, Constants.SPACE);
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.gameplay.beta")
                                            .with("system", tile.getRepresentation())
                                            .with("emoji", MiscEmojis.WHbeta),
                                    Lang.of(game),
                                    game));
        }
        deleteMessage(event);
        CommanderUnlockCheckService.checkPlayer(player, "ghost");
    }

    public static void checkForIonStorm(Tile tile, Player player) {
        String tokenFilenameAlpha = Mapper.getTokenID("ionalpha");
        UnitHolder space = tile.getUnitHolders().get("space");
        String tokenFilename = Mapper.getTokenID("ionbeta");
        if (space.getTokenList().contains(tokenFilenameAlpha)
                || space.getTokenList().contains(tokenFilename)) {
            SupportedLanguage lang = Lang.forCorrectChannel(player);
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.green(
                    "flipIonStorm_" + tile.getPosition(),
                    Msg.of("common.gameplay.flip.button"),
                    Lang.of(player.getGame())));
            buttons.add(
                    Buttons.red("deleteButtons", Msg.of("common.gameplay.unused.button"), Lang.of(player.getGame())));
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.gameplay.storm").with("player", player.getRepresentation()),
                                    Lang.of(player.getGame()),
                                    player.getGame()),
                    buttons);
        }
    }

    @ButtonHandler("flipIonStorm_")
    public static void flipIonStorm(Game game, String buttonID, ButtonInteractionEvent event) {
        String pos = buttonID.substring(buttonID.lastIndexOf('_') + 1);
        Tile tile = game.getTileByPosition(pos);
        String tokenFilenameAlpha = Mapper.getTokenID("ionalpha");
        UnitHolder space = tile.getUnitHolders().get("space");
        String tokenFilename = Mapper.getTokenID("ionbeta");
        if (space.getTokenList().contains(tokenFilenameAlpha)) {
            tile.addToken(tokenFilename, Constants.SPACE);
            tile.removeToken(tokenFilenameAlpha, "space");
        } else {
            tile.removeToken(tokenFilename, Constants.SPACE);
            tile.addToken(tokenFilenameAlpha, "space");
        }
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.gameplay.flipped").with("system", tile.getRepresentation()),
                                Lang.of(game),
                                game));
        deleteButtonAndDeleteMessageIfEmpty(event);
    }

    public static List<Tile> getAllWormholeTiles(Game game) {
        List<Tile> wormholes = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            if (FoWHelper.doesTileHaveWHs(game, tile.getPosition())) {
                wormholes.add(tile);
            }
        }
        return wormholes;
    }

    public static Button buildMoveUnitButton(
            Player player,
            Tile tile,
            UnitHolder uh,
            UnitState state,
            UnitKey unitKey,
            int x,
            boolean reverse,
            boolean remove) {
        String action = "unitTactical" + (remove ? "Remove" : "Move");
        Msg label = reverse ? Msg.of("tactical.unitPick.unmove.button") : Msg.of("tactical.unitPick.move.button");
        Buttons.ButtonColor color = reverse ? Buttons.ButtonColor.red : Buttons.ButtonColor.green;
        String idSuffix = reverse ? "reverse" : null;
        return buildUnitPickButton(player, action, idSuffix, tile, uh, state, unitKey, x, label, color);
    }

    private static Button buildRepairUnitButton(
            Player player, Tile tile, UnitHolder uh, UnitState state, UnitKey unitKey, int x) {
        return buildUnitPickButton(
                player,
                "repairDamage",
                null,
                tile,
                uh,
                state,
                unitKey,
                x,
                Msg.of("combat.unitPick.repair.button"),
                Buttons.ButtonColor.green);
    }

    public static Button buildAssignHitButton(
            Player player, Tile tile, UnitHolder uh, UnitState state, UnitKey unitKey, int x, boolean sustain) {
        String action = sustain ? "assignDamage" : "assignHits";
        Msg label = sustain ? Msg.of("combat.unitPick.sustain.button") : Msg.of("combat.unitPick.destroy.button");
        Buttons.ButtonColor color = sustain ? Buttons.ButtonColor.gray : Buttons.ButtonColor.red;
        return buildUnitPickButton(player, action, null, tile, uh, state, unitKey, x, label, color);
    }

    private static Button buildRemoveButton(
            Player player, Tile tile, UnitHolder uh, UnitState state, UnitKey unitKey, int x) {
        return buildUnitPickButton(
                player,
                "assignHits",
                null,
                tile,
                uh,
                state,
                unitKey,
                x,
                Msg.of("combat.unitPick.remove.button"),
                Buttons.ButtonColor.red);
    }

    private static Button buildUnitPickButton(
            Player player,
            String action,
            String idSuffix,
            Tile tile,
            UnitHolder uh,
            UnitState state,
            UnitKey key,
            int amt,
            Msg label,
            Buttons.ButtonColor style) {
        boolean forDummy = player.isDummy() || player.isNpc();
        List<String> idParts = new ArrayList<>();
        idParts.add((forDummy ? player.dummyPlayerSpoof() : player.factionButtonChecker()) + action);
        idParts.add(tile.getPosition());
        idParts.add(Integer.toString(amt));
        idParts.add(key.asyncID());

        if (state != UnitState.none) idParts.add(state.name());
        if (uh instanceof Planet p) idParts.add(p.getName());
        idParts.add(key.getColor());
        if (idSuffix != null) idParts.add(idSuffix);

        String buttonID = String.join("_", idParts);
        Msg buttonLabel = unitPickLabel(label, player, uh, state, key, amt, forDummy);
        SupportedLanguage lang = Lang.forCorrectChannel(player);

        return switch (style) {
            case blue -> Buttons.blue(buttonID, buttonLabel, lang, key.unitEmoji());
            case gray -> Buttons.gray(buttonID, buttonLabel, lang, key.unitEmoji());
            case red -> Buttons.red(buttonID, buttonLabel, lang, key.unitEmoji());
            case null, default -> Buttons.green(buttonID, buttonLabel, lang, key.unitEmoji());
        };
    }

    static Msg unitPickLabel(
            Msg label, Player player, UnitHolder uh, UnitState state, UnitKey key, int amt, boolean forDummy) {
        boolean ally = !player.unitBelongsToPlayer(key);
        String planet =
                uh instanceof Planet p ? Helper.getPlanetRepresentationNoResInf(p.getName(), player.getGame()) : "";
        return label.with("dummy", forDummy ? "yes" : "no")
                .with("count", String.valueOf(amt))
                .with("state", Arg.raw(state != UnitState.none ? state.humanDescr() + " " : ""))
                .with("unit", Arg.raw(key.unitType().humanReadableName()))
                .with("where", uh instanceof Planet ? "planet" : "space")
                .with("planet", Arg.raw(planet))
                .with("whose", ally ? "ally" : "own")
                .with("color", Arg.raw(ally ? key.getColor() : ""));
    }

    public static List<Button> getButtonsForRemovingAllUnitsInSystem(Player player, Game game, Tile tile) {
        return getButtonsForRemovingAllUnitsInSystem(player, game, tile, "combat");
    }

    public static List<Button> getButtonsForRemovingAllUnitsInSystem(Player player, Game game, Tile tile, String type) {
        List<Button> buttons = getButtonsForRemovingAllUnitsInSystem(player, game, tile, type, false);
        if (buttons == null) buttons = getButtonsForRemovingAllUnitsInSystem(player, game, tile, type, true);
        return buttons;
    }

    private static List<Button> getButtonsForRemovingAllUnitsInSystem(
            Player player, Game game, Tile tile, String type, boolean limitOne) {
        List<Button> buttons = new ArrayList<>();
        game.setStoredValue(player.getFaction() + "latestAssignHits", type);

        boolean spaceCombatish = "courageouscombat".equalsIgnoreCase(type)
                || "spacecombat".equalsIgnoreCase(type)
                || "assaultcannoncombat".equalsIgnoreCase(type);
        boolean combat = type.contains("combat");
        boolean afb = "afb".equalsIgnoreCase(type);
        boolean oneButtonPerUnit = limitOne
                || spaceCombatish
                || "combat".equalsIgnoreCase(type); // space combat or generic unspecified combat
        boolean groundForcesFightInSpace = doesPlayerHaveFSHere("nekro_flagship", player, tile)
                || player.hasUnit("purpletf_mech")
                || player.hasUnit("naaz_voltron")
                || doesPlayerHaveFSHere("sigma_nekro_flagship_1", player, tile)
                || doesPlayerHaveFSHere("sigma_nekro_flagship_2", player, tile);
        for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
            if (unitHolder instanceof Planet && (spaceCombatish || afb) && !groundForcesFightInSpace) {
                continue;
            } else if (unitHolder instanceof Space && "groundcombat".equalsIgnoreCase(type)) {
                continue;
            }

            for (UnitKey unitKey : unitHolder.getUnitKeys()) {
                if (!player.unitBelongsToPlayer(unitKey)) continue;
                UnitModel unitModel = player.getUnitFromUnitKey(unitKey);
                if (unitModel == null) continue;
                if (combat) {
                    unitModel = PonthousUnitHandler.injectTemporaryFighterSustain(game, player, tile, unitModel);
                    unitModel = VanguardUnitHandler.injectBulwarkSustain(game, player, tile, unitKey, unitModel);
                }
                if (unitModel.getUnitType() == UnitType.Infantry
                        && spaceCombatish
                        && (player.hasUnit("purpletf_mech") || player.hasUnit("naaz_voltron"))) {
                    continue;
                }
                if ("assaultcannoncombat".equalsIgnoreCase(type)
                        && List.of(UnitType.Fighter, UnitType.Spacedock, UnitType.Mech, UnitType.Infantry)
                                .contains(unitKey.unitType())) {
                    continue;
                }
                if ("courageouscombat".equalsIgnoreCase(type)
                        && List.of(UnitType.Spacedock, UnitType.Mech, UnitType.Infantry)
                                .contains(unitKey.unitType())) {
                    continue;
                }
                boolean canBeHit =
                        !afb || unitModel.getIsShip() || (groundForcesFightInSpace && unitModel.getIsGroundForce());
                if (!canBeHit && !canCancelAntiFighterBarrageHitOnShips(game, player, unitHolder, unitKey)) {
                    continue;
                }

                // All sustain damage buttons for all states
                boolean canDamage = !"courageouscombat".equalsIgnoreCase(type)
                        && !"assaultcannoncombat".equalsIgnoreCase(type)
                        && !ThurvialiUnitHandler.isStructureUnitAbilitySuppressed(player, unitHolder, unitModel)
                        && (unitCanSustainDamage(game, player, tile, unitModel)
                                || VanguardUnitHandler.hasBulwarkSustain(game, player, tile, unitKey));
                for (UnitState state : UnitState.values()) {
                    if (state.isDamaged() || !canDamage) continue;
                    int max = Math.min(oneButtonPerUnit ? 1 : 2, unitHolder.getUnitCountForState(unitKey, state));
                    if (unitKey.unitType() == UnitType.Fighter) {
                        int temporarySustains =
                                PonthousUnitHandler.getTemporaryFighterSustainRemaining(game, player, tile);
                        if (temporarySustains > 0) max = Math.min(max, temporarySustains);
                    }
                    if (VanguardUnitHandler.hasBulwarkSustain(game, player, tile, unitKey)) {
                        max = Math.min(max, VanguardUnitHandler.getBulwarkSustainCount(game, player, tile, unitKey));
                    }
                    for (int x = 1; x <= max; x++) {
                        buttons.add(buildAssignHitButton(player, tile, unitHolder, state, unitKey, x, true));
                    }
                }
                // Then, all assign hits buttons for all states
                for (UnitState state : UnitState.values()) {
                    if (!canBeHit) continue;
                    int max = Math.min(oneButtonPerUnit ? 1 : 2, unitHolder.getUnitCountForState(unitKey, state));
                    for (int x = 1; x <= max; x++) {
                        if (combat) {
                            buttons.add(buildAssignHitButton(player, tile, unitHolder, state, unitKey, x, false));
                        } else {
                            buttons.add(buildRemoveButton(player, tile, unitHolder, state, unitKey, x));
                        }
                    }
                }
            }
        }
        if ("spacecombat".equalsIgnoreCase(type)
                && RefractureRulesService.charonCanParticipateInCombat(game, player, tile)) {
            buttons.add(Buttons.red(
                    player.factionButtonChecker() + "refractureCharonAssignHit_" + tile.getPosition(),
                    "Exhaust Charon to Assign 1 Hit"));
        }
        SupportedLanguage lang = Lang.forCorrectChannel(player);
        buttons.add(Buttons.gray(
                player.factionButtonChecker() + "assignHits_" + tile.getPosition() + "_AllShips",
                Msg.of("combat.unitPick.removeAllShips.button"),
                lang));
        buttons.add(Buttons.gray(
                player.factionButtonChecker() + "assignHits_" + tile.getPosition() + "_All",
                Msg.of("combat.unitPick.removeAllUnits.button"),
                lang));
        buttons.add(Buttons.blue("deleteButtons", Msg.of("combat.unitPick.doneRemovingOrSustaining.button"), lang));
        if (buttons.size() >= 24 && !limitOne) return null;
        return buttons;
    }

    private static boolean canCancelAntiFighterBarrageHitOnShips(
            Game game, Player player, UnitHolder unitHolder, UnitKey unitKey) {
        return unitHolder instanceof Space
                && unitKey.unitType() == UnitType.Mech
                && player.hasUnit("nomad_mech")
                && !isLawInPlay(game, "articles_war");
    }

    public static boolean unitCanSustainDamage(Game game, Player player, Tile tile, UnitModel unitModel) {
        String unitBaseType = unitModel.getBaseType();
        return !ButtonHelperAbilities.removesSustainDamage(game, player, tile)
                && !MonumentsBRButtonHandler.removesSustainDamage(game, player, tile)
                && !("warsun".equalsIgnoreCase(unitBaseType) && isLawInPlay(game, "schematics"))
                && (unitModel.getSustainDamage()
                        || ("mech".equalsIgnoreCase(unitBaseType)
                                && !isLawInPlay(game, "articles_war")
                                && player.hasUnit("nomad_mech"))
                        || ("mech".equalsIgnoreCase(unitBaseType)
                                && (player.ownsUnit("purpletf_mech")
                                        || player.hasUnit("naaz_voltron")
                                        || doesPlayerHaveFSHere("nekro_flagship", player, tile)
                                        || doesPlayerHaveFSHere("sigma_nekro_flagship_2", player, tile)))
                        || (!player.isActivePlayer()
                                && game.playerHasLeaderUnlockedOrAlliance(player, "mortheuscommander")
                                && !List.of("fighter", "infantry", "mech").contains(unitBaseType.toLowerCase()))
                        || (doesPlayerHaveFSHere("khrask_flagship", player, tile)
                                && !List.of("fighter", "infantry", "mech").contains(unitBaseType.toLowerCase()))
                        || (player.hasRelic("metalivoidshielding")
                                && !List.of("fighter", "infantry", "mech").contains(unitBaseType.toLowerCase())));
    }

    @ButtonHandler("startThalnos_")
    public static void resolveThalnosStart(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        String pos = buttonID.split("_")[1];
        game.resetThalnosUnits();
        String unitHolderName = buttonID.split("_")[2];
        game.setStoredValue("thalnosInitialHolder", unitHolderName);
        Tile tile = game.getTileByPosition(pos);
        List<Button> buttons = new ArrayList<>(getButtonsForRollingThalnos(
                player, game, tile, tile.getUnitHolders().get(unitHolderName)));
        if ("space".equalsIgnoreCase(unitHolderName)
                && (doesPlayerHaveFSHere("nekro_flagship", player, tile)
                        || doesPlayerHaveFSHere("sigma_nekro_flagship_1", player, tile)
                        || doesPlayerHaveFSHere("sigma_nekro_flagship_2", player, tile))) {
            buttons = new ArrayList<>();
            for (UnitHolder uH : tile.getUnitHolders().values()) {
                buttons.addAll(getButtonsForRollingThalnos(player, game, tile, uH));
            }
        }
        buttons.add(Buttons.blue(
                "rollThalnos_" + tile.getPosition() + "_" + unitHolderName,
                Msg.of("combat.thalnos.rollNow.button"),
                Lang.of(event, game)));
        buttons.add(Buttons.DONT_ROLL_ANYTHING);
        deleteButtonAndDeleteMessageIfEmpty(event);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getChannel(),
                Msg.of("combat.thalnos.chooseUnits").with("player", Arg.player(player, Arg.PlayerForm.REPRESENTATION)),
                Lang.of(event, game),
                game,
                buttons);
    }

    @ButtonHandler("setForThalnos_")
    public static void resolveSetForThalnos(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        String pos = buttonID.split("_")[1];
        String unitHolderName = game.getStoredValue("thalnosInitialHolder");
        Tile tile = game.getTileByPosition(pos);
        List<Button> buttons = new ArrayList<>(getButtonsForRollingThalnos(
                player, game, tile, tile.getUnitHolders().get(unitHolderName)));
        if ("space".equalsIgnoreCase(unitHolderName)
                && (doesPlayerHaveFSHere("nekro_flagship", player, tile)
                        || doesPlayerHaveFSHere("sigma_nekro_flagship_1", player, tile)
                        || doesPlayerHaveFSHere("sigma_nekro_flagship_2", player, tile))) {
            buttons = new ArrayList<>();
            for (UnitHolder uH : tile.getUnitHolders().values()) {
                buttons.addAll(getButtonsForRollingThalnos(player, game, tile, uH));
            }
        }
        buttons.add(Buttons.blue(
                "rollThalnos_" + tile.getPosition() + "_" + unitHolderName,
                Msg.of("combat.thalnos.rollNow.button"),
                Lang.of(event, game)));
        buttons.add(Buttons.DONT_ROLL_ANYTHING);
        String id = buttonID.replace("setForThalnos_", "");
        game.setSpecificThalnosUnit(id, game.getSpecificThalnosUnit(id) + 1);

        StringBuilder message = new StringBuilder(render(
                Msg.of("combat.thalnos.chooseUnitsRerolling")
                        .with("player", Arg.player(player, Arg.PlayerForm.REPRESENTATION)),
                Lang.of(event, game),
                game));
        String state = "healthy";
        for (String unit : game.getThalnosUnits().keySet()) {
            String rep = unit.split("_")[2];
            if (rep.contains("damaged")) {
                state = "damaged";
                rep = rep.replace("damaged", "");
            }
            message.append(render(
                            Msg.of("combat.thalnos.rerollingUnit")
                                    .with("player", emojiArg(player))
                                    .with("count", game.getSpecificThalnosUnit(unit))
                                    .with("state", state)
                                    .with("unit", Arg.raw(rep)),
                            Lang.of(event, game),
                            game))
                    .append('\n');
        }
        List<Button> systemButtons = buttons;
        event.getMessage()
                .editMessage(message.toString())
                .setComponents(turnButtonListIntoActionRowList(systemButtons))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("resolveWarfunding")
    public static void resolveWarfunding(Player player, Game game, String buttonID, ButtonInteractionEvent event) {

        if (!player.getPromissoryNotes().containsKey("war_funding")) {
            MessageHelper.sendMessageToEventChannel(
                    event, Msg.of("combat.warFunding.notHeld").with("player", nameArg(player)), game);
            return;
        }
        if (player.getPromissoryNotesOwned().contains("war_funding")) {
            MessageHelper.sendMessageToEventChannel(
                    event, Msg.of("combat.warFunding.ownNote").with("player", nameArg(player)), game);
            return;
        }
        PromissoryNoteHelper.resolvePNPlay("war_funding", player, game, event);
        String key = "warFundingRolls" + player.getFaction();
        String summary = game.getStoredValue(key);
        SupportedLanguage lang = Lang.of(game);
        StringBuilder msg = new StringBuilder(
                        render(Msg.of("combat.rerolledMisses").with("player", nameArg(player)), lang, game))
                .append('\n');
        for (String part : summary.split(";")) {
            if (!part.contains("_")) {
                continue;
            }
            int numDice = Integer.parseInt(part.split("_")[0]);
            int hitOn = Integer.parseInt(part.split("_")[1]);
            String unit = part.split("_")[2];
            List<Die> resultRolls = DiceHelper.rollDice(hitOn, numDice);
            int hitRolls = DiceHelper.countSuccesses(resultRolls);
            UnitModel unitModel = player.getUnitByBaseType(unit);
            int dieCount = Math.max(1, unitModel.getCombatDieCount());
            String unitRoll = CombatMessageHelper.displayUnitRoll(
                    unitModel,
                    hitOn,
                    0,
                    numDice / dieCount,
                    dieCount,
                    numDice % dieCount,
                    resultRolls,
                    hitRolls,
                    "space");
            msg.append(unitRoll);
        }
        msg.append('\n').append(render(Msg.of("combat.warFunding.opponentNext"), lang, game));
        MessageHelper.sendMessageToChannel(event.getChannel(), msg.toString());
    }

    @ButtonHandler("resolveFireTeam")
    public static void resolveFireTeam(Player player, Game game, String buttonID, ButtonInteractionEvent event) {

        String key = "warFundingRolls" + player.getFaction();
        String summary = game.getStoredValue(key);
        SupportedLanguage lang = Lang.of(game);
        StringBuilder msg = new StringBuilder(
                        render(Msg.of("combat.rerolledMisses").with("player", nameArg(player)), lang, game))
                .append('\n');
        for (String part : summary.split(";")) {
            if (!part.contains("_")) {
                continue;
            }
            int numDice = Integer.parseInt(part.split("_")[0]);
            int hitOn = Integer.parseInt(part.split("_")[1]);
            String unit = part.split("_")[2];
            List<Die> resultRolls = DiceHelper.rollDice(hitOn, numDice);
            int hitRolls = DiceHelper.countSuccesses(resultRolls);
            UnitModel unitModel = player.getUnitByBaseType(unit);
            int dieCount = Math.max(1, unitModel.getCombatDieCount());
            String unitRoll = CombatMessageHelper.displayUnitRoll(
                    unitModel,
                    hitOn,
                    0,
                    numDice / dieCount,
                    dieCount,
                    numDice % dieCount,
                    resultRolls,
                    hitRolls,
                    "space");
            msg.append(unitRoll);
        }
        msg.append('\n').append(render(Msg.of("combat.fireTeam.opponentNext"), lang, game));
        MessageHelper.sendMessageToChannel(event.getChannel(), msg.toString());
        deleteMessage(event);
    }

    @ButtonHandler("rollThalnos_")
    public static void resolveRollForThalnos(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        String pos = buttonID.split("_")[1];
        String unitHolderName = buttonID.split("_")[2];
        Tile tile = game.getTileByPosition(pos);

        String sb = "";
        UnitHolder combatOnHolder = tile.getUnitHolders().get(unitHolderName);
        if (combatOnHolder == null) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.gameplay.missingPlanet")
                                            .with("planet", unitHolderName)
                                            .with("tile", tile.getPosition()),
                                    Lang.of(game),
                                    game));
            return;
        }
        CombatRollType rollType = CombatRollType.combatround;
        Map<UnitModel, Integer> playerUnitsByQuantity =
                CombatRollService.getUnitsInCombat(tile, combatOnHolder, player, event, rollType, game);
        List<UnitModel> units = new ArrayList<>(playerUnitsByQuantity.keySet());
        for (UnitModel unitModel : units) {
            playerUnitsByQuantity.put(unitModel, 0);
            for (String thalnosUnit : game.getThalnosUnits().keySet()) {
                int amount = game.getSpecificThalnosUnit(thalnosUnit);

                String unitName = unitModel.getBaseType();
                thalnosUnit = thalnosUnit.split("_")[2].replace("damaged", "");
                if (thalnosUnit.equals(unitName)) {
                    playerUnitsByQuantity.put(unitModel, amount + playerUnitsByQuantity.get(unitModel));
                }
            }
            if (playerUnitsByQuantity.get(unitModel) == 0) {
                playerUnitsByQuantity.remove(unitModel);
            }
        }

        if (playerUnitsByQuantity.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("common.gameplay.reroll"), Lang.of(game), game));
            return;
        }
        game.setStoredValue("thalnosPlusOne", "true");
        List<UnitHolder> combatHoldersForOpponent = new ArrayList<>(List.of(combatOnHolder));
        Player opponent = CombatRollService.getOpponent(player, combatHoldersForOpponent, game);
        if (opponent == null) {
            opponent = player;
        }
        Map<UnitModel, Integer> opponentUnitsByQuantity =
                CombatRollService.getUnitsInCombat(tile, combatOnHolder, opponent, event, rollType, game);

        TileModel tileModel = TileHelper.getTileById(tile.getTileID());
        List<NamedCombatModifierModel> modifiers = CombatModHelper.getModifiers(
                player,
                opponent,
                playerUnitsByQuantity,
                opponentUnitsByQuantity,
                tileModel,
                game,
                rollType,
                combatOnHolder,
                Constants.COMBAT_MODIFIERS);
        List<NamedCombatModifierModel> extraRolls = CombatModHelper.getModifiers(
                player,
                opponent,
                playerUnitsByQuantity,
                opponentUnitsByQuantity,
                tileModel,
                game,
                rollType,
                Constants.COMBAT_EXTRA_ROLLS);

        // Check for temp mods
        CombatTempModHelper.ensureValidTempMods(player, tileModel, combatOnHolder);
        CombatTempModHelper.initializeNewTempMods(player, tileModel, combatOnHolder);
        List<NamedCombatModifierModel> tempMods =
                new ArrayList<>(CombatTempModHelper.buildCurrentRoundTempNamedModifiers(
                        player, tileModel, combatOnHolder, false, rollType));
        List<NamedCombatModifierModel> tempOpponentMods;
        tempOpponentMods = CombatTempModHelper.buildCurrentRoundTempNamedModifiers(
                opponent, tileModel, combatOnHolder, true, rollType);
        tempMods.addAll(tempOpponentMods);

        CombatMessageHelper.RollHeading heading =
                CombatMessageHelper.rollHeading(player, tile, combatOnHolder, rollType);
        CombatRollService.CombatRollResult roll = CombatRollService.rollForUnitsResult(
                playerUnitsByQuantity,
                extraRolls,
                modifiers,
                tempMods,
                player,
                opponent,
                game,
                rollType,
                event,
                tile,
                combatOnHolder);
        String message = heading.line() + roll.message();
        int h = roll.totalHits();
        FOWCombatThreadMirroring.mirrorCombatMessage(event, player, game, heading.subject(), h);

        MessageHelper.sendMessageToChannel(event.getMessageChannel(), sb);
        if (message.endsWith(";\n")) {
            message = message.substring(0, message.length() - 2);
        }
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), message);
        if (!game.isFowMode() && combatOnHolder instanceof Planet && h > 0 && opponent != player) {
            SupportedLanguage lang = Lang.of(event, game);
            List<Button> buttons = new ArrayList<>();
            String factionChecker = "FFCC_" + opponent.getFaction() + "_";
            buttons.add(Buttons.green(
                    factionChecker + AutoAssignGroundHitsButtonIds.format(combatOnHolder.getName(), h),
                    Msg.of("combat.hits.autoAssign.button").with("count", Arg.count(h)),
                    lang));
            buttons.add(Buttons.declineDeleteButtons(lang));
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getMessageChannel(),
                    Msg.of("combat.hits.mayAutoassign")
                            .with("player", Arg.player(opponent, Arg.PlayerForm.UNFOGGED))
                            .with("count", Arg.count(h)),
                    lang,
                    game,
                    buttons);
        } else {
            if (!game.isFowMode() && opponent != player) {
                SupportedLanguage lang = Lang.of(event, game);
                String msg = "\n"
                        + render(
                                Msg.of("combat.hits.suffered")
                                        .with("player", Arg.raw(opponent.getRepresentation(true, true, true, true)))
                                        .with("count", Arg.count(h)),
                                lang,
                                game);
                MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg);
                List<Button> buttons = new ArrayList<>();
                if (h > 0) {
                    int round;
                    String combatName = "combatRoundTracker" + opponent.getFaction() + tile.getPosition()
                            + combatOnHolder.getName();
                    if (game.getStoredValue(combatName).isEmpty()) {
                        round = 1;
                    } else {
                        round = Integer.parseInt(game.getStoredValue(combatName)) + 1;
                    }
                    int round2;
                    String combatName2 =
                            "combatRoundTracker" + player.getFaction() + tile.getPosition() + combatOnHolder.getName();
                    if (game.getStoredValue(combatName2).isEmpty()) {
                        round2 = 1;
                    } else {
                        round2 = Integer.parseInt(game.getStoredValue(combatName2));
                    }
                    if (round2 > round) {
                        buttons.add(Buttons.blue(
                                "combatRoll_" + tile.getPosition() + "_" + combatOnHolder.getName(),
                                Msg.of("combat.hits.rollNextRound.button")
                                        .with("round", Arg.raw(String.valueOf(round))),
                                lang));
                    }
                    String factionChecker = "FFCC_" + opponent.getFaction() + "_";
                    buttons.add(Buttons.green(
                            factionChecker + "autoAssignSpaceHits_" + tile.getPosition() + "_" + h,
                            Msg.of("combat.hits.autoAssign.button").with("count", Arg.count(h)),
                            lang));
                    buttons.add(Buttons.red(
                            "getDamageButtons_" + tile.getPosition() + "deleteThis_spacecombat",
                            Msg.of("combat.hits.manualAssign.button").with("count", Arg.count(h)),
                            lang));
                    buttons.add(Buttons.gray(
                            factionChecker + "cancelSpaceHits_" + tile.getPosition() + "_" + h,
                            Msg.of("combat.hits.cancel.button"),
                            lang));

                    String msg2 = render(
                                    Msg.of("combat.hits.mayAutomaticallyAssign")
                                            .with("player", Arg.player(opponent, Arg.PlayerForm.REPRESENTATION_NO_PING))
                                            .with("count", Arg.count(h)),
                                    lang,
                                    game)
                            + " "
                            + ButtonHelperModifyUnits.autoAssignSpaceCombatHits(opponent, game, tile, h, event, true);
                    MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), msg2, buttons);
                }
            }
        }
        game.setStoredValue("thalnosPlusOne", "false");
        deleteMessage(event);
    }

    private static Msg thalnosRollLabel(UnitModel unitModel, String state, String planet) {
        return Msg.of("combat.thalnos.rollUnit.button")
                .with("unit", Arg.raw(unitModel.getBaseType()))
                .with("state", Arg.raw(state))
                .with("where", Arg.raw(planet.isEmpty() ? "space" : "planet"))
                .with("planet", Arg.raw(planet));
    }

    private static List<Button> getButtonsForRollingThalnos(
            Player player, Game game, Tile tile, UnitHolder unitHolder) {
        String factionChecker = player.factionButtonChecker();
        SupportedLanguage lang = Lang.forCorrectChannel(player);
        List<Button> buttons = new ArrayList<>();
        Map<UnitKey, Integer> units = unitHolder.getUnits();
        if (unitHolder instanceof Planet) {
            for (Map.Entry<UnitKey, Integer> unitEntry : units.entrySet()) {
                if (!player.unitBelongsToPlayer(unitEntry.getKey())) continue;
                UnitModel unitModel = player.getUnitFromUnitKey(unitEntry.getKey());
                if (unitModel == null) continue;
                UnitKey unitKey = unitEntry.getKey();
                String unitName = unitKey.unitName();
                if (!unitModel.getIsGroundForce()) {
                    continue;
                }
                int damagedUnits = 0;
                if (unitHolder.getUnitDamage() != null
                        && unitHolder.getUnitDamage().get(unitKey) != null) {
                    damagedUnits = unitHolder.getUnitDamage().get(unitKey);
                }
                int totalUnits = unitEntry.getValue() - damagedUnits;
                totalUnits -=
                        game.getSpecificThalnosUnit(tile.getPosition() + "_" + unitHolder.getName() + "_" + unitName);
                if (totalUnits > 0) {
                    String buttonID = factionChecker + "setForThalnos_" + tile.getPosition() + "_"
                            + unitHolder.getName() + "_" + unitName;
                    buttons.add(Buttons.red(
                            buttonID,
                            thalnosRollLabel(
                                    unitModel, "healthy", Helper.getPlanetRepresentation(unitHolder.getName(), game)),
                            lang,
                            unitModel.getUnitEmoji()));
                }
                damagedUnits -= game.getSpecificThalnosUnit(
                        tile.getPosition() + "_" + unitHolder.getName() + "_" + unitName + "damaged");
                if (damagedUnits > 0) {
                    String buttonID = factionChecker + "setForThalnos_" + tile.getPosition() + "_"
                            + unitHolder.getName() + "_" + unitName + "damaged";
                    buttons.add(Buttons.red(
                            buttonID,
                            thalnosRollLabel(
                                    unitModel,
                                    "damagedOnPlanet",
                                    Helper.getPlanetRepresentation(unitHolder.getName(), game)),
                            lang,
                            unitModel.getUnitEmoji()));
                }
            }
        } else {
            for (Map.Entry<UnitKey, Integer> unitEntry : units.entrySet()) {
                if (!player.unitBelongsToPlayer(unitEntry.getKey())) continue;
                UnitModel unitModel = player.getUnitFromUnitKey(unitEntry.getKey());
                if (unitModel == null) continue;
                UnitKey key = unitEntry.getKey();
                String unitName = key.unitName();
                int totalUnits = unitEntry.getValue();
                int damagedUnits = 0;
                if (unitHolder.getUnitDamage() != null
                        && unitHolder.getUnitDamage().get(key) != null) {
                    damagedUnits = unitHolder.getUnitDamage().get(key);
                }
                totalUnits -= damagedUnits;
                damagedUnits -= game.getSpecificThalnosUnit(
                        tile.getPosition() + "_" + unitHolder.getName() + "_" + unitName + "damaged");
                if (damagedUnits > 0) {
                    Button validTile2 = Buttons.red(
                            factionChecker + "setForThalnos_" + tile.getPosition() + "_" + unitHolder.getName() + "_"
                                    + unitName + "damaged",
                            thalnosRollLabel(unitModel, "damaged", ""),
                            lang,
                            unitModel.getUnitEmoji());
                    buttons.add(validTile2);
                }
                totalUnits -=
                        game.getSpecificThalnosUnit(tile.getPosition() + "_" + unitHolder.getName() + "_" + unitName);
                if (totalUnits > 0) {
                    Button validTile2 = Buttons.red(
                            factionChecker + "setForThalnos_" + tile.getPosition() + "_" + unitHolder.getName() + "_"
                                    + unitName,
                            thalnosRollLabel(unitModel, "healthy", ""),
                            lang,
                            unitModel.getUnitEmoji());
                    buttons.add(validTile2);
                }
            }
        }
        return buttons;
    }

    private static List<Button> getUserSetupButtons(Game game) {
        List<Button> buttons = new ArrayList<>();
        for (Player player : game.getPlayers().values()) {
            String userId = player.getUserID();
            if (!player.isRealPlayer() || player.getSo() < 1) {
                buttons.add(Buttons.green("setupStep1_" + userId, player.getUserName()));
            }
        }
        return buttons;
    }

    private static List<Button> getFactionSetupButtons(Game game, String buttonID) {
        String userId = buttonID.split("_")[1];
        List<Button> buttons = new ArrayList<>();
        List<FactionModel> factionsOnMap = Mapper.getFactionsValues().stream()
                .filter(f -> game.getTile(f.getHomeSystem()) != null)
                .filter(f -> game.getPlayerFromColorOrFaction(f.getAlias()) == null)
                .toList();
        List<FactionModel> allFactions = Mapper.getFactionsValues().stream()
                .filter(f -> f.getSource().isOfficial()
                        || (game.isDiscordantStarsMode() && f.getSource().isDs())
                        || (game.isBlueReverieMode() && f.getSource().isBr())
                        || (game.isTkNovaCup() && f.getSource() == ComponentSource.tk_nova_cup))
                .filter(f -> game.getPlayerFromColorOrFaction(f.getAlias()) == null)
                .sorted((f1, f2) -> factionsOnMap.contains(f1)
                        ? (factionsOnMap.contains(f2) ? 0 : -1)
                        : (factionsOnMap.contains(f2) ? 1 : 0))
                .toList();

        List<ComponentSource> tfSources = List.of(ComponentSource.twilights_fall, ComponentSource.tk_nova_cup);
        Set<String> factionsComplete = new HashSet<>();
        for (FactionModel faction : allFactions) {
            String factionId = faction.getAlias();
            if ("neutral".equals(factionId)) continue;
            if (game.getPlayerFromColorOrFaction(factionId) == null) {
                String name = Mapper.getLocalizedText()
                        .field(ModelType.FACTION, factionId, "name", faction.getFactionName(), Lang.of(game));
                if (factionId.contains("keleres")) {
                    factionId = "keleres";
                    name = Mapper.getLocalizedText()
                            .shortName(ModelType.FACTION, faction.getAlias(), "The Council Keleres", Lang.of(game));
                }
                if (factionsComplete.contains(factionId)) continue;
                if (!game.isTwilightsFallMode() && tfSources.contains(faction.getSource())) continue;
                if (game.isTwilightsFallMode() && !tfSources.contains(faction.getSource())) continue;
                buttons.add(Buttons.green(
                        "setupStep2_" + userId + "_" + factionId, name, FactionEmojis.getFactionIcon(factionId)));
            }

            factionsComplete.add(factionId);
        }
        return buttons;
    }

    public static boolean isNumeric(String strNum) {
        if (strNum == null) return false;
        try {
            Long.parseLong(strNum);
            return true;
        } catch (NumberFormatException nfe) {
            return false;
        }
    }

    private static List<Button> getColorSetupButtons(Game game, String buttonID) {
        List<Button> buttons = new ArrayList<>();
        String userId = buttonID.split("_")[1];
        String factionId = buttonID.split("_")[2];
        List<ColorModel> unusedColors = GameColorsService.getUnusedColors(game).stream()
                .filter(color -> ColorChangeHelper.isColorAllowedForPlayer(color.getName(), userId, game))
                .toList();

        List<ColorModel> factionPrefColors = Mapper.getFaction(factionId).getPreferredColours().stream()
                .map(Mapper::getColor)
                .toList();
        for (ColorModel color : factionPrefColors) {
            if (color != null && unusedColors.contains(color)) {
                String colorName = color.getName();
                Emoji colorEmoji = color.getEmoji();
                String step3id = "setupStep3_" + userId + "_" + factionId + "_" + colorName;
                buttons.add(Buttons.green(step3id, colorName).withEmoji(colorEmoji));
            }
        }

        List<ColorModel> unusedPrefColors = GameColorsService.getUnusedColorsWithBaseColorsFirst(game);
        unusedPrefColors = ColourHelper.sortColours(factionId, unusedPrefColors);
        for (ColorModel color : unusedPrefColors) {
            if (factionPrefColors.contains(color) || !unusedColors.contains(color)) {
                continue;
            }
            String colorName = color.getName();
            Emoji colorEmoji = color.getEmoji();
            String step3id = "setupStep3_" + userId + "_" + factionId + "_" + colorName;
            buttons.add(Buttons.green(step3id, colorName).withEmoji(colorEmoji));
        }
        return buttons;
    }

    public static void offerPlayerSetupButtons(MessageChannel channel, Game game) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green("startPlayerSetup", Msg.of("setup.player.start.button"), Lang.of(game)));
        Msg message = Msg.of("setup.player.start");
        for (Player player : game.getPlayers().values()) {
            try {
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(), message.with("player", player.getRepresentation()), game, buttons);
            } catch (Exception e) {
                BotLogger.error(
                        new LogOrigin(game), "Failing to set up player #cards-info thread in " + game.getName(), e);
            }
        }
    }

    public static void offerRedTapeButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (String poS : game.getPublicObjectives1Peekable()) {
            buttons.add(Buttons.green(
                    "cutTape_" + poS, Mapper.getPublicObjective(poS).localizedName(Lang.forCorrectChannel(player))));
        }
        for (String poS : game.getPublicObjectives2Peekable()) {
            buttons.add(Buttons.green(
                    "cutTape_" + poS, Mapper.getPublicObjective(poS).localizedName(Lang.forCorrectChannel(player))));
        }

        sendToCorrectChannel(player, Msg.of("status.redTape.chooseObjective").with("player", nameArg(player)), buttons);
    }

    @ButtonHandler("cutTape_")
    public static void cutTape(Game game, String buttonID, ButtonInteractionEvent event) {
        String poID = buttonID.replace("cutTape_", "");
        int location = 1;
        deleteMessage(event);
        List<String> po1s = new ArrayList<>(game.getPublicObjectives1Peekable());
        for (String poS : po1s) {
            if (poS.equalsIgnoreCase(poID)) {
                game.swapStage1(1, location);
                Map.Entry<String, Integer> objective = game.revealStage1();
                PublicObjectiveModel po = Mapper.getPublicObjective(objective.getKey());
                MessageHelper.sendMessageToChannel(
                        game.getMainGameChannel(),
                        Msg.of("status.redTape.scorable")
                                .with("ping", Arg.raw(game.getPing()))
                                .with("stage", 1),
                        game);
                game.getMainGameChannel()
                        .sendMessageEmbeds(po.getRepresentationEmbed(Lang.of(game)))
                        .queue(m -> m.pin().queue(Consumers.nop(), BotLogger::catchRestError));
                return;
            }
            location++;
        }
        location = 1;
        List<String> po2s = new ArrayList<>(game.getPublicObjectives2Peekable());
        for (String poS : po2s) {
            if (poS.equalsIgnoreCase(poID)) {
                game.swapStage2(1, location);
                Map.Entry<String, Integer> objective = game.revealStage2();
                PublicObjectiveModel po = Mapper.getPublicObjective(objective.getKey());
                MessageHelper.sendMessageToChannel(
                        game.getMainGameChannel(),
                        Msg.of("status.redTape.scorable")
                                .with("ping", Arg.raw(game.getPing()))
                                .with("stage", 2),
                        game);
                game.getMainGameChannel()
                        .sendMessageEmbeds(po.getRepresentationEmbed(Lang.of(game)))
                        .queue(m -> m.pin().queue(Consumers.nop(), BotLogger::catchRestError));
                return;
            }
            location++;
        }
    }

    @ButtonHandler("startPlayerSetup")
    public static void resolveSetupStep0(Player player, Game game) {
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                Msg.of("setup.player.choose").with("player", player.getRepresentation()),
                game,
                getUserSetupButtons(game));
    }

    public static List<Button> getGainAndLoseCCButtons(Player player) {
        List<Button> buttons = getGainCCButtons(player);
        buttons.removeIf(b -> !b.getCustomId().startsWith("increase_")); // remove the wiring buttons
        buttons.addAll(getLoseCCButtons(player, DoneButtonKind.GAINING_CC, false)); // add the redistro buttons
        return buttons;
    }

    public static List<Button> getGainCCButtons(Player player) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(
                player.factionButtonChecker() + "increase_tactic_cc",
                Msg.of("common.tokens.gainTactic.button"),
                Lang.of(player)));
        buttons.add(Buttons.green(
                player.factionButtonChecker() + "increase_fleet_cc",
                Msg.of("common.tokens.gainFleet.button"),
                Lang.of(player)));
        buttons.add(Buttons.green(
                player.factionButtonChecker() + "increase_strategy_cc",
                Msg.of("common.tokens.gainStrategy.button"),
                Lang.of(player)));
        buttons.add(DoneButtonKind.GAINING_CC.bareRed(player.factionButtonChecker(), Lang.of(player)));
        buttons.add(Buttons.gray(
                player.factionButtonChecker() + "resetCCs", Msg.of("common.tokens.reset.button"), Lang.of(player)));
        player.getGame().setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation());
        return buttons;
    }

    public static List<Button> getLoseCCButtons(Player player) {
        return getLoseCCButtons(player, DoneButtonKind.LOSING_CC, true);
    }

    private static List<Button> getLoseCCButtons(Player player, DoneButtonKind doneKind, boolean includeMahact) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.red(
                player.factionButtonChecker() + "decrease_tactic_cc",
                Msg.of("common.tokens.loseTactic.button"),
                Lang.of(player)));
        buttons.add(Buttons.red(
                player.factionButtonChecker() + "decrease_fleet_cc",
                Msg.of("common.tokens.loseFleet.button"),
                Lang.of(player)));
        if (includeMahact) {
            buttons.addAll(MahactTokenService.removeFleetTokenOptions(player.getGame(), player, false, true));
        }
        buttons.add(Buttons.red(
                player.factionButtonChecker() + "decrease_strategy_cc",
                Msg.of("common.tokens.loseStrategy.button"),
                Lang.of(player)));
        buttons.add(doneKind.bareRed(player.factionButtonChecker(), Lang.of(player)));
        buttons.add(Buttons.gray(
                player.factionButtonChecker() + "resetCCs", Msg.of("common.tokens.reset.button"), Lang.of(player)));
        player.getGame().setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation());
        return buttons;
    }

    public static List<Button> getLoseFleetCCButtons(Player player) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.red(
                player.factionButtonChecker() + "decrease_fleet_cc",
                Msg.of("common.tokens.loseFleet.button"),
                Lang.of(player)));
        buttons.addAll(MahactTokenService.removeFleetTokenOptions(player.getGame(), player, false, true));
        buttons.add(DoneButtonKind.LOSING_FLEET.bareRed(player.factionButtonChecker(), Lang.of(player)));
        return buttons;
    }

    @ButtonHandler("setupStep1_")
    public static void resolveSetupStep1(Game game, ButtonInteractionEvent event, String buttonID) {
        if (game.isTestBetaFeaturesMode()) {
            SelectFaction.offerFactionSelectionMenu(event);
            return;
        }

        String userId = buttonID.split("_")[1];
        deleteMessage(event);
        List<Button> buttons = getFactionSetupButtons(game, buttonID);
        if (buttons.size() <= 25) {
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getChannel(), Msg.of("setup.player.faction"), game, buttons);
            return;
        }
        List<Button> newButtons = new ArrayList<>();
        int maxBefore = -1;
        long numberOfHomes = Mapper.getFactionsValues().stream()
                .filter(f -> game.getTile(f.getHomeSystem()) != null)
                .filter(f -> game.getPlayerFromColorOrFaction(f.getAlias()) == null)
                .count();
        if (numberOfHomes <= 0) {
            numberOfHomes = 22;
        } else {
            numberOfHomes -= 1;
        }

        for (int x = 0; x < buttons.size(); x++) {
            if (x <= maxBefore + numberOfHomes) {
                newButtons.add(buttons.get(x));
            }
        }
        newButtons.add(Buttons.gray(
                "setupStep2_" + userId + "_" + (maxBefore + numberOfHomes) + "!",
                Msg.of("setup.player.moreFactions.button"),
                Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                event.getChannel(), Msg.of("setup.player.faction"), game, newButtons);
    }

    @ButtonHandler("setupStep2_")
    public static void resolveSetupStep2(Game game, GenericInteractionCreateEvent event, String buttonID) {
        String userId = buttonID.split("_")[1];
        String factionId = buttonID.split("_")[2];
        if (event instanceof ButtonInteractionEvent) {
            ((ComponentInteraction) event).getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        }
        if (factionId.contains("!")) {
            List<Button> buttons = getFactionSetupButtons(game, buttonID);
            List<Button> newButtons = new ArrayList<>();
            int maxBefore = Integer.parseInt(factionId.replace("!", ""));
            for (int x = 0; x < buttons.size(); x++) {
                if (x > maxBefore && x < (maxBefore + 23)) {
                    newButtons.add(buttons.get(x));
                }
            }
            int additionalMax = Math.min(buttons.size(), maxBefore + 22);
            if (additionalMax != buttons.size()) {
                newButtons.add(Buttons.gray(
                        "setupStep2_" + userId + "_" + (maxBefore + 22) + "!",
                        Msg.of("setup.player.moreFactions.button"),
                        Lang.of(game)));
            } else {
                newButtons.add(Buttons.gray(
                        "setupStep2_" + userId + "_-1!", Msg.of("setup.player.back.button"), Lang.of(game)));
            }
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getMessageChannel(), Msg.of("setup.player.faction"), game, newButtons);
            return;
        }
        if ("keleres".equalsIgnoreCase(factionId)) {
            List<Button> newButtons = new ArrayList<>();
            newButtons.add(Buttons.green(
                    "setupStep2_" + userId + "_keleresa",
                    Mapper.getLocalizedText()
                            .field(ModelType.FACTION, "keleresa", "name", "Keleres Argent", Lang.of(game)),
                    FactionEmojis.Argent));
            newButtons.add(Buttons.green(
                    "setupStep2_" + userId + "_keleresm",
                    Mapper.getLocalizedText()
                            .field(ModelType.FACTION, "keleresm", "name", "Keleres Mentak", Lang.of(game)),
                    FactionEmojis.Mentak));
            newButtons.add(Buttons.green(
                    "setupStep2_" + userId + "_keleresx",
                    Mapper.getLocalizedText()
                            .field(ModelType.FACTION, "keleresx", "name", "Keleres Xxcha", Lang.of(game)),
                    FactionEmojis.Xxcha));
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getMessageChannel(), Msg.of("setup.player.keleres"), game, newButtons);
            return;
        }
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("setup.player.chosenFaction").with("faction", new Arg.Model(ModelType.FACTION, factionId)),
                game);
        offerColorSetupButtons(game, event, buttonID, userId, factionId);
    }

    private static void offerColorSetupButtons(
            Game game, GenericInteractionCreateEvent event, String buttonID, String userId, String factionId) {
        List<Button> buttons = getColorSetupButtons(game, buttonID);
        List<Button> newButtons = new ArrayList<>();
        int maxBefore = -1;
        for (int x = 0; x < buttons.size(); x++) {
            if (x < maxBefore + 23) {
                newButtons.add(buttons.get(x));
            }
        }
        newButtons.add(Buttons.gray(
                "setupStep3_" + userId + "_" + factionId + "_" + (maxBefore + 22) + "!",
                Msg.of("setup.player.moreColors.button"),
                Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), Msg.of("setup.player.playerColor"), game, newButtons);
    }

    private static List<Button> getSpeakerSetupButtons(Game game, String buttonID) {
        List<Button> buttons = new ArrayList<>();
        String userId = buttonID.split("_")[1];
        String factionId = buttonID.split("_")[2];
        String color = buttonID.split("_")[3];
        String pos = buttonID.split("_")[4];
        buttons.add(Buttons.green(
                "setupStep5_" + userId + "_" + factionId + "_" + color + "_" + pos + "_yes",
                Msg.of("setup.player.speaker.button"),
                Lang.of(game)));
        buttons.add(Buttons.green(
                "setupStep5_" + userId + "_" + factionId + "_" + color + "_" + pos + "_no",
                Msg.of("common.no.button"),
                Lang.of(game)));
        return buttons;
    }

    @ButtonHandler("setupStep3_")
    public static void resolveSetupStep3(Game game, ButtonInteractionEvent event, String buttonID) {
        String userId = buttonID.split("_")[1];
        String factionId = buttonID.split("_")[2];
        String color = buttonID.split("_")[3];
        deleteMessage(event);
        if (color.contains("!")) {
            List<Button> buttons = getColorSetupButtons(game, buttonID);
            List<Button> newButtons = new ArrayList<>();
            int maxBefore = Integer.parseInt(color.replace("!", ""));
            for (int x = 0; x < buttons.size(); x++) {
                if (x > maxBefore && x < (maxBefore + 23)) {
                    newButtons.add(buttons.get(x));
                }
            }
            int additionalMax = Math.min(buttons.size(), maxBefore + 22);
            if (additionalMax != buttons.size()) {
                newButtons.add(Buttons.gray(
                        "setupStep3_" + userId + "_" + factionId + "_" + (maxBefore + 22) + "!",
                        Msg.of("setup.player.moreColors.button"),
                        Lang.of(game)));
            } else {
                newButtons.add(Buttons.gray(
                        "setupStep3_" + userId + "_" + factionId + "_-1!",
                        Msg.of("setup.player.back.button"),
                        Lang.of(game)));
            }
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getChannel(), Msg.of("setup.player.color"), game, newButtons);
            return;
        }
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(), Msg.of("setup.player.chosenColor").with("color", color), game);

        List<Button> buttons = new ArrayList<>();

        for (Tile tile : game.getTileMap().values()) {
            FactionModel fModel = Mapper.getFaction(factionId);
            if (fModel.getHomeSystem().equalsIgnoreCase(tile.getTileID())) {
                resolveSetupStep4And5(
                        game, event, "setupStep4_" + userId + "_" + factionId + "_" + color + "_" + tile.getPosition());
                return;
            }
            if (tile.getTileModel().getTileBack() == TileBack.GREEN) {
                String rep = tile.getRepresentation();
                if (rep == null || rep.isEmpty()) {
                    rep = tile.getTileID() + "(" + tile.getPosition() + ")";
                }
                buttons.add(Buttons.green(
                        "setupStep4_" + userId + "_" + factionId + "_" + color + "_" + tile.getPosition(), rep));
            }
        }
        MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), Msg.of("setup.player.home"), game, buttons);
    }

    @ButtonHandler("setupStep4_")
    @ButtonHandler("setupStep5_")
    private static void resolveSetupStep4And5(Game game, ButtonInteractionEvent event, String buttonID) {
        String userId = buttonID.split("_")[1];
        String factionId = buttonID.split("_")[2];
        String color = buttonID.split("_")[3];
        if ("null".equals(color)) color = null;
        String pos = buttonID.split("_")[4];
        Player currentSpeaker = game.getPlayer(game.getSpeakerUserID());
        Player player = game.getPlayer(userId);
        String[] buttonTokens = buttonID.split("_");
        if (buttonTokens.length == 6 || currentSpeaker != null) {
            boolean buttonSetSpeaker = currentSpeaker == null && "yes".equalsIgnoreCase(buttonTokens[5]);
            PlayerSetupState setupState = new PlayerSetupState(color, factionId, pos, buttonSetSpeaker);
            PlayerSetupService.setupPlayer(setupState, player, game, event);
        } else {
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getChannel(), Msg.of("setup.player.speaker"), game, getSpeakerSetupButtons(game, buttonID));
        }
        deleteMessage(event);
    }

    /**
     * Check all colors in the active game and print out errors and possible
     * solutions if any have too low of a luminance variation
     */
    public static void resolveSetupColorChecker(Game game) {
        record Collision(Player p1, Player p2, double contrast) {}

        List<Player> players = game.getRealPlayers();
        List<Collision> issues = new ArrayList<>();
        for (int i = 0; i < players.size(); i++) {
            Player p1 = players.get(i);
            ColorModel c1 = Mapper.getColor(p1.getColor());
            for (int j = i + 1; j < players.size(); j++) {
                Player p2 = players.get(j);
                ColorModel c2 = Mapper.getColor(p2.getColor());

                double contrast = c1.contrastWith(c2);
                if (contrast < 2.5) {
                    Collision e1 = new Collision(p1, p2, contrast);
                    issues.add(e1);
                }
            }
        }

        if (issues.isEmpty()) return;

        StringBuilder sb =
                new StringBuilder(render(Msg.of("setup.colorContrast.title"), Lang.of(game), game)).append('\n');
        for (Collision issue : issues) {
            sb.append("> ")
                    .append(issue.p1.getRepresentation(false, false))
                    .append(" & ")
                    .append(issue.p2.getRepresentation(false, false))
                    .append("  -> ");
            sb.append(render(
                    Msg.of("setup.colorContrast.ratio")
                            .with("ratio", Arg.raw("1:" + issue.contrast))
                            .with("severity", issue.contrast < 2 ? "bad" : "low"),
                    Lang.of(game),
                    game));
            sb.append('\n');
        }

        MessageHelper.sendMessageToChannel(game.getActionsChannel(), sb.toString());
    }

    public static String getUnitHolderRep(UnitHolder unitHolder, Tile tile, Game game) {
        String name = unitHolder.getName();
        if ("space".equalsIgnoreCase(name)) {
            name = render(
                    Msg.of("tactical.spaceArea").with("system", Arg.raw(tile.getRepresentation())),
                    Lang.of(game),
                    game);
        } else {
            if (unitHolder instanceof Planet) {
                name = Helper.getPlanetRepresentation(name, game);
            }
        }
        return name;
    }

    public static Set<Tile> getTilesOfUnitsWithProduction(Player player, Game game) {
        Set<Tile> tiles = new HashSet<>();
        for (Tile tile : game.getTileMap().values()) {
            if (Helper.getProductionValue(player, game, tile, false, true) > 0) {
                tiles.add(tile);
            }
        }

        return tiles;
    }

    public static void increasePingCounter(Game reference, String playerID) {
        int count;
        if (reference.getStoredValue("pingsFor" + playerID).isEmpty()) {
            count = 1;
        } else {
            count = Integer.parseInt(reference.getStoredValue("pingsFor" + playerID)) + 1;
        }
        reference.setStoredValue("pingsFor" + playerID, "" + count);
    }

    public static List<Tile> getTilesOfUnitsWithBombard(Player player, Game game) {
        return game.getTileMap().values().stream()
                .filter(tile ->
                        tile.containsPlayersUnitsWithModelCondition(player, unit -> unit.getBombardDieCount() > 0))
                .toList();
    }

    public static List<Button> getButtonsForStellar(Player player, Game game) {
        String factionChecker = player.factionButtonChecker();
        List<Button> buttons = new ArrayList<>();
        List<Tile> tilesWithBombard = getTilesOfUnitsWithBombard(player, game);
        if (tilesWithBombard.isEmpty()) {
            return buttons;
        }
        // TODO: should a smothered first bombard tile be skipped here too, like in the loop below?
        Set<String> adjacentTiles = FoWHelper.getAdjacentTilesAndNotThisTile(
                game, tilesWithBombard.getFirst().getPosition(), player, false);
        for (Tile tile : tilesWithBombard) {
            if (isTileSmothered(game, tile, player)) {
                continue;
            }
            adjacentTiles.addAll(FoWHelper.getAdjacentTilesAndNotThisTile(game, tile.getPosition(), player, false));
        }
        for (String pos : adjacentTiles) {
            Tile tile = game.getTileByPosition(pos);
            for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
                if (unitHolder instanceof Planet planet) {
                    if (planet.isSpaceStation(game)) {
                        continue;
                    }
                    if ((!player.getPlanetsAllianceMode().contains(planet.getName())
                                    && !isPlanetLegendaryOrHome(unitHolder.getName(), game, false, player)
                                    && !game.mecatols().contains(planet.getName()))
                            || game.isWildWildGalaxyMode()) {
                        buttons.add(Buttons.green(
                                factionChecker + "stellarConvert_" + planet.getName(),
                                Msg.of("explore.relic.stellarConverter.convert.button")
                                        .with("planet", planetArg(planet.getName(), game)),
                                Lang.forCorrectChannel(player)));
                    }
                }
            }
        }
        return buttons;
    }

    public static boolean doesPlayerControlRexOrOpponentHS(Player player, Game game) {
        if (player.getPlanets().contains("mr") || player.getPlanets().contains("mrte")) {
            return true;
        }
        for (Player opponent : game.getRealPlayersNDummies()) {
            if (opponent == player) {
                continue;
            }
            Tile tile = opponent.getHomeSystemTile();
            if (tile != null) {
                for (UnitHolder uH : tile.getPlanetUnitHolders()) {
                    if (player.getPlanets().contains(uH.getName())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public static List<Button> getButtonsForConventions(Player player, Game game) {
        String factionChecker = player.factionButtonChecker();
        List<Button> buttons = new ArrayList<>();
        List<Tile> tilesWithBombard = getTilesOfUnitsWithBombard(player, game);
        for (Tile tile : tilesWithBombard) {
            for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
                if (unitHolder instanceof Planet planet) {
                    if (!player.getPlanetsAllianceMode().contains(planet.getName())) {
                        buttons.add(Buttons.green(
                                factionChecker + "stellarConvert_" + planet.getName(),
                                Msg.of("agenda.conventionsOfWar.purge.button")
                                        .with("planet", planetArg(planet.getName(), game)),
                                Lang.forCorrectChannel(player)));
                    }
                }
            }
        }
        return buttons;
    }

    public static int getNumberOfGravRiftsPlayerIsIn(Player player, Game game) {
        return (int) game.getTileMap().values().stream()
                .filter(tile -> tile.isGravityRift(game, player) && tile.containsPlayersUnits(player))
                .count();
    }

    public static List<Button> getButtonsForRepairingUnitsInASystem(Player player, Tile tile) {
        List<Button> buttons = new ArrayList<>();
        for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
            for (UnitKey unitKey : unitHolder.getUnitKeys()) {
                if (!player.unitBelongsToPlayer(unitKey)) continue;
                UnitModel unitModel = player.getUnitFromUnitKey(unitKey);
                if (unitModel == null) continue;

                for (UnitState state : UnitState.values()) {
                    int amt = unitHolder.getUnitCountForState(unitKey, state);
                    if (!state.isDamaged() || amt == 0) continue;

                    for (int x = 1; x <= amt && x <= 2; x++) {
                        buttons.add(buildRepairUnitButton(player, tile, unitHolder, state, unitKey, x));
                    }
                }
            }
        }
        buttons.add(Buttons.blue(
                "deleteButtons", Msg.of("combat.unitPick.doneRepairing.button"), Lang.forCorrectChannel(player)));
        return buttons;
    }

    public static void showFeatureType(GenericInteractionCreateEvent event, Game game, DisplayType feature) {
        if (game.isFowMode()) {
            ShowGameService.showFeature(game, event, feature);
            return;
        }
        MapRenderPipeline.queue(
                game,
                event,
                feature,
                fileUpload -> MessageHelper.sendFileUploadToChannel(event.getMessageChannel(), fileUpload));
    }

    public static List<Player> getPlayersWithPds2Cover(Player targetPlayer, Game game, String tilePos) {
        Set<String> adjTiles = new HashSet<>();
        Tile targetTile = game.getTileByPosition(tilePos);
        Map<Player, Set<String>> reachingTarget = new HashMap<>();
        for (Player p2 : game.getRealPlayers()) {
            Set<String> reaching = Adjacency.of(game, p2).withSelf().into(tilePos);
            reachingTarget.put(p2, reaching);
            adjTiles.addAll(reaching);
            adjTiles.addAll(ValhavnUnitHandler.getSleipnirPdsCoverageSystems(game, p2, targetTile));
        }
        List<Player> playersWithPds2 = new ArrayList<>();

        if (game.getTileByPosition(tilePos) != null
                && game.getTileByPosition(tilePos).isScar(game)
                && !targetPlayer.hasTech("dsxinystar")) {
            return playersWithPds2;
        }
        if (FoWHelper.otherPlayersHaveShipsInSystem(targetPlayer, game.getTileByPosition(tilePos), game)
                && targetPlayer.hasAbility("starfall_gunnery")
                && checkNumberNonFighterShipsWithoutSpaceCannon(targetPlayer, game.getTileByPosition(tilePos)) > 0) {
            playersWithPds2.add(targetPlayer);
        }

        if (FoWHelper.otherPlayersHaveShipsInSystem(targetPlayer, game.getTileByPosition(tilePos), game)
                && targetPlayer.hasTech("tf-kinematicstarfall")
                && checkNumberNonFighterShipsWithoutSpaceCannon(targetPlayer, game.getTileByPosition(tilePos)) > 0) {
            playersWithPds2.add(targetPlayer);
        }
        Tile activeTile = game.getTileByPosition(tilePos);
        if (FoWHelper.otherPlayersHaveShipsInSystem(targetPlayer, activeTile, game)
                && ArcanumTechHandler.hasSigilOfTransmutation(game, targetPlayer, activeTile)) {
            playersWithPds2.add(targetPlayer);
        }
        for (Player mercenary : game.getRealPlayers()) {
            if (!playersWithPds2.contains(mercenary)
                    && ZephyrionAbilityHandler.hasMercenaryDefenseContractCoverage(game, mercenary, activeTile)) {
                playersWithPds2.add(mercenary);
            }
        }
        for (Player twilightPlayer : game.getRealPlayers()) {
            if (playersWithPds2.contains(twilightPlayer)
                    || !AeternaBreakthroughHandler.hasTwilightDefenseCoverage(game, twilightPlayer, tilePos)) {
                continue;
            }

            if (twilightPlayer == targetPlayer
                    || targetPlayer.getAllianceMembers().contains(twilightPlayer.getFaction())) {
                if (FoWHelper.otherPlayersHaveShipsInSystem(targetPlayer, game.getTileByPosition(tilePos), game)) {
                    playersWithPds2.add(twilightPlayer);
                }
            } else {
                playersWithPds2.add(twilightPlayer);
            }
        }
        for (String adjTilePos : adjTiles) {
            Tile adjTile = game.getTileByPosition(adjTilePos);
            if (adjTile == null) {
                BotLogger.warning(
                        new LogOrigin(targetPlayer),
                        "`ButtonHelper.getPlayersWithPds2Cover` Game: " + game.getName() + " Tile: " + tilePos
                                + " has a null adjacent tile: `" + adjTilePos + "` within: `" + adjTiles + "`");
                continue;
            }
            for (UnitHolder unitHolder : adjTile.getUnitHolders().values()) {
                if (tilePos.equalsIgnoreCase(adjTilePos) && game.mecatols().contains(unitHolder.getName())) {
                    for (Player p2 : game.getRealPlayers()) {
                        if (adjTile.isScar(game) && !p2.hasTech("dsxinystar")) {
                            continue;
                        }
                        if (isTileSmothered(game, adjTile, p2)) {
                            continue;
                        }
                        if (p2.controlsMecatol(false)
                                && p2.hasPlanet("custodiavigilia")
                                && !playersWithPds2.contains(p2)) {
                            if (p2 == targetPlayer
                                    || targetPlayer.getAllianceMembers().contains(p2.getFaction())) {
                                if (FoWHelper.otherPlayersHaveShipsInSystem(
                                        targetPlayer, game.getTileByPosition(tilePos), game)) {
                                    playersWithPds2.add(p2);
                                }
                            } else {
                                playersWithPds2.add(p2);
                            }
                        }
                    }
                }
                for (Map.Entry<UnitKey, Integer> unitEntry :
                        unitHolder.getUnits().entrySet()) {
                    if (unitEntry.getValue() == 0) {
                        continue;
                    }

                    UnitKey unitKey = unitEntry.getKey();
                    Player owningPlayer =
                            game.getPlayerByColorID(unitKey.colorID()).orElse(null);
                    boolean sleipnirCoverage = owningPlayer != null
                            && ValhavnUnitHandler.getSleipnirPdsCoverageSystems(game, owningPlayer, targetTile)
                                    .contains(adjTilePos);
                    if (owningPlayer == null
                            || playersWithPds2.contains(owningPlayer)
                            || (!reachingTarget
                                            .computeIfAbsent(
                                                    owningPlayer,
                                                    owner -> Adjacency.of(game, owner)
                                                            .withSelf()
                                                            .into(tilePos))
                                            .contains(adjTilePos)
                                    && !sleipnirCoverage)) {
                        continue;
                    }
                    if (adjTile.isScar(game) && !owningPlayer.hasTech("dsxinystar")) {
                        continue;
                    }
                    if (isTileSmothered(game, adjTile, owningPlayer)) {
                        continue;
                    }

                    UnitModel model = owningPlayer.getUnitFromUnitKey(unitKey);
                    if (model == null
                            || ("xxcha_mech".equalsIgnoreCase(model.getId()) && isLawInPlay(game, "articles_war"))) {
                        continue;
                    }
                    if (owningPlayer.hasUnit("ralnel_destroyer2") && "space".equalsIgnoreCase(unitHolder.getName())) {
                        if (model.getUnitType() == UnitType.Pds || model.getUnitType() == UnitType.Spacedock) {
                            continue;
                        }
                        if (model.getUnitType() == UnitType.Destroyer
                                && (unitHolder.getUnitCount(UnitType.Pds, owningPlayer) < 1)) {
                            continue;
                        }
                    }
                    if (model.getSpaceCannonDieCount(owningPlayer) > 0
                            && (model.getDeepSpaceCannon(owningPlayer)
                                    || tilePos.equalsIgnoreCase(adjTilePos)
                                    || game.playerHasLeaderUnlockedOrAlliance(owningPlayer, "mirvedacommander")
                                    || sleipnirCoverage)) {
                        if (owningPlayer == targetPlayer
                                || targetPlayer.getAllianceMembers().contains(owningPlayer.getFaction())) {
                            if (FoWHelper.otherPlayersHaveShipsInSystem(
                                    targetPlayer, game.getTileByPosition(tilePos), game)) {
                                playersWithPds2.add(owningPlayer);
                            }
                        } else {
                            playersWithPds2.add(owningPlayer);
                        }
                    }
                }
            }
        }
        for (Player coexistingPlayer : game.getRealPlayers()) {
            if (playersWithPds2.contains(coexistingPlayer)
                    || !(ThurvialiTechHandler.hasCoexistingSpaceCannonCoverage(game, coexistingPlayer, activeTile)
                            || SarcosaBreakthroughHandler.hasGraveholdSpaceCannonCoverage(
                                    game, coexistingPlayer, activeTile))) {
                continue;
            }
            if (coexistingPlayer == targetPlayer
                    || targetPlayer.getAllianceMembers().contains(coexistingPlayer.getFaction())) {
                if (FoWHelper.otherPlayersHaveShipsInSystem(targetPlayer, activeTile, game)) {
                    playersWithPds2.add(coexistingPlayer);
                }
            } else {
                playersWithPds2.add(coexistingPlayer);
            }
        }
        for (Player hiveEchoPlayer : game.getRealPlayers()) {
            if (playersWithPds2.contains(hiveEchoPlayer)
                    || XytherisAbilityHandler.getBestHiveEchoUnit(
                                    activeTile, hiveEchoPlayer, CombatRollType.SpaceCannonOffence)
                            .isEmpty()) {
                continue;
            }
            if (hiveEchoPlayer == targetPlayer
                    || targetPlayer.getAllianceMembers().contains(hiveEchoPlayer.getFaction())) {
                if (FoWHelper.otherPlayersHaveShipsInSystem(targetPlayer, activeTile, game)) {
                    playersWithPds2.add(hiveEchoPlayer);
                }
            } else {
                playersWithPds2.add(hiveEchoPlayer);
            }
        }
        for (Player jotunnPlayer : game.getRealPlayers()) {
            if (playersWithPds2.contains(jotunnPlayer)
                    || !JotunnAbilityHandler.hasWardstoneDoctrineCoverage(game, jotunnPlayer, activeTile)) {
                continue;
            }
            if (jotunnPlayer == targetPlayer
                    || targetPlayer.getAllianceMembers().contains(jotunnPlayer.getFaction())) {
                if (FoWHelper.otherPlayersHaveShipsInSystem(targetPlayer, activeTile, game)) {
                    playersWithPds2.add(jotunnPlayer);
                }
            } else {
                playersWithPds2.add(jotunnPlayer);
            }
        }
        for (Player jotunnPlayer : game.getRealPlayers()) {
            if (playersWithPds2.contains(jotunnPlayer)
                    || !JotunnLeadersHandler.hasDeepFrostCoverage(game, jotunnPlayer)) {
                continue;
            }
            if (jotunnPlayer == targetPlayer
                    || targetPlayer.getAllianceMembers().contains(jotunnPlayer.getFaction())) {
                if (FoWHelper.otherPlayersHaveShipsInSystem(targetPlayer, activeTile, game)) {
                    playersWithPds2.add(jotunnPlayer);
                }
            } else {
                playersWithPds2.add(jotunnPlayer);
            }
        }
        return playersWithPds2;
    }

    public static void sendEBSWarning(Player player, Game game, String tilePos) {
        for (Player owningPlayer : game.getRealPlayersExcludingThis(player)) {
            if (!owningPlayer.getPlayableActionCards().contains("experimental")) {
                continue;
            }
            Set<String> adjTiles = Adjacency.of(game, owningPlayer).withSelf().into(tilePos);
            for (String adjTilePos : adjTiles) {
                Tile adjTile = game.getTileByPosition(adjTilePos);
                if (adjTile == null) {
                    BotLogger.warning(
                            new LogOrigin(player),
                            "`ButtonHelper.sendEBSWarning` Game: " + game.getName() + " Tile: " + tilePos
                                    + " has a null adjacent tile: `" + adjTilePos + "` within: `" + adjTiles + "`");
                    continue;
                }
                if (hasOwnSpaceDock(adjTile, owningPlayer)) {
                    MessageHelper.sendMessageToChannel(
                            owningPlayer.getCardsInfoThread(),
                            Msg.of("ac.experimentalBattlestation.window").with("player", nameArg(owningPlayer)),
                            Lang.of(owningPlayer),
                            game);
                    return;
                }
            }
        }
    }

    private static boolean hasOwnSpaceDock(Tile tile, Player owner) {
        for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
            for (Map.Entry<UnitKey, Integer> unitEntry : unitHolder.getUnits().entrySet()) {
                UnitKey unitKey = unitEntry.getKey();
                if (unitEntry.getValue() == 0 || !unitKey.colorID().equals(owner.getColorID())) {
                    continue;
                }
                UnitModel model = owner.getUnitFromUnitKey(unitKey);
                if (model != null && "spacedock".equalsIgnoreCase(model.getBaseType())) {
                    return true;
                }
            }
        }
        return false;
    }

    public static void fixAllianceMembers(Game game) {
        for (Player player : game.getRealPlayers()) {
            player.setAllianceMembers("");
        }
    }

    @ButtonHandler("startAction")
    public static void startAction(Game game, Player player, ButtonInteractionEvent event) {
        StartTurnService.turnStart(event, game, player);
        deleteMessage(event);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Texts.getBean().render(Msg.of("common.gameplay.turn"), Lang.of(game), game));
    }

    @ButtonHandler("startScoring")
    public static void startScoring(Game game, Player player, ButtonInteractionEvent event) {
        EndTurnService.pingNextPlayer(event, game, player, true);
        deleteMessage(event);
    }

    @ButtonHandler("startArbiter")
    public static void resolveImperialArbiter(ButtonInteractionEvent event, Game game, Player player) {
        sendToCorrectChannel(player, Msg.of("agenda.imperialArbiter.used").with("player", emojiArg(player)));
        game.removeLaw("arbiter");
        if (game.isFowMode()) {
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    Msg.of("agenda.imperialArbiter.discarded").with("ping", Arg.raw(game.getPing())),
                    game);
        }
        List<Button> buttons = ButtonHelperFactionSpecific.getSwapSCButtons(game, "imperialarbiter", player);
        sendToCorrectChannel(
                player, Msg.of("agenda.imperialArbiter.choosePlayer").with("player", unfoggedArg(player)), buttons);
        deleteMessage(event);
    }

    @ButtonHandler("declineArbiter")
    public static void declineImperialArbiter(ButtonInteractionEvent event, Game game, Player player) {
        if (game.isFowMode()) {
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    Msg.of("agenda.imperialArbiter.declined").with("ping", Arg.raw(game.getPing())),
                    game);
        }
        deleteMessage(event);
    }

    @ButtonHandler("declinePath")
    public static void declinePath(ButtonInteractionEvent event, Player player) {
        deleteMessage(event);
        player.setPathTokenCounter(Math.max(0, player.getPathTokenCounter() - 1));
        String msg1 = Texts.getBean()
                .render(
                        Msg.of("turn.path.decline")
                                .with("player", player.getRepresentation())
                                .with("count", player.getPathTokenCounter()),
                        Lang.of(player.getGame()),
                        player.getGame());
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg1);
    }

    @ButtonHandler("acceptPath")
    public static void acceptPath(ButtonInteractionEvent event, Player player) {
        deleteMessage(event);

        player.setPathTokenCounter(Math.min(8, player.getPathTokenCounter() + 1));
        String msg1 = Texts.getBean()
                .render(
                        Msg.of("turn.path.accept")
                                .with("player", player.getRepresentation())
                                .with("count", player.getPathTokenCounter()),
                        Lang.of(player.getGame()),
                        player.getGame());
        if (player.getPlanets().contains("uikos")) {
            player.setHarvestCounter(player.getHarvestCounter() + 1);
            msg1 += Texts.getBean()
                    .render(
                            Msg.of("turn.path.uikos").with("count", player.getHarvestCounter()),
                            Lang.of(player.getGame()),
                            player.getGame());
        }
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg1);
    }

    public static List<Button> getPathButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.blue("setPath_Tactical Action", Msg.of("common.browse.tactical.button"), Lang.of(game)));
        buttons.add(Buttons.green("setPath_Component Action", Msg.of("common.browse.component.button"), Lang.of(game)));
        boolean hadAnyUnplayedSCs = false;
        for (Integer SC : player.getSCs()) {
            if (!game.getPlayedSCs().contains(SC)) {
                hadAnyUnplayedSCs = true;
            }
        }
        if (hadAnyUnplayedSCs) {
            buttons.add(
                    Buttons.gray("setPath_Strategic Action", Msg.of("common.browse.strategic.button"), Lang.of(game)));
        } else {
            buttons.add(Buttons.red("setPath_Pass Action", Msg.of("turn.pass.pass.button"), Lang.of(game)));
        }

        return buttons;
    }

    @ButtonHandler("setPath_")
    public static void setPath(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        deleteMessage(event);
        String path = buttonID.split("_")[1];
        game.setStoredValue("pathOf" + player.getFaction(), path);
        String msg1 = Texts.getBean()
                .render(Msg.of("turn.path.set").with("player", player.getRepresentationNoPing()), Lang.of(game), game);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg1);
        MessageHelper.sendEphemeralMessageToEventChannel(
                event,
                Texts.getBean()
                        .render(
                                Msg.of("turn.path.choice").with("path", StartTurnMessages.pathName(player, path)),
                                Lang.of(game),
                                game));
    }

    @ButtonHandler("listPath")
    public static void listPath(ButtonInteractionEvent event, Player player) {
        if (player.getPathTokenCounter() < 1) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("turn.path.none"), Lang.of(player.getGame()), player.getGame()));
        } else {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("turn.path.count").with("count", player.getPathTokenCounter()),
                                    Lang.of(player.getGame()),
                                    player.getGame()));
        }
    }

    @ButtonHandler("redistributePath")
    public static void redistributePath(ButtonInteractionEvent event, Game game, Player player) {
        if (player.getPathTokenCounter() < 1) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("turn.path.shortage"), Lang.of(game), game));
            return;
        }
        player.setPathTokenCounter(player.getPathTokenCounter() - 1);
        String msg1 = Texts.getBean()
                .render(
                        Msg.of("turn.path.spend")
                                .with("player", player.getRepresentation())
                                .with("count", player.getPathTokenCounter()),
                        Lang.of(game),
                        game);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg1);
        Button deleteButton = Buttons.red(
                "FFCC_" + player.getFaction() + "_deleteButtons", Msg.of("common.browse.delete.button"), Lang.of(game));
        String message = Texts.getBean()
                .render(
                        Msg.of("turn.path.move").with("player", player.getRepresentation(false, true)),
                        Lang.of(game),
                        game);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                message,
                List.of(
                        Buttons.REDISTRIBUTE_CCs.withLabel(Texts.getBean()
                                .render(Msg.of("tactical.end.redistribute.button"), Lang.of(game), game)),
                        deleteButton));
        if (player.hasAbility("narrow_way")
                && game.getStoredValue("narrowWayRemaining_" + player.getFaction())
                        .isEmpty()) {
            offerNarrowWayInfantryMove(game, player);
        }
    }

    private static void offerNarrowWayInfantryMove(Game game, Player player) {
        if (getInfantryOnBoard(game, player) < 2 || player.getPlanets().isEmpty()) {
            return;
        }
        List<Button> destinationButtons = getNarrowWayDestinationButtons(game, player);
        if (destinationButtons.isEmpty()) {
            return;
        }
        List<Button> buttons = getNarrowWayDestinationPage(player, destinationButtons, 0);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationNoPing()
                        + ", choose a planet you control to move 2 infantry to with _Narrow Way_",
                buttons);
    }

    @ButtonHandler("narrowWayDestination_")
    public static void selectNarrowWayDestination(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (buttonID.startsWith("narrowWayDestination_page")) {
            int page = Integer.parseInt(buttonID.substring("narrowWayDestination_page".length()));
            List<Button> destinationButtons = getNarrowWayDestinationButtons(game, player);
            List<Button> buttons = getNarrowWayDestinationPage(player, destinationButtons, page);
            MessageHelper.editMessageWithButtons(event, event.getMessage().getContentRaw(), buttons);
            return;
        }
        String destination = buttonID.substring("narrowWayDestination_".length());
        UnitHolder destinationHolder = getUnitHolderFromPlanetName(destination, game);
        if (!player.getPlanets().contains(destination)
                || destinationHolder == null
                || getInfantryOnBoard(game, player) - destinationHolder.getUnitCount(UnitType.Infantry, player) < 2) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "That planet is no longer an eligible destination.");
            return;
        }
        game.setStoredValue("narrowWayDestination_" + player.getFaction(), destination);
        game.setStoredValue("narrowWayRemaining_" + player.getFaction(), "2");
        ButtonHelper.deleteMessage(event);
        offerNarrowWayInfantrySources(event, game, player, false, 0);
    }

    @ButtonHandler("narrowWayMove_")
    public static void moveNarrowWayInfantry(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (buttonID.startsWith("narrowWayMove_page")) {
            int page = Integer.parseInt(buttonID.substring("narrowWayMove_page".length()));
            offerNarrowWayInfantrySources(event, game, player, true, page);
            return;
        }
        String destination = game.getStoredValue("narrowWayDestination_" + player.getFaction());
        int remaining = getNarrowWayRemaining(game, player);
        String[] payload = buttonID.substring("narrowWayMove_".length()).split("\\|", 3);
        if (destination.isEmpty() || payload.length != 3) {
            clearNarrowWayState(game, player);
            MessageHelper.sendEphemeralMessageToEventChannel(event, "This _Narrow Way_ move is no longer available.");
            return;
        }
        Tile sourceTile = game.getTileByPosition(payload[0]);
        UnitHolder source =
                sourceTile == null ? null : sourceTile.getUnitHolders().get(payload[1]);
        int amount;
        try {
            amount = Integer.parseInt(payload[2]);
        } catch (NumberFormatException e) {
            amount = 0;
        }
        if (source == null
                || amount < 1
                || amount > remaining
                || source.getUnitCount(UnitType.Infantry, player) < amount) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, "Those infantry are no longer available.");
            return;
        }
        Tile destinationTile = game.getTileFromPlanet(destination);
        if (destinationTile == null || !player.getPlanets().contains(destination)) {
            clearNarrowWayState(game, player);
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "That planet is no longer an eligible destination.");
            return;
        }
        List<RemoveUnitService.RemovedUnit> removed = RemoveUnitService.removeUnits(
                event,
                sourceTile,
                game,
                player.getColor(),
                amount + " infantry " + ("space".equals(source.getName()) ? "" : source.getName()));
        AddUnitService.addUnits(
                event, destinationTile, game, player.getColor(), amount + " infantry " + destination, removed);
        remaining -= amount;
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentationNoPing() + " moved " + amount + " infantry to "
                        + Helper.getPlanetRepresentation(destination, game) + " with _Narrow Way_.");
        if (remaining < 1) {
            clearNarrowWayState(game, player);
            ButtonHelper.deleteMessage(event);
            return;
        }
        game.setStoredValue("narrowWayRemaining_" + player.getFaction(), Integer.toString(remaining));
        offerNarrowWayInfantrySources(event, game, player, true, 0);
    }

    @ButtonHandler("narrowWayDecline")
    public static void declineNarrowWay(ButtonInteractionEvent event, Game game, Player player) {
        clearNarrowWayState(game, player);
        ButtonHelper.deleteMessage(event);
    }

    private static void offerNarrowWayInfantrySources(
            ButtonInteractionEvent event, Game game, Player player, boolean editMessage, int page) {
        String destination = game.getStoredValue("narrowWayDestination_" + player.getFaction());
        int remaining = getNarrowWayRemaining(game, player);
        if (destination.isEmpty() || remaining < 1) {
            clearNarrowWayState(game, player);
            return;
        }
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            for (UnitHolder holder : tile.getUnitHolders().values()) {
                if (holder.getName().equals(destination)) {
                    continue;
                }
                int infantry = holder.getUnitCount(UnitType.Infantry, player);
                for (int amount = 1; amount <= Math.min(remaining, infantry); amount++) {
                    String origin = "space".equals(holder.getName())
                            ? "the space area of " + tile.getRepresentationForButtons(game, player)
                            : Helper.getPlanetRepresentation(holder.getName(), game);
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + "narrowWayMove_" + tile.getPosition() + "|"
                                    + holder.getName() + "|" + amount,
                            "Move " + amount + " Infantry from " + origin,
                            UnitEmojis.infantry));
                }
            }
        }
        if (buttons.isEmpty()) {
            clearNarrowWayState(game, player);
            return;
        }
        List<Button> displayedButtons = getNarrowWaySourcePage(player, buttons, page);
        String message = player.getRepresentationNoPing() + ", move " + remaining + " more infantry to "
                + Helper.getPlanetRepresentation(destination, game) + " with _Narrow Way_.";
        if (editMessage) {
            MessageHelper.editMessageWithButtons(event, message, displayedButtons);
        } else {
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, displayedButtons);
        }
    }

    private static int getInfantryOnBoard(Game game, Player player) {
        return game.getTileMap().values().stream()
                .flatMap(tile -> tile.getUnitHolders().values().stream())
                .mapToInt(holder -> holder.getUnitCount(UnitType.Infantry, player))
                .sum();
    }

    private static List<Button> getNarrowWayDestinationButtons(Game game, Player player) {
        int infantryOnBoard = getInfantryOnBoard(game, player);
        List<Button> buttons = new ArrayList<>();
        for (String planet : player.getPlanets()) {
            UnitHolder destination = getUnitHolderFromPlanetName(planet, game);
            if (destination == null || infantryOnBoard - destination.getUnitCount(UnitType.Infantry, player) < 2) {
                continue;
            }
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "narrowWayDestination_" + planet,
                    Helper.getPlanetRepresentation(planet, game),
                    FactionEmojis.uydai));
        }
        return buttons;
    }

    private static List<Button> getNarrowWayDestinationPage(Player player, List<Button> buttons, int page) {
        return getNarrowWayPage(player, buttons, player.factionButtonChecker() + "narrowWayDestination_", page);
    }

    private static List<Button> getNarrowWaySourcePage(Player player, List<Button> buttons, int page) {
        return getNarrowWayPage(player, buttons, player.factionButtonChecker() + "narrowWayMove_", page);
    }

    private static List<Button> getNarrowWayPage(Player player, List<Button> buttons, String prefix, int page) {
        Button decline = Buttons.red(player.factionButtonChecker() + "narrowWayDecline", "Decline");
        if (buttons.size() < 25) {
            List<Button> displayedButtons = new ArrayList<>(buttons);
            displayedButtons.add(decline);
            return displayedButtons;
        }
        return NewStuffHelper.buttonPagination(buttons, List.of(decline), prefix, 25, page, false);
    }

    private static void clearNarrowWayState(Game game, Player player) {
        game.removeStoredValue("narrowWayDestination_" + player.getFaction());
        game.removeStoredValue("narrowWayRemaining_" + player.getFaction());
    }

    private static int getNarrowWayRemaining(Game game, Player player) {
        try {
            return Integer.parseInt(game.getStoredValue("narrowWayRemaining_" + player.getFaction()));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    @ButtonHandler("cashInPathTokens")
    public static void cashInPathTokens(ButtonInteractionEvent event, Game game, Player player) {
        deleteButtonAndDeleteMessageIfEmpty(event);
        player.setPathTokenCounter(player.getPathTokenCounter() - 5);
        String msg1 = Texts.getBean()
                .render(Msg.of("turn.path.cash").with("player", player.getRepresentation()), Lang.of(game), game);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg1);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Texts.getBean().render(Msg.of("turn.path.resolve"), Lang.of(game), game),
                ButtonHelperHeroes.getSecondaryButtons(game));
    }

    @ButtonHandler("startPath")
    public static void startPath(ButtonInteractionEvent event, Game game, Player player) {
        deleteButtonAndDeleteMessageIfEmpty(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Texts.getBean().render(Msg.of("turn.path.next"), Lang.of(game), game),
                getPathButtons(game, player));
    }

    public static List<Button> getMawButtons(SupportedLanguage lang) {
        List<Button> playerButtons = new ArrayList<>();
        playerButtons.add(Buttons.green("resolveMaw", Msg.of("status.window.purgeMaw.button"), lang));
        playerButtons.add(Buttons.declineDeleteButtons(lang));
        return playerButtons;
    }

    public static List<Button> getCrownButtons(SupportedLanguage lang) {
        List<Button> playerButtons = new ArrayList<>();
        playerButtons.add(Buttons.green("resolveCrownOfE", Msg.of("status.window.purgeCrown.button"), lang));
        playerButtons.add(Buttons.declineDeleteButtons(lang));
        return playerButtons;
    }

    @ButtonHandler("resolveMaw")
    public static void resolveMaw(Game game, Player player, ButtonInteractionEvent event) {
        player.removeRelic("mawofworlds");
        player.removeExhaustedRelic("mawofworlds");
        for (String planet : player.getPlanets()) {
            player.exhaustPlanet(planet);
        }
        game.setComponentAction(true);

        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.gameplay.maw").with("player", player.getRepresentation()),
                                Lang.of(game),
                                game));
        MessageHelper.sendMessageToChannelWithButton(
                event.getMessageChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.gameplay.technology").with("player", player.getRepresentation()),
                                Lang.of(game),
                                game),
                Buttons.green("acquireAFreeTech", Msg.of("scs.technology.getTechnology.button"), Lang.of(game)));
        deleteMessage(event);
    }

    @ButtonHandler("endTurnWhenAllReactedTo_")
    public static void endTurnWhenAllReacted(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String sc = buttonID.split("_")[1];
        MessageHelper.sendMessageToChannel(
                game.getMainGameChannel(),
                Msg.of("turn.moveAlong.strategyCard")
                        .with("ping", Arg.raw(MegagameGroupService.pingForSc(game, Integer.parseInt(sc))))
                        .with("comma", Arg.raw("yes"))
                        .with("card", Arg.raw(Helper.getSCName(Integer.parseInt(sc), game))),
                game);
        game.setTemporaryPingDisable(true);
        game.setStoredValue("endTurnWhenSCFinished", sc + player.getFaction());
        deleteButtonAndDeleteMessageIfEmpty(event);
        deleteButtonAndDeleteMessageIfEmpty(event, "fleetLogWhenAllReactedTo_" + sc, true);
        for (Player p2 : game.getRealPlayers()) {
            if (!p2.hasFollowedSC(Integer.parseInt(sc))) {
                return;
            }
        }
        game.setStoredValue("endTurnWhenSCFinished", "");
        Player p2 = game.getActivePlayer();
        EndTurnService.endTurnAndUpdateMap(event, game, p2);
    }

    @ButtonHandler("endTurnWhenSpliceEnds_")
    public static void endTurnWhenSpliceEnds(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String sc = buttonID.split("_")[1];
        MessageHelper.sendMessageToChannel(
                game.getMainGameChannel(), Msg.of("turn.moveAlong.splice").with("ping", Arg.raw(game.getPing())), game);
        game.setTemporaryPingDisable(true);
        game.setStoredValue("endTurnWhenSpliceEnds", player.getFaction());
        deleteButtonAndDeleteMessageIfEmpty(event);
    }

    @ButtonHandler("fleetLogWhenAllReactedTo_")
    public static void fleetLogWhenAllReacted(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String sc = buttonID.split("_")[1];
        List<Player> players = new ArrayList<>();
        for (Player p2 : game.getRealPlayers()) {
            if (!p2.hasFollowedSC(Integer.parseInt(sc))) {
                players.add(p2);
            }
        }
        if (players.isEmpty()) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Msg.of("turn.moveAlong.allReacted")
                            .with("player", Arg.player(player, Arg.PlayerForm.REPRESENTATION)),
                    game);
            return;
        }
        MessageHelper.sendMessageToChannel(
                game.getMainGameChannel(),
                Msg.of("turn.moveAlong.strategyCard")
                        .with("ping", Arg.raw(MegagameGroupService.pingForSc(game, Integer.parseInt(sc))))
                        .with("comma", Arg.raw("no"))
                        .with("card", Arg.raw(Helper.getSCName(Integer.parseInt(sc), game))),
                game);
        game.setTemporaryPingDisable(true);
        game.setStoredValue("fleetLogWhenSCFinished", sc + player.getFaction());
        deleteButtonAndDeleteMessageIfEmpty(event);
        deleteButtonAndDeleteMessageIfEmpty(event, "endTurnWhenAllReactedTo_" + sc, true);
    }

    @ButtonHandler("moveAlongAfterAllHaveReactedToAC_")
    public static void moveAlonAfterAC(Game game, ButtonInteractionEvent event, String buttonID) {
        String ac = moveAlongCardName(buttonID);
        MessageHelper.sendMessageToChannel(
                game.getMainGameChannel(),
                Msg.of("turn.moveAlong.actionCard")
                        .with("ping", Arg.raw(game.getPing()))
                        .with("card", Arg.raw(ac)),
                game);
        game.setTemporaryPingDisable(true);
        deleteButtonAndDeleteMessageIfEmpty(event);
    }

    private static String moveAlongCardName(String buttonID) {
        String reference = substringAfter(buttonID, "moveAlongAfterAllHaveReactedToAC_");
        if (ActionCardButtonRefs.isCardId(reference)) {
            return ActionCardButtonRefs.cardName(reference);
        }
        return legacyTitleFromMoveAlongId(buttonID);
    }

    private static String legacyTitleFromMoveAlongId(String buttonID) {
        return buttonID.split("_")[1];
    }

    @ButtonHandler("resolveTwilightMirror")
    public static void resolveTwilightMirror(Game game, Player player, ButtonInteractionEvent event) {
        player.removeRelic("twilight_mirror");
        player.removeExhaustedRelic("twilight_mirror");
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation() + " purged _Twilight Mirror_ to take one action.");
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + ", use the button to do an action. It is advised you avoid the \"End Turn\" button at the end of it, and just delete it. ",
                StartTurnService.getStartOfTurnButtons(player, game, false, event));
        game.updateActivePlayer(player);
        deleteMessage(event);
    }

    @ButtonHandler("resolveCrownOfE")
    public static void resolveCrownOfE(Game game, Player player, ButtonInteractionEvent event) {
        if (player.hasRelic("absol_emphidia")) {
            player.removeRelic("absol_emphidia");
            player.removeExhaustedRelic("absol_emphidia");
        }
        if (player.hasRelic("emphidia")) {
            player.removeRelic("emphidia");
            player.removeExhaustedRelic("emphidia");
        }
        Integer poIndex = game.addCustomPO(CustomObjective.CROWN_OF_EMPHIDIA, 1);
        game.scorePublicObjective(player.getUserID(), poIndex);
        sendToCorrectChannel(
                player, Msg.of("explore.relic.crownOfEmphidia.scored").with("player", nameArg(player)));
        deleteMessage(event);
        Helper.checkEndGame(game, player);
    }

    public static boolean isPlayerNew(String playerId) {
        ManagedPlayer managedPlayer = GameManager.getManagedPlayer(playerId);
        return managedPlayer == null || managedPlayer.getGames().size() <= 1;
    }

    public static boolean anyoneHaveInPlayArea(Game game, String pnID) {
        for (Player player : game.getRealPlayers()) {
            if (player.getPromissoryNotesInPlayArea().contains(pnID)) {
                return true;
            }
        }
        return false;
    }

    private static boolean shouldConfirmPrePass(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String whatToPreset = buttonID.split("_")[1];
        boolean confirmed = buttonID.endsWith("_confirm");

        if (whatToPreset.startsWith("Pre Pass "))
            return !confirmed && !getPassingAbilities(player, game).isEmpty();
        return false;
    }

    private static void sendConfirmPrePass(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Button btn = event.getButton()
                .withCustomId(buttonID + "_confirm")
                .withLabel(org.apache.commons.lang3.StringUtils.left(
                        Texts.getBean()
                                .render(
                                        Msg.of("common.gameplay.confirm")
                                                .with("label", event.getButton().getLabel()),
                                        Lang.of(game),
                                        game),
                        80));
        StringBuilder message = new StringBuilder(Texts.getBean()
                .render(
                        Msg.of("common.gameplay.pass").with("player", player.getRepresentation()),
                        Lang.of(game),
                        game));
        for (Button b : getPassingAbilities(player, game)) {
            message.append("\n> ").append(b.getLabel());
        }
        MessageHelper.sendMessageToChannelWithButton(event.getMessageChannel(), message.toString(), btn);
    }

    static String presetTargetName(Game game, String target) {
        Player targetPlayer = game.isFowMode() ? game.getPlayerFromColorOrFaction(target) : null;
        return targetPlayer == null ? target : targetPlayer.getColor();
    }

    @ButtonHandler("resolvePreassignment_")
    public static void resolvePreAssignment(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String messageID = buttonID.split("_")[1];
        if (shouldConfirmPrePass(event, game, player, buttonID)) {
            sendConfirmPrePass(event, game, player, buttonID);
            return;
        }

        Msg msg = Msg.of("turn.preset.set").with("player", emojiArg(player)).with("preset", Arg.raw(messageID));
        String part2 = player.getFaction();
        if (messageID.toLowerCase().contains("pre pass")) {
            ButtonHelperActionCards.checkForPlayingBountyContracts(game, player);
            StatusHelper.offerPreScoringButtons(game, player);
        }
        if (game.getStoredValue(messageID) != null
                && !game.getStoredValue(messageID).isEmpty()) {
            part2 = game.getStoredValue(messageID) + "_" + player.getFaction();
        }
        if (countMatches(buttonID, "_") > 1) {
            part2 += "_" + buttonID.split("_")[2];
            msg = Msg.of("turn.preset.setOn")
                    .with("player", emojiArg(player))
                    .with("preset", Arg.raw(messageID))
                    .with("target", Arg.raw(presetTargetName(game, buttonID.split("_")[2])));
            if (messageID.contains("Extreme") || messageID.contains("Stasis") || messageID.contains("Crisis")) {
                part2 = buttonID.split("_")[2];
            }
        }
        MessageHelper.sendMessageToEventChannel(event, msg, game);
        game.setStoredValue(messageID, part2);
        if (game.isHiddenAgendaMode() && messageID.toLowerCase().contains("abstain on")) {
            if (player.hasAbility("zeal")) {
                sendToCorrectChannel(
                        player,
                        Msg.of("agenda.zeal.abstaining").with("joke", RandomHelper.isOneInX(20) ? "yes" : "no"));
            }
            if ("Yes".equalsIgnoreCase(game.getStoredValue("aftersResolved"))) {
                if (AgendaHelper.getPlayersWhoNeedToPreVoted(game).isEmpty()) {
                    AgendaHelper.startTheVoting(game);
                } else {
                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("common.gameplay.preVote")
                                                    .with(
                                                            "count",
                                                            AgendaHelper.getPlayersWhoNeedToPreVoted(game)
                                                                    .size()),
                                            Lang.of(game),
                                            game));
                }
            }
        }

        deleteMessage(event);
        List<Button> buttons = new ArrayList<>();
        SupportedLanguage lang = Lang.of(game);
        buttons.add(Buttons.red("removePreset_" + messageID, Msg.of("turn.preset.remove.button"), lang));
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), Msg.of("turn.preset.undo").with("player", nameArg(player)), game, buttons);
        if ("Public Disgrace".equalsIgnoreCase(messageID)) {
            List<Button> buttons2 = new ArrayList<>();
            for (Player p2 : game.getRealPlayers()) {
                if (p2 == player || !MegagameGroupService.allowsTargetInStrategyPhase(game, player, p2)) {
                    continue;
                }
                if (!game.isFowMode()) {
                    buttons2.add(Buttons.gray(
                            "resolvePreassignment_Public Disgrace Only_" + p2.getFaction(), p2.getFaction()));
                } else {
                    buttons2.add(
                            Buttons.gray("resolvePreassignment_Public Disgrace Only_" + p2.getColor(), p2.getColor()));
                }
            }
            buttons2.add(Buttons.declineDeleteButtons(lang));
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getMessageChannel(),
                    Msg.of("turn.preset.publicDisgrace").with("player", nameArg(player)),
                    game,
                    buttons2);
        }
    }

    @ButtonHandler("useProductionBiomes")
    public static void useProductionBiomes(Player player, Game game, ButtonInteractionEvent event) {
        deleteMessage(event);
        ButtonHelperFactionSpecific.resolveProductionBiomesStep1(player, game, event);
    }

    @ButtonHandler("removePreset_")
    public static void resolveRemovalOfPreAssignment(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String messageID = buttonID.split("_")[1];
        MessageHelper.sendMessageToEventChannel(
                event,
                Msg.of("turn.preset.removed").with("player", emojiArg(player)).with("preset", Arg.raw(messageID)),
                game);
        if (game.getStoredValue(messageID) != null) {
            if (messageID.toLowerCase().contains("abstain")) {
                game.setStoredValue(
                        "Abstain On Agenda",
                        game.getStoredValue("Abstain On Agenda").replace(player.getFaction(), ""));
            } else {
                game.removeStoredValue(messageID);
            }
        }
        deleteMessage(event);
    }

    public static Tile getTileOfPlanetWithNoTrait(Player player, Game game) {
        List<String> fakePlanets = new ArrayList<>(List.of(
                "custodiavigilia",
                "ghoti",
                "ocean1",
                "ocean2",
                "ocean3",
                "ocean4",
                "ocean5",
                "triad",
                "grove",
                "bannerhall1",
                "bannerhall2",
                "bannerhall3"));
        List<String> ignoredPlanets = new ArrayList<>(game.mecatols());
        ignoredPlanets.addAll(fakePlanets);

        for (String planet : player.getPlanets()) {
            Planet planetReal = game.getPlanetsInfo().get(planet.toLowerCase());
            boolean oneOfThree = planetReal != null
                    && isNotBlank(planetReal.getOriginalPlanetType())
                    && List.of("industrial", "cultural", "hazardous").contains(planetReal.getOriginalPlanetType());
            if (!ignoredPlanets.contains(planet.toLowerCase()) && !oneOfThree) {
                return game.getTileFromPlanet(planet);
            }
        }
        return null;
    }

    public static String getListOfStuffAvailableToSpend(Player player, Game game, @Nullable Tile tile) {
        return getListOfStuffAvailableToSpend(player, game, tile, false);
    }

    public static String getListOfStuffAvailableToSpend(
            Player player, Game game, @Nullable Tile tile, boolean production) {
        int resourcesAvailable = 0;
        SupportedLanguage lang = Lang.forCorrectChannel(player);
        StringBuilder youCanSpend = new StringBuilder(render(Msg.of("turn.spendable.intro"), lang, game)).append(' ');
        List<String> planets = new ArrayList<>(player.getReadiedPlanets());
        if (planets.isEmpty()) {
            youCanSpend
                    .append(' ')
                    .append(render(Msg.of("turn.spendable.noPlanets"), lang, game))
                    .append(' ');
        } else {
            for (String planetName : planets) {
                Planet planet = game.getPlanetsInfo().get(planetName);
                youCanSpend
                        .append(Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence(planetName, game))
                        .append(", ");

                if (player.hasUnlockedBreakthrough("xxchabt")) {
                    resourcesAvailable += Math.max(planet.getResources(), planet.getInfluence());
                } else {
                    resourcesAvailable += planet.getResources();
                }
                resourcesAvailable += player.hasLeaderUnlocked("xxchahero") ? planet.getInfluence() : 0;
            }
        }
        if (!game.getPhaseOfGame().contains("agenda")) {
            youCanSpend.append(render(Msg.of("turn.spendable.tradeGoods").with("count", player.getTg()), lang, game));
            resourcesAvailable += (player.hasTech("mc") ? 2 : 1) * player.getTg();
            int capturedInfantry = KaltrimTechHandler.canSpendCapturedInfantry(player)
                    ? player.getNombox().getUnitCount(UnitType.Infantry, player)
                    : 0;
            if (capturedInfantry > 0) {
                appendSentence(
                        youCanSpend,
                        Msg.of("turn.spendable.capturedInfantry").with("count", capturedInfantry),
                        lang,
                        game);
                resourcesAvailable += (player.hasTech("mc") ? 2 : 1) * capturedInfantry;
            }
            if (player.hasUnexhaustedLeader("keleresagent") && player.getCommodities() > 0) {
                appendSentence(
                        youCanSpend,
                        Msg.of("turn.spendable.commodities").with("count", player.getCommodities()),
                        lang,
                        game);
                resourcesAvailable += (player.hasTech("mc") ? 2 : 1) * player.getCommodities();
            }
        }

        int particleSynthesisDiscount = ParticleSynthesisService.discountBeforeProducing(game, player, tile);
        if (particleSynthesisDiscount > 0) {
            appendSentence(
                    youCanSpend,
                    Msg.of("turn.spendable.particleSynthesis").with("count", particleSynthesisDiscount),
                    lang,
                    game);
            resourcesAvailable += particleSynthesisDiscount;
        }
        if (production) {
            if (player.hasTech("st")) {
                appendSentence(
                        youCanSpend,
                        Msg.of("turn.spendable.sarweenTools").with("emoji", Arg.emoji(TechEmojis.CyberneticTech)),
                        lang,
                        game);
                resourcesAvailable += 1;
            }
            if (player.hasTech("tf-sledfactories")) {
                appendSentence(
                        youCanSpend,
                        Msg.of("turn.spendable.sledFactories").with("emoji", Arg.emoji(TechEmojis.CyberneticTech)),
                        lang,
                        game);
                resourcesAvailable += 2;
            }
            if (player.hasTechReady("aida")) {
                appendSentence(
                        youCanSpend,
                        Msg.of("turn.spendable.aiDevelopmentAlgorithm")
                                .with("emoji", Arg.emoji(TechEmojis.WarfareTech))
                                .with("count", getNumberOfUnitUpgrades(player)),
                        lang,
                        game);
                resourcesAvailable += getNumberOfUnitUpgrades(player);
            }
            if (game.playerHasLeaderUnlockedOrAlliance(player, "titanscommander") || player.hasTech("tf-abundance")) {
                appendSentence(youCanSpend, Msg.of("turn.spendable.titansCommander"), lang, game);
                resourcesAvailable += 1;
            }
            if (player.hasUnexhaustedLeader("winnuagent")) {
                appendSentence(
                        youCanSpend,
                        Msg.of("turn.spendable.winnuAgent")
                                .with("yssaril", player.hasUnexhaustedLeader("yssarilagent") ? "yes" : "no"),
                        lang,
                        game);
                resourcesAvailable += 2;
            }
            appendSentence(youCanSpend, Msg.of("turn.spendable.total").with("count", resourcesAvailable), lang, game);
        }
        return youCanSpend.toString();
    }

    private static void appendSentence(StringBuilder text, Msg sentence, SupportedLanguage lang, Game game) {
        text.append(' ').append(render(sentence, lang, game));
    }

    public static int getNumberOfUnitsOnTheBoard(Game game, Player p1, String unit) {
        UnitKey unitKey = Mapper.getUnitKey(AliasHandler.resolveUnit(unit), p1.getColor());
        return getNumberOfUnitsOnTheBoard(game, unitKey, true);
    }

    public static int getNumberOfUnitsOnTheBoard(Game game, Player p1, String unit, boolean countPrison) {
        UnitKey unitKey = Mapper.getUnitKey(AliasHandler.resolveUnit(unit), p1.getColor());
        return getNumberOfUnitsOnTheBoard(game, unitKey, countPrison);
    }

    public static int getNumberOfUnitsOnTheBoard(Game game, UnitKey unitKey) {
        List<UnitHolder> unitHolders = new ArrayList<>(game.getTileMap().values().stream()
                .flatMap(t -> t.getUnitHolders().values().stream())
                .toList());
        unitHolders.addAll(game.getRealPlayers().stream()
                .flatMap(p -> p.getNomboxTile().getUnitHolders().values().stream())
                .toList());

        return unitHolders.stream()
                .flatMap(uh -> uh.getUnits().entrySet().stream())
                .filter(e -> e.getKey().equals(unitKey))
                .mapToInt(e -> Optional.ofNullable(e.getValue()).orElse(0))
                .sum();
    }

    private static int getNumberOfUnitsOnTheBoard(Game game, UnitKey unitKey, boolean countPrison) {
        List<UnitHolder> unitHolders = new ArrayList<>(game.getTileMap().values().stream()
                .flatMap(t -> t.getUnitHolders().values().stream())
                .toList());
        if (countPrison) {
            unitHolders.addAll(game.getRealPlayers().stream()
                    .flatMap(p -> p.getNomboxTile().getUnitHolders().values().stream())
                    .toList());
        }

        return unitHolders.stream()
                .flatMap(uh -> uh.getUnits().entrySet().stream())
                .filter(e -> e.getKey().equals(unitKey))
                .mapToInt(e -> Optional.ofNullable(e.getValue()).orElse(0))
                .sum();
    }

    @ButtonHandler("diplo_")
    public static void resolveDiploPrimary(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String planet = buttonID.split("_")[1];
        String type = buttonID.split("_")[2];
        if (type.toLowerCase().contains("mahact")) {
            String color2 = type.replace("mahact", "");
            Player mahactP = game.getPlayerFromColorOrFaction(color2);
            if (mahactP == null) {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Texts.getBean().render(Msg.of("common.gameplay.mahact"), Lang.of(game), game));
                return;
            }
            Tile tile = game.getTileByPosition(planet);
            CommandCounterHelper.addCC(event, mahactP, tile);
            Helper.isCCCountCorrect(mahactP);
            for (String color : mahactP.getMahactCC()) {
                if (Mapper.isValidColor(color) && !color.equalsIgnoreCase(player.getColor())) {
                    CommandCounterHelper.addCC(event, game, color, tile);
                    Helper.isCCCountCorrect(game, color);
                }
            }
            sendToCorrectChannel(
                    player,
                    Msg.of("scs.diplomacy.scepterOfDominion")
                            .with("player", emojiArg(player))
                            .with("system", Arg.raw(tile.getRepresentation())));
        } else {
            if (!DiploSystemHelper.diploSystem(event, game, player, planet.toLowerCase())) {
                return;
            }
            Tile tile = game.getTileFromPlanet(planet);
            // isTwilightKart is Deprecated. Once removed, just check for DestroyerCup here
            String action = game.isTwilightKart() || game.isTkDestroyerCup() ? "sanctuary" : "diplomacy";
            Msg systemMessage = tile != null
                    ? Msg.of("scs.diplomacy.chose").with("system", Arg.raw(tile.getRepresentationForButtons()))
                    : Msg.of("scs.diplomacy.choseContaining").with("planet", planetArg(planet, game));
            Msg message = systemMessage.with("player", emojiArg(player)).with("action", action);
            sendToCorrectChannel(player, message);
            if (!game.isFowMode()) {
                sendMessageToRightStratThread(player, game, render(message, Lang.of(game), game), "diplomacy", null);
            }
        }
        deleteMessage(event);
    }

    public static String getStratName(String ogName, Game game) {
        if (!game.isTwilightsFallMode()) {
            return ogName;
        }
        return switch (ogName) {
            case "leadership" -> "lux";
            case "diplomacy" -> "noctis";
            case "politics" -> "tyrannus";
            case "construction" -> "civitas";
            case "trade" -> "amicus";
            case "warfare" -> "calamitas";
            case "technology" -> "magus";
            case "imperial" -> "aeterna";
            default -> "action";
        };
    }

    public static void sendMessageToRightStratThread(Player player, Game game, String message, String stratName) {
        if (message.contains("please choose the planets you wish to exhaust.")) {
            return;
        }
        sendMessageToRightStratThread(player, game, message, getStratName(stratName, game), null);
    }

    public static String getStratName(int sc) {
        return switch (sc) {
            case 1 -> "leadership";
            case 2 -> "diplomacy";
            case 3 -> "politics";
            case 4 -> "construction";
            case 5 -> "trade";
            case 6 -> "warfare";
            case 7 -> "technology";
            case 8 -> "imperial";
            default -> "action";
        };
    }

    public static ThreadChannel getStratThreadForSc(Game game, int sc) {
        if (MegagameGroupService.isActive(game)) {
            return MegagameScThreads.forSc(game, sc);
        }
        return getRightStratThread(game, getStratName(getStratName(sc), game));
    }

    public static ThreadChannel getRightStratThread(Game game, String stratName) {
        List<ThreadChannel> threadChannels = game.getActionsChannel().getThreadChannels();
        String threadName = StrategyCardThreads.threadName(game, stratName.toLowerCase());
        for (ThreadChannel threadChannel_ : threadChannels) {
            if ((threadChannel_.getName().toLowerCase().startsWith(threadName.toLowerCase())
                            || threadChannel_
                                    .getName()
                                    .toLowerCase()
                                    .equals(threadName.toLowerCase() + "WinnuHero".toLowerCase()))
                    && (!"technology".equalsIgnoreCase(stratName) || !game.isComponentAction())) {
                return threadChannel_;
            }
        }
        return null;
    }

    public static void sendMessageToRightStratThread(
            Player player, Game game, String message, String stratName, @Nullable List<Button> buttons) {
        sendMessageToRightStratThread(player, game, message, stratName, buttons, null);
    }

    public static void sendMessageToRightStratThread(
            Player player,
            Game game,
            String message,
            String stratName,
            @Nullable List<Button> buttons,
            @Nullable Consumer<Message> sentMessageConsumer) {
        ThreadChannel threadChannel_ = MegagameGroupService.isActive(game) && player != null
                ? MegagameScThreads.forPlayer(game, player, stratName)
                : getRightStratThread(game, stratName);
        if (threadChannel_ != null) {
            MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                    threadChannel_, message, null, buttons, sentMessageConsumer);
            return;
        }
        if (player != null) {
            MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                    player.getCorrectChannel(), message, null, buttons, sentMessageConsumer);
        } else {
            MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                    game.getActionsChannel(), message, null, buttons, sentMessageConsumer);
        }
    }

    public static void offerCodexButtons(GenericInteractionCreateEvent event, Player player, Game game) {
        Button codex1 = Buttons.green(
                "codexCardPick_1", Msg.of("common.gameplay.codex.button").with("number", 1), Lang.of(game));
        Button codex2 = Buttons.green(
                "codexCardPick_2", Msg.of("common.gameplay.codex.button").with("number", 2), Lang.of(game));
        Button codex3 = Buttons.green(
                "codexCardPick_3", Msg.of("common.gameplay.codex.button").with("number", 3), Lang.of(game));
        String message = Texts.getBean().render(Msg.of("common.gameplay.codex"), Lang.of(game), game);
        int acCountLimit = getACLimit(game, player);
        int acCountPlayer = player.getAcCount();
        if (acCountPlayer + 3 > acCountLimit) {
            message += " "
                    + Texts.getBean()
                            .render(
                                    Msg.of("common.gameplay.limit")
                                            .with("limit", acCountLimit)
                                            .with("excess", acCountPlayer + 3 - acCountLimit),
                                    Lang.of(game),
                                    game);
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), message, List.of(codex1, codex2, codex3));
    }

    @ButtonHandler("desperadoDestroyer_")
    public static void desperadoDestroyer(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String tilePos = buttonID.split("_")[1];
        Tile tile = game.getTileByPosition(tilePos);
        AddUnitService.addUnits(event, tile, game, player.getColor(), "dd");
        deleteTheOneButton(event);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " used the desperado ability to place a destroyer in tile "
                        + tile.getRepresentationForButtons());
    }

    @ButtonHandler("sarMechStep1_")
    public static void resolveSARMechStep1(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String tilePos = buttonID.split("_")[1];
        String warfareOrNot = buttonID.split("_")[2];
        List<Button> buttons = new ArrayList<>();
        Tile tile = game.getTileByPosition(tilePos);
        for (UnitHolder uH : tile.getPlanetUnitHolders()) {
            if (player.getPlanetsAllianceMode().contains(uH.getName())) {
                buttons.add(Buttons.green(
                        "sarMechStep2_" + uH.getName() + "_" + warfareOrNot,
                        Msg.of("turn.selfAssemblyRoutines.placeMech.button")
                                .with("planet", planetArg(uH.getName(), game)),
                        Lang.of(game)));
            }
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Msg.of("turn.selfAssemblyRoutines.choosePlanet").with("player", unfoggedArg(player)),
                game,
                buttons);
        deleteButtonAndDeleteMessageIfEmpty(event);
    }

    @ButtonHandler("sarMechStep2_")
    public static void resolveSARMechStep2(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String planet = buttonID.split("_")[1];
        String warfareOrNot = buttonID.split("_")[2];
        String msg1 = render(
                Msg.of("turn.selfAssemblyRoutines.placed")
                        .with("player", emojiArg(player))
                        .with("planet", planetArg(planet, game)),
                Lang.of(game),
                game);
        player.exhaustTech("sar");
        Tile tile = game.getTileFromPlanet(planet);
        AddUnitService.addUnits(event, tile, game, player.getColor(), "mech " + planet);
        deleteMessage(event);
        sendMessageToRightStratThread(player, game, msg1, warfareOrNot);
        CommanderUnlockCheckService.checkPlayer(player, "naaz");
    }

    public static int getNumberOfStarCharts(Player player) {
        int count = 0;
        for (String relic : player.getRelics()) {
            if (relic.contains("starchart")) {
                count++;
            }
        }
        return count;
    }

    static void purge2StarCharters(Player player, Game game) {
        var relics = new ArrayList<>(player.getRelics());
        int count = 0;
        for (String relic : relics) {
            if (relic.contains("starchart") && count < 2) {
                count++;
                player.removeRelic(relic);
            }
        }
        if (game.isFowMode()) {
            FoWHelper.pingAllPlayersWithFullStats(game, null, player, "Purged 2 Star Charts.");
        }
        OblivionUnitHandler.doOblivionMechCheck(game, player);
    }

    public static void offerSpeakerButtons(Game game) {
        List<Button> assignSpeakerActionRow = getAssignSpeakerButtons(game);
        MessageHelper.sendMessageToChannelWithButtons(
                game.getMainGameChannel(),
                Msg.of("scs.politics.assignSpeaker").with("speaker", Arg.emoji(MiscEmojis.SpeakerToken)),
                game,
                assignSpeakerActionRow);
    }

    private static List<Button> getAssignSpeakerButtons(Game game) {
        List<Button> assignSpeakerButtons = new ArrayList<>();
        List<Player> players = new ArrayList<>(game.getRealPlayers());
        if (game.isFowMode()) {
            Collections.shuffle(players, RandomHelper.current());
        }
        for (Player player : players) {
            if (game.isFowMode() || !player.getUserID().equals(game.getSpeakerUserID())) {
                String faction = player.getFaction();
                if (faction != null && Mapper.isValidFaction(faction)) {
                    Button button = Buttons.gray("assignSpeaker_" + faction, null, player.getFactionEmojiOrColor());
                    assignSpeakerButtons.add(button);
                }
            }
        }
        return assignSpeakerButtons;
    }

    private static Map<UnitModel, Integer> getAllUnits(UnitHolder unitHolder, Player player) {
        String colorID = Mapper.getColorID(player.getColor());
        Map<String, Integer> unitsByAsyncId = unitHolder.getUnitAsyncIdsOnHolder(colorID);
        Map<UnitModel, Integer> unitsInCombat = unitsByAsyncId.entrySet().stream()
                .flatMap(entry -> player.getUnitsByAsyncID(entry.getKey()).stream()
                        .map(x -> new ImmutablePair<>(x, entry.getValue())))
                .collect(Collectors.toMap(Pair::getLeft, Pair::getRight));

        Map<UnitModel, Integer> output;

        output = new HashMap<>(
                unitsInCombat.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue)));

        for (UnitModel mod : output.keySet()) {
            if (!player.getPriorityUnitByAsyncID(mod.getAsyncId(), unitHolder)
                    .getAlias()
                    .equalsIgnoreCase(mod.getAlias())) {
                output.put(mod, 0);
                break;
            }
        }

        return output;
    }

    @ButtonHandler("autoProveEndurance_")
    public static void autoProveEndurance(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        game.setStoredValue("autoProveEndurance_" + player.getFaction(), buttonID.split("_")[1]);
        deleteMessage(event);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Texts.getBean().render(Msg.of("common.gameplay.logged"), Lang.of(game), game));
    }

    public static boolean isTileInOrAdjacentToPlayersHome(Game game, Tile tile, Player homeOwner, Player activePlayer) {
        Tile homeSystem = homeOwner.getHomeSystemTile();
        if (homeSystem == null) return false;
        if (homeSystem.getPosition().equals(tile.getPosition())) return true;
        return Adjacency.of(game, activePlayer).into(homeSystem.getPosition()).contains(tile.getPosition());
    }
}
