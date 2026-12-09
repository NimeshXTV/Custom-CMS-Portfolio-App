package com.nimesh.portfolio.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import lombok.*;

@Entity
@Table(name = "portfolio_messages")
@Getter
@Setter
public class ContactMessage {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @NotBlank
  @Size(max = 100)
  private String name = "";

  @NotBlank
  @Email
  @Size(max = 254)
  private String email = "";

  @NotBlank
  @Size(max = 200)
  private String subject = "";

  @NotBlank
  @Size(max = 5000)
  @Column(columnDefinition = "TEXT")
  private String message = "";

  private Instant receivedAt = Instant.now();
  private boolean handled = false;
  @Transient private String website = "";
}
