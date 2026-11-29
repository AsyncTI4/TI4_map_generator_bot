package ti4.helpers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.actioncards.bluereverie.EscapeClauseActionCardHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.bloom.BloomPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.crystellum.CrystellumPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.deep.DeepPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.natau.NatauPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.netrunners.NetrunnersAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.netrunners.NetrunnersTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ta.TaPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.KaltrimBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.XinPnHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.XinTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.frmisc.xyrix.XyrixPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.brynfolk.BrynfolkPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.vaettir.VaettirPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.valdyrjur.ValdyrjurPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.kairn.KairnPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.myrr.MyrrPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.oblivion.OblivionPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.stoneborn.StonebornPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thrones.ThronesPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thurviali.ThurvialiPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.veylor.VeylorPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.xytheris.XytherisPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.zephyrion.ZephyrionAbilityHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.thundersedge.TeHelperPromissories;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.PromissoryNoteModel;
import ti4.model.TemporaryCombatModifierModel;
import ti4.service.abilities.MahactTokenService;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.ColorEmojis;
import ti4.service.game.StartPhaseService;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.objectives.DrawSecretService;
import ti4.service.transaction.SendDebtService;
import ti4.service.unit.AddUnitService;
import ti4.spring.service.gameevent.GameEventService;
import ti4.spring.service.gameevent.GameEventType;

@UtilityClass
public class PromissoryNoteHelper {

