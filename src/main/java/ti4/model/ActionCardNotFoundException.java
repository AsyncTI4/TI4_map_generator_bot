package ti4.model;

public final class ActionCardNotFoundException extends IllegalStateException {
    private final String cardId;

    public ActionCardNotFoundException(String cardId) {
        super("The bot could not find a required action card.");
        this.cardId = cardId;
    }

    @Override
    public String toString() {
        return getClass().getName() + ": Action card not found: " + cardId;
    }
}
