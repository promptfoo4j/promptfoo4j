package io.github.promptfoo4j.site;

import io.quarkiverse.roq.data.runtime.annotations.DataMapping;
import io.quarkus.qute.TemplateData;
import java.util.ArrayList;
import java.util.List;

/** The chapters and pages of the documentation, in reading order. */
@DataMapping("book")
@TemplateData
public record Book(List<Chapter> chapters) {

    /** Converts the path of a content file, such as {@code reference/assertions.md}, to a path of the book. */
    public String pathOf(String sourcePath) {
        return sourcePath.replaceFirst("(/index)?\\.\\w+$", "");
    }

    /** Finds the page with the given path, such as {@code reference/assertions}; null if it is not in the book. */
    public Entry entry(String path) {
        return position(path) < 0 ? null : entries().get(position(path));
    }

    /** The page or chapter that comes before the given path; null for the first one. */
    public Entry previous(String path) {
        int position = position(path);
        return position <= 0 ? null : entries().get(position - 1);
    }

    /** The page or chapter that comes after the given path; null for the last one. */
    public Entry next(String path) {
        int position = position(path);
        return position < 0 || position == entries().size() - 1 ? null : entries().get(position + 1);
    }

    /** All chapters and pages, in reading order. */
    public List<Entry> entries() {
        List<Entry> entries = new ArrayList<>();
        for (int i = 0; i < chapters.size(); i++) {
            Chapter chapter = chapters.get(i);
            String number = String.valueOf(i + 1);
            entries.add(new Entry(number, chapter.title(), chapter.path(), chapter));
            for (int j = 0; j < chapter.pages().size(); j++) {
                Page page = chapter.pages().get(j);
                entries.add(new Entry(number + "." + (j + 1), page.title(), page.path(), chapter));
            }
        }
        return entries;
    }

    private int position(String path) {
        List<Entry> entries = entries();
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).path().equals(path)) {
                return i;
            }
        }
        return -1;
    }

    @TemplateData
    public record Chapter(String title, String path, String summary, List<Page> pages) {}

    @TemplateData
    public record Page(String title, String path, String summary) {}

    /** A numbered line of the table of contents. */
    @TemplateData
    public record Entry(String number, String title, String path, Chapter chapter) {}
}
