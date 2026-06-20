// FIX (XSS / DOM-based, Folie 126/129/130):
// - Ausgelagertes Skript (kein Inline-Script) -> CSP kann script-src ohne 'unsafe-inline' setzen.
// - textContent statt innerHTML: der gewaehlte Dateiname wird als Text gesetzt und niemals als
//   HTML interpretiert (verhindert DOM-based XSS ueber praeparierte Dateinamen).
document.addEventListener('DOMContentLoaded', function () {
    var input = document.querySelector('.custom-file-input');
    if (!input) {
        return;
    }
    input.addEventListener('change', function (e) {
        var fileName = (e.target.files && e.target.files.length) ? e.target.files[0].name : 'Choose file...';
        var label = e.target.nextElementSibling;
        if (label) {
            label.textContent = fileName;
        }
    });
});
