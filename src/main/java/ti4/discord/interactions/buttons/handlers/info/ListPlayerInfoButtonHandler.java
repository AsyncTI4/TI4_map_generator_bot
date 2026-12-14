package ti4.discord.interactions.buttons.handlers.info;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.arvaxi.ArvaxiBreakthroughHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.helpers.Helper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.BreakthroughModel;
import ti4.model.Mapper;
import ti4.service.franken.FrankenAlternateTextService;
import ti4.service.info.FactionComponentsService;
import ti4.service.info.ListPlayerInfoService;
import ti4.service.info.UnitInfoService;
import ti4.service.player.PlayerStatsService;

@UtilityClass
class ListPlayerInfoButtonHandler {

    @ButtonHandler(value = "gameInfoButtons", save = false)
    public static void offerInfoButtons(ButtonInteractionEvent event, Game game) {
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Texts.getBean().render(Msg.of("cardsinfo.categories.prompt"), Lang.of(game), game),
                infoButtons(game));
    }

    static List<Button> infoButtons(Game game) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(
                "offerInfoButtonStep2_allFaction", Msg.of("cardsinfo.categories.all.button"), Lang.of(game)));
        if (canShowFactionComponents(game)) {
            buttons.add(Buttons.green(
                    "offerInfoButtonStep2_components",
                    Msg.of("cardsinfo.categories.components.button"),
                    Lang.of(game)));
        }
        buttons.add(Buttons.green(
                "offerInfoButtonStep2_objective", Msg.of("cardsinfo.categories.objectives.button"), Lang.of(game)));
        buttons.add(Buttons.green(
                "offerInfoButtonStep2_abilities", Msg.of("cardsinfo.categories.abilities.button"), Lang.of(game)));
        buttons.add(Buttons.green(
                "offerInfoButtonStep2_stats", Msg.of("cardsinfo.categories.stats.button"), Lang.of(game)));
        buttons.add(Buttons.green(
                "offerInfoButtonStep2_agent", Msg.of("cardsinfo.categories.agent.button"), Lang.of(game)));
        buttons.add(Buttons.green(
                "offerInfoButtonStep2_commander", Msg.of("cardsinfo.categories.commander.button"), Lang.of(game)));
        buttons.add(
                Buttons.green("offerInfoButtonStep2_hero", Msg.of("cardsinfo.categories.hero.button"), Lang.of(game)));
        buttons.add(Buttons.green(
                "offerInfoButtonStep2_breakthrough",
                Msg.of("cardsinfo.categories.breakthrough.button"),
                Lang.of(game)));
        buttons.add(Buttons.green(
                "offerInfoButtonStep2_relic", Msg.of("cardsinfo.categories.relic.button"), Lang.of(game)));
        buttons.add(Buttons.green(
                "offerInfoButtonStep2_planet", Msg.of("cardsinfo.categories.planet.button"), Lang.of(game)));
        buttons.add(Buttons.green(
                "offerInfoButtonStep2_units", Msg.of("cardsinfo.categories.units.button"), Lang.of(game)));
        buttons.add(
                Buttons.green("offerInfoButtonStep2_pn", Msg.of("cardsinfo.categories.note.button"), Lang.of(game)));
        buttons.add(
                Buttons.green("offerInfoButtonStep2_tech", Msg.of("cardsinfo.categories.tech.button"), Lang.of(game)));
        buttons.add(Buttons.green(
                "offerInfoButtonStep2_ftech", Msg.of("cardsinfo.categories.factionTech.button"), Lang.of(game)));
        buttons.add(Buttons.refreshInfo(Lang.of(game)));
        return buttons;
    }

    @ButtonHandler(value = "offerInfoButtonStep2_", save = false)
    public static void resolveOfferInfoButtonStep2(ButtonInteractionEvent event, String buttonID, Game game) {
        String category = buttonID.split("_")[1];
        List<Button> buttons = new ArrayList<>();
        String msg = "";
        if ("objective".equalsIgnoreCase(category)) {
            buttons.add(Buttons.green("showObjInfo_both", Msg.of("cardsinfo.categories.inGame.button"), Lang.of(game)));
            buttons.add(Buttons.blue("showObjInfo_1", Msg.of("cardsinfo.categories.first.button"), Lang.of(game)));
            buttons.add(Buttons.blue("showObjInfo_2", Msg.of("cardsinfo.categories.second.button"), Lang.of(game)));
        } else {
            for (Player p2 : game.getRealPlayers()) {
                Button button = Buttons.gray(
                        "offerInfoButtonStep3_" + category + "_" + p2.getFaction(),
                        p2.getFactionModel().getShortName());
                String factionEmojiString = p2.getFactionEmoji();
                button = button.withEmoji(Emoji.fromFormatted(factionEmojiString));
                buttons.add(button);
            }
            buttons.add(Buttons.green(
                    "offerInfoButtonStep3_" + category + "_all",
                    Msg.of("cardsinfo.categories.factions.button"),
                    Lang.of(game)));
        }
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), msg, buttons);
    }

    @ButtonHandler(value = "offerInfoButtonStep3_", save = false)
    public static void resolveOfferInfoButtonStep3(
            ButtonInteractionEvent event, String buttonID, Game game, Player player) {
        String category = buttonID.split("_")[1];
        String faction = buttonID.split("_")[2];
        if ("components".equals(category)) {
            sendFactionComponents(game, player, faction);
            event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
            return;
        }
        SupportedLanguage language = Lang.of(player);
        List<MessageEmbed> messageEmbeds = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        for (Player p2 : game.getRealPlayers()) {
            if (!"all".equals(faction) && !faction.equalsIgnoreCase(p2.getFaction())) {
                continue;
            }
            switch (category) {
                case "allFaction" -> {
                    sb.append(PlayerStatsService.getPlayersCurrentStatsText(p2, game));
                    for (String ability : p2.getAbilities()) {
                        messageEmbeds.add(FrankenAlternateTextService.getAbilityEmbed(
                                game, Mapper.getAbility(ability), language));
                    }
                    for (Leader lead : p2.getLeadersIncludingPurged()) {
                        messageEmbeds.add(FrankenAlternateTextService.getLeaderEmbed(
                                game,
                                lead.getLeaderModel().get(),
                                true,
                                true,
                                true,
                                true,
                                game.isTwilightsFallMode(),
                                language));
                    }
                    for (String tech : p2.getFactionTechs()) {
                        messageEmbeds.add(FrankenAlternateTextService.getTechnologyEmbed(
                                game, Mapper.getTech(tech), false, false, language));
                    }
                    for (String unit : p2.getUnitsOwned()) {
                        if (unit.contains("_") || unit.contains("tf-") || unit.contains("tk-")) {
                            messageEmbeds.add(FrankenAlternateTextService.getUnitEmbed(
                                    game, Mapper.getUnit(unit), false, language));
                        }
                    }
                    for (String relic : p2.getRelics()) {
                        messageEmbeds.add(Mapper.getRelic(relic).getRepresentationEmbed());
                    }
                    for (String planet : p2.getPlanets()) {
                        sb.append(Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence(planet, game))
                                .append('\n');
                    }
                    for (String tech : p2.getTechs()) {
                        messageEmbeds.add(FrankenAlternateTextService.getTechnologyEmbed(
                                game, Mapper.getTech(tech), false, false, language));
                    }
                    for (String pn : p2.getPromissoryNotesOwned()) {
                        if (!pn.contains(p2.getColor() + "_")) {
                            messageEmbeds.add(FrankenAlternateTextService.getPromissoryNoteEmbed(
                                    game, Mapper.getPromissoryNote(pn), false, false, false));
                        }
                    }
                    messageEmbeds.addAll(breakthroughEmbeds(game, p2, language));
                }
                case "abilities" -> {
                    for (String ability : p2.getAbilities()) {
                        messageEmbeds.add(FrankenAlternateTextService.getAbilityEmbed(
                                game, Mapper.getAbility(ability), language));
                    }
                }
                case "stats" -> sb.append(PlayerStatsService.getPlayersCurrentStatsText(p2, game));
                case "relic" -> {
                    for (String relic : p2.getRelics()) {
                        messageEmbeds.add(Mapper.getRelic(relic).getRepresentationEmbed());
                    }
                }
                case "ftech" -> {
                    for (String tech : p2.getFactionTechs()) {
                        messageEmbeds.add(FrankenAlternateTextService.getTechnologyEmbed(
                                game, Mapper.getTech(tech), false, false, language));
                    }
                }
                case "breakthrough" -> messageEmbeds.addAll(breakthroughEmbeds(game, p2, language));
                case "tech" -> {
                    for (String tech : p2.getTechs()) {
                        messageEmbeds.add(FrankenAlternateTextService.getTechnologyEmbed(
                                game, Mapper.getTech(tech), false, false, language));
                    }
                }
                case "planet" -> {
                    for (String planet : p2.getPlanets()) {
                        sb.append(Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence(planet, game))
                                .append('\n');
                    }
                }
                case "pn" -> {
                    for (String pn : p2.getPromissoryNotesOwned()) {
                        if (!pn.contains(p2.getColor() + "_")) {
                            messageEmbeds.add(FrankenAlternateTextService.getPromissoryNoteEmbed(
                                    game, Mapper.getPromissoryNote(pn), false, false, false));
                        }
                    }
                }
                case "agent", "commander", "hero" -> {
                    for (Leader lead : p2.getLeadersIncludingPurged()) {
                        if (lead.getId().contains(category)) {
                            messageEmbeds.add(FrankenAlternateTextService.getLeaderEmbed(
                                    game,
                                    lead.getLeaderModel().get(),
                                    true,
                                    true,
                                    true,
                                    true,
                                    game.isTwilightsFallMode(),
                                    language));
                        }
                    }
                }
                case "units" -> messageEmbeds.addAll(UnitInfoService.getUnitMessageEmbeds(p2, false, language));
            }
        }

        MessageHelper.sendMessageToChannelWithEmbeds(player.getCardsInfoThread(), sb.toString(), messageEmbeds);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static List<MessageEmbed> breakthroughEmbeds(Game game, Player player, SupportedLanguage language) {
        List<MessageEmbed> embeds = new ArrayList<>();
        for (BreakthroughModel bt : player.getBreakthroughModels()) {
            embeds.addAll(bt.withLinkedUnitEmbed(
                    FrankenAlternateTextService.getBreakthroughEmbed(game, bt, false, language), false, language));
            if ("arvaxibt".equals(bt.getAlias())) {
                embeds.add(ArvaxiBreakthroughHandler.mobilizationEngineEmbed(game));
            }
        }
        return embeds;
    }

    private static boolean canShowFactionComponents(Game game) {
        return game == null || (!game.isFrankenGame() && !game.isTwilightsFallMode());
    }

    private static void sendFactionComponents(Game game, Player player, String faction) {
        for (Player p2 : game.getRealPlayers()) {
            if ("all".equals(faction) || faction.equalsIgnoreCase(p2.getFaction())) {
                FactionComponentsService.sendFactionComponents(
                        player.getCardsInfoThread(), p2.getFaction(), game.isMonumentsMode());
            }
        }
    }

    @ButtonHandler(value = "showObjInfo_", save = false)
    public static void showObjInfo(ButtonInteractionEvent event, String buttonID, Game game) {
        String extent = buttonID.split("_")[1];
        if ("both".equalsIgnoreCase(extent)) {
            ListPlayerInfoService.displayerScoringProgression(game, true, event.getMessageChannel(), "both");
        } else {
            ListPlayerInfoService.displayerScoringProgression(game, false, event.getMessageChannel(), extent);
            event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }
}
