package com.nimesh.portfolio.repository;

import com.nimesh.portfolio.entity.ContentItem;
import com.nimesh.portfolio.entity.ContentKind;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContentRepository extends JpaRepository<ContentItem, Long> {
  List<ContentItem> findAllByKindOrderBySortOrderAscIdAsc(ContentKind kind);

  List<ContentItem> findAllByKindAndVisibleTrueOrderBySortOrderAscIdAsc(ContentKind kind);

}
