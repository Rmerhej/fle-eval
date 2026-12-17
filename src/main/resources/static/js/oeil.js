// Bouton « œil » : afficher / masquer le contenu des champs mot de passe.
(function () {
    'use strict';
    const OEIL = '<svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" fill="currentColor" viewBox="0 0 16 16" aria-hidden="true">'
        + '<path d="M16 8s-3-5.5-8-5.5S0 8 0 8s3 5.5 8 5.5S16 8 16 8M1.17 8a13 13 0 0 1 1.66-2.04C4.12 4.67 5.88 3.5 8 3.5s3.88 1.17 5.17 2.46A13 13 0 0 1 14.83 8q-.09.13-.2.3c-.38.56-.95 1.3-1.63 1.98C11.88 11.33 10.12 12.5 8 12.5s-3.88-1.17-5.17-2.46A13 13 0 0 1 1.17 8"/>'
        + '<path d="M8 5.5a2.5 2.5 0 1 0 0 5 2.5 2.5 0 0 0 0-5M4.5 8a3.5 3.5 0 1 1 7 0 3.5 3.5 0 0 1-7 0"/></svg>';
    const OEIL_BARRE = '<svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" fill="currentColor" viewBox="0 0 16 16" aria-hidden="true">'
        + '<path d="M13.36 11.24C15.04 9.74 16 8 16 8s-3-5.5-8-5.5a7 7 0 0 0-2.79.59l.77.77A6 6 0 0 1 8 3.5c2.12 0 3.88 1.17 5.17 2.46A13 13 0 0 1 14.83 8q-.09.13-.2.3c-.38.56-.95 1.3-1.63 1.98q-.2.2-.42.4z"/>'
        + '<path d="M11.3 9.18a3.5 3.5 0 0 0-4.47-4.47l.82.82a2.5 2.5 0 0 1 2.83 2.83zm-2.94 1.27.82.82a3.5 3.5 0 0 1-4.47-4.47l.82.82a2.5 2.5 0 0 0 2.83 2.83"/>'
        + '<path d="M3.35 5.47q-.27.24-.52.5A13 13 0 0 0 1.17 8l.2.3c.38.56.95 1.3 1.63 1.98C4.12 11.33 5.88 12.5 8 12.5c.72 0 1.4-.13 2.03-.37l.77.77A7 7 0 0 1 8 13.5C3 13.5 0 8 0 8s.94-1.73 2.64-3.24l.7.71zm10.3 8.89-12-12 .71-.71 12 12z"/></svg>';

    document.querySelectorAll('input[type=password]').forEach(champ => {
        let groupe = champ.parentElement;
        if (!groupe.classList.contains('input-group')) {
            groupe = document.createElement('div');
            groupe.className = 'input-group' + (champ.classList.contains('form-control-lg') ? ' input-group-lg' : '');
            champ.parentElement.insertBefore(groupe, champ);
            groupe.appendChild(champ);
        }
        const bouton = document.createElement('button');
        bouton.type = 'button';
        bouton.className = 'btn btn-outline-secondary oeil';
        bouton.innerHTML = OEIL;
        bouton.title = 'Afficher le mot de passe';
        bouton.setAttribute('aria-label', bouton.title);
        bouton.setAttribute('aria-pressed', 'false');
        bouton.addEventListener('click', () => {
            const visible = champ.type === 'password';
            champ.type = visible ? 'text' : 'password';
            bouton.innerHTML = visible ? OEIL_BARRE : OEIL;
            bouton.title = visible ? 'Masquer le mot de passe' : 'Afficher le mot de passe';
            bouton.setAttribute('aria-label', bouton.title);
            bouton.setAttribute('aria-pressed', String(visible));
            champ.focus();
        });
        groupe.appendChild(bouton);
    });
})();
