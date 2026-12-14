package ti4.discord.interactions.commands.draft.andcat;

import java.util.List;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.draft.AndcatReferenceCardsMessageHelper;
import ti4.service.draft.DraftChoice;
import ti4.service.draft.DraftManager;
import ti4.service.draft.draftables.AndcatReferenceCardsDraftable;
import ti4.service.draft.draftables.AndcatReferenceCardsDraftable.ReferenceCardPackage;

class AndcatDraftableClearPlayerChoices extends GameStateSubcommand {

    AndcatDraftableClearPlayerChoices() {
        super(Constants.DRAFT_ANDCAT_CLEAR_PLAYER_CHOICES, "Clear player choices", true, true);
        addOption(OptionType.USER, Constants.PLAYER, "Player to clear choices for", true);
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        DraftManager draftManager = getGame().getDraftManager();
        AndcatReferenceCardsDraftable draftable = AndcatDraftableGroup.getDraftable(event, getGame());
        if (draftable == null) {
            // Error already sent
            return;
        }

        Player player = getPlayer();
        if (!draftManager.getPlayerStates().containsKey(player.getUserID())) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(), "Player " + player.getRepresentationNoPing() + " is not part of the draft.");
            return;
        }
        List<DraftChoice> picks = draftManager.getPlayerPicks(player.getUserID(), draftable.getType());
        if (picks.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    "Player " + player.getRepresentationNoPing() + " has not made any picks for " + draftable.getType()
                            + " yet.");
            return;
        }
        ReferenceCardPackage refPackage =
                draftable.getPackageByChoiceKey(picks.getFirst().choiceKey());
        if (refPackage == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.andcatDraftableClearPlayerChoices.couldNotFindPackagePlayer")
                                            .with("player", String.valueOf(player.getRepresentationNoPing())),
                                    Lang.of(getGame()),
                                    getGame()));
            return;
        }

        ReferenceCardPackage updatedPackage =
                new ReferenceCardPackage(refPackage.key(), refPackage.factions(), null, null, null, false);
        draftable.getReferenceCardPackages().put(refPackage.key(), updatedPackage);
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("setup.andcatDraftableClearPlayerChoices.clearedChoicesPlayerPackage")
                                        .with("player", String.valueOf(player.getRepresentationNoPing()))
                                        .with("refPackage", String.valueOf(refPackage.key())),
                                Lang.of(getGame()),
                                getGame()));

        AndcatReferenceCardsMessageHelper refPackageMessageHelper = new AndcatReferenceCardsMessageHelper(draftable);
        refPackageMessageHelper.updatePackageButtons(event, draftManager, player, updatedPackage);
        refPackageMessageHelper.updatePackagePickSummary(draftManager);
    }
}
