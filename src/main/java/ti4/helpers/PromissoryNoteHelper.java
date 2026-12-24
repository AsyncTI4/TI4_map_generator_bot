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
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.axis.AxisPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.ghoti.GhotiPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.nivyn.NivynPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.bloom.BloomPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.crystellum.CrystellumPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.deep.DeepPromissoryHandler;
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
import ti4.discord.interactions.buttons.handlers.faction.thundersedge.firmament.ObsidianPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TheodisiMonumentsHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.thundersedge.TeHelperPromissories;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.PromissoryNoteModel;
import ti4.model.TemporaryCombatModifierModel;
import ti4.service.abilities.MahactTokenService;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.ColorEmojis;
import ti4.service.emoji.MiscEmojis;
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
        SupportedLanguage lang = Lang.of(player);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                getPromissoryNoteCardInfo(game, player, longFormat, false, lang),
                getPNButtons(game, player, lang));
    }

    public static void sendPromissoryNoteInfo(
            Game game, Player player, boolean longFormat, GenericInteractionCreateEvent event) {
        checkAndAddPNs(game, player);
        game.checkPromissoryNotes();
        MessageHelper.sendMessageToPlayerCardsInfoThread(
                player, withPlayer(Msg.of("transaction.pn.info.refreshed"), player, PlayerForm.REPRESENTATION_NO_PING));
        sendPromissoryNoteInfo(game, player, longFormat);
    }

    public static String getPromissoryNoteCardInfo(
            Game game, Player player, boolean longFormat, boolean excludePlayArea) {
        return getPromissoryNoteCardInfo(game, player, longFormat, excludePlayArea, SupportedLanguage.EN);
    }

    public static String getPromissoryNoteCardInfo(
            Game game, Player player, boolean longFormat, boolean excludePlayArea, SupportedLanguage lang) {
        StringBuilder sb = new StringBuilder();

        // PROMISSORY NOTES
        sb.append(text(Msg.of("transaction.pn.info.handHeader"), lang, game)).append('\n');
        int index = 1;
        Map<String, Integer> promissoryNotes = player.getPromissoryNotes();
        List<String> promissoryNotesInPlayArea = player.getPromissoryNotesInPlayArea();
        List<String> genericPromissoryNotes = Mapper.getColorPromissoryNoteIDs(game, player.getColor());

        if (promissoryNotes.isEmpty()) {
            return text(Msg.of("transaction.pn.info.empty"), lang, game);
        } else {
            for (Map.Entry<String, Integer> pn : promissoryNotes.entrySet()) {
                if (!promissoryNotesInPlayArea.contains(pn.getKey())) {
                    PromissoryNoteModel pnModel = Mapper.getPromissoryNotes().get(pn.getKey());
                    sb.append(index)
                            .append("\\. ")
                            .append(CardEmojis.PN)
                            .append("  _")
                            .append(pnModel.localizedName(lang))
                            .append("_ ");
                    index++;
                    Player pnOwner = game.getPNOwner(pn.getKey());
                    if (pnOwner == null) {
                        MessageHelper.sendMessageToChannel(
                                player.getCardsInfoThread(), noOwnerMessage(player, pn), lang, game);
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
                        .append(text(Msg.of("transaction.pn.info.playAreaHeader"), lang, game))
                        .append('\n');
                if (promissoryNotesInPlayArea.isEmpty()) {
                    sb.append(text(Msg.of("transaction.pn.info.playAreaEmpty"), lang, game));
                } else {
                    for (Map.Entry<String, Integer> pn : promissoryNotes.entrySet()) {
                        if (promissoryNotesInPlayArea.contains(pn.getKey())) {
                            PromissoryNoteModel pnModel =
                                    Mapper.getPromissoryNotes().get(pn.getKey());
                            sb.append(index)
                                    .append("\\. ")
                                    .append(CardEmojis.PN)
                                    .append("  _")
                                    .append(pnModel.localizedName(lang))
                                    .append("_ ");
                            index++;
                            Player pnOwner = game.getPNOwner(pn.getKey());
                            if (pnOwner == null) {
                                MessageHelper.sendMessageToChannel(
                                        player.getCardsInfoThread(), noOwnerMessage(player, pn), lang, game);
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

    private static List<Button> getPNButtons(Game game, Player player, SupportedLanguage lang) {
        List<Button> buttons = new ArrayList<>();
        for (String pnShortHand : player.getPromissoryNotes().keySet()) {
            if (player.getPromissoryNotesInPlayArea().contains(pnShortHand)
                    || BrynfolkPromissoryHandler.isAlthingBarristers(pnShortHand)) {
                continue;
            }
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
                transact = Buttons.green("resolvePNPlay_" + pnShortHand, fogPlayLabel(owner, pnShortHand), lang);
            } else {
                transact = Buttons.green(
                                "resolvePNPlay_" + pnShortHand,
                                Msg.of("transaction.pn.play.button")
                                        .with("pn", Arg.model(ModelType.PROMISSORY_NOTE, pnShortHand)),
                                lang)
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
        Player owner = game.getPNOwner(id);
        boolean keepingPromissoryNote = XinPnHandler.consumeReplacedReturn(game, player, id);
        keepingPromissoryNote |= KaltrimBreakthroughHandler.consumeEchoOperativesReturn(game, player, id);

        boolean wouldReturnPromissoryNote = !pn.getPlayArea()
                || (player.isPlayerMemberOfAlliance(owner) && !NivynPromissoryHandler.NOTE.equalsIgnoreCase(id));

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
        if (pn.getPlayArea()
                && (!player.isPlayerMemberOfAlliance(owner) || NivynPromissoryHandler.NOTE.equalsIgnoreCase(id))) {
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
            if (game.getDebtPoolIcon(Constants.VADEN_DEBT_POOL) == null) {
                game.setDebtPoolIcon(Constants.VADEN_DEBT_POOL, MiscEmojis.SharkLoan.toString());
            }
            SendDebtService.sendDebt(player, owner, 1, Constants.VADEN_DEBT_POOL);
            CommanderUnlockCheckService.checkPlayer(owner, "vaden");
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationUnfogged() + ", you sent 1 debt token to " + owner.getFactionEmojiOrColor()
                            + ", for their \"Shark Loans\" pool, due to _High Security Vault_.");
        }

        String emojiToUse = game.isFowMode() ? "" : owner.getFactionEmoji();
        Msg played = withPlayer(Msg.of("transaction.pn.played"), player, PlayerForm.REPRESENTATION)
                .with("pn", Arg.model(ModelType.PROMISSORY_NOTE, id));
        SupportedLanguage language = Lang.forCorrectChannel(player);
        MessageEmbed pnEmbed = pn.getRepresentationEmbed(language);

        // Send the message up top before "resolving" so that buttons are at the bottom
        MessageHelper.sendMessageToChannelWithEmbed(player.getCorrectChannel(), text(played, language, game), pnEmbed);
        if (game.isFowMode()) {
            // Fog of war ping for extra visibility
            FoWHelper.pingAllPlayersWithFullStats(game, event, player, text(played, Lang.of(game), game));
        }
        // And refresh cards info
        sendPromissoryNoteInfo(game, player, false);
        if (!"malevolency".equalsIgnoreCase(id)) {
            sendPromissoryNoteInfo(game, owner, false);
            MessageHelper.sendMessageToChannel(
                    owner.getCardsInfoThread(),
                    withPlayer(Msg.of("transaction.pn.played.ownerNotice"), owner, PlayerForm.UNFOGGED)
                            .with("pn", Arg.model(ModelType.PROMISSORY_NOTE, id)),
                    Lang.of(owner),
                    game);
        }

        if (AxisPromissoryHandler.NOTE.equalsIgnoreCase(id)) {
            AxisPromissoryHandler.applyProduction(player);
        }
        if (GhotiPromissoryHandler.NOTE.equalsIgnoreCase(id)) {
            GhotiPromissoryHandler.offerSystems(game, player);
        }
        if (NivynPromissoryHandler.NOTE.equalsIgnoreCase(id)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing()
                            + " may ignore the effects of each anomaly during this tactical action using _Nivyn Guidance_.");
        }
        if ("dspnfree".equalsIgnoreCase(id)) {
            List<Button> buttons = Helper.getPlaceUnitButtons(
                    event,
                    player,
                    game,
                    game.getTileByPosition(game.getCurrentActiveSystem()),
                    "freeSystemsPn",
                    "place");

            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentation() + ", use the buttons to produce up to 2 ships using _Broadcast Teams_.",
                    buttons);
        }
        if ("bepncryst".equalsIgnoreCase(id)) {
            CrystellumPromissoryHandler.resolveFracture(game, player, event);
        }
        if ("bepnbloom".equalsIgnoreCase(id)) {
            BloomPromissoryHandler.offerStarterCulture(game, player);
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
            List<Button> buttons = new ArrayList<>(ButtonHelperFactionSpecific.getCreussIFFTypeOptions(game));
            MessageHelper.sendMessageToCorrectChannelWithButtons(
                    player,
                    withPlayer(Msg.of("transaction.pn.creussIff.prompt"), player, PlayerForm.UNFOGGED),
                    buttons);
        }

        if ("sever".equalsIgnoreCase(id)) {
            List<Button> buttons = new ArrayList<>(ButtonHelperFactionSpecific.getSeverLocationOptions(game, player));
            MessageHelper.sendMessageToCorrectChannelWithButtons(
                    player, withPlayer(Msg.of("transaction.pn.sever.prompt"), player, PlayerForm.UNFOGGED), buttons);
        }
        if ("greyfire".equalsIgnoreCase(id)) {
            List<Button> buttons = ButtonHelperFactionSpecific.getGreyfireButtons(game);
            MessageHelper.sendMessageToCorrectChannelWithButtons(
                    player, withPlayer(Msg.of("transaction.pn.greyfire.prompt"), player, PlayerForm.UNFOGGED), buttons);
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
                    channel, Msg.of("common.game.removeCommand").build(game), buttons);
        }
        if ("ragh".equalsIgnoreCase(id)) {
            MessageHelper.sendMessageToCorrectChannelWithButtons(
                    player,
                    withPlayer(Msg.of("transaction.pn.raghsCall.prompt"), player, PlayerForm.UNFOGGED),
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
            MessageHelper.sendMessageToCorrectChannel(
                    player,
                    withPlayer(Msg.of("transaction.pn.blackOps.gained"), player, PlayerForm.UNFOGGED)
                            .with("change", Arg.raw(ms)));
            List<Button> buttons = ButtonHelper.getGainCCButtons(player);
            MessageHelper.sendMessageToCorrectChannelWithButtons(
                    player,
                    withPlayer(Msg.of("transaction.pn.blackOps.gainTokens"), player, PlayerForm.UNFOGGED)
                            .with("tokens", Arg.raw(player.getCCRepresentation())),
                    buttons);
            game.setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation());
            ActionCardHelper.sendPlotCardInfo(game, owner);
            MessageHelper.sendMessageToChannel(
                    owner.getCardsInfoThread(),
                    withPlayer(Msg.of("transaction.pn.blackOps.ownerPlot"), owner, PlayerForm.REPRESENTATION)
                            .with("actor", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING)),
                    Lang.of(owner),
                    game);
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
                MessageHelper.sendMessageToCorrectChannel(
                        owner,
                        withPlayer(Msg.of("transaction.pn.militarySupport.lostToken"), owner, PlayerForm.UNFOGGED));
            } else {
                MessageHelper.sendMessageToCorrectChannel(
                        owner,
                        withPlayer(Msg.of("transaction.pn.militarySupport.noToken"), owner, PlayerForm.UNFOGGED));
            }
            MessageHelper.sendMessageToCorrectChannelWithButtons(
                    player,
                    withPlayer(Msg.of("transaction.pn.militarySupport.drop"), player, PlayerForm.UNFOGGED),
                    buttons);
        }
        if ("malevolency".equalsIgnoreCase(id)) {
            ObsidianPromissoryHandler.resolvePlay(game, player, event);
        }
        if (!"agendas_absol".equals(game.getAgendaDeckID()) && id.endsWith("_ps") && !id.contains("absol")) {
            if (game.playerHasLeaderUnlockedOrAlliance(owner, "xxchacommander")) {
                MessageHelper.sendMessageToCorrectChannel(
                        owner,
                        withPlayer(
                                Msg.of("transaction.pn.politicalSecret.xxchaCommander"), owner, PlayerForm.UNFOGGED));
            } else {
                MessageHelper.sendMessageToCorrectChannel(
                        owner, withPlayer(Msg.of("transaction.pn.politicalSecret.noVote"), owner, PlayerForm.UNFOGGED));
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
            MessageHelper.sendMessageToCorrectChannel(
                    player, withPlayer(Msg.of("transaction.pn.firesOfTheGashlai.warSun"), player, PlayerForm.UNFOGGED));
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
            Msg ownerNotice = withPlayer(Msg.of("transaction.pn.tradeAgreement.played"), owner, PlayerForm.UNFOGGED);
            Msg gained = game.isFowMode()
                    ? withPlayer(Msg.of("transaction.pn.tradeAgreement.gainedFog"), player, PlayerForm.UNFOGGED)
                            .with("oldTg", Arg.count(oldTGs))
                            .with("newTg", Arg.count(oldTGs + comms))
                    : withPlayer(Msg.of("transaction.pn.tradeAgreement.gained"), player, PlayerForm.UNFOGGED)
                            .with("owner", Arg.player(owner, PlayerForm.UNFOGGED))
                            .with("commodities", Arg.count(comms))
                            .with("oldTg", Arg.count(oldTGs))
                            .with("newTg", Arg.count(oldTGs + comms));
            player.setTg(oldTGs + comms);
            ButtonHelperFactionSpecific.resolveDarkPactCheck(game, owner, player, owner.getCommoditiesTotal());
            ButtonHelperAbilities.pillageCheck(player, game);
            MessageHelper.sendMessageToCorrectChannel(owner, ownerNotice);
            MessageHelper.sendMessageToCorrectChannel(player, gained);
        }
        if (("favor".equalsIgnoreCase(id))) {
            if (owner.getStrategicCC() > 0) {
                owner.setStrategicCC(owner.getStrategicCC() - 1);
                Msg reducedMsg =
                        withPlayer(Msg.of("transaction.pn.politicalFavor.tokenRemoved"), owner, PlayerForm.UNFOGGED);
                if (game.isFowMode()) {
                    MessageHelper.sendMessageToChannel(owner.getPrivateChannel(), reducedMsg, Lang.of(owner), game);
                } else {
                    MessageHelper.sendMessageToChannel(game.getMainGameChannel(), reducedMsg, game);
                }
                AgendaHelper.revealAgenda(event, false, game, game.getMainGameChannel());
                MessageHelper.sendMessageToChannel(
                        game.getMainGameChannel(), Msg.of("transaction.pn.politicalFavor.discarded"), game);
            } else if ("xxcha".equalsIgnoreCase(owner.getFaction())) {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Msg.of("transaction.pn.politicalFavor.xxchaNoToken"),
                        Lang.forCorrectChannel(player),
                        game);
            } else {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        Msg.of("transaction.pn.politicalFavor.ownerNoToken"),
                        Lang.forCorrectChannel(player),
                        game);
            }
        }
        if (("viability_political_favor".equalsIgnoreCase(id))) {
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(), " _Political Favor_ has been played to discard the current agenda.");

            AgendaHelper.revealAgenda(event, false, game, game.getMainGameChannel());

            game.setStoredValue("viabilityFavorXxcha", owner.getFaction());
        }
        if (("scepter".equalsIgnoreCase(id))) {
            MessageHelper.sendMessageToCorrectChannelWithButtons(
                    player,
                    withPlayer(Msg.of("transaction.pn.scepterOfDominion.prompt"), player, PlayerForm.UNFOGGED),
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
                    text(
                            withPlayer(Msg.of("transaction.pn.keleresRider.prompt"), player, PlayerForm.REPRESENTATION),
                            Lang.forCorrectChannel(player),
                            game),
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
                SupportedLanguage lang = Lang.forCorrectChannel(player);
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
                        Button transact = Buttons.blue(
                                factionChecker + "purge_Frags_CRF_" + x,
                                fragmentLabel(Msg.of("transaction.pn.blackMarketForgery.cultural.button"), x),
                                lang);
                        purgeFragButtons.add(transact);
                    }
                }
                if (industrialFragments + supermassiveIndustrial > numToBeat) {
                    for (int x = Math.max(1, numToBeat - supermassiveIndustrial + 1);
                            (x < industrialFragments + 1 && x < 4);
                            x++) {
                        Button transact = Buttons.green(
                                factionChecker + "purge_Frags_IRF_" + x,
                                fragmentLabel(Msg.of("transaction.pn.blackMarketForgery.industrial.button"), x),
                                lang);
                        purgeFragButtons.add(transact);
                    }
                }
                if (hazardousFragments + supermassiveHazardous > numToBeat) {
                    for (int x = Math.max(1, numToBeat - supermassiveHazardous + 1);
                            (x < hazardousFragments + 1 && x < 4);
                            x++) {
                        Button transact = Buttons.red(
                                factionChecker + "purge_Frags_HRF_" + x,
                                fragmentLabel(Msg.of("transaction.pn.blackMarketForgery.hazardous.button"), x),
                                lang);
                        purgeFragButtons.add(transact);
                    }
                }

                if (frontierFragments > 0) {
                    for (int x = 1; x < frontierFragments + 1; x++) {
                        Button transact = Buttons.gray(
                                factionChecker + "purge_Frags_URF_" + x,
                                fragmentLabel(Msg.of("transaction.pn.blackMarketForgery.frontier.button"), x),
                                lang);
                        purgeFragButtons.add(transact);
                    }
                }
                purgeFragButtons.addAll(
                        ButtonHelperExplore.getSupermassiveFragmentPurgeButtons(player, factionChecker));
                TheodisiMonumentsHandler.addAsterithRelicPurgeButtons(game, player, purgeFragButtons);
                Button transact2 = Buttons.red(
                        factionChecker + "drawRelicFromFrag",
                        Msg.of("transaction.pn.blackMarketForgery.drawRelic.button"),
                        lang);
                if (player.hasAbility("a_new_edifice")) {
                    transact2 = Buttons.red(factionChecker + "drawRelicFromFrag", "Finish Purging and Explore");
                }
                purgeFragButtons.add(transact2);
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        Msg.of("transaction.pn.blackMarketForgery.prompt"),
                        lang,
                        game,
                        purgeFragButtons);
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
            Button transact2 = Buttons.green("gain_CC", Msg.of("common.game.gainCommand.button"), Lang.of(game));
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
                    Msg.of("transaction.pn.combatModifier"),
                    Lang.forCorrectChannel(player),
                    game);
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
        SupportedLanguage lang = Lang.of(targetPlayer);
        StringBuilder sb = new StringBuilder();
        sb.append(text(
                        Msg.of("transaction.pn.showAll.header")
                                .with("game", Arg.raw(game.getName()))
                                .with("name", Arg.raw(player.getUserName())),
                        lang,
                        game))
                .append('\n');
        List<String> promissoryNotes =
                new ArrayList<>(player.getPromissoryNotes().keySet());
        Collections.shuffle(promissoryNotes, RandomHelper.current());
        int index = 1;
        for (String id : promissoryNotes) {
            sb.append(text(
                            Msg.of("transaction.pn.showAll.entry")
                                    .with("index", Arg.raw(String.valueOf(index)))
                                    .with(
                                            "pn",
                                            Arg.raw(Mapper.getPromissoryNote(id).getName()))
                                    .with("owner", Arg.raw(game.getPNOwner(id).getFactionEmojiOrColor())),
                            lang,
                            game))
                    .append('\n');
            index++;
        }

        MessageHelper.sendMessageToPlayerCardsInfoThread(targetPlayer, sb.toString());
        MessageHelper.sendMessageToPlayerCardsInfoThread(player, Msg.of("transaction.pn.showAll.done"));
    }

    public void sendRandom(GenericInteractionCreateEvent event, Game game, Player sourcePlayer, Player targetPlayer) {
        Map<String, Integer> promissoryNoteCounts = sourcePlayer.getPromissoryNotes();
        List<String> promissoryNotes = new ArrayList<>(promissoryNoteCounts.keySet());
        if (promissoryNotes.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), Msg.of("transaction.pn.sendRandom.empty"), Lang.of(event, game), game);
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
                lostMessage(
                        sourcePlayer, Mapper.getPromissoryNote(promissoryNoteId).getName()),
                Lang.of(sourcePlayer),
                game);

        targetPlayer.setPromissoryNote(promissoryNoteId);
        sendPromissoryNoteInfo(game, targetPlayer, false);

        MessageHelper.sendMessageToChannel(
                targetPlayer.getCardsInfoThread(),
                gainedMessage(
                        targetPlayer, Mapper.getPromissoryNote(promissoryNoteId).getName()),
                Lang.of(targetPlayer),
                game);
    }

    public static Msg lostMessage(Player player, String pnName) {
        return withPlayer(Msg.of("transaction.pn.lost"), player, PlayerForm.REPRESENTATION)
                .with("pn", Arg.raw(pnName));
    }

    public static Msg gainedMessage(Player player, String pnName) {
        return withPlayer(Msg.of("transaction.pn.gained"), player, PlayerForm.REPRESENTATION)
                .with("pn", Arg.raw(pnName));
    }

    private static Msg noOwnerMessage(Player player, Map.Entry<String, Integer> pn) {
        return withPlayer(Msg.of("transaction.pn.info.noOwner"), player, PlayerForm.REPRESENTATION)
                .with("id", Arg.raw(pn.getKey()))
                .with("number", Arg.raw(String.valueOf(pn.getValue())));
    }

    private static Msg fogPlayLabel(Player owner, String pnID) {
        Arg.Value name = Arg.model(ModelType.PROMISSORY_NOTE, pnID);
        if (isFactionPromissoryNote(pnID)) {
            return Msg.of("transaction.pn.play.button").with("pn", name);
        }
        return Msg.of("transaction.pn.play.colored.button")
                .with("color", Arg.raw(owner.getColor()))
                .with("pn", name);
    }

    private static Msg fragmentLabel(Msg label, int count) {
        return label.with("count", Arg.raw(String.valueOf(count)));
    }

    private static Msg withPlayer(Msg msg, Player player, PlayerForm form) {
        return msg.with("player", Arg.player(player, form));
    }

    private static String text(Msg msg, SupportedLanguage lang, Game game) {
        return msg.build(lang);
    }
}
