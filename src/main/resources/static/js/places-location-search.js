(function () {
  "use strict";
  const norm = value => (value || "").toString().normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase().replace(/[^a-z0-9]+/g, " ").trim();
  const componentNames = result => {
    const names = [];
    (result.address_components || []).forEach(component => {
      const types = component.types || [];
      if (types.some(type => ["locality", "postal_town", "administrative_area_level_2", "administrative_area_level_3"].includes(type))) names.push(component.long_name);
    });
    return names;
  };
  function serviceCityFor(place, options) {
    const components = componentNames(place).map(norm).filter(Boolean);
    const address = norm(place.formatted_address || place.name || "");
    const ranked = options.map(option => {
      const city = norm(option.dataset.city), district = norm(option.dataset.district), state = norm(option.dataset.state);
      let score = 0;
      if (city && components.some(name => name === city || name.includes(city) || city.includes(name))) score += 100;
      if (district && components.some(name => name === district || name.includes(district) || district.includes(name))) score += 65;
      if (city && address.includes(city)) score += 35;
      if (district && address.includes(district)) score += 20;
      if (state && components.includes(state)) score += 5;
      return { option, score };
    }).sort((a,b) => b.score-a.score);
    return ranked.length && ranked[0].score >= 35 ? ranked[0].option : null;
  }
  function init() {
    document.querySelectorAll(".places-vehicle-search").forEach(form => {
      if (form.dataset.placesReady === "true") return;
      form.dataset.placesReady = "true";
      const cfg = form.dataset;
      const pickup = document.getElementById(cfg.pickupInput), drop = document.getElementById(cfg.dropInput);
      const pickupId = document.getElementById(cfg.pickupCity), dropId = document.getElementById(cfg.dropCity);
      const pickupLat = document.getElementById(cfg.pickupLat), pickupLng = document.getElementById(cfg.pickupLng);
      const dropLat = document.getElementById(cfg.dropLat), dropLng = document.getElementById(cfg.dropLng);
      const pickupStatus = document.getElementById(cfg.pickupStatus), dropStatus = document.getElementById(cfg.dropStatus);
      const mapNode = document.getElementById(cfg.map), status = document.getElementById(cfg.routeStatus);
      const distance = document.getElementById(cfg.distance), duration = document.getElementById(cfg.duration);
      const options = Array.from(document.querySelectorAll("#" + CSS.escape(cfg.cityOptions) + " option"));
      const dateInput = document.getElementById(cfg.dateInput), timeInput = document.getElementById(cfg.timeInput);
      const pickupAtInput = document.getElementById(cfg.pickupAt), returnAtInput = document.getElementById(cfg.returnAt);
      if (!pickup || !drop || !pickupId || !dropId || !mapNode) return;
      if (dateInput && timeInput) {
        const now = new Date(); now.setMinutes(now.getMinutes() - now.getTimezoneOffset());
        dateInput.min = now.toISOString().slice(0, 10);
        if (!dateInput.value) { const tomorrow = new Date(now); tomorrow.setDate(tomorrow.getDate() + 1); dateInput.value = tomorrow.toISOString().slice(0, 10); }
        if (!timeInput.value) timeInput.value = "09:00";
      }
      const map = new google.maps.Map(mapNode, {
        center: { lat: 22.5, lng: 80.0 }, zoom: 4, mapTypeControl: false,
        streetViewControl: false, fullscreenControl: true, clickableIcons: true
      });
      const pickupMarker = new google.maps.Marker({ map, label: "P", title: "Pickup", visible: false });
      const dropMarker = new google.maps.Marker({ map, label: "D", title: "Destination", visible: false });
      const directions = new google.maps.DirectionsService();
      const renderer = new google.maps.DirectionsRenderer({ map, suppressMarkers: true, preserveViewport: false, polylineOptions: { strokeColor: "#0b897f", strokeWeight: 5 } });
      let selected = { pickup: null, drop: null };
      function setStatus(node, message, error) {
        if (!node) return;
        node.textContent = message;
        node.classList.toggle("is-error", !!error);
        node.classList.toggle("is-success", !error);
      }
      function updateRoute() {
        const p = selected.pickup, d = selected.drop;
        if (p) { pickupMarker.setPosition(p.geometry.location); pickupMarker.setVisible(true); }
        else pickupMarker.setVisible(false);
        if (d) { dropMarker.setPosition(d.geometry.location); dropMarker.setVisible(true); }
        else dropMarker.setVisible(false);
        if (p && !d) { map.setCenter(p.geometry.location); map.setZoom(14); renderer.set("directions", null); status.textContent = "Pickup selected. Now search for your destination."; return; }
        if (!p && d) { map.setCenter(d.geometry.location); map.setZoom(14); renderer.set("directions", null); status.textContent = "Destination selected. Now search for your pickup."; return; }
        if (!p || !d) { renderer.set("directions", null); if(distance)distance.textContent="Distance —";if(duration)duration.textContent="Travel time —";return; }
        status.textContent = "Calculating driving route…";
        directions.route({ origin: p.geometry.location, destination: d.geometry.location, travelMode: google.maps.TravelMode.DRIVING }, (result, code) => {
          if (code === "OK" && result.routes && result.routes[0]) {
            renderer.setDirections(result);
            const leg = result.routes[0].legs[0];
            if (distance) distance.textContent = "Road distance " + (leg.distance ? leg.distance.text : "—");
            if (duration) duration.textContent = "Travel time " + (leg.duration ? leg.duration.text : "—");
            status.textContent = "Route found between your selected places.";
          } else {
            renderer.set("directions", null);
            status.textContent = "Places selected, but Google could not calculate a driving route (" + code + ").";
          }
        });
      }
      function bind(input, side) {
        const isPickup = side === "pickup";
        const cityInput = isPickup ? pickupId : dropId;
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
            selected[side] = null; cityInput.value = ""; if(latInput)latInput.value="";if(lngInput)lngInput.value="";
            setStatus(statusNode, "Choose a result from the Google suggestions.", true); updateRoute(); return;
          }
          const city = serviceCityFor(place, options);
          if (!city) {
            selected[side] = null; cityInput.value = ""; if(latInput)latInput.value="";if(lngInput)lngInput.value="";
            setStatus(statusNode, "This place is outside the currently configured ASMJ Rides service cities. Choose a supported city.", true); updateRoute(); return;
          }
          selected[side] = place;
          input.value = place.formatted_address || place.name || input.value;
          cityInput.value = city.dataset.cityId;
          if(latInput)latInput.value = place.geometry.location.lat();
          if(lngInput)lngInput.value = place.geometry.location.lng();
          setStatus(statusNode, "Selected · " + (city.dataset.city || city.value) + " service area", false);
          updateRoute();
        });
        input.addEventListener("input", () => {
          selected[side] = null; cityInput.value = ""; if(latInput)latInput.value="";if(lngInput)lngInput.value="";
          setStatus(statusNode, "Select a place from the Google suggestions to continue.", false); updateRoute();
        });
      }
      bind(pickup, "pickup"); bind(drop, "drop");
      form.addEventListener("submit", event => {
        if (dateInput && timeInput && pickupAtInput && returnAtInput && dateInput.value && timeInput.value) {
          const start = new Date(dateInput.value + "T" + timeInput.value);
          if (start.getTime() < Date.now() - 60000) { event.preventDefault(); status.textContent = "Pickup date and time must be in the future."; dateInput.focus(); return; }
          const end = new Date(start.getTime() + 4 * 60 * 60 * 1000);
          const fmt = value => { const pad = n => String(n).padStart(2, "0"); return value.getFullYear()+"-"+pad(value.getMonth()+1)+"-"+pad(value.getDate())+"T"+pad(value.getHours())+":"+pad(value.getMinutes()); };
          pickupAtInput.value = fmt(start); returnAtInput.value = fmt(end);
        } else { event.preventDefault(); status.textContent = "Please choose your pickup date and time."; return; }
        if (!selected.pickup || !selected.drop || !pickupId.value || !dropId.value) {
          event.preventDefault();
          status.textContent = "Please select both pickup and destination from the Google Places suggestions.";
          (!selected.pickup ? pickup : drop).focus();
        } else if (pickupId.value === dropId.value) {
          event.preventDefault(); status.textContent = "Pickup and destination must be in different configured service cities.";
        }
      });
      form._asmjPlaces = { map, updateRoute };
    });
    if (typeof window.initAsmjCustomerRouteMap === "function") {
      try { window.initAsmjCustomerRouteMap(); } catch (e) { console.warn("Legacy customer map could not initialize", e); }
    }
  }
  window.initAsmjPlacesLocationSearch = init;
  window.addEventListener("load", () => {
    if (window.google && google.maps && google.maps.places) init();
  });
})();
