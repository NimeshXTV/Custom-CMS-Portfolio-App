package com.nimesh.portfolio.repository;

import com.nimesh.portfolio.entity.SiteText;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TextRepository extends JpaRepository<SiteText, String> {}
