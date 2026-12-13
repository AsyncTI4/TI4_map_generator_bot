package ti4.service.game;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.CryypterHelper;
import ti4.helpers.omega_phase.OmegaPhaseModStatusHelper;
import ti4.helpers.omega_phase.PriorityTrackHelper.PriorityTrackMode;
import ti4.helpers.omega_phase.VoiceOfTheCouncilHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.SourceEmojis;
import ti4.service.emoji.TI4Emoji;
import ti4.service.objectives.OPlusPlusCouncilService;

@UtilityClass
public class HomebrewService {

    public enum Homebrew {
        HB444("4/4/4", "4 secrets, 4 stage 1s, 4 stage 2s, 12 VP", null),
        HB456("4/5/6", "4 Secrets, 5 stage 1s, 6 stage2 (revealed 2 at a time), 14 VP", null),
        HBABSOLRELICSAGENDAS("Absol Relics/Agendas", "Use Absol Relics and Agendas", SourceEmojis.Absol),
        HBABSOLTECHSMECHS("Absol Techs/Mechs", "Use Absol Techs and Mechs", SourceEmojis.Absol),
        HBDSFACTIONS("DS Factions", "Discordant Stars Factions", SourceEmojis.DiscordantStars),
        HBBRFACTIONS("BR Factions", "Blue Reverie Factions", SourceEmojis.DiscordantStars),
        HBDSEXPLORES(
                "US Explores/Relics/ACs",
                "Uncharted Space Explores, Relics and Action Cards",
                SourceEmojis.UnchartedSpace),
        HBLOSTLEGACIESTILES("Lost Legacies Tiles", "Adds Lost Legacies tiles", SourceEmojis.Theodisi),
        HBREFRACTURE("Refracture", "Enable the Refracture expansion", null),
        HBACDECK2("AC2 Deck", "Action Cards Deck 2", SourceEmojis.ActionDeck2),
        HBREDTAPE("Red Tape", "Red Tape mode", null),
        HBIGNISAURORA("Ignis Aurora", "Ignis Aurora decks for SC/agendas/techs/events/relics", null),
        HBMONUMENTS(
                "Monuments+",
                "Faction monuments plus Monuments action cards, agendas, secret objectives, and strategy cards",
                SourceEmojis.Monuments),
        HBREMOVESFTT("No Supports", "Remove Support for the Thrones", null),
        HBHBSC("Homebrew SCs", "Indicate game uses homebrew Strategy Cards", CardEmojis.SCBackBlank),
        HBOMEGAPHASE("Omega Phase", "Enable Omega Phase homebrew mode", null),
        HBVOTC("Voices of the Council", "Voices of the Council mode", null),
        HBOPLUSPLUS("O++", "O++ objective pool, either drafted normally or via deal/purge/pool", null);

        public final String name;
        public final String description;
        public final TI4Emoji emoji;

        Homebrew(String name, String description, TI4Emoji emoji) {
            this.name = name;
            this.description = description;
            this.emoji = emoji;
        }
    }

    @ButtonHandler(value = "offerGameHomebrewButtons", save = false)
    public static void offerGameHomebrewButtons(MessageChannel channel, Game game) {
        List<Button> homebrewButtons = new ArrayList<>();
        homebrewButtons.add(Buttons.green("getHomebrewButtons", Msg.of("setup.homebrew.yes.button"), Lang.of(game)));
        homebrewButtons.add(Buttons.red("deleteButtons", Msg.of("setup.homebrew.no.button"), Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(
                channel, Msg.of("setup.homebrew.ask"), Lang.of(game), game, homebrewButtons);
    }

    @ButtonHandler(value = "getHomebrewButtons", save = false)
    public static void offerHomeBrewButtons(Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();

        StringBuilder sb =
                new StringBuilder(Texts.getBean().render(Msg.of("setup.homebrew.choose"), Lang.of(game), game));
        for (Homebrew hb : Homebrew.values()) {
            String key = "setup.homebrew." + hb.name();
            String name = Texts.getBean().render(Msg.of(key + ".button"), Lang.of(game), game);
            sb.append("**")
                    .append(name)
                    .append("**: ")
                    .append(Texts.getBean().render(Msg.of(key + ".description"), Lang.of(game), game))
                    .append('\n');
            buttons.add(Buttons.green("setupHomebrew_" + hb, name));
        }
        buttons.add(Buttons.red("setupHomebrewNone", Msg.of("setup.homebrew.reset.button"), Lang.of(game)));
        buttons.add(Buttons.doneDeleteButtons(Lang.of(game)));

        // ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), sb.toString(), buttons);
    }

    @ButtonHandler("setupHomebrewNone")
    public static void removeHomebrew(Game game, ButtonInteractionEvent event) {
        game.setHomebrew(false);
        game.setHomebrewSCMode(false);
        game.setRedTapeMode(false);
        game.setDiscordantStarsMode(false);
        game.setBlueReverieMode(false);
        game.setUnchartedSpaceStuff(false);
        game.setLostLegaciesTiles(false);
        game.setRefractureMode(false);
        game.setAbsolMode(false);
        game.setOmegaPhaseMode(false);
        game.setVotcMode(false);
        game.setMonumentsMode(false);
        game.setOplusplusRegularMode(false);
        game.setOplusplusCouncilMode(false);
        game.setStoredValue("homebrewMode", "");
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), Msg.of("setup.homebrew.result.reset"), game);
    }

