-- Migration idempotente: ajouter num_dossier à dossier_client si absent
-- À exécuter sur la base `credit`

ALTER TABLE `dossier_client`
  ADD COLUMN IF NOT EXISTS `num_dossier` INT NULL AFTER `idDossier`;

