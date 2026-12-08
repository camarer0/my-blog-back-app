package blog.entity;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

public record PostSearch(String title, List<String> tags) {
    public static PostSearch parse(String search) {
        var words = new ArrayList<String>();
        var tags = new LinkedHashSet<String>();
        for (String word : search.split(" ")) {
            if (word.isEmpty()) {
                continue;
            }
            if (word.startsWith("#")) {
                tags.add(word.substring(1));
            } else {
                words.add(word);
            }
        }
        return new PostSearch(String.join(" ", words), List.copyOf(tags));
    }
}
