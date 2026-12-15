package com.nimmerland.pokemoninfo;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Cobblemon's JsonDataRegistry uses the file stem, even inside generation folders. */
final class OriginKeys {
    private static final Pattern ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    private OriginKeys() {}

    static String normalize(String key) {
        return key.toLowerCase(Locale.ROOT);
    }

    static String qualify(String key) {
        return normalize(key.indexOf(':') < 0 ? "cobblemon:" + key : key);
    }

    static boolean valid(String key) {
        int split = key.indexOf('#');
        return ID.matcher(split < 0 ? key : key.substring(0, split)).matches()
            && (split < 0 || validForm(key.substring(split + 1)));
    }

    private static boolean validForm(String name) {
        return !name.isBlank() && name.chars().noneMatch(Character::isISOControl);
    }

    record Definition(String species, List<String> forms, int invalidForms) {}

    // Skip moves, stats, drops etc. No partial observation if the document fails to parse.
    static Definition parse(String namespace, String path, boolean addition, Reader input) throws IOException {
        var reader = new JsonReader(input);
        reader.setLenient(true); // Match Gson.fromJson in Cobblemon, including commented files.
        String id = addition ? null : namespace + ":" + path.substring(path.lastIndexOf('/') + 1, path.length() - 5);
        var forms = new ArrayList<String>();
        int invalid = 0;
        reader.beginObject();
        while (reader.hasNext()) {
            String field = reader.nextName();
            if (addition && field.equals("target")) {
                if (reader.peek() != JsonToken.STRING) throw new IOException("Non-string addition target");
                id = qualify(reader.nextString());
            } else if (field.equals("forms")) {
                reader.beginArray();
                while (reader.hasNext()) {
                    String name = null;
                    if (reader.peek() == JsonToken.BEGIN_OBJECT) {
                        reader.beginObject();
                        while (reader.hasNext()) {
                            if (reader.nextName().equals("name") && reader.peek() == JsonToken.STRING) {
                                name = reader.nextString();
                            } else reader.skipValue();
                        }
                        reader.endObject();
                    } else reader.skipValue();
                    if (name != null && validForm(name)) forms.add(normalize(name));
                    else invalid++;
                }
                reader.endArray();
            } else reader.skipValue();
        }
        reader.endObject();
        if (reader.peek() != JsonToken.END_DOCUMENT || id == null || !ID.matcher(id).matches()) {
            throw new IOException("Invalid species ID, addition target or trailing data");
        }
        return new Definition(id, List.copyOf(forms), invalid);
    }
}
