package com.nimesh.portfolio.config;

import com.nimesh.portfolio.entity.ContentKind;
import java.util.*;

public final class AdminSections {
  public record Section(
      String title,
      String description,
      Map<String, String> fields,
      List<ContentKind> collections,
      String media) {}

  public static final Map<String, Section> ALL;

  static {
    Map<String, Section> sections = new LinkedHashMap<>();
    sections.put("home", new Section("Home", "Your introduction, photo, and leadership roles.",
        fields(
            "site.name", "Site name",
            "home.eyebrow", "Greeting",
            "home.name", "Your name",
            "home.headline", "Your role",
            "home.about", "About heading",
            "home.intro", "About paragraph",
            "home.focus", "What you work on",
            "home.responsibilities", "Leadership heading",
            "home.allPosts", "Writings link",
            "home.allProjects", "Projects link",
            "home.contact", "Contact link"),
        List.of(ContentKind.RESPONSIBILITY), "portrait"));
    sections.put("writings", new Section("Writings", "Articles visitors can read on your site.",
        fields("blog.listTitle", "Section heading", "blog.more", "More articles link",
            "blog.back", "Back link label"), List.of(ContentKind.BLOG), null));
    sections.put("projects", new Section("Projects", "Your work and its repository links.",
        fields("projects.title", "Section heading", "projects.more", "More projects link",
            "projects.demo", "Demo link label"), List.of(ContentKind.PROJECT), null));
    sections.put("building", new Section("Currently building", "The work you are doing now.",
        fields("building.title", "Section heading", "building.more", "More work link"),
        List.of(ContentKind.BUILDING), null));
    sections.put("contact", new Section("Connect", "Contact details and the message form.",
        fields(
            "contact.listTitle", "Section heading",
            "contact.intro", "Introduction",
            "contact.details", "Contact links heading",
            "contact.form", "Message form heading",
            "contact.name", "Name label",
            "contact.email", "Email label",
            "contact.subject", "Subject label",
            "contact.message", "Message label",
            "contact.send", "Send button",
            "contact.success", "Success message"),
        List.of(ContentKind.SOCIAL), null));
    sections.put("resume", new Section("Resume", "Upload the PDF visitors download when they click Resume.",
        fields("home.resume", "Resume link label"), List.of(), "resume"));
    sections.put("site", new Section("Site details", "Shared labels, footer text, and other page messages.",
        fields(
            "site.description", "Search description",
            "site.footer", "Footer text",
            "site.location", "Location beside the clock",
            "site.empty", "Empty section message",
            "nav.home", "Home navigation label",
            "nav.projects", "Projects navigation label",
            "site.connect", "Social links heading"), List.of(), null));
    Set<String> assigned = new HashSet<>();
    sections.values().forEach(section -> assigned.addAll(section.fields().keySet()));
    Map<String, String> otherFields = new LinkedHashMap<>(sections.get("site").fields());
    TextDefaults.VALUES.keySet().stream().filter(key -> !assigned.contains(key)).forEach(key -> {
      String label = key.replace('.', ' ').replaceAll("([a-z])([A-Z])", "$1 $2");
      otherFields.put(key, Character.toUpperCase(label.charAt(0)) + label.substring(1));
    });
    sections.put("site", new Section("Site details", "Shared labels, footer text, and other page messages.",
        Collections.unmodifiableMap(otherFields), List.of(), null));
    ALL = Collections.unmodifiableMap(sections);
  }

  private static Map<String, String> fields(String... entries) {
    Map<String, String> result = new LinkedHashMap<>();
    for (int i = 0; i < entries.length; i += 2) result.put(entries[i], entries[i + 1]);
    return Collections.unmodifiableMap(result);
  }

  private AdminSections() {}
}
