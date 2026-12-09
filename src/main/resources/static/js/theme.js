(() => {
  try {
    const saved = localStorage.getItem("portfolio-theme-v2");
    document.documentElement.dataset.theme =
      saved ||
      "light";
  } catch (_) {}
})();
