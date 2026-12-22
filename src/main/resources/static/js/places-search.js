(function () {
  "use strict";

  function norm(value) {
    return (value || "").toString().normalize("NFD").replace(/[\u0300-\u036f]/g, "")
      .toLowerCase().replace(/[^a-z0-9]+/g, " ").trim();
  }

  function normalizedComponents(place) {
    const raw = place.addressComponents || place.address_components || [];
    return raw.map(component => ({
      long_name: component.longText || component.long_name || component.longName || "",
      short_name: component.shortText || component.short_name || component.shortName || "",
      types: component.types || []
    }));
  }

  function cityMatch(place, options) {
    const components = normalizedComponents(place);
    const parts = components.flatMap(c => [c.long_name, c.short_name]).map(norm).filter(Boolean);
    const address = norm(place.formattedAddress || place.formatted_address || place.displayName?.text || place.name || "");
    const ranked = options.map(option => {
      const city = norm(option.dataset.city);
      const district = norm(option.dataset.district);
      const state = norm(option.dataset.state);
      let score = 0;
      if (city && parts.some(part => part === city || part.includes(city) || city.includes(part))) score += 100;
      if (district && parts.some(part => part === district || part.includes(district) || district.includes(part))) score += 65;
      if (city && address.includes(city)) score += 35;
      if (district && address.includes(district)) score += 20;
      if (state && parts.includes(state)) score += 5;
      return { option, score };
    }).sort((a, b) => b.score - a.score);
    return ranked.length && ranked[0].score >= 35 ? ranked[0].option : null;
  }

  function initPlacesSearch() {
    if (!window.google || !google.maps || !google.maps.places ||
        !google.maps.places.AutocompleteSuggestion) {
      console.error("ASMJ Rides: Places API (New) is not available in the loaded Maps library.");
      document.querySelectorAll(".places-search-form .places-status").forEach(node => {
        node.textContent = "Google place suggestions are unavailable. Please try again shortly.";
      });
      return;
    }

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
      const journeySelect = el(d.journeyInput), journeyValue = el(d.journeyInput + "Value");
      const returnDate = el(d.returnDateInput), returnTime = el(d.returnTimeInput);
      const returnWrap = el(d.journeyInput + "ReturnWrap"), returnTimeWrap = el(d.journeyInput + "ReturnTimeWrap");
      const mapElement = el(d.map), routeStatus = el(d.routeStatus);
      const distanceEl = el(d.distance), durationEl = el(d.duration);
      const pickupStatus = el(d.pickupStatus), dropStatus = el(d.dropStatus);
      const currentLocationButtons = [el(d.pickupCurrentLocation), el(d.pickupCurrentLocationSecondary)].filter(Boolean);
      const options = Array.from(document.querySelectorAll("#" + d.cityOptions + " option"));
      if (!pickup || !drop || !pickupCity || !dropCity || !mapElement) return;

      if (date && time) {
        const localNow = new Date();
        localNow.setMinutes(localNow.getMinutes() - localNow.getTimezoneOffset());
        date.min = localNow.toISOString().slice(0, 10);
        if (!date.value) {
          const tomorrow = new Date(localNow);
          tomorrow.setDate(tomorrow.getDate() + 1);
          date.value = tomorrow.toISOString().slice(0, 10);
        }
        if (!time.value) time.value = "09:00";
      }

      const syncJourneyFields = () => {
        const roundTrip = journeySelect && journeySelect.value === "ROUND_TRIP";
        if (journeyValue) journeyValue.value = roundTrip ? "ROUND_TRIP" : "ONE_WAY";
        if (returnWrap) returnWrap.hidden = !roundTrip;
        if (returnTimeWrap) returnTimeWrap.hidden = !roundTrip;
        if (returnDate) {
          returnDate.required = !!roundTrip;
          if (roundTrip && !returnDate.value && date && date.value) returnDate.value = date.value;
          if (date) returnDate.min = date.value || date.min;
        }
        if (returnTime) returnTime.required = !!roundTrip;
      };
      if (journeySelect) {
        journeySelect.addEventListener("change", syncJourneyFields);
        if (date) date.addEventListener("change", () => { if (returnDate && (!returnDate.value || returnDate.value < date.value)) returnDate.value = date.value; syncJourneyFields(); });
        syncJourneyFields();
      }

      const map = new google.maps.Map(mapElement, {
        center: { lat: 22.5, lng: 80 }, zoom: 5,
        mapTypeControl: false, streetViewControl: false, fullscreenControl: true
      });
      // Use the server-side Google Routes API for consistent route previews.
      let routeLine = null;
      const pickupMarker = new google.maps.Marker({ map, label: "P", title: "Pickup", visible: false });
      const dropMarker = new google.maps.Marker({ map, label: "D", title: "Destination", visible: false });
      const selected = { pickup: null, drop: null };
      let routeRequest = 0;

      function setStatus(node, message, error) {
        if (!node) return;
        node.textContent = message;
        node.classList.toggle("is-error", !!error);
        node.classList.toggle("is-success", !error);
      }

      function updateRoute() {
        const p = selected.pickup, q = selected.drop;
        pickupMarker.setVisible(!!p);
        dropMarker.setVisible(!!q);
        if (p) pickupMarker.setPosition(p.location);
        if (q) dropMarker.setPosition(q.location);
        if (!p || !q) {
          routeRequest++;
          if (routeLine) { routeLine.setMap(null); routeLine = null; }
          if (distanceEl) distanceEl.textContent = "Road distance —";
          if (durationEl) durationEl.textContent = "Travel time —";
          const one = p || q;
          if (one) { map.setCenter(one.location); map.setZoom(14); }
          if (routeStatus) routeStatus.textContent = one
            ? "One location selected. Search for the other location."
            : "Select pickup and destination from Google suggestions.";
          return;
        }
        const requestId = ++routeRequest;
        if (routeLine) { routeLine.setMap(null); routeLine = null; }
        if (routeStatus) routeStatus.textContent = "Calculating driving route…";
        if (distanceEl) distanceEl.textContent = "Road distance —";
        if (durationEl) durationEl.textContent = "Travel time —";
        const params = new URLSearchParams({
          origin: p.formattedAddress,
          destination: q.formattedAddress,
          journey: journeySelect && journeySelect.value === "ROUND_TRIP" ? "ROUND_TRIP" : "ONE_WAY"
        });
        fetch("/api/routes/estimate?" + params.toString(), { headers: { "Accept": "application/json" } })
          .then(async response => {
            const data = await response.json().catch(() => ({}));
            if (!response.ok) throw new Error(data.message || "Route estimate request failed.");
            return data;
          })
          .then(data => {
            if (requestId !== routeRequest) return;
            if (!data.available || !data.encodedPolyline) throw new Error(data.message || "Google Routes could not calculate this driving route.");
            if (!google.maps.geometry || !google.maps.geometry.encoding) throw new Error("Google Maps geometry library is unavailable. Please refresh the page.");
            const path = google.maps.geometry.encoding.decodePath(data.encodedPolyline);
            if (!path || path.length < 2) throw new Error("The route returned by Google Maps is incomplete.");
            routeLine = new google.maps.Polyline({ map, path, geodesic: true, strokeColor: "#0b897f", strokeOpacity: 0.95, strokeWeight: 5 });
            const bounds = new google.maps.LatLngBounds();
            path.forEach(point => bounds.extend(point));
            map.fitBounds(bounds, 36);
            if (distanceEl) distanceEl.textContent = "Road distance " + Number(data.distanceKm).toFixed(1) + " km";
            if (durationEl) durationEl.textContent = "Travel time " + data.durationMinutes + " min";
            if (routeStatus) routeStatus.textContent = "Driving route found between your selected places.";
          })
          .catch(error => {
            if (requestId !== routeRequest) return;
            if (routeLine) { routeLine.setMap(null); routeLine = null; }
            console.warn("ASMJ route preview could not be calculated", error);
            if (routeStatus) routeStatus.textContent = error.message || "Route preview is temporarily unavailable. Your selected places are retained.";
          });
      }

      async function resolveIndiaLocation(place) {
        const components = normalizedComponents(place);
        const get = (...types) => {
          const found = components.find(c => types.some(t => c.types.includes(t)));
          return found ? found.long_name : "";
        };
        const city = get("locality", "postal_town", "administrative_area_level_3", "sublocality_level_1");
        const district = get("administrative_area_level_2") || city;
        const state = get("administrative_area_level_1");
        const pinCode = get("postal_code");
        if (!city || !state) throw new Error("Google did not return a city and state for this location. Choose a more specific result.");
        const csrf = form.querySelector('input[name="_csrf"]')?.value || "";
        const response = await fetch("/locations/resolve", {
          method: "POST", headers: { "Content-Type": "application/json", ...(csrf ? { "X-CSRF-TOKEN": csrf } : {}) },
          body: JSON.stringify({ city, district, state, pinCode })
        });
        if (!response.ok) throw new Error("Could not register this Indian location. Please retry.");
        return response.json();
      }

      function bindPlaceSearch(input, side) {
        const isPickup = side === "pickup";
        const cityInput = isPickup ? pickupCity : dropCity;
        const latInput = isPickup ? pickupLat : dropLat;
        const lngInput = isPickup ? pickupLng : dropLng;
        const statusNode = isPickup ? pickupStatus : dropStatus;
        const box = document.createElement("div");
        box.className = "places-suggestions";
        box.id = input.id + "GoogleSuggestions";
        box.hidden = true;
        box.setAttribute("role", "listbox");
        input.insertAdjacentElement("afterend", box);

        let debounceTimer = null;
        let requestSequence = 0;
        let sessionToken = new google.maps.places.AutocompleteSessionToken();

        function hideSuggestions() {
          box.hidden = true;
          box.replaceChildren();
        }

        function clearSelection() {
          selected[side] = null;
          cityInput.value = "";
          if (latInput) latInput.value = "";
          if (lngInput) lngInput.value = "";
          updateRoute();
        }


        async function choosePrediction(prediction) {
          hideSuggestions();
          setStatus(statusNode, "Loading selected place…", false);
          try {
            const place = prediction.toPlace();
            await place.fetchFields({
              fields: ["formattedAddress", "location", "addressComponents", "displayName"]
            });
            if (!place.location) {
              setStatus(statusNode, "Google did not return coordinates for this place. Choose another result.", true);
              return;
            }
            const locationRecord = await resolveIndiaLocation(place);
            const formattedAddress = place.formattedAddress || place.displayName?.text || input.value.trim();
            input.value = formattedAddress;
            selected[side] = {
              location: place.location,
              formattedAddress,
              placeId: place.id || prediction.placeId || ""
            };
            cityInput.value = locationRecord.id;
            if (latInput) latInput.value = place.location.lat();
            if (lngInput) lngInput.value = place.location.lng();
            setStatus(statusNode, "Selected · " + locationRecord.city + ", " + locationRecord.state + " · Available for India-wide search", false);
            sessionToken = new google.maps.places.AutocompleteSessionToken();
            updateRoute();
          } catch (error) {
            console.error("ASMJ Places API (New) place details failed", error);
            setStatus(statusNode, "Could not load this place. Please choose another Google suggestion.", true);
          }
        }

        input.addEventListener("input", () => {
          clearTimeout(debounceTimer);
          clearSelection();
          setStatus(statusNode, "Type at least 3 characters and select a Google suggestion.", false);
          const query = input.value.trim();
          const sequence = ++requestSequence;
          if (query.length < 3) { hideSuggestions(); return; }
          debounceTimer = setTimeout(async () => {
            try {
              const response = await google.maps.places.AutocompleteSuggestion.fetchAutocompleteSuggestions({
                input: query,
                includedRegionCodes: ["in"],
                sessionToken
              });
              if (sequence !== requestSequence) return;
              box.replaceChildren();
              (response.suggestions || [])
                .filter(item => item.placePrediction)
                .slice(0, 6)
                .forEach(item => {
                  const button = document.createElement("button");
                  button.type = "button";
                  button.className = "place-suggestion";
                  button.setAttribute("role", "option");
                  button.textContent = item.placePrediction.text.toString();
                  button.addEventListener("pointerdown", event => {
                    event.preventDefault();
                    choosePrediction(item.placePrediction);
                  });
                  box.appendChild(button);
                });
              box.hidden = box.childElementCount === 0;
              if (!box.hidden) setStatus(statusNode, "Choose a matching Google result to set " + side + ".", false);
              else setStatus(statusNode, "No matching places found. Try a more specific search.", false);
            } catch (error) {
              if (sequence === requestSequence) {
                console.error("ASMJ Places API (New) autocomplete failed", error);
                setStatus(statusNode, "Google place search failed. Please retry or enter a more specific place.", true);
              }
            }
          }, 250);
        });

        input.addEventListener("keydown", event => {
          if (event.key === "Escape") hideSuggestions();
          if (event.key === "Enter" && !box.hidden) event.preventDefault();
        });
        input.addEventListener("blur", () => setTimeout(hideSuggestions, 160));
      }

      bindPlaceSearch(pickup, "pickup");
      bindPlaceSearch(drop, "drop");

      if (currentLocationButtons.length) {
        currentLocationButtons.forEach(currentLocationButton => currentLocationButton.addEventListener("click", () => {
          // The compact heading control must remain an icon. Do not replace its
          // content with the long inline-button label after GPS completes.
          const isIconButton = currentLocationButton.classList.contains("current-location-icon-btn");
          const idleLabel = isIconButton ? "⌖" : "◎ Use current location";
          const loadingLabel = isIconButton ? "…" : "Finding your location…";
          if (!navigator.geolocation) {
            setStatus(pickupStatus, "Current location is not supported by this browser. Search for your pickup address instead.", true);
            return;
          }
          currentLocationButton.disabled = true;
          currentLocationButton.textContent = loadingLabel;
          setStatus(pickupStatus, "Waiting for location permission…", false);
          navigator.geolocation.getCurrentPosition(async position => {
            const point = new google.maps.LatLng(position.coords.latitude, position.coords.longitude);
            currentLocationButton.textContent = loadingLabel;
            try {
              // Prefer reverse geocoding. If the existing browser key does not have
              // Geocoding API enabled, fall back to Places API (New), already used
              // by autocomplete. No additional API key is introduced.
              let result = null;
              let geocoderStatus = "UNKNOWN_ERROR";
              try {
                const geocoder = new google.maps.Geocoder();
                const reverse = await new Promise(resolve => geocoder.geocode({ location: point }, (results, status) => resolve({ results, status })));
                geocoderStatus = reverse.status || geocoderStatus;
                if (reverse.status === "OK" && reverse.results && reverse.results.length) result = reverse.results[0];
              } catch (reverseError) {
                console.warn("ASMJ reverse geocoding unavailable; trying Places nearby search", reverseError);
              }
              if (!result && google.maps.places.Place && typeof google.maps.places.Place.searchNearby === "function") {
                const nearby = await google.maps.places.Place.searchNearby({
                  fields: ["displayName", "formattedAddress", "location", "addressComponents"],
                  locationRestriction: { center: point, radius: 500 },
                  maxResultCount: 10
                });
                const candidates = (nearby.places || []).map(place => ({
                  address_components: normalizedComponents(place),
                  formatted_address: place.formattedAddress || place.displayName?.text || "",
                  place_id: place.id || ""
                }));
                result = candidates.find(candidate => {
                  const parts = normalizedComponents(candidate);
                  return parts.some(c => c.types.includes("administrative_area_level_1")) &&
                    parts.some(c => c.types.some(t => ["locality", "postal_town", "administrative_area_level_2", "administrative_area_level_3", "sublocality_level_1"].includes(t)));
                }) || null;
              }
              if (!result) {
                const detail = geocoderStatus === "REQUEST_DENIED" ? "Google Geocoding is not enabled for the existing Maps key. Enable it for that same key, or search for your pickup address manually." :
                  geocoderStatus === "OVER_QUERY_LIMIT" ? "Google location lookup is temporarily rate-limited. Please retry or search manually." :
                  "Google could not identify an address near your GPS position. Search for your pickup address manually.";
                throw new Error(detail);
              }
              const components = result.address_components || [];
              const locationRecord = await resolveIndiaLocation({ address_components: components, formatted_address: result.formatted_address });
              const formattedAddress = result.formatted_address || (position.coords.latitude.toFixed(5) + ", " + position.coords.longitude.toFixed(5));
              pickup.value = formattedAddress;
              pickupCity.value = locationRecord.id;
              if (pickupLat) pickupLat.value = position.coords.latitude;
              if (pickupLng) pickupLng.value = position.coords.longitude;
              selected.pickup = { location: point, formattedAddress, placeId: result.place_id || "" };
              setStatus(pickupStatus, "Current location selected · " + locationRecord.city + ", " + locationRecord.state + ". You can edit the address if needed.", false);
              updateRoute();
            } catch (error) {
              console.error("ASMJ current-location address lookup failed", error);
              setStatus(pickupStatus, error.message || "Could not identify this location. Please search for your pickup address.", true);
            } finally {
              currentLocationButton.disabled = false;
              currentLocationButton.textContent = idleLabel;
            }
          }, error => {
            currentLocationButton.disabled = false;
            currentLocationButton.textContent = idleLabel;
            const message = error.code === error.PERMISSION_DENIED
              ? "Location permission was denied. Allow location access in your browser or enter the pickup address manually."
              : error.code === error.TIMEOUT
                ? "Location request timed out. Please retry or enter the pickup address manually."
                : "Unable to get your location. Check device location settings or enter the pickup address manually.";
            setStatus(pickupStatus, message, true);
          }, { enableHighAccuracy: true, timeout: 15000, maximumAge: 60000 });
        }));
      }

      form.addEventListener("submit", event => {
        if (!selected.pickup || !selected.drop || !pickupCity.value || !dropCity.value) {
          event.preventDefault();
          if (routeStatus) routeStatus.textContent = "Select both pickup and destination from Google suggestions before searching.";
          (!selected.pickup ? pickup : drop).focus();
          return;
        }
        if (!date || !time || !date.value || !time.value) {
          event.preventDefault();
          if (routeStatus) routeStatus.textContent = "Choose your pickup date and time.";
          return;
        }
        const start = new Date(date.value + "T" + time.value);
        if (start.getTime() < Date.now() - 60000) {
          event.preventDefault();
          if (routeStatus) routeStatus.textContent = "Pickup date and time must be in the future.";
          date.focus();
          return;
        }
        let end;
        const isRoundTrip = journeySelect && journeySelect.value === "ROUND_TRIP";
        if (isRoundTrip) {
          if (!returnDate || !returnTime || !returnDate.value || !returnTime.value) {
            event.preventDefault();
            if (routeStatus) routeStatus.textContent = "Choose the return date and time for your round trip.";
            if (returnDate) returnDate.focus();
            return;
          }
          end = new Date(returnDate.value + "T" + returnTime.value);
          if (end.getTime() <= start.getTime()) {
            event.preventDefault();
            if (routeStatus) routeStatus.textContent = "Return date and time must be after pickup.";
            returnDate.focus();
            return;
          }
        } else {
          end = new Date(start.getTime() + 4 * 60 * 60 * 1000);
        }
        const format = value => {
          const pad = number => String(number).padStart(2, "0");
          return value.getFullYear() + "-" + pad(value.getMonth() + 1) + "-" + pad(value.getDate()) +
            "T" + pad(value.getHours()) + ":" + pad(value.getMinutes());
        };
        if (pickupAt) pickupAt.value = format(start);
        if (returnAt) returnAt.value = format(end);
        if (journeyValue) journeyValue.value = isRoundTrip ? "ROUND_TRIP" : "ONE_WAY";
      });
    });

    // The customer page has a separate detailed booking map. Keep its original initializer.
    if (typeof window.initAsmjCustomerRouteMap === "function") {
      try { window.initAsmjCustomerRouteMap(); }
      catch (error) { console.warn("Detailed customer booking map initialization failed", error); }
    }
  }

  window.initAsmjPlacesSearch = initPlacesSearch;
  window.gm_authFailure = function () {
    document.querySelectorAll(".places-search-form .places-route-heading span").forEach(node => {
      node.textContent = "Google Maps authorization failed. The existing browser key or its restrictions need checking.";
    });
    console.error("Google Maps browser-key authorization failed.");
  };
  window.addEventListener("load", function () {
    if (window.google && google.maps && google.maps.places) initPlacesSearch();
  });
})();
