package subwise.ai;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Talks to the official ILMU AI API (OpenAI-compatible chat completions).
 *
 * - Reads the API key from config.txt (never hardcoded).
 * - Uses java.net.HttpURLConnection for the HTTP POST.
 * - Builds and parses JSON with plain String methods (indexOf/substring),
 *   no external JSON libraries.
 * - Throws AIServiceException when the key is missing, the network is
 *   unavailable, or the API request fails.
 * - Logs every successfully retrieved AI reply to ai_log.txt.
 */
public class AIHelper {

    private static final String ENDPOINT = "https://api.ilmu.ai/v1/chat/completions";
    private static final String MODEL = "ilmu-mini-v3.3";
    private static final String CONFIG_FILE = "config.txt";
    private static final String LOG_FILE = "ai_log.txt";
    private static final int CONNECT_TIMEOUT_MS = 8000;
    private static final int READ_TIMEOUT_MS = 30000;

    /**
     * Sends the prompt to ILMU and returns the assistant's reply text.
     *
     * @throws AIServiceException when the key is missing, the network is
     *                            unreachable, or the API returns an error.
     */
    public String ask(String prompt) throws AIServiceException {
        String apiKey = readApiKey();
        String requestBody = buildRequestBody(prompt);

        String responseBody = callApi(apiKey, requestBody);
        String reply = extractContent(responseBody);
        if (reply == null || reply.length() == 0) {
            throw new AIServiceException("The AI service returned an empty response.");
        }
        logReply(prompt, reply);
        return reply;
    }

