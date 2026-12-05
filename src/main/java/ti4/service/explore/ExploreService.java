package ti4.service.explore;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.explore.bluereverie.BlueReverieExploreHandler;
import ti4.discord.interactions.buttons.handlers.explore.theodisi.LostLegciesExploreHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.deep.DeepAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.deep.DeepUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ta.TaAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ta.TaLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ta.TaUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.frmisc.xyrix.XyrixPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.jotunn.JotunnLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.kairn.KairnTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.oblivion.OblivionUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.stoneborn.StonebornLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.stoneborn.StonebornTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.stoneborn.StonebornUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.arvaxi.ArvaxiAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.lunarium.LunariumAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.lunarium.LunariumBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.relics.theodisi.LostLegaciesRelicHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsDSButtonHandler;
import ti4.discord.interactions.commands.tokens.AddTokenCommand;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.AgendaHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.ButtonHelperAgents;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.ButtonHelperHeroes;
import ti4.helpers.ButtonHelperStats;
import ti4.helpers.Constants;
import ti4.helpers.DisasterWatchHelper;
import ti4.helpers.ExploreHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.RandomHelper;
import ti4.helpers.RelicHelper;
import ti4.helpers.StringHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.helpers.thirtyk.ThirtyKExplores;
import ti4.helpers.thundersedge.BreakthroughCommandHelper;
import ti4.helpers.thundersedge.DSHelperBreakthroughs;
import ti4.message.MessageHelper;
import ti4.model.AttachmentModel;
import ti4.model.ExploreModel;
import ti4.model.LeaderModel;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.model.TechnologyModel;
import ti4.model.TechnologyModel.TechnologyType;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.ColorEmojis;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.UnitEmojis;
import ti4.service.fow.FOWPlusService;
import ti4.service.fow.RiftSetModeService;
import ti4.service.game.MonumentsService;
import ti4.service.info.SecretObjectiveInfoService;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.leader.agent.AgentLifecycle;
import ti4.service.leader.agent.modules.homebrew.AugersAgent;
import ti4.service.leader.agent.modules.homebrew.LanefirAgent;
import ti4.service.map.FractureService;
import ti4.service.planet.AddPlanetService;
import ti4.service.planet.PlanetService;
import ti4.service.tech.ListTechService;
import ti4.service.unit.AddUnitService;
import ti4.spring.service.gameevent.GameEventService;
import ti4.spring.service.gameevent.GameEventType;

@UtilityClass
public class ExploreService {

