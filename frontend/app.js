const homeLink = document.querySelector(".brand");
const homeView = document.querySelector("#home-view");
const eventsView = document.querySelector("#events-view");
const pageButtons = document.querySelectorAll(".nav-item[data-page]");
const profileButton = document.querySelector(".profile-button");
const loginDialog = document.querySelector("#login-dialog");
const loginEmail = document.querySelector("#login-email");
const loginForm = document.querySelector("#login-form");
const authFeedback = document.querySelector("#auth-feedback");
const weekLabel = document.querySelector("#week-label");
const calendarGrid = document.querySelector("#calendar-grid");
const calendarViewport = document.querySelector("#calendar-viewport");
let displayedDays = [];

function showPage(page) {
  const isEventsPage = page === "events";

  homeView.hidden = isEventsPage;
  eventsView.hidden = !isEventsPage;
  pageButtons.forEach((button) => {
    const isCurrentPage = button.dataset.page === page;
    button.classList.toggle("is-active", isCurrentPage);

    if (isCurrentPage) {
      button.setAttribute("aria-current", "page");
    } else {
      button.removeAttribute("aria-current");
    }
  });

  document.title = `${isEventsPage ? "Événements à venir" : "Accueil"} | CoopDXForum`;
  window.scrollTo({ top: 0, behavior: "smooth" });
}

function getMonday(date) {
  const monday = new Date(date.getFullYear(), date.getMonth(), date.getDate());
  const daysSinceMonday = (monday.getDay() + 6) % 7;
  monday.setDate(monday.getDate() - daysSinceMonday);
  return monday;
}

function formatWeekRange(start, end) {
  const startDay = start.getDate();
  const endDay = end.getDate();
  const startMonth = start.toLocaleDateString("fr-FR", { month: "long" });
  const endMonth = end.toLocaleDateString("fr-FR", { month: "long" });
  const startYear = start.getFullYear();
  const endYear = end.getFullYear();

  if (startYear === endYear && start.getMonth() === end.getMonth()) {
    return `Du ${startDay} au ${endDay} ${endMonth} ${endYear}`;
  }

  if (startYear === endYear) {
    return `Du ${startDay} ${startMonth} au ${endDay} ${endMonth} ${endYear}`;
  }

  return `Du ${startDay} ${startMonth} ${startYear} au ${endDay} ${endMonth} ${endYear}`;
}

function updateCurrentTimeIndicator() {
  const indicator = calendarGrid.querySelector(".current-time-indicator");
  const now = new Date();
  const todayIndex = displayedDays.findIndex((day) => day.toDateString() === now.toDateString());
  const dayColumn = calendarGrid.querySelectorAll(".calendar-day-column")[todayIndex];

  if (!indicator) {
    return;
  }

  if (!dayColumn) {
    indicator.hidden = true;
    return;
  }

  const styles = getComputedStyle(calendarGrid);
  const headerHeight = parseFloat(styles.getPropertyValue("--calendar-header-height"));
  const hourHeight = parseFloat(styles.getPropertyValue("--calendar-hour-height"));
  const minutesSinceMidnight = now.getHours() * 60 + now.getMinutes() + now.getSeconds() / 60;

  indicator.hidden = false;
  indicator.style.left = `${dayColumn.offsetLeft}px`;
  indicator.style.width = `${dayColumn.offsetWidth}px`;
  indicator.style.top = `${headerHeight + (minutesSinceMidnight / 60) * hourHeight}px`;
  indicator.title = `Heure actuelle : ${now.toLocaleTimeString("fr-FR", {
    hour: "2-digit",
    minute: "2-digit",
  })}`;
}

function scrollToCurrentTime() {
  const now = new Date();
  if (!displayedDays.some((day) => day.toDateString() === now.toDateString())) {
    return;
  }

  const styles = getComputedStyle(calendarGrid);
  const headerHeight = parseFloat(styles.getPropertyValue("--calendar-header-height"));
  const hourHeight = parseFloat(styles.getPropertyValue("--calendar-hour-height"));
  const minutesSinceMidnight = now.getHours() * 60 + now.getMinutes();
  const currentTimePosition = headerHeight + (minutesSinceMidnight / 60) * hourHeight;
  const desiredScrollTop = currentTimePosition - calendarViewport.clientHeight * 0.36;
  const maximumScrollTop = calendarViewport.scrollHeight - calendarViewport.clientHeight;

  calendarViewport.scrollTop = Math.max(0, Math.min(desiredScrollTop, maximumScrollTop));
}