    @ButtonHandler("setupHomebrew_")
    public static void setUpHomebrew(Game game, ButtonInteractionEvent event, String buttonID) {
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        Homebrew type = Homebrew.valueOf(buttonID.split("_")[1]);
        applyHomebrew(game, event, type);
    }

    /**
     * Core per-homebrew apply logic, split out so callers that manage their own message/button
     * lifecycle (e.g. the FoW setup wizard's toggle buttons) can reuse it without triggering this
     * button's own delete-the-clicked-button side effect.
     */
    public static void applyHomebrew(Game game, ButtonInteractionEvent event, Homebrew type) {
        game.setHomebrew(true);
        switch (type) {
            case HB444 -> {
                game.setMaxSOCountPerPlayer(4);
                game.setUpPeekableObjectives(4, 1);
                game.setUpPeekableObjectives(4, 2);
                game.setVp(12);
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(), Msg.of("setup.homebrew.result.four"), game);
            }
            case HB456 -> {
                game.setMaxSOCountPerPlayer(4);
                game.setUpPeekableObjectives(5, 1);
                game.setUpPeekableObjectives(6, 2);
                game.setVp(14);
                game.setStoredValue("homebrewMode", "456");
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(), Msg.of("setup.homebrew.result.six"), game);
            }
            case HBREMOVESFTT -> {
                for (Player p2 : game.getRealPlayers()) {
                    p2.removeOwnedPromissoryNoteByID(p2.getColor() + "_sftt");
                    p2.removePromissoryNote(p2.getColor() + "_sftt");
                }
                game.setStoredValue("removeSupports", "true");
            }
            case HBABSOLRELICSAGENDAS -> {
                game.setAbsolMode(true);
                game.validateAndSetAgendaDeck(event, Mapper.getDeck("agendas_absol"));
                if (game.isUnchartedSpaceStuff() && game.getRelicDeckID().contains("ds")) {
                    game.validateAndSetRelicDeck(Mapper.getDeck("relics_absol_ds"));
                } else {
                    game.validateAndSetRelicDeck(Mapper.getDeck("relics_absol"));
                }
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(), Msg.of("setup.homebrew.result.absol"), game);
            }
            case HBIGNISAURORA -> {
                game.validateAndSetAgendaDeck(event, Mapper.getDeck("agendas_baldrick"));
                game.validateAndSetRelicDeck(Mapper.getDeck("relics_baldrick"));
                game.setTechnologyDeckID("techs_baldrick");
                game.setStrategyCardSet("ignis_aurora");
                game.setEventDeckID("events_baldrick");
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(), Msg.of("setup.homebrew.result.ignis"), game);
            }
            case HBMONUMENTS -> {
                game.setMonumentsMode(true);
                MonumentsService.applyMonuments(game);
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(), Msg.of("setup.homebrew.result.monuments"), game);
            }
            case HBABSOLTECHSMECHS -> {
                game.setAbsolMode(true);
                if (game.isDiscordantStarsMode() || game.isUnchartedSpaceStuff()) {
                    game.setTechnologyDeckID("techs_ds_absol");
                } else {
                    game.setTechnologyDeckID("techs_absol");
                }
                game.swapInVariantUnits("absol");
                game.swapInVariantTechs();
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(), Msg.of("setup.homebrew.result.tech"), game);
            }
            case HBDSEXPLORES -> {
                game.setUnchartedSpaceStuff(true);
                game.validateAndSetExploreDeck(event, Mapper.getDeck("explores_DS"));
                game.validateAndSetActionCardDeck(event, Mapper.getDeck("action_cards_ds"));
                if (game.isAbsolMode()) {
                    if (game.getTechnologyDeckID().contains("absol")) {
                        game.setTechnologyDeckID("techs_ds_absol");
                    }
                    if (game.getRelicDeckID().contains("absol")) {
                        game.validateAndSetRelicDeck(Mapper.getDeck("relics_absol_ds"));
                    }

                } else {
                    game.validateAndSetRelicDeck(Mapper.getDeck("relics_ds"));
                    game.setTechnologyDeckID("techs_ds");
                }
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(), Msg.of("setup.homebrew.result.explores"), game);
            }
            case HBLOSTLEGACIESTILES -> {
                game.setLostLegaciesTiles(true);
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(), Msg.of("setup.homebrew.result.legacy"), game);
            }
            case HBREFRACTURE -> {
                game.setRefractureMode(true);
                var reference = Mapper.getGalacticEvent("refracture_reference");
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(), Msg.of("setup.homebrew.result.refracture"), game);
                if (reference != null) {
                    event.getMessageChannel()
                            .sendMessageEmbeds(reference.getRepresentationEmbed(true))
                            .queue();
                }
            }
            case HBACDECK2 -> {
                String acd2 = "action_deck_2";
                String suffix = game.isThundersEdge() && game.isProphecyOfKings()
                        ? "_pok_te"
                        : game.isThundersEdge() ? "_te" : game.isProphecyOfKings() ? "_pok" : "";
                game.validateAndSetActionCardDeck(event, Mapper.getDeck(acd2 + suffix));
                MessageHelper.sendMessageToChannel(event.getMessageChannel(), Msg.of("setup.homebrew.result.ac"), game);
            }
            case HBDSFACTIONS -> {
                game.setDiscordantStarsMode(true);
                if (game.getTechnologyDeckID().contains("absol")) {
                    game.setTechnologyDeckID("techs_ds_absol");
                } else {
                    game.setTechnologyDeckID("techs_ds");
                }
                MessageHelper.sendMessageToChannel(event.getMessageChannel(), Msg.of("setup.homebrew.result.ds"), game);
            }
            case HBBRFACTIONS -> {
                game.setBlueReverieMode(true);
                MessageHelper.sendMessageToChannel(event.getMessageChannel(), Msg.of("setup.homebrew.result.br"), game);
            }
            case HBHBSC -> {
                game.setHomebrewSCMode(true);
                MessageHelper.sendMessageToChannel(event.getMessageChannel(), Msg.of("setup.homebrew.result.sc"), game);
            }
            case HBREDTAPE -> {
                game.setRedTapeMode(true);
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(), Msg.of("setup.homebrew.result.tape"), game);
            }
            case HBOMEGAPHASE -> {
                if (game.getRevealedPublicObjectives().size() > 1) {
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(), Msg.of("setup.homebrew.result.omega"), game);
                    return;
                }
                game.setOmegaPhaseMode(true);
                game.validateAndSetPublicObjectivesStage1Deck(
                        event, Mapper.getDeck("public_stage_1_objectives_omegaphase"));
                game.setUpPeekableObjectives(9, 1);
                game.shuffleInBottomObjective(Constants.IMPERIUM_REX_ID, 5, 1);
                game.setUpPeekableObjectives(0, 2);
                game.validateAndSetPublicObjectivesStage2Deck(
                        event, Mapper.getDeck("public_stage_2_objectives_omegaphase"));
                game.setPriorityTrackMode(PriorityTrackMode.FULL);
                // Temporary measure: Remove incompatible components
                game.removeACFromGame("hack");
                game.removeAgendaFromGame("incentive");
                // end

                VoiceOfTheCouncilHelper.ResetVoiceOfTheCouncil(game);
                OmegaPhaseModStatusHelper.PrintGreeting(game);
            }
            case HBVOTC -> CryypterHelper.votcSetup(game, event);
            case HBOPLUSPLUS -> {
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.green(
                        "oplusplusSetup_regular", Msg.of("setup.homebrew.regular.button"), Lang.of(game)));
                buttons.add(Buttons.green(
                        "oplusplusSetup_council", Msg.of("setup.homebrew.council.button"), Lang.of(game)));
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getMessageChannel(), Msg.of("setup.homebrew.pool"), game, buttons);
            }
        }
    }

    @ButtonHandler("oplusplusSetup_")
    public static void setUpOPlusPlus(Game game, ButtonInteractionEvent event, String buttonID) {
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        String choice = buttonID.split("_")[1];
        if (game.getRevealedPublicObjectives().size() > 1) {
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), Msg.of("setup.homebrew.result.late"), game);
            return;
        }
        if ("regular".equalsIgnoreCase(choice)) {
            game.setOplusplusRegularMode(true);
            game.validateAndSetPublicObjectivesStage1Deck(event, Mapper.getDeck("public_stage_1_objectives_oplusplus"));
            game.validateAndSetPublicObjectivesStage2Deck(event, Mapper.getDeck("public_stage_2_objectives_oplusplus"));
            game.validateAndSetSecretObjectiveDeck(event, Mapper.getDeck("secret_objectives_oplusplus"));
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), Msg.of("setup.homebrew.result.normal"), game);
        } else if ("council".equalsIgnoreCase(choice)) {
            game.setOplusplusCouncilMode(true);
            game.validateAndSetPublicObjectivesStage1Deck(event, Mapper.getDeck("public_stage_1_objectives_oplusplus"));
            game.validateAndSetPublicObjectivesStage2Deck(event, Mapper.getDeck("public_stage_2_objectives_oplusplus"));
            game.validateAndSetSecretObjectiveDeck(event, Mapper.getDeck("secret_objectives_oplusplus"));
            OPlusPlusCouncilService.start(game, event);
        }
    }
}
