package ti4.discord.interactions.buttons.handlers.galacticevent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.commands.special.SetupNeutralPlayer;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.GalacticEventModel;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;
import ti4.service.objectives.CustomObjective;
import ti4.service.option.PlayersChoiceEventService;
import ti4.service.option.TEOptionService;

@UtilityClass
class GalacticEventButtonHandler {

    static final Map<String, String> EVENT_ID_BY_MODE = Map.ofEntries(
            Map.entry("adventofthewarsun", "advent_war_sun"),
            Map.entry("ageofcommerce", "age_commerce"),
            Map.entry("ageofexploration", "age_exploration"),
            Map.entry("ageoffighters", "age_fighters"),
            Map.entry("artificialgods", "age_of_articial_gods"),
            Map.entry("callofthevoid", "call_of_the_void"),
            Map.entry("civilizedsociety", "civilized_society"),
            Map.entry("conventions", "cowabunga"),
            Map.entry("cosmic", "cosmic_phenomenae"),
            Map.entry("cosmicconvergence", "cosmic_convergence"),
            Map.entry("culturalexchangeprogram", "cultural_exchange"),
            Map.entry("dangerouswilds", "dangerous_wilds"),
            Map.entry("hiddenagenda", "hidden_agenda"),
            Map.entry("mercenariesforhire", "mercenaries"),
            Map.entry("monument", "monuments_ages"),
            Map.entry("rapidmobilization", "mobilization"),
            Map.entry("stellaratomics", "stellar_atomics"),
            Map.entry("totalwar", "total_war"),
            Map.entry("weirdwormholes", "weird_wormholes"),
            Map.entry("wildgalaxy", "wild_wild_galaxy"),
            Map.entry("zealousorthodoxy", "zealous_orthodoxy"));

