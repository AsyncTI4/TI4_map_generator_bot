package ti4.discord.interactions.commands.uncategorized;

import java.util.List;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import ti4.discord.interactions.commands.GameStateCommand;
import ti4.draft.FrankenDraft;
import ti4.helpers.RandomHelper;
import ti4.message.MessageHelper;
import ti4.model.FactionModel;

public class RollForFaction extends GameStateCommand {
    public RollForFaction() {
        super(false, true);
    }

    @Override
    public String getName() {
        return "roll_for_faction";
    }

    @Override
    public String getDescription() {
        return "Roll for a random faction from enabled sources";
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        List<FactionModel> factions = FrankenDraft.getAllFrankenLegalFactions(getGame());
        String message = factions.isEmpty()
                ? "No eligible factions are available."
                : "Random faction: " + RandomHelper.pickRandomFromList(factions).getFactionName() + ".";
        MessageHelper.sendMessageToChannel(
                getGame().isFowMode() ? getPlayer().getCorrectChannel() : event.getMessageChannel(), message);
    }
}
