// Passage d'une évaluation : chrono, sauvegarde locale, clavier d'accents, limite d'écoutes, etc.
(function () {
    'use strict';
    const form = document.getElementById('formulaire');
    if (!form) return;
    const cle = 'eval-' + form.dataset.cle;
    let envoye = false;
    const urlVerifier = form.dataset.verifier;

    // --- Clavier d'accents : insère dans le dernier champ actif ---
    let dernierChamp = null;
    document.addEventListener('focusin', e => {
        if (e.target.matches('input[type=text], textarea')) dernierChamp = e.target;
    });
    document.querySelectorAll('.clavier .lettre').forEach(b => {
        b.addEventListener('mousedown', e => e.preventDefault()); // garde le focus dans le champ
        b.addEventListener('click', () => {
            if (!dernierChamp) return;
            const c = dernierChamp, debut = c.selectionStart ?? c.value.length, fin = c.selectionEnd ?? c.value.length;
            c.value = c.value.slice(0, debut) + b.textContent + c.value.slice(fin);
            c.selectionStart = c.selectionEnd = debut + b.textContent.length;
            c.focus();
            c.dispatchEvent(new Event('input', {bubbles: true}));
        });
    });

    // --- Sauvegarde locale des réponses (en cas de rechargement ou de coupure) ---
    function sauvegarder() {
        if (envoye) return;
        const data = {};
        form.querySelectorAll('input, textarea, select').forEach(el => {
            if (!el.name) return;
            if (el.type === 'radio' || el.type === 'checkbox') {
                if (el.checked) (data[el.name] = data[el.name] || []).push(el.value);
            } else if (el.value) {
                data[el.name] = el.value;
            }
        });
        try { localStorage.setItem(cle, JSON.stringify(data)); } catch (e) { /* stockage plein ou interdit */ }
    }
    function restaurer() {
        let data;
        try { data = JSON.parse(localStorage.getItem(cle) || '{}'); } catch (e) { return; }
        form.querySelectorAll('input, textarea, select').forEach(el => {
            if (!el.name || !(el.name in data)) return;
            const v = data[el.name];
            if (el.type === 'radio' || el.type === 'checkbox') el.checked = Array.isArray(v) && v.includes(el.value);
            else el.value = v;
        });
    }
    if (!urlVerifier) {
        restaurer();
        form.addEventListener('input', sauvegarder);
        form.addEventListener('change', sauvegarder);
    }

    // --- Remettre dans l'ordre ---
    form.querySelectorAll('.ordre').forEach(bloc => {
        const champ = bloc.querySelector('.phrase');
        bloc.querySelectorAll('.mot').forEach(m => m.addEventListener('click', () => {
            champ.value = (champ.value ? champ.value + ' ' : '') + m.textContent;
            m.classList.add('utilise');
            sauvegarder();
        }));
        bloc.querySelector('.effacer').addEventListener('click', () => {
            champ.value = '';
            bloc.querySelectorAll('.mot').forEach(m => m.classList.remove('utilise'));
            sauvegarder();
        });
    });

    // --- Compteur de mots (production libre) ---
    form.querySelectorAll('.compte-mots').forEach(t => {
        const sortie = t.parentElement.querySelector('.nb-mots');
        const maj = () => {
            const n = t.value.trim() ? t.value.trim().split(/\s+/).length : 0;
            sortie.textContent = n + (n > 1 ? ' mots' : ' mot');
        };
        t.addEventListener('input', maj);
        maj();
    });

    // --- Limite du nombre d'écoutes ---
    document.querySelectorAll('audio.audio-limite').forEach(a => {
        const max = parseInt(a.dataset.ecoutesMax, 10);
        if (!max) return;
        const k = cle + '-ecoutes-' + a.dataset.cle;
        const info = a.parentElement.querySelector('.ecoutes');
        let n = parseInt(localStorage.getItem(k) || '0', 10);
        const afficher = () => {
            if (info) info.textContent = 'Écoutes : ' + n + ' / ' + max;
            if (n >= max && a.paused) { a.controls = false; if (info) info.textContent += ' (terminé)'; }
        };
        a.addEventListener('play', () => {
            if (a.currentTime < 0.5) {
                if (n >= max) { a.pause(); return; }
                n++;
                localStorage.setItem(k, String(n));
            }
            afficher();
        });
        a.addEventListener('ended', () => { a.currentTime = 0; afficher(); });
        afficher();
    });

    // --- Chronomètre ---
    const chrono = document.getElementById('chrono');
    if (chrono) {
        const fin = Date.now() + parseInt(chrono.dataset.restant, 10) * 1000;
        const tick = () => {
            const reste = Math.max(0, Math.round((fin - Date.now()) / 1000));
            const m = Math.floor(reste / 60), s = reste % 60;
            chrono.textContent = '⏱ ' + m + ':' + String(s).padStart(2, '0');
            chrono.classList.toggle('urgent', reste <= 60);
            if (reste === 0 && !envoye) {
                envoye = true;
                chrono.textContent = 'Temps écoulé : envoi…';
                localStorage.removeItem(cle);
                form.submit();
                return;
            }
            setTimeout(tick, 1000);
        };
        tick();
    }

    // --- Mode entraînement : vérification question par question ---
    if (urlVerifier) {
        const csrf = form.querySelector('input[type=hidden][name^="_csrf"], input[type=hidden][name="_csrf"]');
        let total = 0, totalMax = 0;
        const score = document.getElementById('score-entrainement');
        const fmt = n => String(Math.round(n * 100) / 100).replace('.', ',');
        form.querySelectorAll('.item[data-item]').forEach(item => {
            const bouton = item.querySelector('.verifier');
            const retour = item.querySelector('.retour');
            if (!bouton) return;
            bouton.addEventListener('click', async () => {
                const donnees = new URLSearchParams();
                if (csrf) donnees.append(csrf.name, csrf.value);
                item.querySelectorAll('input, textarea, select').forEach(el => {
                    if (!el.name || !el.name.startsWith('r_')) return;
                    if ((el.type === 'radio' || el.type === 'checkbox') && !el.checked) return;
                    donnees.append(el.name, el.value);
                });
                bouton.disabled = true;
                try {
                    const rep = await fetch(urlVerifier + item.dataset.item, {
                        method: 'POST', body: donnees,
                        headers: {'Content-Type': 'application/x-www-form-urlencoded', 'Accept': 'application/json'}
                    });
                    if (!rep.ok) throw new Error(rep.status);
                    const r = await rep.json();
                    retour.replaceChildren();
                    const boite = document.createElement('div');
                    const juste = !r.enAttente && r.points >= r.pointsMax - 1e-9;
                    boite.className = 'alert py-2 mb-0 ' + (r.enAttente ? 'alert-secondary' : juste ? 'alert-success' : r.points > 0 ? 'alert-warning' : 'alert-danger');
                    const titre = document.createElement('div');
                    titre.className = 'fw-semibold';
                    titre.textContent = r.enAttente ? 'Réponse libre : votre formateur la corrigera lors de l\'évaluation.'
                        : (juste ? '✔ Bravo ! ' : '✘ ') + fmt(r.points) + ' / ' + fmt(r.pointsMax);
                    boite.appendChild(titre);
                    if (!juste && r.correction) {
                        const c = document.createElement('div');
                        c.className = 'small pre';
                        c.textContent = r.correction;
                        boite.appendChild(c);
                    }
                    if (r.explication) {
                        const e = document.createElement('div');
                        e.className = 'explication small mt-2 pre';
                        e.textContent = r.explication;
                        boite.appendChild(e);
                    }
                    retour.appendChild(boite);
                    if (!r.enAttente) {
                        total += r.points; totalMax += r.pointsMax;
                        if (score) score.textContent = fmt(total) + ' / ' + fmt(totalMax);
                    }
                    item.querySelectorAll('input, textarea, select, .mot, .effacer').forEach(el => el.disabled = true);
                    bouton.textContent = 'Vérifié';
                } catch (err) {
                    bouton.disabled = false;
                    retour.textContent = 'La vérification a échoué. Réessayez.';
                }
            });
        });
    }

    // --- Envoi ---
    form.addEventListener('submit', e => {
        if (form.getAttribute('action') === '#' || urlVerifier) { e.preventDefault(); return; }
        if (!envoye && !confirm('Envoyer vos réponses ? Vous ne pourrez plus les modifier.')) { e.preventDefault(); return; }
        envoye = true;
        localStorage.removeItem(cle);
    });
    window.addEventListener('beforeunload', () => { if (!envoye && !urlVerifier) { sauvegarder(); } });
})();
