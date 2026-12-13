USE senzhi_db;
-- 只读验收：不修改任何业务数据。
SELECT COUNT(*) AS speciesCount
FROM bio_species s JOIN bio_taxon t ON t.id=s.taxon_id
WHERE s.is_deleted=0 AND s.status=1 AND t.is_deleted=0;

SELECT p.category, COUNT(*) AS publicCount
FROM cms_post p
WHERE p.is_deleted=0 AND p.status='PUBLISHED'
  AND p.published_at IS NOT NULL AND p.published_title IS NOT NULL AND p.published_content IS NOT NULL
GROUP BY p.category;

SELECT s.id,s.cn_name,s.status,s.is_deleted,s.view_count,
       CASE WHEN f.access_scope='PUBLIC' AND f.media_category='IMAGE' AND f.is_deleted=0 THEN f.id ELSE NULL END AS publicImageId
FROM bio_species s JOIN bio_taxon t ON t.id=s.taxon_id
LEFT JOIN sys_file f ON f.id=s.image_file_id
WHERE s.is_deleted=0 AND s.status=1 AND t.is_deleted=0
ORDER BY s.view_count DESC,s.id DESC LIMIT 3;

SELECT p.id,p.category,p.status,p.published_title,p.published_at,p.is_deleted,
       CASE WHEN p.published_at IS NOT NULL AND p.published_title IS NOT NULL AND p.published_content IS NOT NULL
          AND p.status='PUBLISHED' AND p.is_deleted=0 THEN 1 ELSE 0 END AS visibleOnHome
FROM cms_post p ORDER BY p.id;
