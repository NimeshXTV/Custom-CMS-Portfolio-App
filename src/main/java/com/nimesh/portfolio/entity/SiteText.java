package com.nimesh.portfolio.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "portfolio_text")
@Getter
@Setter
@NoArgsConstructor
public class SiteText {
  @Id
  @Column(length = 100)
  private String name;

  @Column(name = "text_value", columnDefinition = "TEXT", nullable = false)
  private String value;

  public SiteText(String name, String value) {
    this.name = name;
    this.value = value;
  }
}
