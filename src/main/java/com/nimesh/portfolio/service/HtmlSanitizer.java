package com.nimesh.portfolio.service;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.TextNode;
import org.jsoup.safety.Safelist;
import org.springframework.stereotype.Component;

@Component
public class HtmlSanitizer {

    public String sanitize(String html) {
        if (html == null || html.isBlank()) return "";
        Document document = Jsoup.parseBodyFragment(html);
        document.body().textNodes().forEach(this::normalizeSpaces);
        document.body().select("*").forEach(element ->
                element.textNodes().forEach(this::normalizeSpaces));
        for (Element wrapper : document.body().select("div, section, article").reversed()) {
            boolean containsBlocks = wrapper.children().stream()
                    .anyMatch(child -> child.isBlock() && !child.tagName().equals("br"));
            if (!containsBlocks && !wrapper.text().isBlank()) wrapper.tagName("p");
            else wrapper.unwrap();
        }
        Safelist safelist = Safelist.relaxed()
                .addTags("h1", "h2", "h3")
                .addTags("figure", "figcaption")
                .addTags("pre", "code")
                .addAttributes("a", "target")
                .addAttributes("img", "src", "alt", "loading")
                .addAttributes("li", "data-list");

        safelist.preserveRelativeLinks(true);

        return Jsoup.clean(document.body().html(), safelist);
    }

    private void normalizeSpaces(TextNode node) {
        node.text(node.getWholeText()
                .replace('\u00a0', ' ')
                .replace('\u202f', ' ')
                .replace("\u200b", "")
                .replace("\ufeff", ""));
    }
}
