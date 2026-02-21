-- Migration idempotente: rendre num_dossier unique (si renseigné)
-- Remarque: MySQL autorise plusieurs NULL dans une colonne UNIQUE.
-- À exécuter sur la base `credit`

-- 1) ajouter l'index unique si absent
SET @idx := (
  SELECT COUNT(1)
  FROM information_schema.statistics
  WHERE table_schema = DATABASE()
    AND table_name = 'dossier_client'
    AND index_name = 'uk_dossier_num_dossier'
);

SET @sql := IF(@idx = 0,
  'ALTER TABLE `dossier_client` ADD UNIQUE KEY `uk_dossier_num_dossier` (`num_dossier`)',
  'SELECT 1'
);

PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

