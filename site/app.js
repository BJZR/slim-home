/* Slim Home — pequeño cliente de la API pública de GitHub Releases.
   Sin tokens, sin dependencias y con enlaces estáticos de respaldo. */
(function () {
  'use strict';

  var REPO = 'https://github.com/BJZR/slim-home';
  var API_URL = 'https://api.github.com/repos/BJZR/slim-home/releases/latest';
  var RELEASES_LATEST = REPO + '/releases/latest';
  var FALLBACK_VERSION = 'v1.0.1';
  var FALLBACK_DATE_ISO = '2026-12-01';
  var THEME_KEY = 'slim-home-theme';

  var rows = Array.prototype.slice.call(document.querySelectorAll('[data-asset-prefix]'));
  var heroDownload = document.getElementById('hero-download');
  var versionEl = document.getElementById('release-version');
  var dateEl = document.getElementById('release-date');
  var releaseLink = document.getElementById('release-link');

  var universalRow = rows.find(function (row) {
    return row.dataset.assetPrefix === 'slim-home-universal-';
  });

  function assetUrl(name) {
    return RELEASES_LATEST + '/download/' + encodeURIComponent(name);
  }

  function fallbackName(row) {
    return row.dataset.assetName || (row.dataset.assetPrefix + FALLBACK_VERSION + '.apk');
  }

  function applyRow(row, name) {
    if (!row || !name) return;
    var link = row.querySelector('[data-download-link]');
    var label = row.querySelector('[data-asset-name]');
    if (link) {
      link.href = assetUrl(name);
      link.setAttribute('aria-label', 'Descargar ' + name);
    }
    if (label) label.textContent = name;
  }

  function pickAssetName(assets, row) {
    if (!row || !row.dataset.assetPrefix) return '';
    var prefix = row.dataset.assetPrefix;
    var wanted = fallbackName(row);

    var candidates = assets.filter(function (asset) {
      return asset && typeof asset.name === 'string' &&
        asset.name.indexOf(prefix) === 0 &&
        /\.apk$/i.test(asset.name);
    });

    var exact = candidates.find(function (asset) { return asset.name === wanted; });
    if (exact) return exact.name;

    candidates.sort(function (a, b) {
      var aPreferred = a.name.indexOf(FALLBACK_VERSION) !== -1 ? 0 : 1;
      var bPreferred = b.name.indexOf(FALLBACK_VERSION) !== -1 ? 0 : 1;
      return aPreferred - bPreferred || a.name.localeCompare(b.name);
    });

    return candidates.length ? candidates[0].name : wanted;
  }

  function formatDate(iso) {
    if (!iso) return '';
    var date = new Date(iso);
    if (isNaN(date.getTime())) return '';
    try {
      return new Intl.DateTimeFormat('es-ES', {
        day: 'numeric', month: 'short', year: 'numeric'
      }).format(date);
    } catch (e) {
      return iso.slice(0, 10);
    }
  }

  function setMeta(version, iso) {
    if (versionEl) versionEl.textContent = version || FALLBACK_VERSION;
    if (dateEl) {
      var formatted = formatDate(iso);
      dateEl.textContent = formatted || formatDate(FALLBACK_DATE_ISO);
      if (formatted) dateEl.setAttribute('datetime', iso);
      else dateEl.setAttribute('datetime', FALLBACK_DATE_ISO);
    }
  }

  function applyFallback() {
    rows.forEach(function (row) { applyRow(row, fallbackName(row)); });
    if (heroDownload) heroDownload.href = assetUrl('slim-home-universal-' + FALLBACK_VERSION + '.apk');
    setMeta(FALLBACK_VERSION, FALLBACK_DATE_ISO);
    if (releaseLink) releaseLink.href = RELEASES_LATEST;
  }

  function applyRelease(release) {
    var assets = Array.isArray(release.assets) ? release.assets : [];

    rows.forEach(function (row) {
      applyRow(row, pickAssetName(assets, row));
    });

    var universalName = universalRow ? pickAssetName(assets, universalRow) :
      'slim-home-universal-' + FALLBACK_VERSION + '.apk';
    if (heroDownload) heroDownload.href = assetUrl(universalName);

    var version = release.tag_name || release.name || FALLBACK_VERSION;
    var iso = release.published_at || release.created_at || FALLBACK_DATE_ISO;
    setMeta(version, iso);
    if (releaseLink && release.html_url) releaseLink.href = release.html_url;
  }

  function loadLatestRelease() {
    if (!window.fetch || !window.AbortController) {
      applyFallback();
      return;
    }

    var controller = new AbortController();
    var timer = window.setTimeout(function () { controller.abort(); }, 7000);

    window.fetch(API_URL, {
      headers: { 'Accept': 'application/vnd.github+json' },
      signal: controller.signal
    })
      .then(function (response) {
        if (!response.ok) throw new Error('GitHub API: HTTP ' + response.status);
        return response.json();
      })
      .then(function (release) {
        if (!release || typeof release !== 'object') throw new Error('Release no válida');
        applyRelease(release);
      })
      .catch(function () {
        applyFallback();
      })
      .then(function () {
        window.clearTimeout(timer);
      });
  }

  /* Tema claro/oscuro: respeta el sistema y guarda solo la elección del usuario. */
  var root = document.documentElement;
  var themeToggle = document.getElementById('theme-toggle');

  function systemTheme() {
    return window.matchMedia && window.matchMedia('(prefers-color-scheme: light)').matches
      ? 'light'
      : 'dark';
  }

  function storedTheme() {
    try { return window.localStorage.getItem(THEME_KEY); } catch (e) { return null; }
  }

  function saveTheme(theme) {
    try { window.localStorage.setItem(THEME_KEY, theme); } catch (e) { /* ignorar */ }
  }

  function syncToggle(theme) {
    if (!themeToggle) return;
    var light = theme === 'light';
    themeToggle.setAttribute('aria-pressed', String(light));
    themeToggle.setAttribute('aria-label', light ? 'Cambiar a tema oscuro' : 'Cambiar a tema claro');
    themeToggle.title = light ? 'Cambiar a tema oscuro' : 'Cambiar a tema claro';
  }

  function setTheme(theme) {
    root.dataset.theme = theme;
    syncToggle(theme);
  }

  var saved = storedTheme();
  if (saved === 'light' || saved === 'dark') setTheme(saved);
  else syncToggle(systemTheme());

  if (themeToggle) {
    themeToggle.addEventListener('click', function () {
      var current = root.dataset.theme || systemTheme();
      var next = current === 'dark' ? 'light' : 'dark';
      setTheme(next);
      saveTheme(next);
    });
  }

  applyFallback();
  loadLatestRelease();
})();
