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
import ti4.discord.interactions.buttons.handlers.explore.beans.BeansExploreHandler;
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
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.verydith.VerydithUnitHandler;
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
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.helpers.thirtyk.ThirtyKExplores;
import ti4.helpers.thundersedge.BreakthroughCommandHelper;
import ti4.helpers.thundersedge.DSHelperBreakthroughs;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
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
import ti4.service.tactical.TacticalMessages;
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
                    event.getMessageChannel(), text(Msg.of("explore.errors.notYourPlanet"), player, game));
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

            String exploreNameC = exploreModelC.getName();
            String indefiniteArticleC = englishArticle(articleKind(cardIDC, exploreNameC));
            String exploreNameH = exploreModelH.getName();
            String indefiniteArticleH = englishArticle(articleKind(cardIDH, exploreNameH));
            String exploreNameI = exploreModelI.getName();
            String indefiniteArticleI = englishArticle(articleKind(cardIDI, exploreNameI));

            String reportMessage = player.getFactionEmoji() + " explored " + MiscEmojis.LegendaryPlanet
                    + "Bozgarbia ability and found " + indefiniteArticleC + "_" + exploreNameC + "_, "
                    + indefiniteArticleH + "_" + exploreNameH + "_ and " + indefiniteArticleI + "_" + exploreNameI
                    + "_.";
            MessageHelper.sendMessageToChannel(FoWHelper.actionsChannelOrLocal(game, event), reportMessage);

            Button resolveExploreC = Buttons.green(
                    "resolve_explore_" + cardIDC + "_" + planetName + "_distantSuns",
                    exploreModelC.localizedName(lang(player)));
            Button resolveExploreH = Buttons.green(
                    "resolve_explore_" + cardIDH + "_" + planetName + "_distantSuns",
                    exploreModelH.localizedName(lang(player)));
            Button resolveExploreI = Buttons.green(
                    "resolve_explore_" + cardIDI + "_" + planetName + "_distantSuns",
                    exploreModelI.localizedName(lang(player)));
            List<Button> buttons = List.of(resolveExploreC, resolveExploreH, resolveExploreI);
            List<MessageEmbed> embeds = List.of(
                    exploreModelC.getRepresentationEmbed(lang(player)),
                    exploreModelH.getRepresentationEmbed(lang(player)),
                    exploreModelI.getRepresentationEmbed(lang(player)));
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
                        (MessageChannel) event.getChannel(), preFabReadied(planetName, player, game));
            }
            String message =
                    text(Msg.of("explore.distantSuns.decide").with("naaz", raw(FactionEmojis.Naaz)), player, game);
            Button resolveExplore1 = Buttons.green(
                    "distant_suns_accept_" + planetName + "_" + drawColor,
                    Msg.of("explore.distantSuns.chooseTwo.button"),
                    lang(player));
            Button resolveExplore2 = Buttons.red(
                    "distant_suns_decline_" + planetName + "_" + drawColor,
                    Msg.of("explore.distantSuns.resolveFirst.button"),
                    lang(player));
            List<Button> buttons = List.of(resolveExplore1, resolveExplore2);
            MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
            return;
        }
        if (numExplores == 2) {
            String cardID1 = game.drawExplore(drawColor);
            String cardID2 = game.drawExplore(drawColor);

            if (cardID1 == null) {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(), text(Msg.of("explore.errors.cannotExplore"), player, game));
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
                            event,
                            Texts.getBean().render(Msg.of("explore.choices.infantryError"), Lang.of(game), game));
                    return;
                }
                tileWithPlanet.getUnitHolders().get(planetName).addUnit(infKey, 1);
                MessageHelper.sendMessageToChannel(
                        (MessageChannel) event.getChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("explore.choices.lanefir").with("planet", planetName),
                                        Lang.of(game),
                                        game));
            }
            ExploreModel exploreModel1 = Mapper.getExplore(cardID1);
            ExploreModel exploreModel2 = Mapper.getExplore(cardID2);

            String exploreName1 = exploreModel1.getName();
            String article1 = articleKind(cardID1, exploreName1);
            String exploreName2 = exploreModel2.getName();
            String article2 = articleKind(cardID2, exploreName2);
            boolean sameCard = exploreName1.equals(exploreName2);
            String planetRepresentation = Helper.getPlanetRepresentationPlusEmoji(planetName);

            String reportMessage;
            if (player.hasAbility("distant_suns")) {
                reportMessage = text(
                        Msg.of("explore.distantSuns.found")
                                .with("faction", raw(player.getFactionEmoji()))
                                .with("naaz", raw(FactionEmojis.Naaz))
                                .with("article1", article1)
                                .with("card1", Arg.model(ModelType.EXPLORE, cardID1))
                                .with("article2", article2)
                                .with("card2", Arg.model(ModelType.EXPLORE, cardID2))
                                .with("planet", raw(planetRepresentation))
                                .with("auto", sameCard ? "yes" : "no"),
                        player,
                        game);
            } else {
                reportMessage = player.getFactionEmoji() + " used a Golem (Stoneborn mech) and found "
                        + englishArticle(article1) + "_" + exploreName1 + "_ and " + englishArticle(article2) + "_"
                        + exploreName2 + "_ on " + planetRepresentation + ".";
                if (sameCard) {
                    reportMessage += " Auto-resolving.";
                }
            }

            MessageHelper.sendMessageToChannel(FoWHelper.actionsChannelOrLocal(game, event), reportMessage);

            if (exploreName1.equals(exploreName2)) {
                resolveExploreAuto(event, player, cardID1, planetName, game);
                return;
            }

            Button resolveExplore1 = Buttons.green(
                    "resolve_explore_" + cardID1 + "_" + planetName + "_distantSuns",
                    exploreModel1.localizedName(lang(player)));
            Button resolveExplore2 = Buttons.green(
                    "resolve_explore_" + cardID2 + "_" + planetName + "_distantSuns",
                    exploreModel2.localizedName(lang(player)));
            List<Button> buttons = List.of(resolveExplore1, resolveExplore2);
            List<MessageEmbed> embeds = List.of(
                    exploreModel1.getRepresentationEmbed(lang(player)),
                    exploreModel2.getRepresentationEmbed(lang(player)));
            String message =
                    text(withPlayer(Msg.of("explore.chooseOne"), player, PlayerForm.REPRESENTATION), player, game);
            MessageHelper.sendMessageToChannelWithEmbedsAndButtons(event.getMessageChannel(), message, embeds, buttons);
            return;
        }
        if ((player.hasAbility("deep_mining") || player.hasTech("tf-deepinstallations")) && tile != null) {
            UnitHolder unitHolder = tile.getUnitHolders().get(planetName);
            if (unitHolder.getUnitCount(Units.UnitType.Mech, player.getColor()) > 0
                    || unitHolder.getUnitCount(Units.UnitType.Spacedock, player.getColor()) > 0
                    || unitHolder.getUnitCount(Units.UnitType.Pds, player.getColor()) > 0) {
                if (!nraCheck) {
                    String message = text(
                            Msg.of("explore.deepMining.decide").with("gledge", raw(FactionEmojis.gledge)),
                            player,
                            game);
                    Button resolveExplore1 = Buttons.green(
                            "deep_mining_accept", Msg.of("explore.deepMining.gainTradeGood.button"), lang(player));
                    Button resolveExplore2 = Buttons.red(
                            "deep_mining_decline_" + planetName + "_" + drawColor,
                            Msg.of("explore.deepMining.explore.button"),
                            lang(player));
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
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), text(Msg.of("explore.errors.cannotExploreBare"), player, game));
            return;
        }
        String position_ = tile == null ? "none" : tile.getPosition();
        String messageText = text(
                withPlayer(Msg.of("explore.exploredPlanet"), player, PlayerForm.REPRESENTATION)
                        .with("traitEmoji", raw(ExploreEmojis.getTraitEmoji(drawColor)))
                        .with(
                                "planet",
                                raw(Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence(planetName, game)))
                        .with("tile", raw(position_)),
                player,
                game);
        if (LanefirAgent.canRedraw(player)) {
            ExploreModel exploreModel = Mapper.getExplore(cardID);
            String name1 = exploreModel.localizedName(lang(player));
            List<Button> buttons = LanefirAgent.planetButtons(player, drawColor, cardID, planetName);
            String message = LanefirAgent.offerMessage(game, player);
            FoWHelper.announcePublicOrLocal(
                    game,
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("explore.choices.public")
                                            .with("card", name1)
                                            .with("planet", planetName)
                                            .with("player", player.getFactionEmoji()),
                                    Lang.of(game),
                                    game),
                    Texts.getBean()
                            .render(
                                    Msg.of("explore.choices.private")
                                            .with("card", name1)
                                            .with("planet", planetName),
                                    Lang.of(game),
                                    game));
            ExploreModel exploreModel1 = Mapper.getExplore(cardID);
            List<MessageEmbed> embeds = List.of(exploreModel1.getRepresentationEmbed(lang(player)));
            MessageHelper.sendMessageToChannelWithEmbedsAndButtons(event.getMessageChannel(), message, embeds, buttons);
            return;
        }
        if (player.hasUnlockedBreakthrough("augersbt")) {
            ExploreModel exploreModel = Mapper.getExplore(cardID);
            String name1 = exploreModel.localizedName(lang(player));
            Button resolveExplore1 = Buttons.green(
                    "absolsdn_Decline_" + drawColor + "_" + cardID + "_" + planetName,
                    Msg.of("explore.choices.card.button").with("card", name1),
                    lang(player));
            Button resolveExplore2 = Buttons.green(
                    "draw_1_ACDelete",
                    Msg.of("explore.choices.breakthrough.button"),
                    Lang.of(game),
                    FactionEmojis.augers);
            List<Button> buttons = List.of(resolveExplore1, resolveExplore2);
            String message = Texts.getBean()
                    .render(
                            Msg.of("explore.choices.augers").with("player", player.getRepresentationUnfogged()),
                            Lang.of(game),
                            game);
            FoWHelper.announcePublicOrLocal(
                    game,
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("explore.choices.public")
                                            .with("card", name1)
                                            .with("planet", planetName)
                                            .with("player", player.getFactionEmoji()),
                                    Lang.of(game),
                                    game),
                    Texts.getBean()
                            .render(
                                    Msg.of("explore.choices.private")
                                            .with("card", name1)
                                            .with("planet", planetName),
                                    Lang.of(game),
                                    game));
            ExploreModel exploreModel1 = Mapper.getExplore(cardID);
            List<MessageEmbed> embeds = List.of(exploreModel1.getRepresentationEmbed(lang(player)));
            MessageHelper.sendMessageToChannelWithEmbedsAndButtons(event.getMessageChannel(), message, embeds, buttons);
            return;
        }
        if (player.hasTech("absol_sdn")) {
            ExploreModel exploreModel = Mapper.getExplore(cardID);
            String name1 = exploreModel.localizedName(lang(player));
            Button resolveExplore1 = Buttons.green(
                    "absolsdn_Decline_" + drawColor + "_" + cardID + "_" + planetName,
                    Msg.of("explore.choices.card.button").with("card", name1),
                    lang(player));
            Button resolveExplore2 = Buttons.green(
                    "absolsdn_Accept" + drawColor + "_" + planetName,
                    Msg.of("explore.choices.trade.button"),
                    Lang.of(game));
            List<Button> buttons = List.of(resolveExplore1, resolveExplore2);
            String message = Texts.getBean()
                    .render(
                            Msg.of("explore.choices.scan").with("player", player.getRepresentationUnfogged()),
                            Lang.of(game),
                            game);
            FoWHelper.announcePublicOrLocal(
                    game,
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("explore.choices.public")
                                            .with("card", name1)
                                            .with("planet", planetName)
                                            .with("player", player.getFactionEmoji()),
                                    Lang.of(game),
                                    game),
                    Texts.getBean()
                            .render(
                                    Msg.of("explore.choices.private")
                                            .with("card", name1)
                                            .with("planet", planetName),
                                    Lang.of(game),
                                    game));
            ExploreModel exploreModel1 = Mapper.getExplore(cardID);
            List<MessageEmbed> embeds = List.of(exploreModel1.getRepresentationEmbed(lang(player)));
            MessageHelper.sendMessageToChannelWithEmbedsAndButtons(event.getMessageChannel(), message, embeds, buttons);
            return;
        }
        if (player.hasAbility("doctrine_discovery")) {
            ExploreModel exploreModel = Mapper.getExplore(cardID);
            String name1 = exploreModel.localizedName(lang(player));
            Button resolveExplore1 = Buttons.green(
                    "natauDiscovery_Decline_" + drawColor + "_" + cardID + "_" + planetName,
                    Msg.of("explore.choices.card.button").with("card", name1),
                    lang(player));
            Button resolveExplore2 = Buttons.green(
                    "natauDiscovery_Accept" + drawColor + "_" + planetName,
                    Msg.of("explore.choices.trade.button"),
                    Lang.of(game));
            List<Button> buttons = List.of(resolveExplore1, resolveExplore2);
            String message = Texts.getBean()
                    .render(
                            Msg.of("explore.choices.discovery").with("player", player.getRepresentationUnfogged()),
                            Lang.of(game),
                            game);
            FoWHelper.announcePublicOrLocal(
                    game,
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("explore.choices.public")
                                            .with("card", name1)
                                            .with("planet", planetName)
                                            .with("player", player.getFactionEmoji()),
                                    Lang.of(game),
                                    game),
                    Texts.getBean()
                            .render(
                                    Msg.of("explore.choices.private")
                                            .with("card", name1)
                                            .with("planet", planetName),
                                    Lang.of(game),
                                    game));
            ExploreModel exploreModel1 = Mapper.getExplore(cardID);
            List<MessageEmbed> embeds = List.of(exploreModel1.getRepresentationEmbed(lang(player)));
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
                    Msg.of("explore.resolve.button").with("card", Arg.model(ModelType.EXPLORE, cardID)),
                    lang(player)));

            RevenantLeadersHandler.addArlirMirroredButton(buttons, game, player, planetName, cardID, drawColor);
            JotunnLeadersHandler.addExploreButton(buttons, player, tile, cardID);

            if (buttons.size() > 1) {
                List<MessageEmbed> embeds = List.of(Mapper.getExplore(cardID).getRepresentationEmbed(lang(player)));
                MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                        event.getMessageChannel(),
                        text(
                                withPlayer(Msg.of("explore.chooseResolution"), player, PlayerForm.REPRESENTATION),
                                player,
                                game),
                        embeds,
                        buttons);
                return;
            }
        }
        resolveExplore(event, cardID, tile, planetName, messageText, player, game);
        if (player.hasTech("pfa")) { // Pre-Fab Arcologies
            PlanetService.refreshPlanet(player, planetName);
            MessageHelper.sendMessageToChannel(
                    (MessageChannel) event.getChannel(), preFabReadied(planetName, player, game));
        }
        if (player.hasAbility("ultimate_authority")) {
            ArvaxiAbilityHandler.onExplorePlanet(player, game, planetName);
        }
        if (ButtonHelper.doesPlayerHaveFSHere("ghemina_flagship_lord", player, tile)) {
            AddUnitService.addUnits(event, tile, game, player.getColor(), "1 inf " + planetName);
            MessageHelper.sendMessageToChannel(
                    (MessageChannel) event.getChannel(),
                    Texts.getBean().render(Msg.of("setup.explore.infantryAddedDuePresenceLord"), Lang.of(game), game));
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
                        event, Texts.getBean().render(Msg.of("explore.choices.infantryError"), Lang.of(game), game));
                return;
            }
            tileWithPlanet.getUnitHolders().get(planetName).addUnit(infKey, 1);
            MessageHelper.sendMessageToChannel(
                    (MessageChannel) event.getChannel(),
                    Texts.getBean()
                            .render(Msg.of("explore.choices.lanefir").with("planet", planetName), Lang.of(game), game));
        }
        if (player.hasTech("dslaner")) {
            player.setAtsCount(player.getAtsCount() + numExplores);
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("explore.choices.ats").with("player", player.getRepresentation()),
                                    Lang.of(game),
                                    game));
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
                    buttons.add(Buttons.declineDeleteButtons(lang(player)));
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
        String messageText;
        if (buttonID.contains("_distantSuns")) {
            messageText = text(
                    withPlayer(Msg.of("explore.choseToResolve"), player, PlayerForm.REPRESENTATION_NO_PING)
                            .with("card", Arg.model(ModelType.EXPLORE, cardID)),
                    player,
                    game);
        } else {
            messageText = text(
                    withPlayer(Msg.of("explore.exploredThePlanet"), player, PlayerForm.REPRESENTATION_NO_PING)
                            .with(
                                    "planet",
                                    raw(Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence(planetName, game)))
                            .with("tile", raw(tileName)),
                    player,
                    game);
        }
        resolveExplore(event, cardID, tile, planetName, messageText, player, game);
        ButtonHelper.deleteMessage(event);
    }

    private static void resolveExploreAuto(
            GenericInteractionCreateEvent event, Player player, String cardID, String planetName, Game game) {
        Tile tile = game.getTileFromPlanet(planetName);
        String messageText = text(
                withPlayer(Msg.of("explore.autoChoseToResolve"), player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("card", Arg.model(ModelType.EXPLORE, cardID)),
                player,
                game);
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
            MessageHelper.sendMessageToEventChannel(event, text(Msg.of("explore.errors.playerNotFound"), game));
            return;
        }
        if (game == null) {
            MessageHelper.sendMessageToEventChannel(event, text(Msg.of("explore.errors.gameNotFound"), null));
            return;
        }
        String ogID = cardID;

        cardID = cardID.replace("extra1", "");
        cardID = cardID.replace("extra2", "");
        ExploreModel exploreModel = Mapper.getExplore(cardID);
        if (exploreModel == null) {
            MessageHelper.sendMessageToEventChannel(
                    event, text(Msg.of("explore.errors.modelNotFound").with("card", raw(cardID)), player, game));
            return;
        }

        recordExploreResolved(game, player, exploreModel, tile, planetID);
        MessageEmbed exploreEmbed = exploreModel.getRepresentationEmbed(false, true, lang(player));
        MessageHelper.sendMessageToChannelWithEmbed(player.getCorrectChannel(), messageText, exploreEmbed);

        StringBuilder message;
        String exploreName = exploreModel.getName();
        Msg found = foundMessage(
                player.getFactionEmoji(),
                articleKind(cardID, exploreName),
                exploreModel.localizedName(lang(player)),
                planetID == null ? null : Helper.getPlanetRepresentation(planetID, game));
        message = new StringBuilder(text(found, player, game));
        if (!game.isFowMode() && (event.getChannel() != game.getActionsChannel())) {
            MessageHelper.sendMessageToChannel(game.getActionsChannel(), message.toString());
        }
        game.setStoredValue(
                "currentActionSummary" + player.getFaction(),
                game.getStoredValue("currentActionSummary" + player.getFaction()) + " "
                        + StringUtils.capitalize(TacticalMessages.render(found, SupportedLanguage.EN, game)));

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
                MessageHelper.sendMessageToEventChannel(
                        event, Texts.getBean().render(Msg.of("common.game.party"), Lang.of(game), game));
                game.purgeExplore(ogID);
            }
            case Constants.ATTACH -> {
                String attachment = exploreModel.getAttachmentId().orElse("");
                String attachmentFilename = Mapper.getAttachmentImagePath(attachment);
                if (attachmentFilename == null || tile == null || planetID == null) {
                    message = new StringBuilder(text(Msg.of("explore.errors.invalidAttachment"), player, game));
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
                    message = new StringBuilder(text(
                            Msg.of("explore.attachment.added")
                                    .with("attachment", Arg.model(ModelType.ATTACHMENT, aModel.getAlias()))
                                    .with(
                                            "planet",
                                            raw(Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence(
                                                    planetID, game))),
                            player,
                            game));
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
                            if (!groundForces.isEmpty() || !structures.isEmpty()) {
                                message.append('\n').append(text(dmzYoted(p2, groundForces, structures), player, game));
                            }
                            if (!structures.isEmpty()) {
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
                    message = new StringBuilder(text(Msg.of("explore.errors.invalidToken"), player, game));
                } else {
                    if (tile.isScar(game) && ("ionalpha".equalsIgnoreCase(token) || "gamma".equalsIgnoreCase(token))) {
                        message = new StringBuilder(text(
                                Msg.of("explore.token.scarBlocked")
                                        .with("token", raw(token))
                                        .with("tile", raw(tile.getAutoCompleteName())),
                                player,
                                game));
                    } else {
                        if ("ionalpha".equalsIgnoreCase(token)) {
                            message = new StringBuilder(text(
                                    withPlayer(Msg.of("explore.ionStorm.choose"), player, PlayerForm.REPRESENTATION),
                                    player,
                                    game));
                            List<Button> buttonIon = new ArrayList<>();
                            buttonIon.add(Buttons.gray(
                                    "addIonStorm_alpha_" + tile.getPosition(),
                                    Msg.of("explore.ionStorm.alpha.button"),
                                    lang(player),
                                    MiscEmojis.CreussAlpha));
                            buttonIon.add(Buttons.green(
                                    "addIonStorm_beta_" + tile.getPosition(),
                                    Msg.of("explore.ionStorm.beta.button"),
                                    lang(player),
                                    MiscEmojis.CreussBeta));
                            MessageHelper.sendMessageToChannelWithButtons(
                                    player.getCorrectChannel(), message.toString(), buttonIon);
                        } else {
                            tile.addToken(tokenFilename, Constants.SPACE);
                            message = new StringBuilder(text(
                                    Msg.of("explore.token.added")
                                            .with("token", raw(token))
                                            .with("tile", raw(tile.getAutoCompleteName())),
                                    player,
                                    game));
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
                                        Texts.getBean().render(Msg.of("explore.choices.station"), Lang.of(game), game));
                            }
                            DSHelperBreakthroughs.doLanefirBtCheck(game, player);
                            OblivionUnitHandler.doOblivionMechCheck(game, player);
                            StonebornLeadersHandler.resolveTempusAfterNonActionCardComponentPurge(game, player);
                        }
                    }

                    if (Constants.MIRAGE.equalsIgnoreCase(token)) {
                        Helper.addTokenPlanetToTile(game, tile, Constants.MIRAGE);
                        game.clearPlanetsCache();
                        message = new StringBuilder(text(Msg.of("explore.mirage.added"), player, game));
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
        message = new StringBuilder(text(Msg.of("explore.discarded"), player, game));
        String planetName = Mapper.getPlanet(planetID) == null
                ? "`error?`"
                : Mapper.getPlanet(planetID).getName();
        Button decline = Buttons.red("decline_explore", Msg.of("explore.decline.button"), lang(player));
        boolean linkGet = RandomHelper.isOneInX(100);
        boolean supermassive = exploreModel.getAlias().contains("supermassive");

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
                MessageHelper.sendMessageToEventChannel(
                        event, fragmentGained(player, game, ExploreEmojis.CFrag, supermassive, linkGet));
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
                MessageHelper.sendMessageToEventChannel(
                        event, fragmentGained(player, game, ExploreEmojis.HFrag, supermassive, linkGet));
            case "irf1",
                    "irf2",
                    "irf3",
                    "irf4",
                    "irf5",
                    "supermassiveindustrial",
                    "stonebornindustrialfragment",
                    "stonebornindustrialfragment2" ->
                MessageHelper.sendMessageToEventChannel(
                        event, fragmentGained(player, game, ExploreEmojis.IFrag, supermassive, linkGet));
            case "urf1",
                    "urf2",
                    "urf3",
                    "supermassiveunknown",
                    "stonebornunknownfragment",
                    "stonebornunknownfragment2" ->
                MessageHelper.sendMessageToEventChannel(
                        event, fragmentGained(player, game, ExploreEmojis.UFrag, supermassive, linkGet));
            case "ed1", "ed2" -> {
                message = new StringBuilder(text(Msg.of("explore.enigmaticDevice.placed"), player, game));
                player.addRelic(Constants.ENIGMATIC_DEVICE);
                game.purgeExplore(ogID);
                MessageHelper.sendMessageToEventChannel(event, message.toString());
            }
            case "lc1", "lc2" -> {
                ActionCardHelper.drawActionCards(player, 2);
                if (game.isFowMode()) {
                    FoWHelper.pingAllPlayersWithFullStats(
                            game,
                            event,
                            player,
                            Texts.getBean().render(Msg.of("explore.choices.two"), Lang.of(game), game));
                }
            }
            case "fiveac1", "fiveac2", "fiveac3" -> {
                ActionCardHelper.drawActionCards(player, 5);
                if (game.isFowMode()) {
                    FoWHelper.pingAllPlayersWithFullStats(
                            game,
                            event,
                            player,
                            Texts.getBean().render(Msg.of("explore.choices.five"), Lang.of(game), game));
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
                        text(Msg.of(drew ? "explore.secret.drew" : "explore.secret.couldNotDraw"), player, game));
                if (game.isFowMode()) {
                    FoWHelper.pingAllPlayersWithFullStats(game, event, player, message.toString());
                }
                if (player.hasAbility("plausible_deniability")) {
                    game.drawSecretObjective(player.getUserID());
                    message.append(
                            " " + Texts.getBean().render(Msg.of("explore.choices.plausible"), Lang.of(game), game));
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
                message = new StringBuilder(text(Msg.of("explore.relic.drew"), player, game));
                MessageHelper.sendMessageToEventChannel(event, message.toString());
                RelicHelper.drawRelicAndNotify(player, event, game);
            }
            case "ms1", "ms2" -> {
                if (player.getCommodities() == 0) {
                    int oldComm = player.getCommodities();
                    ButtonHelperStats.replenishComms(event, game, player, true);
                    message = new StringBuilder(text(
                            Msg.of("explore.merchantStation.replenished")
                                    .with("old", raw(oldComm))
                                    .with("new", raw(player.getCommodities())),
                            player,
                            game));
                    MessageHelper.sendMessageToEventChannel(event, message.toString());
                } else {
                    message = new StringBuilder(text(
                            Msg.of("explore.merchantStation.choose").with("count", raw(player.getCommodities())),
                            player,
                            game));
                    List<Button> buttons = new ArrayList<>();
                    buttons.add(Buttons.green(
                            player.getFactionCheckerPrefix() + "mallice_convert_comm",
                            Msg.of("explore.merchantStation.convert.button"),
                            lang(player),
                            MiscEmojis.Wash));
                    buttons.add(Buttons.blue(
                            player.getFactionCheckerPrefix() + "resolveHarness",
                            Msg.of("explore.merchantStation.replenish.button"),
                            lang(player),
                            MiscEmojis.comm));
                    MessageHelper.sendMessageToChannelWithButtons(
                            event.getMessageChannel(), message.toString(), buttons);
                }
            }
            case Constants.MIRAGE -> {
                String mirageID = Constants.MIRAGE;
                PlanetModel planetValue = Mapper.getPlanet(mirageID);
                if (Optional.ofNullable(planetValue).isEmpty()) {
                    MessageHelper.sendMessageToEventChannel(
                            event,
                            text(Msg.of("explore.errors.invalidPlanet").with("planet", raw(mirageID)), player, game));
                    return;
                }
                AddPlanetService.addPlanet(player, mirageID, game, null, false);
                PlanetService.refreshPlanet(player, mirageID);
                String exploreID = game.drawExplore(Constants.CULTURAL);
                if (exploreID == null) {
                    MessageHelper.sendMessageToEventChannel(
                            event,
                            text(
                                    Msg.of("explore.errors.mirageCannotExplore").with("planet", raw(mirageID)),
                                    player,
                                    game));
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
                            Msg.of("explore.mirage.saarMech.button")
                                    .with("planet", raw(Helper.getPlanetRepresentation("mirage", game))),
                            lang(player),
                            MiscEmojis.tg));
                    saarButton.add(Buttons.declineDeleteButtons(lang(player)));
                    MessageHelper.sendMessageToChannelWithButtons(
                            player.getCorrectChannel(),
                            text(
                                    withPlayer(Msg.of("explore.mirage.saarMechOffer"), player, PlayerForm.UNFOGGED),
                                    player,
                                    game),
                            saarButton);
                }

                String exploredMessage = text(
                        withPlayer(Msg.of("explore.mirage.explored"), player, PlayerForm.REPRESENTATION)
                                .with("cultural", raw(ExploreEmojis.Cultural))
                                .with(
                                        "planet",
                                        raw(Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence(
                                                mirageID, game)))
                                .with("hasTile", tile == null ? "no" : "yes")
                                .with("tile", raw(tile == null ? "" : tile.getPosition())),
                        player,
                        game);
                // MessageHelper.sendMessageToEventChannel(event, message);
                resolveExplore(event, exploreID, tile, mirageID, exploredMessage, player, game);
            }
            case "fb1", "fb2", "fb3", "fb4" -> {
                message = new StringBuilder(text(
                        Msg.of("explore.functioningBase.resolve")
                                .with("tg", Arg.count(player.getTg()))
                                .with("commodities", raw(player.getCommoditiesRepresentation()))
                                .with("comm", Arg.count(player.getCommodities()))
                                .with("ac", Arg.count(player.getActionCards().size())),
                        player,
                        game));
                Button getACButton = Buttons.green(
                        "comm_for_AC",
                        Msg.of("explore.functioningBase.actionCard.button"),
                        lang(player),
                        CardEmojis.getACEmoji(game));
                Button getCommButton = Buttons.GAIN_1_COMMODITY;
                List<Button> buttons = List.of(getACButton, getCommButton);
                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message.toString(), buttons);
            }
            case "freetech1", "freetech2", "freetech3" -> {
                game.setComponentAction(true);
                MessageHelper.sendMessageToChannelWithButton(
                        event.getMessageChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("explore.choices.research").with("player", player.getRepresentation()),
                                        Lang.of(game),
                                        game),
                        Buttons.GET_A_FREE_TECH.withLabel(Texts.getBean()
                                .render(Msg.of("explore.choices.research.button"), Lang.of(game), game)));
            }
            case "aw1", "aw2", "aw3", "aw4" -> {
                int commod = Math.min(player.getCommodities(), 2);
                if (commod > 0) {
                    message = new StringBuilder(text(
                            Msg.of("explore.abandonedWarehouses.resolve")
                                    .with("commodities", raw(player.getCommoditiesRepresentation()))
                                    .with("comm", Arg.count(commod)),
                            player,
                            game));
                    commod = Math.min(commod, 2);
                    Button convert = Buttons.green(
                            "convert_2_comms",
                            Msg.of("explore.abandonedWarehouses.convert.button").with("count", Arg.count(commod)),
                            lang(player),
                            MiscEmojis.Wash);
                    Button gain = Buttons.blue(
                            "gain_2_comms",
                            Msg.of("explore.abandonedWarehouses.gain.button"),
                            lang(player),
                            MiscEmojis.comm);
                    List<Button> buttons = List.of(convert, gain);
                    MessageHelper.sendMessageToChannelWithButtons(
                            event.getMessageChannel(), message.toString(), buttons);
                } else {
                    message = new StringBuilder(text(
                            Msg.of("explore.abandonedWarehouses.gainedAutomatically")
                                    .with("faction", raw(player.getFactionEmoji())),
                            player,
                            game));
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
                        message = new StringBuilder(text(
                                Msg.of("explore.mercenaryOutfit.added")
                                        .with("faction", raw(player.getFactionEmoji()))
                                        .with("color", raw(ColorEmojis.getColorEmojiWithName(player.getColor())))
                                        .with("infantry", raw(UnitEmojis.infantry))
                                        .with("planet", raw(Helper.getPlanetRepresentationPlusEmoji(planetID))),
                                player,
                                game));
                        if (tile.isFracture()) {
                            CommanderUnlockCheckService.checkPlayer(player, "obsidian");
                        }
                    } else {
                        message = new StringBuilder(text(Msg.of("explore.mercenaryOutfit.dmz"), player, game));
                    }
                } else {
                    message = new StringBuilder(text(Msg.of("explore.mercenaryOutfit.noTile"), player, game));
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
                        "discardExploreTop_industrial",
                        Msg.of("explore.choices.industrial.button"),
                        Lang.of(game),
                        ExploreEmojis.Industrial));
                discardButtons.add(Buttons.red(
                        "discardExploreTop_hazardous",
                        Msg.of("explore.choices.hazardous.button"),
                        Lang.of(game),
                        ExploreEmojis.Hazardous));
                discardButtons.add(Buttons.blue(
                        "discardExploreTop_cultural",
                        Msg.of("explore.choices.cultural.button"),
                        Lang.of(game),
                        ExploreEmojis.Cultural));
                discardButtons.add(Buttons.gray(
                        "discardExploreTop_frontier",
                        Msg.of("explore.choices.frontier.button"),
                        Lang.of(game),
                        ExploreEmojis.Frontier));
                discardButtons.add(Buttons.doneRedDeleteButtons(lang(player)));
                message = new StringBuilder(Texts.getBean()
                        .render(
                                Msg.of("explore.choices.discard").with("player", player.getRepresentation()),
                                Lang.of(game),
                                game));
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
                message = new StringBuilder(
                        Texts.getBean().render(Msg.of("explore.choices.explore"), Lang.of(game), game));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(), message.toString(), explorePlanets);
                message = new StringBuilder(
                        Texts.getBean().render(Msg.of("explore.choices.shuffle"), Lang.of(game), game));
                MessageHelper.sendMessageToChannelWithButton(
                        player.getCorrectChannel(),
                        message.toString(),
                        Buttons.red("shuffleExplores", Msg.of("explore.choices.shuffle.button"), Lang.of(game)));
            }
            case "lf1", "lf2", "lf3", "lf4" -> {
                message = new StringBuilder(text(
                        withPlayer(Msg.of("explore.localFabricators.resolve"), player, PlayerForm.REPRESENTATION)
                                .with("tg", Arg.count(player.getTg()))
                                .with("commodities", raw(player.getCommoditiesRepresentation()))
                                .with("comm", Arg.count(player.getCommodities())),
                        player,
                        game));
                Button getMechButton = Buttons.green(
                        "resolveLocalFab_" + planetID,
                        Msg.of("explore.localFabricators.mech.button").with("planet", raw(planetName)),
                        lang(player),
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
                        message = new StringBuilder(gainedTradeGoods(player, game, 1));
                        ButtonHelperAbilities.pillageCheck(player, game);
                        ButtonHelperAgents.resolveArtunoCheck(player, 1);
                    }
                    case "ent" -> {
                        message = new StringBuilder(gainedTradeGoods(player, game, 2));
                        ButtonHelperAbilities.pillageCheck(player, game);
                        ButtonHelperAgents.resolveArtunoCheck(player, 2);
                    }
                    case "majent" -> {
                        message = new StringBuilder(gainedTradeGoods(player, game, 3));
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
                message = new StringBuilder(text(
                        withPlayer(Msg.of("explore.commandTokens.gain"), player, PlayerForm.UNFOGGED)
                                .with("tokens", raw(player.getCCRepresentation()))
                                .with("count", Arg.count(ccsToGain)),
                        player,
                        game));
                game.setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation());
                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message.toString(), buttons);
            }
            case "exp1", "exp2", "exp3" -> {
                message = new StringBuilder(hazardousResolve(player, game, "Expedition", planetID));
                List<Button> buttons = new ArrayList<>();
                if (ExploreHelper.checkForMech(planetID, game, player)) {
                    buttons.add(Buttons.green(
                                    "resolveExpeditionMech_" + planetID,
                                    Msg.of("explore.expedition.mech.button")
                                            .with("planet", raw(Helper.getPlanetRepresentation(planetID, game))),
                                    lang(player))
                            .withEmoji(UnitEmojis.mech.asEmoji()));
                }
                if (ExploreHelper.checkForInf(planetID, game, player)) {
                    buttons.add(Buttons.green(
                                    "resolveExpeditionInf_" + planetID,
                                    Msg.of("explore.expedition.infantry.button")
                                            .with("planet", raw(Helper.getPlanetRepresentation(planetID, game))),
                                    lang(player))
                            .withEmoji(UnitEmojis.infantry.asEmoji()));
                }
                buttons.add(decline);
                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message.toString(), buttons);
            }
            case "folderspace", "folderspace2" -> {
                player.setFleetCC(player.getFleetCC() + 1);
                message = new StringBuilder(Texts.getBean()
                        .render(
                                Msg.of("explore.choices.foldedGain")
                                        .with("player", player.getRepresentation())
                                        .with("tokens", player.getCCRepresentation()),
                                Lang.of(game),
                                game));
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
                        event.getMessageChannel(),
                        Texts.getBean().render(Msg.of("explore.choices.folded"), Lang.of(game), game),
                        buttons);
            }
            case "scorcheddepot" -> {
                message = new StringBuilder(hazardousResolve(player, game, "Scorched Depot", planetID));
                List<Button> buttons = new ArrayList<>();
                if (ExploreHelper.checkForMech(planetID, game, player)) {
                    buttons.add(Buttons.green(
                                    "resolveScorchedDepot_Mech_" + planetID,
                                    Msg.of("explore.choices.mech.button"),
                                    Lang.of(game))
                            .withEmoji(UnitEmojis.mech.asEmoji()));
                }
                if (ExploreHelper.checkForInf(planetID, game, player)) {
                    buttons.add(Buttons.green(
                                    "resolveScorchedDepot_Inf_" + planetID,
                                    Msg.of("explore.choices.infantry.button"),
                                    Lang.of(game))
                            .withEmoji(UnitEmojis.infantry.asEmoji()));
                }
                buttons.add(decline);
                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message.toString(), buttons);
            }
            case "frln1", "frln2", "frln3" -> {
                message = new StringBuilder(text(
                        withPlayer(Msg.of("explore.freelancers.resolve"), player, PlayerForm.REPRESENTATION)
                                .with("spend", raw(ButtonHelper.getListOfStuffAvailableToSpend(player, game, tile))),
                        player,
                        game));
                Button gainTG = Buttons.green(
                        "freelancersBuild_" + planetID, Msg.of("explore.freelancers.produce.button"), lang(player));
                List<Button> buttons = List.of(gainTG, decline);
                MessageHelper.sendSpendSummaryToChannelWithButtons(
                        event.getMessageChannel(), message.toString(), buttons);
            }
            case "cm1", "cm2", "cm3" -> {
                message = new StringBuilder(hazardousResolve(player, game, "Core Mine", planetID));
                List<Button> buttons = new ArrayList<>();
                if (ExploreHelper.checkForMech(planetID, game, player)) {
                    buttons.add(Buttons.green(
                                    "resolveCoreMineMech_" + planetID,
                                    Msg.of("explore.coreMine.mech.button").with("planet", raw(planetName)),
                                    lang(player))
                            .withEmoji(UnitEmojis.mech.asEmoji()));
                }
                if (ExploreHelper.checkForInf(planetID, game, player)) {
                    buttons.add(Buttons.green(
                                    "resolveCoreMineInf_" + planetID,
                                    Msg.of("explore.coreMine.infantry.button").with("planet", raw(planetName)),
                                    lang(player))
                            .withEmoji(UnitEmojis.infantry.asEmoji()));
                }
                buttons.add(decline);
                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message.toString(), buttons);
            }
            case "vfs1", "vfs2", "vfs3" -> {
                message = new StringBuilder(text(
                        withPlayer(Msg.of("explore.volatileFuelSource.resolve"), player, PlayerForm.REPRESENTATION)
                                .with("tokens", raw(player.getCCRepresentation()))
                                .with(
                                        "units",
                                        raw(ExploreHelper.getUnitListEmojisOnPlanetForHazardousExplorePurposes(
                                                game, player, planetID, lang(player)))),
                        player,
                        game));
                List<Button> buttons = new ArrayList<>();
                if (ExploreHelper.checkForMech(planetID, game, player)) {
                    buttons.add(Buttons.green(
                                    "resolveVolatileMech_" + planetID,
                                    Msg.of("explore.volatileFuelSource.mech.button")
                                            .with("planet", raw(planetName)),
                                    lang(player))
                            .withEmoji(UnitEmojis.mech.asEmoji()));
                }
                if (ExploreHelper.checkForInf(planetID, game, player)) {
                    buttons.add(Buttons.green(
                                    "resolveVolatileInf_" + planetID,
                                    Msg.of("explore.volatileFuelSource.infantry.button")
                                            .with("planet", raw(planetName)),
                                    lang(player))
                            .withEmoji(UnitEmojis.infantry.asEmoji()));
                }
                buttons.add(decline);
                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message.toString(), buttons);
            }
            case "warforgeruins" -> {
                message = new StringBuilder(hazardousResolve(player, game, "War Forge Ruins", planetID));
                List<Button> buttons = new ArrayList<>();
                if (ExploreHelper.checkForMech(planetID, game, player)) {
                    buttons.add(Buttons.green(
                                    "resolveRuinsMech_" + planetID + "_mech",
                                    StringUtils.abbreviate(
                                            Texts.getBean()
                                                    .render(
                                                            Msg.of("explore.choices.mechOn")
                                                                    .with("planet", planetName),
                                                            Lang.of(game),
                                                            game),
                                            80))
                            .withEmoji(UnitEmojis.mech.asEmoji()));
                    buttons.add(Buttons.blue(
                                    "resolveRuinsMech_" + planetID + "_2inf",
                                    StringUtils.abbreviate(
                                            Texts.getBean()
                                                    .render(
                                                            Msg.of("explore.choices.infOn")
                                                                    .with("planet", planetName),
                                                            Lang.of(game),
                                                            game),
                                            80))
                            .withEmoji(UnitEmojis.mech.asEmoji()));
                }
                if (ExploreHelper.checkForInf(planetID, game, player)) {
                    buttons.add(Buttons.green(
                                    "resolveRuinsInf_" + planetID + "_mech",
                                    StringUtils.abbreviate(
                                            Texts.getBean()
                                                    .render(
                                                            Msg.of("explore.choices.replaceOn")
                                                                    .with("planet", planetName),
                                                            Lang.of(game),
                                                            game),
                                            80))
                            .withEmoji(UnitEmojis.infantry.asEmoji()));
                    buttons.add(Buttons.blue(
                                    "resolveRuinsInf_" + planetID + "_2inf",
                                    StringUtils.abbreviate(
                                            Texts.getBean()
                                                    .render(
                                                            Msg.of("explore.choices.replaceInf")
                                                                    .with("planet", planetName),
                                                            Lang.of(game),
                                                            game),
                                            80))
                            .withEmoji(UnitEmojis.infantry.asEmoji()));
                }
                buttons.add(decline);
                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message.toString(), buttons);
            }
            case "seedyspaceport" -> {
                message = new StringBuilder(hazardousResolve(player, game, "Seedy Spaceport", planetID));
                List<Button> buttons = new ArrayList<>();
                boolean checkForMech = ExploreHelper.checkForMech(planetID, game, player);
                boolean checkForInf = ExploreHelper.checkForInf(planetID, game, player);
                for (Leader leader : player.getLeaders()) {
                    if (leader.getId().contains("agent")) {
                        LeaderModel leaderM = Mapper.getLeader(leader.getId());
                        if (checkForMech) {
                            buttons.add(Buttons.green(
                                            "resolveSeedySpaceMech_" + leader.getId() + "_" + planetID,
                                            StringUtils.abbreviate(
                                                    Texts.getBean()
                                                            .render(
                                                                    Msg.of("explore.choices.readyMech")
                                                                            .with("leader", leaderM.getName())
                                                                            .with("planet", planetName),
                                                                    Lang.of(game),
                                                                    game),
                                                    80))
                                    .withEmoji(UnitEmojis.mech.asEmoji()));
                        }
                        if (checkForInf) {
                            buttons.add(Buttons.green(
                                            "resolveSeedySpaceInf_" + leader.getId() + "_" + planetID,
                                            StringUtils.abbreviate(
                                                    Texts.getBean()
                                                            .render(
                                                                    Msg.of("explore.choices.readyInf")
                                                                            .with("leader", leaderM.getName())
                                                                            .with("planet", planetName),
                                                                    Lang.of(game),
                                                                    game),
                                                    80))
                                    .withEmoji(UnitEmojis.infantry.asEmoji()));
                        }
                    }
                }
                if (checkForMech) {
                    buttons.add(Buttons.blue(
                                    "resolveSeedySpaceMech_AC_" + planetID,
                                    StringUtils.abbreviate(
                                            Texts.getBean()
                                                    .render(
                                                            Msg.of("explore.choices.drawOn")
                                                                    .with("planet", planetName),
                                                            Lang.of(game),
                                                            game),
                                            80))
                            .withEmoji(UnitEmojis.mech.asEmoji()));
                }
                if (checkForInf) {
                    buttons.add(Buttons.blue(
                                    "resolveSeedySpaceInf_AC_" + planetID,
                                    StringUtils.abbreviate(
                                            Texts.getBean()
                                                    .render(
                                                            Msg.of("explore.choices.drawInf")
                                                                    .with("planet", planetName),
                                                            Lang.of(game),
                                                            game),
                                            80))
                            .withEmoji(UnitEmojis.infantry.asEmoji()));
                }
                buttons.add(decline);

                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message.toString(), buttons);
            }
            case "hiddenlaboratory" -> {
                MessageHelper.sendMessageToEventChannel(
                        event, Texts.getBean().render(Msg.of("explore.choices.laboratory"), Lang.of(game), game));
                AddTokenCommand.addToken(event, tile, Constants.FRONTIER, game);
                ButtonHelper.resolveFullFrontierExplore(game, player, tile, event);
            }
            case "ancientshipyard" -> {
                List<String> colors = tile == null
                        ? Collections.emptyList()
                        : tile.getUnitHolders().get("space").getUnitColorsOnHolder();
                if (colors.isEmpty() || colors.contains(player.getColorID())) {
                    AddUnitService.addUnits(event, tile, game, player.getColor(), "cruiser");
                    MessageHelper.sendMessageToEventChannel(
                            event, Texts.getBean().render(Msg.of("explore.choices.cruiser"), Lang.of(game), game));
                } else {
                    MessageHelper.sendMessageToEventChannel(
                            event, Texts.getBean().render(Msg.of("explore.choices.blocked"), Lang.of(game), game));
                }
            }
            case "forgottentradestation" -> {
                int tgGain = tile == null ? 0 : tile.getPlanetUnitHolders().size();
                int oldTg = player.getTg();
                player.setTg(oldTg + tgGain);
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("explore.choices.forgotten")
                                                .with("player", player.getFactionEmojiOrColor())
                                                .with("count", tgGain)
                                                .with("before", oldTg)
                                                .with("after", player.getTg()),
                                        Lang.of(game),
                                        game));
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
                        new StringBuilder(Texts.getBean().render(Msg.of("explore.choices.relic"), Lang.of(game), game));
                MessageHelper.sendMessageToEventChannel(event, message.toString());
            }
            case "suspiciouswreckage" -> {
                Button button = Buttons.green(
                        player.factionButtonChecker() + "resolveDiplomaticPressureStep1",
                        Msg.of("explore.choices.wreck.button"),
                        Lang.of(game));
                MessageHelper.sendMessageToChannelWithButton(event.getMessageChannel(), "", button);
                MessageHelper.sendMessageToChannelWithButton(event.getMessageChannel(), "", button);
            }
            case "freedomfighters" -> {
                AddUnitService.addUnits(event, tile, game, player.getColor(), "2 dd, 2 inf " + planetName);
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Texts.getBean().render(Msg.of("explore.choices.destroyers"), Lang.of(game), game));
            }
            case "distinguishedadmiral" -> {
                List<Button> buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, "inf");
                buttons.add(Buttons.doneExhaustingPlanets(lang(player)));
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Texts.getBean().render(Msg.of("explore.choices.redistribute"), Lang.of(game), game),
                        buttons);
                Button deleteButton = Buttons.red(
                        "FFCC_" + player.getFaction() + "_deleteButtons",
                        Msg.of("explore.choices.delete.button"),
                        Lang.of(game));
                String message2 = Texts.getBean()
                        .render(
                                Msg.of("explore.choices.cc").with("player", player.getRepresentation(false, true)),
                                Lang.of(game),
                                game);
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        message2,
                        List.of(
                                Buttons.REDISTRIBUTE_CCs.withLabel(Texts.getBean()
                                        .render(Msg.of("explore.choices.tokens.button"), Lang.of(game), game)),
                                deleteButton));
            }
            case "spatialdisplacement" ->
                LostLegciesExploreHandler.resolveSpatialDisplacement(event, game, player, tile);
            case "immediateassembly" -> {
                message = new StringBuilder(hazardousResolve(player, game, "Immediate Assembly", planetID));

                List<Button> buttons = new ArrayList<>();
                if (ExploreHelper.checkForMech(planetID, game, player)) {
                    buttons.add(Buttons.green(
                                    player.factionButtonChecker() + "resolveImmediateAssemblyMech_" + planetID
                                            + "_production",
                                    StringUtils.abbreviate(
                                            Texts.getBean()
                                                    .render(
                                                            Msg.of("explore.choices.productionOn")
                                                                    .with("planet", planetName),
                                                            Lang.of(game),
                                                            game),
                                            80))
                            .withEmoji(UnitEmojis.mech.asEmoji()));
                    buttons.add(Buttons.blue(
                                    player.factionButtonChecker() + "resolveImmediateAssemblyMech_" + planetID
                                            + "_mech",
                                    StringUtils.abbreviate(
                                            Texts.getBean()
                                                    .render(
                                                            Msg.of("explore.choices.mechOn")
                                                                    .with("planet", planetName),
                                                            Lang.of(game),
                                                            game),
                                            80))
                            .withEmoji(UnitEmojis.mech.asEmoji()));
                }
                if (ExploreHelper.checkForInf(planetID, game, player)) {
                    buttons.add(Buttons.green(
                                    player.factionButtonChecker() + "resolveImmediateAssemblyInf_" + planetID
                                            + "_production",
                                    StringUtils.abbreviate(
                                            Texts.getBean()
                                                    .render(
                                                            Msg.of("explore.choices.productionInf")
                                                                    .with("planet", planetName),
                                                            Lang.of(game),
                                                            game),
                                            80))
                            .withEmoji(UnitEmojis.infantry.asEmoji()));
                    buttons.add(Buttons.blue(
                                    player.factionButtonChecker() + "resolveImmediateAssemblyInf_" + planetID + "_mech",
                                    StringUtils.abbreviate(
                                            Texts.getBean()
                                                    .render(
                                                            Msg.of("explore.choices.replaceOn")
                                                                    .with("planet", planetName),
                                                            Lang.of(game),
                                                            game),
                                            80))
                            .withEmoji(UnitEmojis.infantry.asEmoji()));
                }
                buttons.add(decline);
                MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message.toString(), buttons);
            }
            case "objectivedeliberations" ->
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("explore.choices.balance")
                                                .with("player", player.getRepresentation())
                                                .with("card", "Objective Deliberations")
                                                .with("count", player.getTg()),
                                        Lang.of(game),
                                        game),
                        LostLegciesExploreHandler.offerObjectiveDeliberationButtons(event, game, player));
            case "explorationenclave" ->
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("explore.choices.balance")
                                                .with("player", player.getRepresentation())
                                                .with("card", "Exploration Enclave")
                                                .with("count", player.getTg()),
                                        Lang.of(game),
                                        game),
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
                            Texts.getBean()
                                    .render(
                                            Msg.of("explore.choices.chooseTech")
                                                    .with("player", player.getRepresentation()),
                                            Lang.of(game),
                                            game),
                            buttons);
                } else {
                    MessageHelper.sendMessageToChannelWithButtons(
                            event.getMessageChannel(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("explore.choices.noSynergy")
                                                    .with("player", player.getRepresentation()),
                                            Lang.of(game),
                                            game),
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
                        Texts.getBean()
                                .render(
                                        Msg.of("explore.choices.resolve")
                                                .with("player", player.getRepresentation())
                                                .with("card", "Disruptive Forces"),
                                        Lang.of(game),
                                        game),
                        LostLegciesExploreHandler.getDisruptiveForcesButtons(event, game, player, tile));
            }
            case "celestialpath" -> {
                if (tile.hasPlayerCC(player)) {
                    VerydithUnitHandler.offerMechChoice(game, player, tile);
                    String ccID = Mapper.getCCID(player.getColor());
                    tile.removeCC(ccID);
                    MessageHelper.sendMessageToChannelWithButtons(
                            event.getMessageChannel(),
                            player.getRepresentation()
                                    + " had their command token removed from the system due to _Celestial Path_. You main now gain a command token.",
                            ButtonHelper.getGainCCButtons(player));
                } else {
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(),
                            Texts.getBean().render(Msg.of("explore.choices.noToken"), Lang.of(game), game));
                }
                Tile homeSystem = player.getHomeSystemTile();
                homeSystem.addToken(Mapper.getTokenID(Constants.FRONTIER), Constants.SPACE);
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        player.getRepresentation()
                                + " placed a frontier token in their home system due to _Celestial Path_.");
                FoWHelper.pingSystem(
                        game,
                        homeSystem.getPosition(),
                        Texts.getBean().render(Msg.of("explore.choices.placed"), Lang.of(game), game));
            }
            case "nomadictraders" -> {
                List<Button> buttons =
                        Helper.getHSPlanetPlaceUnitButtons(player, game, "inf", "placeOneNDone_skipBuild");
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "brExploreCoexistenceBegin",
                        Msg.of("explore.choices.coexist.button"),
                        Lang.of(game)));
                buttons.add(Buttons.declineDeleteButtons(lang(player)));

                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("explore.choices.resolve")
                                                .with("player", player.getRepresentation())
                                                .with("card", "Nomadic Traders"),
                                        Lang.of(game),
                                        game),
                        buttons);
            }
            case "grandbazaar" -> {
                int planetsInSystem = tile.getPlanetUnitHolders().size();

                int planetsInAdjacentSystems = Adjacency.of(game, player).forEffects().from(tile.getPosition()).stream()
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
                            Texts.getBean()
                                    .render(
                                            Msg.of("explore.choices.planet").with("player", player.getRepresentation()),
                                            Lang.of(game),
                                            game));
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
                    buttons.add(Buttons.red(
                            "deleteButtons_spitItOut", Msg.of("explore.choices.ready.button"), Lang.of(game)));
                    MessageHelper.sendMessageToChannelWithButtons(
                            event.getMessageChannel(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("explore.choices.greatWork")
                                                    .with("player", player.getRepresentation()),
                                            Lang.of(game),
                                            game),
                            buttons);
                }
            }
            case "forgottenlegion" -> BlueReverieExploreHandler.offerForgottenLegionButtons(event, player, planetID);
            case "extractionrun" -> {
                List<Button> buttons = new ArrayList<>();
                if (ExploreHelper.checkForMech(planetID, game, player)) {
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + "extractionSecret_mech|" + planetID,
                            StringUtils.abbreviate(
                                    Texts.getBean()
                                            .render(
                                                    Msg.of("explore.choices.secretOn")
                                                            .with(
                                                                    "planet",
                                                                    Helper.getPlanetRepresentation(planetID, game)),
                                                    Lang.of(game),
                                                    game),
                                    80),
                            UnitEmojis.mech));
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + "extractionCommander_mech|" + planetID,
                            StringUtils.abbreviate(
                                    Texts.getBean()
                                            .render(
                                                    Msg.of("explore.choices.commanderOn")
                                                            .with(
                                                                    "planet",
                                                                    Helper.getPlanetRepresentation(planetID, game)),
                                                    Lang.of(game),
                                                    game),
                                    80),
                            UnitEmojis.mech));
                }
                if (ExploreHelper.checkForInf(planetID, game, player)) {
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + "extractionSecret_inf|" + planetID,
                            StringUtils.abbreviate(
                                    Texts.getBean()
                                            .render(
                                                    Msg.of("explore.choices.secretInf")
                                                            .with(
                                                                    "planet",
                                                                    Helper.getPlanetRepresentation(planetID, game)),
                                                    Lang.of(game),
                                                    game),
                                    80),
                            UnitEmojis.infantry));
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + "extractionCommander_inf|" + planetID,
                            StringUtils.abbreviate(
                                    Texts.getBean()
                                            .render(
                                                    Msg.of("explore.choices.commanderInf")
                                                            .with(
                                                                    "planet",
                                                                    Helper.getPlanetRepresentation(planetID, game)),
                                                    Lang.of(game),
                                                    game),
                                    80),
                            UnitEmojis.infantry));
                }
                buttons.add(Buttons.declineDeleteButtons(lang(player)));

                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("explore.choices.resolve")
                                                .with("player", player.getRepresentation())
                                                .with("card", "Extraction Run"),
                                        Lang.of(game),
                                        game),
                        buttons);
            }
            case "localinstability" -> {
                game.purgeExplore("localinstability");
                DeepAbilityHandler.offerEnergySiphon(player);
                List<Button> buttons = new ArrayList<>();
                if (!tile.hasIngress()) {
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + "localInstabilityIngress_" + tile.getPosition(),
                            Msg.of("explore.choices.ingress.button"),
                            Lang.of(game)));
                }
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "localInstabilityFrontier_" + tile.getPosition(),
                        Msg.of("explore.choices.border.button"),
                        Lang.of(game)));

                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("explore.choices.resolve")
                                                .with("player", player.getRepresentation())
                                                .with("card", "Local Instability"),
                                        Lang.of(game),
                                        game),
                        buttons);
            }
            case "overgrowninfrastructure" -> {
                List<Button> buttons = new ArrayList<>();
                if (player.getCommodities() < 2 && player.getTg() < 2) {
                    player.gainCommodities(2);

                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("explore.choices.automatic")
                                                    .with("player", player.getRepresentation()),
                                            Lang.of(game),
                                            game));
                } else {
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + "gainComms_2",
                            Msg.of("explore.choices.gain.button"),
                            Lang.of(game),
                            MiscEmojis.comm));
                    if (player.getCommodities() >= 2) {
                        buttons.add(Buttons.green(
                                player.factionButtonChecker() + "spendForStruct_comm|" + planetID,
                                Msg.of("explore.choices.spend.button"),
                                Lang.of(game)));
                    }
                    if (player.getTg() >= 2) {
                        buttons.add(Buttons.green(
                                player.factionButtonChecker() + "spendForStruct_tg|" + planetID,
                                Msg.of("explore.choices.spendGoods.button"),
                                Lang.of(game)));
                    }
                    buttons.add(Buttons.doneRedDeleteButtons(lang(player)));
                }

                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("explore.choices.structure")
                                                .with("player", player.getRepresentation())
                                                .with("planet", Helper.getPlanetRepresentation(planetID, game)),
                                        Lang.of(game),
                                        game),
                        buttons);
            }
            case "materialcache" -> {
                game.purgeExplore("materialcache");
                DeepAbilityHandler.offerEnergySiphon(player);
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "gainComms_3",
                        Msg.of("explore.choices.gainThree.button"),
                        Lang.of(game),
                        MiscEmojis.comm));
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "useCacheProduction",
                        Msg.of("explore.choices.production.button"),
                        Lang.of(game)));
                buttons.add(Buttons.doneRedDeleteButtons(lang(player)));

                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("explore.choices.resolve")
                                                .with("player", player.getRepresentation())
                                                .with("card", "Material Cache"),
                                        Lang.of(game),
                                        game),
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
                            ButtonHelper.explorationLabel(game, planetRepresentation, trait, true),
                            ExploreEmojis.getTraitEmoji(trait)));
                }

                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("explore.choices.how")
                                                .with("player", player.getRepresentation())
                                                .with("planet", planetRepresentation),
                                        Lang.of(game),
                                        game),
                        buttons);
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("explore.choices.how")
                                                .with("player", player.getRepresentation())
                                                .with("planet", planetRepresentation),
                                        Lang.of(game),
                                        game),
                        buttons);
            }
            case "retiredadventurers" -> {
                game.purgeExplore("retiredadventurers");
                DeepAbilityHandler.offerEnergySiphon(player);
                List<Button> buttons = BlueReverieExploreHandler.getRetiredAdventurersButtons(game, player);
                if (buttons.isEmpty()) {
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("explore.choices.retired")
                                                    .with("player", player.getRepresentation()),
                                            Lang.of(game),
                                            game));
                } else {
                    MessageHelper.sendMessageToChannelWithButtons(
                            event.getMessageChannel(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("explore.choices.resolve")
                                                    .with("player", player.getRepresentation())
                                                    .with("card", "Retired Adventurers"),
                                            Lang.of(game),
                                            game),
                            buttons);
                }
            }
            case "recoveredmemorycore" -> {
                game.purgeExplore("recoveredmemorycore");
                DeepAbilityHandler.offerEnergySiphon(player);
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("explore.choices.resolve")
                                                .with("player", player.getRepresentation())
                                                .with("card", "Recovered Memory Core"),
                                        Lang.of(game),
                                        game),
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
                        Texts.getBean()
                                .render(
                                        Msg.of("explore.choices.secondary").with("player", player.getRepresentation()),
                                        Lang.of(game),
                                        game),
                        ButtonHelperHeroes.getSecondaryButtons(game));
            }
            case "anomalousenergy" -> {
                if (tile != null && tile.getSpaceUnitHolder().getTokenList().contains("token_beans_enigma.png")) {
                    player.addRelic("beans_anomalous_energy");
                    BeansExploreHandler.offerEnigmaType(game, player, tile);
                }
            }
            case "wanderingscholars" -> BeansExploreHandler.resolveWanderingScholars(player);
            case "fieldupgrade" -> BeansExploreHandler.offerFieldUpgrade(game, player, tile);
            case "lostexpedition" -> {
                game.purgeExplore(ogID);
                BeansExploreHandler.offerLostExpedition(game, player, tile, 2, "");
            }
            case "decomshipyard" -> BeansExploreHandler.offerDecommissionedShipyard(game, player, tile);
            case "quantumobservatory" -> {
                game.purgeExplore(ogID);
                BeansExploreHandler.offerQuantumObservatory(game, player);
            }
            case "politicalasylum" -> BeansExploreHandler.offerPoliticalAsylum(game, player, tile);
            case "hostileraiders", "buriedsupercomputer" -> {
                if ("buriedsupercomputer".equals(cardID)) game.purgeExplore(ogID);
                BeansExploreHandler.offerHazardousExplore(game, player, cardID, ogID, planetID);
            }
            case "temporaldistortion", "researchgrant" ->
                BeansExploreHandler.claimPlayAreaCard(game, player, cardID, ogID);
            case "seismicactivity" -> BeansExploreHandler.resolveSeismicActivity(event, game, player, tile, planetID);
            case "census" -> BeansExploreHandler.resolveCensus(event, game, player, planetID);
        }
        RiftSetModeService.resolveExplore(ogID, player, game);
        FOWPlusService.resolveExplore(event, ogID, tile, planetID, player, game);
        ThirtyKExplores.resolveExplore(event, ogID, cardID, tile, planetID, player, game);
        boolean preserveExtra =
                planetID != null && BeansExploreHandler.consumePreserveExploration(game, player, planetID);
        if (planetID != null && !preserveExtra && !"archeologicalpreserve".equals(cardID)) {
            BeansExploreHandler.offerArcheologicalPreserve(game, player, planetID, exploreModel.getType());
        }
        CommanderUnlockCheckService.checkPlayer(player, "hacan");

        if (!preserveExtra
                && player.hasAbility("fortune_seekers")
                && game.getStoredValue("fortuneSeekers").isEmpty()) {
            List<Button> gainComm = new ArrayList<>();
            gainComm.add(Buttons.green(
                    "gain_1_comms", Msg.of("explore.choices.gainOne.button"), Lang.of(game), MiscEmojis.comm));
            gainComm.add(Buttons.declineDeleteButtons(lang(player)));
            String sb = Texts.getBean()
                    .render(
                            Msg.of("explore.choices.fortune")
                                    .with("faction", player.getFactionEmoji())
                                    .with("player", player.getRepresentationUnfogged()),
                            Lang.of(game),
                            game);
            MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), sb, gainComm);
            game.setStoredValue("fortuneSeekers", "Used");
        }

        CommanderUnlockCheckService.checkPlayer(player, "kollecc", "bentor", "ghost", "kairn");
        if (!preserveExtra && player.getPlanets().contains(planetID)) {
            ButtonHelperAbilities.offerOrladinPlunderButtons(player, game, planetID);
        }

        if (!preserveExtra
                && player.getPlanets().contains(planetID)
                && player.hasAbility("planetary_reconfiguration")) {
            TaAbilityHandler.offerPlanetaryReconfigurationButtons(player, game, tile, planetID);
        }
        if (!preserveExtra && planetID != null) {
            TaLeadersHandler.offerTaAgentAfterExplore(event, game, player, planetID);
        }
        if (!preserveExtra
                && player.hasAbility("awaken")
                && !game.getAllPlanetsWithSleeperTokens().contains(planetID)
                && player.getPlanetsAllianceMode().contains(planetID)
                && !game.isTwilightsFallMode()) {
            Button placeSleeper = Buttons.green(
                    "putSleeperOnPlanet_" + planetID,
                    Msg.of("explore.awaken.sleeper.button")
                            .with("planet", raw(Helper.getPlanetRepresentation(planetID, game))),
                    lang(player),
                    MiscEmojis.Sleeper);
            Button declineSleeper = Buttons.red("deleteButtons", Msg.of("explore.awaken.decline.button"), lang(player));
            List<Button> buttons = List.of(placeSleeper, declineSleeper);
            MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message.toString(), buttons);
        }
        if (!preserveExtra) {
            StonebornTechHandler.offerUnleashedXenolithAfterExplore(
                    event, game, player, tile, planetID, exploreModel.getType());
        }
        if (!preserveExtra
                && planetID != null
                && player.hasUnlockedBreakthrough("pharadnbt")
                && player.getNomboxTile().getSpaceUnitHolder().getUnitCount(UnitType.Infantry, player) > 0) {
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "hiddenVaultsProduce_" + planetID,
                    Msg.of("explore.choices.produce.button")
                            .with("planet", Helper.getPlanetRepresentation(planetID, game)),
                    lang(player),
                    UnitEmojis.infantry));
            buttons.add(Buttons.declineDeleteButtons(lang(player)));

            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("explore.choices.vaults")
                                            .with("player", player.getRepresentation())
                                            .with("planet", Helper.getPlanetRepresentation(planetID, game)),
                                    Lang.of(game),
                                    game),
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
            String messageText = frontierExplored(player, game, tile, isSlashForce);
            resolveExplore(event, cardID, tile, null, messageText, player, game);

            if (player.hasTech("dslaner")) {
                player.setAtsCount(player.getAtsCount() + 1);
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("explore.choices.ats").with("player", player.getRepresentationNoPing()),
                                        Lang.of(game),
                                        game));
            }
            if (player.hasAbility("dark_matter_link")) {
                DeepAbilityHandler.offerDarkMatterLink(player, tile);
            }
            DeepUnitHandler.offerNullDeploy(game, player);
        } else {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), text(Msg.of("explore.frontier.noToken"), player, game));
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
            String messageText = frontierExplored(player, game, tile, false);
            resolveExplore(event, cardID, tile, null, messageText, player, game);

            if (player.hasTech("dslaner")) {
                player.setAtsCount(player.getAtsCount() + 1);
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("explore.choices.ats").with("player", player.getRepresentationNoPing()),
                                        Lang.of(game),
                                        game));
            }
        } else {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), text(Msg.of("explore.frontier.noToken"), player, game));
        }
    }

    private static String frontierExplored(Player player, Game game, Tile tile, boolean force) {
        return text(
                withPlayer(Msg.of("explore.frontier.explored"), player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("force", force ? "yes" : "no")
                        .with("frontier", raw(ExploreEmojis.Frontier))
                        .with("tile", raw(tile.getPosition())),
                player,
                game);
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
            MessageHelper.sendMessageToChannel(channel, text(Msg.of("explore.deckInfo.foggy"), game));
            return;
        }
        String emptyLine = text(Msg.of("explore.deckInfo.empty"), game) + "\n";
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

            String typeName = currentType.substring(0, 1).toUpperCase() + currentType.substring(1);
            info.append(text(
                            Msg.of("explore.deckInfo.deck")
                                    .with("type", raw(typeName))
                                    .with("count", raw(deckCount))
                                    .with("percent", raw(formatPercent.format(deckDrawChance))),
                            game))
                    .append('\n');
            info.append(listNames(
                            deck,
                            true,
                            fullText,
                            ExploreEmojis.getTraitEmoji(currentType).toString(),
                            emptyLine))
                    .append('\n');

            info.append(text(
                            Msg.of("explore.deckInfo.discards")
                                    .with("type", raw(typeName))
                                    .with("count", raw(discardCount)),
                            game))
                    .append('\n');
            info.append(listNames(
                    discard,
                    false,
                    fullText,
                    ExploreEmojis.getTraitEmoji(currentType).toString(),
                    emptyLine));

            if (types.indexOf(currentType) != types.size() - 1) {
                info.append("​"); // add a zero width space at the end to cement newlines between sets of explores
            }

            MessageHelper.sendMessageToChannel(channel, info.toString());
        }
    }

    private static String listNames(
            List<String> deck, boolean showPercents, boolean showFullText, String emoji, String emptyLine) {
        int deckCount = deck.size();
        double deckDrawChance = deckCount == 0 ? 0.0 : 1.0 / deckCount;
        NumberFormat formatPercent = NumberFormat.getPercentInstance();
        formatPercent.setMaximumFractionDigits(1);

        if (deck.isEmpty()) {
            return emptyLine;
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

    static Msg dmzYoted(Player owner, List<String> groundForces, List<String> structures) {
        String kind;
        if (structures.isEmpty()) {
            kind = "ground";
        } else if (groundForces.isEmpty()) {
            kind = "structures";
        } else {
            kind = "both";
        }
        return Msg.of("explore.dmz.yoted")
                .with("player", Arg.player(owner, PlayerForm.UNFOGGED))
                .with("kind", kind)
                .with("ground", raw(String.join("", groundForces)))
                .with("groundCount", Arg.count(groundForces.size()))
                .with("structures", raw(String.join("", structures)))
                .with("structureCount", Arg.count(structures.size()));
    }

    private static String hazardousResolve(Player player, Game game, String card, String planetID) {
        return text(
                withPlayer(Msg.of("explore.hazardous.resolve"), player, PlayerForm.REPRESENTATION)
                        .with("card", raw(card))
                        .with(
                                "units",
                                raw(ExploreHelper.getUnitListEmojisOnPlanetForHazardousExplorePurposes(
                                        game, player, planetID, lang(player)))),
                player,
                game);
    }

    private static String gainedTradeGoods(Player player, Game game, int count) {
        return text(
                Msg.of("explore.gainedTradeGoods")
                        .with("count", raw(count))
                        .with("tgEmoji", raw(MiscEmojis.getTGorNomadCoinEmoji(game)))
                        .with("change", raw(player.gainTG(count))),
                player,
                game);
    }

    private static String fragmentGained(
            Player player, Game game, ExploreEmojis fragment, boolean supermassive, boolean linkGet) {
        if (linkGet) {
            return fragment + "\n" + ExploreEmojis.LinkGet;
        }
        if (supermassive) {
            return player.getFactionEmojiOrColor() + " gained a supermassive " + fragment + " fragment.";
        }
        return text(
                Msg.of("explore.fragment.gained")
                        .with("faction", raw(player.getFactionEmojiOrColor()))
                        .with("fragment", raw(fragment)),
                player,
                game);
    }

    private static String preFabReadied(String planetName, Player player, Game game) {
        return text(
                Msg.of("explore.preFab.readied")
                        .with("planet", raw(Mapper.getPlanet(planetName).getName())),
                player,
                game);
    }

    static String articleKind(String cardID, String exploreName) {
        if ("Freelancers".equalsIgnoreCase(exploreName)
                || "Local Fabricators".equalsIgnoreCase(exploreName)
                || "mirage".equalsIgnoreCase(cardID)) {
            return "none";
        }
        if ("dmz".equalsIgnoreCase(cardID) || "toe".equalsIgnoreCase(cardID)) {
            return "the";
        }
        if ("ls".equalsIgnoreCase(cardID)) {
            return "some";
        }
        if ("aeiou".indexOf(exploreName.toLowerCase().charAt(0)) >= 0) {
            return "an";
        }
        return "a";
    }

    private static String englishArticle(String kind) {
        return switch (kind) {
            case "none" -> "";
            case "the" -> "the ";
            case "some" -> "some ";
            case "an" -> "an ";
            default -> "a ";
        };
    }

    static Msg foundMessage(String factionEmoji, String article, String card, @Nullable String planet) {
        return Msg.of("explore.found")
                .with("faction", raw(factionEmoji))
                .with("article", article)
                .with("card", raw(card))
                .with("where", planet == null ? "none" : "planet")
                .with("planet", raw(planet == null ? "" : planet));
    }

    private static Msg withPlayer(Msg msg, Player player, PlayerForm form) {
        return msg.with("player", Arg.player(player, form));
    }

    private static String text(Msg msg, Player player, Game game) {
        return TacticalMessages.render(msg, player, game);
    }

    private static String text(Msg msg, @Nullable Game game) {
        return Texts.getBean().render(msg, Lang.of(game), game);
    }

    private static SupportedLanguage lang(Player player) {
        return Lang.forCorrectChannel(player);
    }

    private static Arg.Value raw(Object value) {
        return Arg.raw(String.valueOf(value));
    }
}
