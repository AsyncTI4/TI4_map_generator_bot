package ti4.logging;

final class SlashCommandEventLog extends AbstractEventLog {

    SlashCommandEventLog(LogOrigin source, String responseText) {
        super(source, responseText);
    }

    @Override
    String getChannelName() {
        return "slash-command-log";
    }

    @Override
    String getThreadName() {
        return null;
    }

    @Override
    String getMessagePrefix() {
        return "Response: ";
    }
}
