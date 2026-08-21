-- ============================================
-- SCRIPT DE DONNÉES DE TEST — BIBLIOTHÈQUE
-- ============================================
-- Références :
--   L1          → livre disponible (aucun emprunt)
--   L2, L3, L4, L5 → quatre livres empruntés et non rendus
--   A1          → adhérent réservataire principal
--   A2          → adhérent qui saturera son quota (3 réservations actives)
--   A3          → emprunteur qui détient L2 à L5
-- ============================================

-- 1. NETTOYAGE COMPLET (DELETE est plus sûr que TRUNCATE au premier lancement)
DELETE FROM user_role;
DELETE FROM reservation;
DELETE FROM borrow;
DELETE FROM books;
DELETE FROM role;
DELETE FROM users;

-- ============================================
-- 2. RÔLES
-- ============================================
INSERT INTO role (role_name) VALUES
    ('Admin'),     -- id = 1 (cohérent avec @PreAuthorize("hasRole('Admin')"))
    ('Adherent');  -- id = 2

-- ============================================
-- 3. UTILISATEURS
--    Mot de passe : "password123" (BCrypt)
-- ============================================
INSERT INTO users (name, username, password) VALUES
    ('Administrateur',      'admin',     '$2b$12$UmD3NNcpdJ9pLKIpLuDNoON/w1BYvqsqT7oKJmDmObblLA94nAqL6'),  -- A0 : admin
    ('Adhérent Principal',  'adherent1', '$2b$12$UmD3NNcpdJ9pLKIpLuDNoON/w1BYvqsqT7oKJmDmObblLA94nAqL6'),  -- A1 : réservataire principal
    ('Adhérent Saturation', 'adherent2', '$2b$12$UmD3NNcpdJ9pLKIpLuDNoON/w1BYvqsqT7oKJmDmObblLA94nAqL6'),  -- A2 : sature le quota
    ('Emprunteur L2-L5',    'adherent3', '$2b$12$UmD3NNcpdJ9pLKIpLuDNoON/w1BYvqsqT7oKJmDmObblLA94nAqL6');  -- A3 : emprunteur

-- ============================================
-- 4. ASSOCIATIONS UTILISATEUR → RÔLE
-- ============================================
INSERT INTO user_role (user_id, role_id) VALUES
    (1, 1),  -- A0 → ADMIN
    (2, 2),  -- A1 → ADHERENT
    (3, 2),  -- A2 → ADHERENT
    (4, 2);  -- A3 → ADHERENT

-- ============================================
-- 5. LIVRES
-- ============================================
-- L1 : disponible — 5 exemplaires, aucun emprunt
-- L2-L5 : indisponibles — 0 exemplaires, tous empruntés par A3
INSERT INTO books (book_name, book_author, book_genre, no_of_copies) VALUES
    ('Le Petit Prince',       'Antoine de Saint-Exupéry', 'Conte',  5),  -- L1 (id=1)
    ('L''Étranger',           'Albert Camus',             'Roman',  0),  -- L2 (id=2)
    ('Les Misérables',        'Victor Hugo',              'Roman',  0),  -- L3 (id=3)
    ('Germinal',              'Émile Zola',               'Roman',  0),  -- L4 (id=4)
    ('Madame Bovary',         'Gustave Flaubert',         'Roman',  0);  -- L5 (id=5)

-- ============================================
-- 6. EMPRUNTS — A3 détient L2 à L5 (non rendus)
-- ============================================
INSERT INTO borrow (book_id, user_id, issue_date, return_date, due_date) VALUES
    (2, 4, '2026-08-10', NULL, '2026-08-24'),  -- A3 emprunte L2
    (3, 4, '2026-08-10', NULL, '2026-08-24'),  -- A3 emprunte L3
    (4, 4, '2026-08-12', NULL, '2026-08-26'),  -- A3 emprunte L4
    (5, 4, '2026-08-14', NULL, '2026-08-28');  -- A3 emprunte L5

-- ============================================
-- 7. RÉSERVATIONS
-- ============================================
-- A1 (réservataire principal) : 2 réservations actives
-- A2 (sature quota)           : 3 réservations actives (limite RG-03)
--
-- Toutes sur des livres indisponibles (L2-L5 → noOfCopies = 0, respecte RG-01)

-- A1 : réservations actives
INSERT INTO reservation (livre_id, adherent_id, date_reservation, date_expiration, statut) VALUES
    (2, 2, '2026-08-18', '2026-08-25', 'EN_ATTENTE'),  -- A1 réserve L2
    (3, 2, '2026-08-19', '2026-08-26', 'EN_ATTENTE');  -- A1 réserve L3

-- A2 : 3 réservations actives → sature le quota (RG-03 : max 3)
INSERT INTO reservation (livre_id, adherent_id, date_reservation, date_expiration, statut) VALUES
    (4, 3, '2026-08-17', '2026-08-24', 'EN_ATTENTE'),  -- A2 réserve L4
    (5, 3, '2026-08-18', '2026-08-25', 'EN_ATTENTE'),  -- A2 réserve L5
    (2, 3, '2026-08-20', '2026-08-27', 'EN_ATTENTE');  -- A2 réserve L2

-- ============================================
-- RÉCAPITULATIF
-- ============================================
-- Livre  | noOfCopies | Emprunté par | Réservé par
-- -------|------------|-------------|------------------
-- L1 (1) |     5      |     —       |      —
-- L2 (2) |     0      |     A3      |   A1, A2
-- L3 (3) |     0      |     A3      |   A1
-- L4 (4) |     0      |     A3      |   A2
-- L5 (5) |     0      |     A3      |   A2
--
-- A1 : 2 réservations actives (sur 3 max)
-- A2 : 3 réservations actives (quota saturé)
-- A3 : 0 réservations, 4 emprunts actifs
