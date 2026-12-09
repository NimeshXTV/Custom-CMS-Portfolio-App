package com.nimesh.portfolio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.nimesh.portfolio.entity.*;
import com.nimesh.portfolio.repository.*;
import com.nimesh.portfolio.service.CmsService;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(
    properties = {
      "spring.datasource.url=jdbc:h2:mem:portfolio-test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
      "spring.datasource.driver-class-name=org.h2.Driver",
      "spring.datasource.username=sa",
      "spring.datasource.password=",
      "spring.jpa.hibernate.ddl-auto=create-drop",
      "app.admin.username=editor",
      "app.admin.password=only-for-tests-123",
      "spring.thymeleaf.cache=false"
    })
@AutoConfigureMockMvc
@Transactional
class PortfolioApplicationTests {
  @Autowired MockMvc mvc;
  @Autowired ContentRepository contents;
  @Autowired CmsService cms;
  @Autowired MessageRepository messages;
  @Autowired AssetRepository assets;
  @Autowired TextRepository texts;

  @Test
  void publicPagesAndSearchRender() throws Exception {
    for (String path :
        new String[] {
          "/", "/projects", "/blog", "/contact", "/search?q=Java", "/login", "/health"
        }) mvc.perform(get(path)).andExpect(status().isOk());
    mvc.perform(get("/search").param("q", "Banking"))
        .andExpect(
            content().string(org.hamcrest.Matchers.containsString("Banking Management System")));
    mvc.perform(get("/"))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("id=\"projects\"")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("id=\"blog\"")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("id=\"building\"")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("class=\"responsibility-details\"")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("View details")))
        .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("id=\"resume\""))))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("href=\"/resume\"")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("id=\"contact\"")));
    String home = mvc.perform(get("/")).andReturn().getResponse().getContentAsString();
    assertThat(home.indexOf("id=\"blog\"")).isLessThan(home.indexOf("id=\"projects\""));
    assertThat(home.indexOf("id=\"projects\"")).isLessThan(home.indexOf("id=\"building\""));
    assertThat(home.indexOf("href=\"#projects\""))
        .isLessThan(home.indexOf("href=\"/resume\""));
    assertThat(home.indexOf("href=\"/resume\""))
        .isLessThan(home.indexOf("href=\"#contact\""));
    assertThat(home).contains("id=\"india-time\"");
  }

  @Test
  void publishedWritingOpensLocalArticlePages() throws Exception {
    var posts = cms.publicItems(ContentKind.BLOG);
    assertThat(posts).hasSize(4);
    String home = mvc.perform(get("/")).andReturn().getResponse().getContentAsString();
    assertThat(home).contains("View more articles");
    for (ContentItem post : posts) {
      assertThat(post.getPrimaryUrl()).isBlank();
      assertThat(post.getBody()).isNotBlank();
      assertThat(post.getBody()).contains("<figure>", "<img src=\"/images/articles/");
      assertThat(home).contains("href=\"/blog/" + post.getId() + "\"");
      mvc.perform(get("/blog/" + post.getId()))
          .andExpect(status().isOk())
          .andExpect(content().string(org.hamcrest.Matchers.containsString(post.getTitle())))
          .andExpect(content().string(org.hamcrest.Matchers.containsString("Back to all posts")))
          .andExpect(content().string(org.hamcrest.Matchers.containsString("/images/articles/")));
    }
  }

  @Test
  void adminRequiresAuthenticationAndCsrf() throws Exception {
    mvc.perform(get("/admin"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/login"));
    mvc.perform(
            post("/admin/text").with(user("editor").roles("ADMIN")).param("home.name", "forbidden"))
        .andExpect(status().isForbidden());
    mvc.perform(get("/admin").with(user("visitor").roles("USER")))
        .andExpect(status().isForbidden());
  }

  @Test
  void adminScreensAndEveryEditorRender() throws Exception {
    for (String path : new String[] {"/admin", "/admin/text", "/admin/files", "/admin/messages"})
      mvc.perform(get(path).with(user("editor").roles("ADMIN"))).andExpect(status().isOk());
    for (String section : new String[] {"home", "writings", "projects", "building", "contact", "resume", "site"})
      mvc.perform(get("/admin/section/" + section).with(user("editor").roles("ADMIN")))
          .andExpect(status().isOk());
    mvc.perform(get("/admin/section/home").with(user("editor").roles("ADMIN")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("Profile photo")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("About paragraph")));
    for (ContentKind kind : ContentKind.values()) {
      mvc.perform(get("/admin/content/" + kind).with(user("editor").roles("ADMIN")))
          .andExpect(status().isOk());
      mvc.perform(get("/admin/content/" + kind + "/new").with(user("editor").roles("ADMIN")))
          .andExpect(status().isOk());
    }
    ContentItem item = cms.publicItems(ContentKind.PROJECT).getFirst();
    mvc.perform(get("/admin/edit/" + item.getId()).with(user("editor").roles("ADMIN")))
        .andExpect(status().isOk());
  }

  @Test
  void loginUsesConfiguredCredentials() throws Exception {
    mvc.perform(
            post("/login")
                .with(csrf())
                .param("username", "editor")
                .param("password", "only-for-tests-123"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/admin"));
    mvc.perform(post("/login").with(csrf()).param("username", "editor").param("password", "wrong"))
        .andExpect(redirectedUrl("/login?error"));
  }

  @Test
  void textUpdatesAreRenderedAndInternalKeysCannotBeChanged() throws Exception {
    mvc.perform(
            post("/admin/text")
                .with(user("editor").roles("ADMIN"))
                .with(csrf())
                .param("home.name", "A changed name")
                .param("nav.projects", "Selected work")
                .param("_initialized", "false"))
        .andExpect(redirectedUrl("/admin/text"));
    mvc.perform(get("/"))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("A changed name")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("Selected work")));
    assertThat(texts.findById("_initialized").orElseThrow().getValue()).isEqualTo("true");
  }

  @Test
  void contentCanBeCreatedEditedHiddenAndDeleted() throws Exception {
    mvc.perform(
            post("/admin/save/PROJECT")
                .with(user("editor").roles("ADMIN"))
                .with(csrf())
                .param("title", "Integration project")
                .param("summary", "Original description")
                .param("visible", "true")
                .param("primaryUrl", "https://example.com/source"))
        .andExpect(redirectedUrl("/admin/section/projects"));
    ContentItem item =
        contents.findAllByKindOrderBySortOrderAscIdAsc(ContentKind.PROJECT).stream()
            .filter(i -> i.getTitle().equals("Integration project"))
            .findFirst()
            .orElseThrow();
    mvc.perform(get("/projects"))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("Integration project")));
    mvc.perform(
            post("/admin/save/PROJECT")
                .with(user("editor").roles("ADMIN"))
                .with(csrf())
                .param("id", item.getId().toString())
                .param("title", "Hidden project")
                .param("summary", "Updated")
                .param("_visible", "on"))
        .andExpect(status().is3xxRedirection());
    assertThat(cms.require(item.getId()).getSummary()).isEqualTo("Updated");
    mvc.perform(get("/projects"))
        .andExpect(
            content()
                .string(
                    org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Hidden project"))));
    mvc.perform(
            post("/admin/delete/" + item.getId()).with(user("editor").roles("ADMIN")).with(csrf()))
        .andExpect(status().is3xxRedirection());
    assertThat(contents.existsById(item.getId())).isFalse();
  }

  @Test
  void dangerousLinksAreRejectedAndValidationKeepsEditorUsable() throws Exception {
    long before = contents.count();
    mvc.perform(
            post("/admin/save/PROJECT")
                .with(user("editor").roles("ADMIN"))
                .with(csrf())
                .param("title", "Unsafe")
                .param("primaryUrl", "javascript:alert(1)"))
        .andExpect(status().isOk())
        .andExpect(model().attributeHasFieldErrors("item", "primaryUrl"));
    mvc.perform(
            post("/admin/save/PROJECT")
                .with(user("editor").roles("ADMIN"))
                .with(csrf())
                .param("title", ""))
        .andExpect(status().isOk())
        .andExpect(model().attributeHasFieldErrors("item", "title"));
    assertThat(contents.count()).isEqualTo(before);
    assertThat(cms.safeUrl("mailto:hello@example.com", true)).isTrue();
    assertThat(cms.safeUrl("javascript:alert(1)", true)).isFalse();
    assertThat(cms.safeUrl("https://example.com", false)).isTrue();
  }

  @Test
  void blogHtmlIsSanitizedAndDraftsArePrivate() throws Exception {
    ContentItem post = new ContentItem();
    post.setKind(ContentKind.BLOG);
    post.setTitle("Security post");
    post.setBody("<h2>Heading</h2><script>alert(1)</script><p onclick='alert(2)'>Safe text</p>"
        + "<figure><img src='/images/articles/transfer.svg' alt='Transfer diagram'></figure>"
        + "<img src='javascript:alert(3)' alt='Unsafe'>");
    post.setPublishedOn(LocalDate.now());
    post = cms.save(post);
    assertThat(post.getBody()).contains("Safe text", "/images/articles/transfer.svg", "<figure>")
        .doesNotContain("<script", "onclick", "javascript:");
    mvc.perform(get("/blog"))
        .andExpect(status().isOk())
        .andExpect(content().string(org.hamcrest.Matchers.containsString("Security post")));
    mvc.perform(get("/blog/" + post.getId())).andExpect(status().isOk());
    post.setVisible(false);
    contents.save(post);
    mvc.perform(get("/blog/" + post.getId())).andExpect(status().isNotFound());
    mvc.perform(get("/search").param("q", "Security post"))
        .andExpect(
            content()
                .string(
                    org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString(
                            "href=\"/blog/" + post.getId() + "\""))));
  }

  @Test
  void externalPostsRedirectAndProjectIdsCannotBeReadAsPosts() throws Exception {
    ContentItem post = new ContentItem();
    post.setKind(ContentKind.BLOG);
    post.setTitle("External");
    post.setPrimaryUrl("https://medium.com/example");
    post = cms.save(post);
    mvc.perform(get("/blog/" + post.getId()))
        .andExpect(redirectedUrl("https://medium.com/example"));
    mvc.perform(get("/blog/" + cms.publicItems(ContentKind.PROJECT).getFirst().getId()))
        .andExpect(status().isNotFound());
  }

  @Test
  void reorderChangesPublicOrder() throws Exception {
    var projects = cms.publicItems(ContentKind.PROJECT);
    Long second = projects.get(1).getId();
    mvc.perform(
            post("/admin/move/" + second)
                .with(user("editor").roles("ADMIN"))
                .with(csrf())
                .param("direction", "-1"))
        .andExpect(status().is3xxRedirection());
    assertThat(cms.publicItems(ContentKind.PROJECT).getFirst().getId()).isEqualTo(second);
  }

  @Test
  void contactValidatesStoresAndThrottlesWithoutBindingPrivateFields() throws Exception {
    long before = messages.count();
    MockHttpSession session = new MockHttpSession();
    mvc.perform(
            post("/contact").session(session).with(csrf()).param("name", "").param("email", "bad"))
        .andExpect(status().isOk())
        .andExpect(model().attributeHasErrors("messageForm"));
    mvc.perform(
            post("/contact")
                .session(session)
                .with(csrf())
                .param("name", "Visitor")
                .param("email", "visitor@example.com")
                .param("subject", "Hello")
                .param("message", "A useful message")
                .param("handled", "true"))
        .andExpect(redirectedUrl("/#contact"));
    assertThat(messages.count()).isEqualTo(before + 1);
    assertThat(messages.findAll().getLast().isHandled()).isFalse();
    mvc.perform(
            post("/contact")
                .session(session)
                .with(csrf())
                .param("name", "Visitor")
                .param("email", "visitor@example.com")
                .param("subject", "Again")
                .param("message", "Second message"))
        .andExpect(status().isOk())
        .andExpect(model().attribute("limited", true));
    assertThat(messages.count()).isEqualTo(before + 1);
    mvc.perform(get("/admin/messages").with(user("editor").roles("ADMIN")))
        .andExpect(status().isOk())
        .andExpect(content().string(org.hamcrest.Matchers.containsString("A useful message")));
  }

  @Test
  void contactCsrfAndHoneypotBlockUnwantedWrites() throws Exception {
    long before = messages.count();
    mvc.perform(post("/contact").param("name", "Visitor")).andExpect(status().isForbidden());
    mvc.perform(post("/contact").with(csrf()).param("website", "spam"))
        .andExpect(redirectedUrl("/#contact"));
    assertThat(messages.count()).isEqualTo(before);
  }

  @Test
  void pdfUploadRoundTripsAndRejectsOtherFiles() throws Exception {
    byte[] pdf = "%PDF-1.7\nsample".getBytes();
    mvc.perform(get("/resume")).andExpect(status().isNotFound());
    mvc.perform(
            multipart("/admin/files/resume")
                .file(new MockMultipartFile("file", "resume.pdf", "application/pdf", pdf))
                .with(user("editor").roles("ADMIN"))
                .with(csrf()))
        .andExpect(redirectedUrl("/admin/files"));
    mvc.perform(get("/files/resume"))
        .andExpect(status().isOk())
        .andExpect(content().bytes(pdf))
        .andExpect(header().string("Content-Type", "application/pdf"));
    mvc.perform(get("/resume"))
        .andExpect(status().isOk())
        .andExpect(content().bytes(pdf))
        .andExpect(header().string("Content-Disposition", "attachment; filename=\"resume.pdf\""));
    mvc.perform(get("/"))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("href=\"/resume\"")));
    mvc.perform(
            multipart("/admin/files/resume")
                .file(
                    new MockMultipartFile(
                        "file", "bad.pdf", "application/pdf", "not a PDF".getBytes()))
                .with(user("editor").roles("ADMIN"))
                .with(csrf()))
        .andExpect(flash().attributeExists("problem"));
    assertThat(assets.findById("resume").orElseThrow().getData()).isEqualTo(pdf);
    mvc.perform(post("/admin/files/resume/delete").with(user("editor").roles("ADMIN")).with(csrf()))
        .andExpect(status().is3xxRedirection());
    mvc.perform(get("/files/resume")).andExpect(status().isNotFound());
    mvc.perform(get("/resume")).andExpect(status().isNotFound());
  }

  @Test
  void sectionEditorUpdatesHomeAndArticleImage() throws Exception {
    mvc.perform(post("/admin/section/home/text")
            .with(user("editor").roles("ADMIN"))
            .with(csrf())
            .param("home.intro", "A new introduction"))
        .andExpect(redirectedUrl("/admin/section/home"));
    mvc.perform(get("/"))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("A new introduction")));

    ByteArrayOutputStream stream = new ByteArrayOutputStream();
    ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", stream);
    byte[] image = stream.toByteArray();
    mvc.perform(multipart("/admin/files/portrait")
            .file(new MockMultipartFile("file", "photo.png", "image/png", image))
            .param("returnTo", "home")
            .with(user("editor").roles("ADMIN"))
            .with(csrf()))
        .andExpect(redirectedUrl("/admin/section/home"));
    mvc.perform(get("/"))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("/files/portrait")));
    byte[] cropped = mvc.perform(get("/files/portrait"))
        .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
    BufferedImage output = ImageIO.read(new java.io.ByteArrayInputStream(cropped));
    assertThat(output.getWidth()).isEqualTo(600);
    assertThat(output.getHeight()).isEqualTo(600);
    mvc.perform(get("/files/portrait-source")).andExpect(status().isNotFound());
    mvc.perform(get("/admin/files/portrait/source").with(user("editor").roles("ADMIN")))
        .andExpect(status().isOk()).andExpect(content().bytes(image));
    mvc.perform(multipart("/admin/files/portrait")
            .param("cropX", "0.75").param("cropY", "0.5").param("cropZoom", "2")
            .param("returnTo", "home")
            .with(user("editor").roles("ADMIN")).with(csrf()))
        .andExpect(redirectedUrl("/admin/section/home"));
    assertThat(assets.findById("portrait-crop")).isPresent();
    mvc.perform(get("/admin/section/home").with(user("editor").roles("ADMIN")))
        .andExpect(status().isOk())
        .andExpect(content().string(org.hamcrest.Matchers.containsString("data-portrait-editor")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("id=\"portrait-zoom\"")));

    ContentItem article = cms.publicItems(ContentKind.BLOG).getFirst();
    mvc.perform(get("/admin/edit/" + article.getId()).with(user("editor").roles("ADMIN")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("id=\"article-editor\"")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("id=\"article-preview\"")));
    String pasted = "<div><h2>How it works</h2><div>Branch&nbsp;A <strong>commits</strong> first.</div></div>"
        + "<ul><li>Debit</li><li>Credit</li></ul><blockquote>Retry safely.</blockquote>"
        + "<p><a href='https://example.com'>Reference</a></p><script>alert(1)</script>";
    String preview = mvc.perform(post("/admin/article-preview")
            .param("body", pasted).with(user("editor").roles("ADMIN")).with(csrf()))
        .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    assertThat(preview).contains("<h2>How it works</h2>", "<p>Branch A <strong>commits</strong> first.</p>",
        "<li>Debit</li>", "<blockquote>", "href=\"https://example.com\"");
    assertThat(preview).doesNotContain("&nbsp;", "<script>");
    String imageUrl = mvc.perform(multipart("/admin/article-images")
            .file(new MockMultipartFile("file", "pasted.png", "image/png", image))
            .with(user("editor").roles("ADMIN")).with(csrf()))
        .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    mvc.perform(get(imageUrl)).andExpect(status().isOk()).andExpect(content().bytes(image));
    mvc.perform(post("/admin/article-images/import")
            .param("url", "http://127.0.0.1/private")
            .with(user("editor").roles("ADMIN")).with(csrf()))
        .andExpect(status().isBadRequest());
    mvc.perform(multipart("/admin/save/BLOG")
            .file(new MockMultipartFile("coverImage", "cover.png", "image/png", image))
            .param("id", article.getId().toString())
            .param("title", article.getTitle())
            .param("subtitle", article.getSubtitle())
            .param("summary", article.getSummary())
            .param("body", pasted + "<figure><img src='" + imageUrl + "' alt='Pasted image'></figure>")
            .param("secondaryUrl", article.getSecondaryUrl())
            .param("visible", "true")
            .with(user("editor").roles("ADMIN"))
            .with(csrf()))
        .andExpect(redirectedUrl("/admin/section/writings"));
    mvc.perform(get("/blog/" + article.getId()))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("/files/cover-" + article.getId())))
        .andExpect(content().string(org.hamcrest.Matchers.containsString(imageUrl)))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("<h2>How it works</h2>")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("<p>Branch A <strong>commits</strong> first.</p>")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("<li>Debit</li>")));
    mvc.perform(get("/files/cover-" + article.getId()))
        .andExpect(status().isOk())
        .andExpect(content().bytes(image));
  }

}
