package com.nimesh.portfolio.controller;

import com.nimesh.portfolio.entity.*;
import com.nimesh.portfolio.repository.*;
import com.nimesh.portfolio.service.CmsService;

import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class PublicController {
  private final CmsService cms;
  private final AssetRepository assets;
  private final MessageRepository messages;
  private final JdbcTemplate jdbc;

  @GetMapping("/")
  public String home(Model model, HttpServletRequest request) {
    CsrfToken csrf = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
    if (csrf != null) csrf.getToken();
    populateHome(model);
    return "home";
  }

  private void populateHome(Model model) {
    model.addAttribute("responsibilities", cms.publicItems(ContentKind.RESPONSIBILITY));
    model.addAttribute("items", cms.publicItems(ContentKind.PROJECT));
    model.addAttribute("posts", cms.publicItems(ContentKind.BLOG));
    model.addAttribute("building", cms.publicItems(ContentKind.BUILDING));
    model.addAttribute(
        "github",
        cms.publicItems(ContentKind.SOCIAL).stream()
            .filter(s -> "github".equals(s.getIcon()) && !s.getPrimaryUrl().isBlank())
            .findFirst()
            .orElse(null));
    if (!model.containsAttribute("messageForm"))
      model.addAttribute("messageForm", new ContactMessage());
  }

  @GetMapping("/projects")
  public String projects(Model model) {
    model.addAttribute("items", cms.publicItems(ContentKind.PROJECT));
    return "projects";
  }

  @GetMapping("/blog")
  public String blog(Model model) {
    model.addAttribute("posts", cms.publicItems(ContentKind.BLOG));
    return "blog";
  }

  @GetMapping("/blog/{id}")
  public String post(@PathVariable Long id, Model model) {
    ContentItem item = cms.require(id);
    if (item.getKind() != ContentKind.BLOG || !item.isVisible())
      throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    if (!item.getPrimaryUrl().isBlank()) return "redirect:" + item.getPrimaryUrl();
    model.addAttribute("post", item);
    model.addAttribute("hasCover", assets.existsById("cover-" + id));
    return "post";
  }

  @GetMapping("/resume")
  @ResponseBody
  public ResponseEntity<byte[]> resume() {
    return file("resume");
  }

  @GetMapping("/contact")
  public String contact(Model model) {
    if (!model.containsAttribute("messageForm"))
      model.addAttribute("messageForm", new ContactMessage());
    return "contact";
  }

  @PostMapping("/contact")
  public String send(
      @Valid @ModelAttribute("messageForm") ContactMessage form,
      BindingResult errors,
      HttpSession session,
      Model model,
      RedirectAttributes flash) {
    if (!form.getWebsite().isBlank()) {
      flash.addFlashAttribute("sent", true);
      return "redirect:/#contact";
    }
    if (errors.hasErrors()) {
      populateHome(model);
      return "home";
    }
    synchronized (session) {
      Long last = (Long) session.getAttribute("lastContact");
      if (last != null && System.currentTimeMillis() - last < 60000) {
        model.addAttribute("limited", true);
        populateHome(model);
        return "home";
      }
      // Never bind persistence fields from the public form.
      ContactMessage message = new ContactMessage();
      message.setName(form.getName());
      message.setEmail(form.getEmail());
      message.setSubject(form.getSubject());
      message.setMessage(form.getMessage());
      message.setReceivedAt(Instant.now());
      messages.save(message);
      session.setAttribute("lastContact", System.currentTimeMillis());
    }
    flash.addFlashAttribute("sent", true);
    return "redirect:/#contact";
  }

  @GetMapping("/search")
  public String search(@RequestParam(defaultValue = "") String q, Model model) {
    String query = q.strip().substring(0, Math.min(q.strip().length(), 100));
    String needle = query.toLowerCase(Locale.ROOT);
    List<ContentItem> results = new ArrayList<>();
    if (!needle.isBlank())
      for (ContentKind kind : List.of(ContentKind.PROJECT, ContentKind.BLOG))
        cms.publicItems(kind).stream()
            .filter(
                i ->
                    (i.getTitle() + " " + i.getSummary() + " " + i.getTags())
                        .toLowerCase(Locale.ROOT)
                        .contains(needle))
            .forEach(results::add);
    model.addAttribute("query", query);
    model.addAttribute("results", results);
    return "search";
  }

  @GetMapping("/files/{name}")
  @ResponseBody
  public ResponseEntity<byte[]> file(@PathVariable String name) {
    if ("portrait-source".equals(name) || "portrait-crop".equals(name))
      throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    Asset asset =
        assets.findById(name).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType(asset.getMediaType()))
        .header(
            HttpHeaders.CONTENT_DISPOSITION,
            ("resume".equals(name) ? "attachment" : "inline")
                + "; filename=\""
                + asset.getFilename()
                + "\"")
        .cacheControl(CacheControl.noCache())
        .body(asset.getData());
  }

  @GetMapping("/health")
  @ResponseBody
  public ResponseEntity<String> health() {
    try {
      jdbc.queryForObject("SELECT 1", Integer.class);
      return ResponseEntity.ok("ok");
    } catch (Exception e) {
      return ResponseEntity.status(503).body("unavailable");
    }
  }

  @GetMapping("/login")
  public String login() {
    return "login";
  }
}
