-- zrc_classic: les spiders cassent le verre au contact pendant la partie.
-- Aucun objet n'est lâché ; le journal restaure les blocs en fin de partie.
-- Retirer ce fichier puis /zrc reload désactive la règle pour cette map.
classic.break_on_contact("spider", {"#forge:glass", "#forge:glass_panes"})
