package com.nimesh.portfolio.service;

import com.nimesh.portfolio.config.TextDefaults;
import com.nimesh.portfolio.entity.*;
import com.nimesh.portfolio.repository.*;
import java.net.URI;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class CmsService {
  private final ContentRepository contents;
  private final TextRepository textRepository;
  private final HtmlSanitizer sanitizer;

  public Map<String, String> texts() {
    Map<String, String> result = new LinkedHashMap<>();
    TextDefaults.VALUES.forEach(result::put);
    textRepository.findAll().forEach(t -> result.put(t.getName(), t.getValue()));
    return result;
  }

  public ContentItem require(Long id) {
    return contents
        .findById(id)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
  }

  public List<ContentItem> publicItems(ContentKind kind) {
    return contents.findAllByKindAndVisibleTrueOrderBySortOrderAscIdAsc(kind);
  }

  public boolean safeUrl(String value, boolean emailAllowed) {
    if (value == null || value.isBlank()) return true;
    try {
      URI uri = URI.create(value);
      if (emailAllowed && "mailto".equalsIgnoreCase(uri.getScheme()))
        return value.matches("mailto:[^\\s<>?]+@[^\\s<>?]+");
      return ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
          && uri.getHost() != null
          && uri.getUserInfo() == null;
    } catch (IllegalArgumentException e) {
      return false;
    }
  }

  @Transactional
  public ContentItem save(ContentItem item) {
    item.setTitle(normalizePlain(item.getTitle()));
    item.setSubtitle(normalizePlain(item.getSubtitle()));
    item.setSummary(normalizePlain(item.getSummary()));
    item.setTags(normalizePlain(item.getTags()));
    item.setLinkLabel(normalizePlain(item.getLinkLabel()));
    item.setBody(
        item.getKind() == ContentKind.BLOG ? sanitizer.sanitize(item.getBody()) : normalizePlain(item.getBody()));
    if (!Set.of(
            "layers",
            "bank",
            "chart",
            "chat",
            "cloud",
            "code",
            "file",
            "briefcase",
            "users",
            "graduation",
            "github",
            "linkedin",
            "bluesky",
            "x",
            "medium",
            "mail",
            "link")
        .contains(item.getIcon())) item.setIcon("layers");
    return contents.save(item);
  }

  @Transactional
  public void saveText(Map<String, String> input) {
    TextDefaults.VALUES
        .keySet()
        .forEach(
            key -> {
              if (input.containsKey(key)) {
                String value = normalizePlain(input.get(key));
                if (value.length() > 10000)
                  throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Text is too long");
                textRepository.save(new SiteText(key, value));
              }
            });
  }

  private String normalizePlain(String value) {
    return value == null ? "" : value.replace('\u00a0', ' ').replace('\u202f', ' ')
        .replace("\u200b", "").replace("\ufeff", "").replace("\r\n", "\n");
  }

  @Transactional
  public void move(Long id, int direction) {
    ContentItem item = require(id);
    List<ContentItem> siblings = contents.findAllByKindOrderBySortOrderAscIdAsc(item.getKind());
    int current = 0;
    for (int i = 0; i < siblings.size(); i++) if (siblings.get(i).getId().equals(id)) current = i;
    int target = current + direction;
    if (target >= 0 && target < siblings.size()) Collections.swap(siblings, current, target);
    for (int i = 0; i < siblings.size(); i++) siblings.get(i).setSortOrder(i * 10);
    contents.saveAll(siblings);
  }
}
