package com.mdtl.appforge.designer.repository;

import com.mdtl.appforge.designer.entity.PageVersionEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PageVersionRepository extends JpaRepository<PageVersionEntity, Long> {

    Page<PageVersionEntity> findByPageIdOrderByVersionNumberDesc(Long pageId, Pageable pageable);

    Optional<PageVersionEntity> findByPageIdAndVersionNumber(Long pageId, int versionNumber);

    @Modifying
    @Query("delete from PageVersionEntity v where v.pageId = :pageId")
    int deleteByPageId(@Param("pageId") Long pageId);
}
