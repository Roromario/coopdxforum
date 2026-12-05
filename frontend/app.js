const homeLink = document.querySelector(".brand");
const exploreLink = document.querySelector(".welcome-link");

homeLink.addEventListener("click", (event) => {
  event.preventDefault();
  window.scrollTo({ top: 0, behavior: "smooth" });
});

exploreLink.addEventListener("click", (event) => {
  event.preventDefault();
  document.querySelector("#decouvrir").scrollIntoView({ behavior: "smooth" });
});
