package app.bloodbeat;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.net.URL;
import java.util.Map;

/** The song and what can be asked for it. Nothing is asked until the player opens the song. */
record Order(JSONObject song, JSONArray questions, String by) {
    /** {@code name} is the source's as people know it; {@code own} {@link Http#authority} of the addon that gave it. */
    record Stream(String url, Map<String, String> headers, String source, String name, long holds, String own, String mime,
            JSONObject question) {}
    record Result(Stream stream, boolean offline) {}

    interface Ask {
        JSONObject answer(JSONObject question) throws IOException;
    }

    static Order read(String line) throws JSONException {
        JSONObject order = new JSONObject(line);
        return new Order(order.getJSONObject("song"), order.getJSONArray("ask"), order.optString("by"));
    }

    /**
     * Offline when every question found no net: one source out of reach is not that. {@code pastTorbox}: TorBox's file
     * would not play, so the song's own source, asked after it, has its turn.
     */
    Result resolve(Ask ask, boolean pastTorbox) throws IOException {
        return resolve(ask, pastTorbox, false);
    }

    Result resolveDownload(Ask ask) throws IOException {
        return resolve(ask, false, true);
    }

    private Result resolve(Ask ask, boolean pastTorbox, boolean stopOnError) throws IOException {
        boolean offline = questions.length() > 0;
        for (int i = 0; i < questions.length(); i++) {
            JSONObject question = questions.optJSONObject(i);
            if (question == null || pastTorbox && question.optString("source").equals("torbox")) continue;
            JSONObject answer = ask.answer(question);
            String trouble = answer.optString("trouble");
            offline &= trouble.equals("offline");
            if (stopOnError && !trouble.isEmpty() && !trouble.equals("nothing")) throw new DownloadBody.Fault(switch (trouble) {
                case "offline" -> "source_offline";
                case "unreadable" -> "source_unreadable";
                case "key" -> "source_key";
                default -> "source_refused";
            });
            JSONObject found = answer.optJSONObject("found");
            JSONArray streams = found == null ? null : found.optJSONArray("streams");
            for (int j = 0; streams != null && j < streams.length(); j++) {
                JSONObject stream = streams.optJSONObject(j);
                if (stream == null) continue;
                try {
                    String source = question.optString("source");
                    // An addon's sound is fetched by `Watched`, which has its own way through the `fake` build's wire.
                    String url = source.equals("eclipse") ? stream.getString("url") : Wire.to(stream.getString("url"));
                    Http.address(url);
                    JSONObject addon = question.optJSONObject("addon");
                    String name = source.equals("youtube") ? "YouTube Music" : source.equals("torbox") ? "TorBox" : addon == null ? "" : addon.optString("name");
                    String own = addon == null ? "" : Http.authority(new URL(addon.optString("base")));
                    return new Result(new Stream(url, Http.headers(stream), source, name, stream.optLong("holds"), own,
                            stream.optString("mime"), question), false);
                } catch (IOException | JSONException | IllegalArgumentException e) {
                    // Not an address the player can open.
                }
            }
            if (stopOnError && streams != null && streams.length() > 0) throw new DownloadBody.Fault("source_address");
        }
        return new Result(null, offline);
    }
}
