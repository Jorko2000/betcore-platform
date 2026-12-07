import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;

/** Tiny Java-only health probe; avoids requiring curl/wget in the JRE image. */
public final class HttpHealthCheck {
    private HttpHealthCheck() {}

    public static void main(String[] args) {
        if (args.length != 1) System.exit(2);
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) URI.create(args[0]).toURL().openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(2500);
            connection.setReadTimeout(2500);
            int status = connection.getResponseCode();
            if (status != 200) System.exit(1);
            try (InputStream input = connection.getInputStream()) {
                String body = new String(input.readAllBytes(), StandardCharsets.UTF_8);
                if (!body.matches("(?s).*\\\"status\\\"\\s*:\\s*\\\"UP\\\".*")) System.exit(1);
            }
        } catch (Exception exception) {
            System.exit(1);
        } finally {
            if (connection != null) connection.disconnect();
        }
    }
}
