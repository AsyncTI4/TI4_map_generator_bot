package ti4.helpers;

import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.website.EgressClientManager;

public final class URLReaderHelper {

    private static final int MAX_FILE_SIZE_BYTES = 500_000; // 500 kB

    public static String readFromURL(String url, MessageChannel feedbackChannel) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();

            HttpResponse<byte[]> response =
                    EgressClientManager.getHttpClient().send(request, HttpResponse.BodyHandlers.ofByteArray());

            if (response.statusCode() != 200) {
                MessageHelper.sendMessageToChannel(
                        feedbackChannel,
                        Texts.getBean()
                                .render(
                                        Msg.of("common.uRLReader.httpError")
                                                .with("response", String.valueOf(response.statusCode())),
                                        Lang.forChannel(feedbackChannel),
                                        null));
                return null;
            }

            byte[] body = response.body();
            if (body.length > MAX_FILE_SIZE_BYTES) {
                MessageHelper.sendMessageToChannel(
                        feedbackChannel,
                        Texts.getBean()
                                .render(
                                        Msg.of("common.uRLReader.fileExceedsMaxAllowedSize")
                                                .with("mAX", String.valueOf(MAX_FILE_SIZE_BYTES)),
                                        Lang.forChannel(feedbackChannel),
                                        null));
                return null;
            }

            return new String(body, StandardCharsets.UTF_8);
        } catch (Exception e) {
            MessageHelper.sendMessageToChannel(
                    feedbackChannel,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.uRLReader.errorFetchingUrl")
                                            .with("error", String.valueOf(e.getMessage())),
                                    Lang.forChannel(feedbackChannel),
                                    null));
            return null;
        }
    }
}
