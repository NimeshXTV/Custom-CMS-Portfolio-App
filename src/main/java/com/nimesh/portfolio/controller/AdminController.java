package com.nimesh.portfolio.controller;

import com.nimesh.portfolio.config.TextDefaults;
import com.nimesh.portfolio.config.AdminSections;
import com.nimesh.portfolio.dto.ViewData;
import com.nimesh.portfolio.exception.UploadErrors;
import com.nimesh.portfolio.entity.*;
import com.nimesh.portfolio.repository.*;
import com.nimesh.portfolio.service.CmsService;
import com.nimesh.portfolio.service.HtmlSanitizer;

import jakarta.validation.Valid;
import java.io.*;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;
import javax.imageio.ImageIO;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {
  private final CmsService cms;
  private final HtmlSanitizer htmlSanitizer;
  private final ContentRepository contents;
  private final MessageRepository messages;
  private final AssetRepository assets;

  @ModelAttribute("kinds")
  public ContentKind[] kinds() {
    return ContentKind.values();
  }

  @ModelAttribute("icons")
  public List<String> icons() {
    return List.of(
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
        "link");
  }

  @GetMapping
  public String dashboard(Model model) {
    model.addAttribute("sections", AdminSections.ALL);
    model.addAttribute("unread", messages.countByHandledFalse());
    return "admin/dashboard";
  }

  @GetMapping("/section/{sectionId}")
  public String section(@PathVariable String sectionId, Model model) {
    AdminSections.Section section = AdminSections.ALL.get(sectionId);
    if (section == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    Map<ContentKind, List<ContentItem>> collections = new LinkedHashMap<>();
    for (ContentKind kind : section.collections())
      collections.put(kind, contents.findAllByKindOrderBySortOrderAscIdAsc(kind));
    model.addAttribute("sectionId", sectionId);
    model.addAttribute("section", section);
    model.addAttribute("collections", collections);
    Map<String, String> primaryFields = new LinkedHashMap<>();
    Map<String, String> extraFields = new LinkedHashMap<>();
    if ("site".equals(sectionId)) {
      Set<String> primaryKeys = Set.of("site.description", "site.footer", "site.location");
      section.fields().forEach((key, label) -> {
        if (primaryKeys.contains(key)) primaryFields.put(key, label);
        else extraFields.put(key, label);
      });
    } else {
      primaryFields.putAll(section.fields());
    }
    model.addAttribute("primaryFields", primaryFields);
    model.addAttribute("extraFields", extraFields);
    if ("home".equals(sectionId))
      model.addAttribute("portraitCrop", assets.findById("portrait-crop")
          .map(asset -> new String(asset.getData(), java.nio.charset.StandardCharsets.UTF_8))
          .orElse("0.5,0.5,1.5"));
    model.addAttribute("previewUrl", switch (sectionId) {
      case "writings" -> "/#blog";
      case "projects" -> "/#projects";
      case "building" -> "/#building";
      case "contact" -> "/#contact";
      case "resume" -> "/resume";
      default -> "/";
    });
    return "admin/section";
  }

  @PostMapping("/section/{sectionId}/text")
  public String saveSectionText(
      @PathVariable String sectionId,
      @RequestParam Map<String, String> values,
      RedirectAttributes flash) {
    AdminSections.Section section = AdminSections.ALL.get(sectionId);
    if (section == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    Map<String, String> allowed = new LinkedHashMap<>();
    section.fields().keySet().forEach(key -> {
      if (values.containsKey(key)) allowed.put(key, values.get(key));
    });
    cms.saveText(allowed);
    flash.addFlashAttribute("notice", "Changes saved.");
    return "redirect:/admin/section/" + sectionId;
  }

  @GetMapping("/content/{kind}")
  public String list(@PathVariable ContentKind kind, Model model) {
    model.addAttribute("kind", kind);
    model.addAttribute("items", contents.findAllByKindOrderBySortOrderAscIdAsc(kind));
    model.addAttribute("parentSection", sectionFor(kind));
    return "admin/list";
  }

  @GetMapping("/content/{kind}/new")
  public String newItem(@PathVariable ContentKind kind, Model model) {
    ContentItem item = new ContentItem();
    item.setKind(kind);
    item.setSortOrder(contents.findAllByKindOrderBySortOrderAscIdAsc(kind).size() * 10);
    if (kind == ContentKind.BLOG) item.setPublishedOn(java.time.LocalDate.now());
    model.addAttribute("item", item);
    model.addAttribute("hasCover", false);
    return "admin/edit";
  }

  @GetMapping("/edit/{id}")
  public String edit(@PathVariable Long id, Model model) {
    model.addAttribute("item", cms.require(id));
    model.addAttribute("hasCover", assets.existsById("cover-" + id));
    return "admin/edit";
  }

  @PostMapping(value = "/article-preview", produces = MediaType.TEXT_HTML_VALUE)
  @ResponseBody
  public String previewArticle(@RequestParam String body) {
    return htmlSanitizer.sanitize(body);
  }

  @PostMapping("/save/{kind}")
  public String save(
      @PathVariable ContentKind kind,
      @RequestParam(required = false) Long id,
      @RequestParam(required = false) MultipartFile coverImage,
      @Valid @ModelAttribute("item") ContentItem form,
      BindingResult errors,
      Model model,
      RedirectAttributes flash) {
    ContentItem existing = id == null ? new ContentItem() : cms.require(id);
    if (id != null && existing.getKind() != kind)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    form.setKind(kind);
    form.setId(id);
    if (!cms.safeUrl(form.getPrimaryUrl(), kind == ContentKind.SOCIAL))
      errors.rejectValue(
          "primaryUrl",
          "url",
          "Use a complete https:// URL"
              + (kind == ContentKind.SOCIAL ? " or mailto: address" : ""));
    if (!cms.safeUrl(form.getSecondaryUrl(), false))
      errors.rejectValue("secondaryUrl", "url", "Use a complete https:// URL");
    byte[] coverBytes = null;
    if (coverImage != null && !coverImage.isEmpty()) {
      if (kind != ContentKind.BLOG || coverImage.getSize() > 5 * 1024 * 1024) {
        errors.rejectValue("body", "image", "Choose a blog image no larger than 5 MB.");
      } else {
        try {
          coverBytes = coverImage.getBytes();
          if (imageType(coverBytes) == null) {
            errors.rejectValue("body", "image", "Choose a valid PNG or JPEG image.");
          }
        } catch (IOException e) {
          errors.rejectValue("body", "image", "The image could not be read.");
        }
      }
    }
    if (errors.hasErrors()) {
      if (kind == ContentKind.BLOG) form.setBody(htmlSanitizer.sanitize(form.getBody()));
      model.addAttribute("hasCover", id != null && assets.existsById("cover-" + id));
      return "admin/edit";
    }
    // Copy only editor-owned fields; preserve import identity and persistence metadata.
    existing.setKind(kind);
    existing.setTitle(form.getTitle());
    existing.setSubtitle(form.getSubtitle());
    existing.setSummary(form.getSummary());
    existing.setBody(form.getBody());
    existing.setTags(form.getTags());
    existing.setPrimaryUrl(form.getPrimaryUrl());
    existing.setSecondaryUrl(form.getSecondaryUrl());
    existing.setLinkLabel(form.getLinkLabel());
    existing.setIcon(form.getIcon());
    existing.setPublishedOn(form.getPublishedOn());
    existing.setVisible(form.isVisible());
    existing.setFeatured(form.isFeatured());
    existing.setSortOrder(form.getSortOrder());
    ContentItem saved = cms.save(existing);
    if (coverBytes != null) {
      String type = imageType(coverBytes);
      Asset cover = new Asset();
      cover.setName("cover-" + saved.getId());
      cover.setFilename(type.equals("image/png") ? "article.png" : "article.jpg");
      cover.setMediaType(type);
      cover.setData(coverBytes);
      assets.save(cover);
    }
    flash.addFlashAttribute("notice", "Content saved.");
    return "redirect:/admin/section/" + sectionFor(kind);
  }

  private String sectionFor(ContentKind kind) {
    return switch (kind) {
      case PROJECT -> "projects";
      case BLOG -> "writings";
      case BUILDING -> "building";
      case RESPONSIBILITY -> "home";
      case SOCIAL -> "contact";
      default -> "site";
    };
  }

  @PostMapping("/edit/{id}/cover/delete")
  public String deleteCover(@PathVariable Long id, RedirectAttributes flash) {
    ContentItem item = cms.require(id);
    if (item.getKind() != ContentKind.BLOG)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    assets.deleteById("cover-" + id);
    flash.addFlashAttribute("notice", "Article image removed.");
    return "redirect:/admin/edit/" + id;
  }

  private String imageType(byte[] bytes) {
    boolean png = bytes.length > 8 && bytes[0] == (byte) 0x89
        && bytes[1] == 0x50 && bytes[2] == 0x4e && bytes[3] == 0x47;
    boolean jpg = bytes.length > 3 && bytes[0] == (byte) 0xff
        && bytes[1] == (byte) 0xd8 && bytes[2] == (byte) 0xff;
    if (!png && !jpg) return null;
    try {
      if (ImageIO.read(new ByteArrayInputStream(bytes)) == null) return null;
    } catch (IOException e) {
      return null;
    }
    return png ? "image/png" : "image/jpeg";
  }

  @PostMapping("/article-images")
  @ResponseBody
  public String uploadArticleImage(@RequestParam MultipartFile file) throws IOException {
    if (file.isEmpty() || file.getSize() > 5 * 1024 * 1024)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Image must be 5 MB or less");
    byte[] bytes = file.getBytes();
    String type = imageType(bytes);
    if (type == null)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a PNG or JPEG image");
    return saveArticleImage(bytes, type);
  }

  @PostMapping("/article-images/import")
  @ResponseBody
  public String importMediumImage(@RequestParam String url) throws IOException {
    URI uri;
    try {
      uri = URI.create(url);
    } catch (IllegalArgumentException e) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid image URL");
    }
    if (!"https".equalsIgnoreCase(uri.getScheme())
        || !"miro.medium.com".equalsIgnoreCase(uri.getHost())
        || uri.getUserInfo() != null || (uri.getPort() != -1 && uri.getPort() != 443))
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only Medium images can be imported");
    try {
      HttpClient client = HttpClient.newBuilder()
          .connectTimeout(Duration.ofSeconds(5))
          .followRedirects(HttpClient.Redirect.NEVER).build();
      HttpRequest request = HttpRequest.newBuilder(uri)
          .timeout(Duration.ofSeconds(12))
          .header("User-Agent", "Mozilla/5.0 PortfolioEditor/1.0")
          .header("Accept", "image/png,image/jpeg")
          .GET().build();
      HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
      try (InputStream stream = response.body()) {
        if (response.statusCode() != 200)
          throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Medium image is unavailable");
        byte[] bytes = stream.readNBytes(5 * 1024 * 1024 + 1);
        String type = bytes.length <= 5 * 1024 * 1024 ? imageType(bytes) : null;
        if (type == null)
          throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Medium image must be PNG or JPEG under 5 MB");
        return saveArticleImage(bytes, type);
      }
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Medium image import interrupted");
    }
  }

  private String saveArticleImage(byte[] bytes, String type) {
    String name = "inline-" + UUID.randomUUID();
    Asset image = new Asset();
    image.setName(name);
    image.setFilename(type.equals("image/png") ? "article-image.png" : "article-image.jpg");
    image.setMediaType(type);
    image.setData(bytes);
    assets.save(image);
    return "/files/" + name;
  }

  @PostMapping("/delete/{id}")
  public String delete(@PathVariable Long id, RedirectAttributes flash) {
    ContentItem item = cms.require(id);
    if (item.getKind() == ContentKind.BLOG) assets.deleteById("cover-" + id);
    contents.delete(item);
    flash.addFlashAttribute("notice", "Content deleted.");
    return "redirect:/admin/content/" + item.getKind();
  }

  @PostMapping("/move/{id}")
  public String move(@PathVariable Long id, @RequestParam int direction) {
    if (direction != -1 && direction != 1)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    ContentKind kind = cms.require(id).getKind();
    cms.move(id, direction);
    return "redirect:/admin/content/" + kind;
  }

  @GetMapping("/text")
  public String text(Model model) {
    Map<String, List<String>> groups = new LinkedHashMap<>();
    TextDefaults.VALUES
        .keySet()
        .forEach(k -> groups.computeIfAbsent(k.split("\\.")[0], x -> new ArrayList<>()).add(k));
    model.addAttribute("groups", groups);
    return "admin/text";
  }

  @PostMapping("/text")
  public String saveText(@RequestParam Map<String, String> values, RedirectAttributes flash) {
    cms.saveText(values);
    flash.addFlashAttribute("notice", "Site text saved.");
    return "redirect:/admin/text";
  }

  @GetMapping("/files")
  public String files() {
    return "admin/files";
  }

  @GetMapping("/files/portrait/source")
  @ResponseBody
  public ResponseEntity<byte[]> portraitSource() {
    Asset source = assets.findById("portrait-source")
        .or(() -> assets.findById("portrait"))
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType(source.getMediaType()))
        .body(source.getData());
  }

  @PostMapping("/files/{name}")
  public String upload(
      @PathVariable String name,
      @RequestParam(required = false) MultipartFile file,
      @RequestParam(defaultValue = "0.5") double cropX,
      @RequestParam(defaultValue = "0.5") double cropY,
      @RequestParam(defaultValue = "1.5") double cropZoom,
      @RequestParam(required = false) String returnTo,
      RedirectAttributes flash)
      throws IOException {
    if (!Set.of("resume", "portrait").contains(name))
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    if (file != null && file.getSize() > 5 * 1024 * 1024) {
      flash.addFlashAttribute("problem", "Choose a file no larger than 5 MB.");
      return fileReturn(returnTo);
    }
    boolean newFile = file != null && !file.isEmpty();
    if (!newFile && name.equals("resume")) {
      flash.addFlashAttribute("problem", "Choose a PDF file.");
      return fileReturn(returnTo);
    }
    Asset source = name.equals("portrait")
        ? assets.findById("portrait-source").or(() -> assets.findById("portrait")).orElse(null)
        : null;
    if (!newFile && source == null) {
      flash.addFlashAttribute("problem", "Choose a photo first.");
      return fileReturn(returnTo);
    }
    byte[] bytes = newFile ? file.getBytes() : source.getData();
    String type;
    String filename;
    if (name.equals("resume")) {
      if (bytes.length < 5
          || !new String(bytes, 0, 5, java.nio.charset.StandardCharsets.US_ASCII).equals("%PDF-")) {
        flash.addFlashAttribute("problem", "The resume must be a PDF file.");
        return fileReturn(returnTo);
      }
      type = "application/pdf";
      filename = "resume.pdf";
    } else {
      boolean png =
          bytes.length > 8
              && bytes[0] == (byte) 0x89
              && bytes[1] == 0x50
              && bytes[2] == 0x4e
              && bytes[3] == 0x47;
      boolean jpg =
          bytes.length > 3
              && bytes[0] == (byte) 0xff
              && bytes[1] == (byte) 0xd8
              && bytes[2] == (byte) 0xff;
      BufferedImage original = (png || jpg) ? ImageIO.read(new ByteArrayInputStream(bytes)) : null;
      if (original == null || (long) original.getWidth() * original.getHeight() > 25_000_000) {
        flash.addFlashAttribute("problem", "Choose a valid PNG or JPEG image.");
        return fileReturn(returnTo);
      }
      if (!Double.isFinite(cropX) || !Double.isFinite(cropY) || !Double.isFinite(cropZoom)
          || cropX < 0 || cropX > 1 || cropY < 0 || cropY > 1
          || cropZoom < 1 || cropZoom > 4) {
        flash.addFlashAttribute("problem", "Adjust the photo crop and try again.");
        return fileReturn(returnTo);
      }
      if (newFile) {
        Asset originalAsset = new Asset();
        originalAsset.setName("portrait-source");
        originalAsset.setFilename(png ? "portrait-original.png" : "portrait-original.jpg");
        originalAsset.setMediaType(png ? "image/png" : "image/jpeg");
        originalAsset.setData(bytes);
        assets.save(originalAsset);
      }
      int side = Math.max(1, (int) Math.round(Math.min(original.getWidth(), original.getHeight()) / cropZoom));
      int left = (int) Math.round(cropX * original.getWidth() - side / 2.0);
      int top = (int) Math.round(cropY * original.getHeight() - side / 2.0);
      left = Math.max(0, Math.min(left, original.getWidth() - side));
      top = Math.max(0, Math.min(top, original.getHeight() - side));
      BufferedImage cropped = new BufferedImage(600, 600, BufferedImage.TYPE_INT_ARGB);
      Graphics2D graphics = cropped.createGraphics();
      graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
      graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
      graphics.drawImage(original, 0, 0, 600, 600, left, top, left + side, top + side, null);
      graphics.dispose();
      ByteArrayOutputStream output = new ByteArrayOutputStream();
      ImageIO.write(cropped, "png", output);
      bytes = output.toByteArray();
      type = "image/png";
      filename = "portrait.png";
      Asset crop = new Asset();
      crop.setName("portrait-crop");
      crop.setFilename("portrait-crop.txt");
      crop.setMediaType("text/plain");
      crop.setData((cropX + "," + cropY + "," + cropZoom)
          .getBytes(java.nio.charset.StandardCharsets.UTF_8));
      assets.save(crop);
    }
    Asset asset = new Asset();
    asset.setName(name);
    asset.setFilename(filename);
    asset.setMediaType(type);
    asset.setData(bytes);
    assets.save(asset);
    flash.addFlashAttribute("notice", name.equals("resume") ? "Resume updated." : "Home photo updated.");
    return fileReturn(returnTo);
  }

  @PostMapping("/files/{name}/delete")
  public String deleteFile(
      @PathVariable String name,
      @RequestParam(required = false) String returnTo,
      RedirectAttributes flash) {
    if (!Set.of("resume", "portrait").contains(name))
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    assets.deleteById(name);
    if (name.equals("portrait")) {
      assets.deleteById("portrait-source");
      assets.deleteById("portrait-crop");
    }
    flash.addFlashAttribute("notice", "File removed.");
    return fileReturn(returnTo);
  }

  private String fileReturn(String returnTo) {
    return returnTo != null && Set.of("home", "resume").contains(returnTo)
        ? "redirect:/admin/section/" + returnTo
        : "redirect:/admin/files";
  }

  @GetMapping("/messages")
  public String inbox(@RequestParam(defaultValue = "0") int page, Model model) {
    model.addAttribute(
        "inbox", messages.findAllByOrderByReceivedAtDesc(PageRequest.of(Math.max(0, page), 20)));
    return "admin/messages";
  }

  @PostMapping("/messages/{id}/handled")
  public String handled(@PathVariable Long id) {
    ContactMessage message =
        messages.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    message.setHandled(!message.isHandled());
    messages.save(message);
    return "redirect:/admin/messages";
  }

  @PostMapping("/messages/{id}/delete")
  public String deleteMessage(@PathVariable Long id) {
    messages.deleteById(id);
    return "redirect:/admin/messages";
  }
}
