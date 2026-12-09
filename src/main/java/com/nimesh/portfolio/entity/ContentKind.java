package com.nimesh.portfolio.entity;

public enum ContentKind {
  PROJECT("Projects"),
  BLOG("Blog posts"),
  BUILDING("Currently building"),
  EDUCATION("Education"),
  EXPERIENCE("Work experience"),
  RESPONSIBILITY("Responsibilities"),
  SKILL("Skill groups"),
  SOCIAL("Social links");
  private final String label;

  ContentKind(String label) {
    this.label = label;
  }

  public String getLabel() {
    return label;
  }
}
