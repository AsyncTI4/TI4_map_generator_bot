package ti4.discord.interactions.commands.draft.andcat;

import java.util.List;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.draft.draftables.AndcatReferenceCardsDraftable;

class AndcatDraftableModifyPackage extends GameStateSubcommand {

    AndcatDraftableModifyPackage() {
        super(Constants.DRAFT_ANDCAT_MODIFY_PACKAGE, "Modify a package in the draft", true, false);
        addOption(
                OptionType.INTEGER,
                Constants.PACKAGE_KEY_OPTION,
                "The key of the package to modify (just the number)",
                true,
                true);
        addOption(OptionType.STRING, Constants.FACTION, "The first faction in the package", true, true);
        addOption(OptionType.STRING, Constants.FACTION2, "The second faction in the package", true, true);
        addOption(OptionType.STRING, Constants.FACTION3, "The third faction in the package", true, true);
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        AndcatReferenceCardsDraftable draftable = AndcatDraftableGroup.getDraftable(event, getGame());
        if (draftable == null) {
            // Error already sent
            return;
        }
        List<String> factions = AndcatDraftableGroup.getFactionList(event);
        if (factions == null) {
            // Error message already sent
            return;
        }
        Integer packageKey = event.getOption(Constants.PACKAGE_KEY_OPTION, null, OptionMapping::getAsInt);
        if (!draftable.getReferenceCardPackages().containsKey(packageKey)) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.andcatDraftableModifyPackage.noPackageKeyExistsDraft")
                                            .with("packageKey", String.valueOf(packageKey)),
                                    Lang.of(getGame()),
                                    getGame()));
            return;
        }

        try {
            AndcatReferenceCardsDraftable.ReferenceCardPackage refPackage =
                    new AndcatReferenceCardsDraftable.ReferenceCardPackage(
                            packageKey, factions, null, null, null, null);
            draftable.getReferenceCardPackages().put(packageKey, refPackage);
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.andcatDraftableModifyPackage.modifiedPackageDraft")
                                            .with("packageKey", String.valueOf(packageKey))
                                            .with("factions", String.valueOf(factions)),
                                    Lang.of(getGame()),
                                    getGame()));
            draftable.validateState(getGame().getDraftManager());
        } catch (IllegalArgumentException e) {
            MessageHelper.sendMessageToChannel(event.getChannel(), e.getMessage());
        }
    }
}
