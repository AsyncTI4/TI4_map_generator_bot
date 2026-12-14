package ti4.discord.interactions.commands.map;

import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;

public class SetMapTemplate extends GameStateSubcommand {

    public SetMapTemplate() {
        super("set_map_template", "Set the template for the map.", true, false);
        addOption(OptionType.STRING, Constants.MAP_TEMPLATE, "Template for the map.", true, true);
        addOption(
                OptionType.BOOLEAN,
                "transform",
                "True to attempt to transform the current map to the new map template.");
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        String mapTemplate = event.getOption(Constants.MAP_TEMPLATE, null, OptionMapping::getAsString);
        boolean transform = event.getOption("transform", Boolean.FALSE, OptionMapping::getAsBoolean);
        setMapTemplate(event, mapTemplate, transform, getGame());
    }

    private static void setMapTemplate(
            GenericInteractionCreateEvent event, String mapTemplate, boolean transform, Game game) {
        if (!Mapper.isValidMapTemplate(mapTemplate)) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.previewMapTemplate.invalidMapTemplate")
                                            .with("mapTemplate", String.valueOf(mapTemplate)),
                                    Lang.of(game),
                                    game));
        }
        if (game.getMapTemplateID() != null && !"null".equals(game.getMapTemplateID()) && !transform) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.setMapTemplate.mapTemplateAlreadySetUse")
                                            .with("game", String.valueOf(game.getMapTemplateID())),
                                    Lang.of(game),
                                    game));
            return;
        }

        if (transform) {
            // check if map templates are compatible
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.setMapTemplate.newMapTemplateNotCompatible")
                                            .with("mapTemplate", String.valueOf(mapTemplate))
                                            .with("game", String.valueOf(game.getMapTemplateID())),
                                    Lang.of(game),
                                    game));
            return;
        }

        game.setMapTemplateID(mapTemplate);
        MessageHelper.sendMessageToEventChannel(
                event,
                Texts.getBean()
                        .render(
                                Msg.of("common.setMapTemplate.mapTemplateSet")
                                        .with("mapTemplate", String.valueOf(mapTemplate)),
                                Lang.of(game),
                                game));
    }
}
