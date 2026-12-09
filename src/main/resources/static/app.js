const $ = (id) => document.getElementById(id);
let stations = [];
let selectedId = null;
let activeFilter = "All";

const pollutantInfo = [
  { key: "pm25", name: "PM2.5", unit: "µg/m³" },
  { key: "pm10", name: "PM10", unit: "µg/m³" },
  { key: "no2", name: "NO₂", unit: "µg/m³" },
  { key: "so2", name: "SO₂", unit: "µg/m³" },
  { key: "co", name: "CO", unit: "mg/m³" },
  { key: "o3", name: "O₃", unit: "µg/m³" }
];

function escapeHtml(value) {
  return String(value ?? "").replace(/[&<>"']/g, char => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"
  })[char]);
}

function setAqi(element, aqi, category) {
  element.textContent = aqi;
  element.style.backgroundColor = category.color;
  element.style.color = category.textColor;
}

function renderStationList() {
  const query = $("stationSearch").value.trim().toLowerCase();
  const filtered = [...stations]
    .filter(s => activeFilter === "All" || s.zone === activeFilter)
    .filter(s => `${s.name} ${s.zone} ${s.id}`.toLowerCase().includes(query))
    .sort((a, b) => b.aqi - a.aqi);

  $("listCount").textContent = `${filtered.length} shown`;
  if (!filtered.length) {
    $("stations").innerHTML = '<div class="empty-state">No stations match your search.</div>';
    return;
  }

  $("stations").innerHTML = filtered.map(s => `
    <button class="station ${s.id === selectedId ? "active" : ""}" data-station-id="${escapeHtml(s.id)}" type="button">
      <span class="station-score" style="background:${s.category.color};color:${s.category.textColor}">${s.aqi}</span>
      <span class="station-info"><strong>${escapeHtml(s.name)}</strong><small>${escapeHtml(s.zone)} · ${escapeHtml(s.dominantPollutant)}</small></span>
      <span class="station-arrow">›</span>
    </button>`).join("");

  $("stations").querySelectorAll("[data-station-id]").forEach(button => {
    button.addEventListener("click", () => showStation(button.dataset.stationId));
  });
}

function renderMap() {
  const points = $("mapPoints");
  points.innerHTML = stations.map(s => {
    // Schematic plotting only: normalized Chennai latitude/longitude positions.
    const left = 12 + ((s.longitude - 80.10) / (80.30 - 80.10)) * 70;
    const top = 15 + ((13.18 - s.latitude) / (13.18 - 12.90)) * 70;
    return `<button class="map-point ${s.id === selectedId ? "selected" : ""}"
      style="left:${left}%;top:${top}%;background:${s.category.color}"
      title="${escapeHtml(s.name)} · AQI ${s.aqi}" aria-label="Select ${escapeHtml(s.name)}"
      data-map-id="${escapeHtml(s.id)}" type="button"></button>`;
  }).join("");
  points.querySelectorAll("[data-map-id]").forEach(button => {
    button.addEventListener("click", () => showStation(button.dataset.mapId));
  });
}

function showStation(id) {
  const s = stations.find(item => item.id === id);
  if (!s) return;
  selectedId = id;
  $("stationName").textContent = s.name;
  $("stationMeta").textContent = `${s.zone} zone · ${s.id} · ${s.latitude.toFixed(4)}, ${s.longitude.toFixed(4)}`;
  setAqi($("stationAqi"), s.aqi, s.category);
  $("categoryPill").textContent = s.category.name;
  $("categoryPill").style.background = `${s.category.color}35`;
  $("dominant").textContent = `Dominant pollutant: ${s.dominantPollutant}`;
  $("pollutants").innerHTML = s.values.map((value, index) => `
    <div class="pollutant"><span>${pollutantInfo[index].name}</span>
      <strong>${value} <small>${pollutantInfo[index].unit}</small></strong>
      <small>AQI sub-index: ${s.subIndices[index]}</small></div>`).join("");
  renderStationList();
  renderMap();
}

async function loadDashboard() {
  $("apiStatus").innerHTML = '<span class="status-dot"></span> Connecting to Java API…';
  try {
    const [summaryResponse, stationsResponse] = await Promise.all([
      fetch("/api/summary"), fetch("/api/stations")
    ]);
    if (!summaryResponse.ok || !stationsResponse.ok) throw new Error("Java API returned an error.");
    const summary = await summaryResponse.json();
    stations = await stationsResponse.json();

    setAqi($("avg"), summary.averageAqi, summary.category);
    $("category").textContent = summary.category.name;
    $("count").textContent = `Average across ${summary.stationCount} sample stations`;
    $("cleanest").textContent = `${summary.cleanest.name} · ${summary.cleanest.aqi}`;
    $("worst").textContent = `${summary.mostPolluted.name} · ${summary.mostPolluted.aqi}`;
    $("stationCount").textContent = summary.stationCount;
    $("apiStatus").innerHTML = '<span class="status-dot"></span> Java API connected';
    selectedId = stations.length ? stations[0].id : null;
    renderStationList();
    renderMap();
    if (selectedId) showStation(selectedId);
  } catch (error) {
    $("apiStatus").textContent = "API connection unavailable";
    $("stations").innerHTML = `<div class="empty-state">${escapeHtml(error.message)} Start the Spring Boot app, then refresh this page.</div>`;
    $("category").textContent = "Not connected";
    $("count").textContent = "Waiting for backend";
  }
}

$("stationSearch").addEventListener("input", renderStationList);
document.querySelectorAll(".filter").forEach(button => {
  button.addEventListener("click", () => {
    activeFilter = button.dataset.filter;
    document.querySelectorAll(".filter").forEach(item => item.classList.toggle("active", item === button));
    renderStationList();
  });
});

$("calculatorForm").addEventListener("submit", async event => {
  event.preventDefault();
  const formData = new FormData(event.currentTarget);
  const payload = {};
  for (const [key, value] of formData.entries()) {
    if (value !== "") payload[key] = Number(value);
  }
  const resultBox = $("calculationResult");
  if (!Object.keys(payload).length) {
    resultBox.textContent = "Enter at least one pollutant concentration.";
    return;
  }
  resultBox.textContent = "Calculating with the Java backend…";
  try {
    const response = await fetch("/api/calculate", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload)
    });
    const result = await response.json();
    if (!response.ok) throw new Error(result.error || "Calculation failed.");
    resultBox.className = "calculation-result result-ready";
    resultBox.innerHTML = `<span class="result-score" style="background:${result.category.color};color:${result.category.textColor}">${result.aqi}</span>
      <span><strong>${escapeHtml(result.category.name)}</strong><br>Dominant pollutant: ${escapeHtml(result.dominantPollutant)}</span>`;
  } catch (error) {
    resultBox.className = "calculation-result";
    resultBox.textContent = error.message;
  }
});

loadDashboard();
