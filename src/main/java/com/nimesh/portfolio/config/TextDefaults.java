package com.nimesh.portfolio.config;

import java.util.*;

public final class TextDefaults {
  public static final Map<String, String> VALUES;

  static {
    Map<String, String> values = new LinkedHashMap<>();
    values.put("site.name", "Nimesh Sharma");
    values.put(
        "site.description",
        "Backend development, systems, projects, and writing by Nimesh Sharma.");
    values.put("site.connect", "Connect");
    values.put("site.footer", "Built with Java & Spring Boot.");
    values.put("site.location", "in India");
    values.put("site.skip", "Skip to content");
    values.put("site.menu", "Toggle menu");
    values.put("site.theme", "Toggle colour theme");
    values.put("site.search", "Search");
    values.put("site.close", "Close");
    values.put("site.empty", "More coming soon.");
    values.put("site.back", "Back");
    values.put("nav.home", "Home");
    values.put("nav.projects", "Projects");
    values.put("nav.blog", "Blog");
    values.put("nav.resume", "Resume");
    values.put("nav.contact", "Contact");
    values.put("home.eyebrow", "Hi, I’m");
    values.put("home.name", "Nimesh Sharma");
    values.put("home.headline", "Backend Engineer | Systems & Architecture");
    values.put("home.about", "About");
    values.put(
        "home.intro",
        "I build backend systems with Java and modern patterns. Focused on system design, open"
            + " source, and solving real-world problems through clean, maintainable code.");
    values.put(
        "home.focus",
        "I work with Java, Spring Boot, PostgreSQL, and Docker, with a particular interest in"
            + " concurrency, APIs, and systems that stay reliable as they grow.");
    values.put("home.resume", "Download Resume");
    values.put("home.contact", "Get in Touch");
    values.put("home.responsibilities", "Positions of Responsibility");
    values.put("home.projects", "Projects");
    values.put("home.allProjects", "View Projects");
    values.put("home.blog", "Blog");
    values.put("home.allPosts", "View All Posts");
    values.put("projects.title", "Projects");
    values.put(
        "projects.intro",
        "A collection of systems and tools I’ve built, from backend services to complete"
            + " applications.");
    values.put("projects.tech", "Tech:");
    values.put("projects.source", "GitHub");
    values.put("projects.demo", "Live Demo");
    values.put("blog.eyebrow", "Writing");
    values.put("blog.title", "Blog");
    values.put("blog.listTitle", "Writings");
    values.put(
        "blog.intro",
        "Thoughts, learnings, and in-depth articles on backend development, system design, and"
            + " building real-world projects.");
    values.put("blog.read", "Read Full Article");
    values.put("blog.local", "On this site");
    values.put("blog.back", "All posts");
    values.put("blog.more", "View more articles");
    values.put("building.title", "Currently building");
    values.put("building.more", "View more on GitHub");
    values.put("projects.more", "View more on GitHub");
    values.put("contact.eyebrow", "CONTACT");
    values.put("contact.title", "Contact");
    values.put("contact.listTitle", "Connect");
    values.put(
        "contact.intro",
        "Have a question, an opportunity, or just want to say hi?\nI’d love to hear from you.");
    values.put("contact.details", "Get in Touch");
    values.put("contact.form", "Send a Message");
    values.put("contact.name", "Name");
    values.put("contact.email", "Email");
    values.put("contact.subject", "Subject");
    values.put("contact.message", "Message");
    values.put("contact.namePlaceholder", "Your name");
    values.put("contact.emailPlaceholder", "Your email");
    values.put("contact.subjectPlaceholder", "What’s this about?");
    values.put("contact.messagePlaceholder", "Write your message here…");
    values.put("contact.send", "Send Message");
    values.put("contact.success", "Thank you. Your message has been received.");
    values.put("contact.rateLimit", "Please wait a minute before sending another message.");
    values.put("contact.validation", "Please check the highlighted fields.");
    values.put("contact.required", "Please enter a valid value within the allowed length.");
    values.put("search.title", "Search");
    values.put("search.placeholder", "Search projects and writing…");
    values.put("search.submit", "Search");
    values.put("search.results", "Results");
    values.put("search.empty", "No matching projects or posts. Try another word.");
    values.put("error.title", "Page unavailable");
    values.put(
        "error.message", "The page could not be found or the request could not be completed.");
    values.put("error.home", "Return home");
    VALUES = Collections.unmodifiableMap(values);
  }

  private TextDefaults() {}
}
