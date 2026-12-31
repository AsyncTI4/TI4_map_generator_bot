package ti4.discord.interactions.buttons.handlers.galacticevent;

import java.util.List;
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
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;
import ti4.service.objectives.CustomObjective;
import ti4.service.option.GalacticEventToggle;
import ti4.service.option.PlayersChoiceEventService;
import ti4.service.option.TEOptionService;

@UtilityClass
class GalacticEventButtonHandler {

    @ButtonHandler("enableDaneMode_")
    public static void enableGalacticEvent(ButtonInteractionEvent event, String buttonID, Game game) {
        String[] parts = buttonID.split("_");
        GalacticEventToggle toggle = GalacticEventToggle.fromMode(parts[1]).orElse(null);
        if (toggle == null) return;
        boolean enable = "enable".equalsIgnoreCase(parts[2]);

        toggle.set(game, enable);
        if (enable) applySetupEffects(event, toggle, game);
        MessageHelper.sendMessageToChannel(event.getChannel(), toggle.resultText(game, enable));
        if (enable && toggle == GalacticEventToggle.PLAYERS_CHOICE) PlayersChoiceEventService.offerPicks(game);

        List<Button> buttons = TEOptionService.getGalacticEventButtons(game);
        event.getMessage()
                .editMessage(event.getMessage().getContentRaw())
                .setComponents(ButtonHelper.turnButtonListIntoActionRowList(buttons))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static void applySetupEffects(ButtonInteractionEvent event, GalacticEventToggle toggle, Game game) {
        switch (toggle) {
            case MINOR_FACTIONS -> offerMinorFactionsInfantry(event, game);
            case MONUMENTS_TO_THE_AGES -> addMissingNeutralPlayer(game);
            case AGE_OF_FIGHTERS -> giveFighterUpgrades(game);
            case STELLAR_ATOMICS -> placeStellarAtomicsControlTokens(game);
            default -> {}
        }
    }

    private static void offerMinorFactionsInfantry(ButtonInteractionEvent event, Game game) {
        List<Button> buttons = List.of(
                Buttons.blue("addMinorFactionsInfantry", Msg.of("setup.events.infantry.button"), Lang.of(game)));
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), Msg.of("setup.events.infantry"), game, buttons);
    }

    private static void addMissingNeutralPlayer(Game game) {
        if (game.getPlayerFromColorOrFaction("neutral") == null) {
            game.setupNeutralPlayer(SetupNeutralPlayer.pickNeutralColor(game));
        }
    }

    private static void giveFighterUpgrades(Game game) {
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
                            .withPlayer(player)
                            .with("tech", Mapper.getTech(tech).getNameRepresentation(Lang.of(game))),
                    game);
        }
    }

    private static void placeStellarAtomicsControlTokens(Game game) {
        int poIndex = game.addCustomPO(CustomObjective.STELLAR_ATOMICS, 0);
        for (Player player : game.getRealPlayers()) {
            game.scorePublicObjective(player.getUserID(), poIndex);
        }
    }
}
