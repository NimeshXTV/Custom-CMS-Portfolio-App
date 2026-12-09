package com.nimesh.portfolio.dto;

import com.nimesh.portfolio.entity.ContentItem;
import com.nimesh.portfolio.entity.ContentKind;
import com.nimesh.portfolio.repository.AssetRepository;
import com.nimesh.portfolio.service.CmsService;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
@RequiredArgsConstructor
public class ViewData {
  private final CmsService cms;
  private final AssetRepository assets;

  @ModelAttribute("texts")
  public Map<String, String> texts() {
    return cms.texts();
  }

  @ModelAttribute("socials")
  public List<ContentItem> socials() {
    return cms.publicItems(ContentKind.SOCIAL);
  }

  @ModelAttribute("hasResume")
  public boolean hasResume() {
    return assets.existsById("resume");
  }

  @ModelAttribute("hasPortrait")
  public boolean hasPortrait() {
    return assets.existsById("portrait");
  }
}