    public void explorePlanet(
            GenericInteractionCreateEvent event,
            Tile tile,
            String planetName,
            String drawColor,
            Player player,
            boolean nraCheck,
            Game game,
            int numExplores,
            boolean ownerShipOverride) {
        if (!player.getPlanetsAllianceMode().contains(planetName) && !ownerShipOverride) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), "You do not control this planet, thus cannot explore it.");
            return;
        }
        game.removeStoredValue("revArcanumAgentExploreOptions_" + player.getFaction());
        boolean kolleccbt = drawColor.endsWith("kolleccbt");
        if (kolleccbt) {
            drawColor = drawColor.replace("kolleccbt", "");
        }
        game.setStoredValue(
                player.getFaction() + "planetsExplored",
                game.getStoredValue(player.getFaction() + "planetsExplored") + planetName + "*");

        if (RiftSetModeService.willPlanetGetStellarConverted(planetName, player, game, event)) {
            return;
        }
        if ("bozgarbia".equalsIgnoreCase(planetName)) {
            if (player.hasAbility("distant_suns")) {
                String reportMessage = """
                    Bozgarbia exploration with **Distant Suns** is not implemented.\

                    Please use `/explore draw_and_discard trait` then `/explore use explore_card_id` to manually resolve this exploration.\

                    -# (NB: Player chooses a trait, reveals two of that trait and one of each other; reveal four cards total.)""";
                MessageHelper.sendMessageToChannel(FoWHelper.actionsChannelOrLocal(game, event), reportMessage);
                return;
            }
            String cardIDC = game.drawExplore("CULTURAL");
            String cardIDH = game.drawExplore("INDUSTRIAL");
            String cardIDI = game.drawExplore("HAZARDOUS");

            ExploreModel exploreModelC = Mapper.getExplore(cardIDC);
            ExploreModel exploreModelH = Mapper.getExplore(cardIDH);
            ExploreModel exploreModelI = Mapper.getExplore(cardIDI);

            String indefiniteArticleC;
            String exploreNameC = exploreModelC.getName();
            if ("Freelancers".equalsIgnoreCase(exploreNameC)
                    || "Local Fabricators".equalsIgnoreCase(exploreNameC)
                    || "mirage".equalsIgnoreCase(cardIDC)) {
                indefiniteArticleC = "";
            } else if ("dmz".equalsIgnoreCase(cardIDC) || "toe".equalsIgnoreCase(cardIDC)) {
                indefiniteArticleC = "the ";
            } else if ("ls".equalsIgnoreCase(cardIDC)) {
                indefiniteArticleC = "some ";
            } else if ("aeiou".indexOf(exploreNameC.toLowerCase().charAt(0)) >= 0) {
                indefiniteArticleC = "an ";
            } else {
                indefiniteArticleC = "a ";
            }

            String indefiniteArticleH;
            String exploreNameH = exploreModelH.getName();
            if ("Freelancers".equalsIgnoreCase(exploreNameH)
                    || "Local Fabricators".equalsIgnoreCase(exploreNameH)
                    || "mirage".equalsIgnoreCase(cardIDH)) {
                indefiniteArticleH = "";
            } else if ("dmz".equalsIgnoreCase(cardIDH) || "toe".equalsIgnoreCase(cardIDH)) {
                indefiniteArticleH = "the ";
            } else if ("ls".equalsIgnoreCase(cardIDH)) {
                indefiniteArticleH = "some ";
            } else if ("aeiou".indexOf(exploreNameH.toLowerCase().charAt(0)) >= 0) {
                indefiniteArticleH = "an ";
            } else {
                indefiniteArticleH = "a ";
            }

            String indefiniteArticleI;
            String exploreNameI = exploreModelI.getName();
            if ("Freelancers".equalsIgnoreCase(exploreNameI)
                    || "Local Fabricators".equalsIgnoreCase(exploreNameI)
                    || "mirage".equalsIgnoreCase(cardIDI)) {
                indefiniteArticleI = "";
            } else if ("dmz".equalsIgnoreCase(cardIDI) || "toe".equalsIgnoreCase(cardIDI)) {
                indefiniteArticleI = "the ";
            } else if ("ls".equalsIgnoreCase(cardIDI)) {
                indefiniteArticleI = "some ";
            } else if ("aeiou".indexOf(exploreNameI.toLowerCase().charAt(0)) >= 0) {
                indefiniteArticleI = "an ";
            } else {
                indefiniteArticleI = "a ";
            }

            String reportMessage = player.getFactionEmoji() + " explored " + MiscEmojis.LegendaryPlanet
                    + "Bozgarbia ability and found " + indefiniteArticleC + "_" + exploreNameC + "_, "
                    + indefiniteArticleH + "_" + exploreNameH + "_ and " + indefiniteArticleI + "_" + exploreNameI
                    + "_.";
            MessageHelper.sendMessageToChannel(FoWHelper.actionsChannelOrLocal(game, event), reportMessage);

            Button resolveExploreC = Buttons.green(
                    "resolve_explore_" + cardIDC + "_" + planetName + "_distantSuns", exploreModelC.getName());
            Button resolveExploreH = Buttons.green(
                    "resolve_explore_" + cardIDH + "_" + planetName + "_distantSuns", exploreModelH.getName());
            Button resolveExploreI = Buttons.green(
                    "resolve_explore_" + cardIDI + "_" + planetName + "_distantSuns", exploreModelI.getName());
            List<Button> buttons = List.of(resolveExploreC, resolveExploreH, resolveExploreI);
            List<MessageEmbed> embeds = List.of(
                    exploreModelC.getRepresentationEmbed(),
                    exploreModelH.getRepresentationEmbed(),
                    exploreModelI.getRepresentationEmbed());
            String message = player.getRepresentation() + " please choose 1 exploration card to resolve.";
            MessageHelper.sendMessageToChannelWithEmbedsAndButtons(event.getMessageChannel(), message, embeds, buttons);
            return;
        }

        if (!nraCheck && StonebornUnitHandler.offerGolemExplore(game, player, tile, planetName, drawColor, event)) {
            return;
        }
        if (player.hasAbility("distant_suns") && Helper.mechCheck(planetName, game, player) && !nraCheck) {
            if (player.hasTech("pfa")) { // Pre-Fab Arcologies
                PlanetService.refreshPlanet(player, planetName);
                MessageHelper.sendMessageToChannel(
                        (MessageChannel) event.getChannel(),
                        Mapper.getPlanet(planetName).getName()
                                + " has been automatically readied because you have _Pre-Fab Arcologies_.");
            }
            String message =
                    "Please decide whether or not to use your " + FactionEmojis.Naaz + "**Distant Suns** ability.";
            Button resolveExplore1 = Buttons.green(
                    "distant_suns_accept_" + planetName + "_" + drawColor, "Choose from 2 Exploration Cards");
            Button resolveExplore2 = Buttons.red(
                    "distant_suns_decline_" + planetName + "_" + drawColor, "Resolve First Exploration Card Only");
            List<Button> buttons = List.of(resolveExplore1, resolveExplore2);
            MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
            return;
        }
        if (numExplores == 2) {
            String cardID1 = game.drawExplore(drawColor);
            String cardID2 = game.drawExplore(drawColor);

            if (cardID1 == null) {
                MessageHelper.sendMessageToChannel(event.getMessageChannel(), "Planet cannot be explored.");
                return;
            }
            if (cardID2.equalsIgnoreCase(cardID1)) {
                cardID2 = game.drawExplore(drawColor);
            }
            if (game.playerHasLeaderUnlockedOrAlliance(player, "lanefircommander")) {
                Units.UnitKey infKey = Mapper.getUnitKey("gf", player.getColor());
                Tile tileWithPlanet = game.getTileFromPlanet(planetName);
                if (tileWithPlanet == null) {
                    MessageHelper.sendMessageToEventChannel(
                            event, "An error occurred while placing 1 infantry. Resolve manually.");
                    return;
                }
                tileWithPlanet.getUnitHolders().get(planetName).addUnit(infKey, 1);
                MessageHelper.sendMessageToChannel(
                        (MessageChannel) event.getChannel(),
                        "Added infantry to " + planetName + " because of Master Halbert, the Lanefir Commander.");
            }
            ExploreModel exploreModel1 = Mapper.getExplore(cardID1);
            ExploreModel exploreModel2 = Mapper.getExplore(cardID2);

            String indefiniteArticle1;
            String exploreName1 = exploreModel1.getName();
            if ("Freelancers".equalsIgnoreCase(exploreName1)
                    || "Local Fabricators".equalsIgnoreCase(exploreName1)
                    || "mirage".equalsIgnoreCase(cardID1)) {
                indefiniteArticle1 = "";
            } else if ("dmz".equalsIgnoreCase(cardID1) || "toe".equalsIgnoreCase(cardID1)) {
                indefiniteArticle1 = "the ";
            } else if ("ls".equalsIgnoreCase(cardID1)) {
                indefiniteArticle1 = "some ";
            } else if ("aeiou".indexOf(exploreName1.toLowerCase().charAt(0)) >= 0) {
                indefiniteArticle1 = "an ";
            } else {
                indefiniteArticle1 = "a ";
            }

            String indefiniteArticle2;
            String exploreName2 = exploreModel2.getName();
            if ("Freelancers".equalsIgnoreCase(exploreName2)
                    || "Local Fabricators".equalsIgnoreCase(exploreName2)
                    || "mirage".equalsIgnoreCase(cardID2)) {
                indefiniteArticle2 = "";
            } else if ("dmz".equalsIgnoreCase(cardID2) || "toe".equalsIgnoreCase(cardID2)) {
                indefiniteArticle2 = "the ";
            } else if ("ls".equalsIgnoreCase(cardID2)) {
                indefiniteArticle2 = "some ";
            } else if ("aeiou".indexOf(exploreName2.toLowerCase().charAt(0)) >= 0) {
                indefiniteArticle2 = "an ";
            } else {
                indefiniteArticle2 = "a ";
            }

            String source = player.hasAbility("distant_suns")
                    ? FactionEmojis.Naaz + "**Distant Suns** ability"
                    : "a Golem (Stoneborn mech)";
            String reportMessage = player.getFactionEmoji() + " used " + source + " and found " + indefiniteArticle1
                    + "_" + exploreName1
                    + "_ and " + indefiniteArticle2 + "_" + exploreName2 + "_ on "
                    + Helper.getPlanetRepresentationPlusEmoji(planetName) + ".";

            if (exploreName1.equals(exploreName2)) {
                reportMessage += " Auto-resolving.";
            }

            MessageHelper.sendMessageToChannel(FoWHelper.actionsChannelOrLocal(game, event), reportMessage);

            if (exploreName1.equals(exploreName2)) {
                resolveExploreAuto(event, player, cardID1, planetName, game);
                return;
            }

            Button resolveExplore1 = Buttons.green(
                    "resolve_explore_" + cardID1 + "_" + planetName + "_distantSuns", exploreModel1.getName());
            Button resolveExplore2 = Buttons.green(
                    "resolve_explore_" + cardID2 + "_" + planetName + "_distantSuns", exploreModel2.getName());
            List<Button> buttons = List.of(resolveExplore1, resolveExplore2);
            List<MessageEmbed> embeds =
                    List.of(exploreModel1.getRepresentationEmbed(), exploreModel2.getRepresentationEmbed());
            String message = player.getRepresentation() + " please choose 1 exploration card to resolve.";
            MessageHelper.sendMessageToChannelWithEmbedsAndButtons(event.getMessageChannel(), message, embeds, buttons);
            return;
        }
        if ((player.hasAbility("deep_mining") || player.hasTech("tf-deepinstallations")) && tile != null) {
            UnitHolder unitHolder = tile.getUnitHolders().get(planetName);
            if (unitHolder.getUnitCount(Units.UnitType.Mech, player.getColor()) > 0
                    || unitHolder.getUnitCount(Units.UnitType.Spacedock, player.getColor()) > 0
                    || unitHolder.getUnitCount(Units.UnitType.Pds, player.getColor()) > 0) {
                if (!nraCheck) {
                    String message = "Please decide whether or not to use your " + FactionEmojis.gledge
                            + "**Deep Mining** (gain 1 trade good instead of exploring) ability.";
                    Button resolveExplore1 = Buttons.green("deep_mining_accept", "Gain 1 Trade Good");
                    Button resolveExplore2 =
                            Buttons.red("deep_mining_decline_" + planetName + "_" + drawColor, "Explore");
                    List<Button> buttons = List.of(resolveExplore1, resolveExplore2);
                    MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
                    return;
                }
            }
        }

        if (kolleccbt) {
            player.setBreakthroughExhausted("kolleccbt", true);
            MessageHelper.sendMessageToChannel(
                    (MessageChannel) event.getChannel(),
                    player.getRepresentation()
                            + " has exhausted _The Collector's Museum_ to explore from the discard pile of "
                            + drawColor + " on " + planetName
                            + ". Not yet implemented fully. Please use `/explore shuffle_back_into_deck` and then `/explore use` to resolve (and then maybe `/explore shuffle_back_into_deck` back into deck again).");
            return;
        }
        String cardID = game.drawExplore(drawColor);
        if (cardID == null) {
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), "Planet cannot be explored");
            return;
        }
        String position_ = tile == null ? "none" : tile.getPosition();
        String messageText =
                player.getRepresentation() + " explored " + ExploreEmojis.getTraitEmoji(drawColor) + "Planet "
                        + Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence(planetName, game) + " in tile "
                        + position_ + ":";
        if (LanefirAgent.canRedraw(player)) {
            ExploreModel exploreModel = Mapper.getExplore(cardID);
            String name1 = exploreModel.getName();
            List<Button> buttons = LanefirAgent.planetButtons(player, drawColor, cardID, planetName);
            String message = LanefirAgent.offerMessage(game, player);
            FoWHelper.announcePublicOrLocal(
                    game,
                    event,
                    player.getFactionEmoji() + " found a " + name1 + " on " + planetName,
                    "Found a " + name1 + " on " + planetName);
            ExploreModel exploreModel1 = Mapper.getExplore(cardID);
            List<MessageEmbed> embeds = List.of(exploreModel1.getRepresentationEmbed());
            MessageHelper.sendMessageToChannelWithEmbedsAndButtons(event.getMessageChannel(), message, embeds, buttons);
            return;
        }
        if (player.hasUnlockedBreakthrough("augersbt")) {
            ExploreModel exploreModel = Mapper.getExplore(cardID);
            String name1 = exploreModel.getName();
            Button resolveExplore1 = Buttons.green(
                    "absolsdn_Decline_" + drawColor + "_" + cardID + "_" + planetName, "Resolve " + name1);
            Button resolveExplore2 = Buttons.green(
                    "draw_1_ACDelete", "Draw 1 Action Card Instead With Breakthrough", FactionEmojis.augers);
            List<Button> buttons = List.of(resolveExplore1, resolveExplore2);
            String message = player.getRepresentationUnfogged()
                    + " You have Augers Breakthrough, and thus may decline this exploration to draw 1 action card instead.";
            FoWHelper.announcePublicOrLocal(
                    game,
                    event,
                    player.getFactionEmoji() + " found a " + name1 + " on " + planetName + ".",
                    "Found a " + name1 + " on " + planetName + ".");
            ExploreModel exploreModel1 = Mapper.getExplore(cardID);
            List<MessageEmbed> embeds = List.of(exploreModel1.getRepresentationEmbed());
            MessageHelper.sendMessageToChannelWithEmbedsAndButtons(event.getMessageChannel(), message, embeds, buttons);
            return;
        }
        if (player.hasTech("absol_sdn")) {
            ExploreModel exploreModel = Mapper.getExplore(cardID);
            String name1 = exploreModel.getName();
            Button resolveExplore1 = Buttons.green(
                    "absolsdn_Decline_" + drawColor + "_" + cardID + "_" + planetName, "Resolve " + name1);
            Button resolveExplore2 =
                    Buttons.green("absolsdn_Accept" + drawColor + "_" + planetName, "Gain 1 Trade Good");
            List<Button> buttons = List.of(resolveExplore1, resolveExplore2);
            String message = player.getRepresentationUnfogged()
                    + " You have _Scanlink Drone Network_, and thus may decline this exploration to gain 1 trade good.";
            FoWHelper.announcePublicOrLocal(
                    game,
                    event,
                    player.getFactionEmoji() + " found a " + name1 + " on " + planetName + ".",
                    "Found a " + name1 + " on " + planetName + ".");
            ExploreModel exploreModel1 = Mapper.getExplore(cardID);
            List<MessageEmbed> embeds = List.of(exploreModel1.getRepresentationEmbed());
            MessageHelper.sendMessageToChannelWithEmbedsAndButtons(event.getMessageChannel(), message, embeds, buttons);
            return;
        }
        if (player.hasAbility("doctrine_discovery")) {
            ExploreModel exploreModel = Mapper.getExplore(cardID);
            String name1 = exploreModel.getName();
            Button resolveExplore1 = Buttons.green(
                    "natauDiscovery_Decline_" + drawColor + "_" + cardID + "_" + planetName, "Resolve " + name1);
            Button resolveExplore2 =
                    Buttons.green("natauDiscovery_Accept" + drawColor + "_" + planetName, "Gain 1 Trade Good");
            List<Button> buttons = List.of(resolveExplore1, resolveExplore2);
            String message = player.getRepresentationUnfogged()
                    + " You have _Discovery_, and thus may decline this exploration to gain 1 trade good.";
            FoWHelper.announcePublicOrLocal(
                    game,
                    event,
                    player.getFactionEmoji() + " found a " + name1 + " on " + planetName + ".",
                    "Found a " + name1 + " on " + planetName + ".");
            ExploreModel exploreModel1 = Mapper.getExplore(cardID);
            List<MessageEmbed> embeds = List.of(exploreModel1.getRepresentationEmbed());
            MessageHelper.sendMessageToChannelWithEmbedsAndButtons(event.getMessageChannel(), message, embeds, buttons);
            return;
        }
        Planet exploredPlanet = planetName == null ? null : game.getUnitHolderFromPlanet(planetName);
        boolean isPlanetExplore = !Constants.FRONTIER.equals(drawColor) && exploredPlanet != null;
        if (isPlanetExplore
                && TaAbilityHandler.offerPerfectArchitecture(
                        event, player, game, tile, planetName, cardID, drawColor)) {
            return;
        }
        if (isPlanetExplore) {
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.green(
                    "resolve_explore_" + cardID + "_" + planetName,
                    "Resolve " + Mapper.getExplore(cardID).getName()));

            RevenantLeadersHandler.addArlirMirroredButton(buttons, game, player, planetName, cardID, drawColor);
            JotunnLeadersHandler.addExploreButton(buttons, player, tile, cardID);

            if (buttons.size() > 1) {
                List<MessageEmbed> embeds = List.of(Mapper.getExplore(cardID).getRepresentationEmbed());
                MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                        event.getMessageChannel(),
                        player.getRepresentation() + ", choose how to resolve this exploration.",
                        embeds,
                        buttons);
                return;
            }
        }
        resolveExplore(event, cardID, tile, planetName, messageText, player, game);
        if (player.hasTech("pfa")) { // Pre-Fab Arcologies
            PlanetService.refreshPlanet(player, planetName);
            MessageHelper.sendMessageToChannel(
                    (MessageChannel) event.getChannel(),
                    Mapper.getPlanet(planetName).getName()
                            + " has been automatically readied because you have _Pre-Fab Arcologies_.");
        }
        if (player.hasAbility("ultimate_authority")) {
            ArvaxiAbilityHandler.onExplorePlanet(player, game, planetName);
        }
        if (ButtonHelper.doesPlayerHaveFSHere("ghemina_flagship_lord", player, tile)) {
            AddUnitService.addUnits(event, tile, game, player.getColor(), "1 inf " + planetName);
            MessageHelper.sendMessageToChannel(
                    (MessageChannel) event.getChannel(),
                    "Infantry added due to presence of The Lord (a Ghemina flagship) . Technically happens after exploring.");
        }
        if (game.playerHasLeaderUnlockedOrAlliance(player, "florzencommander")
                && game.getPhaseOfGame().contains("agenda")) {
            PlanetService.refreshPlanet(player, planetName);
            MessageHelper.sendMessageToChannel(
                    (MessageChannel) event.getChannel(),
                    planetName + " has been readied because of Quaxdol Junitas, the Florzen Commander.");
            AgendaHelper.listVoteCountIfUnfogged(game);
        }
        if (game.playerHasLeaderUnlockedOrAlliance(player, "lanefircommander")) {
            Units.UnitKey infKey = Mapper.getUnitKey("gf", player.getColor());
            Tile tileWithPlanet = game.getTileFromPlanet(planetName);
            if (tileWithPlanet == null) {
                MessageHelper.sendMessageToEventChannel(
                        event, "An error occurred while placing 1 infantry. Resolve manually.");
                return;
            }
            tileWithPlanet.getUnitHolders().get(planetName).addUnit(infKey, 1);
            MessageHelper.sendMessageToChannel(
                    (MessageChannel) event.getChannel(),
                    "Added infantry to " + planetName + " because of Master Halbert, the Lanefir Commander.");
        }
        if (player.hasTech("dslaner")) {
            player.setAtsCount(player.getAtsCount() + numExplores);
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), player.getRepresentation() + " put 1 commodity on _ATS Armaments_.");
        }
        if (game.playerHasLeaderUnlockedOrAlliance(player, "tacommander")) {
            TaLeadersHandler.resolveTaCommander(player, tile, game, planetName);
        }
        if (ButtonHelper.isPlanetLegendaryOrTechSkip(planetName, game)
                && Helper.getPlayerFromUnlockedLeader(game, "augersagent") != null) {
            for (Player p2 : game.getRealPlayers()) {
                if (p2.hasUnexhaustedLeader("augersagent")) {
                    List<Button> buttons = new ArrayList<>();
                    buttons.add(AugersAgent.button(p2, player));
                    buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
                    String msg2 = p2.getRepresentationUnfogged() + " you may use "
                            + AgentLifecycle.agentNameForHolder(game, p2, "augersagent") + ", on "
                            + player.getFactionEmojiOrColor() + " to give them 2 trade goods.";
                    MessageHelper.sendMessageToChannelWithButtons(p2.getCardsInfoThread(), msg2, buttons);
                }
            }
        }
        if (game.isMonumentsMode()) {
            Player monumentPlayer = MonumentsService.getMonumentOwner(game, "bentor_monument");
            if (monumentPlayer != null
                    && !MonumentsService.isMonumentOnBoard(game, monumentPlayer, "bentor_monument")
                    && player != monumentPlayer
                    && MonumentsDSButtonHandler.isPlanetNotAdjacentToHomeSystem(game, exploredPlanet, player)
                    && Mapper.getUnit("bentor_monument").canBePlacedOnPlanetTypes(exploredPlanet.getPlanetTypes())
                    && !exploredPlanet.getUnitKeys().isEmpty()) {
                MessageHelper.sendMessageToChannelWithButton(
                        monumentPlayer.getCardsInfoThread(),
                        monumentPlayer.getRepresentation()
                                + ", " + player.getRepresentationNoPing() + " has explored "
                                + exploredPlanet.getRepresentation(game)
                                + " and as such, you may choose to deploy _Tucc Academy_ to that planet and explore it.",
                        MonumentsDSButtonHandler.getTuccAcademyButton(monumentPlayer, player, exploredPlanet));
            }
        }
    }

    private static void recordExploreResolved(
            Game game, Player player, ExploreModel exploreModel, Tile tile, String planetID) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("cardId", exploreModel.getId());
        payload.put("cardName", exploreModel.getName());
        payload.put("exploreType", exploreModel.getType());
        payload.put("planet", planetID);
        payload.put("tile", tile == null ? null : tile.getPosition());
        GameEventService.commit(game, GameEventType.EXPLORE_RESOLVED, player, payload);
    }

    public static void resolveExplore(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String bID = buttonID.replace("resolve_explore_", "");
        String[] info = bID.split("_");
        String cardID = info[0];
        String planetName = info[1];
        Tile tile = game.getTileFromPlanet(planetName);
        String tileName = tile == null ? "no tile" : tile.getPosition();
        String messageText = player.getRepresentationNoPing() + " explored the planet "
                + Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence(planetName, game) + " in tile "
                + tileName + ":";
        if (buttonID.contains("_distantSuns")) {
            messageText = player.getRepresentationNoPing() + " chose to resolve _"
                    + Mapper.getExplore(cardID).getName() + "_.";
        }
        resolveExplore(event, cardID, tile, planetName, messageText, player, game);
        ButtonHelper.deleteMessage(event);
    }

    private static void resolveExploreAuto(
            GenericInteractionCreateEvent event, Player player, String cardID, String planetName, Game game) {
        Tile tile = game.getTileFromPlanet(planetName);
        String messageText = player.getRepresentationNoPing() + " \"chose\" to resolve _"
                + Mapper.getExplore(cardID).getName() + "_.";
        resolveExplore(event, cardID, tile, planetName, messageText, player, game);
    }

    public static void resolveExplore(
            GenericInteractionCreateEvent event,
            String cardID,
            Tile tile,
            String planetID,
            String messageText,
            Player player,
            Game game) {
        if (player == null) {
            MessageHelper.sendMessageToEventChannel(event, "Player could not be found");
            return;
        }
        if (game == null) {
            MessageHelper.sendMessageToEventChannel(event, "Game could not be found");
            return;
        }
        String ogID = cardID;

        cardID = cardID.replace("extra1", "");
        cardID = cardID.replace("extra2", "");
        ExploreModel exploreModel = Mapper.getExplore(cardID);
        if (exploreModel == null) {
            MessageHelper.sendMessageToEventChannel(event, "ExploreModel could not be found: " + cardID);
            return;
        }

        recordExploreResolved(game, player, exploreModel, tile, planetID);
        MessageEmbed exploreEmbed = exploreModel.getRepresentationEmbed(false, true);
        MessageHelper.sendMessageToChannelWithEmbed(player.getCorrectChannel(), messageText, exploreEmbed);

        StringBuilder message;
        String indefiniteArticle;
        String exploreName = exploreModel.getName();
        if ("Freelancers".equalsIgnoreCase(exploreName)
                || "Local Fabricators".equalsIgnoreCase(exploreName)
                || "mirage".equalsIgnoreCase(cardID)) {
            indefiniteArticle = "";
        } else if ("dmz".equalsIgnoreCase(cardID) || "toe".equalsIgnoreCase(cardID)) {
            indefiniteArticle = "the ";
        } else if ("ls".equalsIgnoreCase(cardID)) {
            indefiniteArticle = "some ";
        } else if ("aeiou".indexOf(exploreName.toLowerCase().charAt(0)) >= 0) {
            indefiniteArticle = "an ";
        } else {
            indefiniteArticle = "a ";
        }
        message = new StringBuilder(player.getFactionEmoji() + " found " + indefiniteArticle + "_" + exploreName + "_");
        if (planetID != null) {
            message.append(" on ").append(Helper.getPlanetRepresentation(planetID, game));
        }
        message.append(".");
        if (!game.isFowMode() && (event.getChannel() != game.getActionsChannel())) {
            MessageHelper.sendMessageToChannel(game.getActionsChannel(), message.toString());
        }
        game.setStoredValue(
                "currentActionSummary" + player.getFaction(),
                game.getStoredValue("currentActionSummary" + player.getFaction()) + " "
                        + StringUtils.capitalize(message.toString()));

        if (tile == null) {
            tile = game.getTileFromPlanet(planetID);
        }

        // Generic Resolution Handling
        switch (exploreModel.getResolution().toLowerCase()) {
            case Constants.FRAGMENT -> {
                player.addFragment(cardID);
                game.purgeExplore(ogID);
                KairnTechHandler.offerSurveyorsLensReady(event, game, player, tile, planetID, cardID);
            }
            case "leader" -> {
                String leader = cardID.replace("gain", "");
                player.addLeader(leader);
                MessageHelper.sendMessageToEventChannel(event, "Leader has been added to your party");
                game.purgeExplore(ogID);
            }
            case Constants.ATTACH -> {
                String attachment = exploreModel.getAttachmentId().orElse("");
                String attachmentFilename = Mapper.getAttachmentImagePath(attachment);
                if (attachmentFilename == null || tile == null || planetID == null) {
                    message = new StringBuilder("Invalid attachment, tile, or planet");
                } else {
                    PlanetModel planetInfo = Mapper.getPlanet(planetID);
                    if (Optional.ofNullable(planetInfo).isPresent()) {
                        if (!Optional.ofNullable(planetInfo.getTechSpecialties())
                                        .orElse(new ArrayList<>())
                                        .isEmpty()
                                || ButtonHelper.doesPlanetHaveAttachmentTechSkip(tile, planetID)) {
                            if ("diversifiedresearchfacility".equals(attachment)) {
                                attachment = "diversifiedresearchfacilitystat";
                                attachmentFilename = Mapper.getAttachmentImagePath(attachment);
                            } else if ((Constants.WARFARE.equals(attachment)
                                    || Constants.PROPULSION.equals(attachment)
                                    || Constants.CYBERNETIC.equals(attachment)
                                    || Constants.BIOTIC.equals(attachment)
                                    || Constants.WEAPON.equals(attachment))) {
                                attachment += "stat";
                                String attachmentID = Mapper.getAttachmentImagePath(attachment);
                                if (attachmentID != null) {
                                    attachmentFilename = attachmentID;
                                }
                            }
                        }
                    }

                    AttachmentModel aModel = Mapper.getAttachmentInfo(attachment);
                    tile.addToken(attachmentFilename, planetID);
                    TaUnitHandler.offerTaMechDeploy(event, player, game, tile, planetID);
                    message = new StringBuilder("Attachment _" + aModel.getName() + "_ added to "
                            + Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence(planetID, game) + ".");
                    if (Constants.DMZ.equals(attachment)) {
                        String dmzLargeFilename = Mapper.getTokenID(Constants.DMZ_LARGE);
                        tile.addToken(dmzLargeFilename, planetID);
                        Map<String, UnitHolder> unitHolders = tile.getUnitHolders();
                        UnitHolder planetUnitHolder = unitHolders.get(planetID);
                        UnitHolder spaceUnitHolder = unitHolders.get(Constants.SPACE);
                        for (Player p2 : game.getPlayers().values()) {
                            List<String> groundForces = new ArrayList<>();
                            List<String> structures = new ArrayList<>();
                            for (UnitKey key : planetUnitHolder.getUnitKeys()) {
                                if (!p2.getColor().equals(key.getColor())) continue;
                                int amt = planetUnitHolder.getUnitCount(key);
                                var removed = planetUnitHolder.removeUnit(key, amt);
                                if (Set.of(UnitType.Fighter, UnitType.Infantry, UnitType.Mech)
                                        .contains(key.unitType())) {
                                    spaceUnitHolder.addUnitsWithStates(key, removed);
                                    groundForces.addAll(Collections.nCopies(
                                            amt, key.unitEmoji().emojiString()));
                                } else {
                                    structures.addAll(Collections.nCopies(
                                            amt, key.unitEmoji().emojiString()));
                                }
                            }
                            if (!groundForces.isEmpty()) {
                                message.append('\n')
                                        .append(p2.getRepresentationUnfogged())
                                        .append(", your ")
                                        .append(String.join("", groundForces))
                                        .append(' ')
                                        .append(groundForces.size() == 1 ? "has" : "have")
                                        .append(" been yote into space")
                                        .append(structures.isEmpty() ? "." : "");
                            }
                            if (!structures.isEmpty()) {
                                message.append(
                                                groundForces.isEmpty()
                                                        ? "\n" + p2.getRepresentationUnfogged() + ", "
                                                        : ", and ")
                                        .append("your ")
                                        .append(String.join("", structures))
                                        .append(' ')
                                        .append(structures.size() == 1 ? "has" : "have")
                                        .append(" been yote into the shadow realm.");
                                if (!game.isFowMode()) {
                                    DisasterWatchHelper.sendMessageInDisasterWatch(
                                            game,
                                            "\\> \"" + String.join("", structures) + "⁉️" + UnitEmojis.Blank
                                                    + "🇾​🇪​🇪​🇹‼️\"\n\\- _Demilitarized Zone_, to "
                                                    + p2.getRepresentation() + ", in " + game.getName() + ".");
                                }
                            }
                        }
                    }

                    game.purgeExplore(ogID);
                    CommanderUnlockCheckService.checkPlayer(player, "sol", "xxcha");
                    ButtonHelper.checkFleetAndCapacity(player, game, tile);
                }
            }
            case Constants.TOKEN -> {
                String token = exploreModel.getAttachmentId().orElse("");
                String tokenFilename = Mapper.getTokenID(token);
                if (tokenFilename == null || tile == null) {
                    message = new StringBuilder("Invalid token or tile");
                } else {
                    if (tile.isScar(game) && ("ionalpha".equalsIgnoreCase(token) || "gamma".equalsIgnoreCase(token))) {
                        message = new StringBuilder(
                                "Token `" + token + "` was not added to tile " + tile.getAutoCompleteName()
                                        + " because it is an entropic scar and cannot have wormholes.");
                    } else {
                        if ("ionalpha".equalsIgnoreCase(token)) {
                            message = new StringBuilder(player.getRepresentation()
                                    + ", please choose if the _Ion Storm_ is placed on its alpha or beta side.");
                            List<Button> buttonIon = new ArrayList<>();
                            buttonIon.add(Buttons.gray(
                                    "addIonStorm_alpha_" + tile.getPosition(),
                                    "Place an Alpha",
                                    MiscEmojis.CreussAlpha));
                            buttonIon.add(Buttons.green(
                                    "addIonStorm_beta_" + tile.getPosition(), "Place a Beta", MiscEmojis.CreussBeta));
                            MessageHelper.sendMessageToChannelWithButtons(
                                    player.getCorrectChannel(), message.toString(), buttonIon);
                        } else {
                            tile.addToken(tokenFilename, Constants.SPACE);
                            message = new StringBuilder(
                                    "Token `" + token + "` added to tile " + tile.getAutoCompleteName() + ".");
                            if ("gamma".equalsIgnoreCase(token) && "mallice".equals(planetID) && !game.isFowMode()) {
                                DisasterWatchHelper.sendMessageInDisasterWatch(
                                        game,
                                        player.getRepresentation() + " has explored Mallice in " + game.getName()
                                                + ", and discovered the _Gamma Wormhole_.");
                            }
                            if ("loststation".equalsIgnoreCase(token)) {
                                Helper.addTokenPlanetToTile(game, tile, "loststation");
                                game.clearPlanetsCache();
                                player.addPlanet("loststation");
                                player.refreshPlanet("loststation");
                                MessageHelper.sendMessageToChannel(
                                        event.getMessageChannel(),
                                        "Lost Station added to map, play area, and readied.");
                            }
                            DSHelperBreakthroughs.doLanefirBtCheck(game, player);
                            OblivionUnitHandler.doOblivionMechCheck(game, player);
                            StonebornLeadersHandler.resolveTempusAfterNonActionCardComponentPurge(game, player);
                        }
                    }

                    if (Constants.MIRAGE.equalsIgnoreCase(token)) {
                        Helper.addTokenPlanetToTile(game, tile, Constants.MIRAGE);
                        game.clearPlanetsCache();
                        message = new StringBuilder(
                                "Mirage added to map, added to your play area, readied, and explored!");
                        if (!game.isFowMode()
                                && FoWHelper.playerHasShipsInSystem(player, tile)
                                && tile.getPlanetUnitHolders().size() == 1) {
                            if (game.getRevealedPublicObjectives().containsKey("deep_space")
                                    && !game.didPlayerScoreThisAlready(player.getUserID(), "deep_space")) {
                                DisasterWatchHelper.sendMessageInDisasterWatch(
                                        game,
                                        player.getRepresentation() + " is attempting to _Explore Deep Space_ in "
                                                + game.getName() + ". Alas, alack, they have discovered Mirage!");
                            } else if (game.getRevealedPublicObjectives().containsKey("vast_territories")
                                    && !game.didPlayerScoreThisAlready(player.getUserID(), "vast_territories")) {
                                DisasterWatchHelper.sendMessageInDisasterWatch(
                                        game,
                                        player.getRepresentation() + " is attempting to _Patrol Vast Territories_ in "
                                                + game.getName() + ". Alas, alack, they have discovered Mirage!");
                            }
                        }
                        DSHelperBreakthroughs.doLanefirBtCheck(game, player);
                        OblivionUnitHandler.doOblivionMechCheck(game, player);
                        StonebornLeadersHandler.resolveTempusAfterNonActionCardComponentPurge(game, player);
                    }
                    game.purgeExplore(ogID);
                    if (StringUtils.containsIgnoreCase(exploreModel.getText(), "purge this card")) {
                        DeepAbilityHandler.offerEnergySiphon(player);
                    }
                }
            }
        }
        MessageHelper.sendMessageToEventChannel(event, message.toString());
        message = new StringBuilder("Card has been discarded. Resolve effects manually.");
        String planetName = Mapper.getPlanet(planetID) == null
                ? "`error?`"
                : Mapper.getPlanet(planetID).getName();
        Button decline = Buttons.red("decline_explore", "Decline Exploration");
        String fragMessage = player.getFactionEmojiOrColor() + " gained "
                + (exploreModel.getAlias().contains("supermassive") ? "a supermassive " : "a ") + "%s fragment.";
        if (RandomHelper.isOneInX(100)) {
            fragMessage = "%s\n" + ExploreEmojis.LinkGet;
        }

        // Specific Explore Handling
        switch (cardID) {
            case "crf1",
                    "crf2",
                    "crf3",
                    "crf4",
                    "crf5",
                    "crf6",
                    "crf7",
                    "crf8",
                    "crf9",
                    "supermassivecultural",
                    "stonebornculturalfragment",
                    "stonebornculturalfragment2" ->
                MessageHelper.sendMessageToEventChannel(event, String.format(fragMessage, ExploreEmojis.CFrag));
            case "hrf1",
                    "hrf2",
                    "hrf3",
                    "hrf4",
                    "hrf5",
                    "hrf6",
                    "hrf7",
                    "supermassivehazardous",
                    "stonebornhazardousfragment",
                    "stonebornhazardousfragment2" ->
                MessageHelper.sendMessageToEventChannel(event, String.format(fragMessage, ExploreEmojis.HFrag));
            case "irf1",
                    "irf2",
                    "irf3",
                    "irf4",
                    "irf5",
                    "supermassiveindustrial",
                    "stonebornindustrialfragment",
                    "stonebornindustrialfragment2" ->
                MessageHelper.sendMessageToEventChannel(event, String.format(fragMessage, ExploreEmojis.IFrag));
            case "urf1",
                    "urf2",
                    "urf3",
                    "supermassiveunknown",
                    "stonebornunknownfragment",
                    "stonebornunknownfragment2" ->
                MessageHelper.sendMessageToEventChannel(event, String.format(fragMessage, ExploreEmojis.UFrag));
            case "ed1", "ed2" -> {
                message = new StringBuilder("_Enigmatic Device_ has been placed in play area.");
                player.addRelic(Constants.ENIGMATIC_DEVICE);
                game.purgeExplore(ogID);
                MessageHelper.sendMessageToEventChannel(event, message.toString());
            }
            case "lc1", "lc2" -> {
                ActionCardHelper.drawActionCards(player, 2);
                if (game.isFowMode()) {
                    FoWHelper.pingAllPlayersWithFullStats(game, event, player, "Drew 2 action cards.");
                }
            }
            case "fiveac1", "fiveac2", "fiveac3" -> {
                ActionCardHelper.drawActionCards(player, 5);
                if (game.isFowMode()) {
                    FoWHelper.pingAllPlayersWithFullStats(game, event, player, "Drew 5 action cards.");
                }
            }
            case "dv1",
                    "dv2",
                    "sodossierc1",
                    "sodossierc2",
                    "sodossierh1",
                    "sodossierh2",
                    "sodossieri1",
                    "sodossieri2",
                    "sodossierf1",
                    "sodossierf2" -> {
                boolean drew = game.drawSecretObjective(player.getUserID()) != null;
                message = new StringBuilder(
                        drew
                                ? "Drew a secret objective."
                                : "Could not draw a secret objective: no drawable secret objective is left in the deck.");
                if (game.isFowMode()) {
                    FoWHelper.pingAllPlayersWithFullStats(game, event, player, message.toString());
                }
                if (player.hasAbility("plausible_deniability")) {
                    game.drawSecretObjective(player.getUserID());
                    message.append(" Drew a second secret objective due to **Plausible Deniability**.");
                }
                if (player.hasAbility("multitasking")) {
                    LunariumAbilityHandler.offerFactionSheetCCButtons(game, player);
                }
                if (player.hasUnlockedBreakthrough("lunariumbt")) {
                    LunariumBreakthroughHandler.offerDarkSideExploitationButtons(game, player);
                }
                SecretObjectiveInfoService.sendSecretObjectiveInfo(game, player);
                MessageHelper.sendMessageToEventChannel(event, message.toString());
            }
            case "dw" -> {
                message = new StringBuilder("Drew a relic.");
                MessageHelper.sendMessageToEventChannel(event, message.toString());
                RelicHelper.drawRelicAndNotify(player, event, game);
            }
            case "ms1", "ms2" -> {
                if (player.getCommodities() == 0) {
                    int oldComm = player.getCommodities();
                    ButtonHelperStats.replenishComms(event, game, player, true);
                    message = new StringBuilder(
                            "Replenished Commodities (" + oldComm + "->" + player.getCommodities()
                                    + "). Reminder that this is optional, and that you may instead convert your existing commodities.");
                    MessageHelper.sendMessageToEventChannel(event, message.toString());
                } else {
                    message = new StringBuilder(
                            "You have " + player.getCommodities()
                                    + " commodities. You may convert them into trade goods, or replenish your commodities. Reminder that you can transact before resolving this if you have willing neighbors.");
                    List<Button> buttons = new ArrayList<>();
                    buttons.add(Buttons.green(
                            player.getFactionCheckerPrefix() + "mallice_convert_comm",
                            "Convert Commodities Into Trade Goods",
                            MiscEmojis.Wash));
                    buttons.add(Buttons.blue(
                            player.getFactionCheckerPrefix() + "resolveHarness",
                            "Replenish Commodities",
                            MiscEmojis.comm));
                    MessageHelper.sendMessageToChannelWithButtons(
                            event.getMessageChannel(), message.toString(), buttons);
                }
            }
            case Constants.MIRAGE -> {
                String mirageID = Constants.MIRAGE;
                PlanetModel planetValue = Mapper.getPlanet(mirageID);
                if (Optional.ofNullable(planetValue).isEmpty()) {
                    MessageHelper.sendMessageToEventChannel(event, "Invalid planet: " + mirageID);
                    return;
                }
                AddPlanetService.addPlanet(player, mirageID, game, null, false);
                PlanetService.refreshPlanet(player, mirageID);
                String exploreID = game.drawExplore(Constants.CULTURAL);
                if (exploreID == null) {
                    MessageHelper.sendMessageToEventChannel(
                            event, "Planet cannot be explored: " + mirageID + "\n> The Cultural deck may be empty");
                    return;
                }

                if (((game.getActivePlayerID() != null && !("".equalsIgnoreCase(game.getActivePlayerID())))
                                || game.getPhaseOfGame().contains("agenda"))
                        && player.hasUnit("saar_mech")
                        && !ButtonHelper.isLawInPlay(game, "articles_war")
                        && ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "mech") < 4) {
                    List<Button> saarButton = new ArrayList<>();
                    saarButton.add(Buttons.green(
                            "saarMechRes_" + "mirage",
                            "Pay 1 Trade Good for Mech on " + Helper.getPlanetRepresentation("mirage", game),
                            MiscEmojis.tg));
                    saarButton.add(Buttons.DECLINE_DELETE_BUTTONS);
                    MessageHelper.sendMessageToChannelWithButtons(
                            player.getCorrectChannel(),
                            player.getRepresentationUnfogged() + " you may pay 1 trade good to place 1 "
                                    + " mech here.\n-# Do not do this prior to exploring; it is an \"after\", while exploring is a \"when\".",
                            saarButton);
                }

                String exploredMessage = player.getRepresentation() + " explored the planet " + ExploreEmojis.Cultural
                        + Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence(mirageID, game)
                        + (tile == null ? "" : " in tile " + tile.getPosition() + ":");
                // MessageHelper.sendMessageToEventChannel(event, message);
                resolveExplore(event, exploreID, tile, mirageID, exploredMessage, player, game);
            }
            case "fb1", "fb2", "fb3", "fb4" -> {
                message = new StringBuilder("Resolve _Functioning Base_:\n-# You currently have "
                        + StringHelper.pluralize(player.getTg(), "trade good") + ", "
                        + player.getCommoditiesRepresentation() + " commodit"
                        + (player.getCommodities() == 1 ? "y" : "ies") + ", and "
                        + player.getActionCards().size() + " action card"
                        + (player.getActionCards().size() == 1 ? "" : "s") + ".");
                Button getACButton = Buttons.green(
                        "comm_for_AC",
                        "Spend 1 Trade Good or 1 Commodity For 1 Action Card",
                        CardEmojis.getACEmoji(game));
                Button getCommButton = Buttons.GAIN_1_COMMODITY;
                List<Button> buttons = List.of(getACButton, getCommButton);
                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message.toString(), buttons);
            }
            case "freetech1", "freetech2", "freetech3" -> {
                game.setComponentAction(true);
                MessageHelper.sendMessageToChannelWithButton(
                        event.getMessageChannel(),
                        player.getRepresentation() + ", please use the button to research a technology.",
                        Buttons.GET_A_FREE_TECH);
            }
            case "aw1", "aw2", "aw3", "aw4" -> {
                int commod = Math.min(player.getCommodities(), 2);
                if (commod > 0) {
                    message = new StringBuilder("Resolve _Abandoned Warehouses_:\n-# You currently have "
                            + player.getCommoditiesRepresentation()
                            + " commodit" + (commod == 1 ? "y" : "ies") + ".");
                    commod = Math.min(commod, 2);
                    Button convert = Buttons.green(
                            "convert_2_comms",
                            "Convert " + commod + " Commodit" + (commod == 1 ? "y" : "ies") + " Into "
                                    + (commod == 1 ? "a " : "") + "Trade Good" + (commod == 1 ? "" : "s"),
                            MiscEmojis.Wash);
                    Button gain = Buttons.blue("gain_2_comms", "Gain 2 Commodities", MiscEmojis.comm);
                    List<Button> buttons = List.of(convert, gain);
                    MessageHelper.sendMessageToChannelWithButtons(
                            event.getMessageChannel(), message.toString(), buttons);
                } else {
                    message = new StringBuilder(player.getFactionEmoji()
                            + " gained 2 commodities automatically due to having no commodities to convert.");
                    MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message.toString());
                    ButtonHelperStats.gainComms(event, game, player, 2, true, true);
                }
            }
            case "mo1", "mo2", "mo3" -> {
                if (tile != null && planetID != null) {
                    Set<String> tokenList = ButtonHelper.getUnitHolderFromPlanetName(planetID, game)
                            .getTokenList();
                    boolean containsDMZ = tokenList.stream().anyMatch(token -> token.contains(Constants.DMZ_LARGE));
                    if (!containsDMZ) {
                        AddUnitService.addUnits(event, tile, game, player.getColor(), "inf " + planetID);
                        message = new StringBuilder(
                                player.getFactionEmoji() + ColorEmojis.getColorEmojiWithName(player.getColor())
                                        + UnitEmojis.infantry
                                        + " automatically added to " + Helper.getPlanetRepresentationPlusEmoji(planetID)
                                        + ", however this placement is __optional__.");
                        if (tile.isFracture()) {
                            CommanderUnlockCheckService.checkPlayer(player, "obsidian");
                        }
                    } else {
                        message = new StringBuilder(
                                "Planet has the _Demilitarized Zone_ attached, so no infantry could be placed.");
                    }
                } else {
                    message = new StringBuilder("Tile was null, no infantry placed.");
                }
                MessageHelper.sendMessageToEventChannel(event, message.toString());
            }
            case "darkvisions" -> {
                ButtonHelperFactionSpecific.resolveExpLook(player, game, event, "industrial");
                ButtonHelperFactionSpecific.resolveExpLook(player, game, event, "hazardous");
                ButtonHelperFactionSpecific.resolveExpLook(player, game, event, "cultural");
                ButtonHelperFactionSpecific.resolveExpLook(player, game, event, "frontier");

                List<Button> discardButtons = new ArrayList<>();
                discardButtons.add(Buttons.green(
                        "discardExploreTop_industrial", "Discard Top Industrial", ExploreEmojis.Industrial));
                discardButtons.add(
                        Buttons.red("discardExploreTop_hazardous", "Discard Top Hazardous", ExploreEmojis.Hazardous));
                discardButtons.add(
                        Buttons.blue("discardExploreTop_cultural", "Discard Top Cultural", ExploreEmojis.Cultural));
                discardButtons.add(
                        Buttons.gray("discardExploreTop_frontier", "Discard Top Frontier", ExploreEmojis.Frontier));
                discardButtons.add(Buttons.DONE_RED_DELETE_BUTTONS);
                message = new StringBuilder(player.getRepresentation()
                        + " you may use the buttons to discard the top of the exploration decks if you choose.");
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(), message.toString(), discardButtons);
                List<Button> explorePlanets = new ArrayList<>();
                for (String planet : player.getPlanetsAllianceMode()) {
                    Planet unitHolder = ButtonHelper.getUnitHolderFromPlanetName(planet, game);
                    if (unitHolder == null) {
                        continue;
                    }
                    Planet planetReal = unitHolder;
                    List<Button> buttons = ButtonHelper.getPlanetExplorationButtons(game, planetReal, player);
                    if (buttons != null && !buttons.isEmpty()) {
                        explorePlanets.addAll(buttons);
                    }
                }
                message = new StringBuilder("Click button to explore a planet after resolving any discards");
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(), message.toString(), explorePlanets);
                message = new StringBuilder(
                        "Use this button to shuffle exploration decks once you're done with the rest");
                MessageHelper.sendMessageToChannelWithButton(
                        player.getCorrectChannel(),
                        message.toString(),
                        Buttons.red("shuffleExplores", "Shuffle Exploration Decks"));
            }
            case "lf1", "lf2", "lf3", "lf4" -> {
                message = new StringBuilder(
                        player.getRepresentation() + " please resolve _Local Fabricators_:\n-# You currently have "
                                + StringHelper.pluralize(player.getTg(), "trade good") + " and "
                                + player.getCommoditiesRepresentation() + " commodit"
                                + (player.getCommodities() == 1 ? "y" : "ies") + ".");
                Button getMechButton = Buttons.green(
                        "resolveLocalFab_" + planetID,
                        "Spend 1 Commodity or Trade Good for a Mech on " + planetName,
                        UnitEmojis.mech);
                Button getCommButton3 = Buttons.GAIN_1_COMMODITY;
                List<Button> buttons = List.of(getMechButton, getCommButton3);
                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message.toString(), buttons);
            }
            case "fivetg1", "fivetg2", "fivetg3" -> {
                message = new StringBuilder(
                        "Gained 5" + MiscEmojis.getTGorNomadCoinEmoji(game) + " " + player.gainTG(5) + " ");
                ButtonHelperAbilities.pillageCheck(player, game);
                ButtonHelperAgents.resolveArtunoCheck(player, 5);
                CommanderUnlockCheckService.checkPlayer(player, "hacan");
                MessageHelper.sendMessageToChannel(event.getMessageChannel(), message.toString());
            }
            case "kel1", "kel2", "kel3", "ent", "minent", "majent" -> {
                int ccsToGain = 1;
                switch (cardID.toLowerCase()) {
                    case "minent" -> {
                        message = new StringBuilder(
                                "Gained 1" + MiscEmojis.getTGorNomadCoinEmoji(game) + " " + player.gainTG(1) + " ");
                        ButtonHelperAbilities.pillageCheck(player, game);
                        ButtonHelperAgents.resolveArtunoCheck(player, 1);
                    }
                    case "ent" -> {
                        message = new StringBuilder(
                                "Gained 2" + MiscEmojis.getTGorNomadCoinEmoji(game) + " " + player.gainTG(2) + " ");
                        ButtonHelperAbilities.pillageCheck(player, game);
                        ButtonHelperAgents.resolveArtunoCheck(player, 2);
                    }
                    case "majent" -> {
                        message = new StringBuilder(
                                "Gained 3" + MiscEmojis.getTGorNomadCoinEmoji(game) + " " + player.gainTG(3) + " ");
                        ButtonHelperAbilities.pillageCheck(player, game);
                        ButtonHelperAgents.resolveArtunoCheck(player, 3);
                    }
                    case "kel1", "kel2", "kel3" -> {
                        ccsToGain = 2;
                        message = new StringBuilder();
                    }
                    default -> message = new StringBuilder();
                }
                CommanderUnlockCheckService.checkPlayer(player, "hacan");
                List<Button> buttons = ButtonHelper.getGainCCButtons(player);
                if (!message.isEmpty()) {
                    MessageHelper.sendMessageToChannel(event.getMessageChannel(), message.toString());
                }
                message = new StringBuilder(player.getRepresentationUnfogged() + ", your current command tokens are "
                        + player.getCCRepresentation()
                        + ". Use buttons to gain " + ccsToGain + " command token" + (ccsToGain > 1 ? "s" : "") + ".");
                game.setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation());
                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message.toString(), buttons);
            }
            case "exp1", "exp2", "exp3" -> {
                message =
                        new StringBuilder(player.getRepresentation() + ", please resolve _Expedition_:\n-# You have ");
                message.append(
                        ExploreHelper.getUnitListEmojisOnPlanetForHazardousExplorePurposes(game, player, planetID));
                List<Button> buttons = new ArrayList<>();
                if (ExploreHelper.checkForMech(planetID, game, player)) {
                    buttons.add(Buttons.green(
                                    "resolveExpeditionMech_" + planetID,
                                    "Ready " + Helper.getPlanetRepresentation(planetID, game) + " With A Mech There")
                            .withEmoji(UnitEmojis.mech.asEmoji()));
                }
                if (ExploreHelper.checkForInf(planetID, game, player)) {
                    buttons.add(Buttons.green(
                                    "resolveExpeditionInf_" + planetID,
                                    "Ready " + Helper.getPlanetRepresentation(planetID, game)
                                            + " By Removing 1 Infantry There")
                            .withEmoji(UnitEmojis.infantry.asEmoji()));
                }
                buttons.add(decline);
                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message.toString(), buttons);
            }
            case "folderspace", "folderspace2" -> {
                player.setFleetCC(player.getFleetCC() + 1);
                message = new StringBuilder(player.getRepresentation()
                        + ", please resolve _Folded Space_. You have been automatically granted 1 fleet command token. Your current command tokens are now "
                        + player.getCCRepresentation() + ".");
                MessageHelper.sendMessageToChannel(event.getMessageChannel(), message.toString());
                List<Button> buttons = new ArrayList<>();
                for (Tile tile2 : game.getTileMap().values()) {
                    if (FoWHelper.otherPlayersHaveShipsInSystem(player, tile2, game)
                            || tile == tile2
                            || (tile.isAsteroidField()
                                    && !tile.isZelianAsteroidField()
                                    && !player.hasTech("amd")
                                    && !player.hasTech("wavelength")
                                    && !player.getRelics().contains("circletofthevoid"))
                            || (tile.isSupernova()
                                    && !player.hasTech("mr")
                                    && !player.getRelics().contains("circletofthevoid"))) {
                        continue;
                    }
                    buttons.add(Buttons.green(
                            "argentHeroStep3_" + tile2.getPosition() + "_" + tile.getPosition(),
                            tile2.getRepresentationForButtons(game, player)));
                }
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(), "Select a tile to move to with folded space.", buttons);
            }
            case "scorcheddepot" -> {
                message = new StringBuilder(
                        player.getRepresentation() + ", please resolve _Scorched Depot_:\n-# You have ");
                message.append(
                        ExploreHelper.getUnitListEmojisOnPlanetForHazardousExplorePurposes(game, player, planetID));
                List<Button> buttons = new ArrayList<>();
                if (ExploreHelper.checkForMech(planetID, game, player)) {
                    buttons.add(Buttons.green("resolveScorchedDepot_Mech_" + planetID, "Resolve With A Mech There")
                            .withEmoji(UnitEmojis.mech.asEmoji()));
                }
                if (ExploreHelper.checkForInf(planetID, game, player)) {
                    buttons.add(Buttons.green(
                                    "resolveScorchedDepot_Inf_" + planetID, "Resolve By Removing 1 Infantry There")
                            .withEmoji(UnitEmojis.infantry.asEmoji()));
                }
                buttons.add(decline);
                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message.toString(), buttons);
            }
            case "frln1", "frln2", "frln3" -> {
                message = new StringBuilder(player.getRepresentation() + ", please resolve _Freelancers_:\n-# "
                        + ButtonHelper.getListOfStuffAvailableToSpend(player, game, false));
                Button gainTG = Buttons.green("freelancersBuild_" + planetID, "Produce 1 Unit");
                List<Button> buttons = List.of(gainTG, decline);
                MessageHelper.sendSpendSummaryToChannelWithButtons(
                        event.getMessageChannel(), message.toString(), buttons);
            }
            case "cm1", "cm2", "cm3" -> {
                message = new StringBuilder(player.getRepresentation() + ", please resolve _Core Mine_:\n-# You have ");
                message.append(
                        ExploreHelper.getUnitListEmojisOnPlanetForHazardousExplorePurposes(game, player, planetID));
                List<Button> buttons = new ArrayList<>();
                if (ExploreHelper.checkForMech(planetID, game, player)) {
                    buttons.add(Buttons.green(
                                    "resolveCoreMineMech_" + planetID, "Gain a Trade Good With A Mech On " + planetName)
                            .withEmoji(UnitEmojis.mech.asEmoji()));
                }
                if (ExploreHelper.checkForInf(planetID, game, player)) {
                    buttons.add(Buttons.green(
                                    "resolveCoreMineInf_" + planetID,
                                    "Gain a Trade Good By Removing 1 Infantry On " + planetName)
                            .withEmoji(UnitEmojis.infantry.asEmoji()));
                }
                buttons.add(decline);
                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message.toString(), buttons);
            }
            case "vfs1", "vfs2", "vfs3" -> {
                message = new StringBuilder(player.getRepresentation()
                        + ", please resolve _Volatile Fuel Source_:\n-# Your current command tokens are "
                        + player.getCCRepresentation() + ".");
                message.append(" and you have ")
                        .append(ExploreHelper.getUnitListEmojisOnPlanetForHazardousExplorePurposes(
                                game, player, planetID));
                List<Button> buttons = new ArrayList<>();
                if (ExploreHelper.checkForMech(planetID, game, player)) {
                    buttons.add(Buttons.green(
                                    "resolveVolatileMech_" + planetID,
                                    "Gain a Command Token With A Mech On " + planetName)
                            .withEmoji(UnitEmojis.mech.asEmoji()));
                }
                if (ExploreHelper.checkForInf(planetID, game, player)) {
                    buttons.add(Buttons.green(
                                    "resolveVolatileInf_" + planetID,
                                    "Gain a Command Token By Removing 1 Infantry On " + planetName)
                            .withEmoji(UnitEmojis.infantry.asEmoji()));
                }
                buttons.add(decline);
                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message.toString(), buttons);
            }
            case "warforgeruins" -> {
                message = new StringBuilder(
                        player.getRepresentation() + ", please resolve _War Forge Ruins_:\n-# You have ");
                message.append(
                        ExploreHelper.getUnitListEmojisOnPlanetForHazardousExplorePurposes(game, player, planetID));
                List<Button> buttons = new ArrayList<>();
                if (ExploreHelper.checkForMech(planetID, game, player)) {
                    buttons.add(Buttons.green(
                                    "resolveRuinsMech_" + planetID + "_mech",
                                    "Place A Mech With A Mech On " + planetName)
                            .withEmoji(UnitEmojis.mech.asEmoji()));
                    buttons.add(Buttons.blue(
                                    "resolveRuinsMech_" + planetID + "_2inf",
                                    "Place 2 Infantry With A Mech On " + planetName)
                            .withEmoji(UnitEmojis.mech.asEmoji()));
                }
                if (ExploreHelper.checkForInf(planetID, game, player)) {
                    buttons.add(Buttons.green(
                                    "resolveRuinsInf_" + planetID + "_mech",
                                    "Place A Mech By Removing 1 Infantry On " + planetName)
                            .withEmoji(UnitEmojis.infantry.asEmoji()));
                    buttons.add(Buttons.blue(
                                    "resolveRuinsInf_" + planetID + "_2inf",
                                    "Place 2 Infantry By Removing 1 Infantry On " + planetName)
                            .withEmoji(UnitEmojis.infantry.asEmoji()));
                }
                buttons.add(decline);
                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message.toString(), buttons);
            }
            case "seedyspaceport" -> {
                message = new StringBuilder(player.getRepresentation()
                        + ", please resolve _Seedy Spaceport_:\n-# You have "
                        + ExploreHelper.getUnitListEmojisOnPlanetForHazardousExplorePurposes(game, player, planetID));
                List<Button> buttons = new ArrayList<>();
                boolean checkForMech = ExploreHelper.checkForMech(planetID, game, player);
                boolean checkForInf = ExploreHelper.checkForInf(planetID, game, player);
                for (Leader leader : player.getLeaders()) {
                    if (leader.getId().contains("agent")) {
                        LeaderModel leaderM = Mapper.getLeader(leader.getId());
                        if (checkForMech) {
                            buttons.add(Buttons.green(
                                            "resolveSeedySpaceMech_" + leader.getId() + "_" + planetID,
                                            "Ready " + leaderM.getName() + " With A Mech On " + planetName)
                                    .withEmoji(UnitEmojis.mech.asEmoji()));
                        }
                        if (checkForInf) {
                            buttons.add(Buttons.green(
                                            "resolveSeedySpaceInf_" + leader.getId() + "_" + planetID,
                                            "Ready " + leaderM.getName() + " By Removing 1 Infantry On " + planetName)
                                    .withEmoji(UnitEmojis.infantry.asEmoji()));
                        }
                    }
                }
                if (checkForMech) {
                    buttons.add(Buttons.blue(
                                    "resolveSeedySpaceMech_AC_" + planetID,
                                    "Draw 1 Action Card With A Mech On " + planetName)
                            .withEmoji(UnitEmojis.mech.asEmoji()));
                }
                if (checkForInf) {
                    buttons.add(Buttons.blue(
                                    "resolveSeedySpaceInf_AC_" + planetID,
                                    "Draw 1 Action Card By Removing 1 Infantry On " + planetName)
                            .withEmoji(UnitEmojis.infantry.asEmoji()));
                }
                buttons.add(decline);

                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message.toString(), buttons);
            }
            case "hiddenlaboratory" -> {
                MessageHelper.sendMessageToEventChannel(
                        event, "# Exploring frontier in this system due to finding the _Hidden Laboratory_.");
                AddTokenCommand.addToken(event, tile, Constants.FRONTIER, game);
                ButtonHelper.resolveFullFrontierExplore(game, player, tile, event);
            }
            case "ancientshipyard" -> {
                List<String> colors = tile == null
                        ? Collections.emptyList()
                        : tile.getUnitHolders().get("space").getUnitColorsOnHolder();
                if (colors.isEmpty() || colors.contains(player.getColorID())) {
                    AddUnitService.addUnits(event, tile, game, player.getColor(), "cruiser");
                    MessageHelper.sendMessageToEventChannel(event, "Cruiser added to the system automatically.");
                } else {
                    MessageHelper.sendMessageToEventChannel(
                            event, "Someone else's ships were in the system, no cruiser added.");
                }
            }
            case "forgottentradestation" -> {
                int tgGain = tile == null ? 0 : tile.getPlanetUnitHolders().size();
                int oldTg = player.getTg();
                player.setTg(oldTg + tgGain);
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getFactionEmojiOrColor() + " gained " + StringHelper.pluralize(tgGain, "trade good")
                                + " due to the _Forgotten Trade Station_ (" + oldTg + "->" + player.getTg() + ").");
                ButtonHelperAbilities.pillageCheck(player, game);
                ButtonHelperAgents.resolveArtunoCheck(player, tgGain);
            }
            case "starchartcultural",
                    "starchartindustrial",
                    "starcharthazardous",
                    "starchartfrontier",
                    "economicboon",
                    "naturesboon",
                    "diplomaticboon",
                    "cosmicboon",
                    "mutagenindustrial",
                    "mutagenhazardous",
                    "mutagencultural",
                    "mutagenfrontier" -> {
                game.purgeExplore(ogID);
                player.addRelic(cardID);
                if (List.of("economicboon", "naturesboon", "diplomaticboon", "cosmicboon")
                        .contains(cardID)) {
                    LostLegaciesRelicHandler.initializeBoon(game, player, cardID, tile, planetID);
                }
                message =
                        new StringBuilder("Card has been added to play area.\nAdded as a relic (not actually a relic)");
                MessageHelper.sendMessageToEventChannel(event, message.toString());
            }
            case "suspiciouswreckage" -> {
                Button button = Buttons.green(
                        player.factionButtonChecker() + "resolveDiplomaticPressureStep1",
                        "Resolve Suspicious Wreckage");
                MessageHelper.sendMessageToChannelWithButton(event.getMessageChannel(), "", button);
                MessageHelper.sendMessageToChannelWithButton(event.getMessageChannel(), "", button);
            }
            case "freedomfighters" -> {
                AddUnitService.addUnits(event, tile, game, player.getColor(), "2 dd, 2 inf " + planetName);
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        "Automatically placed 2 destroyers in the space area, and 2 infantry on the explored planet.");
            }
            case "distinguishedadmiral" -> {
                List<Button> buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, "inf");
                buttons.add(Buttons.DONE_EXHAUSTING_PLANETS_DELETE_BUTTONS);
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        "You can use these buttons to redistribute or gain a command token, along with spending 2 influence potentially..",
                        buttons);
                Button deleteButton =
                        Buttons.red("FFCC_" + player.getFaction() + "_deleteButtons", "Delete These Buttons");
                String message2 = player.getRepresentation(false, true) + " cc buttons";
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(), message2, List.of(Buttons.REDISTRIBUTE_CCs, deleteButton));
            }
            case "spatialdisplacement" ->
                LostLegciesExploreHandler.resolveSpatialDisplacement(event, game, player, tile);
            case "immediateassembly" -> {
                message = new StringBuilder(
                        player.getRepresentation() + ", please resolve _Immediate Assembly_:\n-# You have ");
                message.append(
                        ExploreHelper.getUnitListEmojisOnPlanetForHazardousExplorePurposes(game, player, planetID));

                List<Button> buttons = new ArrayList<>();
                if (ExploreHelper.checkForMech(planetID, game, player)) {
                    buttons.add(Buttons.green(
                                    player.factionButtonChecker() + "resolveImmediateAssemblyMech_" + planetID
                                            + "_production",
                                    "Gain PRODUCTION 3 With A Mech On " + planetName)
                            .withEmoji(UnitEmojis.mech.asEmoji()));
                    buttons.add(Buttons.blue(
                                    player.factionButtonChecker() + "resolveImmediateAssemblyMech_" + planetID
                                            + "_mech",
                                    "Place A Mech With A Mech On " + planetName)
                            .withEmoji(UnitEmojis.mech.asEmoji()));
                }
                if (ExploreHelper.checkForInf(planetID, game, player)) {
                    buttons.add(Buttons.green(
                                    player.factionButtonChecker() + "resolveImmediateAssemblyInf_" + planetID
                                            + "_production",
                                    "Gain PRODUCTION 3 By Removing 1 Infantry On " + planetName)
                            .withEmoji(UnitEmojis.infantry.asEmoji()));
                    buttons.add(Buttons.blue(
                                    player.factionButtonChecker() + "resolveImmediateAssemblyInf_" + planetID + "_mech",
                                    "Place A Mech By Removing 1 Infantry On " + planetName)
                            .withEmoji(UnitEmojis.infantry.asEmoji()));
                }
                buttons.add(decline);
                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message.toString(), buttons);
            }
            case "objectivedeliberations" ->
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        player.getRepresentation()
                                + ", please resolve _Objective Deliberations_.\n-# You have " + player.getTg() + " "
                                + (player.getTg() > 1 ? "trade goods." : "trade good."),
                        LostLegciesExploreHandler.offerObjectiveDeliberationButtons(event, game, player));
            case "explorationenclave" ->
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        player.getRepresentation()
                                + ", please resolve _Exploration Enclave_.\n-# You have " + player.getTg() + " "
                                + (player.getTg() > 1 ? "trade goods." : "trade good."),
                        LostLegciesExploreHandler.getExplorationEnclaveButtons(event, game, player));
            case "synergisticresearch" -> {
                var breakthrough = player.getBreakthroughModel();
                if (!player.hasUnlockedBreakthrough(player.getBreakthroughID())) {
                    BreakthroughCommandHelper.unlockAllBreakthroughs(game, player);
                } else if (breakthrough != null && breakthrough.hasSynergy()) {
                    Set<String> seenTechs = new HashSet<>();

                    List<TechnologyModel> techs = new ArrayList<>(breakthrough.getSynergy().stream()
                            .filter(TechnologyType.mainFour::contains)
                            .flatMap(type ->
                                    ListTechService.getAllTechOfAType(game, type.toString(), player, false, false)
                                            .stream())
                            .filter(tech -> tech.getRequirements().orElse("").isEmpty())
                            .filter(tech -> seenTechs.add(tech.getAlias()))
                            .toList());

                    List<Button> buttons = ListTechService.getTechButtons(techs, player, "free");

                    MessageHelper.sendMessageToChannelWithButtons(
                            event.getMessageChannel(),
                            player.getRepresentation() + ", please choose a technology.",
                            buttons);
                } else {
                    MessageHelper.sendMessageToChannelWithButtons(
                            event.getMessageChannel(),
                            player.getRepresentation()
                                    + ", you may gain 2 command tokens, since your breakthrough has no tech synergies.",
                            ButtonHelper.getGainCCButtons(player));
                }
            }
            case "disruptiveforces" -> {
                if (!FractureService.isFractureInPlay(game)) {
                    FractureService.spawnFracture(event, game);
                    FractureService.spawnIngressTokens(event, game, player, null);
                }
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        player.getRepresentation() + ", please resolve _Disruptive Forces_.",
                        LostLegciesExploreHandler.getDisruptiveForcesButtons(event, game, player, tile));
            }
            case "celestialpath" -> {
                if (tile.hasPlayerCC(player)) {
                    String ccID = Mapper.getCCID(player.getColor());
                    tile.removeCC(ccID);
                    MessageHelper.sendMessageToChannelWithButtons(
                            event.getMessageChannel(),
                            player.getRepresentation()
                                    + " had their command token removed from the system due to _Celestial Path_. You main now gain a command token.",
                            ButtonHelper.getGainCCButtons(player));
                } else {
                    MessageHelper.sendMessageToChannel(event.getMessageChannel(), "No token to remove in system.");
                }
                Tile homeSystem = player.getHomeSystemTile();
                homeSystem.addToken(Mapper.getTokenID(Constants.FRONTIER), Constants.SPACE);
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        player.getRepresentation()
                                + " placed a frontier token in their home system due to _Celestial Path_.");
            }
            case "nomadictraders" -> {
                List<Button> buttons =
                        Helper.getHSPlanetPlaceUnitButtons(player, game, "inf", "placeOneNDone_skipBuild");
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "brExploreCoexistenceBegin",
                        "Place 1 Infantry Into Coexistence"));
                buttons.add(Buttons.DECLINE_DELETE_BUTTONS);

                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        player.getRepresentation() + ", please decide how you want to resolve _Nomadic Traders_.",
                        buttons);
            }
            case "grandbazaar" -> {
                int planetsInSystem = tile.getPlanetUnitHolders().size();

                int planetsInAdjacentSystems =
                        FoWHelper.getAdjacentTilesAndNotThisTile(game, tile.getPosition(), player, false).stream()
                                .map(game::getTileByPosition)
                                .filter(Objects::nonNull)
                                .mapToInt(adjacentTile ->
                                        adjacentTile.getPlanetUnitHolders().size())
                                .sum();

                // TODO: the card says "in, or adjacent to"; should this be the sum rather than the max?
                int highestPlanetCount = Math.max(planetsInSystem, planetsInAdjacentSystems);

                player.gainCommodities(highestPlanetCount);
                int comms = player.getCommodities();
                player.setCommodities(0);
                player.setTg(player.getTg() + comms);

                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        player.getRepresentation() + " gained " + highestPlanetCount
                                + " commodities, then converted all commodities to trade goods due to _Grand Bazaar_.");
            }
            case "greatwork" -> {
                Planet planet = game.getUnitHolderFromPlanet(planetID);
                if (planet == null) {
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(),
                            player.getRepresentation() + ", the selected planet is no longer in this game.");
                    break;
                }

                List<Button> buttons = new ArrayList<>();
                for (String otherPlanet : player.getPlanets()) {
                    Planet otherPlanetModel = game.getUnitHolderFromPlanet(otherPlanet);
                    if (otherPlanet.equals(planetID) || otherPlanetModel == null) {
                        continue;
                    }
                    if (planet.getInfluence() <= otherPlanetModel.getInfluence()) {
                        continue;
                    }
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + "refresh_" + otherPlanet,
                            Helper.getPlanetRepresentation(otherPlanet, game)));
                }

                if (buttons.isEmpty()) {
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(),
                            player.getRepresentation() + ", you have no planets with a lower influence value than "
                                    + Helper.getPlanetRepresentation(planetID, game) + ".");
                } else {
                    buttons.add(Buttons.red("deleteButtons_spitItOut", "Done Readying"));
                    MessageHelper.sendMessageToChannelWithButtons(
                            event.getMessageChannel(),
                            player.getRepresentation()
                                    + ", please select which planet you would like to ready using _Great Work_.",
                            buttons);
                }
            }
            case "forgottenlegion" -> BlueReverieExploreHandler.offerForgottenLegionButtons(event, player, planetID);
            case "extractionrun" -> {
                List<Button> buttons = new ArrayList<>();
                if (ExploreHelper.checkForMech(planetID, game, player)) {
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + "extractionSecret_mech|" + planetID,
                            "Draw 1 Secret With A Mech On " + Helper.getPlanetRepresentation(planetID, game),
                            UnitEmojis.mech));
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + "extractionCommander_mech|" + planetID,
                            "Unlock Commander With a Mech on " + Helper.getPlanetRepresentation(planetID, game),
                            UnitEmojis.mech));
                }
                if (ExploreHelper.checkForInf(planetID, game, player)) {
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + "extractionSecret_inf|" + planetID,
                            "Draw 1 Secret By Removing An Infantry On "
                                    + Helper.getPlanetRepresentation(planetID, game),
                            UnitEmojis.infantry));
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + "extractionCommander_inf|" + planetID,
                            "Unlock Commander by Removing an Infantry on "
                                    + Helper.getPlanetRepresentation(planetID, game),
                            UnitEmojis.infantry));
                }
                buttons.add(Buttons.DECLINE_DELETE_BUTTONS);

                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        player.getRepresentation() + ", please decide how you would like to resolve _Extraction Run_.",
                        buttons);
            }
            case "localinstability" -> {
                game.purgeExplore("localinstability");
                DeepAbilityHandler.offerEnergySiphon(player);
                List<Button> buttons = new ArrayList<>();
                if (!tile.hasIngress()) {
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + "localInstabilityIngress_" + tile.getPosition(),
                            "Add Ingress Token"));
                }
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "localInstabilityFrontier_" + tile.getPosition(),
                        "Explore Frontier"));

                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        player.getRepresentation() + ", please choose how you want to resolve _Local Instability_.",
                        buttons);
            }
            case "overgrowninfrastructure" -> {
                List<Button> buttons = new ArrayList<>();
                if (player.getCommodities() < 2 && player.getTg() < 2) {
                    player.gainCommodities(2);

                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(),
                            player.getRepresentation()
                                    + " gained 2 commodities due to having less than 2 commodities or trade goods to spend.");
                } else {
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + "gainComms_2", "Gain 2 Commodities", MiscEmojis.comm));
                    if (player.getCommodities() >= 2) {
                        buttons.add(Buttons.green(
                                player.factionButtonChecker() + "spendForStruct_comm|" + planetID,
                                "Spend 2 Commodities"));
                    }
                    if (player.getTg() >= 2) {
                        buttons.add(Buttons.green(
                                player.factionButtonChecker() + "spendForStruct_tg|" + planetID,
                                "Spend 2 Trade Goods"));
                    }
                    buttons.add(Buttons.DONE_RED_DELETE_BUTTONS);
                }

                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        player.getRepresentation()
                                + ", you may either gain 2 commodities, or spend 2 trade goods or 2 commodities "
                                + "to place a structure from your reinforcements on "
                                + Helper.getPlanetRepresentation(planetID, game) + ".",
                        buttons);
            }
            case "materialcache" -> {
                game.purgeExplore("materialcache");
                DeepAbilityHandler.offerEnergySiphon(player);
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "gainComms_3", "Gain 3 Commodities", MiscEmojis.comm));
                buttons.add(Buttons.green(player.factionButtonChecker() + "useCacheProduction", "Use PRODUCTION"));
                buttons.add(Buttons.DONE_RED_DELETE_BUTTONS);

                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        player.getRepresentation() + ", please choose how you will resolve _Material Cache_.",
                        buttons);
            }
            case "fallenempire" -> {
                game.purgeExplore("fallenempire");
                DeepAbilityHandler.offerEnergySiphon(player);
                List<Button> buttons = new ArrayList<>();
                String planetRepresentation = Helper.getPlanetRepresentation(planetID, game);

                for (String trait : List.of("cultural", "industrial", "hazardous")) {
                    buttons.add(Buttons.gray(
                            player.factionButtonChecker() + "movedNExplored_filler_" + planetID + "_" + trait,
                            "Explore " + planetRepresentation + " as " + StringUtils.capitalize(trait),
                            ExploreEmojis.getTraitEmoji(trait)));
                }

                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        player.getRepresentation() + ", choose how to explore " + planetRepresentation + ".",
                        buttons);
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        player.getRepresentation() + ", choose how to explore " + planetRepresentation + ".",
                        buttons);
            }
            case "retiredadventurers" -> {
                game.purgeExplore("retiredadventurers");
                DeepAbilityHandler.offerEnergySiphon(player);
                List<Button> buttons = BlueReverieExploreHandler.getRetiredAdventurersButtons(game, player);
                if (buttons.isEmpty()) {
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(),
                            player.getRepresentation() + " could not resolve _Retired Adventurers_.");
                } else {
                    MessageHelper.sendMessageToChannelWithButtons(
                            event.getMessageChannel(),
                            player.getRepresentation() + ", choose how to resolve _Retired Adventurers_.",
                            buttons);
                }
            }
            case "recoveredmemorycore" -> {
                game.purgeExplore("recoveredmemorycore");
                DeepAbilityHandler.offerEnergySiphon(player);
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        player.getRepresentation() + ", choose how to resolve _Recovered Memory Core_.",
                        BlueReverieExploreHandler.getRecoveredMemoryCoreButtons(game, player));
            }
            case "culturalartifact", "hazardousartifact", "industrialartifact", "unknownartifact" -> {
                BlueReverieArtifactService.claimArtifact(game, player, ogID);
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        player.getRepresentationNoPing() + " placed _" + exploreName + "_ face up in their play area.");
            }
            case "decodedbriefings" -> {
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        player.getRepresentation()
                                + ", you may resolve the secondary ability of any readied or unchosen strategy card."
                                + " The bot has given you all of them for convenience. You do not spend a command token.",
                        ButtonHelperHeroes.getSecondaryButtons(game));
            }
        }
        RiftSetModeService.resolveExplore(ogID, player, game);
        FOWPlusService.resolveExplore(event, ogID, tile, planetID, player, game);
        ThirtyKExplores.resolveExplore(event, ogID, cardID, tile, planetID, player, game);
        CommanderUnlockCheckService.checkPlayer(player, "hacan");

        if (player.hasAbility("fortune_seekers")
                && game.getStoredValue("fortuneSeekers").isEmpty()) {
            List<Button> gainComm = new ArrayList<>();
            gainComm.add(Buttons.green("gain_1_comms", "Gain 1 Comm", MiscEmojis.comm));
            gainComm.add(Buttons.DECLINE_DELETE_BUTTONS);
            String sb = player.getFactionEmoji() + " may use their **Fortune Seekers** ability\n"
                    + player.getRepresentationUnfogged()
                    + ", after resolving the exploration, you may use this button to get your commodity from your **Fortune Seekers** ability.";
            MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), sb, gainComm);
            game.setStoredValue("fortuneSeekers", "Used");
        }

        CommanderUnlockCheckService.checkPlayer(player, "kollecc", "bentor", "ghost", "kairn");
        if (player.getPlanets().contains(planetID)) {
            ButtonHelperAbilities.offerOrladinPlunderButtons(player, game, planetID);
        }

        if (player.getPlanets().contains(planetID) && player.hasAbility("planetary_reconfiguration")) {
            TaAbilityHandler.offerPlanetaryReconfigurationButtons(player, game, tile, planetID);
        }
        if (planetID != null) {
            TaLeadersHandler.offerTaAgentAfterExplore(event, game, player, planetID);
        }
        if (player.hasAbility("awaken")
                && !game.getAllPlanetsWithSleeperTokens().contains(planetID)
                && player.getPlanetsAllianceMode().contains(planetID)
                && !game.isTwilightsFallMode()) {
            Button placeSleeper = Buttons.green(
                    "putSleeperOnPlanet_" + planetID,
                    "Put Sleeper on " + Helper.getPlanetRepresentation(planetID, game),
                    MiscEmojis.Sleeper);
            Button declineSleeper = Buttons.red("deleteButtons", "Decline To Put a Sleeper Down");
            List<Button> buttons = List.of(placeSleeper, declineSleeper);
            MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message.toString(), buttons);
        }
        StonebornTechHandler.offerUnleashedXenolithAfterExplore(
                event, game, player, tile, planetID, exploreModel.getType());
        if (planetID != null
                && player.hasUnlockedBreakthrough("pharadnbt")
                && player.getNomboxTile().getSpaceUnitHolder().getUnitCount(UnitType.Infantry, player) > 0) {
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "hiddenVaultsProduce_" + planetID,
                    "Produce 1 Infantry on " + Helper.getPlanetRepresentation(planetID, game),
                    UnitEmojis.infantry));
            buttons.add(Buttons.DECLINE_DELETE_BUTTONS);

            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentation() + ", you may produce 1 infantry on "
                            + Helper.getPlanetRepresentation(planetID, game) + " with _Hidden Vaults_.",
                    buttons);
        }
    }

    public static void expFront(GenericInteractionCreateEvent event, Tile tile, Game game, Player player) {
        expFront(event, tile, game, player, false);
    }

    public static void expFront(
            GenericInteractionCreateEvent event, Tile tile, Game game, Player player, boolean force) {
        expFront(event, tile, game, player, force, null);
    }

    public static void expFront(
            GenericInteractionCreateEvent event, Tile tile, Game game, Player player, boolean force, String cardID) {
        UnitHolder space = tile.getUnitHolders().get(Constants.SPACE);
        String frontierFilename = Mapper.getTokenID(Constants.FRONTIER);
        boolean hasFrontierToken = space.getTokenList().contains(frontierFilename);
        boolean hasGhotiAnchorpointFrontier =
                MonumentsService.treatsSystemAsGhotiAnchorpointFrontier(game, player, tile);
        boolean hasArbiterInSystem = DeepUnitHandler.hasArbiterInSystem(player, tile);
        if ((hasFrontierToken || hasGhotiAnchorpointFrontier || hasArbiterInSystem || force)
                && XyrixPromissoryHandler.offerAdditionalFrontierExplore(event, game, player, tile)) {
            return;
        }
        if (hasFrontierToken || hasGhotiAnchorpointFrontier || hasArbiterInSystem || force) {
            if (hasFrontierToken && !force) {
                space.removeToken(frontierFilename);
            }
            cardID = cardID == null ? game.drawExplore(Constants.FRONTIER) : cardID;
            boolean isSlashForce = force && event instanceof SlashCommandInteractionEvent;
            String messageText = player.getRepresentationNoPing() + (isSlashForce ? " force" : "") + " explored the "
                    + ExploreEmojis.Frontier + "frontier token in tile " + tile.getPosition() + ":";
            resolveExplore(event, cardID, tile, null, messageText, player, game);

            if (player.hasTech("dslaner")) {
                player.setAtsCount(player.getAtsCount() + 1);
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentationNoPing() + " put 1 commodity on _ATS Armaments_.");
            }
            if (player.hasAbility("dark_matter_link")) {
                DeepAbilityHandler.offerDarkMatterLink(player, tile);
            }
            DeepUnitHandler.offerNullDeploy(game, player);
        } else {
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), "No frontier token in given system.");
        }
    }

    public static void expFrontAlreadyDone(
            GenericInteractionCreateEvent event, Tile tile, Game game, Player player, String cardID) {
        UnitHolder space = tile.getUnitHolders().get(Constants.SPACE);
        String frontierFilename = Mapper.getTokenID(Constants.FRONTIER);
        boolean hasFrontierToken = space.getTokenList().contains(frontierFilename);
        boolean hasGhotiAnchorpointFrontier =
                MonumentsService.treatsSystemAsGhotiAnchorpointFrontier(game, player, tile);
        if (hasFrontierToken || hasGhotiAnchorpointFrontier) {
            if (hasFrontierToken) {
                space.removeToken(frontierFilename);
            }
            String messageText = player.getRepresentationNoPing() + " explored the " + ExploreEmojis.Frontier
                    + "frontier token in tile " + tile.getPosition() + ":";
            resolveExplore(event, cardID, tile, null, messageText, player, game);

            if (player.hasTech("dslaner")) {
                player.setAtsCount(player.getAtsCount() + 1);
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        player.getRepresentationNoPing() + " put 1 commodity on _ATS Armaments_.");
            }
        } else {
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), "No frontier token in given system.");
        }
    }

    public static void secondHalfOfExpInfo(
            List<String> types, GenericInteractionCreateEvent event, Game game, boolean overRide) {
        secondHalfOfExpInfo(types, event.getMessageChannel(), event.getUser().getId(), game, overRide, false);
    }

    public static void secondHalfOfExpInfo(
            List<String> types,
            MessageChannel channel,
            @Nullable String viewerId,
            Game game,
            boolean overRide,
            boolean fullText) {
        if (!FOWPlusService.deckInfoAvailable(game, viewerId, channel)
                || !RiftSetModeService.deckInfoAvailable(game, viewerId, channel)) {
            return;
        }
        boolean hiddenByFog = game.isFowMode()
                && "action".equalsIgnoreCase(game.getPhaseOfGame())
                && !overRide
                && !FoWHelper.isGameMaster(viewerId, game);
        if (hiddenByFog) {
            MessageHelper.sendMessageToChannel(
                    channel,
                    "It is foggy outside, please wait until status/agenda to do this command, or override the fog.");
            return;
        }
        for (String currentType : types) {
            StringBuilder info = new StringBuilder();
            List<String> deck = game.getExploreDeck(currentType);
            Collections.sort(deck);
            Integer deckCount = deck.size();
            Double deckDrawChance = deckCount == 0 ? 0.0 : 1.0 / deckCount;
            NumberFormat formatPercent = NumberFormat.getPercentInstance();
            formatPercent.setMaximumFractionDigits(1);
            List<String> discard = game.getExploreDiscard(currentType);
            Collections.sort(discard);
            Integer discardCount = discard.size();

            info.append("__").append(currentType.substring(0, 1).toUpperCase()).append(currentType.substring(1));
            info.append(" exploration deck__ (")
                    .append(deckCount)
                    .append(" - ")
                    .append(formatPercent.format(deckDrawChance))
                    .append(")\n");
            info.append(listNames(
                            deck,
                            true,
                            fullText,
                            ExploreEmojis.getTraitEmoji(currentType).toString()))
                    .append('\n');

            info.append("__").append(currentType.substring(0, 1).toUpperCase()).append(currentType.substring(1));
            info.append(" exploration discards__ (").append(discardCount).append(")\n");
            info.append(listNames(
                    discard,
                    false,
                    fullText,
                    ExploreEmojis.getTraitEmoji(currentType).toString()));

            if (types.indexOf(currentType) != types.size() - 1) {
                info.append("​"); // add a zero width space at the end to cement newlines between sets of explores
            }

            MessageHelper.sendMessageToChannel(channel, info.toString());
        }
    }

    private static String listNames(List<String> deck, boolean showPercents, boolean showFullText, String emoji) {
        int deckCount = deck.size();
        double deckDrawChance = deckCount == 0 ? 0.0 : 1.0 / deckCount;
        NumberFormat formatPercent = NumberFormat.getPercentInstance();
        formatPercent.setMaximumFractionDigits(1);

        if (deck.isEmpty()) {
            return "> There are no cards here.\n";
        }
        StringBuilder sb = new StringBuilder();

        Map<String, List<ExploreModel>> explores = deck.stream()
                .map(Mapper::getExplore)
                .filter(Objects::nonNull)
                .collect(Collectors.groupingBy(ExploreModel::getName));
        List<Map.Entry<String, List<ExploreModel>>> orderedExplores = explores.entrySet().stream()
                .sorted(Comparator.comparingInt(e -> 15 - e.getValue().size()))
                .toList();
        int index = 1;
        for (Map.Entry<String, List<ExploreModel>> entry : orderedExplores) {
            String exploreName = entry.getKey();
            List<String> ids =
                    entry.getValue().stream().map(ExploreModel::getId).toList();

            if (showFullText) {
                sb.append(index)
                        .append("\\. ")
                        .append(emoji)
                        .append(" _")
                        .append(exploreName)
                        .append("_ (`")
                        .append(String.join("`, `", ids))
                        .append("`)");
                index++;
                if (showPercents && ids.size() > 1) {
                    sb.append(" - ").append(formatPercent.format(deckDrawChance * ids.size()));
                }
                sb.append("\n> ").append(entry.getValue().getFirst().getText().replace("\n", "\n> "));
            } else {
                sb.append("1. ")
                        .append(emoji)
                        .append(" _")
                        .append(exploreName)
                        .append("_ (`")
                        .append(String.join("`, `", ids))
                        .append("`)");
                if (!"nothin"
                        .equalsIgnoreCase(
                                entry.getValue().getFirst().getAttachmentId().orElse("nothin"))) {
                    if (!"gw".equalsIgnoreCase(entry.getValue().getFirst().getAlias())
                            && !"frontier"
                                    .equalsIgnoreCase(
                                            entry.getValue().getFirst().getType())) {
                        sb.append(' ').append(ExploreEmojis.Chevrons);
                    }
                }
                if (showPercents && ids.size() > 1) {
                    sb.append(" - ").append(formatPercent.format(deckDrawChance * ids.size()));
                }
            }
            sb.append('\n');
        }

        List<String> unmapped =
                deck.stream().filter(e -> Mapper.getExplore(e) == null).toList();
        for (String cardID : unmapped) {
            ExploreModel card = Mapper.getExplore(cardID);
            String name = card != null ? card.getName() : null;
            sb.append("> (").append(cardID).append(") ").append(name).append('\n');
        }
        return sb.toString();
    }
}
