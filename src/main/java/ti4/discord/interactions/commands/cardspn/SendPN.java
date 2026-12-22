package ti4.discord.interactions.commands.cardspn;

import java.util.Map;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.scrapyard.ScrapyardPromissoryHandler;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.PromissoryNoteHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.PromissoryNoteModel;
import ti4.service.actioncard.LieInWaitService;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.transaction.SendDebtService;

class SendPN extends GameStateSubcommand {

    public SendPN() {
        super(Constants.SEND_PN, "Send a promissory note to a player", true, true);
        addOptions(new OptionData(
                        OptionType.STRING,
                        Constants.PROMISSORY_NOTE_ID,
                        "Promissory note ID, which is found between (), or name/part of name")
                .setRequired(true));
        addOptions(new OptionData(OptionType.STRING, Constants.TARGET_FACTION_OR_COLOR, "Faction or Color")
                .setRequired(true)
                .setAutoComplete(true));
        addOptions(
                new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Source faction or color (default is you)")
                        .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Player player = getPlayer();
        String value =
                event.getOption(Constants.PROMISSORY_NOTE_ID).getAsString().toLowerCase();
        String id = null;
        int pnIndex;
        try {
            pnIndex = Integer.parseInt(value);
            for (Map.Entry<String, Integer> so : player.getPromissoryNotes().entrySet()) {
                if (so.getValue().equals(pnIndex)) {
                    id = so.getKey();
                }
            }
        } catch (Exception e) {
            boolean foundSimilarName = false;
            String cardName = "";
            for (Map.Entry<String, Integer> pn : player.getPromissoryNotes().entrySet()) {
                String pnName = Mapper.getPromissoryNote(pn.getKey()).getName();
                if (pnName != null) {
                    pnName = pnName.toLowerCase();
                    if (pnName.contains(value) || pn.getKey().contains(value)) {
                        if (foundSimilarName && !cardName.equals(pnName)) {
                            MessageHelper.sendMessageToEventChannel(
                                    event, Msg.of("transaction.command.multipleMatchesFounds"), getGame());
                            return;
                        }
                        id = pn.getKey();
                        foundSimilarName = true;
                        cardName = pnName;
                    }
                }
            }
        }

        if (id == null) {
            MessageHelper.sendMessageToEventChannel(event, Msg.of("transaction.command.noSuchId"), getGame());
            return;
        }
        PromissoryNoteModel pnModel = Mapper.getPromissoryNotes().get(id);
        if (pnModel == null) {
            MessageHelper.sendMessageToEventChannel(event, Msg.of("transaction.command.noSuchName"), getGame());
            return;
        }

        Game game = getGame();
        Player targetPlayer = CommandHelper.getOtherPlayerFromEvent(game, event);
        if (targetPlayer == null) {
            MessageHelper.replyToMessage(
                    event, Msg.of("common.command.unknownTarget").build(getGame()));
            return;
        }

        Player pnOwner = game.getPNOwner(id);
        boolean returningFromPlayArea = player.getPromissoryNotesInPlayArea().contains(id);
        if (returningFromPlayArea) {
            if (!targetPlayer.equals(pnOwner)) {
                MessageHelper.sendMessageToEventChannel(event, Msg.of("transaction.command.playAreaOwnerOnly"), game);
                return;
            }
        }
        ButtonHelperAbilities.pillageCheck(player, game);
        player.removePromissoryNote(id);
        ButtonHelperAbilities.pillageCheck(targetPlayer, game);
        if (!returningFromPlayArea) {
            LieInWaitService.check(player, targetPlayer, game);
        }
        targetPlayer.setPromissoryNote(id);
        if ("thpnscrapyard".equals(id)) {
            ScrapyardPromissoryHandler.offerUnusedCustomRigs(game, targetPlayer);
        }

        if (id.contains("dspnveld") && !targetPlayer.ownsPromissoryNote(id)) {
            PromissoryNoteHelper.resolvePNPlay(id, targetPlayer, game, event);
        }
        if (id.contains("blackops") && !targetPlayer.ownsPromissoryNote(id)) {
            PromissoryNoteHelper.resolvePNPlay(id, targetPlayer, game, event);
        }

        boolean placeDirectlyInPlayArea = pnModel.isPlayedDirectlyToPlayArea();
        if (placeDirectlyInPlayArea
                && !targetPlayer.equals(pnOwner)
                && !targetPlayer.isPlayerMemberOfAlliance(pnOwner)) {
            targetPlayer.addPromissoryNoteToPlayArea(id);
            if (pnOwner.hasUnlockedBreakthrough("vadenbt")) {
                if (game.getDebtPoolIcon(Constants.VADEN_DEBT_POOL) == null) {
                    game.setDebtPoolIcon(Constants.VADEN_DEBT_POOL, MiscEmojis.SharkLoan.toString());
                }
                SendDebtService.sendDebt(targetPlayer, pnOwner, 1, Constants.VADEN_DEBT_POOL);
                CommanderUnlockCheckService.checkPlayer(pnOwner, "vaden");
                MessageHelper.sendMessageToChannel(
                        targetPlayer.getCorrectChannel(),
                        targetPlayer.getRepresentationUnfogged() + ", you sent 1 debt token to "
                                + pnOwner.getFactionEmojiOrColor()
                                + ", for their \"Shark Loans\" pool, due to _High Security Vault_.");
            }
        }

        PromissoryNoteHelper.sendPromissoryNoteInfo(game, targetPlayer, false);
        PromissoryNoteHelper.sendPromissoryNoteInfo(game, player, false);

        String conditionalPNName = placeDirectlyInPlayArea ? "_" + pnModel.getName() + "_" : "a promissory note";
        Msg message = (placeDirectlyInPlayArea
                        ? Msg.of("transaction.command.sentToPlayArea").with("pn", Arg.raw(pnModel.getName()))
                        : Msg.of("transaction.command.sentToHand"))
                .with("player", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING))
                .with("pnEmoji", Arg.emoji(CardEmojis.PN))
                .with("target", Arg.player(targetPlayer, PlayerForm.REPRESENTATION_NO_PING));
        if (game.isFowMode()) {
            MessageHelper.sendMessageToChannel(targetPlayer.getPrivateChannel(), message, Lang.of(targetPlayer), game);
            MessageHelper.sendMessageToCorrectChannel(player, Msg.of("transaction.command.sent"));
        } else {
            MessageHelper.sendMessageToCorrectChannel(player, message);
        }

        // FoW specific pinging
        if (game.isFowMode()) {
            Msg extra = id.endsWith("_sftt") ? Msg.of("transaction.fow.scoresChanged") : null;
            FoWHelper.pingPlayersTransaction(
                    game,
                    player,
                    targetPlayer,
                    Msg.of("transaction.fow.object.promissoryNote")
                            .with("emoji", Arg.raw(String.valueOf(CardEmojis.PN)))
                            .with("name", Arg.raw(conditionalPNName)),
                    extra);
        }
    }
}
