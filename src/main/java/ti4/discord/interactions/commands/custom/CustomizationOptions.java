package ti4.discord.interactions.commands.custom;

import java.util.List;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.Command.Choice;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.map.SpinService;

class CustomizationOptions extends GameStateSubcommand {

    public CustomizationOptions() {
        super(Constants.CUSTOMIZATION, "Small Customization Options", true, false);
        List<Choice> onOff = CommandHelper.toChoices("ON", "OFF");
        List<Choice> verbChoices = CommandHelper.toChoices(Constants.VERBOSITY_OPTIONS);
        List<Choice> hexBorderChoices = CommandHelper.toChoices("off", "dash", "solid");

        addOptions(new OptionData(OptionType.STRING, Constants.TEXT_SIZE, "tint/small/medium/large (default = medium)")
                .setAutoComplete(true));
        addOptions(new OptionData(
                        OptionType.STRING,
                        Constants.STRAT_PINGS,
                        "Turn ON or OFF strategy card follow reminders at the start of turn")
                .addChoices(onOff));
        addOptions(new OptionData(
                OptionType.BOOLEAN,
                Constants.SHOW_FULL_COMPONENT_TEXT,
                "Show full text of components when using/exhausting"));
        addOptions(new OptionData(
                        OptionType.STRING,
                        Constants.VERBOSITY,
                        "Verbosity of bot output. Verbose/Average/Minimal  (Default = Verbose)")
                .addChoices(verbChoices));
        addOptions(new OptionData(
                        OptionType.STRING,
                        Constants.CC_N_PLASTIC_LIMIT,
                        "Turn ON or OFF pings for exceeding component limits")
                .addChoices(onOff));
        addOptions(new OptionData(
                        OptionType.STRING,
                        Constants.BOT_ALL_REACTS,
                        "Turn ON or OFF the bot leaving your faction, colour and strategy card react on messages")
                .addChoices(onOff));
        addOptions(new OptionData(
                        OptionType.STRING,
                        Constants.BOT_FACTION_REACTS,
                        "Turn ON or OFF the bot leaving your faction react on messages")
                .addChoices(onOff));
        addOptions(new OptionData(
                        OptionType.STRING,
                        Constants.BOT_COLOR_REACTS,
                        "Turn ON or OFF the bot leaving your color react on messages")
                .addChoices(onOff));
        addOptions(new OptionData(
                        OptionType.STRING,
                        Constants.BOT_STRAT_REACTS,
                        "Turn ON or OFF the bot leaving your strategy card react on messages")
                .addChoices(onOff));
        addOptions(new OptionData(
                OptionType.STRING,
                Constants.SPIN_MODE,
                "Spins rings at status cleanup. ON for Fin logic, OFF to turn off. /spin for advanced settings"));
        addOptions(
                new OptionData(OptionType.BOOLEAN, Constants.SHOW_UNIT_TAGS, "Show faction unit tags on map images"));
        addOptions(new OptionData(OptionType.BOOLEAN, Constants.LIGHT_FOG_MODE, "Retain sight on formerly seen tiles"));
        addOptions(new OptionData(
                OptionType.BOOLEAN,
                Constants.RED_TAPE_MODE,
                "Reveal all objectives and diplo gets the power to pre-reveal"));
        // addOptions(new OptionData(OptionType.BOOLEAN, Constants.NOMAD_COIN, "Replace TG emojis with nomad coin
        // emojis"));
        addOptions(new OptionData(OptionType.BOOLEAN, Constants.QUEUE_SO, "Queue secret objective discards"));
        // addOptions(new OptionData(OptionType.BOOLEAN, Constants.SHOW_BUBBLES, "Show the bubbles around
        // anti-bombardment planets"));
        addOptions(
                new OptionData(OptionType.BOOLEAN, Constants.SHOW_GEARS, "Show the production capacity in a system"));
        addOptions(new OptionData(
                        OptionType.INTEGER,
                        Constants.WORMHOLE_TOKEN_MERGE,
                        "Combine a system's wormhole tokens once it has this many (0 = off, 2-9)")
                .setRequiredRange(0, 9));
        addOptions(new OptionData(OptionType.BOOLEAN, Constants.TRANSACTION_METHOD, "Use the new transaction method"));
        addOptions(new OptionData(OptionType.BOOLEAN, Constants.SHOW_BANNERS, "Show faction banner at start of turn"));
        addOptions(new OptionData(
                        OptionType.STRING, Constants.SHOW_HEX_BORDERS, "Show borders around systems with player ships")
                .addChoices(hexBorderChoices));
        addOptions(new OptionData(OptionType.BOOLEAN, Constants.HOMEBREW_MODE, "Mark the game as homebrew"));
        addOptions(new OptionData(
                OptionType.BOOLEAN,
                Constants.ONE_WAY_ADJACENCY,
                "One-way links count one way for everything, not just movement (always on in fog)"));
        addOptions(new OptionData(
                OptionType.BOOLEAN,
                Constants.INJECT_RULES_LINKS,
                "Have the bot inject helpful links to rules within it's output"));
        addOptions(new OptionData(
                        OptionType.INTEGER,
                        Constants.FAST_SC_FOLLOW,
                        "Consider People To Pass on SCs if they don't respond with X hours. Set X to 0 to turn off")
                .setRequiredRange(0, 240));
        addOptions(new OptionData(
                        OptionType.STRING,
                        Constants.UNIT_SOURCE,
                        "Swap player's owned units to units from another source")
                .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();

        OptionMapping stratPings = event.getOption(Constants.STRAT_PINGS);
        if (stratPings != null) {
            game.setStratPings("ON".equalsIgnoreCase(stratPings.getAsString()));
        }

        OptionMapping ccNPlastic = event.getOption(Constants.CC_N_PLASTIC_LIMIT);
        if (ccNPlastic != null) {
            game.setCcNPlasticLimit("ON".equalsIgnoreCase(ccNPlastic.getAsString()));
        }

        OptionMapping allReacts = event.getOption(Constants.BOT_ALL_REACTS);
        if (allReacts != null) {
            String val = allReacts.getAsString();
            if ("ON".equalsIgnoreCase(val)) {
                game.setBotFactionReacts(true);
                game.setBotColorReacts(true);
                game.setBotStratReacts(true);
            } else {
                game.setBotFactionReacts(false);
                game.setBotColorReacts(false);
                game.setBotStratReacts(false);
            }
        }
        OptionMapping factReacts = event.getOption(Constants.BOT_FACTION_REACTS);
        if (factReacts != null) {
            game.setBotFactionReacts("ON".equalsIgnoreCase(factReacts.getAsString()));
        }
        OptionMapping colorReacts = event.getOption(Constants.BOT_COLOR_REACTS);
        if (colorReacts != null) {
            game.setBotColorReacts("ON".equalsIgnoreCase(colorReacts.getAsString()));
        }
        OptionMapping stratReacts = event.getOption(Constants.BOT_STRAT_REACTS);
        if (stratReacts != null) {
            game.setBotStratReacts("ON".equalsIgnoreCase(stratReacts.getAsString()));
        }

        OptionMapping spin = event.getOption(Constants.SPIN_MODE);
        if (spin != null) {
            String ccNP = spin.getAsString();
            if ("ON".equalsIgnoreCase(ccNP) || "OFF".equalsIgnoreCase(ccNP)) {
                game.setSpinMode(ccNP.toUpperCase());
                SpinService.listSpinSettings(event, game);
            }
        }

        String textSize = event.getOption(Constants.TEXT_SIZE, null, OptionMapping::getAsString);
        if (textSize != null) game.setTextSize(textSize);

        Boolean showFullTextComponents =
                event.getOption(Constants.SHOW_FULL_COMPONENT_TEXT, null, OptionMapping::getAsBoolean);
        if (showFullTextComponents != null) game.setShowFullComponentTextEmbeds(showFullTextComponents);

        Boolean showUnitTags = event.getOption(Constants.SHOW_UNIT_TAGS, null, OptionMapping::getAsBoolean);
        if (showUnitTags != null) game.setShowUnitTags(showUnitTags);

        Boolean nomad = event.getOption(Constants.NOMAD_COIN, null, OptionMapping::getAsBoolean);
        if (nomad != null) game.setNomadCoin(nomad);

        Boolean light = event.getOption(Constants.LIGHT_FOG_MODE, null, OptionMapping::getAsBoolean);
        if (light != null) game.setLightFogMode(light);
        Boolean red = event.getOption(Constants.RED_TAPE_MODE, null, OptionMapping::getAsBoolean);
        if (red != null) game.setRedTapeMode(red);

        Boolean showB = event.getOption(Constants.SHOW_BUBBLES, null, OptionMapping::getAsBoolean);
        if (showB != null) game.setShowBubbles(showB);

        Boolean transMethod = event.getOption(Constants.TRANSACTION_METHOD, null, OptionMapping::getAsBoolean);
        if (transMethod != null) {
            if (game.isFowMode()) {
                MessageHelper.sendMessageToChannel(
                        event.getChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("status.customizationOptions.fogGamesUseFogOption"),
                                        Lang.of(game),
                                        game));
            } else {
                game.setNewTransactionMethod(transMethod);
            }
        }

        Boolean showG = event.getOption(Constants.SHOW_GEARS, null, OptionMapping::getAsBoolean);
        if (showG != null) game.setShowGears(showG);

        Integer mergeWormholesFrom = event.getOption(Constants.WORMHOLE_TOKEN_MERGE, null, OptionMapping::getAsInt);
        if (mergeWormholesFrom != null) game.setWormholeTokenMergeFrom(mergeWormholesFrom);

        Boolean showBa = event.getOption(Constants.SHOW_BANNERS, null, OptionMapping::getAsBoolean);
        if (showBa != null) game.setShowBanners(showBa);

        String hexStyle = event.getOption(Constants.SHOW_HEX_BORDERS, null, OptionMapping::getAsString);
        if (hexStyle != null) {
            hexStyle = hexStyle.toLowerCase();
            if ("dash".equals(hexStyle) || "off".equals(hexStyle) || "solid".equals(hexStyle)) {
                game.setHexBorderStyle(hexStyle);
            }
        }

        Boolean homebrew = event.getOption(Constants.HOMEBREW_MODE, null, OptionMapping::getAsBoolean);
        if (homebrew != null) game.setHomebrew(homebrew);

        Boolean oneWayAdjacency = event.getOption(Constants.ONE_WAY_ADJACENCY, null, OptionMapping::getAsBoolean);
        if (oneWayAdjacency != null) {
            if (game.isFowMode()) {
                MessageHelper.sendMessageToChannel(
                        event.getChannel(),
                        Texts.getBean().render(Msg.of("common.game.fogAdjacent"), Lang.of(game), game));
            } else {
                game.setOneWayAdjacency(oneWayAdjacency);
            }
        }

        Boolean injectRules = event.getOption(Constants.INJECT_RULES_LINKS, null, OptionMapping::getAsBoolean);
        if (injectRules != null) game.setInjectRulesLinks(injectRules);

        Boolean queueSO = event.getOption(Constants.QUEUE_SO, null, OptionMapping::getAsBoolean);
        if (queueSO != null) {
            game.setQueueSO(queueSO);
            if (!queueSO) {
                String key = "factionsThatAreNotDiscardingSOs";
                String key2 = "queueToDrawSOs";
                String key3 = "potentialBlockers";
                game.setStoredValue(key, "");
                game.setStoredValue(key2, "");
                game.setStoredValue(key3, "");
            }
        }

        Integer fast = event.getOption(Constants.FAST_SC_FOLLOW, null, OptionMapping::getAsInt);
        if (fast != null) {
            game.setStoredValue("fastSCFollow", "" + fast);
            game.setFastSCFollowMode(fast != 0);
        }

        String verbosity = event.getOption(Constants.VERBOSITY, null, OptionMapping::getAsString);
        if (verbosity != null && Constants.VERBOSITY_OPTIONS.contains(verbosity)) game.setOutputVerbosity(verbosity);

        String unitSource = event.getOption(Constants.UNIT_SOURCE, null, OptionMapping::getAsString);
        if (unitSource != null && Mapper.getUnitSourcesDistinct().contains(unitSource))
            game.swapInVariantUnits(unitSource);
    }
}
