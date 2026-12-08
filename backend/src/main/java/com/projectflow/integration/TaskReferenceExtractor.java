package com.projectflow.integration;

import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Finds task references such as "PF-42" in free text. */
@Component
public class TaskReferenceExtractor {

    public Set<Long> extract(String prefix, String... texts) {
        Set<Long> ids = new LinkedHashSet<>();
        Pattern pattern = Pattern.compile("\\b" + Pattern.quote(prefix) + "-(\\d{1,18})\\b", Pattern.CASE_INSENSITIVE);
        for (String text : texts) {
            if (text == null) {
                continue;
            }
            Matcher m = pattern.matcher(text);
            while (m.find()) {
                ids.add(Long.parseLong(m.group(1)));
            }
        }
        return ids;
    }
}