    @ButtonHandler("enableDaneMode_")
    public static void enableGalacticEvent(ButtonInteractionEvent event, String buttonID, Game game) {
        String mode = buttonID.split("_")[1];
        boolean enable = "enable".equalsIgnoreCase(buttonID.split("_")[2]);
        Msg message = null;
        if ("hiddenagenda".equalsIgnoreCase(mode)) {
            game.setHiddenAgendaMode(enable);
            message = Msg.of("setup.events.hiddenAgenda.result");
        }
        if ("minorFactions".equalsIgnoreCase(mode)) {
            game.setMinorFactionsMode(enable);
            message = Msg.of("setup.events.minorFactions.result");
            if (enable) {
                List<Button> mfButtons = new ArrayList<>();
                mfButtons.add(Buttons.blue(
                        "addMinorFactionsInfantry", Msg.of("setup.events.infantry.button"), Lang.of(game)));
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(), Msg.of("setup.events.infantry"), game, mfButtons);
            }
        }
        if ("ageOfExploration".equalsIgnoreCase(mode)) {
            game.setAgeOfExplorationMode(enable);
            message = Msg.of("setup.events.ageOfExploration.result");
        }
        if ("ageOfCommerce".equalsIgnoreCase(mode)) {
            game.setAgeOfCommerceMode(enable);
            message = Msg.of("setup.events.ageOfCommerce.result");
        }
        if ("artificialGods".equalsIgnoreCase(mode)) {
            game.setArtificialGodsMode(enable);
            message = Msg.of("setup.events.artificialGods.result");
        }
        if ("totalWar".equalsIgnoreCase(mode)) {
            game.setTotalWarMode(enable);
            message = Msg.of("setup.events.totalWar.result");
        }
        if ("DangerousWilds".equalsIgnoreCase(mode)) {
            game.setDangerousWildsMode(enable);
            message = Msg.of("setup.events.dangerousWilds.result");
        }
        if ("CivilizedSociety".equalsIgnoreCase(mode)) {
            game.setCivilizedSocietyMode(enable);
            message = Msg.of("setup.events.civilizedSociety.result");
        }
        if ("ZealousOrthodoxy".equalsIgnoreCase(mode)) {
            game.setZealousOrthodoxyMode(enable);
            message = Msg.of("setup.events.zealousOrthodoxy.result");
        }
        if ("AdventOfTheWarsun".equalsIgnoreCase(mode)) {
            game.setAdventOfTheWarsunMode(enable);
            message = Msg.of("setup.events.adventOfTheWarsun.result");
        }
        if ("MercenariesForHire".equalsIgnoreCase(mode)) {
            game.setMercenariesForHireMode(enable);
            message = Msg.of("setup.events.mercenariesForHire.result");
        }
        if ("CulturalExchangeProgram".equalsIgnoreCase(mode)) {
            game.setCulturalExchangeProgramMode(enable);
            message = Msg.of("setup.events.culturalExchangeProgram.result");
        }
        if ("Conventions".equalsIgnoreCase(mode)) {
            game.setConventionsOfWarAbandonedMode(enable);
            message = Msg.of("setup.events.conventions.result");
        }
        if ("Cosmic".equalsIgnoreCase(mode)) {
            game.setCosmicPhenomenaeMode(enable);
            message = Msg.of("setup.events.cosmic.result");
        }
        if ("WildGalaxy".equalsIgnoreCase(mode)) {
            game.setWildWildGalaxyMode(enable);
            message = Msg.of("setup.events.wildGalaxy.result");
        }
        if ("WeirdWormholes".equalsIgnoreCase(mode)) {
            game.setWeirdWormholesMode(enable);
            message = Msg.of("setup.events.weirdWormholes.result");
        }
        if ("CosmicConvergence".equalsIgnoreCase(mode)) {
            game.setCosmicConvergenceMode(enable);
            message = Msg.of("setup.events.cosmicConvergence.result");
        }
        if ("CallOfTheVoid".equalsIgnoreCase(mode)) {
            game.setCallOfTheVoidMode(enable);
            message = Msg.of("setup.events.callOfTheVoid.result");
        }
        if ("Monument".equalsIgnoreCase(mode)) {
            game.setMonumentToTheAgesMode(enable);
            message = Msg.of("setup.events.monument.result");
            if (enable) {
                Player neutral = game.getPlayerFromColorOrFaction("neutral");
                if (neutral == null) {
                    String color = SetupNeutralPlayer.pickNeutralColor(game);
                    game.setupNeutralPlayer(color);
                }
            }
        }
        if ("RapidMobilization".equalsIgnoreCase(mode)) {
            game.setRapidMobilizationMode(enable);
            message = Msg.of("setup.events.rapidMobilization.result");
        }
        if ("AgeOfFighters".equalsIgnoreCase(mode)) {
            game.setAgeOfFightersMode(enable);
            message = Msg.of("setup.events.ageOfFighters.result");
            if (enable) {
                for (Player player : game.getRealPlayers()) {
                    String tech = "ff2";
                    for (String factionTech : player.getNotResearchedFactionTechs()) {
                        TechnologyModel fTech = Mapper.getTech(factionTech);
                        if (fTech != null
                                && !fTech.getAlias()
                                        .equalsIgnoreCase(Mapper.getTech(tech).getAlias())
                                && fTech.isUnitUpgrade()
                                && fTech.getBaseUpgrade()
                                        .orElse("bleh")
                                        .equalsIgnoreCase(Mapper.getTech(tech).getAlias())) {
                            tech = fTech.getAlias();
                            break;
                        }
                    }
                    player.addTech(tech);
                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            Msg.of("setup.events.fightersTech")
                                    .withPlayer(player, PlayerForm.REPRESENTATION)
                                    .with("tech", Mapper.getTech(tech).getNameRepresentation()),
                            game);
                }
            }
        }
        if ("StellarAtomics".equalsIgnoreCase(mode)) {
            game.setStellarAtomicsMode(enable);
            if (enable) {
                int poIndex = game.addCustomPO(CustomObjective.STELLAR_ATOMICS, 0);
                for (Player playerWL : game.getRealPlayers()) {
                    game.scorePublicObjective(playerWL.getUserID(), poIndex);
                }
            }
            message = Msg.of("setup.events.stellarAtomics.result");
        }
        if ("PlayersChoice".equalsIgnoreCase(mode)) {
            message = Msg.of("setup.events.playersChoice.result");
            if (enable) {
                game.setPlayersChoiceMode(true);
            } else {
                PlayersChoiceEventService.disable(game);
            }
        }
        if (message == null) return;
        String result = message.with("state", enable ? "on" : "off").build(game);
        MessageHelper.sendMessageToChannel(
                event.getChannel(), enable ? result + flavorQuote(mode, Lang.of(game)) : result);
        if ("PlayersChoice".equalsIgnoreCase(mode) && enable) PlayersChoiceEventService.offerPicks(game);
        List<Button> buttons = TEOptionService.getGalacticEventButtons(game);
        event.getMessage()
                .editMessage(event.getMessage().getContentRaw())
                .setComponents(ButtonHelper.turnButtonListIntoActionRowList(buttons))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    static String flavorQuote(String mode, SupportedLanguage language) {
        GalacticEventModel galacticEvent =
                Mapper.getGalacticEvent(EVENT_ID_BY_MODE.getOrDefault(mode.toLowerCase(), ""));
        return galacticEvent == null ? "" : galacticEvent.flavorQuote(language);
    }
}