    /**
     * Reads the Bearer API key from config.txt. The file must contain one
     * line like:  API_KEY=your-key-here
     * The key is never printed or logged anywhere.
     */
    private String readApiKey() throws AIServiceException {
        File file = new File(CONFIG_FILE);
        if (!file.exists()) {
            throw new AIServiceException(
                    "Missing API key: create config.txt in the project root "
                    + "(copy config.example.txt and add your ILMU API key).");
        }
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line = reader.readLine();
            while (line != null) {
                String trimmed = line.trim();
                if (trimmed.startsWith("API_KEY=")) {
                    String key = trimmed.substring("API_KEY=".length()).trim();
                    if (key.length() == 0 || key.startsWith("YOUR_")) {
                        throw new AIServiceException(
                                "The API key in config.txt is still a placeholder. "
                                + "Replace it with your real ILMU API key.");
                    }
                    return key;
                }
                line = reader.readLine();
            }
        } catch (IOException e) {
            throw new AIServiceException("Could not read config.txt: " + e.getMessage(), e);
        }
        throw new AIServiceException(
                "config.txt has no API_KEY= line. Add one with your ILMU API key.");
    }

    /**
     * Builds the OpenAI-compatible JSON request body using String methods.
     * The user prompt is JSON-escaped correctly (quotes, backslashes,
     * newlines, tabs and control characters).
     */
    private String buildRequestBody(String prompt) {
        String escapedPrompt = escapeJson(prompt);
        return "{\"model\":\"" + MODEL + "\","
                + "\"messages\":[{\"role\":\"user\",\"content\":\""
                + escapedPrompt + "\"}],"
                + "\"temperature\":0.7}";
    }

    /**
     * Escapes a String so it can safely be embedded in a JSON string value.
     */
    private String escapeJson(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(text.length() + 16);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '"' || c == '\\') {
                sb.append('\\').append(c);
            } else if (c == '\n') {
                sb.append("\\n");
            } else if (c == '\r') {
                sb.append("\\r");
            } else if (c == '\t') {
                sb.append("\\t");
            } else if (c < 0x20) {
                sb.append(String.format("\\u%04x", (int) c));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /**
     * Performs the HTTP POST with connection and read timeouts, and returns
     * the raw response body.
     */
    private String callApi(String apiKey, String requestBody) throws AIServiceException {
        HttpURLConnection connection = null;
        try {
            URL url = java.net.URI.create(ENDPOINT).toURL();
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(READ_TIMEOUT_MS);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setRequestProperty("Authorization", "Bearer " + apiKey);

            OutputStream out = connection.getOutputStream();
            out.write(requestBody.getBytes(StandardCharsets.UTF_8));
            out.flush();
            out.close();

            int status = connection.getResponseCode();
            if (status != 200) {
                String errorBody = readStream(connection.getErrorStream());
                throw new AIServiceException(
                        "The AI service returned HTTP " + status + ". Please try again later.");
            }
            return readStream(connection.getInputStream());
        } catch (java.net.UnknownHostException e) {
            throw new AIServiceException(
                    "No internet connection: could not reach the AI service.", e);
        } catch (java.net.SocketTimeoutException e) {
            throw new AIServiceException(
                    "The AI service took too long to respond. Please try again.", e);
        } catch (IOException e) {
            throw new AIServiceException(
                    "Could not connect to the AI service: " + e.getMessage(), e);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /**
     * Reads an HTTP stream fully into one String. Returns "" for a null stream.
     */
    private String readStream(java.io.InputStream stream) throws IOException {
        if (stream == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader =
                new BufferedReader(new java.io.InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line = reader.readLine();
            while (line != null) {
                sb.append(line);
                line = reader.readLine();
            }
        }
        return sb.toString();
    }

    /**
     * Extracts choices[0].message.content from the OpenAI-compatible
     * chat completions response using plain String methods. No external
     * JSON library is used.
     */
    private String extractContent(String responseBody) {
        if (responseBody == null) {
            return null;
        }

        // Find the content field of the first message.
        int contentKey = responseBody.indexOf("\"content\"");
        if (contentKey < 0) {
            return null;
        }
        int quoteStart = responseBody.indexOf('"', contentKey + "\"content\"".length());
        // Skip possible whitespace between "content": and the value.
        int scan = contentKey + "\"content\"".length();
        while (scan < responseBody.length()) {
            char c = responseBody.charAt(scan);
            if (c == '"') {
                quoteStart = scan;
                break;
            }
            if (c != ' ' && c != ':') {
                // Unexpected character before the value; treat as missing.
                return null;
            }
            scan++;
        }
        if (quoteStart < 0) {
            return null;
        }

        // Walk forward, honouring escape sequences, to find the closing quote.
        StringBuilder value = new StringBuilder();
        int i = quoteStart + 1;
        while (i < responseBody.length()) {
            char c = responseBody.charAt(i);
            if (c == '\\') {
                if (i + 1 >= responseBody.length()) {
                    return null;
                }
                char next = responseBody.charAt(i + 1);
                if (next == 'n') {
                    value.append('\n');
                } else if (next == 't') {
                    value.append('\t');
                } else if (next == 'r') {
                    value.append('\r');
                } else if (next == '"') {
                    value.append('"');
                } else if (next == '\\') {
                    value.append('\\');
                } else if (next == '/') {
                    value.append('/');
                } else if (next == 'u') {
                    if (i + 5 >= responseBody.length()) {
                        return null;
                    }
                    try {
                        int code = Integer.parseInt(
                                responseBody.substring(i + 2, i + 6), 16);
                        value.append((char) code);
                    } catch (NumberFormatException e) {
                        return null;
                    }
                    i += 6;
                    continue;
                } else {
                    value.append(next);
                }
                i += 2;
            } else if (c == '"') {
                // Closing quote of the content value.
                return value.toString();
            } else {
                value.append(c);
                i++;
            }
        }
        return null;
    }

    /**
     * Appends every AI reply shown to the user to ai_log.txt.
     * The API key is never written to the log.
     */
    private void logReply(String prompt, String reply) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(LOG_FILE, true))) {
            writer.write("==== " + new java.util.Date() + " ====");
            writer.newLine();
            writer.write("PROMPT: " + prompt);
            writer.newLine();
            writer.write("REPLY: " + reply);
            writer.newLine();
            writer.newLine();
        } catch (IOException e) {
            // Logging must never break the app; report on console only.
            System.out.println("AIHelper: could not write to ai_log.txt: " + e.getMessage());
        }
    }
}
