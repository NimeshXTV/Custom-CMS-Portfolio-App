(() => {
  const theme = document.querySelector("#theme-toggle");
  const syncTheme = () => {
    if (!theme) return;
    const dark = document.documentElement.dataset.theme === "dark";
    theme.setAttribute("aria-pressed", String(dark));
    theme
      .querySelector("use")
      .setAttribute("href", dark ? "#i-sun" : "#i-moon");
  };
  syncTheme();
  theme?.addEventListener("click", () => {
    const value =
      document.documentElement.dataset.theme === "dark" ? "light" : "dark";
    const root = document.documentElement;
    const reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    if (!reducedMotion) {
      root.classList.add("theme-transitioning");
      theme.classList.remove("theme-icon-switching");
      void theme.offsetWidth;
      theme.classList.add("theme-icon-switching");
    }
    root.dataset.theme = value;
    try {
      localStorage.setItem("portfolio-theme-v2", value);
    } catch (_) {}
    syncTheme();
    if (!reducedMotion) {
      clearTimeout(theme.transitionTimer);
      theme.transitionTimer = setTimeout(() => {
        root.classList.remove("theme-transitioning");
        theme.classList.remove("theme-icon-switching");
      }, 300);
    }
  });
  const indiaTime = document.querySelector("#india-time");
  if (indiaTime) {
    const clock = new Intl.DateTimeFormat("en-US", {
      timeZone: "Asia/Kolkata",
      hour: "numeric",
      minute: "2-digit",
      hour12: true,
    });
    const updateIndiaTime = () => {
      const now = new Date();
      indiaTime.textContent = clock.format(now).toLowerCase().replace(/\s/g, "");
      indiaTime.dateTime = now.toISOString();
    };
    updateIndiaTime();
    setInterval(updateIndiaTime, 30000);
  }
  const menu = document.querySelector("#menu-toggle"),
    sidebar = document.querySelector("#sidebar"),
    desktopToggle = document.querySelector("#sidebar-toggle"),
    mobile = window.matchMedia("(max-width: 650px)");
  let collapsed = false;
  try {
    collapsed = localStorage.getItem("portfolio-sidebar-collapsed") === "true";
  } catch (_) {}
  const syncSidebar = () => {
    document.body.classList.toggle("sidebar-collapsed", collapsed);
    desktopToggle?.setAttribute("aria-expanded", String(!collapsed));
    desktopToggle?.setAttribute(
      "aria-label",
      collapsed ? "Expand sidebar" : "Collapse sidebar",
    );
    if (sidebar) sidebar.inert = !mobile.matches && collapsed;
  };
  syncSidebar();
  mobile.addEventListener("change", syncSidebar);
  desktopToggle?.addEventListener("click", () => {
    collapsed = !collapsed;
    try {
      localStorage.setItem("portfolio-sidebar-collapsed", String(collapsed));
    } catch (_) {}
    syncSidebar();
  });
  const close = () => {
    sidebar?.classList.remove("open");
    menu?.setAttribute("aria-expanded", "false");
  };
  menu?.addEventListener("click", () => {
    const open = sidebar.classList.toggle("open");
    menu.setAttribute("aria-expanded", String(open));
  });
  document.addEventListener("keydown", (event) => {
    if (event.key === "Escape" && sidebar?.classList.contains("open")) {
      close();
      menu?.focus();
    }
  });
  document.addEventListener("click", (event) => {
    if (
      sidebar &&
      !sidebar.contains(event.target) &&
      !menu?.contains(event.target)
    )
      close();
  });
  sidebar?.querySelectorAll('nav a[href^="/#"]').forEach((link) => {
    link.addEventListener("click", close);
  });

  const sections = [...document.querySelectorAll("main > .portfolio-section")];
  if (sections.length) {
    const links = [...document.querySelectorAll('.sidebar nav a[href^="/#"]')];
    const updateActive = () => {
      let current = sections[0].id;
      for (const section of sections) {
        if (section.getBoundingClientRect().top <= window.innerHeight * 0.35)
          current = section.id;
      }
      if (window.innerHeight + window.scrollY >= document.body.scrollHeight - 4)
        current = sections.at(-1).id;
      for (const link of links) {
        const active = link.getAttribute("href") === `/#${current}`;
        link.classList.toggle("active", active);
        if (active) link.setAttribute("aria-current", "location");
        else link.removeAttribute("aria-current");
      }
    };
    window.addEventListener("scroll", updateActive, { passive: true });
    window.addEventListener("resize", updateActive);
    updateActive();
    if (document.querySelector("#contact .error")) {
      document.querySelector("#contact").scrollIntoView();
    }
  }

  const reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)");
  document.querySelectorAll(".responsibility-details").forEach((details) => {
    const summary = details.querySelector("summary");
    const content = details.querySelector(".responsibility-details-content");
    let expanded = details.open;
    let animation;
    details.addEventListener("toggle", () => {
      if (!animation) expanded = details.open;
    });
    summary.addEventListener("click", (event) => {
      if (reducedMotion.matches || !content.animate) return;
      event.preventDefault();
      const startHeight = details.open ? content.getBoundingClientRect().height : 0;
      const startOpacity = details.open ? Number(getComputedStyle(content).opacity) : 0;
      expanded = !expanded;
      animation?.cancel();
      if (expanded) details.open = true;
      const endHeight = expanded ? content.scrollHeight : 0;
      animation = content.animate(
        [
          { height: `${startHeight}px`, opacity: startOpacity },
          { height: `${endHeight}px`, opacity: expanded ? 1 : 0 },
        ],
        { duration: 240, easing: "cubic-bezier(.2,.8,.2,1)", fill: "both" },
      );
      animation.onfinish = () => {
        if (!expanded) details.open = false;
        animation.cancel();
        animation = null;
      };
    });
  });

  const skillIcons = new Map([
    ["java", "java"],
    ["python", "python"],
    ["spring boot", "spring-boot"],
    ["junit", "junit"],
    ["hibernate", "hibernate"],
    ["postgresql", "postgresql"],
    ["mysql", "mysql"],
    ["git", "git"],
    ["docker", "docker"],
    ["maven", "maven"],
  ]);
  const conceptIcons = new Map([
    ["data structures & algorithms", "algorithm"],
    ["system design", "system"],
    ["oop", "oop"],
  ]);
  document.querySelectorAll(".skill-tile[data-skill]").forEach((tile) => {
    const name = tile.dataset.skill.trim().toLowerCase();
    const iconName = skillIcons.get(name);
    if (!iconName) {
      const conceptIcon = conceptIcons.get(name);
      if (conceptIcon)
        tile.querySelector(".skill-icon use")?.setAttribute("href", `#i-skill-${conceptIcon}`);
      return;
    }
    const icon = document.createElement("img");
    icon.src = `/icons/skills/${iconName}.svg`;
    icon.alt = "";
    icon.width = 58;
    icon.height = 58;
    tile.querySelector(".skill-icon")?.replaceChildren(icon);
  });
})();
