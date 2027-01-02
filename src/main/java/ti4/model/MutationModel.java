package ti4.model;

import lombok.Data;
import ti4.model.Source.ComponentSource;

@Data
public class MutationModel implements ModelInterface {
    private String id;
    private String name;
    private String technology;
    private String text;
    private ComponentSource source;

    @Override
    public boolean isValid() {
        return id != null && name != null && technology != null && source != null;
    }

    @Override
    public String getAlias() {
        return id;
    }
}
