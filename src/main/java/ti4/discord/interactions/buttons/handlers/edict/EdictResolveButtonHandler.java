package ti4.discord.interactions.buttons.handlers.edict;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.edict.resolver.EdictResolver;
import ti4.discord.interactions.buttons.handlers.edict.resolver.TfArbitrateResolver;
import ti4.discord.interactions.buttons.handlers.edict.resolver.TfAriseResolver;
import ti4.discord.interactions.buttons.handlers.edict.resolver.TfArtificeResolver;
import ti4.discord.interactions.buttons.handlers.edict.resolver.TfBlessResolver;
import ti4.discord.interactions.buttons.handlers.edict.resolver.TfCensureResolver;
import ti4.discord.interactions.buttons.handlers.edict.resolver.TfConveneResolver;
import ti4.discord.interactions.buttons.handlers.edict.resolver.TfExecuteResolver;
import ti4.discord.interactions.buttons.handlers.edict.resolver.TfForetellResolver;
import ti4.discord.interactions.buttons.handlers.edict.resolver.TfLegacyOfIxthResolver;
import ti4.discord.interactions.buttons.handlers.edict.resolver.TfSpliceResolver;
import ti4.discord.interactions.buttons.handlers.edict.resolver.TkCatalyzeResolver;
import ti4.discord.interactions.buttons.handlers.edict.resolver.TkEndorseResolver;
import ti4.discord.interactions.buttons.handlers.edict.resolver.TkEnfiladeResolver;
import ti4.discord.interactions.buttons.handlers.edict.resolver.TkSanctuaryResolver;
import ti4.discord.interactions.buttons.handlers.edict.resolver.TkSpoilResolver;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.FoWHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.AgendaModel;
import ti4.model.Mapper;
import ti4.service.breakthrough.ValefarZService;

@UtilityClass
public class EdictResolveButtonHandler {
    private static final Map<String, EdictResolver> EDICT_HANDLERS = new LinkedHashMap<>();

    public Player getEdictResolver(Game game) {
        String edict = game.getStoredValue("currentEdict");
        return game.getPlayerFromColorOrFaction(game.getStoredValue("edictResolver-" + edict));
    }

    public boolean isEdictResolver(Player player) {
        Game game = player.getGame();
        String edict = game.getStoredValue("currentEdict");
        return game.getStoredValue("edictResolver-" + edict).equals(player.getFaction());
    }

    static {
        List<EdictResolver> resolvers = List.of(
                // Twilight's Fall
                new TfArbitrateResolver(), //
                new TfAriseResolver(), //
                new TfArtificeResolver(), //
                new TfBlessResolver(), //
                new TfCensureResolver(), //
                new TfConveneResolver(), //
                new TfExecuteResolver(), //
                new TfForetellResolver(), //
                new TfLegacyOfIxthResolver(), //
                new TfSpliceResolver(), //

                // Twilight Kart
                new TkCatalyzeResolver(), //
                new TkEndorseResolver(),
                new TkEnfiladeResolver(), //
                new TkSanctuaryResolver(), //
                new TkSpoilResolver()); //
        resolvers.forEach(handler -> EDICT_HANDLERS.put(handler.getEdict(), handler));
    }

    @ButtonHandler("resolveEdict_")
    private void resolveEdict(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String edict = buttonID.replace("resolveEdict_", "").replace("_orangetf", "");

        game.removeStoredValue("convenePlayers");
        game.setStoredValue("currentEdict", edict);
        game.setStoredValue("edictResolver-" + edict, player.getFaction());
        AgendaModel model = Mapper.getAgenda(edict);

        boolean isOrangeBonusResolution = buttonID.contains("orangetf");
        String fogPhrase = !isOrangeBonusResolution && player.isTyrant()
                ? Texts.getBean().render(Msg.of("agenda.edict.tyrant"), Lang.of(game), game)
                : Texts.getBean().render(Msg.of("agenda.edict.someone"), Lang.of(game), game);
        String resolverRep = FoWHelper.actorOrAnon(game, player, fogPhrase);
        String message = Texts.getBean()
                .render(
                        Msg.of("agenda.edict.resolving")
                                .with("player", resolverRep)
                                .with("edict", model.getName()),
                        Lang.of(game),
                        game);
        MessageHelper.sendMessageToChannelWithEmbed(
                game.getMainGameChannel(), message, model.getRepresentationEmbed(Lang.of(game)));

        EdictResolver handler = EDICT_HANDLERS.get(edict.toLowerCase());
        if (handler != null) {
            handler.handle(event, game, player);
        }
        ButtonHelper.deleteAllButtons(event);

        if (!game.getPhaseOfGame().contains("action")) {
            boolean orangeResolving = false;
            List<String> removeFromRemaining = new ArrayList<>();
            if (!buttonID.contains("orangetf")) {
                List<Player> airoShirRexPlayers = ValefarZService.getAllPlayersWithFlagships(game, "orangetf_flagship");
                for (Player aur : airoShirRexPlayers) {
                    if (ButtonHelper.getNumberOfUnitsOnTheBoard(game, aur, "flagship", false) < 1) {
                        continue;
                    }

                    orangeResolving = true;
                    String msg = Texts.getBean()
                            .render(
                                    Msg.of("agenda.edict.flagship").with("player", aur.getRepresentation()),
                                    Lang.of(game),
                                    game);

                    List<String> edicts = EdictPhaseHandler.getEdictDeck(game);
                    removeFromRemaining.forEach(edicts::remove);

                    String orangeEdict = edicts.getFirst();
                    AgendaModel edictModel = Mapper.getAgenda(orangeEdict);
                    String id = aur.factionButtonChecker() + "resolveEdict_" + orangeEdict + "_orangetf";
                    Button resolve = Buttons.green(id, Msg.of("agenda.edict.extra.button"), Lang.of(game));

                    MessageHelper.sendMessageToChannelWithButton(aur.getCorrectChannel(), msg, resolve);
                    if ("Law".equals(edictModel.getType())) {
                        removeFromRemaining.add(orangeEdict);
                    }
                }
            }
            if (!orangeResolving) {
                String msg2 = Texts.getBean()
                        .render(
                                Msg.of("agenda.edict.proceed").with("player", player.getRepresentation()),
                                Lang.of(game),
                                game);
                Button proceed =
                        Buttons.green("proceed_to_strategy", Msg.of("agenda.edict.proceed.button"), Lang.of(game));
                MessageHelper.sendMessageToChannelWithButton(event.getChannel(), msg2, proceed);
            } else if (game.isFowMode()) {
                MessageHelper.sendMessageToChannel(
                        game.getMainGameChannel(),
                        Texts.getBean().render(Msg.of("agenda.edict.second"), Lang.of(game), game));
            }
        }
    }
}
