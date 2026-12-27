package app.bloodbeat;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.net.URL;
import java.util.Map;

/** The song and what can be asked for it. Nothing is asked until the player opens the song. */
record Order(JSONObject song, JSONArray questions) {
    /** {@code name} is the source's as people know it; {@code own} {@link Http#authority} of the addon that gave it. */
    record Stream(String url, Map<String, String> headers, String source, String name, long holds, String own) {}
    record Result(Stream stream, boolean offline) {}

    interface Ask {
        JSONObject answer(JSONObject question) throws IOException;
    }

    static Order read(String line) throws JSONException {
        JSONObject order = new JSONObject(line);
        return new Order(order.getJSONObject("song"), order.getJSONArray("ask"));
    }

    /** Offline when every question found no net: one source out of reach is not that. */
    Result resolve(Ask ask) throws IOException {
        boolean offline = questions.length() > 0;
        for (int i = 0; i < questions.length(); i++) {
            JSONObject question = questions.optJSONObject(i);
            if (question == null) continue;
            JSONObject answer = ask.answer(question);
            offline &= answer.optString("trouble").equals("offline");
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
                    return new Result(new Stream(url, Http.headers(stream), source, name, stream.optLong("holds"), own), false);
                } catch (IOException | JSONException | IllegalArgumentException e) {
                    // Not an address the player can open.
                }
            }
        }
        return new Result(null, offline);
    }
}
