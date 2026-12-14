package ti4.discord.interactions.commands.game;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.components.container.Container;
import net.dv8tion.jda.api.components.container.ContainerChildComponent;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.helpers.omega_phase.PriorityTrackHelper.PriorityTrackMode;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.message.componentsV2.MessageV2Builder;
import ti4.model.Mapper;
import ti4.model.UnitModel;
import ti4.service.fow.FOWPlusService;
import ti4.service.fow.FogPreset;
import ti4.service.fow.GMService;
import ti4.service.fow.RiftSetModeService;
import ti4.service.fow.TacticalFogService;
import ti4.service.game.MonumentsService;
import ti4.service.objectives.SecretsOnlyService;
import ti4.service.option.FOWOptionService.FOWOption;
import ti4.service.option.TEOptionService;
import ti4.service.tigl.TiglSetupService;

public class WeirdGameSetup extends GameStateSubcommand {

    WeirdGameSetup() {
        super(Constants.WEIRD_GAME_SETUP, "Game Setup for Weird Games", true, false);
        addOptions(new OptionData(OptionType.BOOLEAN, Constants.COMMUNITY_MODE, "True to enable Community mode"));
        addOptions(new OptionData(OptionType.BOOLEAN, Constants.FOW_MODE, "True to enable FoW mode"));
        addOptions(new OptionData(OptionType.BOOLEAN, Constants.BASE_GAME_MODE, "True to switch to base game mode."));
        addOptions(new OptionData(
                OptionType.BOOLEAN, Constants.ABSOL_MODE, "True to switch out the PoK Agendas & Relics for Absol's "));
        addOptions(new OptionData(
                OptionType.BOOLEAN,
                Constants.DISCORDANT_STARS_MODE,
                "True to add the Discordant Stars factions to the pool."));
        addOptions(new OptionData(
                OptionType.BOOLEAN, Constants.BLUE_REVERIE_MODE, "True to add the Blue Reverie factions to the pool."));
        addOptions(new OptionData(
                OptionType.BOOLEAN,
                Constants.UNCHARTED_SPACE_STUFF,
                "True to add the Uncharted Space Stuff to the draft pool."));
        addOptions(new OptionData(
                OptionType.BOOLEAN,
                Constants.NO_FRACTURE,
                "True to stop The Fracture ever entering play in TE games."));
        addOptions(new OptionData(
                OptionType.INTEGER, Constants.CC_LIMIT, "Command token limit each player should have, default 16."));
        addOptions(new OptionData(
                OptionType.BOOLEAN, Constants.VOTC_MODE, "True to enable Voices of the Council homebrew mod."));
        addOptions(new OptionData(
                OptionType.BOOLEAN, Constants.TWILIGHTS_FALL_MODE, "True to enable Twilight's Fall Mode"));
        addOptions(new OptionData(OptionType.BOOLEAN, Constants.NO_SWAP_MODE, "True to enable No Support Swaps"));
        addOptions(new OptionData(
                OptionType.BOOLEAN,
                Constants.LIMITED_WHISPERS_MODE,
                "True to enable hiding the details of written deals"));
        addOptions(
                new OptionData(OptionType.STRING, Constants.PRIORITY_TRACK, "Enable the Priority Track for this game")
                        .setAutoComplete(true));
        addOptions(
                new OptionData(OptionType.BOOLEAN, Constants.THUNDERS_EDGE_MODE, "True to enable Thunder's Edge Mode"));
        addOptions(new OptionData(OptionType.BOOLEAN, Constants.VEILED_HEART_MODE, "True to enable Veiled Heart Mode"));
        addOptions(new OptionData(
                OptionType.BOOLEAN,
                Constants.LORE_MODE,
                "True to enable Lore triggers in this non-FoW game (always on in FoW games)"));
        addOptions(new OptionData(
                OptionType.BOOLEAN, Constants.FEAST_OR_FAMINE_MODE, "True to enable Feast or Famine Mode"));
        addOptions(new OptionData(OptionType.BOOLEAN, Constants.MONUMENTS_MODE, "True to enable Monuments+"));
        addOptions(new OptionData(
                OptionType.BOOLEAN,
                Constants.SECRETS_ONLY_MODE,
                "True to enable Secrets Only (Fog of War homebrew: no public objectives, recycled secrets, 10 VP)"));
        addOptions(new OptionData(
                OptionType.BOOLEAN,
                Constants.TACTICAL_FOG_MODE,
                "True to enable Tactical Fog (Fog of War scenario: the starting map is charted for everyone)"));
        addOptions(new OptionData(
                OptionType.BOOLEAN,
                FOWOption.RIFTSET_MODE.toString(),
                "True to enable RiftSet mode (only for Eronous)"));
        addOptions(new OptionData(
                OptionType.BOOLEAN,
                FOWOption.FOW_PLUS.toString(),
                "True to enable FoW+ (fog games only; also in /fow fow_options)"));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();

        Boolean communityMode = event.getOption(Constants.COMMUNITY_MODE, null, OptionMapping::getAsBoolean);
        if (communityMode != null) game.setCommunityMode(communityMode);

        Boolean fowMode = event.getOption(Constants.FOW_MODE, null, OptionMapping::getAsBoolean);
        if (fowMode != null) {
            game.setFowMode(fowMode);
            if (fowMode) suggestFullFogSetup(event, game);
        }

        Boolean tfMode = event.getOption(Constants.TWILIGHTS_FALL_MODE, null, OptionMapping::getAsBoolean);
        if (tfMode != null) {
            game.setTwilightsFallMode(tfMode);
            if (game.isTwilightsFallMode()) {
                String msg =
                        Texts.getBean().render(Msg.of("common.action.weirdGameSetup.options"), Lang.of(game), game);
                List<ContainerChildComponent> sections = TEOptionService.getTFHomebrewInfo(game);
                // This used to always post to the public main channel, leaking TF homebrew setup chatter in
                // FoW games (this command has no FoW-specific gating, so it's reachable on any game). Same
                // fix as TEOptionService's homebrewChannel: GM room in FoW games, unchanged elsewhere.
                var channel = game.isFowMode() ? GMService.getGMChannel(game) : game.getMainGameChannel();
                MessageV2Builder builder = new MessageV2Builder(channel);
                builder.append(msg);
                builder.append(Container.of(sections));
                builder.append(Buttons.DONE_DELETE_BUTTONS);
                builder.send();
            }
        }

        if (!setGameMode(event, game)) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(Msg.of("setup.weirdGameSetup.somethingWentWrongAndGame"), Lang.of(game), game));
        }

        Boolean betaTestMode = event.getOption(Constants.BETA_TEST_MODE, null, OptionMapping::getAsBoolean);
        if (betaTestMode != null) game.setTestBetaFeaturesMode(betaTestMode);

        Boolean nofracture = event.getOption(Constants.NO_FRACTURE, null, OptionMapping::getAsBoolean);
        if (nofracture != null) game.setNoFractureMode(nofracture);

        Boolean uncharted = event.getOption(Constants.UNCHARTED_SPACE_STUFF, null, OptionMapping::getAsBoolean);
        if (uncharted != null) {
            game.setUnchartedSpaceStuff(uncharted);
            if (uncharted) {
                game.setHomebrew(true);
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
            }
        }

        Boolean extraSecretMode = event.getOption("extra_secret_mode", null, OptionMapping::getAsBoolean);
        if (extraSecretMode != null) game.setExtraSecretMode(extraSecretMode);

        Boolean facilitiesMode = event.getOption(Constants.FACILITIES_MODE, null, OptionMapping::getAsBoolean);
        if (facilitiesMode != null) game.setFacilitiesMode(facilitiesMode);

        Boolean noSwapMode = event.getOption(Constants.NO_SWAP_MODE, null, OptionMapping::getAsBoolean);
        if (noSwapMode != null) game.setNoSwapMode(noSwapMode);

        Boolean veiledHeartMode = event.getOption(Constants.VEILED_HEART_MODE, null, OptionMapping::getAsBoolean);
        if (veiledHeartMode != null) game.setVeiledHeartMode(veiledHeartMode);

        Boolean loreMode = event.getOption(Constants.LORE_MODE, null, OptionMapping::getAsBoolean);
        if (loreMode != null) game.setLoreMode(loreMode);

        Boolean feastOrFamineMode = event.getOption(Constants.FEAST_OR_FAMINE_MODE, null, OptionMapping::getAsBoolean);
        if (feastOrFamineMode != null) game.setFeastOrFamineMode(feastOrFamineMode);

        Boolean monumentsMode = event.getOption(Constants.MONUMENTS_MODE, null, OptionMapping::getAsBoolean);
        if (monumentsMode != null) {
            game.setMonumentsMode(monumentsMode);
            if (monumentsMode) {
                MonumentsService.applyMonuments(game);
                if (!game.isFrankenGame()) {
                    game.getRealPlayers().forEach(player -> MonumentsService.addFactionMonument(player, game));
                }
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("setup.weirdGameSetup.addedMonumentsCardsAndStrategy")
                                                .with("franken", game.isFrankenGame() ? "yes" : "no"),
                                        Lang.of(game),
                                        game));
            }
        }

        Boolean secretsOnlyMode = event.getOption(Constants.SECRETS_ONLY_MODE, null, OptionMapping::getAsBoolean);
        if (Boolean.TRUE.equals(secretsOnlyMode) && !game.isFowMode()) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean().render(Msg.of("setup.weirdGameSetup.secretsOnlyCanOnlyBe"), Lang.of(game), game));
        } else if (secretsOnlyMode != null) {
            SecretsOnlyService.setActive(event, game, secretsOnlyMode);
        }

        Boolean tacticalFogMode = event.getOption(Constants.TACTICAL_FOG_MODE, null, OptionMapping::getAsBoolean);
        if (Boolean.TRUE.equals(tacticalFogMode) && !game.isFowMode()) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean().render(Msg.of("setup.weirdGameSetup.tacticalFogCanOnlyBe"), Lang.of(game), game));
        } else if (tacticalFogMode != null) {
            TacticalFogService.setActiveAndAnnounce(event, game, tacticalFogMode);
        }

        Boolean limitedMode = event.getOption(Constants.LIMITED_WHISPERS_MODE, null, OptionMapping::getAsBoolean);
        if (limitedMode != null) game.setLimitedWhispersMode(limitedMode);

        Integer cclimit = event.getOption(Constants.CC_LIMIT, null, OptionMapping::getAsInt);
        if (cclimit != null) game.setStoredValue("ccLimit", cclimit + "");

        String priorityTrackModeString = event.getOption(Constants.PRIORITY_TRACK, null, OptionMapping::getAsString);
        if (priorityTrackModeString != null) {
            PriorityTrackMode priorityTrackMode = PriorityTrackMode.parse(priorityTrackModeString);
            if (game.isCompetitiveTIGLGame()) {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Texts.getBean()
                                .render(Msg.of("setup.weirdGameSetup.tiglGamesCannotBeMixed"), Lang.of(game), game));
            } else if (game.isOmegaPhaseMode() && priorityTrackMode != PriorityTrackMode.FULL) {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("setup.weirdGameSetup.omegaPhaseRequiresFullPriority"),
                                        Lang.of(game),
                                        game));
            } else if ("strategy".equals(game.getPhaseOfGame())) {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Texts.getBean()
                                .render(Msg.of("setup.weirdGameSetup.cannotAddOrRemovePriority"), Lang.of(game), game));
            } else {
                game.setPriorityTrackMode(priorityTrackMode);
            }
        }

        Boolean thunderMode = event.getOption(Constants.THUNDERS_EDGE_MODE, null, OptionMapping::getAsBoolean);
        if (thunderMode != null) {
            applyThundersEdgeMode(event, game, thunderMode);
        }

        Boolean riftsetMode = event.getOption(FOWOption.RIFTSET_MODE.toString(), null, OptionMapping::getAsBoolean);
        if (Boolean.TRUE.equals(riftsetMode) && game.isFowMode()) {
            RiftSetModeService.activate(event, game);
        }

        Boolean fowPlus = event.getOption(FOWOption.FOW_PLUS.toString(), null, OptionMapping::getAsBoolean);
        if (fowPlus != null && game.isFowMode()) {
            FOWPlusService.setActive(game, fowPlus);
        }
    }

    private static void suggestFullFogSetup(SlashCommandInteractionEvent event, Game game) {
        if (game.getGuild() == null || GMService.gmRoomOrNull(game) != null) {
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Texts.getBean().render(Msg.of("setup.weirdGameSetup.fogWarButGameHas"), Lang.of(game), game),
                List.of(Buttons.blue("fowPresetPreview_" + FogPreset.STANDARD.getId(), "Preview Standard preset")));
    }

    /** Extracted so non-slash-command callers (e.g. the FoW setup wizard) can toggle Thunder's Edge mode. */
    public static void applyThundersEdgeMode(GenericInteractionCreateEvent event, Game game, boolean enable) {
        game.setThundersEdge(enable);
        if (enable && !game.getActionCards().contains("brilliance")) {
            game.validateAndSetActionCardDeck(event, Mapper.getDeck("action_cards_te"));
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("setup.weirdGameSetup.thunderSEdgeActionCard"), Lang.of(game), game));
        }
        if (enable && !game.getAllRelics().contains("thesilverflame")) {
            game.addRelicToGame("quantumcore");
            game.addRelicToGame("thesilverflame");
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("common.action.weirdGameSetup.returned"), Lang.of(game), game));
        }
    }

    private static boolean setGameMode(SlashCommandInteractionEvent event, Game game) {
        if (event.getOption(Constants.ABSOL_MODE) == null
                && event.getOption(Constants.DISCORDANT_STARS_MODE) == null
                && event.getOption(Constants.BLUE_REVERIE_MODE) == null
                && event.getOption(Constants.BASE_GAME_MODE) == null
                && event.getOption(Constants.MILTYMOD_MODE) == null
                && event.getOption(Constants.VOTC_MODE) == null) {
            return true; // no changes were made
        }
        boolean absolMode = event.getOption(Constants.ABSOL_MODE, game.isAbsolMode(), OptionMapping::getAsBoolean);
        boolean miltyModMode =
                event.getOption(Constants.MILTYMOD_MODE, game.isMiltyModMode(), OptionMapping::getAsBoolean);
        boolean discordantStarsMode = event.getOption(
                Constants.DISCORDANT_STARS_MODE, game.isDiscordantStarsMode(), OptionMapping::getAsBoolean);
        boolean blueReverieMode =
                event.getOption(Constants.BLUE_REVERIE_MODE, game.isBlueReverieMode(), OptionMapping::getAsBoolean);
        boolean baseGameMode =
                event.getOption(Constants.BASE_GAME_MODE, game.isBaseGameMode(), OptionMapping::getAsBoolean);
        boolean votcMode = event.getOption(Constants.VOTC_MODE, game.isVotcMode(), OptionMapping::getAsBoolean);
        boolean success = setGameMode(
                event, game, baseGameMode, absolMode, miltyModMode, discordantStarsMode, blueReverieMode, votcMode);
        if (success) {
            TiglSetupService.recheckLadder(game);
        }
        return success;
    }

    // TODO: find a better way to handle this - this is annoying
    // NOTE: (Jazz) This seems okay. Could use improvements to reduce manual handling, but it's fine for now.
    static boolean setGameMode(
            GenericInteractionCreateEvent event,
            Game game,
            boolean baseGameMode,
            boolean absolMode,
            boolean miltyModMode,
            boolean discordantStarsMode,
            boolean blueReverieMode,
            boolean votcMode) {
        if (game.isThundersEdge() || game.isTwilightsFallMode()) {
            return true;
            // These modes are incompatible atm with the rest of the game mode settings, so skip them
        }

        if (miltyModMode && !baseGameMode) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("setup.weirdGameSetup.miltyModModeCanOnly"), Lang.of(game), game));
            return false;
        }

        if (baseGameMode && (absolMode || discordantStarsMode || blueReverieMode)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean()
                            .render(Msg.of("setup.weirdGameSetup.noExpansionModeNotSupported"), Lang.of(game), game));
            return false;
        } else if (baseGameMode && miltyModMode) {
            if (!game.validateAndSetAgendaDeck(event, Mapper.getDeck("agendas_miltymod"))) return false;
            if (!game.validateAndSetPublicObjectivesStage1Deck(
                    event, Mapper.getDeck("public_stage_1_objectives_miltymod"))) return false;
            if (!game.validateAndSetPublicObjectivesStage2Deck(
                    event, Mapper.getDeck("public_stage_2_objectives_miltymod"))) return false;
            if (!game.validateAndSetSecretObjectiveDeck(event, Mapper.getDeck("secret_objectives_miltymod")))
                return false;
            if (!game.validateAndSetActionCardDeck(event, Mapper.getDeck("action_cards_miltymod"))) return false;
            if (!game.validateAndSetRelicDeck(Mapper.getDeck("relics_base"))) return false;
            if (!game.validateAndSetExploreDeck(event, Mapper.getDeck("explores_base"))) return false;

            for (Player player : game.getPlayers().values()) {
                player.setLeaders(new ArrayList<>());
                UnitModel mech = player.getUnitByBaseType("mech");
                if (mech != null) player.removeOwnedUnitByID(mech.getId());
            }

            game.setScSetID("miltymod");

            game.setTechnologyDeckID("techs_miltymod");
            game.swapInVariantTechs();
            game.swapInVariantUnits("miltymod");
            game.setBaseGameMode(true);
            game.setMiltyModMode(true);
            game.setAbsolMode(false);
            game.setDiscordantStarsMode(false);
            game.setBlueReverieMode(false);
            return true;
        } else if (baseGameMode) {
            if (!game.validateAndSetAgendaDeck(event, Mapper.getDeck("agendas_base_game"))) return false;
            if (!game.validateAndSetPublicObjectivesStage1Deck(event, Mapper.getDeck("public_stage_1_objectives_base")))
                return false;
            if (!game.validateAndSetPublicObjectivesStage2Deck(event, Mapper.getDeck("public_stage_2_objectives_base")))
                return false;
            if (!game.validateAndSetSecretObjectiveDeck(event, Mapper.getDeck("secret_objectives_base"))) return false;
            if (!game.validateAndSetActionCardDeck(event, Mapper.getDeck("action_cards_basegame"))) return false;
            if (!game.validateAndSetRelicDeck(Mapper.getDeck("relics_base"))) return false;
            if (!game.validateAndSetExploreDeck(event, Mapper.getDeck("explores_base"))) return false;

            for (Player player : game.getPlayers().values()) {
                player.setLeaders(new ArrayList<>());
                UnitModel mech = player.getUnitByBaseType("mech");
                if (mech != null) player.removeOwnedUnitByID(mech.getId());
            }

            game.setTechnologyDeckID("techs_base");
            game.setBaseGameMode(true);
            game.setAbsolMode(false);
            game.setDiscordantStarsMode(false);
            game.setBlueReverieMode(false);
            return true;
        }
        game.setBaseGameMode(false);
        game.setMiltyModMode(false);

        // BOTH ABSOL & DS, and/or if either was set before the other
        if (absolMode && discordantStarsMode) {
            game.setDiscordantStarsMode(true);
            if (!game.validateAndSetAgendaDeck(event, Mapper.getDeck("agendas_absol"))) return false;
            if (!game.validateAndSetPublicObjectivesStage1Deck(event, Mapper.getDeck("public_stage_1_objectives_pok")))
                return false;
            if (!game.validateAndSetPublicObjectivesStage2Deck(event, Mapper.getDeck("public_stage_2_objectives_pok")))
                return false;
            if (!game.validateAndSetSecretObjectiveDeck(event, Mapper.getDeck("secret_objectives_pok"))) return false;
            if (!game.validateAndSetActionCardDeck(event, Mapper.getDeck("action_cards_ds"))) return false;
            if (!game.validateAndSetRelicDeck(Mapper.getDeck("relics_absol_ds"))) return false;
            if (!game.validateAndSetExploreDeck(event, Mapper.getDeck("explores_DS"))) return false;
            game.setTechnologyDeckID("techs_ds_absol");
            game.setAbsolMode(true);

            game.setBaseGameMode(false);
            game.swapInVariantUnits("absol");
            game.swapInVariantTechs();
            return true;
        }

        // JUST DS
        if (discordantStarsMode) {
            game.setDiscordantStarsMode(true);
            if (!game.validateAndSetAgendaDeck(event, Mapper.getDeck("agendas_pok"))) return false;
            if (!game.validateAndSetPublicObjectivesStage1Deck(event, Mapper.getDeck("public_stage_1_objectives_pok")))
                return false;
            if (!game.validateAndSetPublicObjectivesStage2Deck(event, Mapper.getDeck("public_stage_2_objectives_pok")))
                return false;
            if (!game.validateAndSetSecretObjectiveDeck(event, Mapper.getDeck("secret_objectives_pok"))) return false;
            if (!game.validateAndSetActionCardDeck(event, Mapper.getDeck("action_cards_ds"))) return false;
            if (!game.validateAndSetRelicDeck(Mapper.getDeck("relics_ds"))) return false;
            if (!game.validateAndSetExploreDeck(event, Mapper.getDeck("explores_DS"))) return false;
            game.setTechnologyDeckID("techs_ds");
            game.setAbsolMode(false);
            game.swapOutVariantTechs();
        }
        game.setDiscordantStarsMode(discordantStarsMode);
        game.setBlueReverieMode(blueReverieMode);

        // JUST ABSOL
        if (absolMode) {
            if (!game.validateAndSetAgendaDeck(event, Mapper.getDeck("agendas_absol"))) return false;
            if (!game.validateAndSetPublicObjectivesStage1Deck(event, Mapper.getDeck("public_stage_1_objectives_pok")))
                return false;
            if (!game.validateAndSetPublicObjectivesStage2Deck(event, Mapper.getDeck("public_stage_2_objectives_pok")))
                return false;
            if (!game.validateAndSetSecretObjectiveDeck(event, Mapper.getDeck("secret_objectives_pok"))) return false;
            if (!game.validateAndSetActionCardDeck(event, Mapper.getDeck("action_cards_pok"))) return false;
            if (!game.validateAndSetRelicDeck(Mapper.getDeck("relics_absol"))) return false;
            if (!game.validateAndSetExploreDeck(event, Mapper.getDeck("explores_pok"))) return false;
            game.setTechnologyDeckID("techs_absol");
            game.setDiscordantStarsMode(false);
            game.swapInVariantUnits("absol");
            game.swapInVariantTechs();
        }
        game.setAbsolMode(absolMode);

        // JUST PoK
        if (!absolMode && !discordantStarsMode && !votcMode) {
            if (!game.validateAndSetAgendaDeck(event, Mapper.getDeck("agendas_pok"))) return false;
            if (!game.validateAndSetPublicObjectivesStage1Deck(event, Mapper.getDeck("public_stage_1_objectives_pok")))
                return false;
            if (!game.validateAndSetPublicObjectivesStage2Deck(event, Mapper.getDeck("public_stage_2_objectives_pok")))
                return false;
            if (!game.validateAndSetSecretObjectiveDeck(event, Mapper.getDeck("secret_objectives_pok"))) return false;
            if (!game.validateAndSetActionCardDeck(event, Mapper.getDeck("action_cards_pok"))) return false;
            if (!game.validateAndSetRelicDeck(Mapper.getDeck("relics_pok"))) return false;
            if (!game.validateAndSetExploreDeck(event, Mapper.getDeck("explores_pok"))) return false;
            game.setTechnologyDeckID("techs_pok_c4");
            game.setBaseGameMode(false);
            game.setAbsolMode(false);
            game.setDiscordantStarsMode(false);
            game.swapOutVariantTechs();
            game.swapInVariantUnits("pok");
        }

        if (votcMode) {
            if (!game.validateAndSetAgendaDeck(event, Mapper.getDeck("agendas_cryypter"))) return false;
            if (!game.validateAndSetPublicObjectivesStage1Deck(event, Mapper.getDeck("public_stage_1_objectives_pok")))
                return false;
            if (!game.validateAndSetPublicObjectivesStage2Deck(event, Mapper.getDeck("public_stage_2_objectives_pok")))
                return false;
            if (!game.validateAndSetSecretObjectiveDeck(event, Mapper.getDeck("secret_objectives_pok"))) return false;
            if (!game.validateAndSetActionCardDeck(event, Mapper.getDeck("action_cards_cryypter"))) return false;
            if (!game.validateAndSetRelicDeck(Mapper.getDeck("relics_pok"))) return false;
            if (!game.validateAndSetExploreDeck(event, Mapper.getDeck("explores_pok"))) return false;
            game.setTechnologyDeckID("techs_cryypter");
            game.setBaseGameMode(false);
            game.setAbsolMode(false);
            game.setDiscordantStarsMode(false);
            game.setBlueReverieMode(false);
            game.swapInVariantTechs();
            game.swapInVariantUnits("pok");
            game.setScSetID("votc");
            game.setVotcMode(true);

            // Add envoys to players
            for (Player player : game.getPlayers().values()) {
                String faction = player.getFaction();

                if (player.hasLeader("xxchahero")) {
                    player.removeLeader("xxchahero");
                    player.addLeader("votc_xxchahero");
                }
                if (player.hasLeader("keleresheroodlynn")) {
                    player.removeLeader("keleresheroodlynn");
                    player.addLeader("votc_keleresheroxxcha");
                }

                if (faction.startsWith("keleres")) {
                    faction = "keleres";
                }

                String leaderID = faction + "envoy";
                if (Mapper.isValidLeader(leaderID)) {
                    player.addLeader(leaderID);
                }
            }
        }

        return true;
    }

    public static boolean applyBaseGameMode(GenericInteractionCreateEvent event, Game game) {
        game.setThundersEdge(false);
        game.setTwilightsFallMode(false);
        game.removeStoredValue("useOldPok");
        boolean success = setGameMode(event, game, true, false, false, false, false, false);
        if (success) {
            game.setStrategyCardSet("pok");
        }
        return success;
    }
}
