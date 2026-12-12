package ti4.model;

import net.dv8tion.jda.api.entities.MessageEmbed;
import ti4.i18n.SearchText;
import ti4.model.Source.ComponentSource;

public interface EmbeddableModel {
    ComponentSource getSource();

    MessageEmbed getRepresentationEmbed();

    boolean search(String searchString);

    String getAutoCompleteName();

    String getNameRepresentation();

    default boolean search(String searchString, ComponentSource searchSource) {
        return (searchSource == null || (getSource() != null && getSource() == searchSource))
                && (searchString == null
                        || search(searchString.toLowerCase())
                        || (this instanceof ModelInterface model
                                && SearchText.hasCyrillic(searchString)
                                && Mapper.getLocalizedText().matchesRussianName(model, searchString)));
    }

    default boolean searchSource(ComponentSource searchSource) {
        return (searchSource == null || (getSource() != null && getSource() == searchSource));
    }
}
