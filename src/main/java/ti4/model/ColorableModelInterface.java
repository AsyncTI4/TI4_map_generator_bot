package ti4.model;

public interface ColorableModelInterface<SELF extends ColorableModelInterface<SELF>> extends ModelInterface {
    boolean isDupe();

    default String baseAlias() {
        return getAlias();
    }

    boolean isColorable();

    SELF duplicateAndSetColor(ColorModel color);
}
