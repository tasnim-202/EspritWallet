-- Migration idempotente: supprimer la colonne `statut` de la table `credits` si elle existe.
-- MySQL 8+: DROP COLUMN IF EXISTS

ALTER TABLE `credits`
  DROP COLUMN IF EXISTS `statut`;

