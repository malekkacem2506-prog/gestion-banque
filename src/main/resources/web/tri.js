// Tri des tableaux par clic sur un en-tête de colonne (équivalent du tri des JTable en Swing).
// Les cellules de montants et de dates portent un attribut data-valeur (ex. "1234.500",
// "2026-12-03T09:15") : on trie sur cette valeur brute et non sur le texte affiché.
document.addEventListener("DOMContentLoaded", () => {
    document.querySelectorAll("table.triable").forEach((table) => {
        table.querySelectorAll("th").forEach((entete, colonne) => {
            entete.addEventListener("click", () => trier(table, entete, colonne));
        });
    });
});

function valeurCellule(ligne, colonne) {
    const cellule = ligne.children[colonne];
    if (!cellule) return "";
    return cellule.dataset.valeur !== undefined ? cellule.dataset.valeur : cellule.textContent.trim();
}

function trier(table, entete, colonne) {
    const croissant = !entete.classList.contains("croissant");
    table.querySelectorAll("th").forEach((th) => th.classList.remove("croissant", "decroissant"));
    entete.classList.add(croissant ? "croissant" : "decroissant");

    const corps = table.tBodies[0];
    const lignes = Array.from(corps.rows);
    lignes.sort((a, b) => {
        const va = valeurCellule(a, colonne);
        const vb = valeurCellule(b, colonne);
        const na = parseFloat(va);
        const nb = parseFloat(vb);
        const nombres = va !== "" && vb !== "" && !isNaN(na) && !isNaN(nb) && isFinite(va) && isFinite(vb);
        const resultat = nombres ? na - nb : va.localeCompare(vb, "fr");
        return croissant ? resultat : -resultat;
    });
    lignes.forEach((ligne) => corps.appendChild(ligne));
}
