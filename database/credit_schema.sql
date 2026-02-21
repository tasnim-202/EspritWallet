-- Schéma MySQL (idempotent) pour la base `credit`
-- Paramètres attendus: user=root, password=""
-- À exécuter dans phpMyAdmin en sélectionnant d'abord la base `credit`.

SET FOREIGN_KEY_CHECKS = 0;
-- Optionnel: vous pouvez commenter cette ligne si votre MySQL refuse SQL_MODE
SET SQL_MODE = 'STRICT_TRANS_TABLES,NO_ENGINE_SUBSTITUTION';

-- ======================
-- 1) Utilisateur
-- ======================
CREATE TABLE IF NOT EXISTS `utilisateur` (
  `idUser` INT NOT NULL AUTO_INCREMENT,
  `nom` VARCHAR(100) NOT NULL,
  `prenom` VARCHAR(100) NOT NULL,
  `revenu` DOUBLE NOT NULL,
  `email` VARCHAR(190) NOT NULL,
  PRIMARY KEY (`idUser`),
  UNIQUE KEY `uk_utilisateur_email` (`email`)
) ENGINE=InnoDB;

-- ======================
-- 2) DossierClient
-- (1 utilisateur -> plusieurs dossiers)
-- ======================
CREATE TABLE IF NOT EXISTS `dossier_client` (
  `idDossier` INT NOT NULL AUTO_INCREMENT,
  `num_dossier` INT NULL,
  `idUser` INT NOT NULL,
  `statut` VARCHAR(30) NOT NULL,
  `dateDemande` DATE NOT NULL,
  PRIMARY KEY (`idDossier`),
  UNIQUE KEY `uk_dossier_num_dossier` (`num_dossier`),
  KEY `idx_dossier_idUser` (`idUser`),
  CONSTRAINT `fk_dossier_user`
    FOREIGN KEY (`idUser`) REFERENCES `utilisateur` (`idUser`)
    ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB;

-- ======================
-- 3) Credits
-- (1 dossier -> plusieurs crédits)
-- ======================
CREATE TABLE IF NOT EXISTS `credits` (
  `idCredit` INT NOT NULL AUTO_INCREMENT,
  `idDossier` INT NOT NULL,
  `montant` DOUBLE NOT NULL,
  `tauxInteret` DOUBLE NOT NULL,
  `duree` INT NOT NULL,
  PRIMARY KEY (`idCredit`),
  KEY `idx_credit_idDossier` (`idDossier`),
  CONSTRAINT `fk_credit_dossier`
    FOREIGN KEY (`idDossier`) REFERENCES `dossier_client` (`idDossier`)
    ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB;

-- ======================
-- 4) Echeance
-- (1 crédit -> plusieurs échéances)
-- ======================
CREATE TABLE IF NOT EXISTS `echeance` (
  `idEcheance` INT NOT NULL AUTO_INCREMENT,
  `idCredit` INT NOT NULL,
  `dateEcheance` DATE NOT NULL,
  `montantDu` DOUBLE NOT NULL,
  `statut` VARCHAR(30) NOT NULL,
  PRIMARY KEY (`idEcheance`),
  KEY `idx_echeance_idCredit` (`idCredit`),
  CONSTRAINT `fk_echeance_credit`
    FOREIGN KEY (`idCredit`) REFERENCES `credits` (`idCredit`)
    ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB;

-- ======================
-- 5) Paiement
-- (0..1 paiement pour 1 échéance)
-- ======================
CREATE TABLE IF NOT EXISTS `paiement` (
  `idPaiement` INT NOT NULL AUTO_INCREMENT,
  `idEcheance` INT NOT NULL,
  `datePaiement` DATE NOT NULL,
  `montantPaye` DOUBLE NOT NULL,
  `modePaiement` VARCHAR(30) NOT NULL,
  PRIMARY KEY (`idPaiement`),
  UNIQUE KEY `uk_paiement_idEcheance` (`idEcheance`),
  CONSTRAINT `fk_paiement_echeance`
    FOREIGN KEY (`idEcheance`) REFERENCES `echeance` (`idEcheance`)
    ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB;

-- ======================
-- 6) Retard
-- (0..1 retard pour 1 échéance)
-- ======================
CREATE TABLE IF NOT EXISTS `retard` (
  `idRetard` INT NOT NULL AUTO_INCREMENT,
  `idEcheance` INT NOT NULL,
  `nbJoursRetard` INT NOT NULL,
  `penalite` DOUBLE NOT NULL,
  PRIMARY KEY (`idRetard`),
  UNIQUE KEY `uk_retard_idEcheance` (`idEcheance`),
  CONSTRAINT `fk_retard_echeance`
    FOREIGN KEY (`idEcheance`) REFERENCES `echeance` (`idEcheance`)
    ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB;

SET FOREIGN_KEY_CHECKS = 1;

-- Fin script

