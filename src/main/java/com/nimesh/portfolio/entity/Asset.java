package com.nimesh.portfolio.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "portfolio_assets")
@Getter
@Setter
public class Asset {
  @Id private String name;
  private String filename;
  private String mediaType;

  @Column(columnDefinition = "bytea", nullable = false)
  private byte[] data;
}