function renderCalendar(weekStart) {
  const weekEnd = new Date(weekStart);
  weekEnd.setDate(weekEnd.getDate() + 6);
  weekLabel.textContent = formatWeekRange(weekStart, weekEnd);
  calendarGrid.setAttribute("aria-label", `Calendrier de la semaine, ${weekLabel.textContent}`);
  calendarGrid.replaceChildren();

  const corner = document.createElement("div");
  corner.className = "calendar-corner";
  corner.setAttribute("aria-hidden", "true");
  calendarGrid.append(corner);

  const dayHeaders = document.createElement("div");
  dayHeaders.className = "calendar-day-headers";
  dayHeaders.setAttribute("role", "row");

  const days = [];
  for (let index = 0; index < 7; index += 1) {
    const day = new Date(weekStart);
    day.setDate(day.getDate() + index);
    days.push(day);

    const header = document.createElement("div");
    header.className = "calendar-day-header";
    header.setAttribute("role", "columnheader");
    header.setAttribute(
      "aria-label",
      day.toLocaleDateString("fr-FR", {
        weekday: "long",
        day: "numeric",
        month: "long",
        year: "numeric",
      }),
    );

    if (day.toDateString() === new Date().toDateString()) {
      header.classList.add("is-today");
    }

    const dayName = document.createElement("span");
    dayName.className = "calendar-day-name";
    dayName.textContent = day.toLocaleDateString("fr-FR", { weekday: "short" });

    const dayNumber = document.createElement("span");
    dayNumber.className = "calendar-day-number";
    dayNumber.textContent = String(day.getDate());

    header.append(dayName, dayNumber);
    dayHeaders.append(header);
  }

  calendarGrid.append(dayHeaders);

  const timeLabels = document.createElement("div");
  timeLabels.className = "calendar-time-labels";
  timeLabels.setAttribute("aria-hidden", "true");

  for (let hour = 0; hour < 24; hour += 1) {
    const timeLabel = document.createElement("span");
    timeLabel.className = "calendar-time-label";
    timeLabel.textContent = `${String(hour).padStart(2, "0")}:00`;
    timeLabels.append(timeLabel);
  }

  calendarGrid.append(timeLabels);

  days.forEach((day, dayIndex) => {
    const dayColumn = document.createElement("div");
    dayColumn.className = "calendar-day-column";
    dayColumn.style.gridColumn = String(dayIndex + 2);
    dayColumn.setAttribute("role", "rowgroup");
    dayColumn.setAttribute("aria-label", day.toLocaleDateString("fr-FR", { weekday: "long" }));

    for (let hour = 0; hour < 24; hour += 1) {
      const slot = document.createElement("div");
      slot.className = "calendar-hour-slot";
      slot.setAttribute("aria-hidden", "true");
      dayColumn.append(slot);
    }

    calendarGrid.append(dayColumn);
  });

  displayedDays = days;
  const currentTimeIndicator = document.createElement("div");
  currentTimeIndicator.className = "current-time-indicator";
  currentTimeIndicator.setAttribute("aria-hidden", "true");
  calendarGrid.append(currentTimeIndicator);
  updateCurrentTimeIndicator();
}

let displayedWeek = getMonday(new Date());
renderCalendar(displayedWeek);
requestAnimationFrame(scrollToCurrentTime);
setInterval(updateCurrentTimeIndicator, 60 * 1000);

pageButtons.forEach((button) => {
  button.addEventListener("click", () => showPage(button.dataset.page));
});

homeLink.addEventListener("click", (event) => {
  event.preventDefault();
  showPage("home");
});

profileButton.addEventListener("click", () => {
  authFeedback.textContent = "";
  loginDialog.showModal();
  loginEmail.focus();
});

document.querySelector("#close-login").addEventListener("click", () => {
  loginDialog.close();
});

loginDialog.addEventListener("click", (event) => {
  if (event.target === loginDialog) {
    loginDialog.close();
  }
});

loginDialog.addEventListener("keydown", (event) => {
  if (event.key === "Escape") {
    event.preventDefault();
    loginDialog.close();
  }
});

loginForm.addEventListener("submit", (event) => {
  event.preventDefault();
  authFeedback.textContent = "La connexion sera disponible prochainement.";
});

document.querySelector("#signup-button").addEventListener("click", () => {
  authFeedback.textContent = "La fenêtre d'inscription sera ajoutée prochainement.";
});

document.querySelector("#previous-week").addEventListener("click", () => {
  displayedWeek.setDate(displayedWeek.getDate() - 7);
  renderCalendar(displayedWeek);
});

document.querySelector("#next-week").addEventListener("click", () => {
  displayedWeek.setDate(displayedWeek.getDate() + 7);
  renderCalendar(displayedWeek);
});

document.querySelector("#this-week").addEventListener("click", () => {
  displayedWeek = getMonday(new Date());
  renderCalendar(displayedWeek);
  scrollToCurrentTime();
  calendarViewport.scrollLeft = 0;
});