    public static void sendPromissoryNoteInfo(Game game, Player player, boolean longFormat) {
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                getPromissoryNoteCardInfo(game, player, longFormat, false),
                getPNButtons(game, player));
    }

    public static void sendPromissoryNoteInfo(
            Game game, Player player, boolean longFormat, GenericInteractionCreateEvent event) {
        checkAndAddPNs(game, player);
        game.checkPromissoryNotes();
        String headerText = player.getRepresentationNoPing() + ", heads up, someone refreshed your promissory notes.";
        MessageHelper.sendMessageToPlayerCardsInfoThread(player, headerText);
        sendPromissoryNoteInfo(game, player, longFormat);
    }

    public static String getPromissoryNoteCardInfo(
            Game game, Player player, boolean longFormat, boolean excludePlayArea) {
        StringBuilder sb = new StringBuilder();

        // PROMISSORY NOTES
        sb.append("### __Promissory notes in your hand__:").append('\n');
        int index = 1;
        Map<String, Integer> promissoryNotes = player.getPromissoryNotes();
        List<String> promissoryNotesInPlayArea = player.getPromissoryNotesInPlayArea();
        List<String> genericPromissoryNotes = Mapper.getColorPromissoryNoteIDs(game, player.getColor());

        if (promissoryNotes.isEmpty()) {
            return "## __Promissory notes__:\n> None";
        } else {
            for (Map.Entry<String, Integer> pn : promissoryNotes.entrySet()) {
                if (!promissoryNotesInPlayArea.contains(pn.getKey())) {
                    PromissoryNoteModel pnModel = Mapper.getPromissoryNotes().get(pn.getKey());
                    sb.append(index)
                            .append("\\. ")
                            .append(CardEmojis.PN)
                            .append("  _")
                            .append(pnModel.getName())
                            .append("_ ");
                    index++;
                    Player pnOwner = game.getPNOwner(pn.getKey());
                    if (pnOwner == null) {
                        MessageHelper.sendMessageToChannel(
                                player.getCardsInfoThread(),
                                player.getRepresentation()
                                        + ", one of your promissory notes has no owner. The promissory note id is "
                                        + pn.getKey() + " and number is " + pn.getValue() + ".");
                        continue;
                    }
                    if (!game.isFowMode()) sb.append(pnOwner.getFactionEmoji());
                    sb.append(ownerColorTag(game, pnOwner, pn.getKey()));
                    sb.append(" `(").append(pn.getValue()).append(")`\n");
                    if (longFormat || pnOwner != player || !genericPromissoryNotes.contains(pn.getKey())) {
                        sb.append("> ").append(pnModel.getTextFormatted(game)).append('\n');
                    }
                }
            }

            if (!excludePlayArea) {
                // PLAY AREA PROMISSORY NOTES
                sb.append('\n')
                        .append("### __Promissory notes in your play area__:")
                        .append('\n');
                if (promissoryNotesInPlayArea.isEmpty()) {
                    sb.append("> None");
                } else {
                    for (Map.Entry<String, Integer> pn : promissoryNotes.entrySet()) {
                        if (promissoryNotesInPlayArea.contains(pn.getKey())) {
                            PromissoryNoteModel pnModel =
                                    Mapper.getPromissoryNotes().get(pn.getKey());
                            sb.append(index)
                                    .append("\\. ")
                                    .append(CardEmojis.PN)
                                    .append("  _")
                                    .append(pnModel.getName())
                                    .append("_ ");
                            index++;
                            Player pnOwner = game.getPNOwner(pn.getKey());
                            if (pnOwner == null) {
                                MessageHelper.sendMessageToChannel(
                                        player.getCardsInfoThread(),
                                        player.getRepresentation()
                                                + ", one of your promissory notes has no owner. The promissory note id is "
                                                + pn.getKey() + " and number is " + pn.getValue() + ".");
                                continue;
                            }
                            if (pnOwner == player) {
                                sb.append("✋");
                            } else {
                                if (!game.isFowMode()) sb.append(pnOwner.getFactionEmoji());
                                sb.append(ownerColorTag(game, pnOwner, pn.getKey()));
                            }
                            sb.append(" `(")
                                    .append(pn.getValue())
                                    .append(")`\n> ")
                                    .append(pnModel.getTextFormatted(game))
                                    .append('\n');
                        }
                    }
                }
            }
        }
        return sb.toString();
    }

    public static boolean isFactionPromissoryNote(String pnID) {
        PromissoryNoteModel model = Mapper.getPromissoryNote(pnID);
        return model != null && StringUtils.isNotBlank(model.getFaction().orElse(""));
    }

    public static String ownerColorPrefix(Player owner, String pnID) {
        return isFactionPromissoryNote(pnID) ? "" : owner.getColor() + " ";
    }

    public static String ownerEmoji(Game game, Player owner, String pnID) {
        return game.isFowMode() && isFactionPromissoryNote(pnID) ? null : owner.fogSafeEmoji();
    }

    public static String ownerColorTag(Game game, Player owner, String pnID) {
        return game.isFowMode() && isFactionPromissoryNote(pnID)
                ? ""
                : ColorEmojis.getColorEmojiWithName(owner.getColor());
    }

    public static void checkAndAddPNs(Game game, Player player) {
        String playerColor = AliasHandler.resolveColor(player.getColor());
        String playerFaction = player.getFaction();
        if (!Mapper.isValidColor(playerColor) || !Mapper.isValidFaction(playerFaction)) {
            return;
        }

        // All PNs a Player brought to the game (owns)
        List<String> promissoryNotes = new ArrayList<>(player.getPromissoryNotesOwned());

        // Remove PNs in other players' hands and player areas and purged PNs
        for (Player player_ : game.getPlayers().values()) {
            promissoryNotes.removeAll(player_.getPromissoryNotes().keySet());
            promissoryNotes.removeAll(player_.getPromissoryNotesInPlayArea());
        }
        promissoryNotes.removeAll(player.getPromissoryNotes().keySet());
        promissoryNotes.removeAll(player.getPromissoryNotesInPlayArea());
        promissoryNotes.removeAll(game.getPurgedPN());

        // Any remaining PNs are missing from the game and can be re-added to the player's hand
        for (String promissoryNote : promissoryNotes) {
            player.setPromissoryNote(promissoryNote);
        }
    }

    private static List<Button> getPNButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (String pnShortHand : player.getPromissoryNotes().keySet()) {
            if (player.getPromissoryNotesInPlayArea().contains(pnShortHand)
                    || BrynfolkPromissoryHandler.isAlthingBarristers(pnShortHand)) {
                continue;
            }
            PromissoryNoteModel promissoryNote = Mapper.getPromissoryNote(pnShortHand);
            Player owner = game.getPNOwner(pnShortHand);
            if (owner == player || pnShortHand.endsWith("_ta")) {
                continue;
            }
            if (owner == null) {
                BotLogger.warning(new LogOrigin(player), pnShortHand + " has no owner in game " + game.getName() + ".");
                continue;
            }

            Button transact;
            if (game.isFowMode()) {
                transact = Buttons.green(
                        "resolvePNPlay_" + pnShortHand,
                        "Play " + ownerColorPrefix(owner, pnShortHand) + promissoryNote.getName());
            } else {
                transact = Buttons.green("resolvePNPlay_" + pnShortHand, "Play " + promissoryNote.getName())
                        .withEmoji(Emoji.fromFormatted(owner.getFactionEmoji()));
            }
            buttons.add(transact);
        }
        return buttons;
    }

    public static void resolvePNPlay(String id, Player player, Game game, GenericInteractionCreateEvent event) {
        boolean fromHand = true;
        if ("bmfNotHand".equals(id)) {
            fromHand = false;
            id = "bmf";
        }

        if (BrynfolkPromissoryHandler.isAlthingBarristers(id)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    "_Althing Barristers_ can only be played while you are selecting planets for voting.");
            return;
        }

        if (id.contains("dspnflor")) {
            if (id.contains("Checked")) {
                id = "dspnflor";
            } else {
                MessageHelper.sendMessageToPlayerCardsInfoThread(
                        player,
                        player.getRepresentationUnfogged()
                                + ", this promissory note will be applied automatically the next time you draw a relic."
                                + " It will not work if you play it before then, so I am stopping you here.");
                return;
            }
        }
        PromissoryNoteModel pn = Mapper.getPromissoryNote(id);
        String pnName = pn.getName();
        Player owner = game.getPNOwner(id);
        boolean keepingPromissoryNote = XinPnHandler.consumeReplacedReturn(game, player, id);
        keepingPromissoryNote |= KaltrimBreakthroughHandler.consumeEchoOperativesReturn(game, player, id);

        boolean wouldReturnPromissoryNote = !pn.getPlayArea() || player.isPlayerMemberOfAlliance(owner);

        if (id.endsWith("_ta") && EscapeClauseActionCardHandler.triggerPreset(event, game, player, owner, id)) {
            return;
        }

        if (wouldReturnPromissoryNote
                && !keepingPromissoryNote
                && KaltrimBreakthroughHandler.offerEchoOperatives(game, player, owner, id)) {
            return;
        }

        if (wouldReturnPromissoryNote
                && !keepingPromissoryNote
                && XinPnHandler.offerStatecraftMentor(game, player, owner, id)) {
            return;
        }
        GameEventService.commit(game, GameEventType.CARD_PLAY_PROMISSORY_NOTE, player, Map.of("cardId", id));
        if ("bepnta".equalsIgnoreCase(id)
                && !TaPromissoryHandler.hasLegalAdvancedStructuralEngineeringTargets(player, game)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + ", there are no legal non-home planets for _Advanced Structural Engineering_.");
            return;
        }
        if ("bepnxyrix".equalsIgnoreCase(id)
                && !XyrixPromissoryHandler.hasLegalDarkMatterSpawningStationTarget(game, player)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing()
                            + " has no eligible non-home, non-Mecatol planet for _Dark Matter Spawning Station_.");
            return;
        }
        if ("dspnphar".equalsIgnoreCase(id)) {
            if (owner != null && owner.isPassed()) {
                ButtonHelperFactionSpecific.resolveDeathBinding(game, player, event);
            }
            return;
        }
        if ("dspnkalt".equalsIgnoreCase(id)) {
            ButtonHelperFactionSpecific.startKaltrimAmbassadors(game, player);
            return;
        }
        if (pn.getPlayArea() && !player.isPlayerMemberOfAlliance(owner)) {
            player.addPromissoryNoteToPlayArea(id);
        } else if (!keepingPromissoryNote) {
            if (!"malevolency".equalsIgnoreCase(id)) {
                player.removePromissoryNote(id);
                if (!"dspncymi".equalsIgnoreCase(id)) {
                    owner.setPromissoryNote(id);
                }
            }
            // PN Info is refreshed later
        }

        if (owner.hasUnlockedBreakthrough("vadenbt")) {
            SendDebtService.sendDebt(player, owner, 1);
            CommanderUnlockCheckService.checkPlayer(owner, "vaden");
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationUnfogged() + " you sent 1 debt token to " + owner.getFactionEmojiOrColor()
                            + ", for their \"Shark Loans\" pool, due to _Arms Brokerage_.");
        }

        String emojiToUse = game.isFowMode() ? "" : owner.getFactionEmoji();
        String sb = player.getRepresentation() + " played _" + pnName + "_.";
        MessageEmbed pnEmbed = pn.getRepresentationEmbed();

        // Send the message up top before "resolving" so that buttons are at the bottom
        MessageHelper.sendMessageToChannelWithEmbed(player.getCorrectChannel(), sb, pnEmbed);
        if (game.isFowMode()) {
            // Fog of war ping for extra visibility
            FoWHelper.pingAllPlayersWithFullStats(game, event, player, sb);
        }
        // And refresh cards info
        sendPromissoryNoteInfo(game, player, false);
        if (!"malevolency".equalsIgnoreCase(id)) {
            sendPromissoryNoteInfo(game, owner, false);
            MessageHelper.sendMessageToChannel(
                    owner.getCardsInfoThread(),
                    owner.getRepresentationUnfogged() + ", someone just played _" + pnName + "_.");
        }

        if ("bepncryst".equalsIgnoreCase(id)) {
            CrystellumPromissoryHandler.resolveFracture(game, player, event);
        }
        if ("bepnbloom".equalsIgnoreCase(id)) {
            BloomPromissoryHandler.offerStarterCulture(game, player);
        }
        if ("bepnnatau".equalsIgnoreCase(id)) {
            NatauPromissoryHandler.offerRuptureSystems(game, player);
        }
        if ("bepnxyrix".equalsIgnoreCase(id)) {
            XyrixPromissoryHandler.offerDarkMatterSpawningStationTarget(game, player);
        }
        if ("aopnvaettir".equalsIgnoreCase(id)) {
            VaettirPromissoryHandler.offerRatatoskrsGuidance(game, player);
        }
        if ("aopnvaldyrjur".equalsIgnoreCase(id)) {
            ValdyrjurPromissoryHandler.offerValkyriesFavor(game, player);
        }
        if ("thpnxytheris".equalsIgnoreCase(id)) {
            XytherisPromissoryHandler.activateSwarmSpawn(game, player);
        }

        if (id.contains("dspnveld")) {
            ButtonHelperFactionSpecific.offerVeldyrButtons(player, game, id);
        }
        if ("dspnolra".equalsIgnoreCase(id)) {
            ButtonHelperFactionSpecific.resolveOlradinPN(player, game, event);
        }
        if ("terraform".equalsIgnoreCase(id)) {
            ButtonHelperFactionSpecific.offerTerraformButtons(player, game);
        }
        if ("sigma_cyber".equalsIgnoreCase(id)) {
            ButtonHelperFactionSpecific.resolveSigmaLizixPN(player, game, event);
        }
        if ("dspnrohd".equalsIgnoreCase(id)) {
            ButtonHelperFactionSpecific.offerAutomatonsButtons(player, game);
        }
        if ("dspnbent".equalsIgnoreCase(id)) {
            ButtonHelperFactionSpecific.offerBentorPNButtons(player, game);
        }
        if ("dspnuyda".equalsIgnoreCase(id)) {
            List<Button> buttons = ButtonHelperCommanders.getUydaiCommanderButtons(game, true, player);
            String message =
                    player.getRepresentationUnfogged() + ", please choose which deck you wish to look at the top of.";
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
        }
        if ("dspngled".equalsIgnoreCase(id)) {
            ButtonHelperFactionSpecific.offerGledgeBaseButtons(player, game);
        }
        if ("iff".equalsIgnoreCase(id)) {
            List<Button> buttons = new ArrayList<>(ButtonHelperFactionSpecific.getCreussIFFTypeOptions());
            String message = player.getRepresentationUnfogged() + ", please choose type of wormhole you wish to drop";
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
        }

        if ("sever".equalsIgnoreCase(id)) {
            List<Button> buttons = new ArrayList<>(ButtonHelperFactionSpecific.getSeverLocationOptions(game, player));
            String message = player.getRepresentationUnfogged() + ", please choose the system that you wish to Sever.";
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
        }
        if ("greyfire".equalsIgnoreCase(id)) {
            List<Button> buttons = ButtonHelperFactionSpecific.getGreyfireButtons(game);
            String message = player.getRepresentationUnfogged()
                    + ", please choose planet you wish to use _Greyfire Mutagen_ on.";
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
        }
        if ("dspnlizh".equalsIgnoreCase(id) || "dspnchei".equalsIgnoreCase(id)) {
            Tile tile = game.getTileByPosition(game.getActiveSystem());
            AddUnitService.addUnits(event, tile, game, player.getColor(), "2 ff");
            String message = player.getRepresentationUnfogged() + " added 2 fighters to the active system.";
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
        }
        if ("dspncymi".equalsIgnoreCase(id)) {
            ActionCardHelper.pickACardFromDiscardStep1(game, player);
        }
        if ("dspnkort".equalsIgnoreCase(id)) {
            List<Button> buttons = ButtonHelper.getButtonsToRemoveYourCC(player, game, event, "kortalipn");
            MessageChannel channel = player.getCorrectChannel();
            MessageHelper.sendMessageToChannelWithButtons(
                    channel, "Please choose which system you wish to remove your command token from.", buttons);
        }
        if ("ragh".equalsIgnoreCase(id)) {
            String message = player.getRepresentationUnfogged() + ", please choose a planet to _Ragh's Call_ on.";
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    message,
                    ButtonHelperFactionSpecific.getRaghsCallButtons(
                            player, game, game.getTileByPosition(game.getActiveSystem())));
        }
        if ("sigma_raghs_call".equalsIgnoreCase(id)) {
            String message = player.getRepresentationUnfogged()
                    + ", please choose which planet to _Ragh's Call_ on. You will need to ready the planet manually if applicable.";
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    message,
                    ButtonHelperFactionSpecific.getRaghsCallButtons(
                            player, game, game.getTileByPosition(game.getActiveSystem())));
        }
        if ("cavalry".equalsIgnoreCase(id)) {
            ButtonHelperFactionSpecific.resolveCavStep1(game, player);
        }
        if ("dspntnel".equalsIgnoreCase(id)) {
            game.drawSecretObjective(player.getUserID());
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + " drew an extra secret objective due to _Plots Within Plots_. Please discard an extra secret objective.");
        }
        if ("sigma_sycophancy".equalsIgnoreCase(id)) {
            game.drawSecretObjective(player.getUserID());
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + " drew an extra secret objective due to _Sycophancy_. Please discard an extra secret objective.");
        }
        if ("bapnluna".equalsIgnoreCase(id)) {
            game.drawSecretObjective(player.getUserID());
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation() + " drew 1 secret objective due to _Theory Renovation_.");
        }
        if ("bapnzeph".equalsIgnoreCase(id)) {
            ZephyrionAbilityHandler.activateMercenaryDefenseContract(game, player);
        }
        if ("dspnvade".equalsIgnoreCase(id)) {
            ButtonHelperFactionSpecific.resolveVadenTgForSpeed(player, event);
        }
        if ("crucible".equalsIgnoreCase(id)) {
            game.setStoredValue("crucibleBoost", "2");
        }
        if ("blackops".equalsIgnoreCase(id)) {
            String ms = player.gainTG(2, true);
            ButtonHelperAgents.resolveArtunoCheck(player, 2);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationUnfogged() + " you gained 2 trade goods " + ms + " from _Black Ops_.");
            String trueIdentity = player.getRepresentationUnfogged();
            List<Button> buttons = ButtonHelper.getGainCCButtons(player);
            String message2 = trueIdentity + ", your current command tokens are " + player.getCCRepresentation()
                    + ". Use buttons to gain 2 command tokens.";
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message2, buttons);
            game.setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation());
            ActionCardHelper.sendPlotCardInfo(game, owner);
            MessageHelper.sendMessageToChannel(
                    owner.getCardsInfoThread(),
                    owner.getRepresentation() + " _Black Ops_ has been played by " + player.getRepresentationNoPing()
                            + ". Please choose a Plot to put into play with a control token from them on it.");
            owner.removeOwnedPromissoryNoteByID(id);
            player.removePromissoryNote(id);
            owner.removePromissoryNote(id);
        }
        if ("zooidpn".equalsIgnoreCase(id)) {
            DrawSecretService.drawSO(event, game, player);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationUnfogged()
                            + " drew a secret objective due to _Stringwalk Teachings_ being played. They should tell "
                            + (game.isFrankenGame() ? "its owner" : "the Zooid player")
                            + " what it is with a whisper.");
        }
        if ("ms".equalsIgnoreCase(id)) {
            List<Button> buttons =
                    new ArrayList<>(Helper.getPlanetPlaceUnitButtons(player, game, "2gf", "placeOneNDone_skipbuild"));
            if (owner.getStrategicCC() > 0) {
                owner.setStrategicCC(owner.getStrategicCC() - 1);
                MessageHelper.sendMessageToChannel(
                        owner.getCorrectChannel(),
                        owner.getRepresentationUnfogged()
                                + " lost a command token from strategy pool due to a _Military Support_ play.");
            } else {
                MessageHelper.sendMessageToChannel(
                        owner.getCorrectChannel(),
                        owner.getRepresentationUnfogged()
                                + " had no command tokens in their strategy pool when _Military Support_ was played.");
            }
            String message = player.getRepresentationUnfogged()
                    + ", please choose which planet you wish to drop 2 infantry upon.";
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
        }
        if ("malevolency".equalsIgnoreCase(id)) {

            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getFactionEmojiOrColor() + " is paying 1 influence to pass _Malevolency_ to a neighbor.");
            List<Button> buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, "inf");
            Button doneExhausting = Buttons.DONE_EXHAUSTING_PLANETS_SPIT_IT_OUT;
            buttons.add(doneExhausting);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(), "Please spend 1 influence.", buttons);
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
            buttons = new ArrayList<>();
            for (Player p2 : player.getAbilityNeighbours()) {
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "passMalevolencyTo_" + p2.getFaction(),
                        p2.getFactionNameOrColor()));
            }
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentation() + ", please choose the neighbor to pass the note to.",
                    buttons);
        }
        if (!"agendas_absol".equals(game.getAgendaDeckID()) && id.endsWith("_ps") && !id.contains("absol")) {
            if (game.playerHasLeaderUnlockedOrAlliance(owner, "xxchacommander")) {
                MessageHelper.sendMessageToChannel(
                        owner.getCorrectChannel(),
                        owner.getRepresentationUnfogged()
                                + ", due to a play of your _Political Secret_, you can't play action cards or use the abilities on your faction sheet."
                                + " You have also been automatically passed on \"whens\" and \"afters\".");
            } else {
                MessageHelper.sendMessageToChannel(
                        owner.getCorrectChannel(),
                        owner.getRepresentationUnfogged()
                                + ", due to a play of your _Political Secret_, you will be unable to vote in agenda."
                                + " You have also been automatically passed on \"whens\" and \"afters\".");
            }
            game.setStoredValue(
                    "queuedWhens", game.getStoredValue("queuedWhens").replace(owner.getFaction() + "_", ""));
            game.setStoredValue("declinedWhens", game.getStoredValue("declinedWhens") + owner.getFaction() + "_");
            game.setStoredValue(
                    "queuedAfters", game.getStoredValue("queuedAfters").replace(owner.getFaction() + "_", ""));
            game.setStoredValue("declinedAfters", game.getStoredValue("declinedAfters") + owner.getFaction() + "_");
            game.setStoredValue("queuedAftersLockedFor" + owner.getFaction(), "Yes");
            game.setStoredValue("AssassinatedReps", game.getStoredValue("AssassinatedReps") + owner.getFaction());
        }
        if ("fires".equalsIgnoreCase(id)) {
            player.addTech("ws");
            NetrunnersAbilityHandler.resolveNeuralInstrumentsDebt(player, game, event);
            NetrunnersTechHandler.resolveDataMining(event, game, player, "ws");
            ButtonHelperCommanders.resolveNekroCommanderCheck(player, "ws", game);
            CommanderUnlockCheckService.checkPlayer(player, "mirveda");
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationUnfogged() + " acquired the War Sun technology.");
            MahactTokenService.removeFleetCC(game, owner, "due to _Fires of the Gashlai_ being played");
        }
        if ("sigma_fires".equalsIgnoreCase(id)) {
            player.addTech("ws");
            ButtonHelperCommanders.resolveNekroCommanderCheck(player, "ws", game);
            CommanderUnlockCheckService.checkPlayer(player, "mirveda");
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationUnfogged() + " acquired the War Sun technology.");
            ButtonHelper.checkFleetInEveryTile(owner, game);
            String reducedMsg = owner.getRepresentationUnfogged()
                    + ", you must spend 1 command token due to _Fires of the Gashlai_ being played.";
            MessageHelper.sendMessageToChannelWithButtons(
                    owner.getCorrectChannel(), reducedMsg, ButtonHelper.getLoseCCButtons(owner));
        }
        if (id.endsWith("_ta")) {
            int comms = owner.getCommodities();
            int oldTGs = player.getTg();
            owner.setCommodities(0);
            if (game.isFowMode()) {
                String reducedMsg = owner.getRepresentationUnfogged() + " your _Trade Agreement_ was played.";
                String reducedMsg2 = player.getRepresentationUnfogged()
                        + " you gained trade goods equal to the number of commodities the player had (your trade goods went from "
                        + StringHelper.pluralize(oldTGs, "trade good") + " to -> " + (oldTGs + comms)
                        + " trade good" + (oldTGs + comms == 1 ? "" : "s")
                        + "). Please follow up with the player if this number seems off.";
                player.setTg(oldTGs + comms);
                ButtonHelperFactionSpecific.resolveDarkPactCheck(game, owner, player, owner.getCommoditiesTotal());
                ButtonHelperAbilities.pillageCheck(player, game);
                MessageHelper.sendMessageToChannel(owner.getCorrectChannel(), reducedMsg);
                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), reducedMsg2);
            } else {
                String reducedMsg = owner.getRepresentationUnfogged() + " your _Trade Agreement_ was played.";
                String reducedMsg2 = player.getRepresentationUnfogged() + " played the _Trade Agreement_ belonging to "
                        + owner.getRepresentationUnfogged() + ", taking their " + comms + " commodit"
                        + (comms == 1 ? "y" : "ies")
                        + " ("
                        + StringHelper.pluralize(oldTGs, "tg") + " -> " + (oldTGs + comms) + "tg"
                        + (oldTGs + comms == 1 ? "" : "s") + ").";
                player.setTg(oldTGs + comms);
                ButtonHelperFactionSpecific.resolveDarkPactCheck(game, owner, player, owner.getCommoditiesTotal());
                ButtonHelperAbilities.pillageCheck(player, game);
                MessageHelper.sendMessageToChannel(owner.getCorrectChannel(), reducedMsg);
                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), reducedMsg2);
            }
        }
        if (("favor".equalsIgnoreCase(id))) {
            if (owner.getStrategicCC() > 0) {
                owner.setStrategicCC(owner.getStrategicCC() - 1);
                String reducedMsg = owner.getRepresentationUnfogged()
                        + ", 1 command token has been removed from your strategy pool because _Political Favor_ was played.";
                if (game.isFowMode()) {
                    MessageHelper.sendMessageToChannel(owner.getPrivateChannel(), reducedMsg);
                } else {
                    MessageHelper.sendMessageToChannel(game.getMainGameChannel(), reducedMsg);
                }
                AgendaHelper.revealAgenda(event, false, game, game.getMainGameChannel());
                MessageHelper.sendMessageToChannel(
                        game.getMainGameChannel(), "_Political Favor_ has been played to discard the current agenda.");
            } else if ("xxcha".equalsIgnoreCase(owner.getFaction())) {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        "The Xxcha player does not have any command tokens in their strategy pool."
                                + " As such, _Political Favor_ cannot be resolved and the current agenda remains.");
            } else {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        "The owner of _Political Favor_ does not have any command tokens in their strategy pool."
                                + " As such, _Political Favor_ cannot be resolved and the current agenda remains.");
            }
        }
        if (("viability_political_favor".equalsIgnoreCase(id))) {
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(), " _Political Favor_ has been played to discard the current agenda.");

            AgendaHelper.revealAgenda(event, false, game, game.getMainGameChannel());

            game.setStoredValue("viabilityFavorXxcha", owner.getFaction());
        }
        if (("scepter".equalsIgnoreCase(id))) {
            String message = player.getRepresentationUnfogged() + ", please choose which system to Mahact Diplo.";
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    message,
                    Helper.getPlanetSystemDiploButtons(player, game, false, owner));
        }
        if (("dspnkoll".equalsIgnoreCase(id))) {
            ButtonHelperFactionSpecific.offerKolleccPNButtons(game, player);
        }
        if (id.contains("rider")) {
            String riderName = "Keleres Rider";
            String finsFactionCheckerPrefix = player.factionButtonChecker();

            List<Button> riderButtons = AgendaRiderHelper.getAgendaButtons(riderName, game, finsFactionCheckerPrefix);
            List<Button> afterButtons = AgendaWhensAftersHelper.getAfterButtons(game);
            MessageHelper.sendMessageToChannelWithFactionReact(
                    player.getCorrectChannel(),
                    player.getRepresentation() + "Please choose your Rider target.",
                    game,
                    player,
                    riderButtons);
        }
        if ("dspnedyn".equalsIgnoreCase(id)) {
            String riderName = "Edyn Rider";
            String finsFactionCheckerPrefix = player.factionButtonChecker();

            List<Button> riderButtons = AgendaRiderHelper.getAgendaButtons(riderName, game, finsFactionCheckerPrefix);
            // List<Button> afterButtons = AgendaWhensAftersHelper.getAfterButtons(game);
            MessageHelper.sendMessageToChannelWithFactionReact(
                    player.getCorrectChannel(),
                    player.getRepresentation() + "Please choose your Rider target.",
                    game,
                    player,
                    riderButtons);
        }
        if ("dspnkyro".equalsIgnoreCase(id)) {
            String riderName = "Kyro Rider";
            String finsFactionCheckerPrefix = player.factionButtonChecker();

            List<Button> riderButtons = AgendaRiderHelper.getAgendaButtons(riderName, game, finsFactionCheckerPrefix);
            // List<Button> afterButtons = AgendaWhensAftersHelper.getAfterButtons(game);
            MessageHelper.sendMessageToChannelWithFactionReact(
                    player.getCorrectChannel(),
                    player.getRepresentation() + "Please choose your Rider target.",
                    game,
                    player,
                    riderButtons);
        }
        if ("spynet".equalsIgnoreCase(id)) {
            ButtonHelperFactionSpecific.offerSpyNetOptions(player);
        }
        if ("dspnlane".equalsIgnoreCase(id)) {
            List<Button> buttons = ButtonHelper.getButtonsToExploreAllPlanets(player, game);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentation() + ", please use buttons to explore a planet you control.",
                    buttons);
        }
        if ("dspnbelk".equalsIgnoreCase(id)) {
            ButtonHelperFactionSpecific.rollForBelkoseaPN(player);
        }
        if ("gift".equalsIgnoreCase(id)) {
            if ("action".equalsIgnoreCase(game.getPhaseOfGame())) {
                StartPhaseService.startActionPhase(event, game, false);
            }
            // in case Naalu gets eliminated and the PN goes away
            game.setStoredValue("naaluPNUser", player.getFaction());
        }
        if ("shareknowledge".equalsIgnoreCase(id)) {
            TeHelperPromissories.offerShareKnowledgeButtons(game, player);
        }
        if ("bmf".equalsIgnoreCase(id)) {
            if (fromHand) {
                String factionChecker = "";
                String message = "Please choose the fragments you wish to purge. ";
                List<Button> purgeFragButtons = new ArrayList<>();
                int culturalFragments = ButtonHelperExplore.getNormalFragmentCount(player, Constants.CULTURAL);
                int industrialFragments = ButtonHelperExplore.getNormalFragmentCount(player, Constants.INDUSTRIAL);
                int hazardousFragments = ButtonHelperExplore.getNormalFragmentCount(player, Constants.HAZARDOUS);
                int frontierFragments = ButtonHelperExplore.getNormalFragmentCount(player, Constants.FRONTIER);
                int supermassiveCultural = ButtonHelperExplore.getSupermassiveFragmentCount(player, Constants.CULTURAL);
                int supermassiveIndustrial =
                        ButtonHelperExplore.getSupermassiveFragmentCount(player, Constants.INDUSTRIAL);
                int supermassiveHazardous =
                        ButtonHelperExplore.getSupermassiveFragmentCount(player, Constants.HAZARDOUS);
                int supermassiveFrontier = ButtonHelperExplore.getSupermassiveFragmentCount(player, Constants.FRONTIER);
                int numToBeat = 2 - frontierFragments - supermassiveFrontier;

                numToBeat -= 1;

                if (culturalFragments + supermassiveCultural > numToBeat) {
                    for (int x = Math.max(1, numToBeat - supermassiveCultural + 1);
                            (x < culturalFragments + 1 && x < 4);
                            x++) {
                        Button transact =
                                Buttons.blue(factionChecker + "purge_Frags_CRF_" + x, "Cultural Fragments (" + x + ")");
                        purgeFragButtons.add(transact);
                    }
                }
                if (industrialFragments + supermassiveIndustrial > numToBeat) {
                    for (int x = Math.max(1, numToBeat - supermassiveIndustrial + 1);
                            (x < industrialFragments + 1 && x < 4);
                            x++) {
                        Button transact = Buttons.green(
                                factionChecker + "purge_Frags_IRF_" + x, "Industrial Fragments (" + x + ")");
                        purgeFragButtons.add(transact);
                    }
                }
                if (hazardousFragments + supermassiveHazardous > numToBeat) {
                    for (int x = Math.max(1, numToBeat - supermassiveHazardous + 1);
                            (x < hazardousFragments + 1 && x < 4);
                            x++) {
                        Button transact =
                                Buttons.red(factionChecker + "purge_Frags_HRF_" + x, "Hazardous Fragments (" + x + ")");
                        purgeFragButtons.add(transact);
                    }
                }

                if (frontierFragments > 0) {
                    for (int x = 1; x < frontierFragments + 1; x++) {
                        Button transact =
                                Buttons.gray(factionChecker + "purge_Frags_URF_" + x, "Frontier Fragments (" + x + ")");
                        purgeFragButtons.add(transact);
                    }
                }
                purgeFragButtons.addAll(
                        ButtonHelperExplore.getSupermassiveFragmentPurgeButtons(player, factionChecker));
                Button transact2 = Buttons.red(factionChecker + "drawRelicFromFrag", "Finish Purging and Draw Relic");
                if (player.hasAbility("a_new_edifice")) {
                    transact2 = Buttons.red(factionChecker + "drawRelicFromFrag", "Finish Purging and Explore");
                }
                purgeFragButtons.add(transact2);
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, purgeFragButtons);
            }
        }
        if ("sigma_excavation_experts".equalsIgnoreCase(id)) {
            List<Button> exploreButtons = ButtonHelper.getButtonsToExploreAllPlanets(player, game);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentation() + ", explore each planet that contains your mechs.",
                    exploreButtons);
        }
        if ("sigma_primitivism".equalsIgnoreCase(id)) {
            Button transact2 = Buttons.green("gain_CC", "Gain 1 Command Token");
            int oldTgs = player.getTg();
            player.setTg(oldTgs + 4);
            MessageHelper.sendMessageToChannelWithButton(
                    player.getCorrectChannel(),
                    player.getRepresentation() + ", you have gained 1 command token and 4 trade goods (" + oldTgs
                            + " -> " + (oldTgs + 4)
                            + ") from playing _Primitivism_. Please use the button to gain your command token.",
                    transact2);
        }
        if ("bepnta".equalsIgnoreCase(id)) {
            TaPromissoryHandler.offerAdvancedStructuralEngineeringButtons(event, player, game);
        }
        if ("thpnmyrri".equalsIgnoreCase(id) || "thpnmyrrh".equalsIgnoreCase(id) || "thpnmyrrc".equalsIgnoreCase(id)) {
            MyrrPromissoryHandler.offerFactoryLeaseButtons(event, player, game, id);
        }
        if ("thpnkairn".equalsIgnoreCase(id)) {
            KairnPromissoryHandler.offerArchaeologicalOutpostButtons(event, player, game);
        }
        if ("thpnoblivion".equalsIgnoreCase(id)) {
            OblivionPromissoryHandler.offerShardOfNothingnessButtons(game, player);
        }
        if ("thpnverydith".equalsIgnoreCase(id)) {
            MessageHelper.sendMessageToChannelWithButtons(
                    game.getActionsChannel(),
                    player.getRepresentation()
                            + ", you may use these buttons to perform the secondary ability of the strategy card you played _Pact Renewed_ for.\n**REMINDER**: You do not spend a command token when doing this.",
                    ButtonHelperHeroes.getSecondaryButtons(game));
        }
        if ("thpnthrones".equalsIgnoreCase(id)) {
            ThronesPromissoryHandler.getUnplacedThronePlanetButtonsForPN(event, game, player);
        }
        if ("thpnveylor".equalsIgnoreCase(id)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + ", buttons to discard an action card have been sent to your #cards-info thread.");
            VeylorPromissoryHandler.sendDiscardButtonsForPn(event, game, player);
        }
        if ("thpnrevenant".equalsIgnoreCase(id)) {
            RevenantPromissoryHandler.getRevenantPNButtons(game, player);
        }
        if ("thpnthurviali".equalsIgnoreCase(id)) {
            ThurvialiPromissoryHandler.resolveRadiantAssembly(event, game, player);
        }
        if ("thpnstoneborn".equalsIgnoreCase(id)) {
            StonebornPromissoryHandler.offerPotentialChoices(player, game);
        }
        if ("bepndeep".equalsIgnoreCase(id)) {
            DeepPromissoryHandler.resolveDarkMatter(game, player);
        }
        if ("bepnchoir".equalsIgnoreCase(id)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentationNoPing()
                            + ", _Dearly Departed_ is not automated. Please either cancel the hit or manually assign it, then ignore 1 destruction of your non-fighter ship.");
        }
        // These PNs' text contains "action:" but describe a trigger on another player's action
        List<String> actionTextPNsNotOwnAction = List.of("acq", "bapnconc");
        if (pn.getText().toLowerCase().contains("action:") && !actionTextPNsNotOwnAction.contains(id)) {
            ComponentActionHelper.serveNextComponentActionButtons(event, game, player);
            game.setStoredValue(
                    "currentActionSummary" + player.getFaction(),
                    game.getStoredValue("currentActionSummary" + player.getFaction()) + " played the _"
                            + Mapper.getPromissoryNote(id).getName() + "_ promissory note.");
        }
        TemporaryCombatModifierModel possibleCombatMod = CombatTempModHelper.getPossibleTempModifier(
                Constants.PROMISSORY_NOTES, pn.getAlias(), player.getNumberOfTurns());
        if (possibleCombatMod != null) {
            player.addNewTempCombatMod(possibleCombatMod);
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    "Combat modifier will be applied next time you push the combat roll button.");
        }
    }

    public void showAll(Player player, Player targetPlayer, Game game) {
        if (XinTechHandler.hasAstromanticCloakSteel(player) && player != targetPlayer) {
            MessageHelper.sendMessageToChannel(
                    targetPlayer.getCorrectChannel(),
                    targetPlayer.getRepresentation()
                            + ", you cannot look at " + player.getRepresentationNoPing() + "'s"
                            + " Promissory Notes because they have _Astromantic Cloak (Steel)!");
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Game: ").append(game.getName()).append('\n');
        sb.append("Player: ").append(player.getUserName()).append('\n');
        sb.append("Showed Promissory Notes:").append('\n');
        List<String> promissoryNotes =
                new ArrayList<>(player.getPromissoryNotes().keySet());
        Collections.shuffle(promissoryNotes, RandomHelper.current());
        int index = 1;
        for (String id : promissoryNotes) {
            sb.append(index)
                    .append(". ")
                    .append(Mapper.getPromissoryNote(id).getName())
                    .append(" (original owner ")
                    .append(game.getPNOwner(id).getFactionEmojiOrColor())
                    .append(")")
                    .append('\n');
            index++;
        }

        MessageHelper.sendMessageToPlayerCardsInfoThread(targetPlayer, sb.toString());
        MessageHelper.sendMessageToPlayerCardsInfoThread(player, "All promissory notes shown to player.");
    }

    public void sendRandom(GenericInteractionCreateEvent event, Game game, Player sourcePlayer, Player targetPlayer) {
        Map<String, Integer> promissoryNoteCounts = sourcePlayer.getPromissoryNotes();
        List<String> promissoryNotes = new ArrayList<>(promissoryNoteCounts.keySet());
        if (promissoryNotes.isEmpty()) {
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), "No Promissory Notes in hand");
        }
        for (String pn : sourcePlayer.getPromissoryNotesInPlayArea()) {
            promissoryNotes.remove(pn);
        }
        Collections.shuffle(promissoryNotes, RandomHelper.current());
        String promissoryNoteId = promissoryNotes.getFirst();

        sourcePlayer.removePromissoryNote(promissoryNoteCounts.get(promissoryNoteId));
        sendPromissoryNoteInfo(game, sourcePlayer, false);
        MessageHelper.sendMessageToChannel(
                sourcePlayer.getCardsInfoThread(),
                "# " + sourcePlayer.getRepresentation() + " you lost the promissory note _"
                        + Mapper.getPromissoryNote(promissoryNoteId).getName() + "_.");

        targetPlayer.setPromissoryNote(promissoryNoteId);
        sendPromissoryNoteInfo(game, targetPlayer, false);

        MessageHelper.sendMessageToChannel(
                targetPlayer.getCardsInfoThread(),
                "# " + targetPlayer.getRepresentation() + " you gained the promissory note _"
                        + Mapper.getPromissoryNote(promissoryNoteId).getName() + "_.");
    }
}
