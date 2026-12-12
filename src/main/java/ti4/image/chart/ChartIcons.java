package ti4.image.chart;

import java.awt.image.BufferedImage;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import ti4.image.io.ImageHelper;
import ti4.image.io.ImageResources;
import ti4.image.io.RemoteImages;

@UtilityClass
public class ChartIcons {

    public static BufferedImage faction(String faction, String emoji, int size) {
        if (StringUtils.isBlank(faction)) return null;
        String localIcon = ImageResources.faction(faction + ".png");
        if (localIcon != null) return ImageHelper.readScaled(localIcon, size, size);
        return StringUtils.isBlank(emoji) ? null : RemoteImages.emoji(emoji, size);
    }
}
