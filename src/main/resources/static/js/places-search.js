(function () {
  "use strict";
  function norm(v) {
    return (v || "").toString().normalize("NFD").replace(/[\u0300-\u036f]/g, "")
      .toLowerCase().replace(/[^a-z0-9]+/g, " ").trim();
  }
  function cityMatch(place, options) {
    const parts = (place.address_components || []).flatMap(c => [c.long_name, c.short_name]).map(norm).filter(Boolean);
    const address = norm(place.formatted_address || place.name || "");
    const ranked = options.map(o => {
      const city = norm(o.dataset.city), district = norm(o.dataset.district), state = norm(o.dataset.state);
      let score = 0;
      if (city && parts.some(p => p === city || p.includes(city) || city.includes(p))) score += 100;
      if (district && parts.some(p => p === district || p.includes(district) || district.includes(p))) score += 65;
      if (city && address.includes(city)) score += 35;
      if (district && address.includes(district)) score += 20;
      if (state && parts.includes(state)) score += 5;
      return { option: o, score };
    }).sort((a, b) => b.score - a.score);
    return ranked.length && ranked[0].score >= 35 ? ranked[0].option : null;
  }
  function initPlacesSearch() {
    document.querySelectorAll(".places-search-form").forEach(form => {
      if (form.dataset.placesReady === "true") return;
      form.dataset.placesReady = "true";
      const d = form.dataset;
      const el = id => document.getElementById(id);
      const pickup = el(d.pickupInput), drop = el(d.dropInput);
      const pickupCity = el(d.pickupCity), dropCity = el(d.dropCity);
      const pickupLat = el(d.pickupLat), pickupLng = el(d.pickupLng);
      const dropLat = el(d.dropLat), dropLng = el(d.dropLng);
      const date = el(d.dateInput), time = el(d.timeInput);
      const pickupAt = el(d.pickupAt), returnAt = el(d.returnAt);
      const mapElement = el(d.map), routeStatus = el(d.routeStatus);
      const distanceEl = el(d.distance), durationEl = el(d.duration);
      const pickupStatus = el(d.pickupStatus), dropStatus = el(d.dropStatus);
      const options = Array.from(document.querySelectorAll("#" + d.cityOptions + " option"));
      if (!pickup || !drop || !pickupCity || !dropCity || !mapElement) return;

      if (date && time) {
        const localNow = new Date();
        localNow.setMinutes(localNow.getMinutes() - localNow.getTimezoneOffset());
        date.min = localNow.toISOString().slice(0, 10);
        if (!date.value) {
          const tomorrow = new Date(localNow); tomorrow.setDate(tomorrow.getDate() + 1);
          date.value = tomorrow.toISOString().slice(0, 10);
        }
        if (!time.value) time.value = "09:00";
      }

      const map = new google.maps.Map(mapElement, {
        center: { lat: 22.5, lng: 80 }, zoom: 5,
        mapTypeControl: false, streetViewControl: false, fullscreenControl: true
      });
      const directions = new google.maps.DirectionsService();
      const renderer = new google.maps.DirectionsRenderer({
        map, suppressMarkers: true, preserveViewport: false,
        polylineOptions: { strokeColor: "#0b897f", strokeWeight: 5 }
      });
      const pMarker = new google.maps.Marker({ map, label: "P", title: "Pickup", visible: false });
      const dMarker = new google.maps.Marker({ map, label: "D", title: "Destination", visible: false });
      const selected = { pickup: null, drop: null };
      let routeRequest = 0;

      function status(node, message, error) {
        if (!node) return;
        node.textContent = message;
        node.classList.toggle("is-error", !!error);
        node.classList.toggle("is-success", !error);
      }
      function updateRoute() {
        const p = selected.pickup, q = selected.drop;
        pMarker.setVisible(!!p); dMarker.setVisible(!!q);
        if (p) pMarker.setPosition(p.geometry.location);
        if (q) dMarker.setPosition(q.geometry.location);
        if (!p || !q) {
          renderer.set("directions", null);
          if (distanceEl) distanceEl.textContent = "Road distance —";
          if (durationEl) durationEl.textContent = "Travel time —";
          const one = p || q;
          if (one) { map.setCenter(one.geometry.location); map.setZoom(14); }
          return;
        }
        const requestId = ++routeRequest;
        routeStatus.textContent = "Calculating driving route…";
        directions.route({
          origin: p.geometry.location,
          destination: q.geometry.location,
          travelMode: google.maps.TravelMode.DRIVING
        }, (result, resultStatus) => {
          if (requestId !== routeRequest) return;
          if (resultStatus === "OK" && result.routes && result.routes[0]) {
            renderer.setDirections(result);
            const leg = result.routes[0].legs[0];
            if (distanceEl) distanceEl.textContent = "Road distance " + (leg.distance ? leg.distance.text : "—");
            if (durationEl) durationEl.textContent = "Travel time " + (leg.duration ? leg.duration.text : "—");
            routeStatus.textContent = "Route found between your selected places.";
          } else {
            renderer.set("directions", null);
            routeStatus.textContent = "Google could not calculate a driving route. Please check the selected places.";
          }
        });
      }
      function bind(input, side) {
        const isPickup = side === "pickup";
        const cityInput = isPickup ? pickupCity : dropCity;
        const latInput = isPickup ? pickupLat : dropLat;
        const lngInput = isPickup ? pickupLng : dropLng;
        const statusNode = isPickup ? pickupStatus : dropStatus;
        const autocomplete = new google.maps.places.Autocomplete(input, {
          componentRestrictions: { country: "in" },
          fields: ["address_components", "formatted_address", "geometry", "name", "place_id"]
        });
        autocomplete.addListener("place_changed", () => {
          const place = autocomplete.getPlace();
          if (!place || !place.geometry || !place.geometry.location) {
            selected[side] = null; cityInput.value = "";
            if (latInput) latInput.value = ""; if (lngInput) lngInput.value = "";
            status(statusNode, "Select a place from the Google suggestions.", true);
            updateRoute(); return;
          }
          const serviceCity = cityMatch(place, options);
          if (!serviceCity) {
            selected[side] = null; cityInput.value = "";
            if (latInput) latInput.value = ""; if (lngInput) lngInput.value = "";
            status(statusNode, "This place is outside your configured ASMJ Rides service cities.", true);
            updateRoute(); return;
          }
          selected[side] = place;
          input.value = place.formatted_address || place.name || input.value;
          cityInput.value = serviceCity.dataset.cityId;
          if (latInput) latInput.value = place.geometry.location.lat();
          if (lngInput) lngInput.value = place.geometry.location.lng();
          status(statusNode, "Selected · " + (serviceCity.dataset.city || serviceCity.value) + " service area", false);
          updateRoute();
        });
        input.addEventListener("input", () => {
          selected[side] = null; cityInput.value = "";
          if (latInput) latInput.value = ""; if (lngInput) lngInput.value = "";
          status(statusNode, "Choose a place from the Google suggestions.", false);
          updateRoute();
        });
      }
      bind(pickup, "pickup"); bind(drop, "drop");
      form.addEventListener("submit", event => {
        if (!selected.pickup || !selected.drop || !pickupCity.value || !dropCity.value) {
          event.preventDefault();
          routeStatus.textContent = "Select both pickup and destination from the Google suggestions before searching.";
          (!selected.pickup ? pickup : drop).focus();
          return;
        }
        if (pickupCity.value === dropCity.value) {
          event.preventDefault();
          routeStatus.textContent = "Pickup and destination must be in different configured service cities.";
          return;
        }
        if (!date || !time || !date.value || !time.value) {
          event.preventDefault(); routeStatus.textContent = "Choose your pickup date and time."; return;
        }
        const start = new Date(date.value + "T" + time.value);
        if (start.getTime() < Date.now() - 60000) {
          event.preventDefault(); routeStatus.textContent = "Pickup date and time must be in the future."; date.focus(); return;
        }
        const end = new Date(start.getTime() + 4 * 60 * 60 * 1000);
        const fmt = v => {
          const pad = n => String(n).padStart(2, "0");
          return v.getFullYear() + "-" + pad(v.getMonth()+1) + "-" + pad(v.getDate()) + "T" + pad(v.getHours()) + ":" + pad(v.getMinutes());
        };
        if (pickupAt) pickupAt.value = fmt(start);
        if (returnAt) returnAt.value = fmt(end);
      });
    });
    // Keep the separate exact-address booking map on the customer page working.
    if (typeof window.initAsmjCustomerRouteMap === "function") {
      try { window.initAsmjCustomerRouteMap(); } catch (error) { console.warn("Customer booking map initialization failed", error); }
    }
  }
  window.initAsmjPlacesSearch = initPlacesSearch;
  window.addEventListener("load", function () {
    if (window.google && google.maps && google.maps.places) initPlacesSearch();
  });
})();
