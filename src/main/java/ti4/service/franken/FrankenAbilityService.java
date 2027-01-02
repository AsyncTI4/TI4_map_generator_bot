package ti4.service.franken;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.deep.DeepUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.migo.MigoAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.frmisc.xyrix.XyrixTomeHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.scrapyard.ScrapyardAbilitiesHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thrones.ThronesAbilityHandler;
import ti4.draft.DraftCategory;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.AliasHandler;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.ButtonHelperHeroes;
import ti4.helpers.Constants;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.AbilityModel;
import ti4.model.GenericCardModel;
import ti4.model.Mapper;
import ti4.service.unit.AddUnitService;

@UtilityClass
public class FrankenAbilityService {

    public static void addAbilities(GenericInteractionCreateEvent event, Player player, List<String> abilityIDs) {
        SupportedLanguage language = Lang.of(player);
        StringBuilder sb = new StringBuilder(
                        Msg.of("setup.frankenAbility.added").withPlayer(player).build(player))
                .append('\n');
        for (String abilityID : abilityIDs) {
            if (!Mapper.isValidAbility(abilityID)) continue;
            if (player.hasAbility(abilityID)) {
                sb.append("> ")
                        .append(Msg.of("setup.frankenAbility.alreadyOwned")
                                .with("id", abilityID)
                                .build(player));
            } else {
                AbilityModel abilityModel = Mapper.getAbility(abilityID);
                sb.append("> ")
                        .append(FrankenAlternateTextService.getRepresentationWithAlternateText(
                                player.getGame(),
                                DraftCategory.ABILITY,
                                abilityID,
                                abilityModel.getNameRepresentation(language),
                                abilityModel.getRepresentation(language)));
            }
            sb.append('\n');
            player.addAbility(abilityID);
            if ("cunning".equalsIgnoreCase(abilityID)) {
                Map<String, GenericCardModel> traps = Mapper.getTraps();
                for (Map.Entry<String, GenericCardModel> entry : traps.entrySet()) {
                    String key = entry.getKey();
                    if (key.endsWith(Constants.LIZHO)) {
                        player.setTrapCard(key);
                    }
                }
            }
            if ("puppetsoftheblade".equalsIgnoreCase(abilityID)) {
                // Do not set up all plots automatically
            }
            if ("private_fleet".equalsIgnoreCase(abilityID)) {
                String unitID = AliasHandler.resolveUnit("destroyer");
                player.setUnitCap(unitID, 12);
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Msg.of("setup.abilitySetup.setDestroyerMax12Due")
                                .with("ability", Arg.model(ModelType.ABILITY, "private_fleet"))
                                .withPlayer(player)
                                .build(player.getGame()));
            }
            if ("policies".equalsIgnoreCase(abilityID)) {
                player.removeAbility("policies");
                player.addAbility("policy_the_people_connect");
                player.addAbility("policy_the_environment_preserve");
                player.addAbility("policy_the_economy_empower");
                player.removeOwnedUnitByID("olradin_mech");
                player.addOwnedUnitByID("olradin_mech_positive");
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentationUnfogged()
                                + ", the bot has automatically set all of your Policies to the positive side, but you can flip any of them now with these buttons.");
                ButtonHelperHeroes.offerOlradinHeroFlips(player);
                ButtonHelperHeroes.offerOlradinHeroFlips(player);
                ButtonHelperHeroes.offerOlradinHeroFlips(player);
            }
            if ("industrialists".equalsIgnoreCase(abilityID)) {
                String unitID = AliasHandler.resolveUnit("spacedock");
                player.setUnitCap(unitID, 4);
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Msg.of("setup.abilitySetup.setSpaceDockMax4")
                                .with("ability", Arg.model(ModelType.ABILITY, "industrialists"))
                                .withPlayer(player)
                                .build(player.getGame()));
            }
            if ("teeming".equalsIgnoreCase(abilityID)) {
                String unitID = AliasHandler.resolveUnit("dreadnought");
                player.setUnitCap(unitID, 7);
                unitID = AliasHandler.resolveUnit("mech");
                player.setUnitCap(unitID, 5);
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Msg.of("setup.abilitySetup.setDreadnoughtUnitMax7")
                                .with("ability", Arg.model(ModelType.ABILITY, "teeming"))
                                .withPlayer(player)
                                .build(player.getGame()));
            }
            if ("diplomats".equalsIgnoreCase(abilityID)) {
                ButtonHelperAbilities.resolveFreePeopleAbility(player.getGame());
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Msg.of("setup.abilitySetup.setUpFreePeopleAbility")
                                .with("ability", Arg.model(ModelType.ABILITY, "free_people"))
                                .withPlayer(player, PlayerForm.UNFOGGED)
                                .build(player.getGame()));
            }
            if ("the_lady_and_the_lord".equalsIgnoreCase(abilityID)) {
                player.addOwnedUnitByID("ghemina_flagship_lady");
            }
            if ("ancient_empire".equalsIgnoreCase(abilityID)) {
                List<Button> buttons = new ArrayList<>();
                buttons.add(Buttons.PLACE_A_TOMB_TOKEN);
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        player.getRepresentation() + ", please place up to 14 Tomb tokens for **Ancient Empire**.",
                        buttons);
            }
            if ("call_of_the_haunted".equalsIgnoreCase(abilityID)) {
                RevenantAbilityHandler.offerCallOfTheHauntedButtons(player.getGame(), player);
            }
            if ("primordial_secrets".equalsIgnoreCase(abilityID)) {
                ArcanumAbilityHandler.offerPrimordialSecretsButtons(player.getGame(), player);
            }
            if ("thrones_of_ruin".equalsIgnoreCase(abilityID)) {
                ThronesAbilityHandler.getUnplacedThronePlanetButtons(event, player.getGame(), player);
            }
            if ("cycle_of_reclamation".equalsIgnoreCase(abilityID)) {
                player.addRelic("new_moonphase");
                player.addRelic("waxing_moonphase");
                player.addRelic("waning_moonphase");
                player.addRelic("full_moonphase");
                player.addRelic("half_moonphase");
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentation()
                                + "added the 5 _Moon Phase_ abilities to your play area. (They will appear as relics, they are not)");
            }
            if ("matters_of_state".equalsIgnoreCase(abilityID)) {
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        player.getRepresentation()
                                + ", please choose which side you want your starting balance token to be on.",
                        ButtonHelper.getBalanceButtons(player));
            }
            if ("procession".equalsIgnoreCase(abilityID)) {
                player.setUnitCap(AliasHandler.resolveUnit("dreadnought"), 7);
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentation() + " set their dreadnought maximum to 7 due to **Procession**.");
            }
            if ("phoenix_rising".equalsIgnoreCase(abilityID)) {
                AddUnitService.addUnits(event, player.getNomboxTile(), player.getGame(), player.getColor(), "14 inf");
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        player.getRepresentationNoPing()
                                + " captured 14 infantry due to their **Phoenix Rising** ability.");
            }
            if ("custom_rigs".equalsIgnoreCase(abilityID)) {
                ScrapyardAbilitiesHandler.getScrapyardRigsButtons(player.getGame(), player);
            }
            if ("harvest".equalsIgnoreCase(abilityID)) {
                Tile tileHs = player.getHomeSystemTile();
                if (tileHs != null) {
                    for (Planet planet : tileHs.getPlanetUnitHolders()) {
                        if (planet.getTechSpecialities().isEmpty()) {
                            continue;
                        }
                        MigoAbilityHandler.onPlanetGained(player, planet.getName());
                    }
                }
            }
            if ("origin_unknown".equalsIgnoreCase(abilityID)) {
                DeepUnitHandler.offerFrankenSetup(player);
            }
            if ("tomebound_tutelage".equalsIgnoreCase(abilityID)) {
                XyrixTomeHandler.initialize(player);
            }
        }
        MessageHelper.sendEphemeralMessageToEventChannel(event, sb.toString());
    }

    public static void removeAbilities(GenericInteractionCreateEvent event, Player player, List<String> abilityIDs) {
        StringBuilder sb = new StringBuilder(Msg.of("setup.frankenAbility.removed")
                        .withPlayer(player)
                        .build(player))
                .append('\n');
        for (String abilityID : abilityIDs) {
            if (!player.hasAbility(abilityID)) {
                sb.append("> ")
                        .append(Msg.of("setup.frankenAbility.missing")
                                .with("id", abilityID)
                                .build(player));
            } else {
                sb.append("> ").append(abilityID);
            }
            sb.append('\n');
            player.removeAbility(abilityID);
            if ("custom_rigs".equalsIgnoreCase(abilityID)) {
                ScrapyardAbilitiesHandler.CUSTOM_RIGS.forEach(player::removeAbility);
            }
        }
        MessageHelper.sendEphemeralMessageToEventChannel(event, sb.toString());
    }
}
