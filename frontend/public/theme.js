// Runs before the page paints, so a saved dark theme does not flash light first.
;(function () {
  var theme = 'light'
  try {
    if (localStorage.getItem('atlas-theme') === 'dark') theme = 'dark'
  } catch {
    // Storage can be blocked. The light theme is the default.
  }
  document.documentElement.dataset.theme = theme
})()
