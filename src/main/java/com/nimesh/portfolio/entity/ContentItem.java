package com.nimesh.portfolio.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "portfolio_content")
@Getter
@Setter
public class ContentItem {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private ContentKind kind;

  @NotBlank
  @Size(max = 160)
  @Column(length = 160)
  private String title = "";

  @Size(max = 300)
  @Column(length = 300)
  private String subtitle = "";

  @Size(max = 3000)
  @Column(columnDefinition = "TEXT")
  private String summary = "";

  @Size(max = 60000)
  @Column(columnDefinition = "TEXT")
  private String body = "";

  @Size(max = 1000)
  @Column(length = 1000)
  private String tags = "";

  @Size(max = 2000)
  @Column(length = 2000)
  private String primaryUrl = "";

  @Size(max = 2000)
  @Column(length = 2000)
  private String secondaryUrl = "";

  @Size(max = 60)
  private String linkLabel = "";

  @Size(max = 40)
  private String icon = "layers";

  private LocalDate publishedOn;
  private boolean visible = true;
  private boolean featured = false;
  private int sortOrder = 0;

  public List<String> getTagList() {
    return Arrays.stream(tags.split(",")).map(String::trim).filter(s -> !s.isBlank()).toList();
  }

  public List<String> getBullets() {
    return body.lines().map(String::trim).filter(s -> !s.isBlank()).toList();
  }

  public String getDisplayBody() {
    return body == null ? "" : body.replace("&nbsp;", " ")
        .replace("&#160;", " ").replace("&#xa0;", " ")
        .replace('\u00a0', ' ').replace('\u202f', ' ');
  }

  public String getPublicUrl() {
    return primaryUrl.isBlank() ? "/blog/" + id : primaryUrl;
  }
}
