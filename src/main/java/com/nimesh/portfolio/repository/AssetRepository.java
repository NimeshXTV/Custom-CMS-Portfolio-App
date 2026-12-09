package com.nimesh.portfolio.repository;

import com.nimesh.portfolio.entity.Asset;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AssetRepository extends JpaRepository<Asset, String> {}
