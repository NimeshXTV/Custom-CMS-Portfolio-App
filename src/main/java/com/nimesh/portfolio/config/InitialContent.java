package com.nimesh.portfolio.config;

import com.nimesh.portfolio.entity.*;
import com.nimesh.portfolio.repository.*;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class InitialContent implements CommandLineRunner {
  private final TextRepository texts;
  private final ContentRepository contents;
  private final JdbcTemplate jdbc;

  @Override
  @Transactional
  public void run(String... args) {
    allowBuildingContent();
    if (!texts.existsById("_initialized")) {
      TextDefaults.VALUES.forEach((key, value) -> texts.save(new SiteText(key, value)));
      seed();
      texts.save(new SiteText("_initialized", "true"));
    }
    if (!texts.existsById("_building_initialized")) {
      add(
          ContentKind.BUILDING,
          "This portfolio",
          "In progress",
          "A server-rendered portfolio and content manager built with Spring Boot, PostgreSQL, and Docker.",
          "",
          "",
          "code",
          0);
      texts.save(new SiteText("_building_initialized", "true"));
    }
    if (!texts.existsById("_medium_posts_v1")) {
      publishMediumPosts();
      texts.save(new SiteText("blog.more", "View more articles"));
      texts.save(new SiteText("_medium_posts_v1", "true"));
    }
    if (!texts.existsById("_medium_posts_v2")) {
      enrichMediumPosts();
      texts.save(new SiteText("_medium_posts_v2", "true"));
    }
    texts.findById("home.resume").filter(value -> "View Resume".equals(value.getValue()))
        .ifPresent(value -> {
          value.setValue("Download Resume");
          texts.save(value);
        });
  }

  private void allowBuildingContent() {
    if (texts.existsById("_building_schema_v1")) return;
    boolean postgres =
        Boolean.TRUE.equals(
            jdbc.execute(
                (ConnectionCallback<Boolean>)
                    connection ->
                        "PostgreSQL".equals(connection.getMetaData().getDatabaseProductName())));
    if (!postgres) return;
    jdbc.execute("ALTER TABLE portfolio_content DROP CONSTRAINT IF EXISTS portfolio_content_kind_check");
    jdbc.execute(
        "ALTER TABLE portfolio_content ADD CONSTRAINT portfolio_content_kind_check "
            + "CHECK (kind IN ('PROJECT', 'BLOG', 'BUILDING', 'EDUCATION', 'EXPERIENCE', "
            + "'RESPONSIBILITY', 'SKILL', 'SOCIAL'))");
    texts.save(new SiteText("_building_schema_v1", "true"));
  }

  private ContentItem add(
      ContentKind kind,
      String title,
      String subtitle,
      String summary,
      String body,
      String tags,
      String icon,
      int order) {
    ContentItem item = new ContentItem();
    item.setKind(kind);
    item.setTitle(title);
    item.setSubtitle(subtitle);
    item.setSummary(summary);
    item.setBody(body);
    item.setTags(tags);
    item.setIcon(icon);
    item.setSortOrder(order);
    return contents.save(item);
  }

  private void social(String title, String detail, String url, String icon, int order) {
    ContentItem item = add(ContentKind.SOCIAL, title, detail, "", "", "", icon, order);
    item.setPrimaryUrl(url);
    contents.save(item);
  }

  private void seed() {
    ContentItem bank =
        add(
            ContentKind.PROJECT,
            "Banking Management System",
            "",
            "A RESTful banking application with account management, deposits, withdrawals and"
                + " transaction history.",
            "",
            "Java, Spring Boot, PostgreSQL, JPA",
            "bank",
            0);
    bank.setFeatured(true);
    bank.setPrimaryUrl("https://github.com/NimeshXTV/Banking-Management-System_");
    contents.save(bank);
    ContentItem benford =
        add(
            ContentKind.PROJECT,
            "Benford’s Law Analyzer",
            "",
            "A Python and shell tool for extracting financial PDF data and analyzing it with Benford’s Law.",
            "",
            "Python, Shell, PDF Parsing, Data Analysis",
            "chart",
            10);
    benford.setPrimaryUrl("https://github.com/NimeshXTV/benford-analysis");
    contents.save(benford);
    ContentItem habitCoach = add(
        ContentKind.PROJECT,
        "AI Habit Coach",
        "",
        "An AI habit coaching app.",
        "",
        "",
        "layers",
        20);
    habitCoach.setPrimaryUrl("https://github.com/NimeshXTV/AI-Habit-Coach-app");
    contents.save(habitCoach);
    add(
        ContentKind.RESPONSIBILITY,
        "Technical Team Lead",
        "Computer Engineering Society, Siliguri Institute of Technology",
        "Aug 2025 – Jan 2026",
        "Organized and ran a 45-day DSA challenge with 50+ participants\n"
            + "Handled scoring for Industry Connect event (150+ students)\n"
            + "Hosted hackathons for 40+ teams",
        "",
        "users",
        0);
    add(
        ContentKind.RESPONSIBILITY,
        "Junior Associate",
        "Computer Engineering Society, Siliguri Institute of Technology",
        "Mar 2025 – Jul 2025",
        "Assisted in organizing technical workshops and coding events\n"
            + "Managed participant communication and event logistics",
        "",
        "users",
        10);
    add(
        ContentKind.EDUCATION,
        "Bachelor of Technology in Computer Science and Engineering",
        "Siliguri Institute of Technology",
        "2022 – 2026",
        "",
        "",
        "graduation",
        0);
    add(ContentKind.SKILL, "Programming", "", "", "", "Java, Python", "code", 0);
    add(ContentKind.SKILL, "Frameworks", "", "", "", "Spring Boot, JUnit, Hibernate", "code", 10);
    add(ContentKind.SKILL, "Databases", "", "", "", "PostgreSQL, MySQL", "code", 20);
    add(ContentKind.SKILL, "Tools & DevOps", "", "", "", "Git, Docker, Maven", "code", 30);
    add(
        ContentKind.SKILL,
        "Concepts",
        "",
        "",
        "",
        "Data Structures & Algorithms, System Design, OOP",
        "code",
        40);
    social("GitHub", "github.com/NimeshXTV", "https://github.com/NimeshXTV", "github", 0);
    social("LinkedIn", "linkedin.com/in/nimesh-sharma-5aa961286", "https://www.linkedin.com/in/nimesh-sharma-5aa961286/", "linkedin", 10);
    social("Bluesky", "bsky.app/profile/nimeshsharma.bsky.social", "https://bsky.app/profile/nimeshsharma.bsky.social", "bluesky", 20);
    social("Medium", "medium.com/@nimeshsharma760", "https://medium.com/@nimeshsharma760", "medium", 30);
    social("X (Twitter)", "x.com/NimeshPokhrel07", "https://x.com/NimeshPokhrel07", "x", 40);
    social("Email", "Add your email address in admin", "", "mail", 50);
    ContentItem draft =
        add(
            ContentKind.BLOG,
            "Beyond Personal Projects: What Open Source Taught Me",
            "",
            "What contributing to open source taught me about collaboration and code quality.",
            "",
            "",
            "file",
            50);
    draft.setVisible(false);
    contents.save(draft);
  }

  private void publishMediumPosts() {
    publishPost(
        "One Transfer, Two Databases: Choosing Between 2PC and Saga",
        "One Transfer, Two Databases: Choosing Between 2PC and Saga",
        "5 min read",
        "A cross-branch bank transfer needs a plan for partial failure, retries, and recovery.",
        articleBody("transfer.html"),
        "https://medium.com/@nimeshsharma760/one-transfer-two-databases-choosing-between-2pc-and-saga-bd19e553655c?sharedUserId=nimeshsharma760",
        null,
        0);
    publishPost(
        "Spring MVC vs Spring WebFlux: Which One Should You Choose?",
        "Spring MVC vs Spring WebFlux: Which One Should You Choose?",
        "4 min read",
        "Choosing between a conventional request model and reactive I/O in Spring Boot.",
        articleBody("mvc-webflux.html"),
        "https://medium.com/@nimeshsharma760/spring-mvc-vs-spring-webflux-which-one-should-you-choose-44aed8728dfb?sharedUserId=nimeshsharma760",
        LocalDate.of(2026, 10, 19),
        10);
    publishPost(
        "Why Creating a Thread for Every Client Is a Bad Idea",
        "Why Creating a Thread for Every Client Is a Bad Idea",
        "4 min read",
        "What a small Java socket server teaches about thread pools and concurrency.",
        articleBody("threads.html"),
        "https://medium.com/@nimeshsharma760/why-creating-a-thread-for-every-client-is-a-bad-idea-a1c4e14d769f?sharedUserId=nimeshsharma760",
        LocalDate.of(2026, 5, 31),
        20);
    publishPost(
        "How We Turned a Simple Presentation into an Experience",
        "How We Turned a Simple Presentation into an Experience (SIT Master Presenter 2026)",
        "4 min read",
        "How an opening act, a clear storyline, and team preparation shaped a presentation.",
        articleBody("presentation.html"),
        "https://medium.com/@nimeshsharma760/how-we-turned-a-simple-presentation-into-an-experience-sit-master-presenter-2026-8ff31f21ad19?sharedUserId=nimeshsharma760",
        LocalDate.of(2026, 3, 26),
        30);
  }

  private void enrichMediumPosts() {
    var articles = java.util.Map.of(
        "bd19e553655c", "transfer.html",
        "44aed8728dfb", "mvc-webflux.html",
        "a1c4e14d769f", "threads.html",
        "8ff31f21ad19", "presentation.html");
    for (ContentItem post : contents.findAllByKindOrderBySortOrderAscIdAsc(ContentKind.BLOG)) {
      String url = post.getSecondaryUrl();
      if (url == null) continue;
      articles.forEach((id, file) -> {
        if (url.contains(id)) {
          post.setBody(articleBody(file));
          post.setSubtitle(file.equals("transfer.html") ? "5 min read" : "4 min read");
          contents.save(post);
        }
      });
    }
  }

  private String articleBody(String filename) {
    try (var stream = new ClassPathResource("seed/articles/" + filename).getInputStream()) {
      return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new UncheckedIOException("Could not load article " + filename, e);
    }
  }

  private void publishPost(
      String existingTitle,
      String title,
      String readingTime,
      String summary,
      String body,
      String mediumUrl,
      LocalDate publishedOn,
      int order) {
    ContentItem item =
        contents.findAllByKindOrderBySortOrderAscIdAsc(ContentKind.BLOG).stream()
            .filter(post -> post.getTitle().equals(existingTitle))
            .findFirst()
            .orElseGet(ContentItem::new);
    item.setKind(ContentKind.BLOG);
    item.setTitle(title);
    item.setSubtitle(readingTime);
    item.setSummary(summary);
    item.setBody(body);
    item.setPrimaryUrl("");
    item.setSecondaryUrl(mediumUrl);
    item.setPublishedOn(publishedOn);
    item.setVisible(true);
    item.setSortOrder(order);
    contents.save(item);
  }
}
