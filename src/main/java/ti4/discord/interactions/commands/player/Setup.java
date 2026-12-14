package ti4.discord.interactions.commands.player;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.AliasHandler;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.draft.PlayerSetupService;
import ti4.service.draft.PlayerSetupState;

class Setup extends GameStateSubcommand {

    Setup() {
        super(Constants.SETUP, "Player initialisation: Faction and Color", true, true);
        addOptions(new OptionData(OptionType.STRING, Constants.FACTION, "Faction Name")
                .setRequired(true)
                .setAutoComplete(true));
        addOptions(new OptionData(
                        OptionType.STRING,
                        Constants.HS_TILE_POSITION,
                        "Home system tile position (or equivalent e.g. Creuss Gate)")
                .setRequired(true)
                .setAutoComplete(true));
        addOptions(new OptionData(OptionType.STRING, Constants.COLOR, "Color of units").setAutoComplete(true));
        addOptions(new OptionData(OptionType.USER, Constants.PLAYER, "Player for which you set up faction"));
        addOptions(new OptionData(OptionType.BOOLEAN, Constants.SPEAKER, "True to set player as speaker."));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        String faction = event.getOption(Constants.FACTION, null, OptionMapping::getAsString);
        if (faction != null) {
            faction = StringUtils.substringBefore(faction.toLowerCase().replace("the ", ""), " ");
        }

        faction = AliasHandler.resolveFaction(faction);
        if (!Mapper.isValidFaction(faction)) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.setup.factionNotValidMostLikely")
                                            .with("faction", String.valueOf(faction)),
                                    Lang.of(game),
                                    game));
            return;
        }

        Player player = getPlayer();

        String eventColor = event.getOption(Constants.COLOR, OptionMapping::getAsString);
        String color = eventColor == null ? null : AliasHandler.resolveColor(eventColor.toLowerCase());
        if (color != null && !Mapper.isValidColor(color)) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.setup.colorNotValidOptions")
                                            .with("color", String.valueOf(color))
                                            .with("colors", String.valueOf(Mapper.getColors())),
                                    Lang.of(game),
                                    game));
            return;
        }

        // SPEAKER
        boolean setSpeaker = event.getOption(Constants.SPEAKER, Boolean.FALSE, OptionMapping::getAsBoolean);
        // Substring to grab "305" from "305 Moll Primus (Mentak)" autocomplete
        String positionHS = StringUtils.substringBefore(
                event.getOption(Constants.HS_TILE_POSITION, "", OptionMapping::getAsString), " ");
        PlayerSetupState setupState = new PlayerSetupState(color, faction, positionHS, setSpeaker);
        PlayerSetupService.setupPlayer(setupState, player, game, event);
    }
}
